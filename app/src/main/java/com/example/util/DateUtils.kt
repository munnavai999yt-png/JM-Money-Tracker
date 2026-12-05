package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object DateUtils {
    private val dateFormatter
        get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private val shortDateFormatter
        get() = SimpleDateFormat("dd MMM", Locale.getDefault())

    private val timeFormatter
        get() = SimpleDateFormat("hh:mm a", Locale.getDefault())

    private val dateTimeFormatter
        get() = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())

    fun calculateDueDateMillis(sentAtMillis: Long, months: Int, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = sentAtMillis
            if (months != 0) add(Calendar.MONTH, months)
            if (days != 0) add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun startOfDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun daysBetweenTodayAndDue(dueAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        if (dueAtMillis <= 0L) return 0L
        val dueStart = startOfDayMillis(dueAtMillis)
        val todayStart = startOfDayMillis(nowMillis)
        val diffMillis = dueStart - todayStart
        return (diffMillis.toDouble() / 86_400_000.0).roundToLong()
    }

    fun reminderTriggerMillis(dueAtMillis: Long, daysBefore: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dueAtMillis
            add(Calendar.DAY_OF_YEAR, -daysBefore)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun combineDateAndTime(dateMillis: Long, hourOfDay: Int, minute: Int): Long {
        val dateCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        dateCal.set(Calendar.HOUR_OF_DAY, hourOfDay)
        dateCal.set(Calendar.MINUTE, minute)
        dateCal.set(Calendar.SECOND, 0)
        dateCal.set(Calendar.MILLISECOND, 0)
        return dateCal.timeInMillis
    }

    fun formatDate(millis: Long): String =
        if (millis <= 0L) "—" else dateFormatter.format(Date(millis))

    fun formatShortDate(millis: Long): String =
        if (millis <= 0L) "—" else shortDateFormatter.format(Date(millis))

    fun formatTime(millis: Long): String =
        if (millis <= 0L) "—" else timeFormatter.format(Date(millis))

    fun formatDateTime(millis: Long): String =
        if (millis <= 0L) "—" else dateTimeFormatter.format(Date(millis))
}
