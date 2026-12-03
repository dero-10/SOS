package com.sos.studentonstudy.data.repository

import android.util.Log
import com.sos.studentonstudy.data.RequestImageFiles
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.HelpHistoryEntity
import com.sos.studentonstudy.data.local.HelperDao
import com.sos.studentonstudy.data.local.RequestDao
import com.sos.studentonstudy.data.local.RequestEntity
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.data.local.TransactionDao
import com.sos.studentonstudy.data.local.TransactionEntity
import com.sos.studentonstudy.data.local.UserDao
import com.sos.studentonstudy.data.local.tagList
import com.sos.studentonstudy.data.remote.REQUEST_COLUMNS
import com.sos.studentonstudy.data.remote.REQUEST_IMAGES_BUCKET
import com.sos.studentonstudy.data.remote.RequestDto
import com.sos.studentonstudy.data.remote.RequestUpdateDto
import com.sos.studentonstudy.data.remote.RequestWriteDto
import com.sos.studentonstudy.data.remote.ReviewWriteDto
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.sos.studentonstudy.data.remote.deadlineFromIso
import com.sos.studentonstudy.data.remote.deadlineToIso
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import io.ktor.http.defaultForFileExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Outcome of an answer-flow step (Accept Help, Submit Answer, Verify / Revise, Rate). */
enum class FlowResult {
    Ok,
    /** Verify step: the answer was sent back for revision. */
    Revised,
    NotAllowed,
    /** Accept Help: someone else was already accepted. */
    AlreadyTaken,
    /** The request moved on (e.g. already verified) since the screen loaded. */
    WrongStatus,
    /** Verify step: the author's balance is lower than the budget. */
    InsufficientBalance,
    EmptyAnswer,
    Failed
}

/** Contract used by request screens and ViewModels; tests can supply in-memory requests. */
interface RequestRepository {
    val feed: Flow<List<RequestWithMeta>>
    val myRequests: Flow<List<RequestWithMeta>>
    val assignedToMe: Flow<List<RequestWithMeta>>
    val currentUserId: Long?
    fun observe(id: Long): Flow<RequestWithMeta?>
    suspend fun get(id: Long): RequestEntity?
    suspend fun refresh(): Boolean
    suspend fun save(request: RequestEntity): Boolean
    suspend fun delete(request: RequestEntity): Boolean
    suspend fun acceptHelp(requestId: Long, helperId: Long): FlowResult
    suspend fun submitAnswer(requestId: Long, answer: String, link: String?): FlowResult
    suspend fun reviewAnswer(requestId: Long, accept: Boolean, note: String): FlowResult
    suspend fun rateHelper(requestId: Long, stars: Int, comment: String): FlowResult
    suspend fun sweepImages()
}

