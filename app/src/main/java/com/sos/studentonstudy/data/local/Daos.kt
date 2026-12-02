package com.sos.studentonstudy.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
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

    @Query("UPDATE users SET role = :role WHERE id = :id")
    suspend fun updateRole(id: Long, role: String)

    @Query("UPDATE users SET experience = :experience WHERE id = :id")
    suspend fun updateExperience(id: Long, experience: String)

    @Query("UPDATE users SET expertise = :expertise WHERE id = :id")
    suspend fun updateExpertise(id: Long, expertise: String)

    @Query("UPDATE users SET interests = :interests WHERE id = :id")
    suspend fun updateInterests(id: Long, interests: String)

    @Query("UPDATE users SET photoPath = :photoPath WHERE id = :id")
    suspend fun updatePhoto(id: Long, photoPath: String?)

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

    /** Offline Reputation: replies the user wrote. */
    @Query("SELECT COUNT(*) FROM replies WHERE userId = :id")
    suspend fun replyCount(id: Long): Int
}

/** A request with its author's name, how many replies it has, and the helper working on it (if any). */
data class RequestWithMeta(
    @Embedded val request: RequestEntity,
    val authorName: String,
    val replyCount: Int,
    val helperName: String? = null
)

private const val REQUEST_WITH_META =
    "SELECT r.*, u.name AS authorName, (SELECT COUNT(*) FROM replies WHERE requestId = r.id) AS replyCount, " +
        "(SELECT name FROM helpers WHERE id = r.helperId) AS helperName " +
        "FROM requests r JOIN users u ON u.id = r.userId"

@Dao
interface RequestDao {
    /**
     * Public requests from everyone; privately sent requests are excluded.
     * When [online], only rows mirrored from Supabase count (local seed rows are hidden).
     */
    @Query(
        "$REQUEST_WITH_META WHERE r.helperId IS NULL AND r.assignedToMe = 0 AND r.status = 'open' " +
            "AND (:online = 0 OR r.remoteId IS NOT NULL) ORDER BY r.createdAt DESC"
    )
    fun observeFeed(online: Boolean): Flow<List<RequestWithMeta>>

    /** History → To Do: requests the logged-in user (a Mentor/Teacher) is working on or was sent. */
    @Query("$REQUEST_WITH_META WHERE r.assignedToMe = 1 ORDER BY r.createdAt DESC")
    fun observeAssignedToMe(): Flow<List<RequestWithMeta>>

    /** Private requests to a helper stay local until chat moves online, so they are kept when [online]. */
    @Query(
        "$REQUEST_WITH_META WHERE r.userId = :userId " +
            "AND (:online = 0 OR r.remoteId IS NOT NULL OR r.helperId IS NOT NULL) ORDER BY r.createdAt DESC"
    )
    fun observeOwnWithMeta(userId: Long, online: Boolean): Flow<List<RequestWithMeta>>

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

    /** Private requests (sent to a helper) that the server has not received yet. */
    @Query("SELECT * FROM requests WHERE userId = :userId AND helperId IS NOT NULL AND remoteId IS NULL ORDER BY createdAt ASC")
    suspend fun unsentPrivate(userId: Long): List<RequestEntity>

    @Query("SELECT * FROM requests WHERE userId = :userId AND helperId = :helperId AND remoteId IS NOT NULL ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestSentTo(userId: Long, helperId: Long): RequestEntity?

    @Query("UPDATE requests SET remoteId = :remoteId WHERE id = :id")
    suspend fun setRemoteId(id: Long, remoteId: Long)

    @Query("UPDATE requests SET rated = 1 WHERE id = :id")
    suspend fun markRated(id: Long)

    /** Remote ids of the cached requests (the replies on them are fetched from the server). */
    @Query("SELECT remoteId FROM requests WHERE remoteId IS NOT NULL")
    suspend fun allRemoteIds(): List<Long>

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

    /** When [online], only rows mirrored from Supabase count (local seed helpers are hidden). Chat-only contacts are left out. */
    @Query("SELECT * FROM helpers WHERE listed = 1 AND (:online = 0 OR remoteId IS NOT NULL) ORDER BY online DESC, name ASC, id ASC")
    fun observeAll(online: Boolean): Flow<List<HelperEntity>>

    @Query("SELECT * FROM helpers WHERE id = :id")
    suspend fun getById(id: Long): HelperEntity?

    @Query("SELECT * FROM helpers WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: String): HelperEntity?

    @Query("SELECT * FROM helpers WHERE remoteId IS NOT NULL")
    suspend fun allRemote(): List<HelperEntity>

    @androidx.room.Update
    suspend fun update(helper: HelperEntity)

    @androidx.room.Delete
    suspend fun delete(helper: HelperEntity)

    /** Keeps the row (their chats point at it) but hides it from the helper list. */
    @Query("UPDATE helpers SET listed = 0 WHERE id = :id")
    suspend fun unlist(id: Long)

    @Query("DELETE FROM help_history WHERE helperId = :helperId")
    suspend fun clearHistory(helperId: Long)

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
    val isHelper: Boolean,
    /** The local helper row of the author, when the reply was written by a helper. */
    val helperId: Long? = null
)

/** A reply the logged-in user wrote, with the request it belongs to. */
data class MyReply(val replyId: Long, val requestId: Long, val requestTitle: String, val createdAt: Long)

@Dao
interface ReplyDao {
    @Insert
    suspend fun insert(reply: ReplyEntity): Long

    @Query(
        "SELECT r.id, r.requestId, r.message, r.link, r.createdAt, COALESCE(h.name, u.name, 'Unknown') AS authorName, " +
            "h.rating AS rating, h.helps AS helps, (r.helperId IS NOT NULL) AS isHelper, r.helperId AS helperId " +
            "FROM replies r LEFT JOIN helpers h ON h.id = r.helperId LEFT JOIN users u ON u.id = r.userId " +
            "WHERE r.requestId = :requestId ORDER BY r.createdAt ASC, r.id ASC"
    )
    fun observeForRequest(requestId: Long): Flow<List<ReplyWithAuthor>>

    @Query(
        "SELECT r.id AS replyId, r.requestId AS requestId, q.title AS requestTitle, r.createdAt AS createdAt " +
            "FROM replies r JOIN requests q ON q.id = r.requestId WHERE r.userId = :userId ORDER BY r.createdAt DESC"
    )
    fun observeByUser(userId: Long): Flow<List<MyReply>>

    @Query("SELECT * FROM replies WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): ReplyEntity?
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
            "WHERE (:online = 0 OR h.remoteId IS NOT NULL) AND m.userId = :userId AND m.id = (SELECT MAX(id) FROM chat_messages WHERE userId = :userId AND helperId = m.helperId) " +
            "ORDER BY m.createdAt DESC"
    )
    fun observePreviews(userId: Long, online: Boolean): Flow<List<ChatPreview>>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND helperId = :helperId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(userId: Long, helperId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): ChatMessageEntity?

    /** Messages written here that the server has not received yet. */
    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND fromMe = 1 AND remoteId IS NULL ORDER BY createdAt ASC, id ASC")
    suspend fun unsent(userId: Long): List<ChatMessageEntity>

    @Query("UPDATE chat_messages SET remoteId = :remoteId WHERE id = :id")
    suspend fun setRemoteId(id: Long, remoteId: Long)
}

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY createdAt DESC, id DESC")
    fun observe(userId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): TransactionEntity?
}
