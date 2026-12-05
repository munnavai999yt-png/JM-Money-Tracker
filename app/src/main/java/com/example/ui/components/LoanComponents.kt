package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LoanRecord
import com.example.model.LoanStatus
import com.example.model.LoanVisualState
import com.example.model.PaymentMethod
import com.example.ui.theme.CrimsonOverdue
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldLight
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.viewmodel.PortfolioSummary

@Composable
fun PortfolioHeroCard(
    summary: PortfolioSummary,
    modifier: Modifier = Modifier
) {
    val animatedSent by animateFloatAsState(
        targetValue = summary.totalActiveSent.toFloat(),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "anim_sent"
    )
    val animatedReturn by animateFloatAsState(
        targetValue = summary.totalExpectedReturn.toFloat(),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "anim_return"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A1822),
                        Color(0xFF0B2922),
                        Color(0xFF0D1E26)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        RoyalGold.copy(alpha = 0.55f),
                        EmeraldVibrant.copy(alpha = 0.35f),
                        Color(0xFF1E3240)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVE LENT OUT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                )
                Surface(
                    color = EmeraldVibrant.copy(alpha = 0.16f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "${summary.activeCount} Active",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFA7F3D0)),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = CurrencyUtils.formatTaka(animatedSent.toDouble()),
                style = MaterialTheme.typography.displayLarge.copy(color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroStatBlock(
                    label = "Expected Return",
                    value = CurrencyUtils.formatTaka(animatedReturn.toDouble()),
                    accentColor = Color(0xFFA7F3D0),
                    modifier = Modifier.weight(1f)
                )
                HeroStatBlock(
                    label = "Received Total",
                    value = CurrencyUtils.formatTaka(summary.totalCollected),
                    accentColor = RoyalGoldLight,
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.overdueCount > 0 || summary.dueSoonCount > 0 || summary.receivedCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (summary.overdueCount > 0) {
                        MiniAlertPill(
                            text = "${summary.overdueCount} Overdue",
                            bg = CrimsonOverdue.copy(alpha = 0.22f),
                            fg = Color(0xFFFCA5A5)
                        )
                    }
                    if (summary.dueSoonCount > 0) {
                        MiniAlertPill(
                            text = "${summary.dueSoonCount} Due ≤10d",
                            bg = RoyalGold.copy(alpha = 0.22f),
                            fg = RoyalGoldLight
                        )
                    }
                    if (summary.receivedCount > 0) {
                        MiniAlertPill(
                            text = "${summary.receivedCount} Settled",
                            bg = EmeraldVibrant.copy(alpha = 0.18f),
                            fg = Color(0xFFA7F3D0)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatBlock(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = accentColor,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniAlertPill(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = CircleShape) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(color = fg, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun PaymentMethodBadge(
    method: PaymentMethod,
    modifier: Modifier = Modifier
) {
    Surface(
        color = method.brandColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, method.brandColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = method.shortBadge,
            style = MaterialTheme.typography.labelSmall.copy(
                color = method.brandColor,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatusCountdownPill(
    loan: LoanRecord,
    modifier: Modifier = Modifier
) {
    val visualState = loan.visualState()
    val pulseTransition = rememberInfiniteTransition(label = "overdue_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val (bg, fg, icon) = when (visualState) {
        LoanVisualState.RECEIVED -> Triple(
            EmeraldPrimary.copy(alpha = 0.14f),
            EmeraldPrimary,
            Icons.Rounded.CheckCircle
        )
        LoanVisualState.OVERDUE -> Triple(
            CrimsonOverdue.copy(alpha = 0.15f),
            CrimsonOverdue,
            Icons.Rounded.WarningAmber
        )
        LoanVisualState.DUE_TODAY, LoanVisualState.DUE_SOON_3D -> Triple(
            RoyalGold.copy(alpha = 0.18f),
            Color(0xFFB45309),
            Icons.Rounded.Schedule
        )
        LoanVisualState.DUE_SOON_10D -> Triple(
            RoyalGold.copy(alpha = 0.13f),
            RoyalGold,
            Icons.Rounded.Schedule
        )
        LoanVisualState.ACTIVE -> Triple(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.Schedule
        )
    }

    val shouldPulse = visualState == LoanVisualState.OVERDUE || visualState == LoanVisualState.DUE_TODAY

    Surface(
        color = bg,
        shape = CircleShape,
        modifier = modifier.graphicsLayer { alpha = if (shouldPulse) pulseAlpha else 1f }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = visualState.label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = loan.countdownText(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = fg,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun LoanTransactionCard(
    loan: LoanRecord,
    onOpenReceipt: () -> Unit,
    onQuickConfirmReceived: () -> Unit,
    modifier: Modifier = Modifier
) {
    val method = loan.methodEnum()
    val visualState = loan.visualState()
    val isOverdue = visualState == LoanVisualState.OVERDUE

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenReceipt)
            .testTag("loan_card_${loan.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isOverdue) 1.4.dp else 1.dp,
            color = if (isOverdue) CrimsonOverdue.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Monogram Avatar
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(method.brandColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = loan.recipientName.trim().take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = method.brandColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = loan.recipientName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        PaymentMethodBadge(method = method)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${loan.recipientPhone} • ${loan.receiptNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount & Dates Grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sent",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = CurrencyUtils.formatTaka(loan.sentAmount),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = DateUtils.formatShortDate(loan.sentAtMillis),
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (loan.statusEnum() == LoanStatus.RECEIVED) "Received" else "Expected Return",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    val returnAmt = if (loan.statusEnum() == LoanStatus.RECEIVED) loan.receivedAmount else loan.expectedReceiveAmount
                    Text(
                        text = CurrencyUtils.formatTaka(returnAmt),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Due ${DateUtils.formatDate(loan.dueAtMillis)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusCountdownPill(loan = loan)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenReceipt,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("receipt_btn_${loan.id}"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = "View Receipt",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Receipt", style = MaterialTheme.typography.labelLarge)
                    }

                    if (loan.statusEnum() == LoanStatus.ACTIVE) {
                        FilledTonalButton(
                            onClick = onQuickConfirmReceived,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("confirm_received_btn_${loan.id}"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = EmeraldVibrant.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Confirm Received",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Received", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
