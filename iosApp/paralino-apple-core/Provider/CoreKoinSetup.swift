//
//  KoinSetup.swift
//  paralino-ios
//
//  Created by Zelimir on 2024-10-08.
//

import Foundation
import shared

public class CoreKoinSetup {
    
    private static let initializationQueue = DispatchQueue(label: "app.paralino.ios.initialization")
    
    public static var koinApp: Koin_coreKoin? {
        _koin
    }
    
    public static func initKoin(
        appHost: AppHost,
        crashReportingLogr: @escaping (AppBuildConfig) -> ICrashReportingLogr,
        locationManager: @escaping () -> CoreLocationManagerDelegate,
        appUpdateManager: @escaping () -> IAppUpdateManager,
        appRatingPresenter: @escaping () -> IAppRatingPresenter,
        billingProvider: @escaping () -> IBillingProvider,
        locationStatusProvider: @escaping () -> ILocationStatusProvider,
        connectionStatusProvider: @escaping (AppBuildConfig) -> IConnectionStatusProvider,
        notificationStatusProvider: @escaping () -> INotificationStatusProvider
    ) {
        
        initializationQueue.sync {
            if (_koin != nil) {
                return
            }
            
            let koinApp = ParalinoCore.shared.doInit(
                preLaunch: { koinApp in koinApp },
                appModules: CoreKoinSetup.createKoinModules(
                    apphost: appHost,
                    crashReportingLogr: crashReportingLogr,
                    locationManager: locationManager,
                    appUpdateManager: appUpdateManager,
                    appRatingPresenter: appRatingPresenter,
                    billingProvider: billingProvider,
                    locationStatusProvider: locationStatusProvider,
                    connectionStatusProvider: connectionStatusProvider,
                    notificationStatusProvider: notificationStatusProvider
                )
            )
            
            _koin = koinApp.koin
        }
    }
    
    private static func createKoinModules(
        apphost: AppHost,
        crashReportingLogr: @escaping (AppBuildConfig) -> ICrashReportingLogr,
        locationManager: @escaping () -> CoreLocationManagerDelegate,
        appUpdateManager: @escaping () -> IAppUpdateManager,
        appRatingPresenter: @escaping () -> IAppRatingPresenter,
        billingProvider: @escaping () -> IBillingProvider,
        locationStatusProvider: @escaping () -> ILocationStatusProvider,
        connectionStatusProvider: @escaping (AppBuildConfig) -> IConnectionStatusProvider,
        notificationStatusProvider: @escaping () -> INotificationStatusProvider
    ) -> [Koin_coreModule] {
        
        let systemBundleId = Bundle.main.bundleIdentifier ?? "app.paralino.ios"
        let bundleId = systemBundleId.starts(with: "app.paralino.ios.test") ? "app.paralino.ios.test" : "app.paralino.ios"
        
        // lite: dev server 支持多个候选地址（宿主机 IP 会变），启动时探测 /health 取可达的那个
        let resolvedDevServerUrl = DevServerResolver.resolve(
            defaultUrl: Bundle.main.object(forInfoDictionaryKey: "devServerUrl") as? String ?? "",
            candidatesRaw: Bundle.main.object(forInfoDictionaryKey: "devServerCandidates") as? String ?? ""
        )
        let appBuildConfig = AppBuildConfig(
            prodServerConfig: BackendResourceIDs.shared.productionServerConfig,
            devServerConfig: ApiServerConfig(
                serverUrl: resolvedDevServerUrl,
                projectId: Bundle.main.object(forInfoDictionaryKey: "devServerKey") as? String ?? "",
                publicServerUrl: resolvedDevServerUrl
            ),
            billingRCApiKey: Bundle.main.object(forInfoDictionaryKey: "revenueCatApiKey") as? String,
            iOSTeamId: Bundle.main.object(forInfoDictionaryKey: "TEAM_ID") as! String,
            iOSAppGroup: "group.\(bundleId)",
            appPackageName: bundleId,
            appHost: apphost,
            isDevMode: (Bundle.main.object(forInfoDictionaryKey: "internalTesting") as! String) == "true",
            hasPreviewFeatures: (Bundle.main.object(forInfoDictionaryKey: "internalTesting") as! String) == "true",
            logToConsole: (Bundle.main.object(forInfoDictionaryKey: "forceLogToSystem") as! String) == "true",
            logErrorsToRemote: true,
            hasGoogleMaps: false,
            hasNotificationSocketService: false,
            appFlavor: AppFlavor.appleIos
        )
        
//        let locationStatusProvider = LocationStatusProvider()
//        let connectionStatusProvider = ConnectionStatusProvider(appBuildConfig: appBuildConfig)
//        let notificationStatusProvider = NotificationStatusProvider()
        
        let locationManager = locationManager()
        let locationStatusProvider = locationStatusProvider()
        let connectionStatusProvider = connectionStatusProvider(appBuildConfig)
        let notificationStatusProvider = notificationStatusProvider()
        
        let deviceApiProvider = DeviceApiProvider(
            appBuildConfig: appBuildConfig,
            locationStatusProvider: locationStatusProvider,
            connectionStatusProvider: connectionStatusProvider,
            notificationStatusProvider: notificationStatusProvider
        )
        
        let coreIOSModules = KoinIOS.shared.createIOSKoinModules(
            deviceProvider: deviceApiProvider,
            crashReportingLogr: { crashReportingLogr(appBuildConfig) },
            connectionStatusProvider: connectionStatusProvider,
            locationStatusProvider: locationStatusProvider,
            notificationStatusProvider: notificationStatusProvider,
            pushSetupProvider: { PushSetupProvider() },
            placeNotificationPresenter: { inAppLogger in PlaceNotificationPresenter(inAppLogger: inAppLogger) },
            groupActivityNotificationPresenter: { inAppLogger in GroupActivityNotificationPresenter(inAppLogger: inAppLogger) },
            infoNotificationPresenter: { inAppLogger in InfoNotificationPresenter(inAppLogger: inAppLogger) },
            geofenceManager: { GeofenceManager(locationManager: locationManager) },
            appBuildConfig: appBuildConfig,
            oneTimeLocationProvider: { locationStatusProvider, locationCacheRepository in
                OneTimeLocationProvider(
                    locationManager: locationManager,
                    locationStatusProvider: locationStatusProvider,
                    locationCacheRepo: locationCacheRepository
                )
            },
            remoteModule: { sessionMonitor, networkQualityMonitor, appConfig in AppwriteRemoteModule(sessionMonitor: sessionMonitor, appConfig: appConfig, networkQualityMonitor: networkQualityMonitor) },
            documentsApi: { module, _ in DocumentsApi(remoteModule: module as! AppwriteRemoteModule) },
            userApi: { module, _ in UserApi(remoteModule: module as! AppwriteRemoteModule) },
            functionsApi: { module, _ in FunctionsApi(remoteModule: module as! AppwriteRemoteModule, deviceApiProvider: deviceApiProvider) },
            realtimeApi: { module, _ in RealtimeApi(remoteModule: module as! AppwriteRemoteModule) },
            cryptoServiceProvider: { CryptoFrameworkProvider() },
            valueFormatter: { prefs in ValueFormatter(appPrefs: prefs) },
            appUpdateManager: appUpdateManager,
            billingProvider: billingProvider,
            appRatingPresenter: appRatingPresenter
        )
        
        return coreIOSModules
    }

}

