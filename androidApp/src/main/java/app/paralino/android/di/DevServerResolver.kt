package app.paralino.android.di

import android.content.Context
import app.paralino.android.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * lite: dev server 多候选地址支持。
 *
 * 打包时把候选地址写进 BuildConfig.devServerCandidates（逗号分隔），
 * 启动时并发探测每个地址的 /health，取第一个可达的地址；
 * 结果缓存 60 秒，避免每次都用新的探测。
 */
object DevServerResolver {
    private const val PREFS_NAME = "lite_dev_server"
    private const val KEY_URL = "resolved_url"
    private const val KEY_LAST_CHECK = "last_check"
    private const val PROBE_TIMEOUT_MS = 600
    private const val RE_PROBE_INTERVAL_MS = 60_000L

    private fun candidates(): List<String> {
        val raw = BuildConfig.devServerCandidates
        val list = raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val fallback = BuildConfig.devServerUrl.trim()
        return (list + listOfNotNull(fallback.takeIf { it.isNotBlank() })).distinct()
    }

    @Synchronized
    fun resolve(context: Context): String {
        val list = candidates()
        if (list.isEmpty()) return BuildConfig.devServerUrl

        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val cached = prefs.getString(KEY_URL, null)
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)

        if (!cached.isNullOrBlank() && now - last < RE_PROBE_INTERVAL_MS && list.contains(cached)) {
            return cached
        }

        val hits = arrayOfNulls<String>(list.size)
        val latch = CountDownLatch(1)
        list.forEachIndexed { idx, url ->
            Thread {
                if (reachable(url)) {
                    hits[idx] = url
                    latch.countDown()
                }
            }.apply {
                isDaemon = true
                name = "dev-probe-$idx"
                start()
            }
        }
        latch.await(PROBE_TIMEOUT_MS + 250L, TimeUnit.MILLISECONDS)

        // 已缓存地址仍可达时优先保持：切换 origin 会让 cookie/session 失效（401 登出）
        val picked = cached?.takeIf { c -> hits.any { it == c } || reachable(c) }
            ?: hits.firstOrNull { it != null }
            ?: list.first()

        prefs.edit()
            .putString(KEY_URL, picked)
            .putLong(KEY_LAST_CHECK, now)
            .apply()
        return picked
    }

    private fun reachable(baseUrl: String): Boolean {
        return try {
            val conn = URL(baseUrl.trimEnd('/') + "/health").openConnection() as HttpURLConnection
            conn.connectTimeout = PROBE_TIMEOUT_MS
            conn.readTimeout = PROBE_TIMEOUT_MS
            conn.requestMethod = "GET"
            conn.useCaches = false
            val code = conn.responseCode
            conn.disconnect()
            code == 200
        } catch (e: Exception) {
            false
        }
    }
}
