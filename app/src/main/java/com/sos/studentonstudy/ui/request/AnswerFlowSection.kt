package com.sos.studentonstudy.ui.request

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosField
import com.sos.studentonstudy.ui.SosLavender
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosStar
import com.sos.studentonstudy.ui.SosStroke
import com.sos.studentonstudy.ui.SosSuccessBg
import com.sos.studentonstudy.ui.SosSuccessText
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosTeal
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosTextField
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatIdr

private val ProgressText = Color(0xFF1D4ED8)
private val ProgressBg = Color(0xFFDBEAFE)
private val ReviewText = Color(0xFFC2410C)
private val ReviewBg = Color(0xFFFFEDD5)

/** Colored pill for a request's answer-flow step (Open, In progress, Waiting for review, Done). */
@Composable
internal fun RequestStatusPill(status: String, modifier: Modifier = Modifier) {
    val (fg, bg) = when (status) {
        RequestStatus.IN_PROGRESS -> ProgressText to ProgressBg
        RequestStatus.SUBMITTED -> ReviewText to ReviewBg
        RequestStatus.DONE -> SosSuccessText to SosSuccessBg
        else -> SosPurple to SosLavender
    }
    Text(
        RequestStatus.label(status),
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.background(bg, RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

/** Figma "request Helper": "Chat with Helper" (teal) and "Accept Help" (purple) under a helper's reply. */
@Composable
internal fun ReplyActions(onChat: (() -> Unit)?, onAccept: (() -> Unit)?) {
    if (onChat == null && onAccept == null) return
    Spacer(Modifier.height(12.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        onChat?.let { PillButton("Chat with Helper", SosTeal, SosText, it) }
        onAccept?.let { PillButton("Accept Help", SosPurple, Color.White, it) }
    }
}

@Composable
private fun PillButton(text: String, background: Color, content: Color, onClick: () -> Unit) {
    Text(
        text,
        color = content,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .background(background, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

/**
 * The answer-flow card under the request: what the author or the helper has to do next.
 * Nothing is shown for an open public request that is not assigned yet.
 */
@Composable
internal fun AnswerFlowSection(state: RequestDetailUiState, viewModel: RequestDetailViewModel) {
    val item = state.item ?: return
    val request = item.request
    val helper = item.helperName ?: "Your helper"
    when {
        state.isAssignedToMe -> HelperTodo(item, state.flow, viewModel)
        !state.isOwn -> Unit
        request.helperId == null -> Unit
        request.status == RequestStatus.OPEN || request.status == RequestStatus.IN_PROGRESS -> FlowCard(request.status) {
            Text(
                if (request.status == RequestStatus.OPEN) "Sent to $helper. Waiting for their answer." else "$helper is working on your request.",
                color = SosText,
                fontSize = 14.sp
            )
            request.revisionNote?.let { NoteBox("Your revision note", it) }
        }
        request.status == RequestStatus.SUBMITTED -> FlowCard(request.status) {
            Text("$helper submitted an answer. Check it, then verify to pay or ask for a revision.", color = SosText, fontSize = 14.sp)
            AnswerBox(request.answer.orEmpty(), request.answerLink)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = viewModel::openRevise, enabled = !state.flow.busy, modifier = Modifier.weight(1f)) {
                    Text("Revise", color = SosPurple, fontWeight = FontWeight.SemiBold)
                }
                SosButton(
                    text = if (request.budget > 0) "Verify & pay ${formatIdr(request.budget)}" else "Verify",
                    onClick = viewModel::askVerify,
                    loading = state.flow.busy,
                    modifier = Modifier.weight(2f)
                )
            }
        }
        request.status == RequestStatus.DONE -> FlowCard(request.status) {
            Text("You verified $helper's answer.", color = SosText, fontSize = 14.sp)
            request.answer?.let { AnswerBox(it, request.answerLink) }
            if (!request.rated) {
                Spacer(Modifier.height(14.dp))
                Text("Rate $helper", color = SosText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                StarPicker(state.flow.stars, viewModel::onStarsChange)
                Spacer(Modifier.height(8.dp))
                FilledField(
                    value = state.flow.ratingComment,
                    onValueChange = viewModel::onRatingCommentChange,
                    placeholder = "Say something about their help (optional)",
                    singleLine = false,
                    minHeight = 64.dp
                )
                Spacer(Modifier.height(10.dp))
                SosButton("Send rating", viewModel::submitRating, loading = state.flow.busy)
            }
        }
    }
}

/** Helper side of the flow: To Do → Submit Answer → waiting for verification → reward. */
@Composable
private fun HelperTodo(item: RequestWithMeta, flow: AnswerFlowState, viewModel: RequestDetailViewModel) {
    val request = item.request
    FlowCard(request.status) {
        when (request.status) {
            RequestStatus.OPEN, RequestStatus.IN_PROGRESS -> {
                Text(
                    "${item.authorName} is waiting for your answer. You get ${formatIdr(request.budget)} once they verify it.",
                    color = SosText,
                    fontSize = 14.sp
                )
                request.revisionNote?.let { NoteBox("Revision requested", it) }
                Spacer(Modifier.height(12.dp))
                SosTextField(
                    label = "Your answer",
                    value = flow.answerText,
                    onValueChange = viewModel::onAnswerChange,
                    placeholder = "Explain your solution",
                    error = flow.answerError,
                    singleLine = false,
                    minLines = 4
                )
                Spacer(Modifier.height(10.dp))
                SosTextField(
                    label = "Link (optional)",
                    value = flow.answerLink,
                    onValueChange = viewModel::onAnswerLinkChange,
                    placeholder = "e.g. drive.google.com/…",
                    leadingIcon = Icons.Outlined.Link
                )
                Spacer(Modifier.height(14.dp))
                SosButton("Submit Answer", viewModel::submitAnswer, loading = flow.busy)
            }
            RequestStatus.SUBMITTED -> {
                Text("Answer sent. Waiting for ${item.authorName} to verify it.", color = SosText, fontSize = 14.sp)
                request.answer?.let { AnswerBox(it, request.answerLink) }
            }
            RequestStatus.DONE -> {
                Text(
                    if (request.budget > 0) "Verified! ${formatIdr(request.budget)} was added to your balance." else "Verified!",
                    color = SosText,
                    fontSize = 14.sp
                )
                request.answer?.let { AnswerBox(it, request.answerLink) }
            }
            else -> Text(RequestStatus.label(request.status), color = SosText, fontSize = 14.sp)
        }
    }
}

@Composable
private fun FlowCard(status: String, content: @Composable () -> Unit) {
    SosCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Status", color = SosText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                RequestStatusPill(status)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NoteBox(title: String, text: String) {
    Spacer(Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ReviewBg, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(title, color = ReviewText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(text, color = SosText, fontSize = 14.sp)
    }
}

@Composable
private fun AnswerBox(answer: String, link: String?) {
    val uriHandler = LocalUriHandler.current
    Spacer(Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SosField, RoundedCornerShape(8.dp))
            .border(1.dp, SosStroke, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(answer, color = SosText, fontSize = 14.sp)
        link?.let { url ->
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    // Fails only when there is no browser or the text is not a URL; nothing useful to show then.
                    runCatching { uriHandler.openUri(if (url.startsWith("http")) url else "https://$url") }
                }
            ) {
                Icon(Icons.Outlined.Link, contentDescription = null, tint = SosPurple, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(url, color = SosPurple, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun StarPicker(stars: Int, onPick: (Int) -> Unit) {
    Row {
        (1..5).forEach { value ->
            Icon(
                if (value <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = "$value stars",
                tint = if (value <= stars) SosStar else SosMuted,
                modifier = Modifier.size(36.dp).clickable { onPick(value) }.padding(2.dp)
            )
        }
    }
}

/** Accept Help / Verify / Revise dialogs for the request detail screen. */
@Composable
internal fun AnswerFlowDialogs(state: RequestDetailUiState, viewModel: RequestDetailViewModel) {
    val item = state.item ?: return
    val request = item.request
    state.flow.acceptTarget?.let { reply ->
        FlowDialog(
            title = "Accept ${reply.authorName}'s help?",
            message = if (request.budget > 0) {
                "${reply.authorName} will work on this request. You pay ${formatIdr(request.budget)} only after you verify their answer."
            } else {
                "${reply.authorName} will work on this request."
            },
            confirmText = "Accept Help",
            onConfirm = viewModel::confirmAccept,
            onDismiss = viewModel::dismissAccept
        )
    }
    if (state.flow.confirmVerify) {
        FlowDialog(
            title = "Verify this answer?",
            message = if (request.budget > 0) "${formatIdr(request.budget)} will be paid from your balance to ${item.helperName ?: "the helper"}."
            else "The request will be marked as done.",
            confirmText = "Verify",
            onConfirm = viewModel::confirmVerify,
            onDismiss = viewModel::dismissVerify
        )
    }
    state.flow.reviseNote?.let { note ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRevise,
            title = { Text("Ask for a revision", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Tell the helper what to change.", color = SosMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    FilledField(value = note, onValueChange = viewModel::onReviseNoteChange, placeholder = "e.g. Please add the formulas you used", singleLine = false, minHeight = 80.dp)
                }
            },
            confirmButton = { TextButton(onClick = viewModel::confirmRevise) { Text("Send", color = SosPurple, fontWeight = FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = viewModel::dismissRevise) { Text("Cancel", color = SosMuted) } },
            containerColor = SosSurface,
            titleContentColor = SosText
        )
    }
}

@Composable
private fun FlowDialog(title: String, message: String, confirmText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText, color = SosPurple, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SosMuted) } },
        containerColor = SosSurface,
        titleContentColor = SosText
    )
}
