package com.example.util

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionEntity
import com.example.domain.PassportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SpreadsheetExporter {
    private val fileDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val rowDateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun suggestedFileName(prefix: String, shopCode: String? = null): String {
        val dateStamp = fileDateFormat.format(Date())
        val codeSlug = shopCode
            ?.lowercase(Locale.US)
            ?.replace(Regex("[^a-z0-9]+"), "-")
            ?.trim('-')
            ?.takeIf { it.isNotBlank() }
        return if (codeSlug != null) {
            "zynveta-$prefix-$codeSlug-$dateStamp.csv"
        } else {
            "zynveta-$prefix-$dateStamp.csv"
        }
    }

    fun transactionsToCsv(transactions: List<TransactionEntity>, shopName: String): String {
        return buildString {
            appendLine(row("Shop", shopName))
            appendLine(row("Exported", rowDateTimeFormat.format(Date())))
            appendLine()
            appendLine(
                row(
                    "Date & Time",
                    "Type",
                    "Description",
                    "Customer",
                    "Payment Status",
                    "Total (KES)",
                    "Paid (KES)",
                    "Balance Due (KES)",
                    "Backup Status"
                )
            )
            transactions.forEach { tx ->
                appendLine(
                    rawCsvLine(
                        csvText(rowDateTimeFormat.format(Date(tx.timestampMillis))),
                        csvText(tx.intent.replace('_', ' ')),
                        csvText(tx.summary),
                        csvText(tx.customerName.orEmpty()),
                        csvText(tx.paymentStatus.replace('_', ' ')),
                        tx.totalAmountKes.toString(),
                        tx.amountPaidKes.toString(),
                        tx.balanceDueKes.toString(),
                        csvText(friendlyBackupStatus(tx.syncStatus))
                    )
                )
            }
        }
    }

    fun inventoryToCsv(products: List<ProductEntity>, shopName: String): String {
        return buildString {
            appendLine(row("Shop", shopName))
            appendLine(row("Exported", rowDateTimeFormat.format(Date())))
            appendLine()
            appendLine(
                row(
                    "SKU",
                    "Product Name",
                    "Category",
                    "Unit",
                    "Selling Price (KES)",
                    "Cost Price (KES)",
                    "Quantity In Stock",
                    "Low Stock Alert Level",
                    "Stock Value (KES)",
                    "Status"
                )
            )
            products.forEach { product ->
                val stockValue = (product.unitPriceKes * product.stockQty).toLong()
                appendLine(
                    rawCsvLine(
                        csvText(product.sku),
                        csvText(product.name),
                        csvText(product.category),
                        csvText(product.unit),
                        product.unitPriceKes.toString(),
                        product.costPriceKes.toString(),
                        Formatters.formatQty(product.stockQty),
                        Formatters.formatQty(product.lowStockThreshold),
                        stockValue.toString(),
                        csvText(if (product.isLowStock) "Low Stock" else "Healthy")
                    )
                )
            }
        }
    }

    fun customersToCsv(customers: List<CustomerEntity>, shopName: String): String {
        return buildString {
            appendLine(row("Shop", shopName))
            appendLine(row("Exported", rowDateTimeFormat.format(Date())))
            appendLine()
            appendLine(
                row(
                    "Customer Name",
                    "Phone Number",
                    "Total Credit Issued (KES)",
                    "Total Repaid (KES)",
                    "Balance Due (KES)",
                    "Repayment Rate (%)",
                    "Status",
                    "Last Activity"
                )
            )
            customers.forEach { customer ->
                appendLine(
                    rawCsvLine(
                        csvText(customer.name),
                        csvText(customer.phoneNumber),
                        customer.totalCreditIssuedKes.toString(),
                        customer.totalRepaidKes.toString(),
                        customer.balanceDueKes.toString(),
                        customer.repaymentRatioPercent.toString(),
                        csvText(if (customer.balanceDueKes > 0L) "Owes Balance" else "Settled"),
                        csvText(rowDateTimeFormat.format(Date(customer.lastActivityMillis)))
                    )
                )
            }
        }
    }

    fun passportReportToCsv(
        summary: PassportSummary,
        transactions: List<TransactionEntity>
    ): String {
        return buildString {
            appendLine(row("ZYNVETA BUSINESS REPORT"))
            appendLine(row("Metric", "Value"))
            appendLine(row("Shop Name", summary.shopName))
            appendLine(row("Owner", summary.ownerName))
            appendLine(row("Shop Code", summary.shopCode))
            appendLine(row("Credit Tier", summary.creditTier))
            appendLine(rawCsvLine(csvText("Total Sales (KES)"), summary.totalRevenueKes.toString()))
            appendLine(rawCsvLine(csvText("Cash Collected (KES)"), summary.totalCashCollectedKes.toString()))
            appendLine(rawCsvLine(csvText("Credit Issued (KES)"), summary.totalCreditIssuedKes.toString()))
            appendLine(rawCsvLine(csvText("Credit Repaid (KES)"), summary.totalDeniRepaidKes.toString()))
            appendLine(rawCsvLine(csvText("Outstanding Credit (KES)"), summary.outstandingDeniKes.toString()))
            appendLine(rawCsvLine(csvText("Repayment Rate (%)"), summary.repaymentRatioPercent.toString()))
            appendLine(rawCsvLine(csvText("Total Entries"), summary.totalTransactions.toString()))
            appendLine(rawCsvLine(csvText("Exported"), csvText(rowDateTimeFormat.format(Date()))))
            appendLine()
            appendLine(row("ALL LEDGER ENTRIES"))
            appendLine(
                row(
                    "Date & Time",
                    "Type",
                    "Description",
                    "Customer",
                    "Payment Status",
                    "Total (KES)",
                    "Paid (KES)",
                    "Balance Due (KES)",
                    "Backup Status"
                )
            )
            transactions.forEach { tx ->
                appendLine(
                    rawCsvLine(
                        csvText(rowDateTimeFormat.format(Date(tx.timestampMillis))),
                        csvText(tx.intent.replace('_', ' ')),
                        csvText(tx.summary),
                        csvText(tx.customerName.orEmpty()),
                        csvText(tx.paymentStatus.replace('_', ' ')),
                        tx.totalAmountKes.toString(),
                        tx.amountPaidKes.toString(),
                        tx.balanceDueKes.toString(),
                        csvText(friendlyBackupStatus(tx.syncStatus))
                    )
                )
            }
        }
    }

    suspend fun writeCsvToUri(
        context: Context,
        uri: Uri,
        csvContent: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Could not open selected file location.")
            stream.use { out ->
                // UTF-8 BOM ensures Excel opens accented/Swahili text cleanly
                out.write("\uFEFF".toByteArray(Charsets.UTF_8))
                out.write(csvContent.toByteArray(Charsets.UTF_8))
                out.flush()
            }
        }
    }

    private fun friendlyBackupStatus(raw: String): String = when (raw.uppercase(Locale.US)) {
        "PENDING" -> "On device"
        "SYNCED", "ANCHORED" -> "Backed up"
        else -> raw
    }

    private fun row(vararg values: String): String =
        values.joinToString(",") { csvText(it) }

    private fun rawCsvLine(vararg cells: String): String = cells.joinToString(",")

    /**
     * RFC 4180 CSV cell escaping with formula-injection protection for text fields.
     */
    private fun csvText(value: String): String {
        val neutralized = if (
            value.isNotEmpty() &&
            value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')
        ) {
            "'$value"
        } else {
            value
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return if (
            escaped.contains(',') ||
            escaped.contains('"') ||
            escaped.contains('\n') ||
            escaped.contains('\r')
        ) {
            "\"$escaped\""
        } else {
            escaped
        }
    }
}

@Composable
fun rememberCsvDownloader(
    onFeedback: (String) -> Unit
): (suggestedFileName: String, csvBuilder: () -> String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCsvBuilder by remember { mutableStateOf<(() -> String)?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val builder = pendingCsvBuilder
        pendingCsvBuilder = null
        if (uri == null || builder == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = builder()
            SpreadsheetExporter.writeCsvToUri(context, uri, content)
                .onSuccess { onFeedback("Spreadsheet saved successfully.") }
                .onFailure { err ->
                    onFeedback(err.localizedMessage ?: "Could not save spreadsheet.")
                }
        }
    }

    return { suggestedFileName, csvBuilder ->
        pendingCsvBuilder = csvBuilder
        runCatching {
            launcher.launch(suggestedFileName)
        }.onFailure {
            pendingCsvBuilder = null
            onFeedback("No file picker available to save spreadsheet.")
        }
    }
}
