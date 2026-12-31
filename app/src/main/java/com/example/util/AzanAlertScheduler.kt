package com.example.util

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.components.AppSettingsManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object AzanAlertScheduler {
    const val LEGACY_AZAN_CHANNEL_ID = "hqa_azan_alerts_v1"
    const val AZAN_CHANNEL_ID = "hqa_azan_alerts_v2"
    private const val AZAN_CHANNEL_NAME = "Prayer & Azan Alerts"
    private const val AZAN_CHANNEL_DESC = "Timely Salah notifications and real Azan voice alerts for Fajr, Dhuhr, Asr, Maghrib, and Isha"

    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_URDU = "extra_prayer_urdu"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"

    private val PRAYER_REQUEST_CODES = mapOf(
        "FAJR" to 5001,
        "DHUHR" to 5002,
        "ASR" to 5003,
        "MAGHRIB" to 5004,
        "ISHA" to 5005
    )

    private val SILENT_START_REQUEST_CODES = mapOf(
        "FAJR" to 5201,
        "DHUHR" to 5202,
        "ASR" to 5203,
        "MAGHRIB" to 5204,
        "ISHA" to 5205
    )
    private const val SILENT_RESTORE_REQUEST_CODE = 5299
    private const val RAMZAN_SEHRI_REQUEST_CODE = 5401
    private const val RAMZAN_IFTAR_REQUEST_CODE = 5402
    private const val RAMZAN_SEHRI_NOTIFICATION_ID = 6401
    private const val RAMZAN_IFTAR_NOTIFICATION_ID = 6402
    private const val AZAN_FGS_NOTIFICATION_ID = 6199
    private const val SILENT_STATUS_NOTIFICATION_ID = 6299
    const val ACTION_NAMAZ_SILENT_START = "com.example.action.NAMAZ_SILENT_START"
    const val ACTION_NAMAZ_SILENT_RESTORE = "com.example.action.NAMAZ_SILENT_RESTORE"
    const val ACTION_RAMZAN_SEHRI_ALERT = "com.example.action.RAMZAN_SEHRI_ALERT"
    const val ACTION_RAMZAN_IFTAR_ALERT = "com.example.action.RAMZAN_IFTAR_ALERT"
    const val EXTRA_RAMZAN_TIME = "extra_ramzan_time"
    const val EXTRA_RAMZAN_LEAD_MIN = "extra_ramzan_lead_min"
    const val ACTION_PLAY_AZAN = "com.example.action.PLAY_AZAN"
    const val ACTION_STOP_AZAN = "com.example.action.STOP_AZAN"

    // Authentic HTTPS Muazzin Azan MP3 sources (cached locally on first download for offline playback)
    private val STANDARD_AZAN_MP3_URLS = listOf(
        "https://www.islamcan.com/audio/adhan/azan1.mp3",
        "https://www.islamcan.com/audio/adhan/azan2.mp3",
        "https://raw.githubusercontent.com/AalianKhan/adhans/master/adhan.mp3"
    )

    private val FAJR_AZAN_MP3_URLS = listOf(
        "https://www.islamcan.com/audio/adhan/azan3.mp3",
        "https://www.islamcan.com/audio/adhan/azan1.mp3",
        "https://raw.githubusercontent.com/AalianKhan/adhans/master/adhan.mp3"
    )

    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _isAzanPlaying = MutableStateFlow(false)
    val isAzanPlaying: StateFlow<Boolean> = _isAzanPlaying.asStateFlow()

    @Volatile
    private var azanPlaybackJob: Job? = null

    @Volatile
    private var prewarmJob: Job? = null

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeTts: TextToSpeech? = null

    @Volatile
    private var activeWaiter: CompletableDeferred<Boolean>? = null

    fun ensureAzanChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            // Remove legacy v1 channel that used default system notification ding
            runCatching { manager.deleteNotificationChannel(LEGACY_AZAN_CHANNEL_ID) }

            if (manager.getNotificationChannel(AZAN_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    AZAN_CHANNEL_ID,
                    AZAN_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = AZAN_CHANNEL_DESC
                    enableVibration(true)
                    enableLights(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    // Silent channel tone so system never rings a generic ding over real Azan recitation
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun prewarmAzanAudio(context: Context) {
        val appCtx = context.applicationContext
        if (prewarmJob?.isActive == true) return
        prewarmJob = audioScope.launch {
            resolveOrDownloadAzanMp3(appCtx, prayerKey = "STANDARD", timeoutMs = 10_000)
            resolveOrDownloadAzanMp3(appCtx, prayerKey = "FAJR", timeoutMs = 10_000)
        }
    }

    fun scheduleAzanAlerts(context: Context, settings: AppSettingsManager = AppSettingsManager.getInstance(context)) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        PRAYER_REQUEST_CODES.forEach { (key, code) ->
            val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_KEY, key)
            }
            val pi = PendingIntent.getBroadcast(context, code, intent, pendingFlags)
            runCatching { alarmManager.cancel(pi) }
        }

        if (!settings.azanMasterEnabled.value) return

        prewarmAzanAudio(context)

        val now = System.currentTimeMillis()
        val lat = settings.prayerLatitude.value
        val lon = settings.prayerLongitude.value
        val tz = settings.prayerTimezoneHours.value
        val city = settings.prayerCityName.value
        val method = settings.prayerMethod.value
        val juristic = settings.asrJuristic.value
        val toggles = settings.azanPrayerToggles.value

        val today = IslamicPrayerEngine.calculateForDate(now, lat, lon, tz, city, method, juristic)
        val tomorrow = IslamicPrayerEngine.calculateForDate(now + 24L * 3600_000L, lat, lon, tz, city, method, juristic)

        PRAYER_REQUEST_CODES.forEach { (key, reqCode) ->
            if (toggles[key] != true) return@forEach
            val todaySlot = today.slotByKey(key)
            val chosenSlot = if (todaySlot != null && todaySlot.timeMillis > now + 3_000L) {
                todaySlot
            } else {
                tomorrow.slotByKey(key)
            } ?: return@forEach

            val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_KEY, chosenSlot.key)
                putExtra(EXTRA_PRAYER_NAME, chosenSlot.displayName)
                putExtra(EXTRA_PRAYER_URDU, chosenSlot.urduName)
                putExtra(EXTRA_PRAYER_TIME, chosenSlot.formattedTime)
            }
            val pi = PendingIntent.getBroadcast(context, reqCode, intent, pendingFlags)
            scheduleExactAlarmCompat(context, alarmManager, chosenSlot.timeMillis, reqCode, pi)
        }

        scheduleNamazAutoSilent(context, settings)
        scheduleRamzanAlerts(context, settings)
    }

    fun scheduleRamzanAlerts(
        context: Context,
        settings: AppSettingsManager = AppSettingsManager.getInstance(context)
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val sehriCancel = PendingIntent.getBroadcast(
            context,
            RAMZAN_SEHRI_REQUEST_CODE,
            Intent(context, RamzanAlertReceiver::class.java).apply { action = ACTION_RAMZAN_SEHRI_ALERT },
            pendingFlags
        )
        val iftarCancel = PendingIntent.getBroadcast(
            context,
            RAMZAN_IFTAR_REQUEST_CODE,
            Intent(context, RamzanAlertReceiver::class.java).apply { action = ACTION_RAMZAN_IFTAR_ALERT },
            pendingFlags
        )
        runCatching { alarmManager.cancel(sehriCancel) }
        runCatching { alarmManager.cancel(iftarCancel) }

        val sehriEnabled = settings.ramzanSehriAlertEnabled.value
        val iftarEnabled = settings.ramzanIftarAlertEnabled.value
        if (!sehriEnabled && !iftarEnabled) return

        val now = System.currentTimeMillis()
        val lat = settings.prayerLatitude.value
        val lon = settings.prayerLongitude.value
        val tz = settings.prayerTimezoneHours.value
        val city = settings.prayerCityName.value
        val method = settings.prayerMethod.value
        val juristic = settings.asrJuristic.value
        val leadMin = settings.ramzanAlertLeadMinutes.value.coerceIn(0, 60)
        val leadMs = leadMin * 60_000L

        val today = IslamicPrayerEngine.calculateForDate(now, lat, lon, tz, city, method, juristic)
        val tomorrow = IslamicPrayerEngine.calculateForDate(now + 24L * 3600_000L, lat, lon, tz, city, method, juristic)
        val fmt = java.text.SimpleDateFormat("hh:mm a", Locale.US)

        if (sehriEnabled) {
            val todaySehriEnd = today.fajrMillis - 10L * 60_000L
            val targetSehriEnd = if (todaySehriEnd - leadMs > now + 3_000L) {
                todaySehriEnd
            } else {
                tomorrow.fajrMillis - 10L * 60_000L
            }
            val triggerAt = (targetSehriEnd - leadMs).coerceAtLeast(now + 5_000L)
            val intent = Intent(context, RamzanAlertReceiver::class.java).apply {
                action = ACTION_RAMZAN_SEHRI_ALERT
                putExtra(EXTRA_RAMZAN_TIME, fmt.format(java.util.Date(targetSehriEnd)))
                putExtra(EXTRA_RAMZAN_LEAD_MIN, leadMin)
            }
            val pi = PendingIntent.getBroadcast(context, RAMZAN_SEHRI_REQUEST_CODE, intent, pendingFlags)
            scheduleExactAlarmCompat(context, alarmManager, triggerAt, RAMZAN_SEHRI_REQUEST_CODE, pi)
        }

        if (iftarEnabled) {
            val todayIftar = today.maghribMillis
            val targetIftar = if (todayIftar - leadMs > now + 3_000L) {
                todayIftar
            } else {
                tomorrow.maghribMillis
            }
            val triggerAt = (targetIftar - leadMs).coerceAtLeast(now + 5_000L)
            val intent = Intent(context, RamzanAlertReceiver::class.java).apply {
                action = ACTION_RAMZAN_IFTAR_ALERT
                putExtra(EXTRA_RAMZAN_TIME, fmt.format(java.util.Date(targetIftar)))
                putExtra(EXTRA_RAMZAN_LEAD_MIN, leadMin)
            }
            val pi = PendingIntent.getBroadcast(context, RAMZAN_IFTAR_REQUEST_CODE, intent, pendingFlags)
            scheduleExactAlarmCompat(context, alarmManager, triggerAt, RAMZAN_IFTAR_REQUEST_CODE, pi)
        }
    }

    fun showRamzanNotification(
        context: Context,
        isSehri: Boolean,
        timeFormatted: String,
        leadMinutes: Int
    ) {
        ensureAzanChannel(context)
        if (!AcademyNotificationHelper.hasPostNotificationPermission(context)) return
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notifId = if (isSehri) RAMZAN_SEHRI_NOTIFICATION_ID else RAMZAN_IFTAR_NOTIFICATION_ID
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (isSehri) {
            if (leadMinutes > 0) "سحری الرٹ • Sehri ends in ${leadMinutes}m" else "سحری کا وقت ختم • Sehri Time Over"
        } else {
            if (leadMinutes > 0) "افطار الرٹ • Iftar in ${leadMinutes}m" else "افطار مبارک • It is Iftar Time!"
        }
        val body = if (isSehri) {
            "سحری اختتام: $timeFormatted — نیتِ روزہ پڑھ لیں اور فجر کی تیاری کریں۔"
        } else {
            "افطار کا وقت: $timeFormatted — اللّٰهُمَّ إِنِّي لَكَ صُمْتُ وَعَلٰى رِزْقِكَ أَفْطَرْتُ"
        }
        val largeLogo = AcademyNotificationHelper.getRoundedLogoLargeIcon(context)
        val builder = NotificationCompat.Builder(context, AZAN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_academy)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Hafiz Quran Academy • Ramzan Alert")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_SOUND)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        if (largeLogo != null) {
            builder.setLargeIcon(largeLogo)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    fun scheduleNamazAutoSilent(
        context: Context,
        settings: AppSettingsManager = AppSettingsManager.getInstance(context)
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        SILENT_START_REQUEST_CODES.forEach { (key, code) ->
            val cancelIntent = Intent(context, NamazSilentReceiver::class.java).apply {
                action = ACTION_NAMAZ_SILENT_START
                putExtra(EXTRA_PRAYER_KEY, key)
            }
            val pi = PendingIntent.getBroadcast(context, code, cancelIntent, pendingFlags)
            runCatching { alarmManager.cancel(pi) }
        }

        if (!settings.autoSilentEnabled.value) return

        val now = System.currentTimeMillis()
        val lat = settings.prayerLatitude.value
        val lon = settings.prayerLongitude.value
        val tz = settings.prayerTimezoneHours.value
        val city = settings.prayerCityName.value
        val method = settings.prayerMethod.value
        val juristic = settings.asrJuristic.value
        val toggles = settings.autoSilentPrayerToggles.value
        val delayMs = settings.autoSilentDelayMinutes.value.coerceIn(0, 30) * 60_000L

        val today = IslamicPrayerEngine.calculateForDate(now, lat, lon, tz, city, method, juristic)
        val tomorrow = IslamicPrayerEngine.calculateForDate(now + 24L * 3600_000L, lat, lon, tz, city, method, juristic)

        SILENT_START_REQUEST_CODES.forEach { (key, reqCode) ->
            if (toggles[key] != true) return@forEach
            val todaySlot = today.slotByKey(key)
            val chosenSlot = if (todaySlot != null && (todaySlot.timeMillis + delayMs) > now + 3_000L) {
                todaySlot
            } else {
                tomorrow.slotByKey(key)
            } ?: return@forEach

            val triggerAt = chosenSlot.timeMillis + delayMs
            val intent = Intent(context, NamazSilentReceiver::class.java).apply {
                action = ACTION_NAMAZ_SILENT_START
                putExtra(EXTRA_PRAYER_KEY, chosenSlot.key)
                putExtra(EXTRA_PRAYER_NAME, chosenSlot.displayName)
                putExtra(EXTRA_PRAYER_URDU, chosenSlot.urduName)
                putExtra(EXTRA_PRAYER_TIME, chosenSlot.formattedTime)
            }
            val pi = PendingIntent.getBroadcast(context, reqCode, intent, pendingFlags)
            scheduleExactAlarmCompat(context, alarmManager, triggerAt, reqCode, pi)
        }
    }

    internal fun scheduleExactAlarmCompat(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        showRequestCode: Int,
        operation: PendingIntent
    ) {
        val showIntent = PendingIntent.getActivity(
            context,
            showRequestCode + 20_000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                // setAlarmClock wakes the device at the exact second even in Doze without needing SCHEDULE_EXACT_ALARM
                // and grants a background foreground-service start exemption on Android 12+.
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    operation
                )
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        }.onFailure {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
                }
            }
        }
    }

    fun hasDndPolicyAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
    }

    fun openDndPolicySettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun enableNamazSilentNow(
        context: Context,
        prayerName: String,
        durationMinutes: Int
    ): Boolean {
        val settings = AppSettingsManager.getInstance(context)
        if (!hasDndPolicyAccess(context)) {
            return false
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val prevFilter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && nm != null) {
            nm.currentInterruptionFilter
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        val prevRinger = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        if (!settings.isNamazSilentActive.value) {
            settings.saveNamazSilentSession(
                active = true,
                prayerName = prayerName,
                priorInterruptionFilter = prevFilter,
                priorRingerMode = prevRinger
            )
        } else {
            settings.saveNamazSilentSession(active = true, prayerName = prayerName)
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                nm?.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            }
            am?.ringerMode = AudioManager.RINGER_MODE_SILENT
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val restoreIntent = Intent(context, NamazSilentReceiver::class.java).apply {
            action = ACTION_NAMAZ_SILENT_RESTORE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            SILENT_RESTORE_REQUEST_CODE,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val restoreAt = System.currentTimeMillis() + durationMinutes.coerceIn(5, 60) * 60_000L
        if (alarmManager != null) {
            scheduleExactAlarmCompat(context, alarmManager, restoreAt, SILENT_RESTORE_REQUEST_CODE, pi)
        }
        postSilentStatusNotification(
            context = context,
            title = "Namaz Silent Active ($prayerName)",
            body = "دورانِ نماز موبائل $durationMinutes منٹ کے لیے سائلنٹ ہے • Phone will restore normal sound after $durationMinutes min."
        )
        return true
    }

    fun restoreNormalSound(context: Context) {
        val settings = AppSettingsManager.getInstance(context)
        val wasActive = settings.isNamazSilentActive.value
        val saved = settings.readSavedAudioState()
        if (hasDndPolicyAccess(context)) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val restoreFilter = saved?.first?.takeIf { it > 0 } ?: NotificationManager.INTERRUPTION_FILTER_ALL
            val restoreRinger = saved?.second?.takeIf { it in 0..2 } ?: AudioManager.RINGER_MODE_NORMAL
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    nm?.setInterruptionFilter(restoreFilter)
                }
                am?.ringerMode = restoreRinger
            }
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val restoreIntent = Intent(context, NamazSilentReceiver::class.java).apply {
            action = ACTION_NAMAZ_SILENT_RESTORE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            SILENT_RESTORE_REQUEST_CODE,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager?.cancel(pi) }
        settings.clearSavedAudioState()
        if (wasActive) {
            postSilentStatusNotification(
                context = context,
                title = "Namaz Complete • Ringer Restored",
                body = "موبائل کی نارمل آواز بحال کر دی گئی ہے۔"
            )
        }
    }

    private fun postSilentStatusNotification(context: Context, title: String, body: String) {
        ensureAzanChannel(context)
        if (!AcademyNotificationHelper.hasPostNotificationPermission(context)) return
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SILENT_STATUS_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val largeLogo = AcademyNotificationHelper.getRoundedLogoLargeIcon(context)
        val builder = NotificationCompat.Builder(context, AZAN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_academy)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Hafiz Quran Academy • Namaz Silent")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        if (largeLogo != null) {
            builder.setLargeIcon(largeLogo)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(SILENT_STATUS_NOTIFICATION_ID, builder.build())
        }
    }

    fun buildAzanNotification(
        context: Context,
        prayerName: String,
        prayerUrdu: String,
        timeFormatted: String,
        notificationId: Int = 6100,
        includeStopAction: Boolean = false
    ): Notification {
        ensureAzanChannel(context)
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(context, notificationId, launchIntent, pendingFlags)
        val title = "حی علی الصلاة • $prayerName Azan ($timeFormatted)"
        val body = "نمازِ $prayerUrdu کا وقت ہو گیا ہے — Come to Prayer ($prayerName • $timeFormatted)"

        val largeLogo = AcademyNotificationHelper.getRoundedLogoLargeIcon(context)
        val builder = NotificationCompat.Builder(context, AZAN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_academy)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Hafiz Quran Academy • Azan Alert")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true) // Audio is handled exclusively by playAzanCall so no system ding overlaps
            .setAutoCancel(!includeStopAction)
            .setContentIntent(pendingIntent)
        if (largeLogo != null) {
            builder.setLargeIcon(largeLogo)
        }

        if (includeStopAction) {
            val stopIntent = Intent(context, AzanForegroundPlaybackService::class.java).apply {
                action = ACTION_STOP_AZAN
            }
            val stopPi = PendingIntent.getService(context, AZAN_FGS_NOTIFICATION_ID, stopIntent, pendingFlags)
            builder.addAction(0, "Stop Azan", stopPi)
        }
        return builder.build()
    }

    fun showAzanNotification(
        context: Context,
        prayerName: String,
        prayerUrdu: String,
        timeFormatted: String,
        prayerKey: String = inferPrayerKey(prayerName),
        notificationId: Int = 6100,
        playChime: Boolean = true,
        onPlaybackStarted: (() -> Unit)? = null,
        onPlaybackFinished: (() -> Unit)? = null
    ) {
        ensureAzanChannel(context)
        if (AcademyNotificationHelper.hasPostNotificationPermission(context)) {
            val notification = buildAzanNotification(
                context = context,
                prayerName = prayerName,
                prayerUrdu = prayerUrdu,
                timeFormatted = timeFormatted,
                notificationId = notificationId,
                includeStopAction = playChime
            )
            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
        if (playChime && AppSettingsManager.getInstance(context).soundEnabled.value) {
            playAzanCall(
                context = context,
                prayerKey = prayerKey,
                onPlaybackStarted = onPlaybackStarted,
                onPlaybackFinished = onPlaybackFinished
            )
        } else {
            onPlaybackStarted?.invoke()
            onPlaybackFinished?.invoke()
        }
    }

    /**
     * Plays genuine Azan audio:
     * 1) Cached / online authentic Muazzin Azan MP3 via MediaPlayer (Alarm usage stream so it plays reliably even on silent ringer).
     * 2) Offline / fallback authentic Arabic Azan recitation via verified male Android TTS or cached Arabic speech MP3s.
     */
    fun playAzanCall(
        context: Context,
        prayerKey: String = "STANDARD",
        onPlaybackStarted: (() -> Unit)? = null,
        onPlaybackFinished: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        stopAzanChime()
        _isAzanPlaying.value = true
        azanPlaybackJob = audioScope.launch {
            var notifiedStarter = false
            fun signalStarted() {
                if (!notifiedStarter) {
                    notifiedStarter = true
                    onPlaybackStarted?.invoke()
                }
            }
            try {
                // Tier 1: Authentic Muazzin Azan MP3 (instant if cached, else 5s fetch with clean fallback)
                val cachedOrDownloadedMp3 = resolveOrDownloadAzanMp3(
                    context = appCtx,
                    prayerKey = prayerKey,
                    timeoutMs = 5_000
                )
                if (cachedOrDownloadedMp3 != null && isActive) {
                    val playedMp3 = playAudioFileBlocking(
                        file = cachedOrDownloadedMp3,
                        applyMalePitch = false,
                        onPreparedStarted = ::signalStarted
                    )
                    if (playedMp3 || !isActive) return@launch
                }

                // Tier 2: Full traditional Arabic Azan spoken via Male Arabic TTS or cached speech MP3s
                val phrases = buildAzanArabicPhrases(prayerKey)
                val spokeTts = playAzanViaMaleTts(appCtx, phrases, ::signalStarted)
                if (spokeTts || !isActive) return@launch

                // Tier 3: Phrase-by-phrase Arabic Speech MP3 pitched to deep Muazzin register
                for (phrase in phrases) {
                    if (!isActive) break
                    val url = ArabicWordReciter.buildArabicSpeechUrl(phrase)
                    val cacheFile = downloadToCacheFile(
                        cacheDir = File(appCtx.cacheDir, "azan_audio").apply { mkdirs() },
                        fileName = "${ArabicWordReciter.speechCacheKey(phrase)}.mp3",
                        urls = listOf(url),
                        timeoutMs = 4_500
                    )
                    if (cacheFile != null) {
                        playAudioFileBlocking(
                            file = cacheFile,
                            applyMalePitch = true,
                            onPreparedStarted = ::signalStarted
                        )
                    }
                }
            } finally {
                signalStarted()
                _isAzanPlaying.value = false
                cleanupMediaAndTts()
                onPlaybackFinished?.invoke()
            }
        }
    }

    fun stopAzanChime() {
        azanPlaybackJob?.cancel()
        azanPlaybackJob = null
        activeWaiter?.complete(false)
        activeWaiter = null
        _isAzanPlaying.value = false
        cleanupMediaAndTts()
    }

    private fun cleanupMediaAndTts() {
        runCatching {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        activeMediaPlayer = null
        runCatching {
            activeTts?.stop()
            activeTts?.shutdown()
        }
        activeTts = null
    }

    private suspend fun playAudioFileBlocking(
        file: File,
        applyMalePitch: Boolean,
        onPreparedStarted: () -> Unit
    ): Boolean {
        if (!file.exists() || file.length() <= 1024L) return false
        return withContext(Dispatchers.Main) {
            val waiter = CompletableDeferred<Boolean>()
            activeWaiter = waiter
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    setOnPreparedListener { player ->
                        if (waiter.isActive) {
                            if (applyMalePitch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                runCatching {
                                    player.playbackParams = PlaybackParams().apply {
                                        pitch = 0.76f
                                        speed = 0.86f
                                    }
                                }
                            }
                            runCatching {
                                player.start()
                                onPreparedStarted()
                            }.onFailure { waiter.complete(false) }
                        }
                    }
                    setOnCompletionListener {
                        if (waiter.isActive) waiter.complete(true)
                    }
                    setOnErrorListener { _, _, _ ->
                        if (waiter.isActive) waiter.complete(false)
                        true
                    }
                    prepareAsync()
                }
                activeMediaPlayer = mp
                waiter.await()
            } catch (_: Throwable) {
                false
            } finally {
                if (activeWaiter === waiter) activeWaiter = null
                runCatching {
                    activeMediaPlayer?.let { p ->
                        if (p.isPlaying) p.stop()
                        p.reset()
                        p.release()
                    }
                }
                activeMediaPlayer = null
            }
        }
    }

    private suspend fun playAzanViaMaleTts(
        context: Context,
        phrases: List<String>,
        onStarted: () -> Unit
    ): Boolean {
        val readyDeferred = CompletableDeferred<Boolean>()
        var ttsInstance: TextToSpeech? = null
        withContext(Dispatchers.Main) {
            ttsInstance = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = ttsInstance
                    if (engine != null) {
                        val (bestVoice, _) = ArabicWordReciter.selectBestMaleArabicVoice(engine)
                        if (bestVoice != null) {
                            engine.voice = bestVoice
                        } else {
                            engine.language = Locale("ar", "SA")
                        }
                        val langAvail = engine.isLanguageAvailable(Locale("ar"))
                        if (langAvail >= TextToSpeech.LANG_AVAILABLE || bestVoice != null) {
                            engine.setPitch(0.72f)
                            engine.setSpeechRate(0.62f)
                            readyDeferred.complete(true)
                            return@TextToSpeech
                        }
                    }
                }
                readyDeferred.complete(false)
            }
            activeTts = ttsInstance
        }

        val ready = withTimeoutOrNull(4_000L) { readyDeferred.await() } ?: false
        val engine = ttsInstance ?: return false
        if (!ready) {
            withContext(Dispatchers.Main) {
                runCatching { engine.shutdown() }
                if (activeTts === engine) activeTts = null
            }
            return false
        }

        var playedAtLeastOne = false
        for ((index, phrase) in phrases.withIndex()) {
            val scopeActive = kotlinx.coroutines.currentCoroutineContext().isActive
            if (!scopeActive) break
            val done = CompletableDeferred<Boolean>()
            activeWaiter = done
            val utteranceId = "azan_phrase_$index"
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    if (id == utteranceId) onStarted()
                }

                override fun onDone(id: String?) {
                    if (id == utteranceId && done.isActive) done.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && done.isActive) done.complete(false)
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && done.isActive) done.complete(false)
                }
            })
            val params = android.os.Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
            }
            val res = withContext(Dispatchers.Main) {
                engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            }
            if (res == TextToSpeech.SUCCESS) {
                val ok = withTimeoutOrNull(18_000L) { done.await() } ?: false
                if (ok) playedAtLeastOne = true else break
            } else {
                break
            }
        }
        withContext(Dispatchers.Main) {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
            if (activeTts === engine) activeTts = null
        }
        return playedAtLeastOne
    }

    private fun resolveOrDownloadAzanMp3(
        context: Context,
        prayerKey: String,
        timeoutMs: Int
    ): File? {
        val dir = File(context.cacheDir, "azan_audio").apply { mkdirs() }
        val isFajr = prayerKey.equals("FAJR", ignoreCase = true)
        val fileName = if (isFajr) "azan_fajr_muazzin_v1.mp3" else "azan_standard_muazzin_v1.mp3"
        val urls = if (isFajr) FAJR_AZAN_MP3_URLS else STANDARD_AZAN_MP3_URLS
        val downloaded = downloadToCacheFile(dir, fileName, urls, timeoutMs)
        if (downloaded != null) return downloaded
        // If Fajr-specific file unavailable, reuse standard cached file if present
        val standardCached = File(dir, "azan_standard_muazzin_v1.mp3")
        return standardCached.takeIf { it.exists() && it.length() > 4096L }
    }

    private fun downloadToCacheFile(
        cacheDir: File,
        fileName: String,
        urls: List<String>,
        timeoutMs: Int
    ): File? {
        val target = File(cacheDir, fileName)
        if (target.exists() && target.length() > 4096L) {
            return target
        }
        for (rawUrl in urls) {
            val tmp = File(cacheDir, "$fileName.tmp")
            val downloaded = runCatching {
                val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = timeoutMs
                    readTimeout = timeoutMs + 2_000
                    instanceFollowRedirects = true
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0 Safari/537.36"
                    )
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    conn.inputStream.use { input ->
                        tmp.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (tmp.length() > 1024L) {
                        if (target.exists()) target.delete()
                        tmp.renameTo(target)
                        target
                    } else {
                        tmp.delete()
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (downloaded != null) return downloaded
            runCatching { tmp.delete() }
        }
        return null
    }

    fun inferPrayerKey(prayerName: String): String {
        val upper = prayerName.uppercase(Locale.US)
        return when {
            "FAJR" in upper -> "FAJR"
            "DHUHR" in upper || "ZUHR" in upper -> "DHUHR"
            "ASR" in upper -> "ASR"
            "MAGHRIB" in upper -> "MAGHRIB"
            "ISHA" in upper -> "ISHA"
            else -> "STANDARD"
        }
    }

    fun buildAzanArabicPhrases(prayerKey: String): List<String> {
        val isFajr = prayerKey.equals("FAJR", ignoreCase = true)
        return buildList {
            add("اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ")
            add("اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ")
            add("أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ")
            add("أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ")
            add("أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ")
            add("أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ")
            add("حَيَّ عَلَى الصَّلَاةِ")
            add("حَيَّ عَلَى الصَّلَاةِ")
            add("حَيَّ عَلَى الْفَلَاحِ")
            add("حَيَّ عَلَى الْفَلَاحِ")
            if (isFajr) {
                add("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ")
                add("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ")
            }
            add("اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ")
            add("لَا إِلَهَ إِلَّا اللَّهُ")
        }
    }
}

class AzanForegroundPlaybackService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AzanAlertScheduler.ACTION_STOP_AZAN) {
            AzanAlertScheduler.stopAzanChime()
            stopSelf()
            return START_NOT_STICKY
        }

        val prayerKey = intent?.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_KEY) ?: "FAJR"
        val prayerName = intent?.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_NAME) ?: "Salah"
        val prayerUrdu = intent?.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_URDU) ?: "نماز"
        val prayerTime = intent?.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_TIME) ?: ""

        AzanAlertScheduler.ensureAzanChannel(this)
        val notification = AzanAlertScheduler.buildAzanNotification(
            context = this,
            prayerName = prayerName,
            prayerUrdu = prayerUrdu,
            timeFormatted = prayerTime,
            notificationId = 6199,
            includeStopAction = true
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, 6199, notification, fgsType)
        }.onFailure {
            runCatching { startForeground(6199, notification) }
        }

        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (wakeLock == null && pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HafizQuranAcademy:AzanWakeLock")
            }
            wakeLock?.let { wl ->
                if (!wl.isHeld) wl.acquire(5L * 60_000L)
            }
        }

        val settings = AppSettingsManager.getInstance(this)
        if (settings.soundEnabled.value) {
            AzanAlertScheduler.playAzanCall(
                context = applicationContext,
                prayerKey = prayerKey,
                onPlaybackFinished = { stopSelf() }
            )
        } else {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching {
            wakeLock?.let { if (it.isHeld) it.release() }
        }
        wakeLock = null
        super.onDestroy()
    }
}

class AzanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerKey = intent.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_KEY) ?: "FAJR"
        val prayerName = intent.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_NAME) ?: "Salah"
        val prayerUrdu = intent.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_URDU) ?: "نماز"
        val prayerTime = intent.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_TIME) ?: ""
        val settings = AppSettingsManager.getInstance(context)

        if (settings.azanMasterEnabled.value && settings.azanPrayerToggles.value[prayerKey] == true) {
            val serviceIntent = Intent(context, AzanForegroundPlaybackService::class.java).apply {
                action = AzanAlertScheduler.ACTION_PLAY_AZAN
                putExtra(AzanAlertScheduler.EXTRA_PRAYER_KEY, prayerKey)
                putExtra(AzanAlertScheduler.EXTRA_PRAYER_NAME, prayerName)
                putExtra(AzanAlertScheduler.EXTRA_PRAYER_URDU, prayerUrdu)
                putExtra(AzanAlertScheduler.EXTRA_PRAYER_TIME, prayerTime)
            }
            val startedFgs = runCatching {
                ContextCompat.startForegroundService(context, serviceIntent)
                true
            }.getOrDefault(false)

            if (!startedFgs) {
                AzanAlertScheduler.showAzanNotification(
                    context = context,
                    prayerName = prayerName,
                    prayerUrdu = prayerUrdu,
                    timeFormatted = prayerTime,
                    prayerKey = prayerKey,
                    notificationId = 6100 + prayerKey.hashCode(),
                    playChime = settings.soundEnabled.value
                )
            }
        }
        AzanAlertScheduler.scheduleAzanAlerts(context, settings)
    }
}

class NamazSilentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = AppSettingsManager.getInstance(context)
        when (intent.action) {
            AzanAlertScheduler.ACTION_NAMAZ_SILENT_START -> {
                val prayerKey = intent.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_KEY) ?: "FAJR"
                val prayerName = intent.getStringExtra(AzanAlertScheduler.EXTRA_PRAYER_NAME) ?: "Namaz"
                if (settings.autoSilentEnabled.value && settings.autoSilentPrayerToggles.value[prayerKey] == true) {
                    AzanAlertScheduler.enableNamazSilentNow(
                        context = context,
                        prayerName = prayerName,
                        durationMinutes = settings.autoSilentDurationMinutes.value
                    )
                }
                AzanAlertScheduler.scheduleNamazAutoSilent(context, settings)
            }
            AzanAlertScheduler.ACTION_NAMAZ_SILENT_RESTORE -> {
                AzanAlertScheduler.restoreNormalSound(context)
            }
        }
    }
}

class RamzanAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = AppSettingsManager.getInstance(context)
        val timeFormatted = intent.getStringExtra(AzanAlertScheduler.EXTRA_RAMZAN_TIME) ?: ""
        val leadMin = intent.getIntExtra(AzanAlertScheduler.EXTRA_RAMZAN_LEAD_MIN, settings.ramzanAlertLeadMinutes.value)
        when (intent.action) {
            AzanAlertScheduler.ACTION_RAMZAN_SEHRI_ALERT -> {
                if (settings.ramzanSehriAlertEnabled.value) {
                    AzanAlertScheduler.showRamzanNotification(
                        context = context,
                        isSehri = true,
                        timeFormatted = timeFormatted,
                        leadMinutes = leadMin
                    )
                }
            }
            AzanAlertScheduler.ACTION_RAMZAN_IFTAR_ALERT -> {
                if (settings.ramzanIftarAlertEnabled.value) {
                    AzanAlertScheduler.showRamzanNotification(
                        context = context,
                        isSehri = false,
                        timeFormatted = timeFormatted,
                        leadMinutes = leadMin
                    )
                }
            }
        }
        AzanAlertScheduler.scheduleRamzanAlerts(context, settings)
    }
}

class AzanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            AzanAlertScheduler.ensureAzanChannel(context)
            AzanAlertScheduler.scheduleAzanAlerts(context)
            AzanAlertScheduler.scheduleRamzanAlerts(context)
        }
    }
}
