package com.sos.studentonstudy.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.data.FontSize
import com.sos.studentonstudy.data.ThemeMode
import com.sos.studentonstudy.ui.PurpleHeader
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosRow
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.Text

@Composable
fun DisplayScreen(onBack: () -> Unit, viewModel: ProfileViewModel = viewModel(factory = SosViewModelFactory)) {
    val currentTheme by viewModel.themeMode.collectAsStateWithLifecycle()
    val currentFont by viewModel.fontSize.collectAsStateWithLifecycle()
    var theme by rememberSaveable(currentTheme) { mutableStateOf(currentTheme) }
    var font by rememberSaveable(currentFont) { mutableStateOf(currentFont) }

    Column(modifier = Modifier.fillMaxSize().background(SosSurface)) {
        PurpleHeader("Display Setting", onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 13.dp, end = 13.dp, top = 12.dp, bottom = 16.dp)
        ) {
            SectionHeading("Theme Mode")
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeMode.entries.forEach { mode ->
                    ThemeOption(mode, mode.icon(), theme == mode) { theme = mode }
                }
            }
            Spacer(Modifier.height(16.dp))
            SectionHeading("Font Size")
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SosCard, RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                FontSize.entries.forEach { size ->
                    FontOption(size, font == size, Modifier.weight(1f)) { font = size }
                }
            }
        }
        SaveChangesButton(onClick = {
            viewModel.setThemeMode(theme)
            viewModel.setFontSize(font)
            onBack()
        })
    }
}

private fun ThemeMode.icon(): ImageVector = when (this) {
    ThemeMode.Light -> Icons.Outlined.LightMode
    ThemeMode.Dark -> Icons.Outlined.DarkMode
    ThemeMode.System -> Icons.Outlined.DesktopWindows
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, color = SosText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun ThemeOption(mode: ThemeMode, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.shadow(3.dp, shape) else Modifier)
            .background(if (selected) SelectedFill else SosCard, shape)
            .then(if (selected) Modifier.border(1.dp, SelectedBorder, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp).background(if (selected) SosPurple else SosRow, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) Color.White else SosText, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(mode.label, color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(mode.description, color = SosMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun FontOption(size: FontSize, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val sample = when (size) {
        FontSize.Small -> 18.sp
        FontSize.Medium -> 24.sp
        FontSize.Large -> 32.sp
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Aa", color = if (selected) SosPurple else SosText, fontSize = sample, fontWeight = FontWeight.SemiBold)
        Text(
            size.label,
            color = if (selected) SosPurple else SosMuted,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

