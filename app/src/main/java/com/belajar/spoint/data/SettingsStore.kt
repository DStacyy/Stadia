package com.belajar.spoint.data

import android.content.Context
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.AutoSwitchSensitivity
import com.belajar.spoint.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("spoint_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _sensitivity = MutableStateFlow(loadSensitivity())
    val sensitivity: StateFlow<AutoSwitchSensitivity> = _sensitivity.asStateFlow()

    private val _language = MutableStateFlow(loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _voiceCoachEnabled = MutableStateFlow(prefs.getBoolean(KEY_VOICE_COACH, true))
    val voiceCoachEnabled: StateFlow<Boolean> = _voiceCoachEnabled.asStateFlow()

    private val _countdownSeconds = MutableStateFlow(prefs.getInt(KEY_COUNTDOWN, 5))
    val countdownSeconds: StateFlow<Int> = _countdownSeconds.asStateFlow()

    private val _recordRoutePolyline = MutableStateFlow(prefs.getBoolean(KEY_RECORD_ROUTE, true))
    val recordRoutePolyline: StateFlow<Boolean> = _recordRoutePolyline.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setSensitivity(sensitivity: AutoSwitchSensitivity) {
        prefs.edit().putString(KEY_SENSITIVITY, sensitivity.name).apply()
        _sensitivity.value = sensitivity
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _language.value = language
    }

    fun setVoiceCoachEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_COACH, enabled).apply()
        _voiceCoachEnabled.value = enabled
    }

    fun setCountdownSeconds(seconds: Int) {
        val safe = seconds.coerceIn(0, 15)
        prefs.edit().putInt(KEY_COUNTDOWN, safe).apply()
        _countdownSeconds.value = safe
    }

    fun setRecordRoutePolyline(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RECORD_ROUTE, enabled).apply()
        _recordRoutePolyline.value = enabled
    }

    fun getDismissedMajorTag(): String = prefs.getString(KEY_DISMISSED_UPDATE_TAG, "") ?: ""

    fun setDismissedMajorTag(tag: String) {
        prefs.edit().putString(KEY_DISMISSED_UPDATE_TAG, tag).apply()
    }

    private fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    private fun loadSensitivity(): AutoSwitchSensitivity {
        val raw = prefs.getString(KEY_SENSITIVITY, AutoSwitchSensitivity.NORMAL.name)
        return runCatching { AutoSwitchSensitivity.valueOf(raw ?: AutoSwitchSensitivity.NORMAL.name) }
            .getOrDefault(AutoSwitchSensitivity.NORMAL)
    }

    private fun loadLanguage(): AppLanguage {
        val raw = prefs.getString(KEY_LANGUAGE, AppLanguage.INDONESIAN.name)
        return runCatching { AppLanguage.valueOf(raw ?: AppLanguage.INDONESIAN.name) }
            .getOrDefault(AppLanguage.INDONESIAN)
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_SENSITIVITY = "auto_switch_sensitivity"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_VOICE_COACH = "voice_coach_enabled"
        private const val KEY_COUNTDOWN = "countdown_seconds"
        private const val KEY_RECORD_ROUTE = "record_route_polyline"
        private const val KEY_DISMISSED_UPDATE_TAG = "dismissed_update_tag"

        @Volatile
        private var instance: SettingsStore? = null

        fun getInstance(context: Context): SettingsStore {
            return instance ?: synchronized(this) {
                instance ?: SettingsStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
