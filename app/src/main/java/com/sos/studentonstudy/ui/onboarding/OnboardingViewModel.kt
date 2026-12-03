package com.sos.studentonstudy.ui.onboarding

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import com.sos.studentonstudy.data.AppSettings

/** Remembers that the onboarding page was passed, so the next launch goes straight to Login. */
@HiltViewModel
class OnboardingViewModel @Inject constructor(private val settings: AppSettings) : ViewModel() {
    fun markSeen() = settings.markOnboardingSeen()
}