/**
 * Help requests: the logged-in user's own (CRUD) and the public feed from everyone.
 *
 * With a [remote] Supabase client the server is the source of truth: writes go to Supabase first,
 * and [refresh] mirrors the feed and the user's own requests into Room (`requests.remoteId`),
 * which is what the screens observe. Without one, everything stays in Room as before.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RequestRepositoryImpl(
    private val requestDao: RequestDao,
    private val userDao: UserDao,
    private val helperDao: HelperDao,
    private val transactionDao: TransactionDao,
    private val session: SessionManager,
    private val imageFiles: RequestImageFiles,
    private val remote: SupabaseClient?,
    /** Runs after a successful [refresh]; used to pull the replies on the freshly cached requests. */
    private val onRefreshed: suspend () -> Unit = {}
) : RequestRepository {
    private val online = remote != null
    private val refreshLock = Mutex()

    /** Every public request, newest first; what Explore → Request shows. */
    override val feed: Flow<List<RequestWithMeta>> = requestDao.observeFeed(online)

    /** Requests the logged-in user created, including ones sent privately to a helper. */
    override val myRequests: Flow<List<RequestWithMeta>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else requestDao.observeOwnWithMeta(id, online)
    }

    /** History → To Do: requests the logged-in Mentor/Teacher works on (online only). */
    override val assignedToMe: Flow<List<RequestWithMeta>> = requestDao.observeAssignedToMe()

    override val currentUserId: Long? get() = session.userId.value

    override fun observe(id: Long): Flow<RequestWithMeta?> = requestDao.observeWithMeta(id)

    override suspend fun get(id: Long): RequestEntity? = requestDao.getById(id)

    /**
     * Pulls the newest public requests and all of the user's own requests from Supabase into Room,
     * and drops cached rows that were deleted on the server. Returns false when offline or on error.
     */
    override suspend fun refresh(): Boolean {
        val client = remote ?: return true
        client.auth.awaitInitialization()
        val uid = client.auth.currentUserOrNull()?.id ?: return false
        return refreshLock.withLock {
            runCatching {
                val feed = client.from(REQUESTS).select(Columns.raw(REQUEST_COLUMNS)) {
                    filter { exact("helper_id", null) }
                    order("created_at", Order.DESCENDING)
                    limit(FEED_LIMIT)
                }.decodeList<RequestDto>()
                val own = client.from(REQUESTS).select(Columns.raw(REQUEST_COLUMNS)) {
                    filter { eq("user_id", uid) }
                }.decodeList<RequestDto>()
                // Requests this user is helping with: sent to them privately, or their reply was accepted.
                val assigned = client.from(REQUESTS).select(Columns.raw(REQUEST_COLUMNS)) {
                    filter { eq("helper_id", uid) }
                }.decodeList<RequestDto>()
                val rows = (feed + own + assigned).distinctBy { it.id }
                rows.forEach { cache(client, it, uid) }
                val keep = rows.map { it.id }.toSet()
                requestDao.allRemote().filter { it.remoteId !in keep }.forEach { stale ->
                    requestDao.delete(stale)
                    imageFiles.delete(stale.imagePath)
                }
            }.onFailure { Log.w(TAG, "Request refresh failed", it) }.isSuccess
        }.also { ok -> if (ok) runCatching { onRefreshed() } }
    }

    /** Creates or updates [request]. Returns false when it could not be saved (no connection, server error). */
    override suspend fun save(request: RequestEntity): Boolean {
        val userId = session.userId.value ?: return false
        val client = remote
        val original = if (request.id == 0L) null else requestDao.getById(request.id)
        if (client == null || (original != null && original.remoteId == null)) {
            saveLocal(request, userId, original)
            return true
        }
        val uid = client.auth.currentUserOrNull()?.id ?: return false
        return runCatching {
            // A newly picked picture is a local file: upload it and point the request at the stored object.
            val imageObject = when {
                request.imagePath == null -> null
                request.imagePath == original?.imagePath -> objectPath(request.imagePath)
                else -> uploadImage(client, uid, request.imagePath)
            }
            val saved = if (original == null) {
                val body = RequestWriteDto(
                    userId = uid,
                    title = request.title,
                    details = request.details,
                    tags = request.tagList(),
                    estimatedTime = request.estimatedTime,
                    deadline = deadlineToIso(request.deadline),
                    budget = request.budget,
                    attachmentName = request.attachmentName,
                    imagePath = imageObject
                )
                client.from(REQUESTS).insert(body) { select(Columns.raw(REQUEST_COLUMNS)) }.decodeSingle<RequestDto>()
            } else {
                // Owner, helper and status are not client-writable on the server, so they are not sent.
                val body = RequestUpdateDto(
                    title = request.title,
                    details = request.details,
                    tags = request.tagList(),
                    estimatedTime = request.estimatedTime,
                    deadline = deadlineToIso(request.deadline),
                    budget = request.budget,
                    attachmentName = request.attachmentName,
                    imagePath = imageObject
                )
                client.from(REQUESTS).update(body) {
                    select(Columns.raw(REQUEST_COLUMNS))
                    filter { eq("id", original.remoteId!!) }
                }.decodeSingle<RequestDto>()
            }
            // The old picture is no longer referenced on the server.
            val oldObject = original?.imagePath?.let(::objectPath)
            if (oldObject != null && oldObject != imageObject) deleteObject(client, oldObject)
            cache(client, saved, uid)
            // The uploaded copy now lives on the server; the local file is no longer needed.
            if (request.imagePath != null && request.imagePath != original?.imagePath) imageFiles.delete(request.imagePath)
        }.onFailure { Log.w(TAG, "Saving request failed", it) }.isSuccess
    }

    /** Deletes [request]. Returns false when the server copy could not be deleted. */
    override suspend fun delete(request: RequestEntity): Boolean {
        val client = remote
        val remoteId = request.remoteId
        if (client != null && remoteId != null) {
            val deleted = runCatching {
                client.from(REQUESTS).delete { filter { eq("id", remoteId) } }
                request.imagePath?.let(::objectPath)?.let { deleteObject(client, it) }
            }.onFailure { Log.w(TAG, "Deleting request failed", it) }.isSuccess
            if (!deleted) return false
        }
        requestDao.delete(request)
        imageFiles.delete(request.imagePath)
        return true
    }

    // --- Answer flow (Figma "Answer flow": Accept Help → To Do → Submit Answer → Verify / Revise → Reward) ---

    /** The author picks the helper whose reply they want ("Accept Help" on a reply card). */
    override suspend fun acceptHelp(requestId: Long, helperId: Long): FlowResult {
        val request = requestDao.getById(requestId) ?: return FlowResult.Failed
        if (request.userId != session.userId.value) return FlowResult.NotAllowed
        if (request.status != RequestStatus.OPEN || request.helperId != null) return FlowResult.AlreadyTaken
        val helper = helperDao.getById(helperId) ?: return FlowResult.Failed
        val client = remote
        if (client == null || request.remoteId == null) {
            requestDao.update(request.copy(helperId = helperId, status = RequestStatus.IN_PROGRESS))
            // Offline the seeded helpers cannot act, so the demo helper hands in an answer right away.
            simulateHelperAnswer(requestId, revised = false)
            return FlowResult.Ok
        }
        val helperUuid = helper.remoteId ?: return FlowResult.Failed
        return rpc(client, "accept_help", request.remoteId) {
            put("p_request", request.remoteId)
            put("p_helper", helperUuid)
        }
    }

    /** The helper working on [requestId] hands in their answer (History → To Do → Submit Answer). */
    override suspend fun submitAnswer(requestId: Long, answer: String, link: String?): FlowResult {
        if (answer.isBlank()) return FlowResult.EmptyAnswer
        val request = requestDao.getById(requestId) ?: return FlowResult.Failed
        val client = remote ?: return FlowResult.NotAllowed
        val remoteId = request.remoteId ?: return FlowResult.Failed
        if (!request.assignedToMe) return FlowResult.NotAllowed
        return rpc(client, "submit_answer", remoteId) {
            put("p_request", remoteId)
            put("p_answer", answer.trim())
            put("p_link", link?.trim().orEmpty())
        }
    }

    /**
     * The author checks the submitted answer: [accept] pays the budget to the helper and closes the
     * request; otherwise it goes back to the helper with [note].
     */
    override suspend fun reviewAnswer(requestId: Long, accept: Boolean, note: String): FlowResult {
        val request = requestDao.getById(requestId) ?: return FlowResult.Failed
        val userId = session.userId.value ?: return FlowResult.Failed
        if (request.userId != userId) return FlowResult.NotAllowed
        if (request.status != RequestStatus.SUBMITTED) return FlowResult.WrongStatus
        val client = remote
        if (client == null || request.remoteId == null) return reviewLocal(request, userId, accept, note)
        val result = rpc(client, "review_answer", request.remoteId) {
            put("p_request", request.remoteId)
            put("p_accept", accept)
            put("p_note", note.trim())
        }
        if (result == FlowResult.Ok && accept) onBalanceChanged()
        return result
    }

    /** After verifying, the author rates the helper (1–5 stars); shown under the helper's Recent Helps. */
    override suspend fun rateHelper(requestId: Long, stars: Int, comment: String): FlowResult {
        val request = requestDao.getById(requestId) ?: return FlowResult.Failed
        if (request.status != RequestStatus.DONE || request.rated) return FlowResult.WrongStatus
        val helper = request.helperId?.let { helperDao.getById(it) } ?: return FlowResult.Failed
        val client = remote
        if (client == null || request.remoteId == null || helper.remoteId == null) {
            helperDao.insertHistory(
                HelpHistoryEntity(helperId = helper.id, title = request.title, stars = stars, tags = request.tags, completedAt = System.currentTimeMillis())
            )
            val reviews = helper.reviews + 1
            helperDao.update(helper.copy(reviews = reviews, rating = (helper.rating * helper.reviews + stars) / reviews))
            requestDao.markRated(request.id)
            return FlowResult.Ok
        }
        val uid = client.auth.currentUserOrNull()?.id ?: return FlowResult.Failed
        val saved = runCatching {
            client.from("reviews").insert(
                ReviewWriteDto(request.remoteId, helper.remoteId, uid, stars, comment.trim(), request.title, request.tagList())
            )
        }.onFailure { Log.w(TAG, "Rating failed", it) }
        // A duplicate (already rated on another device) also means there is nothing left to do.
        if (saved.isFailure && saved.exceptionOrNull()?.message?.contains("duplicate", ignoreCase = true) != true) return FlowResult.Failed
        requestDao.markRated(request.id)
        return FlowResult.Ok
    }

    /** Set by the app container: pulls the new balance and wallet history after money moved. */
    var onBalanceChanged: suspend () -> Unit = {}

    private suspend inline fun rpc(
        client: SupabaseClient,
        function: String,
        remoteId: Long,
        crossinline params: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit
    ): FlowResult {
        val code = runCatching {
            client.postgrest.rpc(function, buildJsonObject { params() }).data.trim().trim('"')
        }.onFailure { Log.w(TAG, "$function failed", it) }.getOrNull() ?: return FlowResult.Failed
        // Whatever the answer, the server copy may have moved on: mirror it again.
        refreshOne(client, remoteId)
        return when (code) {
            "ok" -> FlowResult.Ok
            "revise" -> FlowResult.Revised
            "already_taken" -> FlowResult.AlreadyTaken
            "wrong_status" -> FlowResult.WrongStatus
            "insufficient" -> FlowResult.InsufficientBalance
            "empty" -> FlowResult.EmptyAnswer
            "not_allowed", "no_reply" -> FlowResult.NotAllowed
            else -> FlowResult.Failed
        }
    }

    private suspend fun refreshOne(client: SupabaseClient, remoteId: Long) {
        val uid = client.auth.currentUserOrNull()?.id ?: return
        runCatching {
            client.from(REQUESTS).select(Columns.raw(REQUEST_COLUMNS)) { filter { eq("id", remoteId) } }
                .decodeSingleOrNull<RequestDto>()?.let { cache(client, it, uid) }
        }.onFailure { Log.w(TAG, "Could not reload request $remoteId", it) }
    }

    private suspend fun reviewLocal(request: RequestEntity, userId: Long, accept: Boolean, note: String): FlowResult {
        if (!accept) {
            requestDao.update(request.copy(status = RequestStatus.IN_PROGRESS, revisionNote = note.trim().ifEmpty { "Please revise your answer." }))
            simulateHelperAnswer(request.id, revised = true)
            return FlowResult.Revised
        }
        if (request.budget > 0) {
            if (userDao.adjustBalance(userId, -request.budget) == 0) return FlowResult.InsufficientBalance
            transactionDao.insert(TransactionEntity(userId = userId, title = "Paid for \"${request.title}\"", amount = -request.budget))
        }
        requestDao.update(request.copy(status = RequestStatus.DONE, revisionNote = null))
        request.helperId?.let { helperDao.getById(it) }?.let { helperDao.update(it.copy(helps = it.helps + 1, requests = it.requests + 1)) }
        return FlowResult.Ok
    }

    /** Offline demo only: the seeded helper hands in (or, after "Revise", reworks) their answer. */
    private suspend fun simulateHelperAnswer(requestId: Long, revised: Boolean) {
        val request = requestDao.getById(requestId) ?: return
        val helper = request.helperId?.let { helperDao.getById(it) } ?: return
        val text = if (revised) {
            "I've updated my answer based on your note: \"${request.revisionNote.orEmpty()}\". Let me know if it works now."
        } else {
            "Hi! I've finished \"${request.title}\". The full answer is in the link below. Let me know if anything needs changing."
        }
        requestDao.update(
            request.copy(
                status = RequestStatus.SUBMITTED,
                answer = text,
                answerLink = helper.portfolio.ifBlank { null },
                revisionNote = if (revised) request.revisionNote else null
            )
        )
    }

    /** Removes picture files that no request uses any more. */
    override suspend fun sweepImages() {
        imageFiles.sweepOrphans()
    }

    // --- Offline ----------------------------------------------------------------------------

    private suspend fun saveLocal(request: RequestEntity, userId: Long, original: RequestEntity?) {
        if (original == null) {
            requestDao.insert(request.copy(userId = userId))
        } else {
            requestDao.update(request)
            if (original.imagePath != request.imagePath) imageFiles.delete(original.imagePath)
        }
    }

    // --- Online helpers ---------------------------------------------------------------------

    /** Writes one server row into Room, caching its author first so the `users` foreign key holds. */
    private suspend fun cache(client: SupabaseClient, dto: RequestDto, myUid: String) {
        val authorId = dto.author?.let { userDao.cacheProfile(it) } ?: return
        val assignedToMe = dto.helperId != null && dto.helperId == myUid
        // A request with a helper needs that helper cached first; otherwise it would show up as a public one.
        // When the helper is the logged-in user there is no helper row: `assignedToMe` marks it instead.
        val helperLocalId = if (assignedToMe) null else dto.helperId?.let { helperDao.findByRemoteId(it)?.id ?: return }
        val existing = requestDao.findByRemoteId(dto.id)
        val entity = RequestEntity(
            id = existing?.id ?: 0,
            userId = authorId,
            title = dto.title,
            details = dto.details,
            tags = dto.tags.joinToString(","),
            estimatedTime = dto.estimatedTime,
            deadline = deadlineFromIso(dto.deadline),
            budget = dto.budget,
            attachmentName = dto.attachmentName,
            imagePath = dto.imagePath?.let { client.storage.from(REQUEST_IMAGES_BUCKET).publicUrl(it) }
                ?: if (dto.helperId != null) existing?.imagePath else null,
            createdAt = dto.createdAt.toEpochMilliseconds(),
            helperId = helperLocalId,
            remoteId = dto.id,
            maxResponses = existing?.maxResponses ?: RequestEntity.DEFAULT_MAX_RESPONSES,
            status = dto.status,
            answer = dto.answer,
            answerLink = dto.answerLink,
            revisionNote = dto.revisionNote,
            assignedToMe = assignedToMe,
            rated = existing?.rated ?: false
        )
        if (existing == null) requestDao.insert(entity) else requestDao.update(entity)
    }

    private suspend fun uploadImage(client: SupabaseClient, uid: String, localPath: String): String {
        val file = File(localPath)
        val extension = file.extension.ifEmpty { "jpg" }
        val objectPath = "$uid/${UUID.randomUUID()}.$extension"
        val bytes = withContext(Dispatchers.IO) { file.readBytes() }
        client.storage.from(REQUEST_IMAGES_BUCKET).upload(objectPath, bytes) {
            contentType = ContentType.defaultForFileExtension(extension)
        }
        return objectPath
    }

    private suspend fun deleteObject(client: SupabaseClient, objectPath: String) {
        runCatching { client.storage.from(REQUEST_IMAGES_BUCKET).delete(objectPath) }
            .onFailure { Log.w(TAG, "Could not delete $objectPath from storage", it) }
    }

    /** The storage object path inside a public URL, or null for a local file path. */
    private fun objectPath(imagePath: String): String? =
        imagePath.substringAfter("/object/public/$REQUEST_IMAGES_BUCKET/", missingDelimiterValue = "").ifEmpty { null }

    private companion object {
        const val TAG = "RequestRepository"
        const val REQUESTS = "requests"
        const val FEED_LIMIT = 100L
    }
}
