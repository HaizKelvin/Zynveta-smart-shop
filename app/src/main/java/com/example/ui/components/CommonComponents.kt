package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.domain.PaymentStatus
import com.example.domain.SyncStatus
import com.example.domain.TransactionIntent
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.DeniContainer
import com.example.ui.theme.DeniTerracotta
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseSlate
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnBrassContainer
import com.example.ui.theme.OnDeniContainer
import com.example.ui.theme.OnVerifiedContainer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedContainer
import com.example.ui.theme.VerifiedTeal
import com.example.util.Formatters

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TransactionLedgerRow(
    tx: TransactionEntity,
    modifier: Modifier = Modifier
) {
    val intent = runCatching { TransactionIntent.valueOf(tx.intent) }.getOrDefault(TransactionIntent.SALE)
    val paymentStatus = runCatching { PaymentStatus.valueOf(tx.paymentStatus) }.getOrDefault(PaymentStatus.PAID)
    val syncStatus = runCatching { SyncStatus.valueOf(tx.syncStatus) }.getOrDefault(SyncStatus.PENDING)

    val (icon, iconBg, iconTint) = when (intent) {
        TransactionIntent.SALE -> Triple(Icons.Rounded.ArrowUpward, VerifiedContainer, VerifiedTeal)
        TransactionIntent.CREDIT_PAYMENT -> Triple(Icons.Rounded.Payments, BrassContainer, OnBrassContainer)
        TransactionIntent.RESTOCK -> Triple(Icons.Rounded.Inventory2, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        TransactionIntent.EXPENSE -> Triple(Icons.Rounded.ArrowDownward, ExpenseContainer, ExpenseSlate)
    }

    val amountPrefix = when (intent) {
        TransactionIntent.EXPENSE, TransactionIntent.RESTOCK -> "-"
        else -> "+"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = intent.label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = tx.summary,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = buildString {
                            if (!tx.customerName.isNullOrBlank()) {
                                append(tx.customerName)
                                append(" • ")
                            }
                            append(Formatters.formatShortDateTime(tx.timestampMillis))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    val verifyLabel: String
                    val verifyBg: Color
                    val verifyFg: Color
                    val verifyIcon: ImageVector
                    when (syncStatus) {
                        SyncStatus.ANCHORED -> {
                            verifyLabel = "Backed up"
                            verifyBg = VerifiedContainer
                            verifyFg = VerifiedTeal
                            verifyIcon = Icons.Rounded.Verified
                        }
                        SyncStatus.SYNCED -> {
                            verifyLabel = "Saved"
                            verifyBg = VerifiedContainer
                            verifyFg = VerifiedTeal
                            verifyIcon = Icons.Rounded.Verified
                        }
                        SyncStatus.PENDING -> {
                            verifyLabel = "On device"
                            verifyBg = BrassContainer
                            verifyFg = OnBrassContainer
                            verifyIcon = Icons.Rounded.Sync
                        }
                    }
                    StatusPill(
                        label = verifyLabel,
                        containerColor = verifyBg,
                        contentColor = verifyFg,
                        icon = verifyIcon
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$amountPrefix${Formatters.formatKes(tx.totalAmountKes)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = when {
                        intent == TransactionIntent.EXPENSE -> ExpenseSlate
                        paymentStatus == PaymentStatus.CREDIT -> DeniTerracotta
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                val (badgeBg, badgeFg, badgeText) = when (paymentStatus) {
                    PaymentStatus.PAID -> Triple(VerifiedContainer, OnVerifiedContainer, "Paid")
                    PaymentStatus.PARTIAL -> Triple(BrassContainer, OnBrassContainer, "Due ${Formatters.formatKes(tx.balanceDueKes)}")
                    PaymentStatus.CREDIT -> Triple(DeniContainer, OnDeniContainer, "Deni")
                }
                StatusPill(
                    label = badgeText,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            androidx.compose.material3.TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

private const val INTERNAL_BACKGROUND_IMAGE_URL =
    "https://static.vecteezy.com/system/resources/thumbnails/075/419/074/small/a-store-front-with-a-green-door-and-windows-photo.jpg"

@Composable
fun StorefrontBackground(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fallbackBg = painterResource(R.drawable.img_business_duka_shop_1798101547359)
    val baseColor = MaterialTheme.colorScheme.background

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(INTERNAL_BACKGROUND_IMAGE_URL)
                .crossfade(true)
                .build(),
            contentDescription = null,
            placeholder = fallbackBg,
            error = fallbackBg,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            baseColor.copy(alpha = 0.76f),
                            baseColor.copy(alpha = 0.84f),
                            baseColor.copy(alpha = 0.88f)
                        )
                    )
                )
        )
    }
}
