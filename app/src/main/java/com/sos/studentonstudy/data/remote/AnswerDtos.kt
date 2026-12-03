package com.sos.studentonstudy.data.remote

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Columns read for an answer, with its helper and its request (plus the request's author) embedded,
 * so one query gives everything the answer screens and History need (see supabase/schema.sql).
 */
internal const val ANSWER_COLUMNS =
    "id,request_id,helper_id,content,attachment_name,status,revision_note,rating,review_note,created_at,updated_at," +
        "helper:profiles!answers_helper_id_fkey(id,name)," +
        "request:requests!answers_request_id_fkey(id,title,budget,status,user_id,author:profiles!requests_user_id_fkey(id,name))"

/** A person's id and name, as embedded in an answer. */
@Serializable
data class PersonDto(val id: String, val name: String = "")

/** The part of a request embedded in an answer. */
@Serializable
data class AnswerRequestDto(
    val id: Long,
    val title: String,
    val budget: Long = 0,
    val status: String = "open",
    @SerialName("user_id") val userId: String,
    val author: PersonDto? = null
)

/** A row of `public.answers` as read by the app. */
@Serializable
data class AnswerDto(
    val id: Long,
    @SerialName("request_id") val requestId: Long,
    @SerialName("helper_id") val helperId: String,
    val content: String,
    @SerialName("attachment_name") val attachmentName: String? = null,
    val status: String,
    @SerialName("revision_note") val revisionNote: String? = null,
    val rating: Int? = null,
    @SerialName("review_note") val reviewNote: String? = null,
    @SerialName("created_at") val createdAt: Instant,
    @SerialName("updated_at") val updatedAt: Instant,
    val helper: PersonDto? = null,
    val request: AnswerRequestDto? = null
)

/** The columns a helper writes when answering a request. */
@Serializable
data class AnswerWriteDto(
    @SerialName("request_id") val requestId: Long,
    @SerialName("helper_id") val helperId: String,
    val content: String,
    @SerialName("attachment_name") val attachmentName: String?
)

/**
 * The columns a helper writes when resubmitting an answer that was sent back.
 * [status] has no default on purpose: kotlinx.serialization leaves default values out of the JSON,
 * so the server would never see "submitted" and the RLS policy would reject the update.
 */
@Serializable
data class AnswerResubmitDto(
    val content: String,
    @SerialName("attachment_name") val attachmentName: String?,
    val status: String
)

/** A row of `public.transactions`. */
@Serializable
data class TransactionDto(
    val id: Long,
    @SerialName("user_id") val userId: String,
    val amount: Long,
    val kind: String,
    val description: String = "",
    @SerialName("created_at") val createdAt: Instant
)
