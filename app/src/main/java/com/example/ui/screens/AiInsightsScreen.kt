package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AiAskUiState
import com.example.domain.AiInsightItem
import com.example.domain.AiInsightsUiState
import com.example.domain.DailySalesPoint
import com.example.ui.components.CashflowDonutChart
import com.example.ui.components.HealthScoreGauge
import com.example.ui.components.SalesSparklineCard
import com.example.ui.components.ScoreMiniBar
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.DeniContainer
import com.example.ui.theme.DeniTerracotta
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.JadeAccent
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.OnBrassContainer
import com.example.ui.theme.OnDeniContainer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedContainer
import com.example.ui.theme.VerifiedTeal

private val QUICK_QUESTIONS = listOf(
    "What should I restock first?",
    "How do I reduce my deni?",
    "Nipe siri ya kuongeza faida",
    "Summarize my cashflow"
)

@Composable
fun AiInsightsScreen(
    shopName: String,
    insightsState: AiInsightsUiState,
    askState: AiAskUiState,
    weeklySales: List<DailySalesPoint>,
    cashCollectedKes: Long,
    deniIssuedKes: Long,
    expensesKes: Long,
    onGenerateInsights: () -> Unit,
    onAskQuestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var question by rememberSaveable { mutableStateOf("") }
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_business_analytics_1798101549895)
    } else null
    val previewLogo = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_zynveta_logo)
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // AI Intelligence Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = EmeraldDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF062119), EmeraldDeep, Color(0xFF165B46))
                                )
                            )
                    ) {
                        // Business Owner Editorial Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_business_analytics_1798101549895,
                                contentDescription = "Small business owner reviewing mobile analytics",
                                placeholder = previewBanner,
                                error = previewBanner,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x22062119), Color(0xCC062119), EmeraldDeep)
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        shadowElevation = 2.dp
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.img_zynveta_logo,
                                            contentDescription = "Zynveta logo",
                                            placeholder = previewLogo,
                                            error = previewLogo,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .padding(3.dp)
                                                .size(28.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Zynveta AI Insights",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
                                            color = Color.White
                                        )
                                        Text(
                                            text = shopName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFCDE9DF)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onGenerateInsights,
                                    enabled = insightsState !is AiInsightsUiState.Loading &&
                                        insightsState !is AiInsightsUiState.Streaming,
                                    modifier = Modifier.testTag("ai_refresh_insights_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Refresh AI insights",
                                        tint = BrassBright
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {

                            when (insightsState) {
                                is AiInsightsUiState.Success -> {
                                    val report = insightsState.report
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        HealthScoreGauge(score = report.healthScore, sizeDp = 128.dp)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = report.headline,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = SpaceGroteskFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                            ScoreMiniBar("Cashflow", report.cashflowScore, MintPrimary)
                                            ScoreMiniBar("Stock Ready", report.stockScore, BrassBright)
                                            ScoreMiniBar("Deni Health", report.deniScore, Color(0xFF8BE8D9))
                                        }
                                    }
                                    Text(
                                        text = report.executiveSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE0F4EC)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.1f),
                                        border = BorderStroke(1.dp, BrassBright.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "💡 ${report.swahiliTip}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrassBright,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                is AiInsightsUiState.Loading, is AiInsightsUiState.Streaming -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = BrassBright,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = "Analyzing your sales, deni, and stock with Gemini AI…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White
                                        )
                                    }
                                }

                                is AiInsightsUiState.Error -> {
                                    Text(
                                        text = insightsState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFFC9B8)
                                    )
                                    Button(
                                        onClick = onGenerateInsights,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BrassBright,
                                            contentColor = Color(0xFF1D1300)
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("ai_retry_button")
                                    ) {
                                        Text("Try Again")
                                    }
                                }

                                AiInsightsUiState.Idle -> {
                                    Text(
                                        text = "Generate personalized profit, restock, and deni-recovery recommendations straight from your offline ledger.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFD7F0E6)
                                    )
                                    Button(
                                        onClick = onGenerateInsights,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BrassBright,
                                            contentColor = Color(0xFF1D1300)
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("ai_analyze_shop_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Analyze My Shop Now")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Visual Charts
            item {
                SalesSparklineCard(
                    points = weeklySales,
                    title = "7-Day Sales & Cashflow Trend"
                )
            }
            item {
                CashflowDonutChart(
                    cashCollectedKes = cashCollectedKes,
                    deniIssuedKes = deniIssuedKes,
                    expensesKes = expensesKes
                )
            }

            // Prioritized AI Action Cards
            if (insightsState is AiInsightsUiState.Success) {
                item {
                    Text(
                        text = "Prioritized Recommendations",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(insightsState.report.insights) { insight ->
                    InsightActionCard(item = insight)
                }
            }

            // Ask AI Advisor Section
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = JadeAccent)
                            Text(
                                text = "Ask Zynveta AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_QUESTIONS.forEach { prompt ->
                                AssistChip(
                                    onClick = {
                                        question = prompt
                                        onAskQuestion(prompt)
                                    },
                                    label = { Text(prompt) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = question,
                                onValueChange = { question = it },
                                placeholder = { Text("Ask in English, Swahili, or Sheng…") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_ask_input")
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                IconButton(
                                    onClick = {
                                        val q = question.trim()
                                        if (q.isNotEmpty()) onAskQuestion(q)
                                    },
                                    modifier = Modifier.testTag("ai_ask_send_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Ask AI advisor",
                                        tint = BrassBright
                                    )
                                }
                            }
                        }

                        when (askState) {
                            is AiAskUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    Text("Thinking…", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is AiAskUiState.Streaming -> {
                                AnswerBox(text = askState.text)
                            }
                            is AiAskUiState.Success -> {
                                AnswerBox(text = askState.text)
                            }
                            is AiAskUiState.Error -> {
                                Text(
                                    text = askState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            AiAskUiState.Idle -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnswerBox(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun InsightActionCard(item: AiInsightItem) {
    val (icon, accent, bg) = when (item.category) {
        "RESTOCK" -> Triple(Icons.Rounded.Inventory2, OnBrassContainer, BrassContainer)
        "DENI_RISK" -> Triple(Icons.Rounded.WarningAmber, OnDeniContainer, DeniContainer)
        "CASHFLOW" -> Triple(Icons.Rounded.TrendingUp, VerifiedTeal, VerifiedContainer)
        else -> Triple(Icons.Rounded.AutoAwesome, EmeraldDeep, Color(0xFFD7F0E6))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = bg) {
                    Text(
                        text = item.impactLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = item.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.actionHint.isNotBlank()) {
                Text(
                    text = "Next step: ${item.actionHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.category == "DENI_RISK") DeniTerracotta else JadeAccent
                )
            }
        }
    }
}
