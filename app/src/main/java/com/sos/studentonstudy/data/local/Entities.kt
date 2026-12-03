package com.sos.studentonstudy.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true), Index(value = ["remoteId"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val major: String = "",
    val university: String = "",
    val linkedinUrl: String = "",
    val balance: Long = STARTING_BALANCE,
    /** Supabase auth user id (uuid) when this row caches an online account; null for offline-only accounts. */
    val remoteId: String? = null,
    /** "Student", "Mentor" or "Teacher" (setup → Who are you?); empty until chosen. */
    val role: String = "",
    /** Free text from Complete Profile, e.g. "UI/UX intern at a startup". */
    val experience: String = "",
    /** Comma-separated subjects the user can help with (setup → Set your expertise). */
    val expertise: String = "",
    /** Comma-separated categories the user wants to learn (setup → What do you want to learn?). */
    val interests: String = "",
    /** Path of the profile photo in app-private storage, or null for the initial avatar. */
    val photoPath: String? = null
) {
    companion object {
        const val STARTING_BALANCE = 250_000L
    }
}

/** A help request posted by a student (the CRUD module). */
@Entity(
    tableName = "requests",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HelperEntity::class,
            parentColumns = ["id"],
            childColumns = ["helperId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("userId"), Index("helperId"), Index(value = ["remoteId"], unique = true)]
)
data class RequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val details: String,
    /** Comma-separated tags, e.g. "Design,UI/UX". */
    val tags: String,
    val estimatedTime: Int,
    /** UTC midnight of the deadline day. */
    val deadline: Long,
    val budget: Long,
    val attachmentName: String? = null,
    /** Path of the request's picture in app-private storage, when the attachment was an image. */
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * The helper working on the request: set when it was sent privately via chat, or when the author
     * accepted a helper's reply ("Accept Help"). Such requests stay out of the Explore feed.
     */
    val helperId: Long? = null,
    /** `requests.id` on Supabase when this row mirrors a server request; null for local-only rows. */
    val remoteId: Long? = null,
    /** Create Request → "Response": how many helper replies the student wants at most. Kept in Room only. */
    val maxResponses: Int = DEFAULT_MAX_RESPONSES,
    /** One of [RequestStatus]. */
    @ColumnInfo(defaultValue = "open") val status: String = RequestStatus.OPEN,
    /** The helper's submitted answer and optional link (Submit Answer). */
    val answer: String? = null,
    val answerLink: String? = null,
    /** Why the author sent the answer back ("Revise"); cleared when a new answer is submitted. */
    val revisionNote: String? = null,
    /** True when the logged-in user is the helper working on this request (it shows under History → To Do). */
    @ColumnInfo(defaultValue = "0") val assignedToMe: Boolean = false,
    /** True once the author rated the helper after verifying. */
    @ColumnInfo(defaultValue = "0") val rated: Boolean = false
) {
    companion object {
        const val DEFAULT_MAX_RESPONSES = 10
    }
}

/** Steps of the answer flow (Figma "Answer flow"): Open → In progress → Submitted → Done. */
object RequestStatus {
    const val OPEN = "open"
    const val IN_PROGRESS = "in_progress"
    const val SUBMITTED = "submitted"
    const val DONE = "done"
    const val CANCELLED = "cancelled"

    fun label(status: String) = when (status) {
        IN_PROGRESS -> "In progress"
        SUBMITTED -> "Waiting for review"
        DONE -> "Done"
        CANCELLED -> "Cancelled"
        else -> "Open"
    }
}

fun RequestEntity.tagList(): List<String> = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }

/** A student who offers help (Explore → Helper tab and helper profile). */
@Entity(tableName = "helpers", indices = [Index(value = ["remoteId"], unique = true)])
data class HelperEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rating: Double,
    val helps: Int,
    val requests: Int,
    val reviews: Int,
    /** e.g. "Product Design, Universitas Pelita Harapan". */
    val education: String,
    /** Comma-separated skills, e.g. "Design,UI/UX". */
    val skills: String,
    val linkedinUrl: String,
    /** True for "Online", false for "Online today". */
    val online: Boolean,
    val portfolio: String,
    /** `profiles.id` (uuid) on Supabase when this row mirrors a server helper; null for local seed helpers. */
    val remoteId: String? = null,
    /**
     * False for a chat partner who is not (or no longer) a helper, e.g. a student who messaged a
     * Mentor. Such rows exist only so the chat can name them and are kept out of Explore → Helper.
     */
    @ColumnInfo(defaultValue = "1") val listed: Boolean = true
)

fun HelperEntity.skillList(): List<String> = skills.split(",").map { it.trim() }.filter { it.isNotEmpty() }

/** A finished help shown under "Recent Helps" on a helper profile. */
@Entity(
    tableName = "help_history",
    foreignKeys = [
        ForeignKey(
            entity = HelperEntity::class,
            parentColumns = ["id"],
            childColumns = ["helperId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("helperId")]
)
data class HelpHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val helperId: Long,
    val title: String,
    val stars: Int,
    val tags: String,
    val completedAt: Long
)

fun HelpHistoryEntity.tagList(): List<String> = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }

/** A reply on a request, written by a helper (seeded) or by the logged-in user. Exactly one of helperId/userId is set. */
@Entity(
    tableName = "replies",
    foreignKeys = [
        ForeignKey(entity = RequestEntity::class, parentColumns = ["id"], childColumns = ["requestId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = HelperEntity::class, parentColumns = ["id"], childColumns = ["helperId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("requestId"), Index("helperId"), Index("userId"), Index(value = ["remoteId"], unique = true)]
)
data class ReplyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val requestId: Long,
    val helperId: Long? = null,
    val userId: Long? = null,
    val message: String,
    /** Portfolio link or attached file name. */
    val link: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** `replies.id` on Supabase when mirrored from the server. */
    val remoteId: Long? = null
)

/** One chat bubble between the logged-in user and a helper. */
@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = HelperEntity::class, parentColumns = ["id"], childColumns = ["helperId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("userId", "helperId"), Index(value = ["remoteId"], unique = true)]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val helperId: Long,
    val text: String,
    val attachmentName: String? = null,
    val fromMe: Boolean,
    /** True for the bubble created when a request is sent to the helper. */
    val isRequest: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** `messages.id` on Supabase once the message has been sent to / received from the server. */
    val remoteId: Long? = null
)

object EstimatedTime {
    const val FAST = 0
    const val MODERATE = 1
    const val EXTENDED = 2
    val all = listOf(FAST, MODERATE, EXTENDED)

    fun label(value: Int) = when (value) {
        FAST -> "Fast (< 1 hour)"
        MODERATE -> "Moderate (< 1 day)"
        else -> "Extended (>1 day)"
    }
}

object RequestTags {
    val all = listOf("Design", "UI/UX", "Graphic Design", "Illustration", "Programming", "Writing", "Math", "3D Modeling")
}

fun UserEntity.expertiseList(): List<String> = expertise.split(",").map { it.trim() }.filter { it.isNotEmpty() }
fun UserEntity.interestList(): List<String> = interests.split(",").map { it.trim() }.filter { it.isNotEmpty() }

/** One line of Profile → Balance → Transaction History. [amount] is positive for money in, negative for money out. */
@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId"), Index(value = ["remoteId"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val amount: Long,
    val createdAt: Long = System.currentTimeMillis(),
    /** `wallet_events.id` on Supabase; online the history comes from the server. */
    val remoteId: Long? = null
)
