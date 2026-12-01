package com.alaseel.communications

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal object AppUpdater {
    private const val EXPECTED_PACKAGE = "com.alaseel.communications"
    private const val MAX_APK_BYTES = 180L * 1024L * 1024L

    fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(activity: Activity) {
        if (Build.VERSION.SDK_INT >= 26) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${activity.packageName}")
            )
            activity.startActivity(intent)
        }
    }

    suspend fun downloadAndInstall(activity: Activity, apkUrl: String, expectedVersionCode: Int): String? = withContext(Dispatchers.IO) {
        if (!apkUrl.startsWith("https://github.com/fr3onsham94-code/AlAseel-Communications/releases/")) {
            return@withContext "رابط التحديث غير موثوق"
        }
        val connection = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 90000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AlAseel-Communications-Updater")
        }
        val apk = File(activity.cacheDir, "alaseel-update.apk")
        try {
            if (connection.responseCode !in 200..299) return@withContext "تعذر تنزيل التحديث (HTTP ${connection.responseCode})"
            val length = connection.contentLengthLong
            if (length > MAX_APK_BYTES) return@withContext "حجم ملف التحديث غير مقبول"
            connection.inputStream.use { input ->
                apk.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_APK_BYTES) throw IllegalStateException("حجم ملف التحديث أكبر من المسموح")
                        output.write(buffer, 0, count)
                    }
                }
            }
        } catch (e: Exception) {
            apk.delete()
            return@withContext "فشل تنزيل التحديث: ${e.message ?: "تحقق من الإنترنت"}"
        } finally {
            connection.disconnect()
        }

        val packageInfo = activity.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
        val archiveVersionCode = if (Build.VERSION.SDK_INT >= 28) packageInfo?.longVersionCode else packageInfo?.versionCode?.toLong()
        if (packageInfo?.packageName != EXPECTED_PACKAGE || archiveVersionCode == null || archiveVersionCode < expectedVersionCode.toLong()) {
            apk.delete()
            return@withContext "ملف التحديث لا يطابق رقم الإصدار المطلوب"
        }

        try {
            val uri = FileProvider.getUriForFile(
                activity,
                "${activity.packageName}.fileprovider",
                apk
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) { activity.startActivity(installIntent) }
            null
        } catch (e: Exception) {
            "تعذر فتح مثبت أندرويد: ${e.message ?: "حاول مجدداً"}"
        }
    }
}
