package app.paralino.android.ui.map.maplibre

import app.paralino.core.models.location.LatLng
import org.maplibre.spatialk.geojson.Position

/**
 * lite: 高德底图使用 GCJ-02 坐标系；App 内部（GPS、位置数据）用 WGS-84。
 * 地图显示前统一 WGS-84 -> GCJ-02；地图事件（点击、相机中心）反向 GCJ-02 -> WGS-84。
 */
object Gcj02 {
    private const val A = 6378245.0
    private const val EE = 0.00669342162296594323

    private fun outOfChina(lat: Double, lng: Double): Boolean =
        !(lng in 72.004..137.8347 && lat in 0.8293..55.8271)

    private fun transformLat(x: Double, y: Double): Double {
        var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x))
        ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
        ret += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0
        ret += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320.0 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLng(x: Double, y: Double): Double {
        var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x))
        ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
        ret += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0
        ret += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0
        return ret
    }

    private fun delta(lat: Double, lng: Double): Pair<Double, Double> {
        val x = lng - 105.0
        val y = lat - 35.0
        val dLat = transformLat(x, y)
        val dLng = transformLng(x, y)
        val radLat = lat / 180.0 * Math.PI
        var magic = Math.sin(radLat)
        magic = 1 - EE * magic * magic
        val sqrtMagic = Math.sqrt(magic)
        val mDlat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * Math.PI)
        val mDlng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * Math.PI)
        return mDlat to mDlng
    }

    fun wgs84ToGcj02(lat: Double, lng: Double): Pair<Double, Double> {
        if (outOfChina(lat, lng)) return lat to lng
        val (dLat, dLng) = delta(lat, lng)
        return (lat + dLat) to (lng + dLng)
    }

    fun gcj02ToWgs84(lat: Double, lng: Double): Pair<Double, Double> {
        if (outOfChina(lat, lng)) return lat to lng
        val (dLat, dLng) = delta(lat, lng)
        return (lat - dLat) to (lng - dLng)
    }
}

/** WGS-84 坐标 -> GCJ-02 坐标（用于在地图上显示） */
fun LatLng.toGcj(): LatLng {
    val (lat, lng) = Gcj02.wgs84ToGcj02(this.lat, this.lng)
    return LatLng(lat = lat, lng = lng)
}

/** GCJ-02 坐标 -> WGS-84 坐标（用于把地图事件转回业务坐标） */
fun LatLng.toWgs(): LatLng {
    val (lat, lng) = Gcj02.gcj02ToWgs84(this.lat, this.lng)
    return LatLng(lat = lat, lng = lng)
}

/** WGS-84 的经纬度 -> 可直接放进 MapLibre 数据源的 GCJ-02 Position */
fun gcjPosition(lat: Double, lng: Double): Position {
    val (gLat, gLng) = Gcj02.wgs84ToGcj02(lat, lng)
    return Position(latitude = gLat, longitude = gLng)
}
