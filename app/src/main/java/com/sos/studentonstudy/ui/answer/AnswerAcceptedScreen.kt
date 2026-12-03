package com.sos.studentonstudy.ui.answer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.repository.AnswerRepository
import com.sos.studentonstudy.ui.BackTopBar
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSuccess
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatIdr
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AnswerAcceptedViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    answers: AnswerRepository
) : ViewModel() {
    private val answerId: Long = savedStateHandle.get<Long>(ANSWER_ID_ARG) ?: -1L

    val answer: StateFlow<AnswerEntity?> = answers.observe(answerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        const val ANSWER_ID_ARG = "answerId"
    }
}

/** Answer Accepted (Figma): shown to the helper once the requester accepted and paid. */
@Composable
fun AnswerAcceptedScreen(
    onBack: () -> Unit,
    onViewWallet: () -> Unit,
    onHome: () -> Unit,
    viewModel: AnswerAcceptedViewModel = hiltViewModel()
) {
    val answer by viewModel.answer.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = "", onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(96.dp).background(SosSuccess, CircleShape).padding(20.dp)
            )
            Text("Answer Accepted!", color = SosText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            answer?.let { accepted ->
                Text(
                    "${accepted.requesterName} accepted your answer to \"${accepted.requestTitle}\".",
                    color = SosMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Text("+${formatIdr(accepted.requestBudget)}", color = SosSuccess, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text("added to your balance", color = SosMuted, fontSize = 13.sp)
                accepted.rating?.let { RatingStars(it, size = 28.dp) }
                if (!accepted.reviewNote.isNullOrBlank()) {
                    Text("\"${accepted.reviewNote}\"", color = SosText, fontSize = 14.sp, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(24.dp))
            SosButton(text = "View Wallet", onClick = onViewWallet, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Text("Back to Home", color = SosPurple, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
