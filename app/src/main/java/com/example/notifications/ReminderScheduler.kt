package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.model.LoanRecord
import com.example.model.LoanStatus
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlin.math.abs

object ReminderScheduler {
    private val REMINDER_OFFSETS_DAYS = listOf(10, 3, 0)

    fun syncAllReminders(context: Context, loans: List<LoanRecord>) {
        val appContext = context.applicationContext
        ReminderReceiver.ensureChannel(appContext)
        val now = System.currentTimeMillis()
        for (loan in loans) {
            if (loan.id.isBlank()) continue
            if (loan.statusEnum() == LoanStatus.RECEIVED) {
                cancelLoanReminders(appContext, loan.id)
            } else {
                scheduleLoanReminders(appContext, loan, now)
            }
        }
    }

    fun scheduleLoanReminders(
        context: Context,
        loan: LoanRecord,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (loan.id.isBlank() || loan.statusEnum() == LoanStatus.RECEIVED) return
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val amountText = CurrencyUtils.formatTaka(loan.expectedReceiveAmount)
        val dueDateText = DateUtils.formatDate(loan.dueAtMillis)
        val methodLabel = loan.methodEnum().label

        for (daysBefore in REMINDER_OFFSETS_DAYS) {
            val triggerAt = DateUtils.reminderTriggerMillis(loan.dueAtMillis, daysBefore)
            val requestCode = buildRequestCode(loan.id, daysBefore)

            val (title, body) = when (daysBefore) {
                10 -> "10 Days Left • ${loan.recipientName}" to
                    "Expected to receive $amountText from ${loan.recipientName} ($methodLabel) on $dueDateText."
                3 -> "3 Days Left • ${loan.recipientName}" to
                    "Reminder: $amountText from ${loan.recipientName} is due in 3 days ($dueDateText)."
                else -> "Due Today • ${loan.recipientName}" to
                    "Today ($dueDateText) is the due date to receive $amountText from ${loan.recipientName}. Tap to confirm receipt."
            }

            val intent = Intent(appContext, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_LOAN_ID, loan.id)
                putExtra(ReminderReceiver.EXTRA_TITLE, title)
                putExtra(ReminderReceiver.EXTRA_BODY, body)
                putExtra(ReminderReceiver.EXTRA_NOTIF_ID, requestCode)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (triggerAt > nowMillis) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.cancel(pendingIntent)
            }
        }
    }

    fun cancelLoanReminders(context: Context, loanId: String) {
        if (loanId.isBlank()) return
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (daysBefore in REMINDER_OFFSETS_DAYS) {
            val requestCode = buildRequestCode(loanId, daysBefore)
            val intent = Intent(appContext, ReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun sendTestNotification(context: Context, sampleLoan: LoanRecord? = null) {
        val title = if (sampleLoan != null) {
            "Due Alert • ${sampleLoan.recipientName}"
        } else {
            "JM Ledger • Reminder Active"
        }
        val body = if (sampleLoan != null) {
            "Reminder active for ${CurrencyUtils.formatTaka(sampleLoan.expectedReceiveAmount)} due on ${DateUtils.formatDate(sampleLoan.dueAtMillis)} (10d, 3d & due-date alerts armed)."
        } else {
            "Phone alerts are active for 10 days before, 3 days before, and due dates. Powered by JM Studio."
        }
        ReminderReceiver.showReminderNotification(
            context = context.applicationContext,
            loanId = sampleLoan?.id.orEmpty(),
            title = title,
            body = body,
            notifId = 9001
        )
    }

    private fun buildRequestCode(loanId: String, daysBefore: Int): Int {
        val base = abs(loanId.hashCode() % 100_000_000)
        return base * 100 + daysBefore
    }
}
