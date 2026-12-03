package com.sos.studentonstudy.ui.request

import androidx.lifecycle.SavedStateHandle
import com.sos.studentonstudy.data.local.UserEntity
import com.sos.studentonstudy.testutil.FakeAuthRepository
import com.sos.studentonstudy.testutil.FakeChatRepository
import com.sos.studentonstudy.testutil.FakeRequestRepository
import com.sos.studentonstudy.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RequestFormViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val repo = FakeRequestRepository()

    /** Form for a new request, filled with valid values; each test changes one field. */
    private fun filledForm(title: String, details: String): RequestFormViewModel {
        val auth = FakeAuthRepository().apply {
            user.value = UserEntity(name = "David", email = "david@test.com", passwordHash = "", balance = 200_000)
        }
        return RequestFormViewModel(SavedStateHandle(), repo, auth, FakeChatRepository()).apply {
            onTitleChange(title)
            onDetailsChange(details)
            onDeadlineOption(DeadlineOption.Tomorrow)
            toggleTag("Programming")
        }
    }

    @Test fun `study request is saved`() {
        val vm = filledForm("Help with Hilt", "Explain how Hilt injects a repository")
        vm.save()
        assertTrue(vm.uiState.value.finished)
        assertEquals(1, repo.ownItems.value.size)
    }

    @Test fun `blocked word in the title is rejected and nothing is saved`() {
        val vm = filledForm("Cari joki skripsi", "Butuh orang untuk menulis skripsi saya")
        vm.save()
        assertEquals("\"joki\" is not allowed. SOS is for study help only", vm.uiState.value.titleError)
        assertFalse(vm.uiState.value.finished)
        assertTrue(repo.ownItems.value.isEmpty())
    }

    @Test fun `blocked word in the details is rejected`() {
        val vm = filledForm("Kuis kalkulus", "Tolong kerjakan ujian saya besok pagi")
        vm.save()
        assertNull(vm.uiState.value.titleError)
        assertEquals("\"kerjakan ujian\" is not allowed. SOS is for study help only", vm.uiState.value.detailsError)
        assertTrue(repo.ownItems.value.isEmpty())
    }

    @Test fun `editing the title clears its error`() {
        val vm = filledForm("Cari joki skripsi", "Butuh orang untuk menulis skripsi saya")
        vm.save()
        vm.onTitleChange("Review my thesis outline")
        assertNull(vm.uiState.value.titleError)
    }
}
