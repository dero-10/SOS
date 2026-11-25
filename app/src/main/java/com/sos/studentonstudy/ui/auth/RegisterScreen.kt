package com.sos.studentonstudy.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosViewModelFactory

/** Figma 04 "Sign Up". The real name is asked later, in setup → Complete your profile. */
@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = SosViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.registered) { if (state.registered) onRegistered() }

    AuthScaffold(
        title = "Create your Account",
        socialLabel = "Or sign up with",
        onBack = onBack,
        footer = { AuthSwitch("Already have an account?", "Log in", onLogin, actionColor = SosPurple) }
    ) {
        FilledField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = "Email",
            error = state.emailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        )
        Spacer(Modifier.height(14.dp))
        PasswordField(state.password, viewModel::onPasswordChange, "Password", state.passwordError, ImeAction.Next)
        Spacer(Modifier.height(14.dp))
        PasswordField(state.confirmPassword, viewModel::onConfirmChange, "Confirm Password", state.confirmError, ImeAction.Done, viewModel::submit)
        FormError(state.formError)
        Spacer(Modifier.height(16.dp))
        SosButton("Sign Up", viewModel::submit, loading = state.loading)
    }
}
