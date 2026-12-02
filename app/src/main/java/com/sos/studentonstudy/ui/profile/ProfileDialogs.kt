package com.sos.studentonstudy.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.LinkedInLogo
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosTextField
import com.sos.studentonstudy.ui.TagChip
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatIdr
import com.sos.studentonstudy.ui.setup.RoleCard
import com.sos.studentonstudy.ui.setup.roleOptions

private val AmountPresets = listOf(50_000L, 100_000L, 250_000L)

/** Amount prompt for Withdraw and Buy Credits. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BalanceAmountDialog(
    dialog: BalanceDialog,
    onAmountChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val note = when (dialog.action) {
        BalanceAction.Withdraw -> "Moves money out of your SOS balance. This is a demo, nothing is sent to a bank."
        BalanceAction.BuyCredits -> "Adds credits to your SOS balance. This is a demo, no real payment is made."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialog.action.title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(note, color = SosMuted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmountPresets.forEach { preset ->
                        TagChip(
                            text = formatIdr(preset),
                            selected = dialog.amount == preset.toString(),
                            fontSize = 13,
                            onClick = { onAmountChange(preset.toString()) }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                SosTextField(
                    label = "Amount (IDR)",
                    value = dialog.amount,
                    onValueChange = onAmountChange,
                    placeholder = "e.g. 50000",
                    error = dialog.error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(dialog.action.confirm, color = SosPurple, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SosMuted) } },
        containerColor = SosSurface
    )
}

/**
 * Connect LinkedIn from the profile: type a profile link and save it. When a link is already
 * saved ([savedUrl] not blank) the dialog also offers to open it or remove it.
 */
@Composable
internal fun LinkedinLinkDialog(
    dialog: LinkedinDialog,
    savedUrl: String,
    onLinkChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val connected = savedUrl.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinkedInLogo(24.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (connected) "LinkedIn" else "Connect LinkedIn", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text("Add your LinkedIn profile link so other students can see your background.", color = SosMuted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                FilledField(
                    value = dialog.link,
                    onValueChange = onLinkChange,
                    placeholder = "linkedin.com/in/yourname",
                    error = dialog.error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSave() })
                )
                if (connected) {
                    Spacer(Modifier.height(8.dp))
                    Row {
                        // Fails only when no browser is installed; there is nothing useful to show then.
                        TextButton(onClick = { runCatching { uriHandler.openUri(savedUrl) } }) {
                            Text("Open profile", color = SosPurple, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onRemove) { Text("Remove", color = SosError, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Save", color = SosPurple, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SosMuted) } },
        containerColor = SosSurface,
        titleContentColor = SosText
    )
}

/** "Who are you?" again, from Profile -> Role. Same cards as the setup step. */
@Composable
internal fun RoleDialogView(dialog: RoleDialog, onSelect: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your role", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Mentors and teachers are listed under Explore → Helper, so students can chat with them and send them requests.",
                    color = SosMuted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                roleOptions.forEach { option ->
                    RoleCard(option, selected = dialog.role == option.role) { onSelect(option.role) }
                    Spacer(Modifier.height(10.dp))
                }
                dialog.error?.let { Text(it, color = SosError, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !dialog.saving) { Text("Save", color = SosPurple, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SosMuted) } },
        containerColor = SosSurface,
        titleContentColor = SosText
    )
}
