package com.sos.studentonstudy.ui.balance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.TransactionEntity
import com.sos.studentonstudy.data.repository.AnswerRepository
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.ui.BackTopBar
import com.sos.studentonstudy.ui.EmptyState
import com.sos.studentonstudy.ui.LoadErrorBanner
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosSuccess
import com.sos.studentonstudy.ui.SosTeal
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatAgo
import com.sos.studentonstudy.ui.formatIdr
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BalanceUiState(
    val balance: Long = 0,
    val transactions: List<TransactionEntity> = emptyList(),
    val isOnline: Boolean = true,
    val loadFailed: Boolean = false
)

/** Signed amount as shown in the history, e.g. "+IDR 10,000" or "-IDR 5,000". */
internal fun formatSignedIdr(amount: Long): String = (if (amount >= 0) "+" else "-") + formatIdr(kotlin.math.abs(amount))

/** Balance (Figma): the current balance and the transaction history. */
@HiltViewModel
class BalanceViewModel @Inject constructor(
    auth: AuthRepository,
    private val answers: AnswerRepository
) : ViewModel() {
    private val loadFailed = MutableStateFlow(false)

    val uiState: StateFlow<BalanceUiState> = combine(auth.currentUser, answers.transactions, loadFailed) { user, transactions, failed ->
        BalanceUiState(user?.balance ?: 0, transactions, answers.isOnline, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BalanceUiState())

    init {
        refresh()
    }

    fun refresh() {
        if (!answers.isOnline) return
        viewModelScope.launch { loadFailed.value = !answers.refreshTransactions() }
    }
}

@Composable
fun BalanceScreen(onBack: () -> Unit, viewModel: BalanceViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = "Balance", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SosTeal, shadowElevation = 8.dp) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text("Your Balance", color = SosText, fontSize = 12.sp)
                        Text(formatIdr(state.balance), color = SosText, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item { Text("Transaction History", color = SosText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold) }
            if (state.loadFailed) item { LoadErrorBanner(onRetry = viewModel::refresh) }
            if (!state.isOnline) {
                item { EmptyState("Transaction history needs an internet connection", "Log in with an online account to see it.") }
            } else if (state.transactions.isEmpty()) {
                item { EmptyState("No transactions yet", "Top-ups, withdrawals and payments will show up here.") }
            }
            items(state.transactions, key = { it.id }) { TransactionRow(it) }
        }
    }
}

@Composable
private fun TransactionRow(transaction: TransactionEntity) {
    val incoming = transaction.amount >= 0
    val color = if (incoming) SosSuccess else SosError
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
            if (incoming) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.12f), CircleShape).padding(8.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(transactionTitle(transaction.kind), color = SosText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (transaction.description.isNotBlank()) {
                Text(transaction.description, color = SosMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(formatAgo(transaction.createdAt), color = SosMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(formatSignedIdr(transaction.amount), color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Short title for each kind of transaction written by the server (see supabase/schema.sql). */
internal fun transactionTitle(kind: String): String = when (kind) {
    "top_up" -> "Buy Credits"
    "withdraw" -> "Withdraw"
    "bounty_posted" -> "Request posted"
    "bounty_refunded" -> "Request refund"
    "bounty_paid" -> "Paid for an answer"
    "answer_reward" -> "Answer reward"
    else -> "Transaction"
}
