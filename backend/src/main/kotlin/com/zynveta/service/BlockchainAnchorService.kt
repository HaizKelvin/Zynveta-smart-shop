package com.zynveta.service

import com.zynveta.domain.AnchorBatchEntity
import com.zynveta.dto.AnchorResponse
import com.zynveta.dto.PublicCreditProofResponse
import com.zynveta.repository.AnchorBatchRepository
import com.zynveta.repository.LedgerTransactionRepository
import com.zynveta.repository.ShopRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.web3j.abi.FunctionEncoder
import org.web3j.abi.datatypes.Function
import org.web3j.abi.datatypes.generated.Bytes32
import org.web3j.abi.datatypes.generated.Uint256
import org.web3j.crypto.Credentials
import org.web3j.crypto.Hash
import org.web3j.protocol.Web3j
import org.web3j.protocol.http.HttpService
import org.web3j.tx.RawTransactionManager
import org.web3j.tx.gas.DefaultGasProvider
import org.web3j.utils.Numeric
import java.math.BigInteger
import java.util.UUID

@Service
class BlockchainAnchorService(
    private val shopRepository: ShopRepository,
    private val txRepository: LedgerTransactionRepository,
    private val batchRepository: AnchorBatchRepository,
    @Value("\${zynveta.blockchain.enabled}") private val blockchainEnabled: Boolean,
    @Value("\${zynveta.blockchain.rpc-url}") private val rpcUrl: String,
    @Value("\${zynveta.blockchain.chain-id}") private val chainId: Long,
    @Value("\${zynveta.blockchain.contract-address}") private val contractAddress: String,
    @Value("\${zynveta.blockchain.relayer-private-key}") private val relayerPrivateKey: String,
    @Value("\${zynveta.blockchain.explorer-tx-base-url}") private val explorerBaseUrl: String
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "\${zynveta.blockchain.anchor-cron}")
    fun scheduledAnchorAllShops() {
        shopRepository.findAll().forEach { shop ->
            val id = shop.id ?: return@forEach
            runCatching { anchorPendingBatchForShop(id) }
                .onFailure { ex -> log.warn("Scheduled anchor skipped for shop {}: {}", shop.shopCode, ex.message) }
        }
    }

    @Transactional
    fun anchorPendingBatchForShop(shopId: UUID): AnchorResponse {
        val shop = shopRepository.findById(shopId)
            .orElseThrow { IllegalArgumentException("Shop $shopId not found") }

        val pending = txRepository.findByShopIdAndBlockchainTxHashIsNullOrderByTimestampMillisAsc(shopId)
        require(pending.isNotEmpty()) { "No unanchored transactions for shop ${shop.shopCode}" }

        val merkleHex = HashChainVerifier.computeMerkleRoot(pending.map { it.currentHash })
        val totalSalesKes = pending.filter { it.intent == "SALE" }.sumOf { it.totalAmountKes }
        val totalDeniKes = pending.sumOf { it.balanceDueKes }

        val txHash = if (blockchainEnabled && contractAddress.isNotBlank() && relayerPrivateKey.isNotBlank()) {
            submitOnChainAnchor(
                shopId = shopId.toString(),
                merkleRootHex = merkleHex,
                txCount = pending.size,
                totalSalesKes = totalSalesKes,
                totalDeniKes = totalDeniKes
            )
        } else {
            throw IllegalStateException(
                "Blockchain relayer is disabled or missing DUKA_AUDIT_LEDGER_ADDRESS / RELAYER_PRIVATE_KEY"
            )
        }

        val explorerUrl = "$explorerBaseUrl$txHash"
        val batch = batchRepository.save(
            AnchorBatchEntity(
                shop = shop,
                merkleRoot = "0x$merkleHex",
                txCount = pending.size,
                totalSalesKes = totalSalesKes,
                totalDeniKes = totalDeniKes,
                blockchainTxHash = txHash,
                explorerUrl = explorerUrl
            )
        )

        pending.forEach { tx ->
            tx.merkleRoot = "0x$merkleHex"
            tx.blockchainTxHash = txHash
        }
        txRepository.saveAll(pending)

        return AnchorResponse(
            batchId = batch.id.toString(),
            merkleRoot = batch.merkleRoot,
            txCount = batch.txCount,
            blockchainTxHash = txHash,
            explorerUrl = explorerUrl
        )
    }

    private fun submitOnChainAnchor(
        shopId: String,
        merkleRootHex: String,
        txCount: Int,
        totalSalesKes: Long,
        totalDeniKes: Long
    ): String {
        val web3j = Web3j.build(HttpService(rpcUrl))
        val credentials = Credentials.create(relayerPrivateKey)
        val txManager = RawTransactionManager(web3j, credentials, chainId)

        val shopIdHashBytes = Hash.sha3(shopId.toByteArray(Charsets.UTF_8))
        val merkleBytes = Numeric.hexStringToByteArray(merkleRootHex)

        val function = Function(
            "anchorBatch",
            listOf(
                Bytes32(shopIdHashBytes),
                Bytes32(merkleBytes),
                Uint256(BigInteger.valueOf(txCount.toLong())),
                Uint256(BigInteger.valueOf(totalSalesKes)),
                Uint256(BigInteger.valueOf(totalDeniKes))
            ),
            emptyList()
        )
        val encoded = FunctionEncoder.encode(function)
        val gasProvider = DefaultGasProvider()
        val response = txManager.sendTransaction(
            gasProvider.gasPrice,
            gasProvider.gasLimit,
            contractAddress,
            encoded,
            BigInteger.ZERO
        )
        if (response.hasError()) {
            throw IllegalStateException("EVM anchor failed: ${response.error.message}")
        }
        return response.transactionHash
    }

    @Transactional(readOnly = true)
    fun buildPublicCreditProof(shopCode: String): PublicCreditProofResponse {
        val shop = shopRepository.findByShopCodeIgnoreCase(shopCode)
            .orElseThrow { NoSuchElementException("Shop $shopCode not found") }
        val txs = txRepository.findByShopIdOrderByTimestampMillisAsc(shop.id!!)
        val batches = batchRepository.findByShopIdOrderByAnchoredAtDesc(shop.id!!)

        val totalSales = txs.filter { it.intent == "SALE" }.sumOf { it.totalAmountKes }
        val totalDeniIssued = txs.filter { it.intent == "SALE" }.sumOf { it.balanceDueKes }
        val totalRepaid = txs.filter { it.intent == "CREDIT_PAYMENT" }.sumOf { it.amountPaidKes }
        val ratio = if (totalDeniIssued <= 0L) 100
        else ((totalRepaid.toDouble() / totalDeniIssued.toDouble()) * 100.0).toInt().coerceIn(0, 100)

        val latestBatch = batches.firstOrNull()
        return PublicCreditProofResponse(
            shopCode = shop.shopCode,
            shopName = shop.name,
            totalVerifiedSalesKes = totalSales,
            totalDeniIssuedKes = totalDeniIssued,
            deniRepaymentRatioPercent = ratio,
            anchoredBatchCount = batches.size,
            latestMerkleRoot = latestBatch?.merkleRoot,
            latestBlockchainTxHash = latestBatch?.blockchainTxHash,
            explorerUrl = latestBatch?.explorerUrl
        )
    }
}
