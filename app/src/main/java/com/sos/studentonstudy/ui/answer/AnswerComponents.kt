package com.sos.studentonstudy.ui.answer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.ui.AttachmentChip
import com.sos.studentonstudy.ui.InitialAvatar
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosStar
import com.sos.studentonstudy.ui.SosSuccess
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatAgo

/** Label and color of an answer's status badge. */
internal fun answerStatusLabel(status: String): Pair<String, Color> = when (status) {
    AnswerStatus.ACCEPTED -> "Accepted" to SosSuccess
    AnswerStatus.REVISION -> "Revision requested" to SosError
    else -> "Waiting for review" to SosPurple
}

/** Small rounded label, e.g. "Accepted" or "Floating". */
@Composable
internal fun StatusBadge(label: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        label,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Five stars; tapping one sets the rating when [onRate] is given. */
@Composable
internal fun RatingStars(rating: Int, modifier: Modifier = Modifier, size: Dp = 18.dp, onRate: ((Int) -> Unit)? = null) {
    Row(modifier = modifier) {
        for (star in 1..5) {
            val icon = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder
            val starModifier = Modifier.size(size).let { if (onRate != null) it.clickable { onRate(star) } else it }
            Icon(icon, contentDescription = "$star stars", tint = SosStar, modifier = starModifier)
        }
    }
}

/** An answer as a card: who wrote it, its status, the text and (once accepted) the rating. */
@Composable
internal fun AnswerCard(answer: AnswerEntity, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    SosCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        // Accounts made in the Supabase dashboard may have no name yet.
        val helperName = answer.helperName.ifBlank { "Helper" }
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(helperName, 32.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(helperName, color = SosText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatAgo(answer.updatedAt), color = SosMuted, fontSize = 12.sp)
                }
                val (label, color) = answerStatusLabel(answer.status)
                StatusBadge(label, color)
            }
            Spacer(Modifier.height(8.dp))
            Text(answer.content, color = SosText, fontSize = 14.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
            answer.attachmentName?.let {
                Spacer(Modifier.height(8.dp))
                AttachmentChip(it)
            }
            if (answer.status == AnswerStatus.REVISION && !answer.revisionNote.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                NoteBox("Revision note", answer.revisionNote, SosError)
            }
            if (answer.status == AnswerStatus.ACCEPTED && answer.rating != null) {
                Spacer(Modifier.height(8.dp))
                RatingStars(answer.rating)
                if (!answer.reviewNote.isNullOrBlank()) Text(answer.reviewNote, color = SosText, fontSize = 13.sp)
            }
        }
    }
}

/** A tinted box with a bold title, used for the requester's revision note. */
@Composable
internal fun NoteBox(title: String, note: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(note, color = SosText, fontSize = 13.sp)
    }
}
