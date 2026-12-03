package com.sos.studentonstudy.data.repository

import android.util.Log
import com.sos.studentonstudy.data.SessionManager
import com.sos.studentonstudy.data.local.HelperDao
import com.sos.studentonstudy.data.local.MyReply
import com.sos.studentonstudy.data.local.ReplyDao
import com.sos.studentonstudy.data.local.ReplyEntity
import com.sos.studentonstudy.data.local.ReplyWithAuthor
import com.sos.studentonstudy.data.local.RequestDao
import com.sos.studentonstudy.data.local.UserDao
import com.sos.studentonstudy.data.remote.REPLY_COLUMNS
import com.sos.studentonstudy.data.remote.ReplyDto
import com.sos.studentonstudy.data.remote.ReplyWriteDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Replies on requests; new replies are written as the logged-in user.
 * With a [remote] Supabase client a reply is saved on the server first and then cached in Room.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReplyRepository(
    private val replyDao: ReplyDao,
    private val requestDao: RequestDao,
    private val helperDao: HelperDao,
    private val userDao: UserDao,
    private val session: SessionManager,
    private val remote: SupabaseClient? = null
) {
    private val lock = Mutex()

    val myReplies: Flow<List<MyReply>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else replyDao.observeByUser(id)
    }

    fun replies(requestId: Long): Flow<List<ReplyWithAuthor>> = replyDao.observeForRequest(requestId)

    /** Returns false when the reply could not be saved (no connection, server error). */
    suspend fun post(requestId: Long, message: String, link: String?): Boolean {
        val userId = session.userId.value ?: return false
        val client = remote
        val request = requestDao.getById(requestId)
        if (client == null || request?.remoteId == null) {
            replyDao.insert(ReplyEntity(requestId = requestId, userId = userId, message = message.trim(), link = link))
            return true
        }
        val uid = client.auth.currentUserOrNull()?.id ?: return false
        return lock.withLock {
            runCatching {
                val saved = client.from(REPLIES).insert(ReplyWriteDto(request.remoteId, uid, message.trim(), link)) {
                    select(Columns.raw(REPLY_COLUMNS))
                }.decodeSingle<ReplyDto>()
                cache(saved, uid, userId)
            }.onFailure { Log.w(TAG, "Posting reply failed", it) }.isSuccess
        }
    }

    /** Pulls the replies on every cached request from the server. Returns false on failure; a no-op offline. */
    suspend fun refresh(): Boolean {
        val client = remote ?: return true
        client.auth.awaitInitialization()
        val uid = client.auth.currentUserOrNull()?.id ?: return false
        val userId = session.userId.value ?: return false
        val requestIds = requestDao.allRemoteIds()
        if (requestIds.isEmpty()) return true
        return lock.withLock {
            runCatching {
                val rows = client.from(REPLIES).select(Columns.raw(REPLY_COLUMNS)) {
                    filter { isIn("request_id", requestIds) }
                    order("created_at", Order.ASCENDING)
                }.decodeList<ReplyDto>()
                rows.forEach { cache(it, uid, userId) }
            }.onFailure { Log.w(TAG, "Reply refresh failed", it) }.isSuccess
        }
    }

    /** Writes one server reply into Room; the author becomes a helper row, the user, or a cached profile. */
    private suspend fun cache(dto: ReplyDto, myUid: String, myUserId: Long) {
        if (replyDao.findByRemoteId(dto.id) != null) return
        val request = requestDao.findByRemoteId(dto.requestId) ?: return
        val helper = helperDao.findByRemoteId(dto.authorId)
        val authorUserId = when {
            helper != null -> null
            dto.authorId == myUid -> myUserId
            else -> dto.author?.let { userDao.cacheProfile(it) } ?: return
        }
        replyDao.insert(
            ReplyEntity(
                requestId = request.id,
                helperId = helper?.id,
                userId = authorUserId,
                message = dto.message,
                link = dto.link,
                createdAt = dto.createdAt.toEpochMilliseconds(),
                remoteId = dto.id
            )
        )
    }

    private companion object {
        const val TAG = "ReplyRepository"
        const val REPLIES = "replies"
    }
}
