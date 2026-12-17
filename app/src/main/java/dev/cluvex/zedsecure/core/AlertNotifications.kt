package dev.cluvex.zedsecure.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import dev.cluvex.zedsecure.MainActivity
import dev.cluvex.zedsecure.R

/**
 * Account alerts (wallet top-up approved, volume low, account ended, panel notices).
 * They use their own channel with sound and vibration, separate from the silent
 * connection notification.
 */
object AlertNotifications {
    const val CHANNEL_ID = "zed_alerts"
    const val EXTRA_OPEN_NOTICES = "dev.cluvex.zedsecure.extra.OPEN_NOTICES"
    private const val BASE_ID = 3000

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

    fun post(ctx: Context, alertId: String, title: String, body: String) {
        createChannel(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_zed)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFF5B2BB5.toInt())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openNotices(ctx, alertId))
            .build()
        runCatching { nm.notify(notificationId(alertId), notification) }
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
