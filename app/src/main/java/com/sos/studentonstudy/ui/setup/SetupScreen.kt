package com.sos.studentonstudy.ui.setup

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CoPresent
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.data.repository.ROLE_MENTOR
import com.sos.studentonstudy.data.repository.ROLE_STUDENT
import com.sos.studentonstudy.data.repository.ROLE_TEACHER
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.InitialAvatar
import com.sos.studentonstudy.ui.LinkedInLogo
import com.sos.studentonstudy.ui.SetupTitle
import com.sos.studentonstudy.ui.SosBackground
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosStroke
import com.sos.studentonstudy.ui.SosSuccessText
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.StepDots
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.VerifiedPill
import com.sos.studentonstudy.ui.displayLinkedin

/**
 * Setup flow after Sign Up (Figma 05–11): Who are you? → Connect LinkedIn → LinkedIn connected →
 * Complete your profile → Set your expertise → What do you want to learn? → Notifications.
 * System Back returns to the previous step; on the first step it is left to the app.
 */
@Composable
fun SetupScreen(onFinished: () -> Unit, viewModel: SetupViewModel = viewModel(factory = SosViewModelFactory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = state.step != SetupStep.Role) { viewModel.back() }

    when (state.step) {
        SetupStep.Role -> RoleStep(state, viewModel)
        SetupStep.ConnectLinkedin -> ConnectLinkedinStep(state, viewModel)
        SetupStep.LinkedinConnected -> LinkedinConnectedStep(state, viewModel)
        SetupStep.Profile -> ProfileStep(state, viewModel)
        SetupStep.Expertise -> ExpertiseStep(state, viewModel)
        SetupStep.Interests -> InterestsStep(state, viewModel)
        SetupStep.Notifications -> NotificationsStep(onFinished)
    }
}

// ---- Who are you? (Figma 07) ----

internal class RoleOption(val role: String, val description: String, val icon: ImageVector)

internal val roleOptions = listOf(
    RoleOption(ROLE_STUDENT, "Ask questions and get help with assignments, projects, and exams.", Icons.Outlined.School),
    RoleOption(ROLE_MENTOR, "Share your skills, answer requests, and earn rewards for helping.", Icons.Outlined.Groups),
    RoleOption(ROLE_TEACHER, "Guide students in your subjects and share verified learning material.", Icons.Outlined.CoPresent)
)

@Composable
private fun RoleStep(state: SetupUiState, viewModel: SetupViewModel) {
    SetupStepScaffold(dot = SetupStep.Role.dot, onContinue = viewModel::submitRole, loading = state.saving, error = state.error) {
        SetupTitle("Who are you?", "Choose the role that fits you best so we can set up S.O.S for you.")
        Spacer(Modifier.height(20.dp))
        roleOptions.forEach { option ->
            RoleCard(option, selected = state.role == option.role) { viewModel.onRoleSelected(option.role) }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "You can switch roles later in Settings.",
            color = SosMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun RoleCard(option: RoleOption, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) SetupLavender else SosBackground)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) SosPurple else SosStroke.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).background(if (selected) SosPurple else SosSurface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(option.icon, contentDescription = null, tint = if (selected) Color.White else SosPurple, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(option.role, color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(option.description, color = SosMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        RadioDot(selected)
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        Modifier
            .size(20.dp)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) SosPurple else SosStroke, CircleShape)
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Box(Modifier.fillMaxSize().background(SosPurple, CircleShape))
    }
}

// ---- Connect LinkedIn (Figma 05) ----

/**
 * The Figma asks for the LinkedIn email and password. Asking for another service's password is unsafe
 * and could not be checked anyway, so this step asks for the public profile link instead.
 */
