package com.sos.studentonstudy.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sos.studentonstudy.R

// Shared pieces of the second Figma revision (onboarding, setup and settings screens).

internal val LinkedInBlue = Color(0xFF0A66C2)
/** Light lavender used for selected options and icon circles in the Figma (role cards, language row, bell). */
internal val SosLavender = Color(0xFFEEF0FF)
internal val SosSuccessText = Color(0xFF16A34A)
internal val SosSuccessBg = Color(0xFFDCFCE7)

/** "S.O.S" wordmark in purple, as on Splash / Onboarding / Login / Sign Up. */
@Composable
internal fun SosWordmark(modifier: Modifier = Modifier, fontSize: TextUnit = 36.sp) {
    Text("S.O.S", modifier = modifier, color = SosPurple, fontSize = fontSize, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
}

/** Progress dots for the setup steps: the current one is purple, the rest gray. */
@Composable
internal fun StepDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            Box(Modifier.size(14.dp).background(if (index == current) SosPurple else SosStroke, CircleShape))
        }
    }
}

/** Onboarding pager indicator: the current page is a wide pill. */
@Composable
internal fun PageIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            Box(
                Modifier
                    .height(8.dp)
                    .width(if (index == current) 24.dp else 8.dp)
                    .background(if (index == current) SosPurple else SosStroke, CircleShape)
            )
        }
    }
}

/** Purple header with rounded bottom corners, a white back arrow and a big white title (Language, Display, Balance, History). */
@Composable
internal fun PurpleHeader(title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SosPurple, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 18.dp)
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
        } else {
            Spacer(Modifier.height(24.dp))
        }
        Text(title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
    }
}

/** Purple screen title + gray subtitle used at the top of every setup step. */
@Composable
internal fun SetupTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(title, color = SosPurple, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) {
            Spacer(Modifier.height(8.dp))
            Text(subtitle, color = SosMuted, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

/**
 * Gray rounded input without a label: the field style of the new Login / Sign Up / setup screens.
 * [trailing] is drawn inside the field on the right (a "Verified" pill, a password toggle, a dropdown arrow).
 * With [singleLine] false the field grows from [minHeight].
 */
@Composable
internal fun FilledField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    minHeight: Dp = 44.dp,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            enabled = enabled,
            textStyle = TextStyle(color = SosText, fontSize = 15.sp, fontFamily = Inter),
            cursorBrush = SolidColor(SosPurple),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .background(SosField, RoundedCornerShape(10.dp))
                        .border(1.dp, if (error != null) SosError else SosStroke.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, color = SosMuted, fontSize = 15.sp)
                        inner()
                    }
                    if (trailing != null) {
                        Spacer(Modifier.width(8.dp))
                        trailing()
                    }
                }
            }
        )
        if (error != null) FieldError(error)
    }
}

/** Small green pill, "Verified" by default (LinkedIn card, LinkedIn Profile field, profile badge). */
@Composable
internal fun VerifiedPill(text: String = "Verified", modifier: Modifier = Modifier) {
    Text(
        text,
        color = SosSuccessText,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier.background(SosSuccessBg, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

/** Blue LinkedIn "in" square (social sign-in row, Connect LinkedIn). */
@Composable
internal fun LinkedInLogo(size: Dp, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(size).background(LinkedInBlue, RoundedCornerShape(size * 0.08f)), contentAlignment = Alignment.Center) {
        Text("in", color = Color.White, fontSize = (size.value * 0.55f).sp, fontWeight = FontWeight.Bold)
    }
}

/** Multicolor Google "G". */
@Composable
internal fun GoogleLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.ic_google), contentDescription = "Google", modifier = modifier.size(size))
}

/** "[label]" + Google and LinkedIn buttons under the Login / Sign Up form. */
@Composable
internal fun SocialSignInRow(label: String, onGoogle: () -> Unit, onLinkedIn: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = SosMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            GoogleLogo(46.dp, Modifier.clickable(onClick = onGoogle))
            LinkedInLogo(46.dp, Modifier.clickable(onClick = onLinkedIn))
        }
    }
}

/** Shortens a saved LinkedIn URL for display: "https://www.linkedin.com/in/x/" → "linkedin.com/in/x". */
internal fun displayLinkedin(url: String): String =
    url.trim().removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

/**
 * Validates and normalizes a LinkedIn profile link typed by the user. Returns the full https URL,
 * or null when [input] is not a linkedin.com/in/... link. Blank input is the caller's decision.
 */
internal fun normalizeLinkedin(input: String): String? {
    val trimmed = input.trim()
    val withoutScheme = trimmed.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    if (!withoutScheme.startsWith("linkedin.com/in/", ignoreCase = true)) return null
    val handle = withoutScheme.substring("linkedin.com/in/".length).trimEnd('/')
    if (handle.isEmpty() || handle.any { it.isWhitespace() }) return null
    return "https://www.linkedin.com/in/$handle"
}
