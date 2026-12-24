package com.example.domain

import com.example.data.local.TransactionEntity
import java.security.MessageDigest

/**
 * Deterministic SHA-256 hash-chain and binary Merkle tree engine.
 * Canonical payload matches the Spring Boot backend SyncBatchService
 * so offline Android transactions verify cleanly on upload.
 */
object HashChainEngine {
    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun computeTransactionHash(
        previousHash: String,
        timestampMillis: Long,
        totalAmountKes: Long,
        itemsJson: String,
        customerId: String?
    ): String {
        val canonicalPayload = buildString {
            append(previousHash)
            append('|')
            append(timestampMillis)
            append('|')
            append(totalAmountKes)
            append('|')
            append(itemsJson.trim())
            append('|')
            append(customerId.orEmpty().trim())
        }
        return sha256Hex(canonicalPayload)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }

    fun computeMerkleRoot(hashes: List<String>): String {
        if (hashes.isEmpty()) return GENESIS_HASH
        var level = hashes.map { it.lowercase() }
        while (level.size > 1) {
            val nextLevel = mutableListOf<String>()
            var index = 0
            while (index < level.size) {
                val left = level[index]
                val right = if (index + 1 < level.size) level[index + 1] else left
                nextLevel.add(sha256Hex("$left$right"))
                index += 2
            }
            level = nextLevel
        }
        return level.first()
    }

    fun verifyChain(transactionsAscending: List<TransactionEntity>): ChainVerificationReport {
        var expectedPrevHash = GENESIS_HASH
        var validCount = 0
        val brokenIds = mutableListOf<Long>()

        for (tx in transactionsAscending) {
            val recomputed = computeTransactionHash(
                previousHash = tx.previousHash,
                timestampMillis = tx.timestampMillis,
                totalAmountKes = tx.totalAmountKes,
                itemsJson = tx.itemsJson,
                customerId = tx.customerId?.toString()
            )
            val prevMatches = tx.previousHash.equals(expectedPrevHash, ignoreCase = true)
            val hashMatches = tx.currentHash.equals(recomputed, ignoreCase = true)
            if (prevMatches && hashMatches) {
                validCount++
            } else {
                brokenIds.add(tx.id)
            }
            expectedPrevHash = tx.currentHash
        }

        val headHash = transactionsAscending.lastOrNull()?.currentHash ?: GENESIS_HASH
        val merkleRoot = computeMerkleRoot(transactionsAscending.map { it.currentHash })

        return ChainVerificationReport(
            totalTransactions = transactionsAscending.size,
            validLinks = validCount,
            brokenTransactionIds = brokenIds,
            headHash = headHash,
            merkleRoot = merkleRoot,
            verifiedAtMillis = System.currentTimeMillis()
        )
    }

    fun shortHash(hash: String, head: Int = 6, tail: Int = 4): String {
        if (hash.length <= head + tail + 3) return hash
        return "${hash.take(head)}…${hash.takeLast(tail)}"
    }
}
