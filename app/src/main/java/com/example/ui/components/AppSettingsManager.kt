package com.example.ui.components

import android.content.Context
import android.content.SharedPreferences
import com.example.data.models.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppSettingsManager private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _deadlineAlertsEnabled = MutableStateFlow(prefs.getBoolean(KEY_ALERTS_ENABLED, true))
    val deadlineAlertsEnabled: StateFlow<Boolean> = _deadlineAlertsEnabled.asStateFlow()

    @Volatile
    private var activeClaimUid: String = "default"
    @Volatile
    private var activeClaimAcademyId: String = "hqa_main"

    private val _claimedRollNumbers = MutableStateFlow<Set<String>>(emptySet())
    val claimedRollNumbers: StateFlow<Set<String>> = _claimedRollNumbers.asStateFlow()

    private fun claimedRollsKey(uid: String, academyId: String): String {
        val cleanUid = uid.trim().ifBlank { "default" }
        val cleanAcad = academyId.trim().ifBlank { "hqa_main" }
        return "claimed_board_rolls_${cleanUid}_${cleanAcad}"
    }

    fun setActiveTenantForClaims(uid: String, academyId: String) {
        activeClaimUid = uid.trim().ifBlank { "default" }
        activeClaimAcademyId = academyId.trim().ifBlank { "hqa_main" }
        val key = claimedRollsKey(activeClaimUid, activeClaimAcademyId)
        _claimedRollNumbers.value = prefs.getStringSet(key, emptySet())
            ?.map { it.trim().uppercase(java.util.Locale.US) }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun claimRollNumber(rollNumber: String) {
        val clean = rollNumber.trim().uppercase(java.util.Locale.US)
        if (clean.isBlank()) return
        val updated = (_claimedRollNumbers.value + clean).toSet()
        _claimedRollNumbers.value = updated
        prefs.edit().putStringSet(claimedRollsKey(activeClaimUid, activeClaimAcademyId), updated).apply()
    }

    fun unclaimRollNumber(rollNumber: String) {
        val clean = rollNumber.trim().uppercase(java.util.Locale.US)
        if (clean.isBlank()) return
        val updated = (_claimedRollNumbers.value - clean).toSet()
        _claimedRollNumbers.value = updated
        prefs.edit().putStringSet(claimedRollsKey(activeClaimUid, activeClaimAcademyId), updated).apply()
    }

    private fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        return runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.SYSTEM)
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

    companion object {
        private const val PREFS_NAME = "hqa_app_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_ALERTS_ENABLED = "deadline_alerts_enabled"

        @Volatile
        private var instance: AppSettingsManager? = null

        fun getInstance(context: Context): AppSettingsManager {
            return instance ?: synchronized(this) {
                instance ?: AppSettingsManager(context).also { instance = it }
            }
        }
    }
}
