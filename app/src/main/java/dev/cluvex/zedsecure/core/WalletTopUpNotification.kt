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
import dev.cluvex.zedsecure.MainActivity
import dev.cluvex.zedsecure.R

/**
 * Two-state promotional notification for topping up the wallet.
 *
 * Collapsed: a compact card with the promo image as a thumbnail (large icon).
 * Expanded: the same notification with the full promo image (BigPictureStyle).
 * Both states share one notification id, so opening/closing it never creates a
 * second notification.
 */
object WalletTopUpNotification {
    const val CHANNEL_ID = "zed_wallet_promo"
    const val NOTIFICATION_ID = 0x57A1
    const val EXTRA_OPEN_WALLET = "dev.cluvex.zedsecure.extra.OPEN_WALLET"

    @Volatile
    private var cached: Bitmap? = null

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "شارژ کیف پول",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "پیشنهاد شارژ کیف پول و تمدید خودکار"
            setShowBadge(true)
        }
        nm.createNotificationChannel(channel)
    }

    private fun fullBitmap(ctx: Context): Bitmap {
        cached?.let { return it }
        val bmp = BitmapFactory.decodeResource(ctx.resources, R.drawable.wallet_topup_promo)
        cached = bmp
        return bmp
    }

    private fun thumbnail(full: Bitmap): Bitmap {
        val side = minOf(full.width, full.height)
        val x = (full.width - side) / 2
        val y = (full.height - side) / 2
        val cropped = Bitmap.createBitmap(full, x, y, side, side)
        return Bitmap.createScaledBitmap(cropped, 256, 256, true)
    }

    fun post(ctx: Context) {
        createChannel(ctx)
        val app = ctx.applicationContext
        val nm = app.getSystemService(NotificationManager::class.java) ?: return
        val full = fullBitmap(app)
        val thumb = thumbnail(full)

        val intent = Intent(app, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            putExtra(EXTRA_OPEN_WALLET, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        val pending = PendingIntent.getActivity(
            app,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_zed)
            .setContentTitle("💰 کیف پولت رو شارژ کن!")
            .setContentText("تمدید خودکار اشتراک، بدون نگرانی از اتمام اعتبار.")
            .setLargeIcon(thumb)
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(full)
                    .bigLargeIcon(null as Bitmap?),
            )
            .setColor(0xFF5B2BB5.toInt())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_PROMO)
            .setContentIntent(pending)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    fun show(ctx: Context) = post(ctx)

    /**
     * Shows the promo at most once per local day and only when notifications are allowed.
     * Called from the background alert job and from the account dashboard.
     */
    fun showDaily(ctx: Context) {
        val app = ctx.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        if (!androidx.core.app.NotificationManagerCompat.from(app).areNotificationsEnabled()) return
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val day = dayKey()
        if (prefs.getString(KEY_DAY, null) == day) return
        post(app)
        prefs.edit().putString(KEY_DAY, day).apply()
    }

    private fun dayKey(): String {
        val cal = java.util.Calendar.getInstance()
        return cal.get(java.util.Calendar.YEAR).toString() + "-" + cal.get(java.util.Calendar.DAY_OF_YEAR).toString()
    }

    private const val PREFS = "zed_wallet_promo"
    private const val KEY_DAY = "last_day"
}