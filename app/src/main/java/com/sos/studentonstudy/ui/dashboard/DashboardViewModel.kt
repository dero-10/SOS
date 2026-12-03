package com.sos.studentonstudy.ui.dashboard

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.HelperEntity
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.HelperRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val name: String = "",
    /** Best-rated helpers, shown in the horizontal "Top Helpers" row. */
    val topHelpers: List<HelperEntity> = emptyList(),
    /** Community requests with the most answers, shown under "Top Request". */
    val topRequests: List<RequestWithMeta> = emptyList(),
    val loading: Boolean = true,
    /** True when the online data could not be fetched; the screen then shows the last saved copy. */
    val loadFailed: Boolean = false
)

/** Home tab: top helpers and the most-answered community requests, live from Room. */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    auth: AuthRepository,
    private val requests: RequestRepository,
    helpers: HelperRepository
) : ViewModel() {
    private val loadFailed = MutableStateFlow(false)

    init {
        retry()
    }

    /** Fetches the requests again; called on open and by the Retry button. */
    fun retry() {
        viewModelScope.launch { loadFailed.value = !requests.refresh() }
    }

    val uiState: StateFlow<DashboardUiState> = combine(auth.currentUser, helpers.helpers, requests.feed, loadFailed) { user, helperList, feed, failed ->
        DashboardUiState(
            name = user?.name.orEmpty(),
            topHelpers = helperList
                .sortedWith(compareByDescending<HelperEntity> { it.rating }.thenByDescending { it.helps })
                .take(TOP_HELPERS),
            // The feed is newest first, and the sort is stable, so ties stay newest first.
            topRequests = feed.sortedByDescending { it.replyCount }.take(TOP_REQUESTS),
            loading = false,
            loadFailed = failed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    private companion object {
        const val TOP_HELPERS = 6
        const val TOP_REQUESTS = 5
    }
}
