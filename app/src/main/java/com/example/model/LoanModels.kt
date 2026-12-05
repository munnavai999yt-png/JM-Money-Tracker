package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.util.DateUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PaymentMethod(
    val label: String,
    val shortBadge: String,
    val brandColor: Color
) {
    BKASH("bKash", "bKash", Color(0xFFE2136E)),
    NAGAD("Nagad", "Nagad", Color(0xFFF26522)),
    ROCKET("Rocket", "Rocket", Color(0xFF8C3494)),
    UPAY("Upay", "Upay", Color(0xFF0072BC)),
    BANK("Bank Transfer", "Bank", Color(0xFF2563EB)),
    CASH("Cash Handover", "Cash", Color(0xFF0F8B6D)),
    OTHER("Other", "Other", Color(0xFF64748B));

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class LoanStatus {
    ACTIVE,
    RECEIVED;

    companion object {
        fun fromRaw(raw: String): LoanStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class LoanVisualState(val label: String) {
    ACTIVE("Active"),
    DUE_SOON_10D("Due in ≤10d"),
    DUE_SOON_3D("Due in ≤3d"),
    DUE_TODAY("Due Today"),
    OVERDUE("Overdue"),
    RECEIVED("Received")
}

enum class DurationPreset(
    val label: String,
    val months: Int,
    val days: Int
) {
    DAYS_15("15 Days", 0, 15),
    MONTH_1("1 Month", 1, 0),
    MONTH_3("3 Months", 3, 0),
    MONTH_6("6 Months", 6, 0),
    MONTH_12("12 Months", 12, 0),
    CUSTOM("Custom Date", 0, 0)
}

enum class LoanFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
    RECEIVED("Received")
}

@Keep
@IgnoreExtraProperties
data class LoanRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val receiptNumber: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val sentAmount: Double = 0.0,
    val expectedReceiveAmount: Double = 0.0,
    val receivedAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.BKASH.name,
    val transactionRef: String = "",
    val note: String = "",
    val sentAtMillis: Long = 0L,
    val durationMonths: Long = 0L,
    val durationDays: Long = 0L,
    val dueAtMillis: Long = 0L,
    val status: String = LoanStatus.ACTIVE.name,
    val receivedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun methodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun statusEnum(): LoanStatus = LoanStatus.fromRaw(status)

    fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Long =
        DateUtils.daysBetweenTodayAndDue(dueAtMillis, nowMillis)

    fun visualState(nowMillis: Long = System.currentTimeMillis()): LoanVisualState {
        if (statusEnum() == LoanStatus.RECEIVED) return LoanVisualState.RECEIVED
        val days = daysRemaining(nowMillis)
        return when {
            days < 0L -> LoanVisualState.OVERDUE
            days == 0L -> LoanVisualState.DUE_TODAY
            days <= 3L -> LoanVisualState.DUE_SOON_3D
            days <= 10L -> LoanVisualState.DUE_SOON_10D
            else -> LoanVisualState.ACTIVE
        }
    }

    fun countdownText(nowMillis: Long = System.currentTimeMillis()): String {
        if (statusEnum() == LoanStatus.RECEIVED) {
            return if (receivedAtMillis > 0L) {
                "Received ${DateUtils.formatShortDate(receivedAtMillis)}"
            } else {
                "Received"
            }
        }
        val days = daysRemaining(nowMillis)
        return when {
            days < -1L -> "Overdue by ${-days} days"
            days == -1L -> "Overdue by 1 day"
            days == 0L -> "Due Today!"
            days == 1L -> "Due Tomorrow"
            else -> "Due in $days days"
        }
    }

    fun durationLabel(): String {
        return when {
            durationMonths > 0L && durationDays > 0L -> "${durationMonths}m ${durationDays}d"
            durationMonths == 1L -> "1 Month"
            durationMonths > 1L -> "$durationMonths Months"
            durationDays == 1L -> "1 Day"
            durationDays > 1L -> "$durationDays Days"
            else -> "Custom Term"
        }
    }
}
