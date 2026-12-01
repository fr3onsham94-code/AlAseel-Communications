package com.alaseel.communications

import org.json.JSONObject
import org.json.JSONArray
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.util.UUID
import java.net.HttpURLConnection
import java.net.URL

internal data class AdminSignInResult(val accessToken: String? = null, val refreshToken: String? = null, val expiresInSeconds: Int = 3600, val error: String? = null, val invalidSession: Boolean = false)
internal data class BookUploadResult(val url: String? = null, val error: String? = null)
internal data class DeviceCatalogSearchResult(val name: String, val slug: String, val brand: String = "", val detailJson: String)
internal data class DeviceImageSearchResult(val name: String, val imageUrl: String, val deviceId: String = "")

internal object RemoteAdmin {
    private const val PROJECT_URL = "https://dthlgsygegtuisnnfhpa.supabase.co"
    private const val PUBLISHABLE_KEY = "sb_publishable_MJfXGdXyx4cM_qOUX2sCcA__mR8VFiZ"

    fun signIn(email: String, password: String): AdminSignInResult {
        return try {
            val response = request(
                "$PROJECT_URL/auth/v1/token?grant_type=password",
                "POST",
                JSONObject().put("email", email).put("password", password).toString(),
                null
            )
            val json = JSONObject(response)
            val token = json.optString("access_token").takeIf { it.isNotBlank() }
                ?: return AdminSignInResult(error = json.optString("msg").ifBlank { json.optString("error_description", "بيانات الدخول غير صحيحة") })
            val user = json.optJSONObject("user")
            val role = user?.optJSONObject("app_metadata")?.optString("role")
            if (role != "admin") return AdminSignInResult(error = "هذا الحساب غير مخوّل كمدير. يجب تفعيل صلاحية المدير من Supabase.")
            val refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() }
                ?: return AdminSignInResult(error = "لم يرجع خادم الدخول رمز تجديد الجلسة")
            AdminSignInResult(accessToken = token, refreshToken = refreshToken, expiresInSeconds = json.optInt("expires_in", 3600).coerceAtLeast(60))
        } catch (e: Exception) {
            AdminSignInResult(error = e.message ?: "تعذر الاتصال بخدمة تسجيل الدخول")
        }
    }

    fun refreshSession(refreshToken: String): AdminSignInResult {
        return try {
            val response = request(
                "$PROJECT_URL/auth/v1/token?grant_type=refresh_token",
                "POST",
                JSONObject().put("refresh_token", refreshToken).toString(),
                null
            )
            val json = JSONObject(response)
            val token = json.optString("access_token").takeIf { it.isNotBlank() }
                ?: return AdminSignInResult(error = "لم يرجع خادم الدخول رمز الوصول")
            val nextRefresh = json.optString("refresh_token").takeIf { it.isNotBlank() }
                ?: return AdminSignInResult(error = "لم يرجع خادم الدخول رمز التجديد")
            val role = json.optJSONObject("user")?.optJSONObject("app_metadata")?.optString("role")
            if (role != "admin") return AdminSignInResult(error = "لم تعد صلاحية المدير فعالة لهذا الحساب", invalidSession = true)
            AdminSignInResult(accessToken = token, refreshToken = nextRefresh, expiresInSeconds = json.optInt("expires_in", 3600).coerceAtLeast(60))
        } catch (e: Exception) {
            val message = e.message ?: "تعذر الاتصال بخدمة تسجيل الدخول"
            val invalid = message.contains("invalid refresh", true) ||
                message.contains("refresh token", true) ||
                message.contains("session_not_found", true) ||
                message.contains("invalid_grant", true)
            AdminSignInResult(error = message, invalidSession = invalid)
        }
    }

    fun addAdmin(accessToken: String, email: String, password: String): String {
        return try {
            val response = request("$PROJECT_URL/functions/v1/add-app-admin", "POST",
                JSONObject().put("email", email.trim()).put("password", password).toString(), accessToken)
            val json = JSONObject(response)
            if (json.optBoolean("ok")) "تم إنشاء المدير الجديد بنجاح: ${json.optString("email")}"
            else json.optString("error").ifBlank { "تعذر إنشاء المدير" }
        } catch (e: Exception) {
            "تعذر إنشاء المدير: ${e.message ?: "تحقق من الاتصال"}"
        }
    }

    fun requestPasswordReset(email: String): String {
        return try {
            val redirect = java.net.URLEncoder.encode("alaseel://auth/reset", "UTF-8")
            request(
                "$PROJECT_URL/auth/v1/recover?redirect_to=$redirect",
                "POST",
                JSONObject().put("email", email).toString(),
                null
            )
            "إذا كان البريد مسجلاً، ستصلك رسالة استعادة. افتحها من نفس الهاتف."
        } catch (e: Exception) {
            "تعذر إرسال رسالة الاستعادة: ${e.message ?: "تحقق من الاتصال"}"
        }
    }

    fun updatePassword(accessToken: String, newPassword: String): String {
        return try {
            request(
                "$PROJECT_URL/auth/v1/user",
                "PUT",
                JSONObject().put("password", newPassword).toString(),
                accessToken
            )
            "تم تحديث كلمة المرور بنجاح. ارجع وسجّل الدخول."
        } catch (e: Exception) {
            "تعذر تحديث كلمة المرور: ${e.message ?: "حاول مجدداً"}"
        }
    }

    fun buildConfig(
        tickerDuration: Float, tickerHeight: Float, tickerFontSize: Float,
        tickerDirection: String, tickerLayout: String, tickerTopSpacing: Float, tickerSeparator: String, backgroundOpacity: Float,
        cardBorderWidth: Float, currencyCardHeight: Float, showTicker: Boolean, showHomeIntro: Boolean,
        homeGreeting: String, homeIntroTitle: String, homeIntroDescription: String,
        homeIntroTitleSize: Float, homeIntroDescriptionSize: Float, homeTopSpacing: Float, splashImageUrl: String = "", splashDurationSeconds: Int = 5,
        homePackages: List<HomePackage>, homePackageColumns: Int, applications: List<AppCatalogItem> = emptyList(), books: List<BookCatalogItem> = emptyList(),
        packageTitleFontSize: Float, packageDescriptionFontSize: Float,
        rectangleHeight: Float, rectangleImageSize: Float, rectangleTitleFontSize: Float, rectangleDescriptionFontSize: Float,
        rectangleShowImage: Boolean, rectangleTitleAlign: String, rectangleDescriptionAlign: String, rectangleClickable: Boolean,
        rechargeDollarRate: Double, orderWhatsapp: String, orderMessage: String, showOrderButton: Boolean,
        supportWhatsappNumber: String,
        supportButtonEnabled: Boolean, supportButtonPosition: String, supportButtonSize: Float, supportButtonGap: Float, supportButtonLabel: String, supportButtonIconUrl: String,
        bottomBarHeight: Float, bottomBarIconSize: Float, bottomBarLabelSize: Float, bottomBarItemSpacing: Float, bottomBarShowLabels: Boolean,
        promoOffers: List<PromoOffer> = emptyList(),\n        updateVersionCode: Int = 0, updateVersionName: String = "", forceUpdate: Boolean = false, updateReleaseNotes: String = "",\n        updateApkUrl: String = "https://github.com/fr3onsham94-code/AlAseel-Communications/releases/latest/download/alaseel-release.apk"\n    ): JSONObject = JSONObject()
        .put("ticker", JSONObject()
            .put("duration_seconds", tickerDuration.toInt())
            .put("height_dp", tickerHeight.toInt())
            .put("top_spacing_dp", tickerTopSpacing.toInt())
            .put("separator", tickerSeparator.trim().take(20))
            .put("font_size_sp", tickerFontSize.toInt())
            .put("direction", tickerDirection)
            .put("layout", tickerLayout)
            .put("visible", showTicker))
        .put("appearance", JSONObject()
            .put("background_opacity", backgroundOpacity.toInt())
            .put("card_border_width_dp", cardBorderWidth.toDouble())
            .put("currency_card_height_dp", currencyCardHeight.toInt())
            .put("show_home_intro", showHomeIntro)
            .put("home_greeting", homeGreeting.trim().take(80))
            .put("home_intro_title", homeIntroTitle.trim().take(80))
            .put("home_intro_description", homeIntroDescription.trim().take(180))
            .put("home_intro_title_size_sp", homeIntroTitleSize.toInt())
            .put("home_intro_description_size_sp", homeIntroDescriptionSize.toInt())
            .put("home_top_spacing_dp", homeTopSpacing.toInt().coerceIn(0, 120))
            .put("splash_image_url", splashImageUrl.trim().take(2048))
            .put("splash_duration_seconds", splashDurationSeconds.coerceIn(3, 50)))
        .put("promotions", JSONArray().apply { promoOffers.forEach { offer -> put(JSONObject().put("id", offer.id).put("title", offer.title.take(100)).put("text", offer.text.take(1000)).put("image_url", offer.imageUrl.take(2048)).put("enabled", offer.enabled).put("show_image", offer.showImage).put("show_order_button", offer.showOrderButton).put("image_shape", offer.imageShape).put("image_width_dp", offer.imageWidthDp.toInt()).put("image_height_dp", offer.imageHeightDp.toInt()).put("window_width_dp", offer.windowWidthDp.toInt()).put("window_height_dp", offer.windowHeightDp.toInt()).put("crop_image", offer.cropImage)) } })
        .put("recharge", JSONObject().put("dollar_rate_syp", rechargeDollarRate))
        .put("order_info", JSONObject().put("whatsapp_number", orderWhatsapp.trim()).put("extra_message", orderMessage.trim().take(300)).put("show_order_button", showOrderButton))
        .put("support_whatsapp_number", supportWhatsappNumber.filter { it.isDigit() }.take(24))
        .put("support_button", JSONObject()
            .put("enabled", supportButtonEnabled)
            .put("position", supportButtonPosition)
            .put("size_dp", supportButtonSize.toInt().coerceIn(40, 90))
            .put("gap_dp", supportButtonGap.toInt().coerceIn(8, 80))
            .put("label", supportButtonLabel.trim().take(12))
            .put("icon_url", supportButtonIconUrl.trim().takeIf { it.startsWith("https://") }?.take(2048).orEmpty()))
        .put("bottom_bar", JSONObject().put("height_dp", bottomBarHeight.toInt()).put("icon_size_dp", bottomBarIconSize.toInt()).put("label_size_sp", bottomBarLabelSize.toInt()).put("item_spacing_dp", bottomBarItemSpacing.toInt()).put("show_labels", bottomBarShowLabels))
        .put("applications", appsToJson(applications))
        .put("books", booksToJson(books))
        .put("home_packages", JSONObject()
            .put("columns", homePackageColumns.coerceIn(2, 4))
            .put("items", packagesToJson(homePackages))
            .put("title_font_size_sp", packageTitleFontSize.toInt())
            .put("description_font_size_sp", packageDescriptionFontSize.toInt())
            .put("rectangle_height_dp", rectangleHeight.toInt())
            .put("rectangle_image_size_dp", rectangleImageSize.toInt())
            .put("rectangle_title_font_size_sp", rectangleTitleFontSize.toInt())
            .put("rectangle_description_font_size_sp", rectangleDescriptionFontSize.toInt())
            .put("rectangle_show_image", rectangleShowImage)
            .put("rectangle_title_align", rectangleTitleAlign)
            .put("rectangle_description_align", rectangleDescriptionAlign)
            .put("rectangle_clickable", rectangleClickable))\n        .put("app_update", JSONObject()\n            .put("version_code", updateVersionCode.coerceAtLeast(0))\n            .put("version_name", updateVersionName.trim().take(40))\n            .put("force_update", forceUpdate)\n            .put("release_notes", updateReleaseNotes.trim().take(1000))\n            .put("apk_url", updateApkUrl.trim().takeIf { it.startsWith("https://github.com/fr3onsham94-code/AlAseel-Communications/releases/") }.orEmpty()))

    fun publish(accessToken: String, config: JSONObject): String {
        return try {
            val response = request(
                "$PROJECT_URL/functions/v1/publish-app-config",
                "POST",
                JSONObject().put("config", config).toString(),
                accessToken
            )
            val json = JSONObject(response)
            if (json.optBoolean("ok")) {
                "تم النشر بنجاح — رقم الإصدار ${json.optLong("version")}"
            } else {
                json.optString("error").ifBlank { "فشل نشر الإعدادات" }
            }
        } catch (e: Exception) {
            "تعذر النشر: ${e.message ?: "تحقق من الاتصال"}"
        }
    }



    /**
     * TechAPI is a public static JSON dump. Cache its compact smartphone index locally
     * for seven days; each selected model is then fetched by its stable slug.
     */
    fun searchTechDevices(context: Context, query: String): List<DeviceCatalogSearchResult> {
        val q = query.trim()
        require(q.length >= 2) { "اكتب حرفين على الأقل للبحث" }
        val cache = java.io.File(context.cacheDir, "techapi-smartphones-index.json")
        val indexText = if (cache.exists() && System.currentTimeMillis() - cache.lastModified() < 7L * 24 * 60 * 60 * 1000) {
            cache.readText(Charsets.UTF_8)
        } else {
            val connection = (URL("https://gettechapi.github.io/TechAPI/v1/smartphones/index.json").openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 90000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AlAseel-Communications/1.0")
            }
            try {
                if (connection.responseCode !in 200..299) throw IllegalStateException("تعذر تحميل فهرس الأجهزة من TechAPI (HTTP ${connection.responseCode})")
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.also { cache.writeText(it, Charsets.UTF_8) }
            } finally { connection.disconnect() }
        }
        val results = JSONObject(indexText).optJSONArray("results") ?: JSONArray()
        val matches = ArrayList<DeviceCatalogSearchResult>()
        val normalized = q.lowercase()
        val brandWords = setOf("samsung", "apple", "xiaomi", "redmi", "poco", "oppo", "vivo", "huawei", "honor", "realme", "oneplus", "motorola", "nokia", "google", "sony", "tecno", "infinix", "asus", "lenovo", "zte", "nothing", "meizu", "htc", "lg", "tcl", "itel", "iqoo", "nubia")
        val tokens = normalized.split(Regex("\\s+")).filter { it.isNotBlank() && it !in brandWords }
        require(tokens.isNotEmpty()) { "اكتب اسم الموديل بعد اسم الشركة، مثل Galaxy A56" }
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val name = item.optString("name")
            val slug = item.optString("slug")
            if (name.isBlank() || slug.isBlank()) continue
            val searchable = "$name ${slug.replace('-', ' ')}"
            val tokensMatch = tokens.all { token -> searchable.contains(token, true) }
            if (tokensMatch) {
                matches.add(DeviceCatalogSearchResult(name, slug, item.optString("brand"), ""))
                if (matches.size >= 20) break
            }
        }
        return matches
    }

    fun fetchTechDeviceDetail(slug: String): DeviceCatalogSearchResult {
        require(slug.matches(Regex("[a-z0-9-]{1,160}"))) { "معرّف الجهاز غير صالح" }
        val detailUrl = "https://gettechapi.github.io/TechAPI/v1/smartphones/$slug/index.json"
        val connection = (URL(detailUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 25000
            setRequestProperty("Accept", "application/json")
        }
        val detail = try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("تعذر جلب مواصفات الجهاز (HTTP ${connection.responseCode})")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { connection.disconnect() }
        val json = JSONObject(detail)
        return DeviceCatalogSearchResult(json.optString("name"), slug, json.optJSONObject("brand")?.optString("name").orEmpty(), detail)
    }

    fun uploadDeviceImage(imageDataUri: String, deviceSlug: String, accessToken: String): String {
        val response = request(
            "$PROJECT_URL/functions/v1/device-catalog",
            "POST",
            JSONObject().put("image_b64", imageDataUri).put("device_slug", deviceSlug).toString(),
            accessToken
        )
        val json = JSONObject(response)
        if (!json.optBoolean("ok")) throw IllegalStateException(json.optString("error").ifBlank { "تعذر حفظ صورة الجهاز" })
        return json.optString("image_url").takeIf { it.startsWith("https://") }
            ?: throw IllegalStateException("لم يرجع التخزين رابط الصورة")
    }

    fun searchMobileDeviceImages(context: Context, query: String, accessToken: String): List<DeviceImageSearchResult> {
        val normalizedQuery = query.trim()
        val cacheFile = java.io.File(context.cacheDir, "mobileapi-images-${normalizedQuery.lowercase().hashCode()}.json")
        val body = if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() < 30L * 24 * 60 * 60 * 1000) {
            cacheFile.readText(Charsets.UTF_8)
        } else {
            val encoded = java.net.URLEncoder.encode(normalizedQuery, "UTF-8")
            val connection = (URL("$PROJECT_URL/functions/v1/device-catalog?name=$encoded").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("apikey", PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                val response = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val message = runCatching { JSONObject(response).optString("error") }.getOrDefault("")
                    throw IllegalStateException(message.ifBlank { "تعذر البحث عن الصور (HTTP $code)" })
                }
                cacheFile.writeText(response, Charsets.UTF_8)
                response
            } finally { connection.disconnect() }
        }
        val root = JSONObject(body)
        val array = root.optJSONArray("results") ?: root.optJSONArray("devices") ?: root.optJSONArray("data") ?: JSONArray()
        return (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            var image = item.optString("image_url").ifBlank { item.optString("thumbnail_url") }
            if (image.isBlank()) {
                val encoded = item.optString("image_b64")
                if (encoded.isNotBlank()) image = "data:image/jpeg;base64," + encoded
            }
            if (!image.startsWith("https://") && !image.startsWith("data:image/")) return@mapNotNull null
            DeviceImageSearchResult(item.optString("name").ifBlank { item.optString("model_name", normalizedQuery) }, image, item.optString("id"))
        }
    }

    fun uploadBook(context: Context, uri: Uri, accessToken: String, sectionId: String): BookUploadResult {
        return try {
            val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }.orEmpty()
            val extension = displayName.substringAfterLast('.', "").lowercase()
            if (extension !in setOf("pdf", "epub")) return BookUploadResult(error = "اختَر ملف PDF أو EPUB فقط")
            val mime = if (extension == "pdf") "application/pdf" else "application/epub+zip"
            val section = sectionId.ifBlank { "root" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val objectPath = "$section/${UUID.randomUUID()}.$extension"
            val connection = (URL("$PROJECT_URL/storage/v1/object/books/$objectPath").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 120000
                doOutput = true
                setChunkedStreamingMode(64 * 1024)
                setRequestProperty("apikey", PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", mime)
                setRequestProperty("x-upsert", "true")
                setRequestProperty("cache-control", "public, max-age=3600")
            }
            try {
                val input = context.contentResolver.openInputStream(uri) ?: return BookUploadResult(error = "تعذر قراءة الملف من الجهاز")
                var total = 0L
                input.use { source ->
                    connection.outputStream.use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = source.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > 50L * 1024L * 1024L) throw IllegalArgumentException("حجم الكتاب أكبر من 50 ميغابايت")
                            output.write(buffer, 0, count)
                        }
                    }
                }
                if (total == 0L) throw IllegalArgumentException("الملف فارغ")
                val code = connection.responseCode
                val body = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val message = runCatching {
                        val json = JSONObject(body)
                        json.optString("message").ifBlank { json.optString("error").ifBlank { json.optString("statusCode") } }
                    }.getOrDefault("")
                    throw IllegalStateException(message.ifBlank { "فشل رفع الملف (HTTP $code)" })
                }
                BookUploadResult(url = "$PROJECT_URL/storage/v1/object/public/books/$objectPath")
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            BookUploadResult(error = e.message ?: "تعذر رفع الكتاب")
        }
    }

    private fun request(url: String, method: String, body: String, bearer: String?): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("apikey", PUBLISHABLE_KEY)
            bearer?.let { setRequestProperty("Authorization", "Bearer $it") }
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: "{}"
            if (connection.responseCode !in 200..299) {
                val message = try { JSONObject(text).optString("msg").ifBlank { JSONObject(text).optString("message").ifBlank { JSONObject(text).optString("error_description").ifBlank { JSONObject(text).optString("error") } } } } catch (_: Exception) { "" }
                throw IllegalStateException(message.ifBlank { "HTTP ${connection.responseCode}" })
            }
            text
        } finally {
            connection.disconnect()
        }
    }
}
