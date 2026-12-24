package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.domain.HashChainEngine
import com.example.domain.PassportSummary
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val kesFormat = NumberFormat.getIntegerInstance(Locale.US)
    private val dateTimeFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
    private val dateOnlyFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

    fun formatKes(amount: Long): String = "KES ${kesFormat.format(amount)}"

    fun formatShortDateTime(timestampMillis: Long): String =
        dateTimeFormat.format(Date(timestampMillis))

    fun formatDate(timestampMillis: Long): String =
        dateOnlyFormat.format(Date(timestampMillis))

    fun formatQty(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.1f", value)
    }
}

object ReminderIntentHelper {
    fun sendSmsReminder(
        context: Context,
        phoneNumber: String,
        customerName: String,
        balanceDueKes: Long,
        shopName: String
    ) {
        val message = "Jambo $customerName, friendly reminder from $shopName: your deni balance is ${Formatters.formatKes(balanceDueKes)}. Asante sana!"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
            putExtra("sms_body", message)
        }
        launchSafely(context, intent, "No SMS app found on this device.")
    }

    fun sendWhatsAppReminder(
        context: Context,
        phoneNumber: String,
        customerName: String,
        balanceDueKes: Long,
        shopName: String
    ) {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        val message = "Jambo $customerName, friendly reminder from $shopName: your deni balance is ${Formatters.formatKes(balanceDueKes)}. Asante sana!"
        val url = "https://wa.me/$digitsOnly?text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        launchSafely(context, intent, "Could not open WhatsApp.")
    }

    fun sharePassportCode(context: Context, summary: PassportSummary) {
        val text = buildString {
            appendLine("ZYNVETA VERIFIED CREDIT PASSPORT")
            appendLine("Shop: ${summary.shopName} (${summary.shopCode})")
            appendLine("Total Verified Revenue: ${Formatters.formatKes(summary.totalRevenueKes)}")
            appendLine("Cash Collected: ${Formatters.formatKes(summary.totalCashCollectedKes)}")
            appendLine("Deni Repayment Ratio: ${summary.repaymentRatioPercent}%")
            appendLine("Outstanding Deni: ${Formatters.formatKes(summary.outstandingDeniKes)}")
            appendLine("Transactions Logged: ${summary.totalTransactions} (${summary.anchoredCount} anchored)")
            appendLine("Merkle Root: ${HashChainEngine.shortHash(summary.latestMerkleRoot, 10, 8)}")
            if (!summary.latestTxHash.isNullOrBlank()) {
                appendLine("Audit Ref: ${summary.latestTxHash}")
            }
            append("Verify at: /api/v1/public/verify-credit/${summary.shopCode}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Zynveta Credit Passport - ${summary.shopCode}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Credit Passport"))
    }

    fun sharePassportPdf(context: Context, pdfFile: File, summary: PassportSummary) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "Zynveta Credit Passport - ${summary.shopCode}")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchSafely(context, Intent.createChooser(intent, "Share Credit Passport PDF"), "Could not share PDF.")
    }

    private fun launchSafely(context: Context, intent: Intent, fallbackMsg: String) {
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
        }
    }
}

object PassportPdfExporter {
    fun generatePdf(context: Context, summary: PassportSummary): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.parseColor("#0D3B2E") }
        canvas.drawRect(0f, 0f, 595f, 150f, headerPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val goldPaint = Paint().apply {
            color = Color.parseColor("#F4B942")
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#D7F0E6")
            textSize = 13f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#53635D")
            textSize = 11f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#13201B")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val monoPaint = Paint().apply {
            color = Color.parseColor("#0D3B2E")
            textSize = 10f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E3DDD0")
            strokeWidth = 1f
        }

        canvas.drawText("ZYNVETA CREDIT PASSPORT", 40f, 52f, goldPaint)
        canvas.drawText(summary.shopName, 40f, 88f, titlePaint)
        canvas.drawText("Owner: ${summary.ownerName}  •  Code: ${summary.shopCode}", 40f, 114f, subPaint)
        canvas.drawText("Generated: ${Formatters.formatDate(System.currentTimeMillis())}", 40f, 134f, subPaint)

        var y = 195f
        val rows = listOf(
            "Credit Readiness Tier" to summary.creditTier,
            "Total Recorded Revenue" to Formatters.formatKes(summary.totalRevenueKes),
            "Cash Collected" to Formatters.formatKes(summary.totalCashCollectedKes),
            "Total Credit (Deni) Issued" to Formatters.formatKes(summary.totalCreditIssuedKes),
            "Deni Repaid" to Formatters.formatKes(summary.totalDeniRepaidKes),
            "Outstanding Deni" to Formatters.formatKes(summary.outstandingDeniKes),
            "Deni Repayment Ratio" to "${summary.repaymentRatioPercent}%",
            "Ledger Entries" to "${summary.totalTransactions} total (${summary.anchoredCount} anchored, ${summary.pendingCount} local)"
        )

        rows.forEach { (label, value) ->
            canvas.drawText(label, 40f, y, labelPaint)
            canvas.drawText(value, 280f, y, valuePaint)
            canvas.drawLine(40f, y + 14f, 555f, y + 14f, linePaint)
            y += 44f
        }

        y += 20f
        canvas.drawText("CRYPTOGRAPHIC INTEGRITY PROOF", 40f, y, goldPaint)
        y += 24f
        canvas.drawText("SHA-256 Merkle Root:", 40f, y, labelPaint)
        y += 18f
        canvas.drawText(summary.latestMerkleRoot, 40f, y, monoPaint)
        y += 28f
        canvas.drawText("Latest Anchor Reference:", 40f, y, labelPaint)
        y += 18f
        canvas.drawText(summary.latestTxHash ?: "Pending backend relayer anchoring", 40f, y, monoPaint)

        pdfDocument.finishPage(page)

        val outDir = File(context.cacheDir, "passports").apply { mkdirs() }
        val outFile = File(outDir, "zynveta-passport-${summary.shopCode}.pdf")
        FileOutputStream(outFile).use { stream ->
            pdfDocument.writeTo(stream)
        }
        pdfDocument.close()
        return outFile
    }
}
