package com.example.domain

enum class ShopCategory(val displayName: String) {
    GENERAL_DUKA("General Duka"),
    HARDWARE("Hardware"),
    AGROVET("Agrovet"),
    GROCERIES("Groceries"),
    ELECTRONICS("Electronics"),
    SALON_BEAUTY("Salon & Beauty"),
    BOUTIQUE("Apparel & Shop")
}

val KENYA_COUNTIES = listOf(
    "Nairobi",
    "Kiambu",
    "Mombasa",
    "Kisumu",
    "Nakuru",
    "Eldoret",
    "Thika",
    "Machakos",
    "Nyeri",
    "Meru",
    "Kisii",
    "Kakamega"
)

data class AuthSession(
    val isLoggedIn: Boolean = false,
    val userId: Long = 0L,
    val fullName: String = "",
    val contact: String = "",
    val activeShopId: Long = 0L
)

data class AiInsightItem(
    val title: String,
    val detail: String,
    val category: String, // OPPORTUNITY, RESTOCK, DENI_RISK, CASHFLOW
    val impactLabel: String,
    val actionHint: String
)

data class ShopInsightsReport(
    val healthScore: Int,
    val headline: String,
    val swahiliTip: String,
    val executiveSummary: String,
    val cashflowScore: Int,
    val stockScore: Int,
    val deniScore: Int,
    val insights: List<AiInsightItem>,
    val generatedAtMillis: Long,
    val sourceLabel: String
)

sealed interface AiInsightsUiState {
    data object Idle : AiInsightsUiState
    data object Loading : AiInsightsUiState
    data class Streaming(val partialText: String) : AiInsightsUiState
    data class Success(val report: ShopInsightsReport) : AiInsightsUiState
    data class Error(val message: String) : AiInsightsUiState
}

sealed interface AiAskUiState {
    data object Idle : AiAskUiState
    data object Loading : AiAskUiState
    data class Streaming(val text: String) : AiAskUiState
    data class Success(val text: String) : AiAskUiState
    data class Error(val message: String) : AiAskUiState
}

data class DailySalesPoint(
    val label: String,
    val salesKes: Long,
    val cashCollectedKes: Long,
    val isToday: Boolean = false
)
