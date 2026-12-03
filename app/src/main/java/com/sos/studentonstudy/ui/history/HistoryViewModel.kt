package com.sos.studentonstudy.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.AnswerCount
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.data.repository.AnswerRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HistoryTab(val label: String) { MyRequests("My Requests"), MyAnswers("My Answers") }

/** One of the user's own requests in History, with how many answers it got. */
data class HistoryRequestItem(
    val id: Long,
    val title: String,
    val budget: Long,
    val createdAt: Long,
    val answerCount: Int,
    /** "Answered" in Figma: an answer was accepted. Otherwise the request is still "Floating". */
    val answered: Boolean
)

data class HistoryUiState(
    val tab: HistoryTab = HistoryTab.MyRequests,
    val requests: List<HistoryRequestItem> = emptyList(),
    val answers: List<AnswerEntity> = emptyList(),
    val isOnline: Boolean = true,
    val loadFailed: Boolean = false
)

/** Joins the user's requests with their answer counts (kept as a plain function so it is easy to test). */
internal fun historyItems(requests: List<RequestWithMeta>, counts: List<AnswerCount>): List<HistoryRequestItem> {
    val byRequest = counts.associateBy { it.requestRemoteId }
    return requests.map { meta ->
        val request = meta.request
        val count = request.remoteId?.let { byRequest[it] }
        HistoryRequestItem(
            id = request.id,
            title = request.title,
            budget = request.budget,
            createdAt = request.createdAt,
            answerCount = count?.count ?: 0,
            answered = request.status == RequestStatus.DONE || count?.accepted == true
        )
    }
}

private data class HistoryLocal(val tab: HistoryTab = HistoryTab.MyRequests, val loadFailed: Boolean = false)

/** History (Figma): tabs My Requests / My Answers. */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val requests: RequestRepository,
    private val answers: AnswerRepository
) : ViewModel() {
    private val local = MutableStateFlow(HistoryLocal())

    val uiState: StateFlow<HistoryUiState> = combine(
        requests.myRequests,
        answers.receivedCounts,
        answers.myAnswers,
        local
    ) { mine, counts, myAnswers, local ->
        HistoryUiState(
            tab = local.tab,
            requests = historyItems(mine, counts),
            answers = myAnswers,
            isOnline = answers.isOnline,
            loadFailed = local.loadFailed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    init {
        refresh()
    }

    fun selectTab(tab: HistoryTab) = local.update { it.copy(tab = tab) }

    fun refresh() {
        if (!answers.isOnline) return
        viewModelScope.launch {
            val requestsOk = requests.refresh()
            val answersOk = answers.refreshMine()
            local.update { it.copy(loadFailed = !(requestsOk && answersOk)) }
        }
    }
}
