package com.example.ui.components

import android.content.Context
import android.content.SharedPreferences
import com.example.data.models.AppThemeMode
import com.example.util.AsrJuristic
import com.example.util.CityLocationPreset
import com.example.util.IslamicPrayerEngine
import com.example.util.PrayerCalculationMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppSettingsManager private constructor(context: Context) {
    private val appPrefsContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appPrefsContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _deadlineAlertsEnabled = MutableStateFlow(prefs.getBoolean(KEY_ALERTS_ENABLED, true))
    val deadlineAlertsEnabled: StateFlow<Boolean> = _deadlineAlertsEnabled.asStateFlow()

    private val _languageMode = MutableStateFlow(prefs.getString(KEY_LANGUAGE_MODE, "BI") ?: "BI")
    val languageMode: StateFlow<String> = _languageMode.asStateFlow()

    // --- Prayer Location, Calculation & Azan Preferences ---
    private val _prayerCityName = MutableStateFlow(prefs.getString(KEY_PRAYER_CITY, "Karachi, Pakistan") ?: "Karachi, Pakistan")
    val prayerCityName: StateFlow<String> = _prayerCityName.asStateFlow()

    private val _prayerLatitude = MutableStateFlow(
        prefs.getString(KEY_PRAYER_LAT, null)?.toDoubleOrNull() ?: 24.8607
    )
    val prayerLatitude: StateFlow<Double> = _prayerLatitude.asStateFlow()

    private val _prayerLongitude = MutableStateFlow(
        prefs.getString(KEY_PRAYER_LON, null)?.toDoubleOrNull() ?: 67.0011
    )
    val prayerLongitude: StateFlow<Double> = _prayerLongitude.asStateFlow()

    private val _prayerTimezoneHours = MutableStateFlow<Double?>(
        if (prefs.contains(KEY_PRAYER_TZ)) prefs.getString(KEY_PRAYER_TZ, null)?.toDoubleOrNull() else 5.0
    )
    val prayerTimezoneHours: StateFlow<Double?> = _prayerTimezoneHours.asStateFlow()

    private val _prayerMethod = MutableStateFlow(loadPrayerMethod())
    val prayerMethod: StateFlow<PrayerCalculationMethod> = _prayerMethod.asStateFlow()

    private val _asrJuristic = MutableStateFlow(loadAsrJuristic())
    val asrJuristic: StateFlow<AsrJuristic> = _asrJuristic.asStateFlow()

    private val _azanMasterEnabled = MutableStateFlow(prefs.getBoolean(KEY_AZAN_MASTER, true))
    val azanMasterEnabled: StateFlow<Boolean> = _azanMasterEnabled.asStateFlow()

    private val _azanPrayerToggles = MutableStateFlow(loadAzanPrayerToggles())
    val azanPrayerToggles: StateFlow<Map<String, Boolean>> = _azanPrayerToggles.asStateFlow()

    // --- Auto-Silent Mobile During Namaz Preferences ---
    private val _autoSilentEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SILENT_ENABLED, false))
    val autoSilentEnabled: StateFlow<Boolean> = _autoSilentEnabled.asStateFlow()

    private val _autoSilentDurationMinutes = MutableStateFlow(prefs.getInt(KEY_AUTO_SILENT_DURATION, 30))
    val autoSilentDurationMinutes: StateFlow<Int> = _autoSilentDurationMinutes.asStateFlow()

    private val _autoSilentDelayMinutes = MutableStateFlow(prefs.getInt(KEY_AUTO_SILENT_DELAY, 10))
    val autoSilentDelayMinutes: StateFlow<Int> = _autoSilentDelayMinutes.asStateFlow()

    private val _autoSilentPrayerToggles = MutableStateFlow(loadAutoSilentPrayerToggles())
    val autoSilentPrayerToggles: StateFlow<Map<String, Boolean>> = _autoSilentPrayerToggles.asStateFlow()

    private val _isNamazSilentActive = MutableStateFlow(prefs.getBoolean(KEY_IS_NAMAZ_SILENT_ACTIVE, false))
    val isNamazSilentActive: StateFlow<Boolean> = _isNamazSilentActive.asStateFlow()

    private val _activeSilentPrayerName = MutableStateFlow(prefs.getString(KEY_ACTIVE_SILENT_PRAYER, "") ?: "")
    val activeSilentPrayerName: StateFlow<String> = _activeSilentPrayerName.asStateFlow()

    // --- Digital Tasbih Counter State ---
    private val _tasbihDhikrIndex = MutableStateFlow(
        prefs.getInt(KEY_TASBIH_DHIKR_INDEX, 0).coerceIn(0, IslamicPrayerEngine.DHIKR_PRESETS.lastIndex)
    )
    val tasbihDhikrIndex: StateFlow<Int> = _tasbihDhikrIndex.asStateFlow()

    private val _tasbihTarget = MutableStateFlow(prefs.getInt(KEY_TASBIH_TARGET, 33))
    val tasbihTarget: StateFlow<Int> = _tasbihTarget.asStateFlow() // 0 = Unlimited

    private val _tasbihCurrentCount = MutableStateFlow(prefs.getInt(KEY_TASBIH_CURRENT, 0))
    val tasbihCurrentCount: StateFlow<Int> = _tasbihCurrentCount.asStateFlow()

    private val _tasbihTodayCount = MutableStateFlow(loadTasbihTodayCount())
    val tasbihTodayCount: StateFlow<Int> = _tasbihTodayCount.asStateFlow()

    private val _tasbihLifetimeCount = MutableStateFlow(prefs.getLong(KEY_TASBIH_LIFETIME, 0L))
    val tasbihLifetimeCount: StateFlow<Long> = _tasbihLifetimeCount.asStateFlow()

    private val _tasbihVibrationEnabled = MutableStateFlow(prefs.getBoolean(KEY_TASBIH_VIBRATE, true))
    val tasbihVibrationEnabled: StateFlow<Boolean> = _tasbihVibrationEnabled.asStateFlow()

    // --- Quran Qari, Last Read Resume & Ayah Bookmarks ---
    private val _selectedQuranQariId = MutableStateFlow(loadSelectedQuranQariId())
    val selectedQuranQariId: StateFlow<String> = _selectedQuranQariId.asStateFlow()

    private val _lastReadSurahNumber = MutableStateFlow(prefs.getInt(KEY_LAST_READ_SURAH_NUM, 0))
    val lastReadSurahNumber: StateFlow<Int> = _lastReadSurahNumber.asStateFlow()

    private val _lastReadSurahName = MutableStateFlow(prefs.getString(KEY_LAST_READ_SURAH_NAME, "") ?: "")
    val lastReadSurahName: StateFlow<String> = _lastReadSurahName.asStateFlow()

    private val _lastReadAyahNumber = MutableStateFlow(prefs.getInt(KEY_LAST_READ_AYAH_NUM, 1))
    val lastReadAyahNumber: StateFlow<Int> = _lastReadAyahNumber.asStateFlow()

    private val _bookmarkedAyahKeys = MutableStateFlow(
        prefs.getStringSet(KEY_BOOKMARKED_AYAHS, emptySet())?.toSet() ?: emptySet()
    )
    val bookmarkedAyahKeys: StateFlow<Set<String>> = _bookmarkedAyahKeys.asStateFlow()

    private val _tasbihCompletedSets = MutableStateFlow(prefs.getInt(KEY_TASBIH_SETS, 0))
    val tasbihCompletedSets: StateFlow<Int> = _tasbihCompletedSets.asStateFlow()

    private val _tasbihHistoryByDate = MutableStateFlow(loadTasbihHistoryByDate())
    val tasbihHistoryByDate: StateFlow<Map<String, Int>> = _tasbihHistoryByDate.asStateFlow()

    private val _tasbihTotalsByDhikr = MutableStateFlow(loadTasbihTotalsByDhikr())
    val tasbihTotalsByDhikr: StateFlow<Map<Int, Int>> = _tasbihTotalsByDhikr.asStateFlow()

    private val _bookmarkedFlashIds = MutableStateFlow(
        prefs.getStringSet(KEY_BOOKMARKED_FLASHES, emptySet())?.toSet() ?: emptySet()
    )
    val bookmarkedFlashIds: StateFlow<Set<String>> = _bookmarkedFlashIds.asStateFlow()

    // --- Daily Quranic & Tajweed Quiz Progress ---
    private val _dailyQuizStreak = MutableStateFlow(prefs.getInt(KEY_QUIZ_STREAK, 0))
    val dailyQuizStreak: StateFlow<Int> = _dailyQuizStreak.asStateFlow()

    private val _dailyQuizTotalXp = MutableStateFlow(prefs.getInt(KEY_QUIZ_TOTAL_XP, 0))
    val dailyQuizTotalXp: StateFlow<Int> = _dailyQuizTotalXp.asStateFlow()

    private val _dailyQuizBestScorePct = MutableStateFlow(prefs.getInt(KEY_QUIZ_BEST_SCORE_PCT, 0))
    val dailyQuizBestScorePct: StateFlow<Int> = _dailyQuizBestScorePct.asStateFlow()

    private val _dailyQuizLastCompletedDate = MutableStateFlow(
        prefs.getString(KEY_QUIZ_LAST_DATE, "") ?: ""
    )
    val dailyQuizLastCompletedDate: StateFlow<String> = _dailyQuizLastCompletedDate.asStateFlow()

    private val _dailyQuizTotalCompleted = MutableStateFlow(prefs.getInt(KEY_QUIZ_TOTAL_COMPLETED, 0))
    val dailyQuizTotalCompleted: StateFlow<Int> = _dailyQuizTotalCompleted.asStateFlow()

    // --- Ramzan Sehri & Iftar Alerts ---
    private val _ramzanSehriAlertEnabled = MutableStateFlow(prefs.getBoolean(KEY_RAMZAN_SEHRI_ALERT, true))
    val ramzanSehriAlertEnabled: StateFlow<Boolean> = _ramzanSehriAlertEnabled.asStateFlow()

    private val _ramzanIftarAlertEnabled = MutableStateFlow(prefs.getBoolean(KEY_RAMZAN_IFTAR_ALERT, true))
    val ramzanIftarAlertEnabled: StateFlow<Boolean> = _ramzanIftarAlertEnabled.asStateFlow()

    private val _ramzanAlertLeadMinutes = MutableStateFlow(prefs.getInt(KEY_RAMZAN_ALERT_LEAD_MIN, 15))
    val ramzanAlertLeadMinutes: StateFlow<Int> = _ramzanAlertLeadMinutes.asStateFlow()

    // --- Hybrid Auth Remember Me & 4-Digit Quick PIN Unlock ---
    private val _rememberMeEnabled = MutableStateFlow(prefs.getBoolean(KEY_REMEMBER_ME, true))
    val rememberMeEnabled: StateFlow<Boolean> = _rememberMeEnabled.asStateFlow()

    private val _rememberedIdentifier = MutableStateFlow(prefs.getString(KEY_REMEMBERED_ID, "") ?: "")
    val rememberedIdentifier: StateFlow<String> = _rememberedIdentifier.asStateFlow()

    private val _quickPinHash = MutableStateFlow(prefs.getString(KEY_QUICK_PIN_HASH, "") ?: "")
    val quickPinHash: StateFlow<String> = _quickPinHash.asStateFlow()

    private val _quickPinRole = MutableStateFlow(prefs.getString(KEY_QUICK_PIN_ROLE, "") ?: "")
    val quickPinRole: StateFlow<String> = _quickPinRole.asStateFlow()

    val hasQuickPinConfigured: Boolean get() = _quickPinHash.value.isNotBlank()

    // --- Owner-Controlled Admin Email Allowlist ---
    private val _authorizedAdminEmails = MutableStateFlow(loadAuthorizedAdminEmails())
    val authorizedAdminEmails: StateFlow<Set<String>> = _authorizedAdminEmails.asStateFlow()

    @Volatile
    private var activeClaimUid: String = "default"
    @Volatile
    private var activeClaimAcademyId: String = "hqa_main"

    private val _claimedRollNumbers = MutableStateFlow<Set<String>>(emptySet())
    val claimedRollNumbers: StateFlow<Set<String>> = _claimedRollNumbers.asStateFlow()

    private val _academySetupCompleted = MutableStateFlow(false)
    val academySetupCompleted: StateFlow<Boolean> = _academySetupCompleted.asStateFlow()

    private fun claimedRollsKey(uid: String, academyId: String): String {
        val cleanUid = uid.trim().ifBlank { "default" }
        val cleanAcad = academyId.trim().ifBlank { "hqa_main" }
        return "claimed_board_rolls_${cleanUid}_${cleanAcad}"
    }

    private fun academySetupKey(uid: String, academyId: String): String {
        val cleanUid = uid.trim().ifBlank { "default" }
        val cleanAcad = academyId.trim().ifBlank { "hqa_main" }
        return "academy_setup_done_${cleanUid}_${cleanAcad}"
    }

    fun setActiveTenantForClaims(uid: String, academyId: String) {
        activeClaimUid = uid.trim().ifBlank { "default" }
        activeClaimAcademyId = academyId.trim().ifBlank { "hqa_main" }
        val key = claimedRollsKey(activeClaimUid, activeClaimAcademyId)
        _claimedRollNumbers.value = prefs.getStringSet(key, emptySet())
            ?.map { it.trim().uppercase(Locale.US) }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
        _academySetupCompleted.value = prefs.getBoolean(academySetupKey(activeClaimUid, activeClaimAcademyId), false)
    }

    fun markAcademySetupCompleted(completed: Boolean = true) {
        _academySetupCompleted.value = completed
        prefs.edit().putBoolean(academySetupKey(activeClaimUid, activeClaimAcademyId), completed).apply()
    }

    fun claimRollNumber(rollNumber: String) {
        val clean = rollNumber.trim().uppercase(Locale.US)
        if (clean.isBlank()) return
        val updated = (_claimedRollNumbers.value + clean).toSet()
        _claimedRollNumbers.value = updated
        prefs.edit().putStringSet(claimedRollsKey(activeClaimUid, activeClaimAcademyId), updated).apply()
    }

    fun unclaimRollNumber(rollNumber: String) {
        val clean = rollNumber.trim().uppercase(Locale.US)
        if (clean.isBlank()) return
        val updated = (_claimedRollNumbers.value - clean).toSet()
        _claimedRollNumbers.value = updated
        prefs.edit().putStringSet(claimedRollsKey(activeClaimUid, activeClaimAcademyId), updated).apply()
    }

    private fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        return runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.SYSTEM)
    }

    private fun loadPrayerMethod(): PrayerCalculationMethod {
        val raw = prefs.getString(KEY_PRAYER_METHOD, PrayerCalculationMethod.KARACHI.name)
            ?: PrayerCalculationMethod.KARACHI.name
        return runCatching { PrayerCalculationMethod.valueOf(raw) }.getOrDefault(PrayerCalculationMethod.KARACHI)
    }

    private fun loadAsrJuristic(): AsrJuristic {
        val raw = prefs.getString(KEY_ASR_JURISTIC, AsrJuristic.HANAFI.name) ?: AsrJuristic.HANAFI.name
        return runCatching { AsrJuristic.valueOf(raw) }.getOrDefault(AsrJuristic.HANAFI)
    }

    private fun loadAzanPrayerToggles(): Map<String, Boolean> =
        AZAN_KEYS.associateWith { key -> prefs.getBoolean("azan_toggle_$key", true) }

    private fun loadAutoSilentPrayerToggles(): Map<String, Boolean> =
        AZAN_KEYS.associateWith { key -> prefs.getBoolean("silent_toggle_$key", true) }

    private fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun loadTasbihTodayCount(): Int {
        val savedDate = prefs.getString(KEY_TASBIH_TODAY_DATE, "") ?: ""
        return if (savedDate == todayIsoDate()) prefs.getInt(KEY_TASBIH_TODAY_COUNT, 0) else 0
    }

    private fun loadSelectedQuranQariId(): String {
        val direct = prefs.getString(KEY_SELECTED_QURAN_QARI, null)?.takeIf { it.isNotBlank() }
        if (direct != null) return com.example.util.QuranQari.fromId(direct).id
        val legacy = appPrefsContext.getSharedPreferences("quran_audio_prefs", Context.MODE_PRIVATE)
            .getString("selected_qari", null)
        return com.example.util.QuranQari.fromId(legacy).id
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (_themeMode.value != mode) {
            _themeMode.value = mode
            prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        if (_soundEnabled.value != enabled) {
            _soundEnabled.value = enabled
            prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        }
    }

    fun setDeadlineAlertsEnabled(enabled: Boolean) {
        if (_deadlineAlertsEnabled.value != enabled) {
            _deadlineAlertsEnabled.value = enabled
            prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
        }
    }

    fun setLanguageMode(code: String) {
        val clean = if (code in listOf("EN", "UR", "BI")) code else "BI"
        if (_languageMode.value != clean) {
            _languageMode.value = clean
            prefs.edit().putString(KEY_LANGUAGE_MODE, clean).apply()
        }
    }

    fun setCityPreset(preset: CityLocationPreset) {
        _prayerCityName.value = preset.label
        _prayerLatitude.value = preset.latitude
        _prayerLongitude.value = preset.longitude
        _prayerTimezoneHours.value = preset.timezoneOffsetHours
        prefs.edit()
            .putString(KEY_PRAYER_CITY, preset.label)
            .putString(KEY_PRAYER_LAT, preset.latitude.toString())
            .putString(KEY_PRAYER_LON, preset.longitude.toString())
            .putString(KEY_PRAYER_TZ, preset.timezoneOffsetHours.toString())
            .apply()
    }

    fun setDeviceGpsLocation(cityLabel: String, latitude: Double, longitude: Double) {
        _prayerCityName.value = cityLabel
        _prayerLatitude.value = latitude
        _prayerLongitude.value = longitude
        _prayerTimezoneHours.value = null
        prefs.edit()
            .putString(KEY_PRAYER_CITY, cityLabel)
            .putString(KEY_PRAYER_LAT, latitude.toString())
            .putString(KEY_PRAYER_LON, longitude.toString())
            .remove(KEY_PRAYER_TZ)
            .apply()
    }

    fun setPrayerMethod(method: PrayerCalculationMethod) {
        _prayerMethod.value = method
        prefs.edit().putString(KEY_PRAYER_METHOD, method.name).apply()
    }

    fun setAsrJuristic(juristic: AsrJuristic) {
        _asrJuristic.value = juristic
        prefs.edit().putString(KEY_ASR_JURISTIC, juristic.name).apply()
    }

    fun setAzanMasterEnabled(enabled: Boolean) {
        _azanMasterEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AZAN_MASTER, enabled).apply()
    }

    fun setPrayerAzanEnabled(prayerKey: String, enabled: Boolean) {
        if (prayerKey !in AZAN_KEYS) return
        val updated = _azanPrayerToggles.value.toMutableMap().apply { put(prayerKey, enabled) }
        _azanPrayerToggles.value = updated
        prefs.edit().putBoolean("azan_toggle_$prayerKey", enabled).apply()
    }

    fun setCustomCityCoordinates(
        cityLabel: String,
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double?
    ) {
        val cleanLabel = cityLabel.trim().ifBlank { "Custom City" }
        _prayerCityName.value = cleanLabel
        _prayerLatitude.value = latitude
        _prayerLongitude.value = longitude
        _prayerTimezoneHours.value = timezoneOffsetHours
        val editor = prefs.edit()
            .putString(KEY_PRAYER_CITY, cleanLabel)
            .putString(KEY_PRAYER_LAT, latitude.toString())
            .putString(KEY_PRAYER_LON, longitude.toString())
        if (timezoneOffsetHours != null) {
            editor.putString(KEY_PRAYER_TZ, timezoneOffsetHours.toString())
        } else {
            editor.remove(KEY_PRAYER_TZ)
        }
        editor.apply()
    }

    fun setAutoSilentEnabled(enabled: Boolean) {
        _autoSilentEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SILENT_ENABLED, enabled).apply()
    }

    fun setAutoSilentDurationMinutes(minutes: Int) {
        val safe = minutes.coerceIn(5, 60)
        _autoSilentDurationMinutes.value = safe
        prefs.edit().putInt(KEY_AUTO_SILENT_DURATION, safe).apply()
    }

    fun setAutoSilentDelayMinutes(minutes: Int) {
        val safe = minutes.coerceIn(0, 30)
        _autoSilentDelayMinutes.value = safe
        prefs.edit().putInt(KEY_AUTO_SILENT_DELAY, safe).apply()
    }

    fun setPrayerAutoSilentEnabled(prayerKey: String, enabled: Boolean) {
        if (prayerKey !in AZAN_KEYS) return
        val updated = _autoSilentPrayerToggles.value.toMutableMap().apply { put(prayerKey, enabled) }
        _autoSilentPrayerToggles.value = updated
        prefs.edit().putBoolean("silent_toggle_$prayerKey", enabled).apply()
    }

    fun saveNamazSilentSession(
        active: Boolean,
        prayerName: String,
        priorInterruptionFilter: Int? = null,
        priorRingerMode: Int? = null
    ) {
        _isNamazSilentActive.value = active
        _activeSilentPrayerName.value = if (active) prayerName else ""
        val editor = prefs.edit()
            .putBoolean(KEY_IS_NAMAZ_SILENT_ACTIVE, active)
            .putString(KEY_ACTIVE_SILENT_PRAYER, if (active) prayerName else "")
        if (priorInterruptionFilter != null) {
            editor.putInt(KEY_SAVED_INTERRUPTION_FILTER, priorInterruptionFilter)
        }
        if (priorRingerMode != null) {
            editor.putInt(KEY_SAVED_RINGER_MODE, priorRingerMode)
        }
        editor.apply()
    }

    fun readSavedAudioState(): Pair<Int, Int>? {
        if (!prefs.contains(KEY_SAVED_INTERRUPTION_FILTER)) return null
        val filter = prefs.getInt(KEY_SAVED_INTERRUPTION_FILTER, -1)
        val ringer = prefs.getInt(KEY_SAVED_RINGER_MODE, -1)
        return filter to ringer
    }

    fun clearSavedAudioState() {
        _isNamazSilentActive.value = false
        _activeSilentPrayerName.value = ""
        prefs.edit()
            .putBoolean(KEY_IS_NAMAZ_SILENT_ACTIVE, false)
            .putString(KEY_ACTIVE_SILENT_PRAYER, "")
            .remove(KEY_SAVED_INTERRUPTION_FILTER)
            .remove(KEY_SAVED_RINGER_MODE)
            .apply()
    }

    fun setTasbihDhikrIndex(index: Int) {
        val safe = index.coerceIn(0, IslamicPrayerEngine.DHIKR_PRESETS.lastIndex)
        _tasbihDhikrIndex.value = safe
        _tasbihCurrentCount.value = 0
        val preset = IslamicPrayerEngine.DHIKR_PRESETS[safe]
        _tasbihTarget.value = preset.recommendedTarget
        prefs.edit()
            .putInt(KEY_TASBIH_DHIKR_INDEX, safe)
            .putInt(KEY_TASBIH_CURRENT, 0)
            .putInt(KEY_TASBIH_TARGET, preset.recommendedTarget)
            .apply()
    }

    fun setTasbihTarget(target: Int) {
        val safe = if (target in listOf(0, 33, 99, 100)) target else 33
        _tasbihTarget.value = safe
        prefs.edit().putInt(KEY_TASBIH_TARGET, safe).apply()
    }

    fun setTasbihVibrationEnabled(enabled: Boolean) {
        _tasbihVibrationEnabled.value = enabled
        prefs.edit().putBoolean(KEY_TASBIH_VIBRATE, enabled).apply()
    }

    /**
     * Increments Tasbih count, automatically rolling over when target is reached if target > 0,
     * and returns true when a full target cycle completes.
     */
    fun incrementTasbih(): Boolean {
        val today = todayIsoDate()
        val prevDate = prefs.getString(KEY_TASBIH_TODAY_DATE, "") ?: ""
        val baseToday = if (prevDate == today) _tasbihTodayCount.value else 0
        val target = _tasbihTarget.value
        val nextRaw = _tasbihCurrentCount.value + 1
        val completedCycle = target > 0 && nextRaw >= target
        val nextCurrent = if (completedCycle) target else nextRaw
        val nextToday = baseToday + 1
        val nextLifetime = _tasbihLifetimeCount.value + 1L
        val nextSets = if (completedCycle) _tasbihCompletedSets.value + 1 else _tasbihCompletedSets.value
        val activeIdx = _tasbihDhikrIndex.value

        val updatedDateMap = _tasbihHistoryByDate.value.toMutableMap().apply {
            this[today] = (this[today] ?: 0) + 1
        }
        val updatedDhikrMap = _tasbihTotalsByDhikr.value.toMutableMap().apply {
            this[activeIdx] = (this[activeIdx] ?: 0) + 1
        }

        _tasbihCurrentCount.value = nextCurrent
        _tasbihTodayCount.value = nextToday
        _tasbihLifetimeCount.value = nextLifetime
        _tasbihCompletedSets.value = nextSets
        _tasbihHistoryByDate.value = updatedDateMap
        _tasbihTotalsByDhikr.value = updatedDhikrMap

        prefs.edit()
            .putInt(KEY_TASBIH_CURRENT, nextCurrent)
            .putString(KEY_TASBIH_TODAY_DATE, today)
            .putInt(KEY_TASBIH_TODAY_COUNT, nextToday)
            .putLong(KEY_TASBIH_LIFETIME, nextLifetime)
            .putInt(KEY_TASBIH_SETS, nextSets)
            .putString(KEY_TASBIH_HISTORY_CSV, encodeIntMap(updatedDateMap))
            .putString(KEY_TASBIH_DHIKR_CSV, encodeIntMap(updatedDhikrMap.mapKeys { it.key.toString() }))
            .apply()
        return completedCycle
    }

    private fun loadTasbihHistoryByDate(): Map<String, Int> {
        val raw = prefs.getString(KEY_TASBIH_HISTORY_CSV, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { part ->
            val kv = part.split("=")
            if (kv.size == 2) kv[0] to (kv[1].toIntOrNull() ?: 0) else null
        }.toMap()
    }

    private fun loadTasbihTotalsByDhikr(): Map<Int, Int> {
        val raw = prefs.getString(KEY_TASBIH_DHIKR_CSV, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { part ->
            val kv = part.split("=")
            val key = kv.getOrNull(0)?.toIntOrNull()
            val value = kv.getOrNull(1)?.toIntOrNull()
            if (key != null && value != null) key to value else null
        }.toMap()
    }

    private fun encodeIntMap(map: Map<String, Int>): String =
        map.entries.sortedBy { it.key }.takeLast(365).joinToString(";") { "${it.key}=${it.value}" }

    fun toggleFlashBookmark(flashId: String): Boolean {
        val clean = flashId.trim()
        if (clean.isBlank()) return false
        val current = _bookmarkedFlashIds.value.toMutableSet()
        val added = if (current.contains(clean)) {
            current.remove(clean)
            false
        } else {
            current.add(clean)
            true
        }
        val immutable = current.toSet()
        _bookmarkedFlashIds.value = immutable
        prefs.edit().putStringSet(KEY_BOOKMARKED_FLASHES, immutable).apply()
        return added
    }

    fun resetTasbihSession() {
        _tasbihCurrentCount.value = 0
        prefs.edit().putInt(KEY_TASBIH_CURRENT, 0).apply()
    }

    fun setSelectedQuranQari(qariId: String) {
        val resolved = com.example.util.QuranQari.fromId(qariId).id
        if (_selectedQuranQariId.value != resolved) {
            _selectedQuranQariId.value = resolved
        }
        prefs.edit().putString(KEY_SELECTED_QURAN_QARI, resolved).apply()
        appPrefsContext.getSharedPreferences("quran_audio_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("selected_qari", resolved)
            .apply()
    }

    fun saveLastReadQuranPosition(surahNumber: Int, surahName: String, ayahNumber: Int = 1) {
        if (surahNumber !in 1..114) return
        val safeAyah = ayahNumber.coerceAtLeast(1)
        _lastReadSurahNumber.value = surahNumber
        _lastReadSurahName.value = surahName
        _lastReadAyahNumber.value = safeAyah
        prefs.edit()
            .putInt(KEY_LAST_READ_SURAH_NUM, surahNumber)
            .putString(KEY_LAST_READ_SURAH_NAME, surahName)
            .putInt(KEY_LAST_READ_AYAH_NUM, safeAyah)
            .apply()
    }

    fun toggleAyahBookmark(surahNumber: Int, ayahNumber: Int): Boolean {
        if (surahNumber !in 1..114 || ayahNumber < 1) return false
        val key = "${surahNumber}_$ayahNumber"
        val current = _bookmarkedAyahKeys.value.toMutableSet()
        val added = if (current.contains(key)) {
            current.remove(key)
            false
        } else {
            current.add(key)
            true
        }
        val immutable = current.toSet()
        _bookmarkedAyahKeys.value = immutable
        prefs.edit().putStringSet(KEY_BOOKMARKED_AYAHS, immutable).apply()
        return added
    }

    /**
     * Persists a completed Daily Quranic / Tajweed quiz attempt.
     * For Daily Challenge runs, streak increments only if yesterday was the last completed date
     * (and never double-increments on the same day).
     */
    fun recordDailyQuizCompletion(
        dateStr: String,
        score: Int,
        total: Int,
        xpEarned: Int,
        isDailyChallenge: Boolean
    ): Int {
        val safeTotal = total.coerceAtLeast(1)
        val pct = ((score.coerceIn(0, safeTotal) * 100f) / safeTotal).toInt().coerceIn(0, 100)
        val nextXp = (_dailyQuizTotalXp.value + xpEarned.coerceAtLeast(0)).coerceAtLeast(0)
        val nextBest = maxOf(_dailyQuizBestScorePct.value, pct)
        val nextCompleted = _dailyQuizTotalCompleted.value + 1

        var nextStreak = _dailyQuizStreak.value
        var nextLastDate = _dailyQuizLastCompletedDate.value

        if (isDailyChallenge && dateStr.isNotBlank()) {
            if (nextLastDate != dateStr) {
                nextStreak = if (isConsecutivePreviousDay(nextLastDate, dateStr)) {
                    nextStreak + 1
                } else {
                    1
                }
                nextLastDate = dateStr
            }
        }

        _dailyQuizStreak.value = nextStreak
        _dailyQuizTotalXp.value = nextXp
        _dailyQuizBestScorePct.value = nextBest
        _dailyQuizLastCompletedDate.value = nextLastDate
        _dailyQuizTotalCompleted.value = nextCompleted

        prefs.edit()
            .putInt(KEY_QUIZ_STREAK, nextStreak)
            .putInt(KEY_QUIZ_TOTAL_XP, nextXp)
            .putInt(KEY_QUIZ_BEST_SCORE_PCT, nextBest)
            .putString(KEY_QUIZ_LAST_DATE, nextLastDate)
            .putInt(KEY_QUIZ_TOTAL_COMPLETED, nextCompleted)
            .apply()

        return nextStreak
    }

    private fun isConsecutivePreviousDay(previousDate: String, currentDate: String): Boolean {
        if (previousDate.isBlank() || currentDate.isBlank()) return false
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val prev = fmt.parse(previousDate) ?: return false
            val curr = fmt.parse(currentDate) ?: return false
            val diffDays = ((curr.time - prev.time) + 3_600_000L) / 86_400_000L
            diffDays == 1L
        }.getOrDefault(false)
    }

    fun setRamzanSehriAlertEnabled(enabled: Boolean) {
        _ramzanSehriAlertEnabled.value = enabled
        prefs.edit().putBoolean(KEY_RAMZAN_SEHRI_ALERT, enabled).apply()
    }

    fun setRamzanIftarAlertEnabled(enabled: Boolean) {
        _ramzanIftarAlertEnabled.value = enabled
        prefs.edit().putBoolean(KEY_RAMZAN_IFTAR_ALERT, enabled).apply()
    }

    fun setRamzanAlertLeadMinutes(minutes: Int) {
        val safe = minutes.coerceIn(0, 45)
        _ramzanAlertLeadMinutes.value = safe
        prefs.edit().putInt(KEY_RAMZAN_ALERT_LEAD_MIN, safe).apply()
    }

    fun setRememberMe(enabled: Boolean, identifier: String = _rememberedIdentifier.value) {
        _rememberMeEnabled.value = enabled
        val cleanId = if (enabled) identifier.trim() else ""
        _rememberedIdentifier.value = cleanId
        prefs.edit()
            .putBoolean(KEY_REMEMBER_ME, enabled)
            .putString(KEY_REMEMBERED_ID, cleanId)
            .apply()
    }

    fun saveQuickPin(pin: String, roleName: String) {
        val clean = pin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) return
        val hashed = hashPin(clean)
        _quickPinHash.value = hashed
        _quickPinRole.value = roleName
        prefs.edit()
            .putString(KEY_QUICK_PIN_HASH, hashed)
            .putString(KEY_QUICK_PIN_ROLE, roleName)
            .apply()
    }

    fun verifyQuickPin(pin: String): Boolean {
        val stored = _quickPinHash.value
        if (stored.isBlank()) return false
        return stored == hashPin(pin.trim())
    }

    fun clearQuickPin() {
        _quickPinHash.value = ""
        _quickPinRole.value = ""
        prefs.edit()
            .remove(KEY_QUICK_PIN_HASH)
            .remove(KEY_QUICK_PIN_ROLE)
            .apply()
    }

    private fun hashPin(pin: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("hqa_quick_pin_salt_v1:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun normalizeEmail(email: String?): String = email?.trim()?.lowercase(Locale.US).orEmpty()

    private fun isValidEmailFormat(email: String): Boolean =
        Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(email)

    private fun loadAuthorizedAdminEmails(): Set<String> {
        val saved = prefs.getStringSet(KEY_AUTHORIZED_ADMIN_EMAILS, emptySet())
            ?.map { normalizeEmail(it) }
            ?.filter { it.isNotBlank() && isValidEmailFormat(it) }
            ?: emptyList()
        return (OWNER_ADMIN_EMAILS + saved).toSortedSet()
    }

    fun isOwnerEmail(email: String?): Boolean = normalizeEmail(email) in OWNER_ADMIN_EMAILS

    fun isAuthorizedAdminEmail(email: String?): Boolean {
        val clean = normalizeEmail(email)
        if (clean.isBlank()) return false
        return clean in OWNER_ADMIN_EMAILS || clean in _authorizedAdminEmails.value
    }

    fun addAuthorizedAdminEmail(email: String, actingEmail: String?): Result<Set<String>> {
        if (!isOwnerEmail(actingEmail)) {
            return Result.failure(SecurityException("Only an Academy Owner can add Admin emails."))
        }
        val clean = normalizeEmail(email)
        if (!isValidEmailFormat(clean)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        val updated = (_authorizedAdminEmails.value + OWNER_ADMIN_EMAILS + clean).toSortedSet()
        _authorizedAdminEmails.value = updated
        prefs.edit().putStringSet(KEY_AUTHORIZED_ADMIN_EMAILS, updated).apply()
        return Result.success(updated)
    }

    fun removeAuthorizedAdminEmail(email: String, actingEmail: String?): Result<Set<String>> {
        if (!isOwnerEmail(actingEmail)) {
            return Result.failure(SecurityException("Only an Academy Owner can remove Admin emails."))
        }
        val clean = normalizeEmail(email)
        if (clean in OWNER_ADMIN_EMAILS) {
            return Result.failure(IllegalArgumentException("Academy Owner emails cannot be removed."))
        }
        val updated = ((_authorizedAdminEmails.value - clean) + OWNER_ADMIN_EMAILS).toSortedSet()
        _authorizedAdminEmails.value = updated
        prefs.edit().putStringSet(KEY_AUTHORIZED_ADMIN_EMAILS, updated).apply()
        return Result.success(updated)
    }

    companion object {
        const val OWNER_ADMIN_EMAIL = "mra788915@gmail.com"
        const val SECONDARY_OWNER_ADMIN_EMAIL = "ra0857193@gmail.com"
        val OWNER_ADMIN_EMAILS: Set<String> = linkedSetOf(
            OWNER_ADMIN_EMAIL,
            SECONDARY_OWNER_ADMIN_EMAIL
        )
        private const val PREFS_NAME = "hqa_app_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_ALERTS_ENABLED = "deadline_alerts_enabled"
        private const val KEY_LANGUAGE_MODE = "language_mode"

        private const val KEY_PRAYER_CITY = "prayer_city"
        private const val KEY_PRAYER_LAT = "prayer_lat"
        private const val KEY_PRAYER_LON = "prayer_lon"
        private const val KEY_PRAYER_TZ = "prayer_tz"
        private const val KEY_PRAYER_METHOD = "prayer_method"
        private const val KEY_ASR_JURISTIC = "asr_juristic"
        private const val KEY_AZAN_MASTER = "azan_master_enabled"
        private const val KEY_AUTO_SILENT_ENABLED = "auto_silent_enabled"
        private const val KEY_AUTO_SILENT_DURATION = "auto_silent_duration_min"
        private const val KEY_AUTO_SILENT_DELAY = "auto_silent_delay_min"
        private const val KEY_IS_NAMAZ_SILENT_ACTIVE = "is_namaz_silent_active"
        private const val KEY_ACTIVE_SILENT_PRAYER = "active_silent_prayer"
        private const val KEY_SAVED_INTERRUPTION_FILTER = "saved_interruption_filter"
        private const val KEY_SAVED_RINGER_MODE = "saved_ringer_mode"

        private const val KEY_TASBIH_DHIKR_INDEX = "tasbih_dhikr_idx"
        private const val KEY_TASBIH_TARGET = "tasbih_target"
        private const val KEY_TASBIH_CURRENT = "tasbih_current"
        private const val KEY_TASBIH_TODAY_DATE = "tasbih_today_date"
        private const val KEY_TASBIH_TODAY_COUNT = "tasbih_today_count"
        private const val KEY_TASBIH_LIFETIME = "tasbih_lifetime"
        private const val KEY_TASBIH_VIBRATE = "tasbih_vibrate"
        private const val KEY_TASBIH_SETS = "tasbih_completed_sets"
        private const val KEY_TASBIH_HISTORY_CSV = "tasbih_history_csv"
        private const val KEY_TASBIH_DHIKR_CSV = "tasbih_dhikr_totals_csv"
        private const val KEY_BOOKMARKED_FLASHES = "bookmarked_flash_ids"

        private const val KEY_SELECTED_QURAN_QARI = "selected_quran_qari_id"
        private const val KEY_LAST_READ_SURAH_NUM = "last_read_surah_num"
        private const val KEY_LAST_READ_SURAH_NAME = "last_read_surah_name"
        private const val KEY_LAST_READ_AYAH_NUM = "last_read_ayah_num"
        private const val KEY_BOOKMARKED_AYAHS = "bookmarked_ayah_keys"

        private const val KEY_QUIZ_STREAK = "daily_quiz_streak"
        private const val KEY_QUIZ_TOTAL_XP = "daily_quiz_total_xp"
        private const val KEY_QUIZ_BEST_SCORE_PCT = "daily_quiz_best_score_pct"
        private const val KEY_QUIZ_LAST_DATE = "daily_quiz_last_completed_date"
        private const val KEY_QUIZ_TOTAL_COMPLETED = "daily_quiz_total_completed"

        private const val KEY_RAMZAN_SEHRI_ALERT = "ramzan_sehri_alert_enabled"
        private const val KEY_RAMZAN_IFTAR_ALERT = "ramzan_iftar_alert_enabled"
        private const val KEY_RAMZAN_ALERT_LEAD_MIN = "ramzan_alert_lead_min"

        private const val KEY_REMEMBER_ME = "auth_remember_me_enabled"
        private const val KEY_REMEMBERED_ID = "auth_remembered_identifier"
        private const val KEY_QUICK_PIN_HASH = "auth_quick_pin_hash"
        private const val KEY_QUICK_PIN_ROLE = "auth_quick_pin_role"
        private const val KEY_AUTHORIZED_ADMIN_EMAILS = "authorized_admin_emails"

        val AZAN_KEYS = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")

        @Volatile
        private var instance: AppSettingsManager? = null

        fun getInstance(context: Context): AppSettingsManager {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && existing.appPrefsContext === appCtx) {
                return existing
            }
            return synchronized(this) {
                val locked = instance
                if (locked != null && locked.appPrefsContext === appCtx) {
                    locked
                } else {
                    AppSettingsManager(appCtx).also { instance = it }
                }
            }
        }
    }
}
