package com.sos.studentonstudy.ui.setup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.SetupTitle
import com.sos.studentonstudy.ui.SosBackground
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSearchBar
import com.sos.studentonstudy.ui.SosStroke
import com.sos.studentonstudy.ui.SosTeal
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.VerifiedPill
import com.sos.studentonstudy.ui.normalizeLinkedin
import com.sos.studentonstudy.ui.tr
import java.io.File

// ---- Complete your profile (Figma 08) ----

/** Suggestions for the University field; any other name can be typed. */
private val UNIVERSITIES = listOf(
    "Universitas Indonesia",
    "Institut Teknologi Bandung",
    "Universitas Gadjah Mada",
    "Institut Teknologi Sepuluh Nopember",
    "Universitas Airlangga",
    "Universitas Padjadjaran",
    "Universitas Brawijaya",
    "Universitas Diponegoro",
    "Universitas Pelita Harapan",
    "Universitas Bina Nusantara"
)

@Composable
internal fun ProfileStep(state: SetupUiState, viewModel: SetupViewModel) {
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }
    SetupStepScaffold(dot = SetupStep.Profile.dot, onContinue = viewModel::submitProfile, loading = state.saving, error = state.error) {
        SetupTitle("Complete your profile", "Tell others who you are. You can change this anytime.")
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PhotoCircle(state.photoPath) {
                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (state.photoPath == null) "Add profile photo" else "Change photo",
                color = SosPurple,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(16.dp))

        FieldLabel("Full Name")
        FilledField(
            value = state.name,
            onValueChange = viewModel::onNameChange,
            placeholder = "Your full name",
            error = state.nameError,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel("University")
        UniversityField(state.university, viewModel::onUniversityChange)
        Spacer(Modifier.height(16.dp))

        FieldLabel("Major")
        FilledField(
            value = state.major,
            onValueChange = viewModel::onMajorChange,
            placeholder = "e.g. Product Design",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel("Experience")
        FilledField(
            value = state.experience,
            onValueChange = viewModel::onExperienceChange,
            placeholder = "e.g. UI/UX intern at a startup, 1 year freelance design",
            singleLine = false,
            minHeight = 72.dp,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel("LinkedIn Profile")
        FilledField(
            value = state.profileLinkedin,
            onValueChange = viewModel::onProfileLinkedinChange,
            placeholder = "linkedin.com/in/yourname",
            error = state.profileLinkedinError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            trailing = if (normalizeLinkedin(state.profileLinkedin) != null) {
                { VerifiedPill(text = "Linked") }
            } else {
                null
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = SosText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
}

/** Dashed purple circle with a "+", or the chosen photo. */
@Composable
private fun PhotoCircle(photoPath: String?, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(72.dp).clip(CircleShape).background(SetupLavender).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (photoPath != null) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = tr("Profile photo"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 1.5.dp.toPx()
                drawCircle(
                    color = SosPurple,
                    radius = size.minDimension / 2 - stroke / 2,
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
                )
            }
            Icon(Icons.Rounded.Add, contentDescription = tr("Add profile photo"), tint = SosPurple, modifier = Modifier.size(26.dp))
        }
    }
}

/** Free-text field with a dropdown arrow that offers common universities. */
@Composable
private fun UniversityField(value: String, onValueChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilledField(
            value = value,
            onValueChange = onValueChange,
            placeholder = "Choose or type your university",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            trailing = {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = tr("Choose university"),
                    tint = SosText,
                    modifier = Modifier.size(22.dp).clip(CircleShape).clickable { expanded = !expanded }
                )
            }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            UNIVERSITIES.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name, color = SosText, fontSize = 14.sp) },
                    onClick = {
                        onValueChange(name)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ---- Set your expertise (Figma 09) ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExpertiseStep(state: SetupUiState, viewModel: SetupViewModel) {
    val query = state.expertiseQuery.trim()
    val groups = EXPERTISE_GROUPS
        .map { (group, subjects) -> group to subjects.filter { query.isEmpty() || it.contains(query, ignoreCase = true) || tr(it).contains(query, ignoreCase = true) } }
        .filter { it.second.isNotEmpty() }

    SetupStepScaffold(dot = SetupStep.Expertise.dot, onContinue = viewModel::submitExpertise, loading = state.saving, error = state.error) {
        SetupTitle("Set your expertise", "Pick the subjects you can help others with. Choose at least 3.")
        Spacer(Modifier.height(20.dp))
        SosSearchBar(
            value = state.expertiseQuery,
            onValueChange = viewModel::onExpertiseQueryChange,
            placeholder = "Search subjects",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Selected", color = SosText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.heightIn(min = 18.dp).background(SosPurple, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(state.expertise.size.toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (groups.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("No subjects match your search", color = SosMuted, fontSize = 13.sp)
        }
        groups.forEach { (group, subjects) ->
            Spacer(Modifier.height(16.dp))
            Text(group, color = SosMuted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subjects.forEach { subject ->
                    SubjectChip(subject, selected = subject in state.expertise) { viewModel.toggleExpertise(subject) }
                }
            }
        }
    }
}

/** Teal pill, or purple with a white × when selected (Figma 09). */
@Composable
private fun SubjectChip(text: String, selected: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) SosPurple else SosTeal)
            .clickable(onClick = onToggle)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = if (selected) Color.White else SosText, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
        if (selected) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Close, contentDescription = tr("Remove $text"), tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

// ---- What do you want to learn? (Figma 10) ----

@Composable
internal fun InterestsStep(state: SetupUiState, viewModel: SetupViewModel) {
    SetupStepScaffold(dot = SetupStep.Interests.dot, onContinue = viewModel::submitInterests, loading = state.saving, error = state.error) {
        SetupTitle("What do you want to learn?", "We'll show you requests and helpers that match your interests. Pick as many as you like.")
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            INTEREST_CATEGORIES.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { category ->
                        InterestCard(category, category.name in state.interests, Modifier.weight(1f)) { viewModel.toggleInterest(category.name) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun InterestCard(category: InterestCategory, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) SetupLavender else SosBackground)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) SosPurple else SosStroke.copy(alpha = 0.4f), shape)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column {
            Box(
                Modifier.size(30.dp).background(if (selected) SosPurple else SosTeal, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    tr(category.name).take(1),
                    color = if (selected) Color.White else SosPurple,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(category.name, color = SosText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("${category.helpers}+ ${tr("helpers")}", color = SosMuted, fontSize = 11.sp)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = tr("Selected"), tint = SosPurple, modifier = Modifier.align(Alignment.TopEnd).size(24.dp))
        }
    }
}
