package com.sos.studentonstudy.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: Long): Flow<UserEntity?>

    @Query("UPDATE users SET name = :name, major = :major, university = :university, linkedinUrl = :linkedinUrl WHERE id = :id")
    suspend fun updateProfile(id: Long, name: String, major: String, university: String, linkedinUrl: String)

    /** Adds [delta] (negative to subtract) to the balance; returns 0 rows when that would go below zero. */
    @Query("UPDATE users SET balance = balance + :delta WHERE id = :id AND balance + :delta >= 0")
    suspend fun adjustBalance(id: Long, delta: Long): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Query("SELECT * FROM users WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: String): UserEntity?

    /** Overwrites the cached copy of an online account with the server's values. */
    @Query(
        "UPDATE users SET remoteId = :remoteId, name = :name, email = :email, major = :major, " +
            "university = :university, linkedinUrl = :linkedinUrl, balance = :balance WHERE id = :id"
    )
    suspend fun updateFromRemote(
        id: Long, remoteId: String, name: String, email: String, major: String,
        university: String, linkedinUrl: String, balance: Long
    )

    /** Caches another user's public profile (e.g. a request author) without touching the balance. */
    @Query(
        "UPDATE users SET remoteId = :remoteId, name = :name, email = :email, major = :major, " +
            "university = :university, linkedinUrl = :linkedinUrl WHERE id = :id"
    )
    suspend fun updatePublicProfile(
        id: Long, remoteId: String, name: String, email: String, major: String, university: String, linkedinUrl: String
    )

    @Query("UPDATE users SET balance = :balance WHERE id = :id")
    suspend fun setBalance(id: Long, balance: Long)
}

/** A request with its author's name and how many replies it has. */
data class RequestWithMeta(
    @Embedded val request: RequestEntity,
    val authorName: String,
    val replyCount: Int
)

private const val REQUEST_WITH_META =
    "SELECT r.*, u.name AS authorName, (SELECT COUNT(*) FROM replies WHERE requestId = r.id) AS replyCount " +
        "FROM requests r JOIN users u ON u.id = r.userId"

@Dao
interface RequestDao {
    /**
     * Public requests from everyone; privately sent requests are excluded.
     * When [online], only rows mirrored from Supabase count (local seed rows are hidden).
     */
    @Query("$REQUEST_WITH_META WHERE r.helperId IS NULL AND (:online = 0 OR r.remoteId IS NOT NULL) ORDER BY r.createdAt DESC")
    fun observeFeed(online: Boolean): Flow<List<RequestWithMeta>>

    /** Private requests to a helper stay local until chat moves online, so they are kept when [online]. */
    @Query(
        "$REQUEST_WITH_META WHERE r.userId = :userId " +
            "AND (:online = 0 OR r.remoteId IS NOT NULL OR r.helperId IS NOT NULL) ORDER BY r.createdAt DESC"
    )
    fun observeOwnWithMeta(userId: Long, online: Boolean): Flow<List<RequestWithMeta>>

    /** Marks a cached online request open/done after the server changed it (an answer was accepted). */
    @Query("UPDATE requests SET status = :status WHERE remoteId = :remoteId")
    suspend fun setStatusByRemoteId(remoteId: Long, status: String)

    @Query("SELECT * FROM requests WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): RequestEntity?

    @Query("SELECT * FROM requests WHERE remoteId IS NOT NULL")
    suspend fun allRemote(): List<RequestEntity>

    @Query("$REQUEST_WITH_META WHERE r.id = :id")
    fun observeWithMeta(id: Long): Flow<RequestWithMeta?>

    /** Every picture path still referenced by a request; used to find orphaned files. */
    @Query("SELECT imagePath FROM requests WHERE imagePath IS NOT NULL")
    suspend fun allImagePaths(): List<String>

    @Query("SELECT * FROM requests WHERE id = :id")
    suspend fun getById(id: Long): RequestEntity?

    @Insert
    suspend fun insert(request: RequestEntity): Long

    @Update
    suspend fun update(request: RequestEntity)

    @Delete
    suspend fun delete(request: RequestEntity)
}

@Dao
interface HelperDao {
    @Insert
    suspend fun insert(helper: HelperEntity): Long

    @Insert
    suspend fun insertHistory(history: HelpHistoryEntity)

    @Query("SELECT * FROM helpers ORDER BY online DESC, id ASC")
    fun observeAll(): Flow<List<HelperEntity>>

    @Query("SELECT * FROM helpers WHERE id = :id")
    fun observe(id: Long): Flow<HelperEntity?>

    @Query("SELECT COUNT(*) FROM helpers")
    suspend fun count(): Int

