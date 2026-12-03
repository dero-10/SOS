package com.sos.studentonstudy.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.ui.BackTopBar
import com.sos.studentonstudy.ui.EmptyState
import com.sos.studentonstudy.ui.LoadErrorBanner
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSuccess
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.answer.StatusBadge
import com.sos.studentonstudy.ui.answer.answerStatusLabel
import com.sos.studentonstudy.ui.formatAgo
import com.sos.studentonstudy.ui.formatIdr

/** History (Figma): the user's requests and the answers they wrote, with their status. */
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenRequest: (Long) -> Unit,
    onReviseAnswer: (Long) -> Unit,
    onAnswerAccepted: (Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = "History", onBack = onBack)
        TabRow(
            selectedTabIndex = state.tab.ordinal,
            containerColor = Color.Transparent,
            contentColor = SosPurple,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(positions[state.tab.ordinal]), color = SosPurple)
            }
        ) {
            HistoryTab.entries.forEach { tab ->
                Tab(
                    selected = state.tab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = {
                        Text(tab.label, color = if (state.tab == tab) SosPurple else SosMuted, fontWeight = FontWeight.SemiBold)
                    }
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.loadFailed) item { LoadErrorBanner(onRetry = viewModel::refresh) }
            when (state.tab) {
                HistoryTab.MyRequests -> {
                    if (state.requests.isEmpty()) {
                        item { EmptyState("No requests yet", "Requests you post will show up here.") }
                    }
                    items(state.requests, key = { it.id }) { item ->
                        RequestHistoryCard(item, onClick = { onOpenRequest(item.id) })
                    }
                }
                HistoryTab.MyAnswers -> {
                    if (!state.isOnline) {
                        item { EmptyState("Answers need an internet connection", "Log in with an online account to answer requests.") }
                    } else if (state.answers.isEmpty()) {
                        item { EmptyState("No answers yet", "Open someone's request and tap Answer this request.") }
                    }
                    items(state.answers, key = { it.id }) { answer ->
                        AnswerHistoryCard(
                            answer,
                            onClick = when (answer.status) {
                                AnswerStatus.REVISION -> ({ onReviseAnswer(answer.id) })
                                AnswerStatus.ACCEPTED -> ({ onAnswerAccepted(answer.id) })
                                else -> null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestHistoryCard(item: HistoryRequestItem, onClick: () -> Unit) {
    SosCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title,
                    color = SosText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.answered) StatusBadge("Answered", SosSuccess) else StatusBadge("Floating", SosPurple)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${item.answerCount} answers  •  ${formatIdr(item.budget)}  •  ${formatAgo(item.createdAt)}",
                color = SosMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun AnswerHistoryCard(answer: AnswerEntity, onClick: (() -> Unit)?) {
    SosCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    answer.requestTitle,
                    color = SosText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val (label, color) = answerStatusLabel(answer.status)
                StatusBadge(label, color)
            }
            Spacer(Modifier.height(4.dp))
            Text(answer.content, color = SosText, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(
                "${answer.requesterName}  •  ${formatIdr(answer.requestBudget)}  •  ${formatAgo(answer.updatedAt)}",
                color = SosMuted,
                fontSize = 12.sp
            )
        }
    }
}
