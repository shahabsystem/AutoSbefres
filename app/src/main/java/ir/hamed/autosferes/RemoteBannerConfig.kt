package ir.hamed.autosferes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Remote banner visibility. A failed/unreachable config keeps the banner visible. */
object RemoteBannerConfig {
    // Confirm this path against the repository owner before publishing.
    const val CONFIG_URL = "https://raw.githubusercontent.com/shahabsystem/Timegoo/main/timegoo-config.json"

    suspend fun shouldShowBanner(): Boolean = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(CONFIG_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) return@withContext true
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            when {
                json.has("banner_enabled") -> json.optBoolean("banner_enabled", true)
                json.has("show_banner") -> json.optBoolean("show_banner", true)
                json.has("enabled") -> json.optBoolean("enabled", true)
                else -> true
            }
        } catch (_: Exception) {
            true
        } finally {
            connection?.disconnect()
        }
    }
}
