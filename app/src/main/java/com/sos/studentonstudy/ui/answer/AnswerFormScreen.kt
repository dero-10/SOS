package com.sos.studentonstudy.ui.answer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sos.studentonstudy.ui.AttachmentChip
import com.sos.studentonstudy.ui.BackTopBar
import com.sos.studentonstudy.ui.FieldError
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosTextField
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.rememberAttachmentPicker

/** Submit Answer / revise an answer (Figma "Submit Answer" and "Revision Requested"). */
@Composable
fun AnswerFormScreen(onDone: () -> Unit, viewModel: AnswerFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pickFile = rememberAttachmentPicker { viewModel.onAttachmentChange(it.name) }

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        BackTopBar(title = if (state.isRevision) "Revise Answer" else "Submit Answer", onBack = onDone)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 8.dp)
        ) {
            Text("Request", color = SosMuted, fontSize = 13.sp)
            Text(state.requestTitle, color = SosText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(16.dp))
            state.revisionNote?.let { note ->
                NoteBox("Revision requested", note.ifBlank { "The requester asked for changes." }, SosError)
                Spacer(Modifier.height(16.dp))
            }
            if (!state.isOnline) {
                Text("Answers need an internet connection", color = SosError, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
            }
            SosTextField(
                label = "Your answer",
                value = state.content,
                onValueChange = viewModel::onContentChange,
                placeholder = "Explain your solution step by step",
                error = state.contentError,
                singleLine = false,
                minLines = 8
            )
            Text("${state.content.length}/${AnswerFormViewModel.CONTENT_MAX}", color = SosMuted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            val attachment = state.attachmentName
            if (attachment != null) {
                AttachmentChip(attachment, onRemove = { viewModel.onAttachmentChange(null) })
            } else {
                TextButton(onClick = pickFile) { Text("+ Add Attachment", color = SosPurple, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(24.dp))
            SosButton(
                text = if (state.isRevision) "Resubmit Answer" else "Submit Answer",
                onClick = viewModel::submit,
                modifier = Modifier.fillMaxWidth(),
                loading = state.saving
            )
            state.message?.let { FieldError(it) }
            Spacer(Modifier.height(24.dp))
        }
    }
}
