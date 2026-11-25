package com.sos.studentonstudy.ui.request

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.sos.studentonstudy.data.local.EstimatedTime
import com.sos.studentonstudy.data.local.RequestTags
import com.sos.studentonstudy.ui.BackTopBar
import com.sos.studentonstudy.ui.ConfirmDialog
import com.sos.studentonstudy.ui.FieldError
import com.sos.studentonstudy.ui.FilledField
import com.sos.studentonstudy.ui.Inter
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosField
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSearchBar
import com.sos.studentonstudy.ui.SosStroke
import com.sos.studentonstudy.ui.SosTeal
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosTextField
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.TagChip
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.formatDate
import com.sos.studentonstudy.ui.formatIdr
import com.sos.studentonstudy.ui.rememberAttachmentPicker

/**
 * Request form, used for creating and editing a public request (Figma "Create Request") and for
 * sending a request privately to one helper (Figma "Add Request Details", the [RequestFormUiState.isDirect] mode).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestFormScreen(
    onDone: () -> Unit,
    onSent: (Long) -> Unit,
    viewModel: RequestFormViewModel = viewModel(factory = SosViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickFile = rememberAttachmentPicker { file ->
        scope.launch {
            // Pictures are copied into app storage so the request keeps showing them later.
            val image = if (file.mimeType?.startsWith("image/") == true) ImageStore.import(context, file.uri, file.mimeType) else null
            viewModel.onAttachmentChange(file.name, image)
        }
    }
    LaunchedEffect(state.finished) { if (state.finished) onDone() }
    LaunchedEffect(state.sentToHelperId) { state.sentToHelperId?.let(onSent) }

    if (state.isDirect) {
        DirectRequestForm(state, viewModel, pickFile, onPickCustomDate = { showDatePicker = true }, onBack = onDone)
    } else {
        PublicRequestForm(state, viewModel, pickFile, onPickCustomDate = { showDatePicker = true }, onBack = onDone)
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = state.deadline)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let(viewModel::onCustomDeadline)
                    showDatePicker = false
                }) { Text("OK", color = SosPurple) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = SosMuted) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (state.confirmDelete) {
        ConfirmDialog(
            title = "Delete request?",
            message = "\"${state.title}\" will be permanently removed.",
            confirmText = "Delete",
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete
        )
    }
}

// --- Create / edit a public request (Figma "Create Request") -----------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicRequestForm(
    state: RequestFormUiState,
    viewModel: RequestFormViewModel,
    pickFile: () -> Unit,
    onPickCustomDate: () -> Unit,
    onBack: () -> Unit
) {
    var subjectQuery by rememberSaveable { mutableStateOf("") }
    var subjectFocused by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        TealTopBar(title = if (state.isEdit) "Edit Request" else "Create Request", onBack = onBack) {
            if (state.isEdit) {
                IconButton(onClick = viewModel::requestDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete request", tint = SosText)
                }
            }
        }
        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SosPurple) }
            return@Column
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            FormSection("Subject") {
                SosSearchBar(
                    value = subjectQuery,
                    onValueChange = { subjectQuery = it },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { subjectFocused = it.isFocused },
                    placeholder = "Search"
                )
                val suggestions = RequestTags.all.filter { it !in state.tags && it.contains(subjectQuery.trim(), ignoreCase = true) }
                if ((subjectFocused || subjectQuery.isNotBlank()) && suggestions.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { tag ->
                            SuggestionChip(tag, onClick = {
                                viewModel.toggleTag(tag)
                                subjectQuery = ""
                            })
                        }
                    }
                }
                if (state.tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Figma tag order, like the saved request.
                        val picked = RequestTags.all.filter { it in state.tags } + state.tags.filter { it !in RequestTags.all }
                        picked.forEach { tag ->
                            TagChip(text = tag, fontSize = 13, onRemove = { viewModel.toggleTag(tag) })
                        }
                    }
                }
                state.tagsError?.let { FieldError(it) }
            }

            FormSection("Title") {
                FilledField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    placeholder = "Input title",
                    error = state.titleError,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
            }

            FormSection("Description") {
                FilledField(
                    value = state.details,
                    onValueChange = viewModel::onDetailsChange,
                    placeholder = "Describe what you need help with",
                    error = state.detailsError,
                    singleLine = false,
                    minHeight = 124.dp,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Spacer(Modifier.height(22.dp))
                AttachmentButton(state, viewModel, pickFile)
            }

            FormSection("Estimation Time") {
                EstimatedTimeDropdown(state.estimatedTime, viewModel::onEstimatedTimeChange)
            }

            FormSection("Deadline") {
                DeadlineChips(state, viewModel, onPickCustomDate, spacing = 14.dp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Budget")
                    Spacer(Modifier.height(12.dp))
                    StepperBox(
                        onUp = { viewModel.changeBudget(up = true) },
                        onDown = { viewModel.changeBudget(up = false) },
                        upLabel = "Increase budget",
                        downLabel = "Decrease budget"
                    ) {
                        BudgetInput(state.budget, viewModel::onBudgetInput, Modifier.weight(1f))
                    }
                    state.budgetError?.let { FieldError(it) }
                }
                Column(Modifier.weight(1f)) {
                    SectionLabel("Response")
                    Spacer(Modifier.height(12.dp))
                    StepperBox(
                        onUp = { viewModel.changeResponses(up = true) },
                        onDown = { viewModel.changeResponses(up = false) },
                        upLabel = "Increase responses",
                        downLabel = "Decrease responses"
                    ) {
                        Text(state.maxResponses.toString(), color = SosText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        state.formError?.let {
            Box(Modifier.fillMaxWidth().padding(horizontal = 32.dp)) { FieldError(it) }
        }
        SosButton(
            text = if (state.isEdit) "Save Changes" else "Post Request",
            onClick = viewModel::save,
            loading = state.saving,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
        )
    }
}

/** Light teal bar with a purple back arrow and a centered title. */
@Composable
private fun TealTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(72.dp).background(SosTeal).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = SosText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SosPurple)
        }
        Box(Modifier.align(Alignment.CenterEnd)) { actions() }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = SosText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun FormSection(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
        SectionLabel(label)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** Subject offered by the search: outlined so it reads differently from the picked teal chips. */
@Composable
private fun SuggestionChip(text: String, onClick: () -> Unit) {
    Text(
        "+ $text",
        color = SosText,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, SosStroke, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Gray box with the value on the left and small up/down arrows on the right (Budget and Response). */
@Composable
private fun StepperBox(
    onUp: () -> Unit,
    onDown: () -> Unit,
    upLabel: String,
    downLabel: String,
    value: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(SosField, RoundedCornerShape(10.dp))
            .border(1.dp, SosStroke.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        value()
        Column {
            Icon(
                Icons.Filled.ArrowDropUp,
                contentDescription = upLabel,
                tint = SosText,
                modifier = Modifier.size(width = 24.dp, height = 18.dp).clickable(onClick = onUp)
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                contentDescription = downLabel,
                tint = SosText,
                modifier = Modifier.size(width = 24.dp, height = 18.dp).clickable(onClick = onDown)
            )
        }
    }
}

/** Budget typed as digits, shown as "IDR 50,000". */
@Composable
private fun BudgetInput(budget: Long, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text("IDR ", color = SosText, fontSize = 14.sp)
        BasicTextField(
            value = if (budget > 0) budget.toString() else "",
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = SosText, fontSize = 14.sp, fontFamily = Inter),
            cursorBrush = SolidColor(SosPurple),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            visualTransformation = ThousandsSeparator,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Shows a run of digits with US thousands separators ("50000" → "50,000") without changing the stored text. */
private object ThousandsSeparator : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val n = digits.length
        val out = StringBuilder()
        digits.forEachIndexed { i, c ->
            out.append(c)
            if (i < n - 1 && (n - 1 - i) % 3 == 0) out.append(',')
        }
        val formatted = out.toString()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val commas = (0 until offset.coerceAtMost(n)).count { i -> i < n - 1 && (n - 1 - i) % 3 == 0 }
                return (offset + commas).coerceAtMost(formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val end = offset.coerceIn(0, formatted.length)
                return formatted.substring(0, end).count { it != ',' }
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

// --- Send a request to one helper (Figma "Add Request Details"), unchanged -----------------------

@Composable
private fun DirectRequestForm(
    state: RequestFormUiState,
    viewModel: RequestFormViewModel,
    pickFile: () -> Unit,
    onPickCustomDate: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        BackTopBar(title = "Add Request Details", onBack = onBack)
        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SosPurple) }
            return@Column
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 8.dp)
        ) {
            SosTextField(
                label = "Request details",
                value = state.details,
                onValueChange = viewModel::onDetailsChange,
                placeholder = "Input text",
                error = state.detailsError,
                singleLine = false,
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            Spacer(Modifier.height(12.dp))
            AttachmentButton(state, viewModel, pickFile)

            Spacer(Modifier.height(28.dp))
            Text("Estimated time", color = SosText, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            EstimatedTimeDropdown(state.estimatedTime, viewModel::onEstimatedTimeChange)

            Spacer(Modifier.height(28.dp))
            Text("Deadline", color = SosText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            DeadlineChips(state, viewModel, onPickCustomDate, spacing = 14.dp)

            Spacer(Modifier.height(28.dp))
            Text("Budget", color = SosText, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .background(SosField, RoundedCornerShape(8.dp))
                    .border(1.dp, SosStroke, RoundedCornerShape(8.dp))
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatIdr(state.budget), color = SosText, fontSize = 14.sp, modifier = Modifier.width(100.dp))
                Column {
                    Icon(
                        Icons.Filled.ArrowDropUp,
                        contentDescription = "Increase budget",
                        tint = SosText,
                        modifier = Modifier.size(24.dp).clickable { viewModel.changeBudget(up = true) }
                    )
                    Icon(
                        Icons.Filled.ArrowDropDown,
                        contentDescription = "Decrease budget",
                        tint = SosText,
                        modifier = Modifier.size(24.dp).clickable { viewModel.changeBudget(up = false) }
                    )
                }
            }
            state.budgetError?.let { FieldError(it) }
            Spacer(Modifier.height(24.dp))
        }
        state.formError?.let {
            Box(Modifier.fillMaxWidth().padding(horizontal = 40.dp)) { FieldError(it) }
        }
        SosButton(
            text = "Send",
            onClick = viewModel::save,
            loading = state.saving,
            modifier = Modifier.padding(horizontal = 40.dp, vertical = 20.dp)
        )
    }
}

// --- Shared pieces --------------------------------------------------------------------------

/** "+ Add Attachment" button, or the picked file with a remove button, plus the picture preview. */
@Composable
private fun AttachmentButton(state: RequestFormUiState, viewModel: RequestFormViewModel, pickFile: () -> Unit) {
    val attachment = state.attachmentName
    if (attachment == null) {
        GrayBox(onClick = pickFile) {
            Text("+ Add Attachment", color = SosText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    } else {
        GrayBox(onClick = pickFile) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                Icon(if (state.imagePath != null) Icons.Outlined.Image else Icons.Outlined.PictureAsPdf, contentDescription = null, tint = SosText)
                Spacer(Modifier.width(12.dp))
                Text(attachment, color = SosText, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Remove attachment",
                    tint = SosMuted,
                    modifier = Modifier.clickable { viewModel.onAttachmentChange(null, null) }
                )
            }
        }
    }
    state.imagePath?.let {
        Spacer(Modifier.height(12.dp))
        RequestImage(it, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)))
    }
}

