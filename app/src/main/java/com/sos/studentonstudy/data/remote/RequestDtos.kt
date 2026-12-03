package com.sos.studentonstudy.data.remote

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Columns read for a request, with its author's public profile embedded (see supabase/schema.sql). */
internal const val REQUEST_COLUMNS =
    "id,user_id,helper_id,title,details,tags,estimated_time,deadline,budget,attachment_name,image_path,created_at," +
        "status,answer,answer_link,revision_note," +
        "author:profiles!requests_user_id_fkey(id,name,email,major,university,linkedin_url)"

internal const val REQUEST_IMAGES_BUCKET = "request-images"

/** A row of `public.requests` as read by the app. */
@Serializable
data class RequestDto(
    val id: Long,
    @SerialName("user_id") val userId: String,
    @SerialName("helper_id") val helperId: String? = null,
    val title: String,
    val details: String,
    val tags: List<String> = emptyList(),
    @SerialName("estimated_time") val estimatedTime: Int = 0,
    /** ISO date, e.g. "2026-11-20". */
    val deadline: String,
    val budget: Long = 0,
    @SerialName("attachment_name") val attachmentName: String? = null,
    /** Object path inside the [REQUEST_IMAGES_BUCKET] bucket, e.g. "<user uuid>/<file>.jpg". */
    @SerialName("image_path") val imagePath: String? = null,
    @SerialName("created_at") val createdAt: Instant,
    val author: ProfileDto? = null,
    val status: String = "open",
    val answer: String? = null,
    @SerialName("answer_link") val answerLink: String? = null,
    @SerialName("revision_note") val revisionNote: String? = null
)

/** The columns the app writes when creating or editing a request. */
@Serializable
data class RequestWriteDto(
    @SerialName("user_id") val userId: String,
    /** Set only when a request is sent privately to one helper. */
    @SerialName("helper_id") val helperId: String? = null,
    val title: String,
    val details: String,
    val tags: List<String>,
    @SerialName("estimated_time") val estimatedTime: Int,
    val deadline: String,
    val budget: Long,
    @SerialName("attachment_name") val attachmentName: String?,
    @SerialName("image_path") val imagePath: String?
)

/**
 * The columns an author may change when editing a request. Owner, helper and status are left out:
 * the server only lets the answer-flow functions change those.
 */
@Serializable
data class RequestUpdateDto(
    val title: String,
    val details: String,
    val tags: List<String>,
    @SerialName("estimated_time") val estimatedTime: Int,
    val deadline: String,
    val budget: Long,
    @SerialName("attachment_name") val attachmentName: String?,
    @SerialName("image_path") val imagePath: String?
)

/** Result of `my_reputation()` (Profile → Reputation). */
@Serializable
data class ReputationDto(
    val answered: Long = 0,
    val rating: Double = 0.0,
    val reviews: Long = 0,
    val done: Long = 0,
    val accepted: Long = 0,
    val earnings: Long = 0
)

/** A row of `wallet_events` (Profile → Balance → Transaction History). */
@Serializable
data class WalletEventDto(
    val id: Long,
    val title: String,
    val amount: Long,
    @SerialName("created_at") val createdAt: Instant
)

/** A review written by the requester after verifying an answer. */
@Serializable
data class ReviewWriteDto(
    @SerialName("request_id") val requestId: Long,
    @SerialName("helper_id") val helperId: String,
    @SerialName("reviewer_id") val reviewerId: String,
    val stars: Int,
    val comment: String,
    val title: String,
    val tags: List<String>
)

/** Room keeps deadlines as UTC midnight in millis; Postgres keeps a `date`. */
internal fun deadlineToIso(utcMidnightMillis: Long): String =
    Instant.fromEpochMilliseconds(utcMidnightMillis).toLocalDateTime(TimeZone.UTC).date.toString()

internal fun deadlineFromIso(iso: String): Long =
    LocalDate.parse(iso).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
