package com.sos.studentonstudy.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosLavender
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.StepDots
import com.sos.studentonstudy.ui.Text

/** Number of progress dots in the setup flow (Who are you? … What do you want to learn?). */
internal const val SETUP_DOT_COUNT = 6

/**
 * Lavender fill for selected cards and icon circles. The fixed [SosLavender] is too bright behind
 * light text in dark mode, so there it becomes a faint purple tint instead.
 */
internal val SetupLavender: Color
    @Composable @ReadOnlyComposable
    get() = if (SosSurface.luminance() < 0.5f) SosPurple.copy(alpha = 0.22f) else SosLavender

/**
 * Frame of a setup step: scrollable content under a purple title, then the progress dots
 * (when [dot] is set), an optional error and the pinned "Continue" button, as in the Figma.
 */
@Composable
internal fun SetupStepScaffold(
    dot: Int?,
    onContinue: () -> Unit,
    buttonText: String = "Continue",
    loading: Boolean = false,
    error: String? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(SosSurface).imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(56.dp))
            content()
            Spacer(Modifier.height(24.dp))
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            if (error != null) {
                Text(error, color = SosError, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 12.dp))
            }
            if (dot != null) {
                StepDots(SETUP_DOT_COUNT, dot)
                Spacer(Modifier.height(28.dp))
            }
            SosButton(buttonText, onContinue, loading = loading)
            if (below != null) below()
        }
    }
}

/** Centers [content] horizontally inside a full-width box. */
@Composable
internal fun Centered(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}
