package com.zynveta.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "shops")
class ShopEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(nullable = false, unique = true, length = 32)
    val shopCode: String,

    @Column(nullable = false, length = 140)
    var name: String,

    @Column(nullable = false, length = 120)
    var ownerName: String,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "users")
class UserEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    val shop: ShopEntity,

    @Column(nullable = false, unique = true, length = 24)
    val phoneNumber: String,

    @Column(nullable = false)
    var pinHash: String,

    @Column(nullable = false, length = 24)
    var role: String = "OWNER",

    @Column(nullable = false)
    val createdAt: Instant = Instant.now()
)

@Entity
@Table(
    name = "ledger_transactions",
    indexes = [
        Index(name = "idx_tx_shop_time", columnList = "shop_id, timestampMillis"),
        Index(name = "idx_tx_current_hash", columnList = "currentHash", unique = true)
    ]
)
class LedgerTransactionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    val shop: ShopEntity,

    @Column(nullable = false, unique = true, length = 64)
    val clientTxUuid: String,

    @Column(nullable = false, length = 24)
    val intent: String,

    @Column(nullable = false, length = 16)
    val paymentStatus: String,

    @Column(nullable = false)
    val totalAmountKes: Long,

    @Column(nullable = false)
    val amountPaidKes: Long,

    @Column(nullable = false)
    val balanceDueKes: Long,

    @Column(length = 64)
    val customerId: String? = null,

    @Column(length = 120)
    val customerName: String? = null,

    @Column(nullable = false, length = 255)
    val summary: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val itemsJson: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val rawTranscript: String,

    @Column(nullable = false)
    val timestampMillis: Long,

    @Column(nullable = false, length = 64)
    val previousHash: String,

    @Column(nullable = false, unique = true, length = 64)
    val currentHash: String,

    @Column(length = 66)
    var merkleRoot: String? = null,

    @Column(length = 80)
    var blockchainTxHash: String? = null,

    @Column(nullable = false)
    val syncedAt: Instant = Instant.now()
)

@Entity
@Table(name = "anchor_batches")
class AnchorBatchEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    val shop: ShopEntity,

    @Column(nullable = false, unique = true, length = 66)
    val merkleRoot: String,

    @Column(nullable = false)
    val txCount: Int,

    @Column(nullable = false)
    val totalSalesKes: Long,

    @Column(nullable = false)
    val totalDeniKes: Long,

    @Column(nullable = false, length = 80)
    val blockchainTxHash: String,

    @Column(nullable = false, length = 255)
    val explorerUrl: String,

    @Column(nullable = false)
    val anchoredAt: Instant = Instant.now()
)
