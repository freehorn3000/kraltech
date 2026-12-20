package dev.cluvex.zedsecure.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.toBitmap
import dev.cluvex.zedsecure.MainActivity
import dev.cluvex.zedsecure.R
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Account alerts (wallet top-up approved, volume low, account ended, panel notices).
 * They use their own channel with sound and vibration, separate from the silent
 * connection notification.
 */
object AlertNotifications {
    const val CHANNEL_ID = "zed_alerts"
    const val EXTRA_OPEN_NOTICES = "dev.cluvex.zedsecure.extra.OPEN_NOTICES"
    private const val BASE_ID = 3000
    private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            ctx.getString(R.string.alerts_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = ctx.getString(R.string.alerts_channel_desc)
            enableVibration(true)
            setShowBadge(true)
            // Default notification sound: do not call setSound(null, null) here.
        }
        nm.createNotificationChannel(channel)
    }

    fun post(ctx: Context, alertId: String, title: String, body: String, imageUrl: String = "") {
        createChannel(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val textOnly = builder(ctx, alertId, title, body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .build()
        runCatching { nm.notify(notificationId(alertId), textOnly) }
        // A notice with an image: fetch it off the main thread, then update the
        // same notification with the picture (expanded notification on Android).
        val url = imageUrl.trim()
        if (url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) {
            Thread {
                val bitmap = runCatching { downloadBitmap(url) }.getOrNull() ?: return@Thread
                val withImage = builder(ctx, alertId, title, body)
                    .setStyle(
                        NotificationCompat.BigPictureStyle()
                            .bigPicture(bitmap)
                            .setBigContentTitle(title)
                            .setSummaryText(body),
                    )
                    .build()
                runCatching { nm.notify(notificationId(alertId), withImage) }
            }.start()
        }
    }

    private fun builder(ctx: Context, alertId: String, title: String, body: String): NotificationCompat.Builder {
        val appIcon = runCatching {
            ctx.packageManager.getApplicationIcon(ctx.packageName)
                .toBitmap(128, 128)
        }.getOrNull()
        return NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_zed)
            .setLargeIcon(appIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setColor(0xFF2F6BFF.toInt())
            .setColorized(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openNotices(ctx, alertId))
    }

    /** Downloads the promo image with short timeouts and a size cap. */
    private fun downloadBitmap(url: String): Bitmap? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) return null
            val bytes = conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_IMAGE_BYTES) return null
                }
                out.toByteArray()
            }
            if (bytes.isEmpty()) return null
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    private fun notificationId(alertId: String): Int =
        BASE_ID + (alertId.hashCode() and 0x0FFF)

    private fun openNotices(ctx: Context, alertId: String): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            putExtra(EXTRA_OPEN_NOTICES, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            ctx,
            BASE_ID + (alertId.hashCode() and 0x0FFF),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
