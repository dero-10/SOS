package com.sos.studentonstudy.ui.dashboard

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import com.sos.studentonstudy.ui.daysFromToday
import com.sos.studentonstudy.ui.isUrgent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val name: String = "",
    val balance: Long = 0,
    val total: Int = 0,
    val urgent: Int = 0,
    val dueThisWeek: Int = 0,
    val recent: List<RequestWithMeta> = emptyList(),
    val loading: Boolean = true,
    /** True when the online data could not be fetched; the screen then shows the last saved copy. */
    val loadFailed: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(auth: AuthRepository, private val requests: RequestRepository) : ViewModel() {
    private val loadFailed = MutableStateFlow(false)

    init {
        retry()
    }

    /** Fetches the user's requests again; called on open and by the Retry button. */
    fun retry() {
        viewModelScope.launch { loadFailed.value = !requests.refresh() }
    }

    val uiState: StateFlow<DashboardUiState> = combine(auth.currentUser, requests.myRequests, loadFailed) { user, list, failed ->
        val weekEnd = daysFromToday(7)
        DashboardUiState(
            name = user?.name.orEmpty(),
            balance = user?.balance ?: 0,
            total = list.size,
            urgent = list.count { isUrgent(it.request.deadline) },
            dueThisWeek = list.count { it.request.deadline <= weekEnd },
            recent = list.sortedByDescending { it.request.createdAt }.take(RECENT_LIMIT),
            loading = false,
            loadFailed = failed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    private companion object {
        const val RECENT_LIMIT = 3
    }
}
