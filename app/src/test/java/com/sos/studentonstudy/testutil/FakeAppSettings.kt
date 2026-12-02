package com.sos.studentonstudy.testutil

import com.sos.studentonstudy.data.AppLanguage
import com.sos.studentonstudy.data.AppSettings
import com.sos.studentonstudy.data.FontSize
import com.sos.studentonstudy.data.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory AppSettings for tests: no SharedPreferences, no Context. */
class FakeAppSettings(
    themeMode: ThemeMode = ThemeMode.Light,
    fontSize: FontSize = FontSize.Medium,
    language: AppLanguage = AppLanguage.English,
    onboardingSeen: Boolean = false
) : AppSettings {
    private val _themeMode = MutableStateFlow(themeMode)
    private val _fontSize = MutableStateFlow(fontSize)
    private val _language = MutableStateFlow(language)
    private val _onboardingSeen = MutableStateFlow(onboardingSeen)
    override val themeMode: StateFlow<ThemeMode> = _themeMode
    override val fontSize: StateFlow<FontSize> = _fontSize
    override val language: StateFlow<AppLanguage> = _language
    override val onboardingSeen: StateFlow<Boolean> = _onboardingSeen

    override fun setThemeMode(mode: ThemeMode) { _themeMode.value = mode }
    override fun setFontSize(size: FontSize) { _fontSize.value = size }
    override fun setLanguage(language: AppLanguage) { _language.value = language }
    override fun markOnboardingSeen() { _onboardingSeen.value = true }
}
