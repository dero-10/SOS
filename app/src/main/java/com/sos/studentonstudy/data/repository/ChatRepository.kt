package com.sos.studentonstudy.data.repository

import android.util.Log
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.ChatDao
import com.sos.studentonstudy.data.local.ChatMessageEntity
import com.sos.studentonstudy.data.local.ChatPreview
import com.sos.studentonstudy.data.local.HelperDao
import com.sos.studentonstudy.data.local.HelperEntity
import com.sos.studentonstudy.data.local.RequestDao
import com.sos.studentonstudy.data.local.RequestEntity
import com.sos.studentonstudy.data.local.tagList
import com.sos.studentonstudy.data.remote.HelperProfileDto
import com.sos.studentonstudy.data.remote.MESSAGE_COLUMNS
import com.sos.studentonstudy.data.remote.MessageDto
import com.sos.studentonstudy.data.remote.MessageWriteDto
import com.sos.studentonstudy.data.remote.REQUEST_COLUMNS
import com.sos.studentonstudy.data.remote.RequestDto
import com.sos.studentonstudy.data.remote.RequestWriteDto
import com.sos.studentonstudy.data.remote.deadlineToIso
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Conversations between the logged-in user and helpers (or, for a Mentor/Teacher, the students who wrote to them). */
interface ChatRepository {
    val previews: Flow<List<ChatPreview>>
    fun messages(helperId: Long): Flow<List<ChatMessageEntity>>
    suspend fun send(helperId: Long, text: String, attachmentName: String?)
    suspend fun sendRequest(helperId: Long, request: RequestEntity)

    /** Sends anything still unsent and pulls new messages. Returns false on failure; a no-op offline. */
    suspend fun refresh(): Boolean = true

    /** Suspends while listening for new messages from the server; returns at once offline. */
    suspend fun listen() {}
}

