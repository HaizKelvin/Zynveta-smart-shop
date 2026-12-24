package com.zynveta.service

import com.zynveta.domain.LedgerTransactionEntity
import com.zynveta.dto.SyncBatchRequest
import com.zynveta.dto.SyncBatchResponse
import com.zynveta.repository.LedgerTransactionRepository
import com.zynveta.repository.ShopRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.util.UUID

object HashChainVerifier {
    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun computeTransactionHash(
        previousHash: String,
        timestampMillis: Long,
        totalAmountKes: Long,
        itemsJson: String,
        customerId: String?
    ): String {
        val canonical = "$previousHash|$timestampMillis|$totalAmountKes|${itemsJson.trim()}|${customerId.orEmpty().trim()}"
        return sha256Hex(canonical)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun computeMerkleRoot(hashes: List<String>): String {
        if (hashes.isEmpty()) return GENESIS_HASH
        var level = hashes.map { it.lowercase() }
        while (level.size > 1) {
            val next = mutableListOf<String>()
            var i = 0
            while (i < level.size) {
                val left = level[i]
                val right = if (i + 1 < level.size) level[i + 1] else left
                next.add(sha256Hex("$left$right"))
                i += 2
            }
            level = next
        }
        return level.first()
    }
}

@Service
class SyncBatchService(
    private val shopRepository: ShopRepository,
    private val txRepository: LedgerTransactionRepository
) {
    @Transactional
    fun processBatch(authenticatedShopId: UUID, request: SyncBatchRequest): SyncBatchResponse {
        val shop = shopRepository.findById(authenticatedShopId)
            .orElseThrow { IllegalArgumentException("Shop not found for authenticated principal") }
        require(shop.shopCode.equals(request.shopCode, ignoreCase = true)) {
            "Shop code mismatch for authenticated session"
        }

        val accepted = mutableListOf<String>()
        val rejected = mutableListOf<String>()
        val persistedHashes = mutableListOf<String>()

        var expectedPrevHash = txRepository.findTopByShopIdOrderByTimestampMillisDesc(shop.id!!)
            .map { it.currentHash }
            .orElse(HashChainVerifier.GENESIS_HASH)

        for (payload in request.transactions.sortedBy { it.timestampMillis }) {
            if (txRepository.existsByClientTxUuid(payload.clientTxUuid)) {
                accepted.add(payload.clientTxUuid)
                persistedHashes.add(payload.currentHash)
                expectedPrevHash = payload.currentHash
                continue
            }

            val recomputed = HashChainVerifier.computeTransactionHash(
                previousHash = payload.previousHash,
                timestampMillis = payload.timestampMillis,
                totalAmountKes = payload.totalAmountKes,
                itemsJson = payload.itemsJson,
                customerId = payload.customerId
            )

            val hashValid = recomputed.equals(payload.currentHash, ignoreCase = true)
            val linkValid = payload.previousHash.equals(expectedPrevHash, ignoreCase = true) ||
                payload.previousHash.equals(HashChainVerifier.GENESIS_HASH, ignoreCase = true)

            if (!hashValid || !linkValid) {
                rejected.add(payload.clientTxUuid)
                continue
            }

            val saved = txRepository.save(
                LedgerTransactionEntity(
                    shop = shop,
                    clientTxUuid = payload.clientTxUuid,
                    intent = payload.intent,
                    paymentStatus = payload.paymentStatus,
                    totalAmountKes = payload.totalAmountKes,
                    amountPaidKes = payload.amountPaidKes,
                    balanceDueKes = payload.balanceDueKes,
                    customerId = payload.customerId,
                    customerName = payload.customerName,
                    summary = payload.summary,
                    itemsJson = payload.itemsJson,
                    rawTranscript = payload.rawTranscript,
                    timestampMillis = payload.timestampMillis,
                    previousHash = payload.previousHash,
                    currentHash = payload.currentHash
                )
            )
            accepted.add(saved.clientTxUuid)
            persistedHashes.add(saved.currentHash)
            expectedPrevHash = saved.currentHash
        }

        val merkleRoot = if (persistedHashes.isNotEmpty()) {
            HashChainVerifier.computeMerkleRoot(persistedHashes)
        } else null

        return SyncBatchResponse(
            acceptedUuids = accepted,
            rejectedUuids = rejected,
            merkleRoot = merkleRoot,
            blockchainTxHash = null,
            message = "Accepted ${accepted.size}, rejected ${rejected.size}"
        )
    }
}