    @Query("SELECT * FROM help_history WHERE helperId = :helperId ORDER BY completedAt DESC")
    fun observeHistory(helperId: Long): Flow<List<HelpHistoryEntity>>
}

/** A reply joined with its author; [rating] and [helps] are only set for helpers. */
data class ReplyWithAuthor(
    val id: Long,
    val requestId: Long,
    val message: String,
    val link: String?,
    val createdAt: Long,
    val authorName: String,
    val rating: Double?,
    val helps: Int?,
    val isHelper: Boolean
)

/** A reply the logged-in user wrote, with the request it belongs to. */
data class MyReply(val replyId: Long, val requestId: Long, val requestTitle: String, val createdAt: Long)

@Dao
interface ReplyDao {
    @Insert
    suspend fun insert(reply: ReplyEntity): Long

    @Query(
        "SELECT r.id, r.requestId, r.message, r.link, r.createdAt, COALESCE(h.name, u.name, 'Unknown') AS authorName, " +
            "h.rating AS rating, h.helps AS helps, (r.helperId IS NOT NULL) AS isHelper " +
            "FROM replies r LEFT JOIN helpers h ON h.id = r.helperId LEFT JOIN users u ON u.id = r.userId " +
            "WHERE r.requestId = :requestId ORDER BY r.createdAt ASC, r.id ASC"
    )
    fun observeForRequest(requestId: Long): Flow<List<ReplyWithAuthor>>

    @Query(
        "SELECT r.id AS replyId, r.requestId AS requestId, q.title AS requestTitle, r.createdAt AS createdAt " +
            "FROM replies r JOIN requests q ON q.id = r.requestId WHERE r.userId = :userId ORDER BY r.createdAt DESC"
    )
    fun observeByUser(userId: Long): Flow<List<MyReply>>
}

/** Last message of one conversation, for the chat list. */
data class ChatPreview(val helperId: Long, val helperName: String, val lastText: String, val isRequest: Boolean, val createdAt: Long)

@Dao
interface ChatDao {
    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query(
        "SELECT h.id AS helperId, h.name AS helperName, m.text AS lastText, m.isRequest AS isRequest, m.createdAt AS createdAt " +
            "FROM chat_messages m JOIN helpers h ON h.id = m.helperId " +
            "WHERE m.userId = :userId AND m.id = (SELECT MAX(id) FROM chat_messages WHERE userId = :userId AND helperId = m.helperId) " +
            "ORDER BY m.createdAt DESC"
    )
    fun observePreviews(userId: Long): Flow<List<ChatPreview>>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND helperId = :helperId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(userId: Long, helperId: Long): Flow<List<ChatMessageEntity>>
}

/** How many answers one of the user's requests has, and whether one was accepted (History → My Requests). */
data class AnswerCount(val requestRemoteId: Long, val count: Int, val accepted: Boolean)

@Dao
interface AnswerDao {
    @Upsert
    suspend fun upsert(answers: List<AnswerEntity>)

    @Query("SELECT * FROM answers WHERE id = :id")
    fun observe(id: Long): Flow<AnswerEntity?>

    @Query("SELECT * FROM answers WHERE id = :id")
    suspend fun get(id: Long): AnswerEntity?

    @Query("SELECT * FROM answers WHERE requestRemoteId = :requestRemoteId ORDER BY createdAt ASC")
    fun observeForRequest(requestRemoteId: Long): Flow<List<AnswerEntity>>

    @Query("SELECT * FROM answers WHERE helperRemoteId = :helperRemoteId ORDER BY updatedAt DESC")
    fun observeByHelper(helperRemoteId: String): Flow<List<AnswerEntity>>

    @Query(
        "SELECT requestRemoteId, COUNT(*) AS count, MAX(status = 'accepted') AS accepted FROM answers " +
            "WHERE requesterRemoteId = :requesterRemoteId GROUP BY requestRemoteId"
    )
    fun observeCountsForRequester(requesterRemoteId: String): Flow<List<AnswerCount>>

    @Query("DELETE FROM answers WHERE requestRemoteId = :requestRemoteId")
    suspend fun deleteForRequest(requestRemoteId: Long)

    @Query("DELETE FROM answers WHERE helperRemoteId = :helperRemoteId OR requesterRemoteId = :helperRemoteId")
    suspend fun deleteInvolving(helperRemoteId: String)

    /** Replaces the cached answers of one request with the server's copy. */
    @Transaction
    suspend fun replaceForRequest(requestRemoteId: Long, answers: List<AnswerEntity>) {
        deleteForRequest(requestRemoteId)
        upsert(answers)
    }

    /** Replaces every cached answer the user wrote or received with the server's copy. */
    @Transaction
    suspend fun replaceInvolving(userRemoteId: String, answers: List<AnswerEntity>) {
        deleteInvolving(userRemoteId)
        upsert(answers)
    }
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE userRemoteId = :userRemoteId ORDER BY createdAt DESC, id DESC")
    fun observe(userRemoteId: String): Flow<List<TransactionEntity>>

    @Upsert
    suspend fun upsert(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE userRemoteId = :userRemoteId")
    suspend fun deleteFor(userRemoteId: String)

    @Transaction
    suspend fun replaceFor(userRemoteId: String, transactions: List<TransactionEntity>) {
        deleteFor(userRemoteId)
        upsert(transactions)
    }
}