/**
 * Messages are written to Room first so they appear at once, then sent to Supabase. Anything that
 * could not be sent stays in Room (`remoteId == null`) and is retried on the next [refresh].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatRepositoryImpl(
    private val chatDao: ChatDao,
    private val requestDao: RequestDao,
    private val helperDao: HelperDao,
    private val session: SessionManager,
    private val remote: SupabaseClient? = null
) : ChatRepository {
    private val online = remote != null
    private val lock = Mutex()

    override val previews: Flow<List<ChatPreview>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatDao.observePreviews(id, online)
    }

    override fun messages(helperId: Long): Flow<List<ChatMessageEntity>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatDao.observeMessages(id, helperId)
    }

    override suspend fun send(helperId: Long, text: String, attachmentName: String?) {
        val userId = session.userId.value ?: return
        chatDao.insert(
            ChatMessageEntity(userId = userId, helperId = helperId, text = text.trim(), attachmentName = attachmentName, fromMe = true)
        )
        refresh()
    }

    /**
     * Sends a request privately to one helper: it becomes the first bubble in their chat and is also
     * recorded as a (non-public) request so it shows up in Recent and on the dashboard.
     */
    override suspend fun sendRequest(helperId: Long, request: RequestEntity) {
        val userId = session.userId.value ?: return
        requestDao.insert(request.copy(userId = userId, helperId = helperId))
        chatDao.insert(
            ChatMessageEntity(
                userId = userId,
                helperId = helperId,
                text = request.details,
                attachmentName = request.attachmentName,
                fromMe = true,
                isRequest = true
            )
        )
        refresh()
    }

    override suspend fun refresh(): Boolean {
        val client = remote ?: return true
        client.auth.awaitInitialization()
        val uid = client.auth.currentUserOrNull()?.id ?: return false
        val userId = session.userId.value ?: return false
        return lock.withLock {
            runCatching {
                pushRequests(client, uid, userId)
                pushMessages(client, uid, userId)
                pull(client, uid, userId)
            }.onFailure { Log.w(TAG, "Chat refresh failed", it) }.isSuccess
        }
    }

    override suspend fun listen() {
        val client = remote ?: return
        client.auth.awaitInitialization()
        val uid = client.auth.currentUserOrNull()?.id ?: return
        val channel = client.channel("messages-$uid")
        try {
            val inserts = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") { table = "messages" }
            channel.subscribe(blockUntilSubscribed = true)
            inserts.collect { refresh() }
        } finally {
            withContext(NonCancellable) { runCatching { client.realtime.removeChannel(channel) } }
        }
    }

    // --- Server sync -----------------------------------------------------------------------

    /** Private requests that were created while offline (or failed to send). */
    private suspend fun pushRequests(client: SupabaseClient, uid: String, userId: Long) {
        for (request in requestDao.unsentPrivate(userId)) {
            val helperUuid = helperDao.getById(request.helperId ?: continue)?.remoteId ?: continue
            val saved = client.from(REQUESTS).insert(
                RequestWriteDto(
                    userId = uid,
                    helperId = helperUuid,
                    title = request.title,
                    details = request.details,
                    tags = request.tagList(),
                    estimatedTime = request.estimatedTime,
                    deadline = deadlineToIso(request.deadline),
                    budget = request.budget,
                    attachmentName = request.attachmentName,
                    imagePath = null
                )
            ) { select(Columns.raw(REQUEST_COLUMNS)) }.decodeSingle<RequestDto>()
            requestDao.setRemoteId(request.id, saved.id)
        }
    }

    private suspend fun pushMessages(client: SupabaseClient, uid: String, userId: Long) {
        for (message in chatDao.unsent(userId)) {
            val helperUuid = helperDao.getById(message.helperId)?.remoteId ?: continue
            val requestRemoteId = if (message.isRequest) requestDao.latestSentTo(userId, message.helperId)?.remoteId else null
            val saved = client.from(MESSAGES).insert(
                MessageWriteDto(uid, helperUuid, message.text, message.attachmentName, requestRemoteId)
            ) { select(Columns.raw(MESSAGE_COLUMNS)) }.decodeSingle<MessageDto>()
            chatDao.setRemoteId(message.id, saved.id)
        }
    }

    private suspend fun pull(client: SupabaseClient, uid: String, userId: Long) {
        val rows = client.from(MESSAGES).select(Columns.raw(MESSAGE_COLUMNS)) {
            filter { or { eq("sender_id", uid); eq("receiver_id", uid) } }
            order("created_at", Order.ASCENDING)
            limit(MESSAGE_LIMIT)
        }.decodeList<MessageDto>()
        val fresh = rows.filter { chatDao.findByRemoteId(it.id) == null }
        cacheUnknownPartners(client, fresh.map { if (it.senderId == uid) it.receiverId else it.senderId }.toSet())
        for (row in fresh) {
            val fromMe = row.senderId == uid
            // Chats are keyed by a `helpers` row; students who message a Mentor/Teacher are cached as unlisted rows.
            val partner = helperDao.findByRemoteId(if (fromMe) row.receiverId else row.senderId) ?: continue
            chatDao.insert(
                ChatMessageEntity(
                    userId = userId,
                    helperId = partner.id,
                    text = row.text,
                    attachmentName = row.attachmentName,
                    fromMe = fromMe,
                    isRequest = row.requestId != null,
                    createdAt = row.createdAt.toEpochMilliseconds(),
                    remoteId = row.id
                )
            )
        }
    }

    /**
     * A helper receives messages from students who are not helpers themselves, so they are not in the
     * `helpers` cache yet. Store them as unlisted rows (hidden from Explore) so the chat can show their name.
     */
    private suspend fun cacheUnknownPartners(client: SupabaseClient, partnerIds: Set<String>) {
        val unknown = partnerIds.filter { helperDao.findByRemoteId(it) == null }
        if (unknown.isEmpty()) return
        val profiles = client.from(PROFILES).select { filter { isIn("id", unknown) } }.decodeList<HelperProfileDto>()
        for (profile in profiles) {
            helperDao.insert(
                HelperEntity(
                    name = profile.name.ifBlank { "Student" },
                    rating = 0.0, helps = 0, requests = 0, reviews = 0,
                    education = listOf(profile.major, profile.university).filter { it.isNotBlank() }.joinToString(", "),
                    skills = profile.skills.joinToString(","),
                    linkedinUrl = profile.linkedinUrl,
                    online = false,
                    portfolio = profile.portfolio,
                    remoteId = profile.id,
                    listed = false
                )
            )
        }
    }

    private companion object {
        const val TAG = "ChatRepository"
        const val PROFILES = "profiles"
        const val REQUESTS = "requests"
        const val MESSAGES = "messages"
        const val MESSAGE_LIMIT = 500L
    }
}
