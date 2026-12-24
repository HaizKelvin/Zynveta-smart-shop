package com.example.domain

enum class TransactionIntent(val label: String) {
    SALE("Sale"),
    RESTOCK("Restock"),
    CREDIT_PAYMENT("Deni Payment"),
    EXPENSE("Expense")
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    CREDIT("Credit / Deni"),
    PARTIAL("Partial")
}

enum class SyncStatus(val label: String) {
    PENDING("Local"),
    SYNCED("Synced"),
    ANCHORED("Anchored")
}

data class ParsedLineItem(
    val name: String,
    val quantity: Double,
    val unit: String = "unit",
    val unitPriceKes: Long = 0L,
    val lineTotalKes: Long = 0L
)

data class ParsedTransaction(
    val intent: TransactionIntent,
    val items: List<ParsedLineItem>,
    val paymentStatus: PaymentStatus,
    val totalAmountKes: Long,
    val amountPaidKes: Long,
    val balanceDueKes: Long,
    val customerName: String?,
    val notes: String,
    val clarificationNeeded: String?,
    val rawTranscript: String,
    val sourceLabel: String = "Gemini AI"
)

data class ChainVerificationReport(
    val totalTransactions: Int,
    val validLinks: Int,
    val brokenTransactionIds: List<Long>,
    val headHash: String,
    val merkleRoot: String,
    val verifiedAtMillis: Long
) {
    val isIntact: Boolean get() = brokenTransactionIds.isEmpty()
}

data class PassportSummary(
    val shopName: String,
    val ownerName: String,
    val shopCode: String,
    val totalRevenueKes: Long,
    val totalCashCollectedKes: Long,
    val totalCreditIssuedKes: Long,
    val totalDeniRepaidKes: Long,
    val outstandingDeniKes: Long,
    val repaymentRatioPercent: Int,
    val totalTransactions: Int,
    val syncedCount: Int,
    val anchoredCount: Int,
    val pendingCount: Int,
    val latestMerkleRoot: String,
    val latestTxHash: String?,
    val creditTier: String
)

data class ShopSettings(
    val shopName: String = "Njeri General & Hardware",
    val ownerName: String = "Mama Njeri",
    val shopCode: String = "ZYN-NRB-0412",
    val backendBaseUrl: String = "",
    val authToken: String = "",
    val lastSyncedMillis: Long = 0L
)

sealed interface AiParseState {
    data object Idle : AiParseState
    data object Listening : AiParseState
    data object Analyzing : AiParseState
    data class Streaming(val partialText: String) : AiParseState
    data class Parsed(val transaction: ParsedTransaction) : AiParseState
    data class Error(val message: String) : AiParseState
}
