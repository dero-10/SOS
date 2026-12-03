package com.sos.studentonstudy.ui.answer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sos.studentonstudy.ui.BackTopBar
import com.sos.studentonstudy.ui.FieldError
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosTextField
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatIdr

/** Review Answer (Figma): rating, a note, and "Request Revision" / "Accept & Pay". */
@Composable
fun ReviewAnswerScreen(onBack: () -> Unit, viewModel: ReviewAnswerViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val answer = state.answer

    LaunchedEffect(state.done) { if (state.done) onBack() }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        BackTopBar(title = "Review Answer", onBack = onBack)
        if (answer == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (state.loading) CircularProgressIndicator(color = SosPurple)
            }
            return@Column
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(answer.requestTitle, color = SosText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Budget ${formatIdr(answer.requestBudget)}", color = SosMuted, fontSize = 13.sp)
            AnswerCard(answer)
            if (state.canReview) {
                Text("Rate this answer", color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                RatingStars(state.rating, size = 36.dp, onRate = viewModel::onRatingChange)
                SosTextField(
                    label = "Note for the helper",
                    value = state.note,
                    onValueChange = viewModel::onNoteChange,
                    placeholder = "What was good, or what should change?",
                    singleLine = false,
                    minLines = 3
                )
                state.error?.let { FieldError(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = viewModel::requestRevision,
                        enabled = !state.busy,
                        // Same size and shape as SosButton next to it.
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = CircleShape
                    ) {
                        Text("Request Revision", color = SosPurple, fontWeight = FontWeight.SemiBold)
                    }
                    SosButton(
                        text = "Accept & Pay",
                        onClick = viewModel::askAccept,
                        modifier = Modifier.weight(1f),
                        loading = state.busy
                    )
                }
            } else {
                Text(
                    "This answer can no longer be reviewed.",
                    color = SosMuted,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (state.confirmAccept && answer != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissAccept,
            title = { Text("Accept & Pay?", fontWeight = FontWeight.Bold) },
            text = {
                Text("${formatIdr(answer.requestBudget)} goes to ${answer.helperName} and the request is closed. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::accept) { Text("Accept & Pay", color = SosPurple, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissAccept) { Text("Cancel", color = SosMuted) }
            },
            containerColor = SosSurface
        )
    }
}