@Composable
private fun ConnectLinkedinStep(state: SetupUiState, viewModel: SetupViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SosSurface)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp)
    ) {
        Spacer(Modifier.height(200.dp))
        SetupTitle(
            "Connect to Your LinkedIn Account",
            "Paste the link to your public LinkedIn profile. We never ask for your LinkedIn password."
        )
        Spacer(Modifier.height(24.dp))
        FilledField(
            value = state.linkedinInput,
            onValueChange = viewModel::onLinkedinInputChange,
            placeholder = "linkedin.com/in/yourname",
            error = state.linkedinInputError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { viewModel.connectLinkedin() })
        )
        if (state.error != null) {
            Text(state.error, color = SosError, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(24.dp))
        SosButton("Connect", viewModel::connectLinkedin, loading = state.saving)
        Spacer(Modifier.height(80.dp))
        Centered { StepDots(SETUP_DOT_COUNT, SetupStep.ConnectLinkedin.dot ?: 0) }
        Spacer(Modifier.height(120.dp))
        Text(
            "Skip",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.End)
                .clip(CircleShape)
                .background(SosPurple)
                .clickable(onClick = viewModel::skipLinkedin)
                .padding(horizontal = 22.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(32.dp))
    }
}

// ---- LinkedIn connected (Figma 06, retitled: the link is saved, nothing is verified or imported) ----

@Composable
private fun LinkedinConnectedStep(state: SetupUiState, viewModel: SetupViewModel) {
    val url = state.connectedLinkedin.orEmpty()
    val uriHandler = LocalUriHandler.current
    SetupStepScaffold(dot = SetupStep.LinkedinConnected.dot, onContinue = viewModel::continueAfterLinkedin) {
        SetupTitle("Your LinkedIn is connected", "We added your LinkedIn link to your profile so others can see your experience.")
        Spacer(Modifier.height(28.dp))
        Centered {
            Box(Modifier.size(104.dp)) {
                Box(Modifier.fillMaxSize().background(SetupLavender, CircleShape), contentAlignment = Alignment.Center) {
                    LinkedInLogo(44.dp)
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .background(SosSurface, CircleShape)
                        .padding(2.dp)
                        .background(SosSuccessText, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Surface(shape = RoundedCornerShape(14.dp), color = SosBackground, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(viewModel.currentName, 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(viewModel.currentName, color = SosText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    if (viewModel.currentMajor.isNotBlank()) Text(viewModel.currentMajor, color = SosMuted, fontSize = 12.sp)
                    if (viewModel.currentUniversity.isNotBlank()) Text(viewModel.currentUniversity, color = SosMuted, fontSize = 12.sp)
                }
                Spacer(Modifier.width(8.dp))
                VerifiedPill(text = "Linked")
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SosSuccessText, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Account connected", color = SosText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(displayLinkedin(url), color = SosMuted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Open LinkedIn profile",
            color = SosPurple,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { runCatching { uriHandler.openUri(url) } }
                .padding(vertical = 6.dp, horizontal = 2.dp)
        )
    }
}

// ---- Notifications (Figma 11) ----

private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

@Composable
private fun NotificationsStep(onFinished: () -> Unit) {
    // Whatever the answer, setup is done; the app works without notifications.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onFinished() }
    SetupStepScaffold(
        dot = null,
        buttonText = "Allow Notifications",
        onContinue = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(POST_NOTIFICATIONS) else onFinished()
        },
        below = {
            Text(
                "Maybe later",
                color = SosMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onFinished).padding(10.dp)
            )
        }
    ) {
        Spacer(Modifier.height(32.dp))
        Centered {
            Box(Modifier.size(108.dp).background(SetupLavender, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = SosPurple, modifier = Modifier.size(48.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            "Stay in the loop",
            color = SosPurple,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Turn on notifications so you never miss a reply or a chance to earn.",
            color = SosMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            NotificationRow(Icons.AutoMirrored.Outlined.Chat, "New replies", "Know right away when a helper answers your request.")
            NotificationRow(Icons.Outlined.PersonOutline, "Help requests", "Get alerted when someone needs your expertise.")
            NotificationRow(Icons.Outlined.AccountBalanceWallet, "Rewards & payments", "See when your answer is accepted and paid.")
        }
    }
}

@Composable
private fun NotificationRow(icon: ImageVector, title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SosBackground, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).background(SetupLavender, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = SosPurple, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SosText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = SosMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}
