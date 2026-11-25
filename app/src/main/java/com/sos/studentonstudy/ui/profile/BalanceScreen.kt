package com.sos.studentonstudy.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.data.local.TransactionEntity
import com.sos.studentonstudy.ui.EmptyState
import com.sos.studentonstudy.ui.PurpleHeader
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosRow
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatIdr
import com.sos.studentonstudy.ui.translate
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

// Amount colors from the Balance frame.
private val IncomeGreen = Color(0xFF00A63E)
private val SpendRed = Color(0xFFE7000B)

@Composable
fun BalanceScreen(onBack: () -> Unit, viewModel: ProfileViewModel = viewModel(factory = SosViewModelFactory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(translate(it, language))
            viewModel.messageShown()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SosSurface)) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { PurpleHeader("Balance", onBack) }
            item {
                BalanceCard(
                    balance = state.user?.balance ?: 0L,
                    onWithdraw = { viewModel.openBalanceDialog(BalanceAction.Withdraw) },
                    onBuyCredits = { viewModel.openBalanceDialog(BalanceAction.BuyCredits) },
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 39.dp)
                )
            }
            item {
                Row(
                    modifier = Modifier.padding(start = 37.dp, end = 37.dp, top = 14.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Transaction History", color = SosText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            val list = transactions
            if (list != null && list.isEmpty()) {
                item { EmptyState("No transactions yet", "Buy credits or withdraw to see them here.") }
            } else if (list != null) {
                items(list, key = { it.id }) { transaction ->
                    TransactionCard(transaction, Modifier.padding(start = 37.dp, end = 37.dp, bottom = 12.dp))
                }
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    state.balanceDialog?.let { dialog ->
        BalanceAmountDialog(dialog, viewModel::onAmountChange, viewModel::confirmBalance, viewModel::dismissBalanceDialog)
    }
}

@Composable
private fun BalanceCard(balance: Long, onWithdraw: () -> Unit, onBuyCredits: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SosPurple,
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Your Balance", color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text(formatIdr(balance), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                WhitePillButton("Withdraw", Icons.Outlined.AccountBalance, onWithdraw)
                WhitePillButton("Buy Credits", Icons.Outlined.Payments, onBuyCredits)
            }
        }
    }
}

@Composable
private fun WhitePillButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SosPurple)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun TransactionCard(transaction: TransactionEntity, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = SosSurface, shadowElevation = 4.dp) {
        Row(
            modifier = Modifier.border(1.dp, SosRow, shape).padding(17.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(transaction.title, color = SosText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp)
                Spacer(Modifier.height(4.dp))
                Text(relativeTime(transaction.createdAt), color = SosMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                signedAmount(transaction.amount),
                color = if (transaction.amount >= 0) IncomeGreen else SpendRed,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** "+50,000" / "-25,000" without the currency, as in the Figma history list. */
private fun signedAmount(amount: Long): String {
    val digits = NumberFormat.getNumberInstance(Locale.US).format(kotlin.math.abs(amount))
    return if (amount >= 0) "+$digits" else "-$digits"
}

private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR

/** "Just now", "5 minutes ago", "2 hours ago", "1 day ago", "3 weeks ago", then the date. */
private fun relativeTime(millis: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - millis).coerceAtLeast(0)
    fun plural(count: Long, unit: String) = if (count == 1L) "1 $unit ago" else "$count ${unit}s ago"
    return when {
        diff < MINUTE -> "Just now"
        diff < HOUR -> plural(diff / MINUTE, "minute")
        diff < DAY -> plural(diff / HOUR, "hour")
        diff < 7 * DAY -> plural(diff / DAY, "day")
        diff < 30 * DAY -> plural(diff / (7 * DAY), "week")
        else -> SimpleDateFormat("dd MMM yyyy", Locale.US).format(millis)
    }
}
