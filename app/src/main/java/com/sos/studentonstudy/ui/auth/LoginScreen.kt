package com.sos.studentonstudy.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.SocialSignInRow
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.SosWordmark
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.tr
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegister: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = SosViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.loggedIn) { if (state.loggedIn) onLoggedIn() }

    AuthScaffold(
        title = "Login to your Account",
        socialLabel = "Or sign in with",
        onBack = null,
        footer = { AuthSwitch("Don't have an account?", "Sign Up", onRegister) }
    ) {
        FilledField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = "Email",
            error = state.emailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        )
        Spacer(Modifier.height(14.dp))
        PasswordField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            placeholder = "Password",
            error = state.passwordError,
            imeAction = ImeAction.Done,
            onDone = viewModel::submit
        )
        FormError(state.formError)
        Spacer(Modifier.height(16.dp))
        SosButton("Sign In", viewModel::submit, loading = state.loading)
        if (viewModel.showDemoHint) {
            Text(
                "Demo account: demo@sos.com / password123",
                color = SosMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }
    }
}

/**
 * Layout shared by Login and Sign Up (Figma 03 / 04): optional back arrow, big wordmark, purple title,
 * the form, then "Or sign in with" + Google / LinkedIn and a link to the other screen.
 * Google and LinkedIn sign-in need OAuth set up on the server, so they only explain that for now.
 */
@Composable
internal fun AuthScaffold(
    title: String,
    socialLabel: String,
    onBack: (() -> Unit)?,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val googleMessage = tr("Google sign-in is not available yet")
    val linkedInMessage = tr("LinkedIn sign-in is not available yet")

    Box(modifier = Modifier.fillMaxSize().background(SosSurface).imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().height(64.dp)) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(top = 8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back"), tint = SosPurple)
                    }
                }
            }
            Spacer(Modifier.height(48.dp))
            SosWordmark(fontSize = 40.sp)
            Spacer(Modifier.height(88.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(title, color = SosPurple, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                Spacer(Modifier.height(20.dp))
                content()
            }
            Spacer(Modifier.height(56.dp))
            SocialSignInRow(
                label = socialLabel,
                onGoogle = { scope.launch { snackbar.showSnackbar(googleMessage) } },
                onLinkedIn = { scope.launch { snackbar.showSnackbar(linkedInMessage) } }
            )
            Spacer(Modifier.height(36.dp))
            footer()
            Spacer(Modifier.height(32.dp))
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** Gray password field with a show / hide eye on the right. */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    error: String?,
    imeAction: ImeAction,
    onDone: () -> Unit = {}
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }
    FilledField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        error = error,
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailing = {
            Icon(
                if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = tr(if (showPassword) "Hide password" else "Show password"),
                tint = SosMuted,
                modifier = Modifier.size(20.dp).clickable { showPassword = !showPassword }
            )
        }
    )
}

@Composable
internal fun FormError(error: String?) {
    if (error != null) {
        Text(error, color = SosError, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
    }
}

/** "Question  Action" line; the action is bold and clickable. */
@Composable
internal fun AuthSwitch(question: String, action: String, onClick: () -> Unit, actionColor: Color = SosText) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(question, color = SosMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(
            action,
            color = actionColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}
