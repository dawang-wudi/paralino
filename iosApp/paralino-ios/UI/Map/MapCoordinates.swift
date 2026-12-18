//
//  MapCoordinates.swift
//  paralino-ios
//
//  lite: iOS 与安卓端保持一致 —— 底图使用高德瓦片（GCJ-02），
//  App 内部（GPS、位置数据）使用 WGS-84。
//  地图显示前统一 WGS-84 -> GCJ-02；地图事件（点击、相机中心）反向 GCJ-02 -> WGS-84。
//

import Foundation
import CoreLocation
import MapKit
import UIKit

enum MapCoordinates {
    private static let a = 6378245.0
    private static let ee = 0.00669342162296594323

    private static func outOfChina(lat: Double, lng: Double) -> Bool {
        return !(lng >= 72.004 && lng <= 137.8347 && lat >= 0.8293 && lat <= 55.8271)
    }

    private static func transformLat(x: Double, y: Double) -> Double {
        var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * .pi) + 20.0 * sin(2.0 * x * .pi)) * 2.0 / 3.0
        ret += (20.0 * sin(y * .pi) + 40.0 * sin(y / 3.0 * .pi)) * 2.0 / 3.0
        ret += (160.0 * sin(y / 12.0 * .pi) + 320.0 * sin(y * .pi / 30.0)) * 2.0 / 3.0
        return ret
    }

    private static func transformLng(x: Double, y: Double) -> Double {
        var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * .pi) + 20.0 * sin(2.0 * x * .pi)) * 2.0 / 3.0
        ret += (20.0 * sin(x * .pi) + 40.0 * sin(x / 3.0 * .pi)) * 2.0 / 3.0
        ret += (150.0 * sin(x / 12.0 * .pi) + 300.0 * sin(x / 30.0 * .pi)) * 2.0 / 3.0
        return ret
    }

    private static func delta(lat: Double, lng: Double) -> (dLat: Double, dLng: Double) {
        let x = lng - 105.0
        let y = lat - 35.0
        let dLat = transformLat(x: x, y: y)
        let dLng = transformLng(x: x, y: y)
        let radLat = lat / 180.0 * .pi
        var magic = sin(radLat)
        magic = 1 - ee * magic * magic
        let sqrtMagic = sqrt(magic)
        let mDlat = (dLat * 180.0) / ((a * (1 - ee)) / (magic * sqrtMagic) * .pi)
        let mDlng = (dLng * 180.0) / (a / sqrtMagic * cos(radLat) * .pi)
        return (mDlat, mDlng)
    }

    static func wgs84ToGcj02(lat: Double, lng: Double) -> (lat: Double, lng: Double) {
        if outOfChina(lat: lat, lng: lng) { return (lat, lng) }
        let d = delta(lat: lat, lng: lng)
        return (lat + d.dLat, lng + d.dLng)
    }

    static func gcj02ToWgs84(lat: Double, lng: Double) -> (lat: Double, lng: Double) {
        if outOfChina(lat: lat, lng: lng) { return (lat, lng) }
        let d = delta(lat: lat, lng: lng)
        return (lat - d.dLat, lng - d.dLng)
    }
}

extension CLLocationCoordinate2D {
    /// WGS-84 -> GCJ-02（用于在地图上显示）
    var gcj02: CLLocationCoordinate2D {
        let p = MapCoordinates.wgs84ToGcj02(lat: latitude, lng: longitude)
        return CLLocationCoordinate2D(latitude: p.lat, longitude: p.lng)
    }

    /// GCJ-02 -> WGS-84（用于把地图事件转回业务坐标）
    var wgs84: CLLocationCoordinate2D {
        let p = MapCoordinates.gcj02ToWgs84(lat: latitude, lng: longitude)
        return CLLocationCoordinate2D(latitude: p.lat, longitude: p.lng)
    }
}

/// 高德栅格瓦片 overlay（与安卓端 AmapStyle 一致）：
/// - 标准图：webrd0{1..4} style=8
/// - 卫星图：webst0{1..4} style=6（替换底图） + 路网标注 style=8
final class AMapTileOverlay: MKTileOverlay {
    /// 高德瓦片最多到 z=18，更高层级由本类用 z=18 的表亲瓦片裁剪放大
    static let maxNativeZoom = 18

    private let hostPrefix: String
    private let query: String

    init(hostPrefix: String, query: String, canReplaceMapContent: Bool) {
        self.hostPrefix = hostPrefix
        self.query = query
        super.init(urlTemplate: nil)
        self.canReplaceMapContent = canReplaceMapContent
        self.minimumZ = 3
        self.maximumZ = 20
        self.tileSize = CGSize(width: 256, height: 256)
    }

    override func url(forTilePath path: MKTileOverlayPath) -> URL {
        let sub = abs(path.x + path.y) % 4 + 1
        let urlString = "https://\(hostPrefix)0\(sub).is.autonavi.com/appmaptile?\(query)&x=\(path.x)&y=\(path.y)&z=\(path.z)"
        if let url = URL(string: urlString) {
            return url
        }
        return URL(string: "https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x=\(path.x)&y=\(path.y)&z=\(path.z)")!
    }

    override func loadTile(at path: MKTileOverlayPath, result: @escaping (Data?, Error?) -> Void) {
        if path.z <= AMapTileOverlay.maxNativeZoom {
            super.loadTile(at: path, result: result)
            return
        }

        // 放大超过 z=18 后高德只返回 1x1 透明图（地图会变网格）：
        // 取对应 z=18 的瓦片，裁剪出该子区域再放大到瓦片尺寸。
        let dz = min(path.z - AMapTileOverlay.maxNativeZoom, 6)
        let parentX = path.x >> dz
        let parentY = path.y >> dz
        let parentPath = MKTileOverlayPath(
            x: parentX,
            y: parentY,
            z: AMapTileOverlay.maxNativeZoom,
            contentScaleFactor: 1
        )
        let url = self.url(forTilePath: parentPath)

        URLSession.shared.dataTask(with: url) { data, _, error in
            guard let data = data, let image = UIImage(data: data), let cg = image.cgImage else {
                result(nil, error)
                return
            }
            let cropSize = CGFloat(cg.width) / CGFloat(1 << dz)
            let offsetX = CGFloat(path.x - (parentX << dz)) * cropSize
            let offsetY = CGFloat(path.y - (parentY << dz)) * cropSize
            let cropRect = CGRect(x: offsetX, y: offsetY, width: cropSize, height: cropSize)
            guard let cropped = cg.cropping(to: cropRect) else {
                result(nil, nil)
                return
            }
            let format = UIGraphicsImageRendererFormat()
            format.scale = 1
            let renderer = UIGraphicsImageRenderer(
                size: CGSize(width: cg.width, height: cg.height),
                format: format
            )
            let scaled = renderer.image { _ in
                UIImage(cgImage: cropped).draw(
                    in: CGRect(x: 0, y: 0, width: cg.width, height: cg.height)
                )
            }
            result(scaled.pngData(), nil)
        }.resume()
    }
}
