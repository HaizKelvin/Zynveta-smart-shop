package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByExactName(name: String): ProductEntity?

    @Query("SELECT * FROM products WHERE LOWER(name) LIKE '%' || LOWER(:query) || '%' LIMIT 1")
    suspend fun findBestMatch(query: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY balanceDueKes DESC, name ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY balanceDueKes DESC, name ASC")
    suspend fun getAllCustomers(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE LOWER(name) LIKE '%' || LOWER(:name) || '%' LIMIT 1")
    suspend fun findByName(name: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun count(): Int
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis ASC, id ASC")
    suspend fun getAllAscending(): List<TransactionEntity>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC LIMIT 1")
    suspend fun getLatestTransaction(): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE syncStatus = 'PENDING' ORDER BY timestampMillis ASC, id ASC")
    suspend fun getPendingTransactions(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Query(
        "UPDATE transactions SET syncStatus = :status, merkleRoot = :merkleRoot, blockchainTxHash = :txHash " +
            "WHERE clientTxUuid IN (:uuids)"
    )
    suspend fun updateSyncProof(
        uuids: List<String>,
        status: String,
        merkleRoot: String?,
        txHash: String?
    )

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int
}

@Dao
interface AuditBatchDao {
    @Query("SELECT * FROM audit_batches ORDER BY anchoredAtMillis DESC")
    fun observeAllBatches(): Flow<List<AuditBatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: AuditBatchEntity): Long

    @Query("SELECT COUNT(*) FROM audit_batches")
    suspend fun count(): Int
}

@Dao
interface AuthDao {
    @Query("SELECT * FROM user_accounts WHERE LOWER(phoneOrEmail) = LOWER(:identifier) LIMIT 1")
    suspend fun findUserByIdentifier(identifier: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
    suspend fun findUserById(id: Long): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserAccountEntity): Long

    @Query("UPDATE user_accounts SET passwordSalt = :salt, passwordHash = :hash WHERE id = :userId")
    suspend fun updatePassword(userId: Long, salt: String, hash: String)

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun userCount(): Int

    @Query("SELECT * FROM registered_shops WHERE ownerUserId = :userId ORDER BY createdAtMillis ASC")
    fun observeShopsForUser(userId: Long): Flow<List<RegisteredShopEntity>>

    @Query("SELECT * FROM registered_shops ORDER BY createdAtMillis ASC")
    fun observeAllShops(): Flow<List<RegisteredShopEntity>>

    @Query("SELECT * FROM registered_shops WHERE ownerUserId = :userId ORDER BY createdAtMillis ASC")
    suspend fun getShopsForUser(userId: Long): List<RegisteredShopEntity>

    @Query("SELECT * FROM registered_shops WHERE id = :shopId LIMIT 1")
    suspend fun getShopById(shopId: Long): RegisteredShopEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShop(shop: RegisteredShopEntity): Long

    @Update
    suspend fun updateShop(shop: RegisteredShopEntity)

    @Query("SELECT COUNT(*) FROM registered_shops")
    suspend fun shopCount(): Int
}
