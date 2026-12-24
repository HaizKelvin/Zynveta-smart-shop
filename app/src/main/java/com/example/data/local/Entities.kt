package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [Index(value = ["sku"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,
    val unitPriceKes: Long,
    val costPriceKes: Long,
    val stockQty: Double,
    val lowStockThreshold: Double,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean get() = stockQty <= lowStockThreshold
}

@Entity(
    tableName = "customers",
    indices = [Index(value = ["name"], unique = false)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val totalCreditIssuedKes: Long = 0L,
    val totalRepaidKes: Long = 0L,
    val balanceDueKes: Long = 0L,
    val lastActivityMillis: Long = System.currentTimeMillis()
) {
    val repaymentRatioPercent: Int
        get() = if (totalCreditIssuedKes <= 0L) 100
        else ((totalRepaidKes.toDouble() / totalCreditIssuedKes.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["currentHash"], unique = true),
        Index(value = ["syncStatus"]),
        Index(value = ["timestampMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientTxUuid: String,
    val intent: String,
    val paymentStatus: String,
    val totalAmountKes: Long,
    val amountPaidKes: Long,
    val balanceDueKes: Long,
    val customerId: Long?,
    val customerName: String?,
    val summary: String,
    val itemsJson: String,
    val rawTranscript: String,
    val timestampMillis: Long,
    val previousHash: String,
    val currentHash: String,
    val syncStatus: String,
    val merkleRoot: String? = null,
    val blockchainTxHash: String? = null
)

@Entity(
    tableName = "audit_batches",
    indices = [Index(value = ["merkleRoot"], unique = true)]
)
data class AuditBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val merkleRoot: String,
    val txCount: Int,
    val totalSalesKes: Long,
    val totalDeniKes: Long,
    val anchoredAtMillis: Long,
    val networkName: String,
    val blockchainTxHash: String
)

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["phoneOrEmail"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneOrEmail: String,
    val passwordSalt: String,
    val passwordHash: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "registered_shops",
    indices = [
        Index(value = ["shopCode"], unique = true),
        Index(value = ["ownerUserId"])
    ]
)
data class RegisteredShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: Long,
    val shopCode: String,
    val businessName: String,
    val category: String,
    val county: String,
    val ownerName: String,
    val phoneNumber: String,
    val tillOrPaybill: String = "",
    val registrationNumber: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
