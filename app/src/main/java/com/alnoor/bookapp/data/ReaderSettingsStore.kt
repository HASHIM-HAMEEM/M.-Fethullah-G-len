package com.alnoor.bookapp.data

import android.content.Context
import com.alnoor.bookapp.domain.model.AppLanguage
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderSettings
import com.alnoor.bookapp.domain.model.ReaderTextAlign
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ReaderSettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("alnoor_qaf_prefs_v5", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<ReaderSettings> = _settings.asStateFlow()

    private fun load(): ReaderSettings = ReaderSettings(
        language = AppLanguage.fromKey(prefs.getString(KEY_LANG, AppLanguage.ENGLISH.key).orEmpty()),
        theme = ReaderTheme.fromKey(prefs.getString(KEY_THEME, ReaderTheme.SOFT_WHITE.key).orEmpty()),
        readingMode = ReadingMode.fromKey(prefs.getString(KEY_MODE, ReadingMode.SCROLL.key).orEmpty()),
        fontSizeSp = prefs.getFloat(KEY_FONT_SIZE, 19f).coerceIn(15f, 28f),
        lineHeightMultiplier = prefs.getFloat(KEY_LINE_HEIGHT, 1.85f).coerceIn(1.5f, 2.3f),
        fontStyle = ReaderFontStyle.fromKey(prefs.getString(KEY_FONT_STYLE, ReaderFontStyle.NASKH.key).orEmpty()),
        textAlign = ReaderTextAlign.fromKey(prefs.getString(KEY_TEXT_ALIGN, ReaderTextAlign.START.key).orEmpty()),
        keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
        dailyGoalMinutes = prefs.getInt(KEY_DAILY_GOAL_MIN, 15).coerceIn(5, 180),
        audioSpeed = prefs.getFloat(KEY_AUDIO_SPEED, 1.0f).coerceIn(0.75f, 1.5f),
        hasCompletedOnboarding = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
    )

    fun update(transform: (ReaderSettings) -> ReaderSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_LANG, next.language.key)
            .putString(KEY_THEME, next.theme.key)
            .putString(KEY_MODE, next.readingMode.key)
            .putFloat(KEY_FONT_SIZE, next.fontSizeSp)
            .putFloat(KEY_LINE_HEIGHT, next.lineHeightMultiplier)
            .putString(KEY_FONT_STYLE, next.fontStyle.key)
            .putString(KEY_TEXT_ALIGN, next.textAlign.key)
            .putBoolean(KEY_KEEP_SCREEN_ON, next.keepScreenOn)
            .putInt(KEY_DAILY_GOAL_MIN, next.dailyGoalMinutes)
            .putFloat(KEY_AUDIO_SPEED, next.audioSpeed)
            .putBoolean(KEY_ONBOARDING_DONE, next.hasCompletedOnboarding)
            .apply()
    }

    companion object {
        private const val KEY_LANG = "language"
        private const val KEY_THEME = "theme"
        private const val KEY_MODE = "mode"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_LINE_HEIGHT = "line_height"
        private const val KEY_FONT_STYLE = "font_style"
        private const val KEY_TEXT_ALIGN = "text_align"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_DAILY_GOAL_MIN = "daily_goal_minutes"
        private const val KEY_AUDIO_SPEED = "audio_speed"
        private const val KEY_ONBOARDING_DONE = "onboarding_done_v1"
    }
}
