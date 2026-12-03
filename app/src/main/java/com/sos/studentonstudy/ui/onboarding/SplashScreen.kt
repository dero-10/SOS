package com.sos.studentonstudy.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosWordmark
import kotlinx.coroutines.delay

private const val SPLASH_MILLIS = 1_200L
/** Pale blue-green at the bottom of the Figma splash gradient. */
private val SplashBottom = Color(0xFFD3E8EA)

/** Figma 01: purple-to-pale gradient with the S.O.S wordmark, shown briefly on every launch. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        delay(SPLASH_MILLIS)
        finish()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SosPurple, SplashBottom))),
        contentAlignment = Alignment.Center
    ) {
        SosWordmark(fontSize = 36.sp)
    }
}

