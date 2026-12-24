package com.example.data.ai

import android.util.Log
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AiInsightItem
import com.example.domain.ShopInsightsReport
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

private const val TAG = "GeminiInsightsGen"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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
 * Generates structured AI business insights and interactive Q&A from the shop's
 * live Room ledger using Firebase AI Logic (no API key required).
 */
class GeminiInsightsGenerator {

    private val insightsSchema = Schema.obj(
        properties = mapOf(
            "healthScore" to Schema.integer(description = "Overall business health score from 0 to 100"),
            "headline" to Schema.string(description = "Punchy 5-8 word business headline in English"),
            "swahiliTip" to Schema.string(description = "One warm, motivating shopkeeper tip in natural Swahili/Sheng"),
            "executiveSummary" to Schema.string(description = "2 short sentences summarizing sales, deni, and stock health"),
            "cashflowScore" to Schema.integer(description = "Cashflow score 0-100"),
            "stockScore" to Schema.integer(description = "Inventory readiness score 0-100"),
            "deniScore" to Schema.integer(description = "Deni collection & credit health score 0-100"),
            "insights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short actionable title"),
                        "detail" to Schema.string(description = "Concrete finding referencing real KES numbers or item/customer names"),
                        "category" to Schema.enumeration(
                            values = listOf("OPPORTUNITY", "RESTOCK", "DENI_RISK", "CASHFLOW"),
                            description = "Insight category"
                        ),
                        "impactLabel" to Schema.string(description = "Short badge like High Impact, Urgent, or Quick Win"),
                        "actionHint" to Schema.string(description = "One clear step the shopkeeper should take today")
                    )
                ),
                description = "Exactly 4 prioritized, concrete insights"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are Zynveta AI Advisor, a sharp, supportive East African retail business analyst helping Kenyan duka and hardware shopkeepers grow profits, manage deni (customer credit), and avoid stockouts.
            Always ground every insight in the exact KES amounts, product names, stock levels, and customer names supplied in the prompt. Never invent numbers not present in the data.
            Keep advice practical, crisp, and mobile-friendly. Include occasional natural Swahili terms like "deni", "faida", "stock", "mpesa", and "asante".
            """.trimIndent()
        )
    }

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = insightsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, String> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            return result to "Gemini AI"
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary insights model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary insights model hit transient error; falling back", e)
        }
        val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        return fallbackResult to "Gemini Flash-Lite"
    }

    suspend fun generateInsights(
        shopName: String,
        shopCategory: String,
        products: List<ProductEntity>,
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        onStreamChunk: (String) -> Unit
    ): ShopInsightsReport {
        val snapshot = buildShopSnapshot(shopName, shopCategory, products, customers, transactions)
        val (jsonString, sourceLabel) = runWithFallback(
            primary = primaryStructuredModel,
            fallback = fallbackStructuredModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(snapshot).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned empty insights. Please try again.")
        }
        return decodeInsights(jsonString, sourceLabel)
    }

    suspend fun askAdvisor(
        question: String,
        shopName: String,
        shopCategory: String,
        products: List<ProductEntity>,
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        onStreamChunk: (String) -> Unit
    ): String {
        val snapshot = buildShopSnapshot(shopName, shopCategory, products, customers, transactions)
        val prompt = """
            $snapshot

            Shopkeeper question: "$question"
            Reply directly in 3-5 crisp, actionable bullet lines or short paragraphs. Reference real numbers from the snapshot above.
        """.trimIndent()

        val (answer, _) = runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (answer.isBlank()) {
            throw IllegalStateException("AI advisor returned an empty answer.")
        }
        return answer.trim()
    }

    private fun buildShopSnapshot(
        shopName: String,
        shopCategory: String,
        products: List<ProductEntity>,
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val totalSales = transactions.filter { it.intent == TransactionIntent.SALE.name }.sumOf { it.totalAmountKes }
        val cashCollected = transactions
            .filter { it.intent == TransactionIntent.SALE.name || it.intent == TransactionIntent.CREDIT_PAYMENT.name }
            .sumOf { it.amountPaidKes }
        val totalExpenses = transactions.filter { it.intent == TransactionIntent.EXPENSE.name }.sumOf { it.totalAmountKes }
        val totalDeniOwed = customers.sumOf { it.balanceDueKes }
        val totalCreditIssued = customers.sumOf { it.totalCreditIssuedKes }
        val totalRepaid = customers.sumOf { it.totalRepaidKes }
        val repaymentRatio = if (totalCreditIssued <= 0L) 100
        else ((totalRepaid.toDouble() / totalCreditIssued.toDouble()) * 100.0).toInt().coerceIn(0, 100)

        val lowStockList = products.filter { it.isLowStock }
            .joinToString("\n") { "- ${it.name}: ${it.stockQty} ${it.unit} left (reorder at ${it.lowStockThreshold}), margin=KES ${it.unitPriceKes - it.costPriceKes}/${it.unit}" }
            .ifBlank { "None" }

        val topCustomers = customers.sortedByDescending { it.balanceDueKes }.take(6)
            .joinToString("\n") { "- ${it.name}: owes KES ${it.balanceDueKes}, repaid ${it.repaymentRatioPercent}%" }
            .ifBlank { "None" }

        val recentTx = transactions.take(10)
            .joinToString("\n") { "- [${it.intent}/${it.paymentStatus}] ${it.summary} | total=KES ${it.totalAmountKes}, paid=KES ${it.amountPaidKes}, due=KES ${it.balanceDueKes}" }
            .ifBlank { "No transactions yet" }

        return """
            Business: $shopName ($shopCategory)
            Total Sales: KES $totalSales
            Cash Collected: KES $cashCollected
            Total Expenses: KES $totalExpenses
            Total Deni Outstanding: KES $totalDeniOwed
            Deni Repayment Ratio: $repaymentRatio%
            Total Inventory Items: ${products.size}

            Low Stock Items:
            $lowStockList

            Customers With Deni:
            $topCustomers

            Recent Transactions:
            $recentTx
        """.trimIndent()
    }

    private fun decodeInsights(jsonString: String, sourceLabel: String): ShopInsightsReport {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("insights") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    AiInsightItem(
                        title = obj.optString("title", "Shop Insight"),
                        detail = obj.optString("detail", ""),
                        category = obj.optString("category", "OPPORTUNITY").uppercase(),
                        impactLabel = obj.optString("impactLabel", "Actionable"),
                        actionHint = obj.optString("actionHint", "")
                    )
                )
            }
        }

        return ShopInsightsReport(
            healthScore = root.optInt("healthScore", 74).coerceIn(0, 100),
            headline = root.optString("headline", "Steady Cashflow & Clear Growth Opportunities"),
            swahiliTip = root.optString("swahiliTip", "Endelea kufuatilia deni mapema ili faida ibaki imara."),
            executiveSummary = root.optString("executiveSummary", ""),
            cashflowScore = root.optInt("cashflowScore", 75).coerceIn(0, 100),
            stockScore = root.optInt("stockScore", 70).coerceIn(0, 100),
            deniScore = root.optInt("deniScore", 75).coerceIn(0, 100),
            insights = items,
            generatedAtMillis = System.currentTimeMillis(),
            sourceLabel = sourceLabel
        )
    }
}
