package com.example.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.models.AcademyNotification

object AcademyNotificationHelper {
    const val CHANNEL_ID = "hqa_live_alerts_v2"
    private const val LEGACY_CHANNEL_ID = "hqa_live_alerts"
    private const val CHANNEL_NAME = "Hafiz Quran Academy Live Alerts"
    private const val CHANNEL_DESC =
        "Real-time mobile alerts for Notices, Online Classes, Attendance, Daily Logs, Exam Marks, Fees & Leaves"
    private const val SYNC_JOB_ID = 4108
    private const val SYNC_INTERVAL_MS = 15L * 60L * 1000L

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    enableLights(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(soundUri, audioAttrs)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSystemNotification(context: Context, notification: AcademyNotification) {
        ensureNotificationChannel(context)
        if (!hasPostNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(
            context,
            notification.id.hashCode(),
            launchIntent,
            pendingFlags
        )

        val largeLogo = getRoundedLogoLargeIcon(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_academy)
            .setContentTitle(notification.title)
            .setContentText(notification.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
            .setSubText("Hafiz Quran Academy • ${notification.category.displayLabel}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setShowWhen(true)
            .setWhen(if (notification.createdAt > 0L) notification.createdAt else System.currentTimeMillis())
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (largeLogo != null) {
            builder.setLargeIcon(largeLogo)
        }

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(notification.id.hashCode(), builder.build())
        }
    }

    @Volatile
    private var cachedRoundedLogo: android.graphics.Bitmap? = null

    /**
     * Generates a crisp rounded-square app logo bitmap (matching the modern notification card look
     * with a clean app badge on the left of every notification).
     */
    fun getRoundedLogoLargeIcon(context: Context): android.graphics.Bitmap? {
        cachedRoundedLogo?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val sizePx = (context.resources.displayMetrics.density * 48f).toInt().coerceIn(96, 192)
            val raw = android.graphics.BitmapFactory.decodeResource(
                context.resources,
                R.drawable.hafiz_academy_logo
            ) ?: return null
            val scaled = android.graphics.Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
            val output = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(output)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            val rect = android.graphics.RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
            val radius = sizePx * 0.22f
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            cachedRoundedLogo = output
            output
        }.getOrNull()
    }

    fun scheduleBackgroundNotificationSync(context: Context) {
        runCatching {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            val alreadyScheduled = scheduler.allPendingJobs.any { it.id == SYNC_JOB_ID }
            if (alreadyScheduled) return

            val component = ComponentName(context, AcademyNotificationSyncJobService::class.java)
            val jobInfo = JobInfo.Builder(SYNC_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(SYNC_INTERVAL_MS)
                .setPersisted(false)
                .build()
            scheduler.schedule(jobInfo)
        }
    }

    fun cancelBackgroundNotificationSync(context: Context) {
        runCatching {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            scheduler.cancel(SYNC_JOB_ID)
        }
    }
}
