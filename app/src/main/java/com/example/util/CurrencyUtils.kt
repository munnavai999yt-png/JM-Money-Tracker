package com.example.util

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

object CurrencyUtils {
    fun formatTaka(amount: Double): String {
        val isWhole = amount % 1.0 == 0.0
        val formatter = NumberFormat.getNumberInstance(
            Locale.Builder().setLanguage("en").setRegion("BD").build()
        ).apply {
            minimumFractionDigits = if (isWhole) 0 else 2
            maximumFractionDigits = 2
        }
        return "৳${formatter.format(amount)}"
    }

    fun generateReceiptNumber(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val suffix = UUID.randomUUID().toString()
            .replace("-", "")
            .take(6)
            .uppercase(Locale.ROOT)
        return "JM-$year-$suffix"
    }
}
