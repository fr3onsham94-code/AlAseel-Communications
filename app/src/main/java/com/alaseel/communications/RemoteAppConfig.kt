package com.alaseel.communications

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Read-only remote presentation settings.
 * Local user preferences remain authoritative and are never overwritten here.
 */
internal data class RemoteAppConfig(
    val tickerDuration: Float? = null,
    val tickerHeight: Float? = null,
    val tickerTopSpacing: Float? = null,
    val tickerSeparator: String? = null,
    val tickerFontSize: Float? = null,
    val tickerDirection: String? = null,
    val tickerLayout: String? = null,
    val backgroundOpacity: Float? = null,
    val cardBorderWidth: Float? = null,
    val currencyCardHeight: Float? = null,
    val showTicker: Boolean? = null,
    val showHomeIntro: Boolean? = null,
    val homeGreeting: String? = null,
    val homeIntroTitle: String? = null,
    val homeIntroDescription: String? = null,
    val homeIntroTitleSize: Float? = null,
    val homeIntroDescriptionSize: Float? = null,
    val homeTopSpacing: Float? = null,
    val splashImageUrl: String? = null,
    val splashDurationSeconds: Int? = null,
    val promoOffers: List<PromoOffer>? = null,
    val backgroundImageUrl: String? = null,
    val homePackages: List<HomePackage>? = null,
    val applications: List<AppCatalogItem>? = null,
    val books: List<BookCatalogItem>? = null,
    val homePackageColumns: Int? = null,
    val packageTitleFontSize: Float? = null, val packageDescriptionFontSize: Float? = null,
    val rectangleHeight: Float? = null, val rectangleImageSize: Float? = null,
    val rectangleTitleFontSize: Float? = null, val rectangleDescriptionFontSize: Float? = null,
    val rectangleShowImage: Boolean? = null, val rectangleTitleAlign: String? = null, val rectangleDescriptionAlign: String? = null, val rectangleClickable: Boolean? = null,
    val rechargeDollarRate: Double? = null, val orderWhatsapp: String? = null, val orderMessage: String? = null, val showOrderButton: Boolean? = null,
    val supportWhatsappNumber:String?=null,
    val supportButtonEnabled:Boolean?=null, val supportButtonPosition:String?=null, val supportButtonSize:Float?=null, val supportButtonGap:Float?=null, val supportButtonLabel:String?=null, val supportButtonIconUrl:String?=null,
    val bottomBarHeight:Float?=null,val bottomBarIconSize:Float?=null,val bottomBarLabelSize:Float?=null,val bottomBarItemSpacing:Float?=null,val bottomBarShowLabels:Boolean?=null,
    val updateVersionCode: Int? = null,
    val updateVersionName: String? = null,
    val forceUpdate: Boolean? = null,
    val updateReleaseNotes: String? = null,
    val updateApkUrl: String? = null
) {
    companion object {
        private const val PROJECT_URL = "https://dthlgsygegtuisnnfhpa.supabase.co"
        private const val PUBLISHABLE_KEY = "sb_publishable_MJfXGdXyx4cM_qOUX2sCcA__mR8VFiZ"
        private const val CONFIG_URL =
            "$PROJECT_URL/rest/v1/app_remote_config?id=eq.main&select=config,version,updated_at"
        private const val PREFS_NAME = "alaseel_remote_config"
        private const val CACHE_KEY = "last_valid_config"

        fun load(context: Context): RemoteAppConfig {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            val downloaded = try {
                downloadConfig()
            } catch (_: Exception) {
                null
            }

            if (downloaded != null) {
                prefs.edit().putString(CACHE_KEY, downloaded.toString()).apply()
                return parse(downloaded)
            }

            val cached = prefs.getString(CACHE_KEY, null) ?: return RemoteAppConfig()
            return try {
                parseCache(JSONObject(cached))
            } catch (_: Exception) {
                RemoteAppConfig()
            }
        }

        private fun downloadConfig(): JSONObject? {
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
                val rows = JSONArray(body)
                if (rows.length() == 0) return null
                val row = rows.optJSONObject(0) ?: return null
                val config = row.optJSONObject("config") ?: return null
                val version = row.optLong("version", 0L)
                if (version <= 0L || config.length() == 0) return null

                // Preserve the database metadata alongside the configuration in the local cache.
                JSONObject()
                    .put("config", config)
                    .put("version", version)
                    .put("updated_at", row.optString("updated_at", ""))
                    .takeIf { parseConfig(config).hasUsableValues() }
            } finally {
                connection.disconnect()
            }
        }

        private fun parseCache(cache: JSONObject): RemoteAppConfig {
            val config = cache.optJSONObject("config") ?: return RemoteAppConfig()
            return parseConfig(config)
        }

        private fun parse(root: JSONObject): RemoteAppConfig {
            val config = root.optJSONObject("config") ?: return RemoteAppConfig()
            return parseConfig(config)
        }

        private fun parseConfig(config: JSONObject): RemoteAppConfig {
            val branding = config.optJSONObject("branding") ?: JSONObject()
            val ticker = config.optJSONObject("ticker") ?: JSONObject()
            val appearance = config.optJSONObject("appearance") ?: JSONObject()
            // Accept the earlier market section name for compatibility with a draft config.
            val market = config.optJSONObject("market") ?: JSONObject()
            val packagesSection = config.optJSONObject("home_packages") ?: JSONObject()
            val rechargeSection = config.optJSONObject("recharge") ?: JSONObject()
            val orderSection = config.optJSONObject("order_info") ?: JSONObject()
            val bottomBar = config.optJSONObject("bottom_bar") ?: JSONObject()
            val supportButton = config.optJSONObject("support_button") ?: JSONObject()
            val appUpdate = config.optJSONObject("app_update") ?: JSONObject()
            val promotionsArray = config.optJSONArray("promotions")
            val packagesArray = packagesSection.optJSONArray("items")

            fun number(source: JSONObject, key: String, min: Float, max: Float): Float? {
                if (!source.has(key) || source.isNull(key)) return null
                val value = source.optDouble(key, Double.NaN).toFloat()
                return value.takeIf { it.isFinite() && it in min..max }
            }

            val direction = ticker.optString("direction").takeIf {
                it == "من اليسار لليمين" || it == "من اليمين لليسار"
            }
            val layout = ticker.optString("layout").takeIf {
                it in setOf("العلم ثم السعرين", "السعرين ثم العلم", "سعر ثم العلم ثم سعر")
            }
            val separator = ticker.optString("separator").takeIf { it.isNotBlank() && it.length <= 20 }
            val backgroundUrl = branding.optString("background_image_url")
                .takeIf { it.startsWith("https://") && it.length <= 2048 }

            return RemoteAppConfig(
                tickerDuration = number(ticker, "duration_seconds", 8f, 40f),
                tickerHeight = number(ticker, "height_dp", 36f, 70f),
                tickerTopSpacing = number(ticker, "top_spacing_dp", 0f, 80f),
                tickerSeparator = separator,
                tickerFontSize = number(ticker, "font_size_sp", 10f, 20f),
                tickerDirection = direction,
                tickerLayout = layout,
                backgroundOpacity = number(appearance, "background_opacity", 0f, 100f)
                    ?: number(branding, "background_opacity", 0f, 100f),
                cardBorderWidth = number(appearance, "card_border_width_dp", 0.5f, 4f)
                    ?: number(market, "card_border_width_dp", 0.5f, 4f),
                currencyCardHeight = number(appearance, "currency_card_height_dp", 30f, 90f)
                    ?: number(market, "currency_card_height_dp", 30f, 90f),
                showTicker = ticker.optBoolean("visible").takeIf { ticker.has("visible") },
                showHomeIntro = appearance.optBoolean("show_home_intro").takeIf { appearance.has("show_home_intro") },
                homeGreeting = appearance.optString("home_greeting").takeIf { appearance.has("home_greeting") }?.take(80),
                homeIntroTitle = appearance.optString("home_intro_title").takeIf { appearance.has("home_intro_title") }?.take(80),
                homeIntroDescription = appearance.optString("home_intro_description").takeIf { appearance.has("home_intro_description") }?.take(180),
                homeIntroTitleSize = number(appearance, "home_intro_title_size_sp", 18f, 40f),
                homeIntroDescriptionSize = number(appearance, "home_intro_description_size_sp", 12f, 24f),
                homeTopSpacing = number(appearance, "home_top_spacing_dp", 0f, 120f),
                splashImageUrl = appearance.optString("splash_image_url").trim().takeIf { it.startsWith("https://") }?.take(2048),
                splashDurationSeconds = appearance.optInt("splash_duration_seconds", 5).takeIf { appearance.has("splash_duration_seconds") }?.coerceIn(3, 50),
                promoOffers = promotionsArray?.let { array -> (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.let { item -> PromoOffer(id = item.optString("id").ifBlank { "promo-$index" }, title = item.optString("title").take(100), text = item.optString("text").take(1000), imageUrl = item.optString("image_url").takeIf { it.startsWith("https://") }?.take(2048).orEmpty(), enabled = item.optBoolean("enabled"), showImage = item.optBoolean("show_image", true), showOrderButton = item.optBoolean("show_order_button", true), imageShape = item.optString("image_shape", "مربعة"), imageWidthDp = item.optInt("image_width_dp", 240).toFloat().coerceIn(80f, 340f), imageHeightDp = item.optInt("image_height_dp", 180).toFloat().coerceIn(80f, 360f), windowWidthDp = item.optInt("window_width_dp", 320).toFloat().coerceIn(260f, 380f), windowHeightDp = item.optInt("window_height_dp", 460).toFloat().coerceIn(300f, 650f), cropImage = item.optBoolean("crop_image")) } } },
                backgroundImageUrl = backgroundUrl,
                homePackages = packagesArray?.let { packagesFromJson(it) },
                applications = config.optJSONArray("applications")?.let { appsFromJson(it) },
                books = config.optJSONArray("books")?.let { booksFromJson(it) },
                homePackageColumns = packagesSection.optInt("columns", 3).takeIf { packagesSection.has("columns") && it in 2..4 },
                packageTitleFontSize = number(packagesSection, "title_font_size_sp", 10f, 28f),
                packageDescriptionFontSize = number(packagesSection, "description_font_size_sp", 8f, 22f),
                rectangleHeight = number(packagesSection, "rectangle_height_dp", 5f, 500f),
                rectangleImageSize = number(packagesSection, "rectangle_image_size_dp", 55f, 180f),
                rectangleTitleFontSize = number(packagesSection, "rectangle_title_font_size_sp", 10f, 28f),
                rectangleDescriptionFontSize = number(packagesSection, "rectangle_description_font_size_sp", 8f, 22f),
                rectangleShowImage = packagesSection.optBoolean("rectangle_show_image").takeIf { packagesSection.has("rectangle_show_image") },
                rectangleTitleAlign = packagesSection.optString("rectangle_title_align").takeIf { it in setOf("يمين", "وسط", "يسار") },
                rectangleDescriptionAlign = packagesSection.optString("rectangle_description_align").takeIf { it in setOf("يمين", "وسط", "يسار") },
                rectangleClickable = packagesSection.optBoolean("rectangle_clickable").takeIf { packagesSection.has("rectangle_clickable") },
                rechargeDollarRate = rechargeSection.optDouble("dollar_rate_syp", Double.NaN).takeIf { it.isFinite() && it > 0.0 },
                orderWhatsapp = orderSection.optString("whatsapp_number").takeIf { it.isNotBlank() }?.take(24),
                orderMessage = orderSection.optString("extra_message").takeIf { it.isNotBlank() }?.take(300),
                showOrderButton = orderSection.optBoolean("show_order_button").takeIf { orderSection.has("show_order_button") },
                supportWhatsappNumber=config.optString("support_whatsapp_number").filter { it.isDigit() }.takeIf { it.length in 8..24 },
                supportButtonEnabled=supportButton.optBoolean("enabled").takeIf { supportButton.has("enabled") },
                supportButtonPosition=supportButton.optString("position").takeIf { it in setOf("أسفل اليمين", "أسفل اليسار", "أعلى اليمين", "أعلى اليسار") },
                supportButtonSize=number(supportButton,"size_dp",40f,90f),
                supportButtonGap=number(supportButton,"gap_dp",8f,80f),
                supportButtonLabel=supportButton.optString("label").takeIf { supportButton.has("label") }?.take(12),
                supportButtonIconUrl=supportButton.optString("icon_url").takeIf { supportButton.has("icon_url") && (it.isBlank() || it.startsWith("https://")) }?.take(2048),
                bottomBarHeight=number(bottomBar,"height_dp",64f,110f),
                bottomBarIconSize=number(bottomBar,"icon_size_dp",16f,34f),
                bottomBarLabelSize=number(bottomBar,"label_size_sp",8f,16f),
                bottomBarItemSpacing=number(bottomBar,"item_spacing_dp",0f,10f),
                bottomBarShowLabels=bottomBar.optBoolean("show_labels").takeIf{bottomBar.has("show_labels")},
                updateVersionCode=appUpdate.optInt("version_code", 0).takeIf { appUpdate.has("version_code") && it > 0 },
                updateVersionName=appUpdate.optString("version_name").takeIf { it.isNotBlank() }?.take(40),
                forceUpdate=appUpdate.optBoolean("force_update").takeIf { appUpdate.has("force_update") },
                updateReleaseNotes=appUpdate.optString("release_notes").takeIf { appUpdate.has("release_notes") }?.take(1000),
                updateApkUrl=appUpdate.optString("apk_url").takeIf { it.startsWith("https://github.com/fr3onsham94-code/AlAseel-Communications/releases/") }?.take(2048)
            )
        }

        private fun RemoteAppConfig.hasUsableValues(): Boolean =
            tickerDuration != null || promoOffers != null || tickerHeight != null || tickerFontSize != null ||
                tickerDirection != null || tickerLayout != null || tickerTopSpacing != null || tickerSeparator != null || splashImageUrl != null || splashDurationSeconds != null ||
                backgroundOpacity != null || cardBorderWidth != null ||
                currencyCardHeight != null || showTicker != null || showHomeIntro != null || homeGreeting != null || homeIntroTitle != null || homeIntroDescription != null || homeIntroTitleSize != null || homeIntroDescriptionSize != null || homeTopSpacing != null || backgroundImageUrl != null || homePackages != null || applications != null || books != null || homePackageColumns != null || packageTitleFontSize != null || packageDescriptionFontSize != null || rectangleHeight != null || rectangleImageSize != null || rectangleTitleFontSize != null || rectangleDescriptionFontSize != null || rectangleShowImage != null || rectangleTitleAlign != null || rectangleDescriptionAlign != null || rectangleClickable != null || rechargeDollarRate != null || orderWhatsapp != null || orderMessage != null || showOrderButton != null || supportWhatsappNumber!=null || supportButtonEnabled!=null || supportButtonPosition!=null || supportButtonSize!=null || supportButtonGap!=null || supportButtonLabel!=null || supportButtonIconUrl!=null || bottomBarHeight!=null || bottomBarIconSize!=null || bottomBarLabelSize!=null || bottomBarItemSpacing!=null || bottomBarShowLabels!=null || updateVersionCode!=null || updateVersionName!=null || forceUpdate!=null || updateReleaseNotes!=null || updateApkUrl!=null
    }
}
