package com.alaseel.communications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

internal object PushNotifications {
    private const val PROJECT_URL = "https://dthlgsygegtuisnnfhpa.supabase.co"
    private const val PUBLISHABLE_KEY = "sb_publishable_MJfXGdXyx4cM_qOUX2sCcA__mR8VFiZ"
    private const val FUNCTION_URL = "$PROJECT_URL/functions/v1/push-notifications"
    private const val CHANNEL_ID = "alaseel_notifications"
    private const val PREFS = "alaseel_push"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "إشعارات الأصيل",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات الباقات والعروض والتحديثات"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun registerCurrent(context: Context, role: String, accessToken: String? = null) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result ?: return@addOnCompleteListener
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val alreadyRegistered = prefs.getString("registered_token", null) == token &&
                    prefs.getString("registered_role", null) == role
                if (alreadyRegistered) return@addOnCompleteListener
                Thread {
                    if (role == "admin" && prefs.getString("registered_role", null) == "customer") {
                        unregisterCurrent(context, "customer", null)
                    }
                    if (registerToken(context, token, role, accessToken)) {
                        prefs.edit()
                            .putString("registered_token", token)
                            .putString("registered_role", role)
                            .apply()
                    }
                }.start()
            }
        }
    }

    fun sendToCustomers(accessToken: String, title: String, body: String, imageUrl: String, category: String, screen: String): String {
        val payload = JSONObject()
            .put("action", "send_customers")
            .put("title", title)
            .put("body", body)
            .put("image_url", imageUrl)
            .put("category", category)
            .put("screen", screen)
        val result = callFunctionResult(payload, accessToken)
        if (result?.optBoolean("ok") == true) {
            return "تم الإرسال: ${result.optInt("sent")} جهاز، وفشل ${result.optInt("failed")}."
        }
        return result?.optString("error")?.ifBlank { "تعذر إرسال الإشعار" } ?: "تعذر الاتصال بخدمة الإشعارات"
    }

    fun unregisterCurrent(context: Context, role: String, accessToken: String?): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val token = prefs.getString("registered_token", null) ?: return true
        val installationId = installationId(context)
        val payload = JSONObject()
            .put("action", "unregister_device")
            .put("fcm_token", token)
            .put("installation_id", installationId)
            .put("device_role", role)
        val success = callFunction(payload, accessToken)
        if (success) {
            prefs.edit().remove("registered_token").remove("registered_role").apply()
        }
        return success
    }

    fun handleNewToken(context: Context, token: String) {
        Thread {
            val refreshToken = AdminSessionStore.load(context)
            if (refreshToken != null) {
                val refreshed = RemoteAdmin.refreshSession(refreshToken)
                if (refreshed.accessToken != null && refreshed.refreshToken != null) {
                    AdminSessionStore.save(context, refreshed.refreshToken)
                    if (registerToken(context, token, "admin", refreshed.accessToken)) {
                        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                            .putString("registered_token", token)
                            .putString("registered_role", "admin")
                            .apply()
                    }
                    return@Thread
                }
            }
            if (registerToken(context, token, "customer", null)) {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("registered_token", token)
                    .putString("registered_role", "customer")
                    .apply()
            }
        }.start()
    }

    private fun registerToken(context: Context, token: String, role: String, accessToken: String?): Boolean {
        val payload = JSONObject()
            .put("action", "register_device")
            .put("fcm_token", token)
            .put("installation_id", installationId(context))
            .put("device_role", role)
        return callFunction(payload, accessToken)
    }

    private fun installationId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString("installation_id", null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString("installation_id", created).apply()
        return created
    }

    private fun callFunction(payload: JSONObject, accessToken: String?): Boolean {
        return callFunctionResult(payload, accessToken)?.optBoolean("ok") == true
    }

    private fun callFunctionResult(payload: JSONObject, accessToken: String?): JSONObject? {
        return try {
            val connection = (URL(FUNCTION_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("apikey", PUBLISHABLE_KEY)
                accessToken?.let { setRequestProperty("Authorization", "Bearer $it") }
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            try {
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code in 200..299) JSONObject(response) else runCatching { JSONObject(response) }.getOrNull()
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun showNotification(context: Context, title: String, body: String, screen: String?) {
        createNotificationChannel(context)
        val safeScreen = when (screen) {
            "packages", "exchange" -> screen
            else -> "home"
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_screen", safeScreen)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "الأصيل للاتصالات" })
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(Notification.PRIORITY_HIGH)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}

class AlAseelMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        PushNotifications.handleNewToken(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"].orEmpty()
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        if (title.isNotBlank() || body.isNotBlank()) {
            PushNotifications.showNotification(
                applicationContext,
                title,
                body,
                message.data["screen"]
            )
        }
    }
}
