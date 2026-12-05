package com.example.receipt

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.model.LoanRecord
import com.example.model.LoanStatus
import com.example.model.LoanVisualState
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import java.io.File
import java.io.FileOutputStream

object ReceiptShareHelper {

    fun shareReceiptText(context: Context, loan: LoanRecord) {
        val stateLabel = loan.visualState().label.uppercase()
        val text = buildString {
            appendLine("══════════════════════════")
            appendLine("   JM STUDIO • OFFICIAL RECEIPT")
            appendLine("══════════════════════════")
            appendLine("Receipt No : ${loan.receiptNumber}")
            appendLine("Status     : $stateLabel")
            appendLine("──────────────────────────")
            appendLine("Recipient  : ${loan.recipientName}")
            appendLine("Phone      : ${loan.recipientPhone}")
            appendLine("Method     : ${loan.methodEnum().label}")
            if (loan.transactionRef.isNotBlank()) {
                appendLine("TrxID/Ref  : ${loan.transactionRef}")
            }
            appendLine("──────────────────────────")
            appendLine("Sent Amount    : ${CurrencyUtils.formatTaka(loan.sentAmount)}")
            appendLine("Expected Return: ${CurrencyUtils.formatTaka(loan.expectedReceiveAmount)}")
            if (loan.statusEnum() == LoanStatus.RECEIVED) {
                appendLine("Received Amount: ${CurrencyUtils.formatTaka(loan.receivedAmount)}")
                appendLine("Received Date  : ${DateUtils.formatDateTime(loan.receivedAtMillis)}")
            }
            appendLine("Sent Date/Time : ${DateUtils.formatDateTime(loan.sentAtMillis)}")
            appendLine("Return Due Date: ${DateUtils.formatDate(loan.dueAtMillis)} (${loan.durationLabel()})")
            if (loan.note.isNotBlank()) {
                appendLine("Note           : ${loan.note}")
            }
            appendLine("──────────────────────────")
            appendLine("Powered by JM Studio")
            appendLine("Email: jmstudio.tkg@gmail.com")
            appendLine("WhatsApp: 01338559236")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "JM Studio Receipt ${loan.receiptNumber}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Receipt Text"))
    }

    fun shareReceiptImage(context: Context, loan: LoanRecord) {
        val bitmap = renderReceiptBitmap(loan)
        val cacheDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(cacheDir, "receipt_${loan.receiptNumber.replace("[^a-zA-Z0-9_-]".toRegex(), "_")}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "JM Studio Receipt ${loan.receiptNumber}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Official Receipt"))
    }

    private fun renderReceiptBitmap(loan: LoanRecord): Bitmap {
        val width = 1080
        val height = 1620
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep obsidian outer backdrop
        canvas.drawColor(Color.parseColor("#0B1117"))

        // Receipt paper card
        val cardRect = RectF(64f, 72f, width - 64f, height - 72f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
        }
        canvas.drawRoundRect(cardRect, 42f, 42f, cardPaint)

        // Header dark emerald banner inside card
        val headerRect = RectF(64f, 72f, width - 64f, 340f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#071812")
        }
        canvas.drawRoundRect(headerRect, 42f, 42f, headerPaint)
        canvas.drawRect(64f, 290f, width - 64f, 340f, headerPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D49B35")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 30f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        canvas.drawText("JM STUDIO • OFFICIAL RECEIPT", 116f, 152f, goldPaint)
        canvas.drawText("JM Ledger Voucher", 116f, 224f, titlePaint)
        canvas.drawText("NO: ${loan.receiptNumber}", 116f, 286f, subHeaderPaint)

        // Status Pill Badge
        val visualState = loan.visualState()
        val badgeBgColor = when (visualState) {
            LoanVisualState.RECEIVED -> Color.parseColor("#DCFCE7")
            LoanVisualState.OVERDUE -> Color.parseColor("#FEE2E2")
            LoanVisualState.DUE_TODAY, LoanVisualState.DUE_SOON_3D -> Color.parseColor("#FEF3C7")
            else -> Color.parseColor("#E0F2FE")
        }
        val badgeTextColor = when (visualState) {
            LoanVisualState.RECEIVED -> Color.parseColor("#166534")
            LoanVisualState.OVERDUE -> Color.parseColor("#991B1B")
            LoanVisualState.DUE_TODAY, LoanVisualState.DUE_SOON_3D -> Color.parseColor("#92400E")
            else -> Color.parseColor("#075985")
        }
        val badgeRect = RectF(116f, 388f, 440f, 458f)
        canvas.drawRoundRect(
            badgeRect,
            35f,
            35f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBgColor }
        )
        canvas.drawText(
            visualState.label.uppercase(),
            148f,
            434f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badgeTextColor
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )

        // Amount Hero Section
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bigAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1117")
            textSize = 68f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
        }

        canvas.drawText("SENT AMOUNT", 116f, 530f, labelPaint)
        canvas.drawText(CurrencyUtils.formatTaka(loan.sentAmount), 116f, 608f, bigAmountPaint)

        canvas.drawText("EXPECTED RECEIVE", 580f, 530f, labelPaint)
        canvas.drawText(
            CurrencyUtils.formatTaka(loan.expectedReceiveAmount),
            580f,
            600f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F8B6D")
                textSize = 52f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )

        canvas.drawLine(116f, 656f, width - 116f, 656f, dashPaint)

        // Detail Rows
        var y = 730f
        fun drawRow(label: String, value: String) {
            canvas.drawText(label, 116f, y, labelPaint)
            canvas.drawText(value.take(36), 440f, y, valuePaint)
            y += 76f
        }

        drawRow("Recipient", loan.recipientName)
        drawRow("Phone", loan.recipientPhone)
        drawRow("Method", loan.methodEnum().label)
        if (loan.transactionRef.isNotBlank()) {
            drawRow("TrxID / Ref", loan.transactionRef)
        }
        drawRow("Sent Date", DateUtils.formatDateTime(loan.sentAtMillis))
        drawRow("Term", loan.durationLabel())
        drawRow("Return Due", DateUtils.formatDate(loan.dueAtMillis))
        if (loan.statusEnum() == LoanStatus.RECEIVED) {
            drawRow("Received", CurrencyUtils.formatTaka(loan.receivedAmount))
            drawRow("Settled On", DateUtils.formatDateTime(loan.receivedAtMillis))
        }
        if (loan.note.isNotBlank()) {
            drawRow("Note", loan.note)
        }

        // Bottom perforated line & JM Studio Footer
        canvas.drawLine(116f, height - 240f, width - 116f, height - 240f, dashPaint)
        canvas.drawText(
            "Verified Digital Voucher • JM Studio",
            116f,
            height - 176f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#071812")
                textSize = 30f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )
        canvas.drawText(
            "Email: jmstudio.tkg@gmail.com  |  WhatsApp: 01338559236",
            116f,
            height - 126f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 26f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
        )

        return bitmap
    }
}
