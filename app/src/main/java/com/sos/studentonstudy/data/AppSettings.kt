package com.sos.studentonstudy.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** App language, as shown in Profile → Language. */
enum class AppLanguage(val code: String, val label: String) {
    English("en", "English"),
    Indonesian("id", "Bahasa Indonesia");

    companion object {
        fun fromCode(code: String?) = entries.firstOrNull { it.code == code } ?: English
    }
}

/** Profile → Display Setting → Theme Mode. */
enum class ThemeMode(val label: String, val description: String) {
    Light("Light", "Bright and clean interface"),
    Dark("Dark", "Easy on the eyes at night"),
    System("System", "Follows device settings");

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: Light
    }
}

/** Profile → Display Setting → Font Size; [scale] multiplies every text size in the app. */
enum class FontSize(val label: String, val scale: Float) {
    Small("Small", 0.9f),
    Medium("Medium", 1f),
    Large("Large", 1.15f);

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: Medium
    }
}

/** Display preferences and first-run flags, exposed as flows; tests can supply an in-memory version. */
interface AppSettings {
    val themeMode: StateFlow<ThemeMode>
    val fontSize: StateFlow<FontSize>
    val language: StateFlow<AppLanguage>
    /** True once the user has passed the onboarding page (Get Started, Skip or Log in). */
    val onboardingSeen: StateFlow<Boolean>
    fun setThemeMode(mode: ThemeMode)
    fun setFontSize(size: FontSize)
    fun setLanguage(language: AppLanguage)
    fun markOnboardingSeen()
}

/** [AppSettings] kept in SharedPreferences. */
class AppSettingsImpl(context: Context) : AppSettings {
    private val prefs = context.getSharedPreferences("sos_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        // Older installs stored a dark-mode boolean; carry it over.
        prefs.getString(KEY_THEME, null)?.let(ThemeMode::fromName)
            ?: if (prefs.getBoolean(KEY_DARK_LEGACY, false)) ThemeMode.Dark else ThemeMode.Light
    )
    private val _fontSize = MutableStateFlow(FontSize.fromName(prefs.getString(KEY_FONT, null)))
    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)))
    private val _onboardingSeen = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING, false))

    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()
    override val fontSize: StateFlow<FontSize> = _fontSize.asStateFlow()
    override val language: StateFlow<AppLanguage> = _language.asStateFlow()
    override val onboardingSeen: StateFlow<Boolean> = _onboardingSeen.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    override fun setFontSize(size: FontSize) {
        prefs.edit().putString(KEY_FONT, size.name).apply()
        _fontSize.value = size
    }

    override fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _language.value = language
    }

    override fun markOnboardingSeen() {
        prefs.edit().putBoolean(KEY_ONBOARDING, true).apply()
        _onboardingSeen.value = true
    }

    private companion object {
        const val KEY_DARK_LEGACY = "dark_mode"
        const val KEY_THEME = "theme_mode"
        const val KEY_FONT = "font_size"
        const val KEY_LANGUAGE = "language"
        const val KEY_ONBOARDING = "onboarding_seen"
    }
}
