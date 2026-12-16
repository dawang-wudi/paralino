//
//  Logr.swift
//  paralino-ios
//
//  Created by Zelimir on 25.03.23.
//

import Foundation
import shared
import os
import Sentry

let Logr = shared.Logr.shared

class DebbugLogr: SystemLogr {
    
    let canLogToConsole: Bool
    let logger = Logger()
    
    init(canLogToConsole: Bool) {
        self.canLogToConsole = canLogToConsole
    }
    
    override func systemLog(priority: LogPriority, tag: String?, message: String, fullOutput: String, t: KotlinThrowable?) {
        
        // lite: 诊断日志（tag=lite_diag）上报到服务端 /diag，便于排查 iOS 端群密钥解密失败
        if let tag = tag, tag == "lite_diag" {
            let base = (UserDefaults.standard.string(forKey: "lite.devServer.resolvedUrl") ?? "")
                .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
            if !base.isEmpty, let url = URL(string: base + "/diag") {
                var req = URLRequest(url: url)
                req.httpMethod = "POST"
                req.timeoutInterval = 3
                req.setValue("application/json", forHTTPHeaderField: "Content-Type")
                let payload: [String: String] = ["tag": tag, "message": message, "full": fullOutput]
                if let data = try? JSONSerialization.data(withJSONObject: payload) {
                    req.httpBody = data
                    URLSession.shared.dataTask(with: req).resume()
                }
            }
        }
        
        guard canLogToConsole else { return }
        
        let time = Date.now.ISO8601Format(.iso8601(timeZone: TimeZone.current, includingFractionalSeconds: true))
        let tagElement = tag != nil && !tag!.isEmpty ? "[\(tag!)] - " : ""
        let output = "\(time) | \(tagElement)\(fullOutput)"
        
        // using public as privacy option will enable logs in service extensions
        // we are controling when to log to console through canLogToConsole flags so public is not a problem here
        switch priority {
        case .info:
            logger.info("🟢 \(output, privacy: .public)")
        case .debug:
            logger.debug("🟤 \(output, privacy: .public)")
        case .verbose:
            logger.debug("⚪️ \(output, privacy: .public)")
        case .warn:
            logger.warning("🟠 \(output, privacy: .public)")
        case .error:
            logger.error("🔴 \(output, privacy: .public)")
        default:
            logger.notice("⚪️ \(output, privacy: .public)")
        }
    }
}

enum KotlinError: Swift.Error, Decodable {
    case generic(message: String, stackTrace: String)
}
