package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.LoanFilter
import com.example.model.LoanRecord
import com.example.notifications.ReminderReceiver
import com.example.notifications.ReminderScheduler
import com.example.ui.components.LoanTransactionCard
import com.example.ui.components.PortfolioHeroCard
import com.example.ui.theme.CrimsonOverdue
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RoyalGold
import com.example.util.CurrencyUtils
import com.example.viewmodel.LedgerViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: LedgerViewModel,
    userDisplayName: String,
    onAddLoan: () -> Unit,
    onOpenReceipt: (LoanRecord) -> Unit,
    onOpenStudioAndAnalytics: () -> Unit
) {
    val context = LocalContext.current
    val loansState by viewModel.loansState.collectAsStateWithLifecycle()
    val filteredLoans by viewModel.filteredLoans.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var hasNotifPerm by remember {
        mutableStateOf(ReminderReceiver.hasNotificationPermission(context))
    }
    var quickConfirmLoan by remember { mutableStateOf<LoanRecord?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Automatically synchronize 10d, 3d, and due-date alarms whenever Firestore list updates
    LaunchedEffect(loansState) {
        val loaded = (loansState as? UiState.Success)?.data
        if (loaded != null) {
            ReminderScheduler.syncAllReminders(context, loaded)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawingCompat(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddLoan,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_loan_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Give Money"
                    )
                },
                text = {
                    Text(
                        text = "Give Money",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Brand Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_launcher_crest),
                                contentDescription = "JM Ledger Logo",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "JM Ledger",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (userDisplayName.isNotBlank()) {
                                        "Hi, $userDisplayName • JM Studio"
                                    } else {
                                        "Crafted by JM Studio"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onOpenStudioAndAnalytics()
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("notifications_header_button")
                            ) {
                                Icon(
                                    imageVector = if (hasNotifPerm) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = "Notification Status",
                                    tint = if (hasNotifPerm) MaterialTheme.colorScheme.primary else RoyalGold
                                )
                            }

                            IconButton(
                                onClick = onOpenStudioAndAnalytics,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("studio_analytics_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = "Analytics & JM Studio Info"
                                )
                            }
                        }
                    }
                }

                // Portfolio Hero Summary Card
                item {
                    PortfolioHeroCard(summary = summary)
                }

                // Notification Permission Callout (Android 13+)
                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        Surface(
                            color = RoyalGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                .testTag("enable_notifications_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Enable Alerts",
                                    tint = RoyalGold
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Enable Due-Date Phone Alerts",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Tap to allow 10-day, 3-day & due-date notifications.",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Overdue Alert Banner
                if (summary.overdueCount > 0 && selectedFilter != LoanFilter.OVERDUE) {
                    item {
                        Surface(
                            color = CrimsonOverdue.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CrimsonOverdue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setFilter(LoanFilter.OVERDUE) }
                                .testTag("overdue_alert_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Overdue Loans",
                                    tint = CrimsonOverdue
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${summary.overdueCount} payment(s) passed the due date without receipt confirmation. Tap to review Overdue.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = CrimsonOverdue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                // Search Bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_loans_input"),
                        placeholder = { Text("Search name, phone, bKash/Nagad, receipt...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = "Search")
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear Search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }

                // Filter Chips
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(LoanFilter.entries) { filter ->
                            val selected = selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setFilter(filter) },
                                label = {
                                    Text(
                                        text = when (filter) {
                                            LoanFilter.OVERDUE -> if (summary.overdueCount > 0) "Overdue (${summary.overdueCount})" else "Overdue"
                                            LoanFilter.DUE_SOON -> if (summary.dueSoonCount > 0) "Due Soon (${summary.dueSoonCount})" else "Due Soon"
                                            else -> filter.label
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (filter == LoanFilter.OVERDUE) {
                                        CrimsonOverdue
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                // Main List State
                when (val state = loansState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    is UiState.Success -> {
                        if (filteredLoans.isEmpty()) {
                            item {
                                EmptyLedgerState(
                                    hasAnyLoans = state.data.isNotEmpty(),
                                    onAddLoan = onAddLoan
                                )
                            }
                        } else {
                            items(
                                items = filteredLoans,
                                key = { it.id }
                            ) { loan ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn() + slideInVertically { it / 8 },
                                    exit = fadeOut()
                                ) {
                                    LoanTransactionCard(
                                        loan = loan,
                                        onOpenReceipt = { onOpenReceipt(loan) },
                                        onQuickConfirmReceived = { quickConfirmLoan = loan }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Confirm Received Dialog
    quickConfirmLoan?.let { targetLoan ->
        ConfirmReceivedDialog(
            loan = targetLoan,
            onDismiss = { quickConfirmLoan = null },
            onConfirm = { amount, note ->
                viewModel.confirmReceived(
                    appContext = context.applicationContext,
                    loan = targetLoan,
                    receivedAmount = amount,
                    note = note
                ) { ok ->
                    if (ok) quickConfirmLoan = null
                }
            }
        )
    }
}

@Composable
private fun EmptyLedgerState(
    hasAnyLoans: Boolean,
    onAddLoan: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(EmeraldVibrant.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = "No Transactions",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (hasAnyLoans) "No matching records" else "No Money Given Yet",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasAnyLoans) {
                    "Try clearing your search or switching the status filter."
                } else {
                    "Record who you gave money to via bKash, Nagad, Cash, or Bank, pick a return duration (like 6 months), and get automatic receipts & due reminders."
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center
            )
            if (!hasAnyLoans) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAddLoan,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Record First Transaction")
                }
            }
        }
    }
}

@Composable
fun ConfirmReceivedDialog(
    loan: LoanRecord,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountText by remember(loan.id) {
        mutableStateOf(
            if (loan.expectedReceiveAmount % 1.0 == 0.0) {
                loan.expectedReceiveAmount.toLong().toString()
            } else {
                loan.expectedReceiveAmount.toString()
            }
        )
    }
    var noteText by remember(loan.id) { mutableStateOf(loan.note) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Confirm Repayment Received",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Confirm you received money back from ${loan.recipientName} (Expected: ${CurrencyUtils.formatTaka(loan.expectedReceiveAmount)}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text("Received Amount (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_received_amount_input")
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Settlement Note (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = amountText.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        errorMsg = "Enter a valid positive amount"
                    } else {
                        onConfirm(parsed, noteText)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldVibrant,
                    contentColor = ObsidianDeep
                ),
                modifier = Modifier.testTag("dialog_confirm_received_btn")
            ) {
                Text("Confirm Received", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun WindowInsets.Companion.safeDrawingCompat(): WindowInsets =
    WindowInsets(0, 0, 0, 0)
