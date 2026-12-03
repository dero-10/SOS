package com.sos.studentonstudy.data.repository

import android.util.Log
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.AnswerCount
import com.sos.studentonstudy.data.local.AnswerDao
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.data.local.RequestDao
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.TransactionDao
import com.sos.studentonstudy.data.local.TransactionEntity
import com.sos.studentonstudy.data.local.UserDao
import com.sos.studentonstudy.data.remote.ANSWER_COLUMNS
import com.sos.studentonstudy.data.remote.AnswerDto
import com.sos.studentonstudy.data.remote.AnswerResubmitDto
import com.sos.studentonstudy.data.remote.AnswerWriteDto
import com.sos.studentonstudy.data.remote.BalanceDto
import com.sos.studentonstudy.data.remote.TransactionDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Contract used by the answer, Balance and History screens; tests can supply in-memory answers. */
interface AnswerRepository {
    /** False in offline mode (no Supabase keys): answers and payments only exist on the server. */
    val isOnline: Boolean

    /** The Supabase id of the logged-in user, or null when logged out / offline. */
    val myRemoteId: Flow<String?>

    /** Answers the logged-in user wrote as a helper, newest change first (History → My Answers). */
    val myAnswers: Flow<List<AnswerEntity>>

    /** How many answers each of the user's own requests got (History → My Requests). */
    val receivedCounts: Flow<List<AnswerCount>>

    /** The user's money movements, newest first (Balance → Transaction History). */
    val transactions: Flow<List<TransactionEntity>>

    fun answersFor(requestRemoteId: Long): Flow<List<AnswerEntity>>
    fun observe(id: Long): Flow<AnswerEntity?>

    suspend fun refreshForRequest(requestRemoteId: Long): Boolean
    suspend fun refreshMine(): Boolean
    suspend fun refreshTransactions(): Boolean

    suspend fun submit(requestRemoteId: Long, content: String, attachmentName: String?): Boolean
    suspend fun resubmit(answerId: Long, content: String, attachmentName: String?): Boolean
    suspend fun accept(answerId: Long, rating: Int, note: String): Boolean
    suspend fun requestRevision(answerId: Long, note: String): Boolean
}

