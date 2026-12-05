package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DurationPreset
import com.example.model.LoanRecord
import com.example.model.PaymentMethod
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.RoyalGold
import com.example.util.DateUtils
import com.example.viewmodel.LedgerViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditLoanScreen(
    viewModel: LedgerViewModel,
    editingLoan: LoanRecord?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isSaving by viewModel.isMutating.collectAsStateWithLifecycle()

    var recipientName by remember(editingLoan?.id) { mutableStateOf(editingLoan?.recipientName.orEmpty()) }
    var recipientPhone by remember(editingLoan?.id) { mutableStateOf(editingLoan?.recipientPhone.orEmpty()) }
    var sentAmountStr by remember(editingLoan?.id) {
        mutableStateOf(
            editingLoan?.sentAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }
    var expectedReceiveStr by remember(editingLoan?.id) {
        mutableStateOf(
            editingLoan?.expectedReceiveAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }
    var receiveManuallyEdited by remember(editingLoan?.id) {
        mutableStateOf(editingLoan != null && editingLoan.expectedReceiveAmount != editingLoan.sentAmount)
    }
    var selectedMethod by remember(editingLoan?.id) {
        mutableStateOf(editingLoan?.methodEnum() ?: PaymentMethod.BKASH)
    }
    var transactionRef by remember(editingLoan?.id) { mutableStateOf(editingLoan?.transactionRef.orEmpty()) }
    var note by remember(editingLoan?.id) { mutableStateOf(editingLoan?.note.orEmpty()) }

    val initialSentMillis = remember(editingLoan?.id) {
        editingLoan?.sentAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
    }
    var sentAtMillis by remember(editingLoan?.id) { mutableLongStateOf(initialSentMillis) }

    val initialPreset = remember(editingLoan?.id) {
        if (editingLoan == null) {
            DurationPreset.MONTH_6
        } else {
            DurationPreset.entries.firstOrNull {
                it != DurationPreset.CUSTOM &&
                    it.months.toLong() == editingLoan.durationMonths &&
                    it.days.toLong() == editingLoan.durationDays
            } ?: DurationPreset.CUSTOM
        }
    }
    var selectedPreset by remember(editingLoan?.id) { mutableStateOf(initialPreset) }
    var durationMonths by remember(editingLoan?.id) {
        mutableIntStateOf(editingLoan?.durationMonths?.toInt() ?: 6)
    }
    var durationDays by remember(editingLoan?.id) {
        mutableIntStateOf(editingLoan?.durationDays?.toInt() ?: 0)
    }
    var dueAtMillis by remember(editingLoan?.id) {
        mutableLongStateOf(
            editingLoan?.dueAtMillis?.takeIf { it > 0L }
                ?: DateUtils.calculateDueDateMillis(initialSentMillis, 6, 0)
        )
    }

    var showSentDatePicker by remember { mutableStateOf(false) }
    var showSentTimePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (editingLoan == null) "Record Money Given" else "Edit Transaction",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Borrower Details
                SectionCard(title = "Recipient Details") {
                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = {
                            recipientName = it
                            validationError = null
                        },
                        label = { Text("Recipient Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipient_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = recipientPhone,
                        onValueChange = {
                            recipientPhone = it
                            validationError = null
                        },
                        label = { Text("Phone / WhatsApp Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipient_phone_input")
                    )
                }

                // Amounts
                SectionCard(title = "Amount & Expected Return") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = sentAmountStr,
                            onValueChange = { newVal ->
                                sentAmountStr = newVal
                                if (!receiveManuallyEdited) {
                                    expectedReceiveStr = newVal
                                }
                                validationError = null
                            },
                            label = { Text("Sent Amount (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sent_amount_input")
                        )

                        OutlinedTextField(
                            value = expectedReceiveStr,
                            onValueChange = {
                                expectedReceiveStr = it
                                receiveManuallyEdited = true
                                validationError = null
                            },
                            label = { Text("Receive Amount (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("expected_receive_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !receiveManuallyEdited,
                            onClick = {
                                receiveManuallyEdited = false
                                expectedReceiveStr = sentAmountStr
                            },
                            label = { Text("Same as Sent") },
                            shape = CircleShape
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                val base = sentAmountStr.toDoubleOrNull() ?: 0.0
                                if (base > 0) {
                                    receiveManuallyEdited = true
                                    val withTen = base * 1.10
                                    expectedReceiveStr = if (withTen % 1.0 == 0.0) {
                                        withTen.toLong().toString()
                                    } else {
                                        String.format("%.2f", withTen)
                                    }
                                }
                            },
                            label = { Text("+10%") },
                            shape = CircleShape
                        )
                    }
                }

                // Payment Method
                SectionCard(title = "Payment Channel & TrxID") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val isSelected = selectedMethod == method
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedMethod = method },
                                label = {
                                    Text(
                                        text = method.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = method.brandColor,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("method_chip_${method.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = transactionRef,
                        onValueChange = { transactionRef = it },
                        label = { Text("Transaction ID / Ref (Optional)") },
                        placeholder = { Text("e.g., bKash TrxID 9G7H2K...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transaction_ref_input")
                    )
                }

                // Date, Time & Term Duration
                SectionCard(title = "Sent Date, Time & Return Duration") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PickerFieldBox(
                            label = "Sent Date",
                            value = DateUtils.formatDate(sentAtMillis),
                            icon = Icons.Rounded.CalendarMonth,
                            onClick = { showSentDatePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sent_date_picker_btn")
                        )
                        PickerFieldBox(
                            label = "Sent Time",
                            value = DateUtils.formatTime(sentAtMillis),
                            icon = Icons.Rounded.Schedule,
                            onClick = { showSentTimePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sent_time_picker_btn")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Select Return Duration (auto-calculates receive date)",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DurationPreset.entries.forEach { preset ->
                            val isSelected = selectedPreset == preset
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedPreset = preset
                                    if (preset == DurationPreset.CUSTOM) {
                                        showDueDatePicker = true
                                    } else {
                                        durationMonths = preset.months
                                        durationDays = preset.days
                                        dueAtMillis = DateUtils.calculateDueDateMillis(
                                            sentAtMillis,
                                            preset.months,
                                            preset.days
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = preset.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("duration_chip_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Calculated Return Date Card + Notification Preview
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDueDatePicker = true }
                            .testTag("calculated_due_date_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "RETURN / RECEIVE DATE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = DateUtils.formatDate(dueAtMillis),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Text(
                                    text = "Tap to adjust",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Notification Schedule",
                                    tint = RoyalGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Auto Alerts: ${DateUtils.formatShortDate(DateUtils.reminderTriggerMillis(dueAtMillis, 10))} (10d) • ${DateUtils.formatShortDate(DateUtils.reminderTriggerMillis(dueAtMillis, 3))} (3d) • ${DateUtils.formatShortDate(dueAtMillis)} (Due)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }

                // Note
                SectionCard(title = "Note (Optional)") {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note or agreement details") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_note_input")
                    )
                }

                Button(
                    onClick = {
                        val sentAmt = sentAmountStr.toDoubleOrNull()
                        val recvAmt = expectedReceiveStr.toDoubleOrNull()
                        when {
                            recipientName.trim().isEmpty() ->
                                validationError = "Please enter the recipient's name."
                            recipientPhone.trim().length < 3 ->
                                validationError = "Please enter a valid phone number."
                            sentAmt == null || sentAmt <= 0.0 ->
                                validationError = "Please enter a valid sent amount."
                            recvAmt == null || recvAmt <= 0.0 ->
                                validationError = "Please enter a valid expected receive amount."
                            else -> {
                                viewModel.saveLoan(
                                    appContext = context.applicationContext,
                                    existingLoanId = editingLoan?.id,
                                    recipientName = recipientName,
                                    recipientPhone = recipientPhone,
                                    sentAmount = sentAmt,
                                    expectedReceiveAmount = recvAmt,
                                    paymentMethod = selectedMethod,
                                    transactionRef = transactionRef,
                                    note = note,
                                    sentAtMillis = sentAtMillis,
                                    durationMonths = durationMonths,
                                    durationDays = durationDays,
                                    dueAtMillis = dueAtMillis,
                                    onComplete = { ok ->
                                        if (ok) onBack()
                                    }
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_loan_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = if (editingLoan == null) "Save & Generate Receipt" else "Update Receipt",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showSentDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = sentAtMillis)
        DatePickerDialog(
            onDismissRequest = { showSentDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = dateState.selectedDateMillis
                        if (picked != null) {
                            val currentCal = Calendar.getInstance().apply { timeInMillis = sentAtMillis }
                            val pickedCal = Calendar.getInstance().apply { timeInMillis = picked }
                            pickedCal.set(Calendar.HOUR_OF_DAY, currentCal.get(Calendar.HOUR_OF_DAY))
                            pickedCal.set(Calendar.MINUTE, currentCal.get(Calendar.MINUTE))
                            sentAtMillis = pickedCal.timeInMillis
                            if (selectedPreset != DurationPreset.CUSTOM) {
                                dueAtMillis = DateUtils.calculateDueDateMillis(
                                    sentAtMillis,
                                    durationMonths,
                                    durationDays
                                )
                            }
                        }
                        showSentDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showSentDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showSentTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = sentAtMillis }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { showSentTimePicker = false },
            title = { Text("Select Sent Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        sentAtMillis = DateUtils.combineDateAndTime(
                            sentAtMillis,
                            timeState.hour,
                            timeState.minute
                        )
                        showSentTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showSentTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showDueDatePicker) {
        val dueState = rememberDatePickerState(initialSelectedDateMillis = dueAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = dueState.selectedDateMillis
                        if (picked != null) {
                            dueAtMillis = picked
                            selectedPreset = DurationPreset.CUSTOM
                            durationMonths = 0
                            durationDays = 0
                        }
                        showDueDatePicker = false
                    }
                ) { Text("Set Due Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dueState)
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PickerFieldBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
