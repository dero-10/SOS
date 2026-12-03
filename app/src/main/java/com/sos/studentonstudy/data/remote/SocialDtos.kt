package com.sos.studentonstudy.data.remote

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A helper's public profile (`profiles` rows with `is_helper = true`). */
@Serializable
data class HelperProfileDto(
    val id: String,
    val name: String = "",
    val major: String = "",
    val university: String = "",
    @SerialName("linkedin_url") val linkedinUrl: String = "",
    val skills: List<String> = emptyList(),
    val portfolio: String = "",
    @SerialName("last_seen_at") val lastSeenAt: Instant
)

/** One row of the `helper_stats` view (computed from real reviews and requests). */
@Serializable
data class HelperStatsDto(
    @SerialName("helper_id") val helperId: String,
    val rating: Double = 0.0,
    val reviews: Long = 0,
    val helps: Long = 0,
    val requests: Long = 0
)

/** A review; its title and tags feed "Recent Helps" on the helper profile. */
@Serializable
data class ReviewDto(
    @SerialName("helper_id") val helperId: String,
    val stars: Int,
    val title: String = "",
    val tags: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: Instant
)

internal const val AUTHOR_COLUMNS = "id,name,email,major,university,linkedin_url"

internal const val REPLY_COLUMNS =
    "id,request_id,author_id,message,link,created_at,author:profiles!replies_author_id_fkey($AUTHOR_COLUMNS)"

@Serializable
data class ReplyDto(
    val id: Long,
    @SerialName("request_id") val requestId: Long,
    @SerialName("author_id") val authorId: String,
    val message: String,
    val link: String? = null,
    @SerialName("created_at") val createdAt: Instant,
    val author: ProfileDto? = null
)

@Serializable
data class ReplyWriteDto(
    @SerialName("request_id") val requestId: Long,
    @SerialName("author_id") val authorId: String,
    val message: String,
    val link: String?
)

internal const val MESSAGE_COLUMNS = "id,sender_id,receiver_id,text,attachment_name,request_id,created_at"

@Serializable
data class MessageDto(
    val id: Long,
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    val text: String = "",
    @SerialName("attachment_name") val attachmentName: String? = null,
    @SerialName("request_id") val requestId: Long? = null,
    @SerialName("created_at") val createdAt: Instant
)

@Serializable
data class MessageWriteDto(
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    val text: String,
    @SerialName("attachment_name") val attachmentName: String?,
    @SerialName("request_id") val requestId: Long?
)
