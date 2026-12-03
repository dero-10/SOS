package com.sos.studentonstudy.ui.answer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.repository.AnswerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class ReviewDraft(
    val rating: Int = 0,
    val note: String = "",
    val error: String? = null,
    val busy: Boolean = false,
    val confirmAccept: Boolean = false,
    val done: Boolean = false
)

data class ReviewAnswerUiState(
    val answer: AnswerEntity? = null,
    val rating: Int = 0,
    val note: String = "",
    val error: String? = null,
    val busy: Boolean = false,
    /** True while the "Accept & Pay?" dialog is open. */
    val confirmAccept: Boolean = false,
    /** True after accepting or asking for a revision; the screen then closes. */
    val done: Boolean = false,
    val loading: Boolean = true
) {
    /** Only a submitted answer on an open request can still be accepted or sent back. */
    val canReview: Boolean
        get() = answer?.status == AnswerStatus.SUBMITTED && answer.requestStatus == RequestStatus.OPEN
}

/** Review Answer (Figma): the requester rates the answer, then accepts and pays or asks for a revision. */
@HiltViewModel
class ReviewAnswerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val answers: AnswerRepository
) : ViewModel() {
    private val answerId: Long = savedStateHandle.get<Long>(ANSWER_ID_ARG) ?: -1L
    private val draft = MutableStateFlow(ReviewDraft())

    val uiState: StateFlow<ReviewAnswerUiState> = combine(answers.observe(answerId), draft) { answer, draft ->
        ReviewAnswerUiState(
            answer = answer,
            rating = draft.rating,
            note = draft.note,
            error = draft.error,
            busy = draft.busy,
            confirmAccept = draft.confirmAccept,
            done = draft.done,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReviewAnswerUiState())

    fun onRatingChange(value: Int) = draft.update { it.copy(rating = value.coerceIn(1, 5), error = null) }
    fun onNoteChange(value: String) = draft.update { it.copy(note = value.take(NOTE_MAX), error = null) }

    /** Opens the payment confirmation, after checking that a rating was chosen. */
    fun askAccept() {
        if (draft.value.rating == 0) {
            draft.update { it.copy(error = "Choose a rating first") }
            return
        }
        draft.update { it.copy(confirmAccept = true) }
    }

    fun dismissAccept() = draft.update { it.copy(confirmAccept = false) }

    fun accept() {
        val current = draft.value
        if (current.busy) return
        draft.update { it.copy(confirmAccept = false, busy = true, error = null) }
        viewModelScope.launch {
            val ok = answers.accept(answerId, current.rating, current.note)
            draft.update {
                if (ok) it.copy(busy = false, done = true)
                else it.copy(busy = false, error = "Could not accept the answer. Check your connection and try again")
            }
        }
    }

    fun requestRevision() {
        val current = draft.value
        if (current.busy) return
        if (current.note.isBlank()) {
            draft.update { it.copy(error = "Tell the helper what to change in the note") }
            return
        }
        draft.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val ok = answers.requestRevision(answerId, current.note)
            draft.update {
                if (ok) it.copy(busy = false, done = true)
                else it.copy(busy = false, error = "Could not send the revision request. Check your connection and try again")
            }
        }
    }

    companion object {
        const val ANSWER_ID_ARG = "answerId"
        private const val NOTE_MAX = 500
    }
}
