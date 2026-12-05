package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LoanRecord
import com.example.model.LoanStatus
import com.example.model.LoanVisualState
import com.example.receipt.ReceiptShareHelper
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.StatusCountdownPill
import com.example.ui.theme.CrimsonOverdue
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldLight
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.viewmodel.LedgerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    loan: LoanRecord,
    viewModel: LedgerViewModel,
    onEdit: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val cardScale = remember { Animatable(0.95f) }
    LaunchedEffect(loan.id) {
        cardScale.animateTo(
            1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text("Official Receipt", style = MaterialTheme.typography.titleLarge)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (loan.statusEnum() == LoanStatus.ACTIVE) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_receipt_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Transaction")
                        }
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_receipt_button")
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete Transaction",
                            tint = CrimsonOverdue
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
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Official JM Studio Receipt Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(cardScale.value)
                        .testTag("official_receipt_card")
                ) {
                    Column {
                        // Dark Obsidian Emerald Voucher Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF071812), ObsidianDeep)
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_launcher_crest),
                                        contentDescription = "JM Studio Seal",
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, RoyalGold, RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "JM STUDIO • VOUCHER",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = RoyalGoldLight,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = loan.receiptNumber,
                                            style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                                        )
                                    }
                                }

                                StatusCountdownPill(loan = loan)
                            }
                        }

                        // Amounts Showcase
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "SENT AMOUNT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = CurrencyUtils.formatTaka(loan.sentAmount),
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (loan.statusEnum() == LoanStatus.RECEIVED) "RECEIVED" else "TO RECEIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val rightAmount = if (loan.statusEnum() == LoanStatus.RECEIVED) {
                                    loan.receivedAmount
                                } else {
                                    loan.expectedReceiveAmount
                                }
                                Text(
                                    text = CurrencyUtils.formatTaka(rightAmount),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        PerforatedDivider()

                        // Detail Lines
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReceiptInfoRow(label = "Recipient Name", value = loan.recipientName)
                            ReceiptInfoRow(label = "Phone Number", value = loan.recipientPhone)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Payment Channel",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                PaymentMethodBadge(method = loan.methodEnum())
                            }
                            if (loan.transactionRef.isNotBlank()) {
                                ReceiptInfoRow(label = "Transaction ID", value = loan.transactionRef)
                            }
                            ReceiptInfoRow(
                                label = "Sent Date & Time",
                                value = DateUtils.formatDateTime(loan.sentAtMillis)
                            )
                            ReceiptInfoRow(
                                label = "Selected Term",
                                value = loan.durationLabel()
                            )
                            ReceiptInfoRow(
                                label = "Return Due Date",
                                value = DateUtils.formatDate(loan.dueAtMillis),
                                highlightColor = when (loan.visualState()) {
                                    LoanVisualState.OVERDUE -> CrimsonOverdue
                                    LoanVisualState.DUE_TODAY, LoanVisualState.DUE_SOON_3D -> RoyalGold
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            if (loan.statusEnum() == LoanStatus.RECEIVED) {
                                ReceiptInfoRow(
                                    label = "Confirmed On",
                                    value = DateUtils.formatDateTime(loan.receivedAtMillis),
                                    highlightColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (loan.note.isNotBlank()) {
                                ReceiptInfoRow(label = "Note", value = loan.note)
                            }
                        }

                        PerforatedDivider()

                        // Notification Milestones Summary on Receipt
                        if (loan.statusEnum() == LoanStatus.ACTIVE) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "AUTOMATED PHONE REMINDERS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "• 10 days before: ${DateUtils.formatDate(DateUtils.reminderTriggerMillis(loan.dueAtMillis, 10))}\n" +
                                        "• 3 days before: ${DateUtils.formatDate(DateUtils.reminderTriggerMillis(loan.dueAtMillis, 3))}\n" +
                                        "• On due date: ${DateUtils.formatDate(loan.dueAtMillis)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            PerforatedDivider()
                        }

                        // JM Studio Verified Footer
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Official Receipt • ${stringResource(id = R.string.jm_studio_name)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${stringResource(id = R.string.jm_studio_email)} • WhatsApp ${stringResource(id = R.string.jm_studio_whatsapp)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Quick Contact Borrower Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:${loan.recipientPhone}")
                            }
                            runCatching { context.startActivity(dialIntent) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Call", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call")
                    }

                    OutlinedButton(
                        onClick = {
                            val cleanDigits = loan.recipientPhone.filter { it.isDigit() }
                            val waNumber = if (cleanDigits.startsWith("0")) "88$cleanDigits" else cleanDigits
                            val waIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://wa.me/$waNumber")
                            )
                            runCatching { context.startActivity(waIntent) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp")
                    }
                }

                // Share Receipt Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { ReceiptShareHelper.shareReceiptImage(context, loan) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("share_receipt_image_btn")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Share Receipt Image", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Image")
                    }

                    OutlinedButton(
                        onClick = { ReceiptShareHelper.shareReceiptText(context, loan) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("share_receipt_text_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share Receipt Text", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Text")
                    }
                }

                // Primary Settlement CTA
                if (loan.statusEnum() == LoanStatus.ACTIVE) {
                    Button(
                        onClick = { showConfirmDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldVibrant,
                            contentColor = ObsidianDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("receipt_mark_received_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Mark Received")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirm Repayment Received",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { viewModel.reopenLoan(context.applicationContext, loan) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("receipt_reopen_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reopen")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reopen as Active Loan")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showConfirmDialog) {
        ConfirmReceivedDialog(
            loan = loan,
            onDismiss = { showConfirmDialog = false },
            onConfirm = { amount, note ->
                viewModel.confirmReceived(
                    appContext = context.applicationContext,
                    loan = loan,
                    receivedAmount = amount,
                    note = note
                ) { ok ->
                    if (ok) showConfirmDialog = false
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Receipt?") },
            text = {
                Text("This permanently deletes receipt ${loan.receiptNumber} for ${loan.recipientName} and cancels its reminders.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteLoan(context.applicationContext, loan.id) {
                            showDeleteDialog = false
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonOverdue,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReceiptInfoRow(
    label: String,
    value: String,
    highlightColor: Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            ),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun PerforatedDivider() {
    val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            drawLine(
                color = lineColor,
                start = Offset(24.dp.toPx(), cy),
                end = Offset(size.width - 24.dp.toPx(), cy),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )
            drawCircle(color = bgColor, radius = 11.dp.toPx(), center = Offset(0f, cy))
            drawCircle(color = bgColor, radius = 11.dp.toPx(), center = Offset(size.width, cy))
        }
    }
}
