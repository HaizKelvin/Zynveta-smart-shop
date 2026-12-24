package com.zynveta.repository

import com.zynveta.domain.AnchorBatchEntity
import com.zynveta.domain.LedgerTransactionEntity
import com.zynveta.domain.ShopEntity
import com.zynveta.domain.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional
import java.util.UUID

interface ShopRepository : JpaRepository<ShopEntity, UUID> {
    fun findByShopCodeIgnoreCase(shopCode: String): Optional<ShopEntity>
}

interface UserRepository : JpaRepository<UserEntity, UUID> {
    fun findByPhoneNumber(phoneNumber: String): Optional<UserEntity>
}

interface LedgerTransactionRepository : JpaRepository<LedgerTransactionEntity, UUID> {
    fun findByShopIdOrderByTimestampMillisAsc(shopId: UUID): List<LedgerTransactionEntity>
    fun findTopByShopIdOrderByTimestampMillisDesc(shopId: UUID): Optional<LedgerTransactionEntity>
    fun findByShopIdAndBlockchainTxHashIsNullOrderByTimestampMillisAsc(shopId: UUID): List<LedgerTransactionEntity>
    fun existsByClientTxUuid(clientTxUuid: String): Boolean
}

interface AnchorBatchRepository : JpaRepository<AnchorBatchEntity, UUID> {
    fun findByShopIdOrderByAnchoredAtDesc(shopId: UUID): List<AnchorBatchEntity>
}
