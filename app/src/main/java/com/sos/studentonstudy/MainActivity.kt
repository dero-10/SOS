package com.sos.studentonstudy

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sos.studentonstudy.data.ThemeMode
import com.sos.studentonstudy.ui.SosTheme
import com.sos.studentonstudy.ui.navigation.SosNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as SosApplication).container
        val isLoggedIn = container.authRepository.isLoggedIn
        setContent {
            val themeMode by container.settings.themeMode.collectAsStateWithLifecycle()
            val fontSize by container.settings.fontSize.collectAsStateWithLifecycle()
            val language by container.settings.language.collectAsStateWithLifecycle()
            val onboardingSeen = container.settings.onboardingSeen.value
            val dark = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                ThemeMode.System -> isSystemInDarkTheme()
            }
            SideEffect {
                window.statusBarColor = (if (dark) 0xFF121212 else 0xFFF4F4F4).toInt()
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = if (dark) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
            // Display Setting → Font Size scales all text on top of the device's own font scale.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * fontSize.scale)) {
                SosTheme(darkTheme = dark, language = language) {
                    SosNavHost(isLoggedIn = isLoggedIn, onboardingSeen = onboardingSeen)
                }
            }
        }
    }
}
