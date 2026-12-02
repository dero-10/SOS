package com.sos.studentonstudy.ui.recent

import androidx.compose.material.icons.outlined.PersonOutline
import com.sos.studentonstudy.ui.request.RequestStatusPill
import com.sos.studentonstudy.ui.formatIdr
import com.sos.studentonstudy.data.local.RequestStatus
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.ui.EmptyState
import com.sos.studentonstudy.ui.PurpleHeader
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosRow
import com.sos.studentonstudy.ui.SosStroke
import com.sos.studentonstudy.ui.SosSuccessBg
import com.sos.studentonstudy.ui.SosSuccessText
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.Text

private val FloatingText = Color(0xFFC2410C)
private val FloatingBg = Color(0xFFFFEDD5)
private val ScreenPadding = 20.dp

/** History tab (Figma "History"): the user's own requests and answers, switched with a segmented control. */
@Composable
fun RecentScreen(
    onOpenRequest: (Long) -> Unit,
    viewModel: RecentViewModel = viewModel(factory = SosViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(SosSurface)) {
        PurpleHeader("History", onBack = null)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 36.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SegmentedTabs(listOf("My Requests", "My Answers", "To Do"), selected = tab, onSelect = { tab = it }) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AccessTime, contentDescription = null, tint = SosPurple, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Latest", color = SosText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            when {
                state.loading -> item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SosPurple)
                    }
                }
                tab == 0 && state.myRequests.isEmpty() -> item {
                    EmptyState("No requests yet", "Requests you post or send to a helper will show up here.")
                }
                tab == 0 -> items(state.myRequests, key = { "request-${it.requestId}" }) { request ->
                    RequestHistoryCard(request, onClick = { onOpenRequest(request.requestId) })
                }
                tab == 1 && state.myAnswers.isEmpty() -> item {
                    EmptyState("No answers yet", "Requests you answer will show up here.")
                }
                tab == 1 -> items(state.myAnswers, key = { "reply-${it.replyId}" }) { answer ->
                    AnswerHistoryCard(answer, onClick = { onOpenRequest(answer.requestId) })
                }
                state.todo.isEmpty() -> item {
                    EmptyState(
                        "Nothing to do yet",
                        "When a student accepts your help or sends you a request, it shows up here. Set your role to Mentor or Teacher in Profile to be listed as a helper."
                    )
                }
                else -> items(state.todo, key = { "todo-${it.requestId}" }) { todo ->
                    TodoCard(todo, onClick = { onOpenRequest(todo.requestId) })
                }
            }
        }
    }
}

/** Gray track with a raised white segment for the selected option. */
@Composable
private fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SosRow, RoundedCornerShape(12.dp))
            .padding(3.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .then(if (isSelected) Modifier.shadow(4.dp, RoundedCornerShape(10.dp)) else Modifier)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) SosSurface else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (isSelected) SosPurple else SosMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    SosCard(
        modifier = Modifier.fillMaxWidth().border(1.dp, SosStroke, RoundedCornerShape(16.dp)),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) { content() }
    }
}

@Composable
private fun RequestHistoryCard(request: HistoryRequest, onClick: () -> Unit) {
    HistoryCard(onClick) {
        Text(request.title, color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val sentTo = request.sentTo
            if (sentTo != null) {
                MetaText(Icons.AutoMirrored.Outlined.Send, "Sent to $sentTo", Modifier.weight(1f, fill = false))
            } else {
                MetaText(Icons.Outlined.ChatBubbleOutline, if (request.answers == 1) "1 answer" else "${request.answers} answers")
            }
            Spacer(Modifier.width(8.dp))
            Text(request.timeAgo, color = SosMuted, fontSize = 11.sp, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            if (request.status == RequestStatus.OPEN) StatusPill(request.answered) else RequestStatusPill(request.status)
        }
    }
}

@Composable
private fun TodoCard(todo: HistoryTodo, onClick: () -> Unit) {
    HistoryCard(onClick) {
        Text(todo.title, color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetaText(Icons.Outlined.PersonOutline, todo.authorName, Modifier.weight(1f, fill = false))
            Text("  ·  ", color = SosMuted, fontSize = 13.sp)
            Text(formatIdr(todo.budget), color = SosMuted, fontSize = 12.sp, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            RequestStatusPill(todo.status)
        }
    }
}

@Composable
private fun AnswerHistoryCard(answer: HistoryAnswer, onClick: () -> Unit) {
    HistoryCard(onClick) {
        Text(answer.requestTitle, color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        // Separate texts so "You answered" and the time are each translated.
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetaText(Icons.AutoMirrored.Outlined.Reply, "You answered", Modifier.weight(1f, fill = false))
            Text("  ·  ", color = SosMuted, fontSize = 13.sp)
            Text(answer.timeAgo, color = SosMuted, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun MetaText(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = SosText, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = SosText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusPill(answered: Boolean) {
    Text(
        if (answered) "Answered" else "Floating",
        color = if (answered) SosSuccessText else FloatingText,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(if (answered) SosSuccessBg else FloatingBg, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}
