package com.zynveta.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterShopRequest(
    @field:NotBlank
    val shopName: String,
    @field:NotBlank
    val ownerName: String,
    @field:NotBlank
    @field:Pattern(regexp = "^\\+?[0-9]{9,15}$")
    val phoneNumber: String,
    @field:NotBlank
    @field:Size(min = 4, max = 8)
    val pin: String
)

data class AuthLoginRequest(
    @field:NotBlank
    val phoneNumber: String,
    @field:NotBlank
    val pin: String
)

data class AuthLoginResponse(
    val accessToken: String,
    val shopId: String,
    val shopCode: String,
    val shopName: String
)

data class ParsedItemDto(
    val name: String,
    val quantity: Double,
    val unit: String,
    val unitPriceKes: Long,
    val lineTotalKes: Long
)

data class ParsedTransactionDto(
    val intent: String,
    val items: List<ParsedItemDto>,
    val paymentStatus: String,
    val totalAmountKes: Long,
    val amountPaidKes: Long,
    val balanceDueKes: Long,
    val customerName: String?,
    val notes: String,
    val clarificationNeeded: String?
)

data class SyncTransactionPayload(
    @field:NotBlank
    val clientTxUuid: String,
    @field:NotBlank
    val intent: String,
    @field:NotBlank
    val paymentStatus: String,
    val totalAmountKes: Long,
    val amountPaidKes: Long,
    val balanceDueKes: Long,
    val customerId: String?,
    val customerName: String?,
    val summary: String,
    val itemsJson: String,
    val rawTranscript: String,
    val timestampMillis: Long,
    @field:NotBlank
    val previousHash: String,
    @field:NotBlank
    val currentHash: String
)

data class SyncBatchRequest(
    @field:NotBlank
    val shopCode: String,
    val transactions: List<SyncTransactionPayload>
)

data class SyncBatchResponse(
    val acceptedUuids: List<String>,
    val rejectedUuids: List<String>,
    val merkleRoot: String?,
    val blockchainTxHash: String?,
    val message: String
)

data class AnchorResponse(
    val batchId: String,
    val merkleRoot: String,
    val txCount: Int,
    val blockchainTxHash: String,
    val explorerUrl: String
)

data class PublicCreditProofResponse(
    val shopCode: String,
    val shopName: String,
    val totalVerifiedSalesKes: Long,
    val totalDeniIssuedKes: Long,
    val deniRepaymentRatioPercent: Int,
    val anchoredBatchCount: Int,
    val latestMerkleRoot: String?,
    val latestBlockchainTxHash: String?,
    val explorerUrl: String?
)
