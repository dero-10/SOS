package com.sos.studentonstudy.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.data.AppLanguage
import com.sos.studentonstudy.ui.PurpleHeader
import com.sos.studentonstudy.ui.SosBackground
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.Text

// Selection style of the Language and Display Setting frames (#DBEAFE fill, #2B7FFF border).
internal val SelectedBorder = Color(0xFF2B7FFF)
private val SelectedFillLight = Color(0xFFDBEAFE)

/** Light blue in light mode; a translucent blue in dark mode so the text stays readable. */
internal val SelectedFill: Color
    @Composable @ReadOnlyComposable get() =
        if (SosBackground.luminance() < 0.5f) SelectedBorder.copy(alpha = 0.22f) else SelectedFillLight

@Composable
fun LanguageScreen(onBack: () -> Unit, viewModel: ProfileViewModel = viewModel(factory = SosViewModelFactory)) {
    val current by viewModel.language.collectAsStateWithLifecycle()
    var selected by rememberSaveable(current) { mutableStateOf(current) }

    Column(modifier = Modifier.fillMaxSize().background(SosSurface)) {
        PurpleHeader("Language", onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 13.dp, end = 13.dp, top = 44.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Only the languages the app can actually switch to.
            AppLanguage.entries.forEach { language ->
                LanguageRow(language.label, selected == language) { selected = language }
            }
        }
        SaveChangesButton(onClick = {
            viewModel.setLanguage(selected)
            onBack()
        })
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(if (selected) SelectedFill else SosCard, shape)
            .then(if (selected) Modifier.border(1.dp, SelectedBorder, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = SosText, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = SelectedBorder)
    }
}

/** Full-width purple "Save Changes" button at the bottom of Language and Display Setting. */
@Composable
internal fun SaveChangesButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 13.dp, vertical = 16.dp)
            .fillMaxWidth()
            .height(56.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SosPurple, contentColor = Color.White)
    ) {
        Text("Save Changes", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