/**
 * Answers to requests and the transaction history. Online only: Supabase is the source of truth,
 * Room is just a cache the screens observe. Every write goes to the server first; the server checks
 * the rules (RLS, `accept_answer`, `request_revision` in supabase/schema.sql) and moves the money.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnswerRepositoryImpl(
    private val answerDao: AnswerDao,
    private val transactionDao: TransactionDao,
    private val requestDao: RequestDao,
    private val userDao: UserDao,
    private val session: SessionManager,
    private val remote: SupabaseClient?
) : AnswerRepository {
    override val isOnline: Boolean = remote != null

    override val myRemoteId: Flow<String?> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(null) else userDao.observe(id).map { it?.remoteId }
    }.distinctUntilChanged()

    override val myAnswers: Flow<List<AnswerEntity>> = myRemoteId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else answerDao.observeByHelper(uid)
    }

    override val receivedCounts: Flow<List<AnswerCount>> = myRemoteId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else answerDao.observeCountsForRequester(uid)
    }

    override val transactions: Flow<List<TransactionEntity>> = myRemoteId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else transactionDao.observe(uid)
    }

    override fun answersFor(requestRemoteId: Long): Flow<List<AnswerEntity>> = answerDao.observeForRequest(requestRemoteId)

    override fun observe(id: Long): Flow<AnswerEntity?> = answerDao.observe(id)

    /** Reloads the answers of one request (the request owner sees all, a helper only their own). */
    override suspend fun refreshForRequest(requestRemoteId: Long): Boolean {
        val client = remote ?: return false
        return runCatching {
            val rows = client.from(ANSWERS).select(Columns.raw(ANSWER_COLUMNS)) {
                filter { eq("request_id", requestRemoteId) }
                order("created_at", Order.ASCENDING)
            }.decodeList<AnswerDto>()
            answerDao.replaceForRequest(requestRemoteId, rows.map { it.toEntity() })
        }.onFailure { Log.w(TAG, "Answer refresh failed", it) }.isSuccess
    }

    /**
     * Reloads every answer the user wrote or received. No filter is needed: the RLS policy only
     * lets a user read answers they wrote or answers to their own requests.
     */
    override suspend fun refreshMine(): Boolean {
        val client = remote ?: return false
        val uid = currentUid(client) ?: return false
        return runCatching {
            val rows = client.from(ANSWERS).select(Columns.raw(ANSWER_COLUMNS)) {
                order("updated_at", Order.DESCENDING)
            }.decodeList<AnswerDto>()
            answerDao.replaceInvolving(uid, rows.map { it.toEntity() })
        }.onFailure { Log.w(TAG, "My answers refresh failed", it) }.isSuccess
    }

    /** Reloads the transaction history and the balance (both change together on the server). */
    override suspend fun refreshTransactions(): Boolean {
        val client = remote ?: return false
        val uid = currentUid(client) ?: return false
        return runCatching {
            val rows = client.from(TRANSACTIONS).select {
                filter { eq("user_id", uid) }
                order("created_at", Order.DESCENDING)
                limit(TRANSACTION_LIMIT)
            }.decodeList<TransactionDto>()
            transactionDao.replaceFor(uid, rows.map { it.toEntity() })
            refreshBalance(client, uid)
        }.onFailure { Log.w(TAG, "Transaction refresh failed", it) }.isSuccess
    }

    override suspend fun submit(requestRemoteId: Long, content: String, attachmentName: String?): Boolean {
        val client = remote ?: return false
        val uid = currentUid(client) ?: return false
        return runCatching {
            val saved = client.from(ANSWERS).insert(AnswerWriteDto(requestRemoteId, uid, content.trim(), attachmentName)) {
                select(Columns.raw(ANSWER_COLUMNS))
            }.decodeSingle<AnswerDto>()
            answerDao.upsert(listOf(saved.toEntity()))
        }.onFailure { Log.w(TAG, "Submitting answer failed", it) }.isSuccess
    }

    override suspend fun resubmit(answerId: Long, content: String, attachmentName: String?): Boolean {
        val client = remote ?: return false
        return runCatching {
            val saved = client.from(ANSWERS).update(AnswerResubmitDto(content.trim(), attachmentName, AnswerStatus.SUBMITTED)) {
                filter { eq("id", answerId) }
                select(Columns.raw(ANSWER_COLUMNS))
            }.decodeSingle<AnswerDto>()
            answerDao.upsert(listOf(saved.toEntity()))
        }.onFailure { Log.w(TAG, "Resubmitting answer failed", it) }.isSuccess
    }

    /** Accepts the answer and pays the helper (server function `accept_answer`); closes the request. */
    override suspend fun accept(answerId: Long, rating: Int, note: String): Boolean {
        val client = remote ?: return false
        val uid = currentUid(client) ?: return false
        val answer = answerDao.get(answerId) ?: return false
        return runCatching {
            client.postgrest.rpc(
                "accept_answer",
                buildJsonObject {
                    put("p_answer_id", answerId)
                    put("p_rating", rating)
                    put("p_note", note.trim())
                }
            )
            requestDao.setStatusByRemoteId(answer.requestRemoteId, RequestStatus.DONE)
            refreshForRequest(answer.requestRemoteId)
            // Normally the budget was already held at posting; refresh in case it was charged now.
            refreshBalance(client, uid)
        }.onFailure { Log.w(TAG, "Accepting answer failed", it) }.isSuccess
    }

    /** Sends the answer back to the helper with [note] (server function `request_revision`). */
    override suspend fun requestRevision(answerId: Long, note: String): Boolean {
        val client = remote ?: return false
        val answer = answerDao.get(answerId) ?: return false
        return runCatching {
            client.postgrest.rpc(
                "request_revision",
                buildJsonObject {
                    put("p_answer_id", answerId)
                    put("p_note", note.trim())
                }
            )
            refreshForRequest(answer.requestRemoteId)
        }.onFailure { Log.w(TAG, "Requesting revision failed", it) }.isSuccess
    }

    private suspend fun currentUid(client: SupabaseClient): String? {
        client.auth.awaitInitialization()
        return client.auth.currentUserOrNull()?.id
    }

    private suspend fun refreshBalance(client: SupabaseClient, uid: String) {
        val userId = session.userId.value ?: return
        val profile = client.from(PROFILES).select(Columns.list("id", "balance")) {
            filter { eq("id", uid) }
        }.decodeSingle<BalanceDto>()
        userDao.setBalance(userId, profile.balance)
    }

    private fun AnswerDto.toEntity() = AnswerEntity(
        id = id,
        requestRemoteId = requestId,
        requestTitle = request?.title.orEmpty(),
        requestBudget = request?.budget ?: 0,
        requestStatus = request?.status ?: RequestStatus.OPEN,
        requesterRemoteId = request?.userId.orEmpty(),
        // Accounts made in the Supabase dashboard may have no name; show a role instead of a blank.
        requesterName = request?.author?.name.orEmpty().ifBlank { "Requester" },
        helperRemoteId = helperId,
        helperName = helper?.name.orEmpty().ifBlank { "Helper" },
        content = content,
        attachmentName = attachmentName,
        status = status,
        revisionNote = revisionNote,
        rating = rating,
        reviewNote = reviewNote,
        createdAt = createdAt.toEpochMilliseconds(),
        updatedAt = updatedAt.toEpochMilliseconds()
    )

    private fun TransactionDto.toEntity() = TransactionEntity(
        id = id,
        userRemoteId = userId,
        amount = amount,
        kind = kind,
        description = description,
        createdAt = createdAt.toEpochMilliseconds()
    )

    private companion object {
        const val TAG = "AnswerRepository"
        const val ANSWERS = "answers"
        const val TRANSACTIONS = "transactions"
        const val PROFILES = "profiles"
        const val TRANSACTION_LIMIT = 100L
    }
}
