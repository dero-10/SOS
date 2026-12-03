package com.sos.studentonstudy.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.sos.studentonstudy.data.repository.AuthResult
import com.sos.studentonstudy.testutil.FakeAuthRepository
import com.sos.studentonstudy.ui.auth.LoginScreen
import com.sos.studentonstudy.ui.auth.LoginViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun show(repo: FakeAuthRepository, onRegister: () -> Unit = {}) {
        compose.setContent { SosTheme { LoginScreen(onLoggedIn = {}, onRegister = onRegister, viewModel = LoginViewModel(repo)) } }
    }

    private fun tapSignIn() = compose.onNodeWithText("Sign In").performScrollTo().performClick()

    @Test fun emptySubmitShowsValidationErrors() {
        show(FakeAuthRepository())
        tapSignIn()
        compose.onNodeWithText("Email is required").assertIsDisplayed()
        compose.onNodeWithText("Password is required").assertIsDisplayed()
    }

    @Test fun wrongPasswordShowsServerError() {
        show(FakeAuthRepository(loginResult = AuthResult.WrongPassword))
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("demo@sos.com")
        fields[1].performTextInput("badpass1")
        tapSignIn()
        compose.onNodeWithText("Incorrect password").assertIsDisplayed()
    }

    @Test fun googleSignInExplainsItIsNotAvailable() {
        show(FakeAuthRepository())
        compose.onNodeWithContentDescription("Google").performScrollTo().performClick()
        compose.onNodeWithText("Google sign-in is not available yet").assertIsDisplayed()
    }

    @Test fun signUpLinkOpensRegister() {
        var opened = false
        show(FakeAuthRepository(), onRegister = { opened = true })
        compose.onNodeWithText("Sign Up").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(opened) }
    }
}
