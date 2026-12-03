package com.sos.studentonstudy.ui.request

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.EstimatedTime
import com.sos.studentonstudy.data.local.RequestEntity
import com.sos.studentonstudy.data.local.RequestTags
import com.sos.studentonstudy.data.local.tagList
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.ChatRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import com.sos.studentonstudy.ui.daysFromToday
import com.sos.studentonstudy.ui.formatIdr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Quick deadline choices from the Figma form; the last one opens a date picker. */
enum class DeadlineOption(val label: String, val days: Int?) {
    Today("Today", 0), Tomorrow("Tomorrow", 1), ThreeDays("3 days", 3), OneWeek("1 week", 7), Custom("Custom date", null)
}

data class RequestFormUiState(
    val isEdit: Boolean = false,
    /** True when the request is being sent privately to one helper (no title or tags, as in Figma). */
    val isDirect: Boolean = false,
    val title: String = "",
    val details: String = "",
    val attachmentName: String? = null,
    val imagePath: String? = null,
    val estimatedTime: Int = EstimatedTime.FAST,
    val deadline: Long? = null,
    val deadlineOption: DeadlineOption? = null,
    val budget: Long = RequestFormViewModel.DEFAULT_BUDGET,
    /** How many answers the request accepts ("Response" stepper in the Figma create form). */
    val maxResponses: Int = RequestEntity.DEFAULT_MAX_RESPONSES,
    val tags: Set<String> = emptySet(),
    val titleError: String? = null,
    val detailsError: String? = null,
    val deadlineError: String? = null,
    val tagsError: String? = null,
    val budgetError: String? = null,
    val confirmDelete: Boolean = false,
    val loading: Boolean = false,
    /** True while a save or delete is being sent, so the button can't be tapped twice. */
    val saving: Boolean = false,
    /** Shown above the button when the server could not be reached. */
    val formError: String? = null,
    val finished: Boolean = false,
    /** Set once a direct request was sent, so the screen can open that helper's chat. */
    val sentToHelperId: Long? = null
)

