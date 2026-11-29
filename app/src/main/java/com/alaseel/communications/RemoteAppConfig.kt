package com.alaseel.communications

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Reads public, non-sensitive presentation settings from the AlAseel Supabase project.
 * Local user preferences remain authoritative and are never overwritten here.
 */
internal data class RemoteAppConfig(
    val tickerDuration: Float? = null,
    val tickerHeight: Float? = null,
    val tickerFontSize: Float? = null,
    val tickerDirection: String? = null,
    val tickerLayout: String? = null,
    val backgroundOpacity: Float? = null,
    val cardBorderWidth: Float? = null,
    val currencyCardHeight: Float? = null,
    val backgroundImageUrl: String? = null
) {
    companion object {
        private const val PROJECT_URL = "https://dthlgsygegtuisnnfhpa.supabase.co"
        private const val PUBLISHABLE_KEY = "sb_publishable_MJfXGdXyx4cM_qOUX2sCcA__mR8VFiZ"
        private const val CONFIG_URL =
            "$PROJECT_URL/rest/v1/app_remote_config?id=eq.main&select=config,version,updated_at"
        private const val PREFS_NAME = "alaseel_remote_config"
        private const val CACHE_KEY = "last_valid_config"
        private const val VERSION_KEY = "last_valid_version"

        fun load(context: Context): RemoteAppConfig {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val downloaded = runCatching { downloadConfig() }.getOrNull()
            if (downloaded != null) {
                prefs.edit()
                    .putString(CACHE_KEY, downloaded.first.toString())
                    .putLong(VERSION_KEY, downloaded.second)
                    .apply()
                return parse(downloaded.first)
            }

            val cached = prefs.getString(CACHE_KEY, null) ?: return RemoteAppConfig()
            return runCatching { parse(JSONObject(cached)) }.getOrDefault(RemoteAppConfig())
        }

        private fun downloadConfig(): Pair<JSONObject, Long>? {
            val connection = (URL(CONFIG_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                useCaches = false
                setRequestProperty("apikey", PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer $PUBLISHABLE_KEY")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }

            return try {
                if (connection.responseCode !in 200..299) return null
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val rows = org.json.JSONArray(body)
                if (rows.length() == 0) return null
                val row = rows.optJSONObject(0) ?: return null
                val config = row.optJSONObject("config") ?: return null
                val version = row.optLong("version", 0L)
                if (version <= 0L || config.length() == 0) return null
                Pair(config, version)
            } finally {
                connection.disconnect()
            }
        }

        private fun parse(root: JSONObject): RemoteAppConfig {
            val branding = root.optJSONObject("branding") ?: JSONObject()
            val ticker = root.optJSONObject("ticker") ?: JSONObject()
            val market = root.optJSONObject("market") ?: JSONObject()

            fun number(source: JSONObject, key: String, min: Float, max: Float): Float? {
                if (!source.has(key) || source.isNull(key)) return null
                val value = source.optDouble(key, Double.NaN).toFloat()
                return value.takeIf { it.isFinite() && it in min..max }
            }

            val direction = ticker.optString("direction").takeIf {
                it == "من اليسار لليمين" || it == "من اليمين لليسار"
            }
            val layout = ticker.optString("layout").takeIf {
                it in setOf("العلم ثم السعرين", "السعرين ثم العلم", "السعر ثم العلم")
            }
            val backgroundUrl = branding.optString("background_image_url")
                .takeIf { it.startsWith("https://") && it.length <= 2048 }

            return RemoteAppConfig(
                tickerDuration = number(ticker, "duration_seconds", 5f, 120f),
                tickerHeight = number(ticker, "height_dp", 24f, 100f),
                tickerFontSize = number(ticker, "font_size_sp", 8f, 30f),
                tickerDirection = direction,
                tickerLayout = layout,
                backgroundOpacity = number(branding, "background_opacity", 0f, 100f),
                cardBorderWidth = number(market, "card_border_width_dp", 0f, 6f),
                currencyCardHeight = number(market, "currency_card_height_dp", 30f, 90f),
                backgroundImageUrl = backgroundUrl
            )
        }
    }
}