/** Gray dropdown with a bolt icon listing the [EstimatedTime] options. */
@Composable
private fun EstimatedTimeDropdown(selected: Int, onSelect: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        GrayBox(onClick = { open = true }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = SosText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(EstimatedTime.label(selected), color = SosText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Choose estimated time", tint = SosText)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            EstimatedTime.all.forEach { option ->
                DropdownMenuItem(
                    text = { Text(EstimatedTime.label(option)) },
                    onClick = {
                        onSelect(option)
                        open = false
                    }
                )
            }
        }
    }
}

/** Today / Tomorrow / 3 days / 1 week / Custom date; the last one opens the date picker. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeadlineChips(
    state: RequestFormUiState,
    viewModel: RequestFormViewModel,
    onPickCustomDate: () -> Unit,
    spacing: androidx.compose.ui.unit.Dp
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DeadlineOption.entries.forEach { option ->
            val selected = state.deadlineOption == option
            val deadline = state.deadline
            val label = if (option == DeadlineOption.Custom && selected && deadline != null) formatDate(deadline) else option.label
            TagChip(
                text = label,
                selected = selected,
                fontSize = 14,
                onClick = {
                    if (option == DeadlineOption.Custom) onPickCustomDate() else viewModel.onDeadlineOption(option)
                }
            )
        }
    }
    state.deadlineError?.let { FieldError(it) }
}

@Composable
private fun GrayBox(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SosField)
            .border(1.dp, SosStroke.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}