@HiltViewModel
class RequestFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RequestRepository,
    private val auth: AuthRepository,
    private val chat: ChatRepository
) : ViewModel() {
    private val requestId: Long = savedStateHandle.get<Long>(REQUEST_ID_ARG) ?: NEW_REQUEST_ID
    private val helperId: Long? = savedStateHandle.get<Long>(HELPER_ID_ARG)?.takeIf { it != NO_HELPER }
    private var original: RequestEntity? = null

    private val _uiState = MutableStateFlow(RequestFormUiState(
        isEdit = requestId != NEW_REQUEST_ID,
        isDirect = helperId != null,
        loading = requestId != NEW_REQUEST_ID
    ))
    val uiState: StateFlow<RequestFormUiState> = _uiState.asStateFlow()

    init {
        if (requestId != NEW_REQUEST_ID) {
            viewModelScope.launch {
                val request = repository.get(requestId)
                original = request
                _uiState.update {
                    if (request == null) it.copy(loading = false, finished = true)
                    else it.copy(
                        title = request.title,
                        details = request.details,
                        attachmentName = request.attachmentName,
                        imagePath = request.imagePath,
                        estimatedTime = request.estimatedTime,
                        deadline = request.deadline,
                        deadlineOption = DeadlineOption.entries.firstOrNull { o -> o.days != null && daysFromToday(o.days) == request.deadline }
                            ?: DeadlineOption.Custom,
                        budget = request.budget,
                        maxResponses = request.maxResponses,
                        tags = request.tagList().toSet(),
                        loading = false
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value.take(TITLE_MAX), titleError = null) }
    fun onDetailsChange(value: String) = _uiState.update { it.copy(details = value.take(DETAILS_MAX), detailsError = null) }
    /** [imagePath] is set when the attachment is a picture that was copied into app storage. */
    fun onAttachmentChange(name: String?, imagePath: String? = null) = _uiState.update { it.copy(attachmentName = name, imagePath = imagePath) }
    fun onEstimatedTimeChange(value: Int) = _uiState.update { it.copy(estimatedTime = value) }

    fun onDeadlineOption(option: DeadlineOption) {
        val days = option.days ?: return
        _uiState.update { it.copy(deadline = daysFromToday(days), deadlineOption = option, deadlineError = null) }
    }

    fun onCustomDeadline(millis: Long) = _uiState.update {
        it.copy(deadline = millis, deadlineOption = DeadlineOption.Custom, deadlineError = null)
    }

    fun changeBudget(up: Boolean) = _uiState.update {
        val next = if (up) it.budget + BUDGET_STEP else it.budget - BUDGET_STEP
        it.copy(budget = next.coerceAtLeast(BUDGET_STEP), budgetError = null)
    }

    /** Budget typed into the field: digits only, so "" means no budget yet. */
    fun onBudgetInput(text: String) = _uiState.update {
        val digits = text.filter(Char::isDigit).take(BUDGET_MAX_DIGITS)
        it.copy(budget = digits.toLongOrNull() ?: 0L, budgetError = null)
    }

    fun changeResponses(up: Boolean) = _uiState.update {
        val next = if (up) it.maxResponses + 1 else it.maxResponses - 1
        it.copy(maxResponses = next.coerceIn(MIN_RESPONSES, MAX_RESPONSES))
    }

    fun toggleTag(tag: String) = _uiState.update {
        it.copy(tags = if (tag in it.tags) it.tags - tag else it.tags + tag, tagsError = null)
    }

    fun requestDelete() = _uiState.update { it.copy(confirmDelete = true) }
    fun cancelDelete() = _uiState.update { it.copy(confirmDelete = false) }

    fun save() {
        val state = _uiState.value
        if (state.saving) return
        viewModelScope.launch {
            val balance = auth.currentUser.first()?.balance ?: 0L
            val titleError = when {
                helperId != null -> null
                state.title.isBlank() -> "Title is required"
                state.title.trim().length < 5 -> "Title must be at least 5 characters"
                else -> ContentFilter.findBlockedWord(state.title)?.let { notAllowed(it) }
            }
            val detailsError = when {
                state.details.isBlank() -> "Request details are required"
                state.details.trim().length < 10 -> "Describe your request in at least 10 characters"
                else -> ContentFilter.findBlockedWord(state.details)?.let { notAllowed(it) }
            }
            val deadlineError = if (state.deadline == null) "Choose a deadline" else null
            val tagsError = if (helperId == null && state.tags.isEmpty()) "Pick at least one tag" else null
            val budgetError = when {
                state.budget <= 0 -> "Enter a budget"
                state.budget > balance -> "Budget is higher than your balance (${formatIdr(balance)})"
                else -> null
            }
            if (listOf(titleError, detailsError, deadlineError, tagsError, budgetError).any { it != null }) {
                _uiState.update {
                    it.copy(titleError = titleError, detailsError = detailsError, deadlineError = deadlineError, tagsError = tagsError, budgetError = budgetError)
                }
                return@launch
            }
            val base = original ?: RequestEntity(userId = 0, title = "", details = "", tags = "", estimatedTime = 0, deadline = 0, budget = 0)
            val request = base.copy(
                // The Figma "send to helper" form has no title, so the details' first words stand in for it.
                title = if (helperId != null) state.details.trim().replace(WHITESPACE, " ").take(TITLE_MAX) else state.title.trim(),
                details = state.details.trim(),
                attachmentName = state.attachmentName,
                imagePath = state.imagePath,
                estimatedTime = state.estimatedTime,
                deadline = state.deadline!!,
                budget = state.budget,
                maxResponses = state.maxResponses,
                // Keep the Figma tag order rather than the order the user tapped them.
                tags = RequestTags.all.filter { it in state.tags }.joinToString(",")
            )
            if (helperId != null) {
                chat.sendRequest(helperId, request)
                _uiState.update { it.copy(sentToHelperId = helperId) }
            } else {
                _uiState.update { it.copy(saving = true, formError = null) }
                val saved = repository.save(request)
                _uiState.update {
                    if (saved) it.copy(saving = false, finished = true)
                    else it.copy(saving = false, formError = SAVE_FAILED)
                }
            }
        }
    }

    private fun notAllowed(word: String) = "\"$word\" is not allowed. SOS is for study help only"

    fun confirmDelete() {
        val request = original ?: return
        _uiState.update { it.copy(confirmDelete = false, saving = true, formError = null) }
        viewModelScope.launch {
            val deleted = repository.delete(request)
            _uiState.update {
                if (deleted) it.copy(saving = false, finished = true)
                else it.copy(saving = false, formError = DELETE_FAILED)
            }
        }
    }

    companion object {
        const val REQUEST_ID_ARG = "requestId"
        const val NEW_REQUEST_ID = -1L
        const val HELPER_ID_ARG = "helperId"
        const val NO_HELPER = -1L
        const val DEFAULT_BUDGET = 50_000L
        private const val BUDGET_STEP = 5_000L
        private const val BUDGET_MAX_DIGITS = 9
        const val MIN_RESPONSES = 1
        const val MAX_RESPONSES = 50
        private const val TITLE_MAX = 60
        private val WHITESPACE = Regex("\\s+")
        private const val DETAILS_MAX = 500
        private const val SAVE_FAILED = "Could not save your request. Check your connection and try again"
        private const val DELETE_FAILED = "Could not delete your request. Check your connection and try again"
    }
}
