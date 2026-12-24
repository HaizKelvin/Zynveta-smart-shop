package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.domain.ChainVerificationReport
import com.example.domain.DailySalesPoint
import com.example.domain.HashChainEngine
import com.example.domain.ShopSettings
import com.example.ui.DashboardMetrics
import com.example.ui.components.MetricCard
import com.example.ui.components.SalesSparklineCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionLedgerRow
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.DeniContainer
import com.example.ui.theme.DeniTerracotta
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnBrassContainer
import com.example.ui.theme.OnDeniContainer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedContainer
import com.example.ui.theme.VerifiedTeal
import com.example.util.Formatters
import com.example.util.SpreadsheetExporter
import com.example.util.rememberCsvDownloader

@Composable
fun DashboardScreen(
    settings: ShopSettings,
    metrics: DashboardMetrics,
    weeklySales: List<DailySalesPoint>,
    transactions: List<TransactionEntity>,
    chainReport: ChainVerificationReport?,
    isSyncing: Boolean,
    onOpenVoiceSheet: () -> Unit,
    onOpenShopSwitcher: () -> Unit,
    onSyncNow: () -> Unit,
    onNavigateInventory: () -> Unit,
    onNavigateInsights: () -> Unit,
    onNavigateDeni: () -> Unit,
    onNavigatePassport: () -> Unit,
    onExportFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val downloadCsv = rememberCsvDownloader(onExportFeedback)
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_auth_hero_1798101191287) else null
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_business_duka_shop_1798101547359) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_zynveta_logo) else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_auth_hero_1798101191287,
                            contentDescription = "Zynveta shop ledger hero banner",
                            placeholder = previewHero,
                            error = previewHero,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xE608261E),
                                            Color(0xAA0D3B2E),
                                            Color(0x220D3B2E)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        shadowElevation = 2.dp
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.img_zynveta_logo,
                                            contentDescription = "Zynveta brand emblem",
                                            placeholder = previewLogo,
                                            error = previewLogo,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .padding(3.dp)
                                                .size(28.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = onOpenShopSwitcher,
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, BrassBright.copy(alpha = 0.55f)),
                                        modifier = Modifier.testTag("dashboard_shop_switcher")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = settings.shopCode,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = BrassBright
                                            )
                                            Icon(
                                                Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Switch business or account",
                                                tint = BrassBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = onSyncNow,
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.testTag("dashboard_sync_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = BrassBright,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.Sync,
                                                contentDescription = "Sync ledger",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = if (metrics.pendingSyncCount > 0) "${metrics.pendingSyncCount} Pending" else "Synced",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = settings.shopName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFD7F0E6),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = Formatters.formatKes(metrics.cashSalesTodayKes),
                                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = SpaceGroteskFamily),
                                    color = Color.White
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Cash collected today",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = BrassBright.copy(alpha = 0.22f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Verified,
                                                contentDescription = null,
                                                tint = BrassBright,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (metrics.pendingSyncCount == 0) "Backed up" else "Pending sync",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrassBright,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Voice Call-to-Action Bar
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenVoiceSheet)
                        .testTag("dashboard_voice_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Record voice transaction",
                                tint = BrassBright,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Speak a Sale, Restock, or Deni",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "\"Nimeuzia Kamau mifuko mbili za cement…\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick Actions Card Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Rounded.Mic,
                        label = "Sale",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onOpenVoiceSheet,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.Inventory2,
                        label = "Stock",
                        containerColor = BrassContainer,
                        accentColor = OnBrassContainer,
                        onClick = onNavigateInventory,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = "Credit",
                        containerColor = DeniContainer,
                        accentColor = OnDeniContainer,
                        onClick = onNavigateDeni,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "AI Tips",
                        containerColor = VerifiedContainer,
                        accentColor = VerifiedTeal,
                        onClick = onNavigateInsights,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // KPI Bento Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "Total Deni Owed",
                            value = Formatters.formatKes(metrics.totalDeniOwedKes),
                            subtitle = "Tap to remind customers",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accentColor = DeniTerracotta,
                            containerColor = DeniContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onNavigateDeni)
                                .testTag("kpi_deni_card")
                        )
                        MetricCard(
                            title = "Low Stock Alerts",
                            value = "${metrics.lowStockCount} items",
                            subtitle = if (metrics.lowStockCount > 0) "Reorder soon" else "All stocked",
                            icon = if (metrics.lowStockCount > 0) Icons.Rounded.WarningAmber else Icons.Rounded.Inventory2,
                            accentColor = if (metrics.lowStockCount > 0) OnBrassContainer else VerifiedTeal,
                            containerColor = if (metrics.lowStockCount > 0) BrassContainer else VerifiedContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onNavigateInventory)
                                .testTag("kpi_low_stock_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "Saved Entries",
                            value = "${metrics.totalEntries}",
                            subtitle = if (metrics.pendingSyncCount > 0) "${metrics.pendingSyncCount} awaiting backup" else "Up to date",
                            icon = Icons.Rounded.Payments,
                            accentColor = VerifiedTeal,
                            containerColor = VerifiedContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onNavigatePassport)
                        )
                        MetricCard(
                            title = "Business Report",
                            value = "Ready",
                            subtitle = "Share PDF or summary",
                            icon = Icons.Rounded.Verified,
                            accentColor = VerifiedTeal,
                            containerColor = VerifiedContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onNavigatePassport)
                                .testTag("kpi_audit_card")
                        )
                    }
                }
            }

            // 7-Day Interactive Sparkline Chart
            item {
                SalesSparklineCard(
                    points = weeklySales,
                    title = "7-Day Sales Pulse"
                )
            }

            // AI Insights Promo Banner
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EmeraldDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onNavigateInsights)
                        .testTag("dashboard_ai_insights_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF07251C), EmeraldDeep, Color(0xFF1A6850))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BrassBright.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Open AI Insights",
                                tint = BrassBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Business Insights Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Get profit tips, restock priorities & deni advice",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCDE9DF)
                            )
                        }
                    }
                }
            }

            // Recent Ledger Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Recent Ledger Entries",
                        actionLabel = "View Report",
                        onActionClick = onNavigatePassport
                    )
                    OutlinedButton(
                        onClick = {
                            if (transactions.isEmpty()) {
                                onExportFeedback("Record a sale first, or download from Passport.")
                            } else {
                                downloadCsv(
                                    SpreadsheetExporter.suggestedFileName("transactions", settings.shopCode)
                                ) {
                                    SpreadsheetExporter.transactionsToCsv(transactions, settings.shopName)
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download Transactions Spreadsheet (CSV)")
                    }
                }
            }

            if (transactions.isEmpty()) {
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
                            AsyncImage(
                                model = R.drawable.img_business_duka_shop_1798101547359,
                                contentDescription = "Empty voice ledger illustration",
                                placeholder = previewEmpty,
                                error = previewEmpty,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = "Get started in 3 quick steps",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StartStepCard(
                                step = "1",
                                title = "Add your shop items",
                                subtitle = "Prices & quantities help calculate sales automatically.",
                                onClick = onNavigateInventory
                            )
                            StartStepCard(
                                step = "2",
                                title = "Record your first sale",
                                subtitle = "Speak or type in English, Swahili, or Sheng.",
                                onClick = onOpenVoiceSheet
                            )
                            StartStepCard(
                                step = "3",
                                title = "Add credit customers",
                                subtitle = "Send polite WhatsApp or SMS reminders anytime.",
                                onClick = onNavigateDeni
                            )
                        }
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    TransactionLedgerRow(tx = tx)
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StartStepCard(
    step: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassBright
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}
