package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AuditBatchEntity
import com.example.data.local.TransactionEntity
import com.example.domain.ChainVerificationReport
import com.example.domain.PassportSummary
import com.example.domain.ShopSettings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.DeniContainer
import com.example.ui.theme.DeniTerracotta
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnBrassContainer
import com.example.ui.theme.OnDeniContainer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedContainer
import com.example.ui.theme.VerifiedTeal
import com.example.util.Formatters
import com.example.util.PassportPdfExporter
import com.example.util.ReminderIntentHelper
import com.example.util.SpreadsheetExporter
import com.example.util.rememberCsvDownloader

@Composable
fun PassportScreen(
    summary: PassportSummary,
    settings: ShopSettings,
    transactions: List<TransactionEntity> = emptyList(),
    chainReport: ChainVerificationReport?,
    auditBatches: List<AuditBatchEntity>,
    onVerifyChain: () -> Unit,
    onSyncNow: () -> Unit,
    onSaveSettings: (String, String, String, String, String) -> Unit,
    onExportFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val downloadCsv = rememberCsvDownloader(onExportFeedback)
    var showSettingsDialog by remember { mutableStateOf(false) }
    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_business_analytics_1798101549895) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_zynveta_logo) else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Credit Passport",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Business summary & cloud backup",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("passport_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Shop and backup settings")
                    }
                }
            }

            // Premium Dark Obsidian Credit Passport Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFF08261E),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_business_analytics_1798101549895,
                            contentDescription = "Credit Passport geometric seal background",
                            placeholder = previewBanner,
                            error = previewBanner,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xEE08261E), Color(0xAA08261E), Color(0x3308261E))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.img_zynveta_logo,
                                            contentDescription = "Zynveta logo",
                                            placeholder = previewLogo,
                                            error = previewLogo,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .padding(2.dp)
                                                .size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = "ZYNVETA BUSINESS PASSPORT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = BrassBright,
                                        maxLines = 1
                                    )
                                }
                                StatusPill(
                                    label = summary.creditTier,
                                    containerColor = BrassBright.copy(alpha = 0.22f),
                                    contentColor = BrassBright,
                                    icon = Icons.Rounded.Verified
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = summary.shopName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "ID: ${summary.shopCode}  •  Owner: ${summary.ownerName}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = Color(0xFFCDE9DF),
                                    maxLines = 1
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PassportStatColumn("Total Sales", Formatters.formatKes(summary.totalRevenueKes))
                                PassportStatColumn("Deni Repaid", "${summary.repaymentRatioPercent}%")
                                PassportStatColumn("Entries", "${summary.totalTransactions}")
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, BrassBright.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "BACKUP STATUS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = BrassBright
                                        )
                                        Text(
                                            text = when {
                                                summary.totalTransactions == 0 -> "Ready for your first sale"
                                                summary.pendingCount > 0 -> "${summary.pendingCount} entries waiting to back up"
                                                else -> "All entries backed up"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "Backup status",
                                        tint = BrassBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Export & Share Action Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { ReminderIntentHelper.sharePassportCode(context, summary) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("share_passport_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Code", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val pdf = PassportPdfExporter.generatePdf(context, summary)
                                    ReminderIntentHelper.sharePassportPdf(context, pdf, summary)
                                }.onFailure {
                                    Toast.makeText(context, "Could not export PDF.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export PDF", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            downloadCsv(
                                SpreadsheetExporter.suggestedFileName("report", summary.shopCode)
                            ) {
                                SpreadsheetExporter.passportReportToCsv(summary, transactions)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download Spreadsheet (CSV)", maxLines = 1)
                    }
                }
            }

            // Business Credit Snapshot Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PassportMiniCard(
                        label = "Cash In",
                        value = Formatters.formatKes(summary.totalCashCollectedKes),
                        modifier = Modifier.weight(1f)
                    )
                    PassportMiniCard(
                        label = "Backed Up",
                        value = "${summary.syncedCount + summary.anchoredCount}",
                        modifier = Modifier.weight(1f)
                    )
                    PassportMiniCard(
                        label = "Pending",
                        value = "${summary.pendingCount}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Clean Backup Card
            item {
                val allSynced = summary.pendingCount == 0
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (allSynced) VerifiedContainer else BrassContainer
                                ) {
                                    Icon(
                                        imageVector = if (allSynced) Icons.Rounded.Verified else Icons.Rounded.Sync,
                                        contentDescription = null,
                                        tint = if (allSynced) VerifiedTeal else OnBrassContainer,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Back Up Your Records",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (allSynced) {
                                            "Everything is saved and up to date"
                                        } else {
                                            "${summary.pendingCount} new entries ready to back up"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                label = if (allSynced) "UP TO DATE" else "PENDING",
                                containerColor = if (allSynced) VerifiedContainer else BrassContainer,
                                contentColor = if (allSynced) VerifiedTeal else OnBrassContainer
                            )
                        }

                        Text(
                            text = "Save a snapshot of your sales, stock, and customer balances anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = onSyncNow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("passport_sync_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back Up Now", maxLines = 1)
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Saved Backup Snapshots")
            }

            if (auditBatches.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No backup snapshots yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Start recording sales and tap Back Up Now anytime to save a snapshot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(auditBatches, key = { it.id }) { batch ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${batch.txCount} records • ${Formatters.formatKes(batch.totalSalesKes)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = Formatters.formatDate(batch.anchoredAtMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = batch.networkName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        BackendSettingsDialog(
            settings = settings,
            onDismiss = { showSettingsDialog = false },
            onSave = { shopName, owner, code, url, token ->
                onSaveSettings(shopName, owner, code, url, token)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun PassportMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PassportStatColumn(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB5CEC4),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun BackendSettingsDialog(
    settings: ShopSettings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var shopName by remember(settings) { mutableStateOf(settings.shopName) }
    var ownerName by remember(settings) { mutableStateOf(settings.ownerName) }
    var shopCode by remember(settings) { mutableStateOf(settings.shopCode) }
    var backendUrl by remember(settings) { mutableStateOf(settings.backendBaseUrl) }
    var authToken by remember(settings) { mutableStateOf(settings.authToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shop & Sync Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Shop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Owner") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = shopCode,
                        onValueChange = { shopCode = it },
                        label = { Text("Shop Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    label = { Text("Server URL (optional)") },
                    placeholder = { Text("https://api.yourdomain.com/") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = authToken,
                    onValueChange = { authToken = it },
                    label = { Text("Access Token (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Leave Server URL blank to keep everything stored on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(shopName, ownerName, shopCode, backendUrl, authToken) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
