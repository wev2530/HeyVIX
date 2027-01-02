
package com.vix.heyvix

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import org.json.JSONObject

class VixMessagingService : FirebaseMessagingService() {

    companion object {
        const val CHANNEL_ID = "vix_announcements"

        private val executor = Executors.newSingleThreadExecutor()

        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "VIX Notifications",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Announcements and important VIX updates"
                }

                val manager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE)
                        as NotificationManager

                manager.createNotificationChannel(channel)
            }
        }

        fun registerToken(context: Context, token: String) {
            val appContext = context.applicationContext

            executor.execute {
                try {
                    val accessToken =
                        SupabaseAuth.accessToken(appContext) ?: return@execute

                    val connection = URL(
                        SupabaseConfig.URL + "/functions/v1/vix-push"
                    ).openConnection() as HttpURLConnection

                    try {
                        connection.requestMethod = "POST"
                        connection.connectTimeout = 15000
                        connection.readTimeout = 15000
                        connection.doOutput = true

                        connection.setRequestProperty(
                            "Content-Type",
                            "application/json"
                        )
                        connection.setRequestProperty(
                            "apikey",
                            SupabaseConfig.PUBLISHABLE_KEY
                        )
                        connection.setRequestProperty(
                            "Authorization",
                            "Bearer $accessToken"
                        )

                        val body = JSONObject()
                            .put("action", "register")
                            .put("token", token)
                            .put("platform", "android")
                            .put("device_label", Build.MODEL)
                            .toString()

                        connection.outputStream.use {
                            it.write(body.toByteArray(StandardCharsets.UTF_8))
                        }

                        connection.responseCode
                    } finally {
                        connection.disconnect()
                    }
                } catch (_: Exception) {
                    // A later app launch or token refresh can retry.
                }
            }
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        registerToken(this, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "VIX Notification"

        val body = message.notification?.body
            ?: message.data["message"]
            ?: "You have a new VIX notification."

        createChannel(this)

        val isBugReport =
            message.data["type"] == "vix_bug_report"

        val intent = Intent(
            this,
            SplashActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP

            if (isBugReport) {
                putExtra("open_admin_reports", true)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            if (isBugReport) 1002 else 1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(
                System.currentTimeMillis().toInt(),
                notification
            )
        } catch (_: SecurityException) {
            // Notification permission has not been granted.
        }
    }
}
