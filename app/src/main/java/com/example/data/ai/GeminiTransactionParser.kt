package com.example.data.ai

import android.util.Log
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedTransaction
import com.example.domain.PaymentStatus
import com.example.domain.TransactionIntent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTxParser"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Parses Kenyan English, Swahili, and Sheng retail speech transcripts into
 * strict structured accounting JSON via Firebase AI Logic (no API key needed).
 */
class GeminiTransactionParser {

    private val transactionSchema = Schema.obj(
        properties = mapOf(
            "intent" to Schema.enumeration(
                values = listOf("SALE", "RESTOCK", "CREDIT_PAYMENT", "EXPENSE"),
                description = "Accounting transaction type"
            ),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Matched inventory item name or clear item description"),
                        "quantity" to Schema.double(description = "Numeric quantity, e.g., 2.0"),
                        "unit" to Schema.string(description = "Unit such as bag, packet, tin, sheet, bottle, trip"),
                        "unitPriceKes" to Schema.integer(description = "Unit price in KES integer"),
                        "lineTotalKes" to Schema.integer(description = "Line subtotal in KES integer")
                    )
                ),
                description = "List of items involved in the transaction"
            ),
            "paymentStatus" to Schema.enumeration(
                values = listOf("PAID", "CREDIT", "PARTIAL"),
                description = "PAID if full amount settled, CREDIT if all on deni/credit, PARTIAL if partially paid"
            ),
            "totalAmountKes" to Schema.integer(description = "Total transaction value in Kenyan Shillings"),
            "amountPaidKes" to Schema.integer(description = "Amount paid right now in Kenyan Shillings"),
            "balanceDueKes" to Schema.integer(description = "Remaining deni/credit balance in Kenyan Shillings"),
            "customerName" to Schema.string(
                description = "Customer name if mentioned, otherwise null",
                nullable = true
            ),
            "notes" to Schema.string(description = "Short human-readable summary of the transaction"),
            "clarificationNeeded" to Schema.string(
                description = "Short question in English/Swahili if an amount, customer, or item is ambiguous; null otherwise",
                nullable = true
            )
        ),
        optionalProperties = listOf("customerName", "clarificationNeeded")
    )

    private val systemPrompt = content {
        text(
            """
            You are Zynveta, an expert Kenyan retail bookkeeping parser for small dukas, hardware shops, and grocery stores.
            Understand English, Swahili, and Sheng code-switching seamlessly:
            - "deni" / "kwa mkopo" / "on credit" / "kwa deni" -> paymentStatus CREDIT or PARTIAL.
            - "amelipa half" / "amelipa nusu" -> amountPaidKes = totalAmountKes / 2, balanceDueKes = remainder, paymentStatus = PARTIAL.
            - "mifuko" = bags, "nusu" = half, "mia" = 100, "elfu" = 1000, "rwabe" = 200, "so" = 100, "chapa" = money, "boda" = delivery expense.
            - Match item names closely against the shop's inventory catalog provided in the prompt and use catalog unitPriceKes when the speaker does not state a price.
            - Always ensure totalAmountKes = amountPaidKes + balanceDueKes for SALE transactions.
            - For CREDIT_PAYMENT (repayment of existing deni), set paymentStatus = PAID, balanceDueKes = 0, amountPaidKes = totalAmountKes.
            - If the speaker mentions no customer for a CREDIT or PARTIAL sale, set clarificationNeeded to ask which customer owes the balance.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = transactionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): Pair<T, String> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
            return result to "Gemini AI"
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        return fallbackResult to "Gemini Flash-Lite"
    }

    suspend fun parseTranscript(
        transcript: String,
        inventory: List<ProductEntity>,
        customers: List<CustomerEntity>,
        onStreamChunk: (String) -> Unit
    ): ParsedTransaction {
        val catalogContext = inventory.joinToString("\n") { product ->
            "- ${product.name} | unit=${product.unit} | price=KES ${product.unitPriceKes} | stock=${product.stockQty}"
        }
        val customerContext = customers.joinToString(", ") { c ->
            "${c.name} (owes KES ${c.balanceDueKes})"
        }

        val promptText = """
            Shop Inventory Catalog:
            $catalogContext

            Known Customers:
            $customerContext

            Shopkeeper utterance:
            "$transcript"
        """.trimIndent()

        val (jsonString, sourceLabel) = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        return decodeParsedTransaction(jsonString, transcript, sourceLabel)
    }

    private fun decodeParsedTransaction(
        jsonString: String,
        rawTranscript: String,
        sourceLabel: String
    ): ParsedTransaction {
        val root = JSONObject(jsonString)
        val intent = runCatching {
            TransactionIntent.valueOf(root.getString("intent").uppercase())
        }.getOrDefault(TransactionIntent.SALE)

        val paymentStatus = runCatching {
            PaymentStatus.valueOf(root.getString("paymentStatus").uppercase())
        }.getOrDefault(PaymentStatus.PAID)

        val itemsArray: JSONArray = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.getJSONObject(i)
                add(
                    ParsedLineItem(
                        name = obj.optString("name", "Item").ifBlank { "Item" },
                        quantity = obj.optDouble("quantity", 1.0).coerceAtLeast(0.1),
                        unit = obj.optString("unit", "unit").ifBlank { "unit" },
                        unitPriceKes = obj.optLong("unitPriceKes", 0L).coerceAtLeast(0L),
                        lineTotalKes = obj.optLong("lineTotalKes", 0L).coerceAtLeast(0L)
                    )
                )
            }
        }

        val totalAmount = root.optLong("totalAmountKes", 0L).coerceAtLeast(0L)
        val amountPaid = root.optLong("amountPaidKes", 0L).coerceAtLeast(0L)
        val balanceDue = root.optLong("balanceDueKes", (totalAmount - amountPaid).coerceAtLeast(0L))
            .coerceAtLeast(0L)

        val customerRaw = if (root.isNull("customerName")) null else root.optString("customerName")
        val customerName = customerRaw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

        val clarificationRaw = if (root.isNull("clarificationNeeded")) null else root.optString("clarificationNeeded")
        val clarification = clarificationRaw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

        val notes = root.optString("notes", "").trim()

        return ParsedTransaction(
            intent = intent,
            items = items,
            paymentStatus = paymentStatus,
            totalAmountKes = totalAmount,
            amountPaidKes = amountPaid,
            balanceDueKes = balanceDue,
            customerName = customerName,
            notes = notes,
            clarificationNeeded = clarification,
            rawTranscript = rawTranscript,
            sourceLabel = sourceLabel
        )
    }
}