nonisolated(unsafe) private var _koin: Koin_coreKoin?
var koin: Koin_coreKoin {
    return _koin!
}


// MARK: - lite: dev server 多地址探测

/// 候选地址（Info.plist `devServerCandidates`，逗号分隔）里并发探测 /health，选第一个可达的；
/// 结果缓存 60 秒。全部探测失败时回退到上次成功的地址（或第一个候选）。
final class DevServerResolver {

    private static let resolvedKey = "lite.devServer.resolvedUrl"
    private static let checkedAtKey = "lite.devServer.checkedAt"
    private static let probeTimeout: TimeInterval = 0.6
    private static let reProbeInterval: TimeInterval = 60

    private final class HitStore: @unchecked Sendable {
        private let lock = NSLock()
        private var hits: [String?]

        init(count: Int) {
            hits = [String?](repeating: nil, count: count)
        }

        func set(_ url: String, at index: Int) {
            lock.lock()
            hits[index] = url
            lock.unlock()
        }

        func firstHit() -> String? {
            lock.lock()
            defer { lock.unlock() }
            return hits.compactMap { $0 }.first
        }

        func contains(_ url: String) -> Bool {
            lock.lock()
            defer { lock.unlock() }
            return hits.contains(where: { $0 == url })
        }
    }

    private final class ProbeFlag: @unchecked Sendable {
        private let lock = NSLock()
        private var ok = false

        func set(_ value: Bool) {
            lock.lock()
            ok = value
            lock.unlock()
        }

        func get() -> Bool {
            lock.lock()
            defer { lock.unlock() }
            return ok
        }
    }

    static func resolve(defaultUrl: String, candidatesRaw: String) -> String {
        let candidates = candidatesRaw
            .split(separator: ",")
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
        let fallback = defaultUrl.trimmingCharacters(in: .whitespacesAndNewlines)
        var list = candidates
        if !fallback.isEmpty && !list.contains(fallback) { list.append(fallback) }
        if list.isEmpty { return fallback }

        let defaults = UserDefaults.standard
        let now = Date().timeIntervalSince1970
        if let cached = defaults.string(forKey: resolvedKey), list.contains(cached),
           now - defaults.double(forKey: checkedAtKey) < reProbeInterval {
            return cached
        }

        let store = HitStore(count: list.count)
        let group = DispatchGroup()
        for (index, url) in list.enumerated() {
            group.enter()
            DispatchQueue.global(qos: .utility).async {
                defer { group.leave() }
                if probe(url: url) {
                    store.set(url, at: index)
                }
            }
        }
        _ = group.wait(timeout: .now() + probeTimeout + 0.3)

        // 已缓存地址仍可达时优先保持：切换 origin 会让 cookie/session 失效
        let cachedUrl = defaults.string(forKey: resolvedKey)
        let picked: String
        if let c = cachedUrl, store.contains(c) {
            picked = c
        } else {
            picked = store.firstHit() ?? cachedUrl ?? list[0]
        }

        defaults.set(picked, forKey: resolvedKey)
        defaults.set(now, forKey: checkedAtKey)
        return picked
    }

    private static func probe(url baseUrl: String) -> Bool {
        var trimmed = baseUrl
        while trimmed.hasSuffix("/") { trimmed.removeLast() }
        guard let url = URL(string: trimmed + "/health") else { return false }
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.timeoutInterval = probeTimeout
        request.cachePolicy = .reloadIgnoringLocalAndRemoteCacheData

        let flag = ProbeFlag()
        let semaphore = DispatchSemaphore(value: 0)
        let task = URLSession.shared.dataTask(with: request) { _, response, error in
            if error == nil, let http = response as? HTTPURLResponse, http.statusCode == 200 {
                flag.set(true)
            }
            semaphore.signal()
        }
        task.resume()
        _ = semaphore.wait(timeout: .now() + probeTimeout + 0.2)
        return flag.get()
    }
}
