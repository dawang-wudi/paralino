package app.paralino.android.ui.map.maplibre

/**
 * lite: 高德栅格瓦片样式（MapLibre raster source）。
 *
 * 说明：
 * - 高德瓦片是 GCJ-02 坐标系，配合 [Gcj02] 的坐标转换使用；
 * - 标准图：webrd0X style=8（含中文标注/POI/小区）；卫星图：webst0X style=6 + style=8 路网标注层。
 */
object AmapStyle {
    private val lightTiles = (1..4).map { i ->
        "https://webrd0$i.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}"
    }

    private val satelliteTiles = (1..4).map { i ->
        "https://webst0$i.is.autonavi.com/appmaptile?style=6&x={x}&y={y}&z={z}"
    }

    private val labelTiles = (1..4).map { i ->
        "https://webst0$i.is.autonavi.com/appmaptile?style=8&x={x}&y={y}&z={z}"
    }

    private fun tilesJson(list: List<String>) = list.joinToString(",") { "\"$it\"" }

    fun styleJson(isSatelliteMaps: Boolean): String {
        return if (!isSatelliteMaps) {
            """
            {
              "version": 8,
              "name": "AMap Standard",
              "sources": {
                "amap": {
                  "type": "raster",
                  "tiles": [${tilesJson(lightTiles)}],
                  "tileSize": 256,
                  "minzoom": 3,
                  "maxzoom": 18,
                  "attribution": "© 高德地图"
                }
              },
              "layers": [
                { "id": "amap-bg", "type": "background", "paint": { "background-color": "#f5f3ef" } },
                { "id": "amap", "type": "raster", "source": "amap" }
              ]
            }
            """.trimIndent()
        } else {
            """
            {
              "version": 8,
              "name": "AMap Satellite",
              "sources": {
                "amap-sat": {
                  "type": "raster",
                  "tiles": [${tilesJson(satelliteTiles)}],
                  "tileSize": 256,
                  "minzoom": 3,
                  "maxzoom": 18,
                  "attribution": "© 高德地图"
                },
                "amap-labels": {
                  "type": "raster",
                  "tiles": [${tilesJson(labelTiles)}],
                  "tileSize": 256,
                  "minzoom": 3,
                  "maxzoom": 18
                }
              },
              "layers": [
                { "id": "amap-bg", "type": "background", "paint": { "background-color": "#1b1b1b" } },
                { "id": "amap-sat", "type": "raster", "source": "amap-sat" },
                { "id": "amap-labels", "type": "raster", "source": "amap-labels", "paint": { "raster-opacity": 0.9 } }
              ]
            }
            """.trimIndent()
        }
    }
}
