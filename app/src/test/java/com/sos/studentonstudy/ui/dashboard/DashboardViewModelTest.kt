package com.sos.studentonstudy.ui.dashboard

import app.cash.turbine.test
import com.sos.studentonstudy.data.local.UserEntity
import com.sos.studentonstudy.testutil.FakeAuthRepository
import com.sos.studentonstudy.testutil.FakeHelperRepository
import com.sos.studentonstudy.testutil.FakeRequestRepository
import com.sos.studentonstudy.testutil.MainDispatcherRule
import com.sos.studentonstudy.testutil.helper
import com.sos.studentonstudy.testutil.request
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @Test fun `empty data shows empty rows and refreshes once`() = runTest {
        val repo = FakeRequestRepository()
        DashboardViewModel(FakeAuthRepository(), repo, FakeHelperRepository()).uiState.test {
            val state = expectMostRecentItem()
            assertTrue(state.topHelpers.isEmpty())
            assertTrue(state.topRequests.isEmpty())
            assertFalse(state.loading)
            assertEquals(1, repo.refreshCalls)
        }
    }

    @Test fun `top helpers sorted by rating then helps, top requests by replies`() = runTest {
        val auth = FakeAuthRepository()
        auth.user.value = UserEntity(name = "Michael", email = "michael@example.com", passwordHash = "", balance = 75_000)
        val helpers = FakeHelperRepository(listOf(
            helper(1, "Low").copy(rating = 3.0),
            helper(2, "Top").copy(rating = 5.0, helps = 2),
            helper(3, "TopMoreHelps").copy(rating = 5.0, helps = 9)
        ))
        val repo = FakeRequestRepository(initialFeed = listOf(
            request(1, "Quiet").copy(replyCount = 0),
            request(2, "Busy").copy(replyCount = 5),
            request(3, "Some").copy(replyCount = 2)
        ))
        DashboardViewModel(auth, repo, helpers).uiState.test {
            val state = expectMostRecentItem()
            assertEquals("Michael", state.name)
            assertEquals(listOf("TopMoreHelps", "Top", "Low"), state.topHelpers.map { it.name })
            assertEquals(listOf("Busy", "Some", "Quiet"), state.topRequests.map { it.request.title })
        }
    }

    @Test fun `dashboard reacts when the feed changes`() = runTest {
        val repo = FakeRequestRepository()
        DashboardViewModel(FakeAuthRepository(), repo, FakeHelperRepository()).uiState.test {
            assertTrue(expectMostRecentItem().topRequests.isEmpty())
            repo.feedItems.value = listOf(request(1, "New"))
            assertEquals(listOf("New"), expectMostRecentItem().topRequests.map { it.request.title })
        }
    }

    @Test fun `failed refresh shows error and retry clears it`() = runTest {
        val repo = FakeRequestRepository().apply { refreshResult = false }
        val viewModel = DashboardViewModel(FakeAuthRepository(), repo, FakeHelperRepository())
        viewModel.uiState.test {
            assertTrue(expectMostRecentItem().loadFailed)
            repo.refreshResult = true
            viewModel.retry()
            assertFalse(expectMostRecentItem().loadFailed)
            assertEquals(2, repo.refreshCalls)
        }
    }
}
