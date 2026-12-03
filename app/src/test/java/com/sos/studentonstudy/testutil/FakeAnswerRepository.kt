package com.sos.studentonstudy.testutil

import com.sos.studentonstudy.data.local.AnswerCount
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.TransactionEntity
import com.sos.studentonstudy.data.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** In-memory answers; [result] decides whether writes "reach the server". */
class FakeAnswerRepository(
    initial: List<AnswerEntity> = emptyList(),
    override val isOnline: Boolean = true
) : AnswerRepository {
    val items = MutableStateFlow(initial)
    val transactionItems = MutableStateFlow<List<TransactionEntity>>(emptyList())
    var result = true
    var acceptCalls = 0
        private set
    var revisionCalls = 0
        private set

    override val myRemoteId: Flow<String?> = flowOf(ME)
    override val myAnswers: Flow<List<AnswerEntity>> = items.map { list -> list.filter { it.helperRemoteId == ME } }
    override val receivedCounts: Flow<List<AnswerCount>> = flowOf(emptyList())
    override val transactions: Flow<List<TransactionEntity>> = transactionItems

    override fun answersFor(requestRemoteId: Long): Flow<List<AnswerEntity>> =
        items.map { list -> list.filter { it.requestRemoteId == requestRemoteId } }

    override fun observe(id: Long): Flow<AnswerEntity?> = items.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun refreshForRequest(requestRemoteId: Long) = result
    override suspend fun refreshMine() = result
    override suspend fun refreshTransactions() = result

    override suspend fun submit(requestRemoteId: Long, content: String, attachmentName: String?): Boolean {
        if (!result) return false
        items.value = items.value + answer(id = items.value.size + 1L, requestRemoteId = requestRemoteId, helper = ME, content = content)
        return true
    }

    override suspend fun resubmit(answerId: Long, content: String, attachmentName: String?): Boolean =
        result.also { if (it) update(answerId) { a -> a.copy(content = content, status = AnswerStatus.SUBMITTED) } }

    override suspend fun accept(answerId: Long, rating: Int, note: String): Boolean {
        acceptCalls++
        return result.also {
            if (it) update(answerId) { a ->
                a.copy(status = AnswerStatus.ACCEPTED, rating = rating, reviewNote = note, requestStatus = RequestStatus.DONE)
            }
        }
    }

    override suspend fun requestRevision(answerId: Long, note: String): Boolean {
        revisionCalls++
        return result.also { if (it) update(answerId) { a -> a.copy(status = AnswerStatus.REVISION, revisionNote = note) } }
    }

    private fun update(id: Long, change: (AnswerEntity) -> AnswerEntity) {
        items.value = items.value.map { if (it.id == id) change(it) else it }
    }

    companion object {
        const val ME = "me-uuid"
    }
}

fun answer(
    id: Long,
    requestRemoteId: Long = 10L,
    helper: String = "helper-uuid",
    content: String = "Here is how to solve it",
    status: String = AnswerStatus.SUBMITTED
) = AnswerEntity(
    id = id, requestRemoteId = requestRemoteId, requestTitle = "Kotlin help", requestBudget = 50_000L,
    requestStatus = RequestStatus.OPEN, requesterRemoteId = "owner-uuid", requesterName = "Owner",
    helperRemoteId = helper, helperName = "Helper", content = content, status = status,
    createdAt = 1_000L, updatedAt = 1_000L
)
