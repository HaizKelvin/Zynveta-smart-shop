package com.example.data.repository

import com.example.data.ai.GeminiInsightsGenerator
import com.example.data.ai.GeminiTransactionParser
import com.example.data.local.AuditBatchEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.RegisteredShopEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserAccountEntity
import com.example.data.local.ZynvetaDatabase
import com.example.data.preferences.ShopPreferences
import com.example.data.remote.AuthLoginRequest
import com.example.data.remote.BackendClientFactory
import com.example.data.remote.RegisterShopApiRequest
import com.example.data.remote.SyncBatchRequest
import com.example.data.remote.SyncTransactionPayload
import com.example.domain.AuthSession
import com.example.domain.ChainVerificationReport
import com.example.domain.HashChainEngine
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedTransaction
import com.example.domain.PaymentStatus
import com.example.domain.ShopInsightsReport
import com.example.domain.ShopSettings
import com.example.domain.SyncStatus
import com.example.domain.TransactionIntent
import com.example.util.AuthSecurity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface SyncResult {
    data class Success(val syncedCount: Int, val merkleRoot: String, val remoteBacked: Boolean) : SyncResult
    data class Message(val text: String) : SyncResult
    data class Error(val message: String) : SyncResult
}

sealed interface AuthResult {
    data class Success(val session: AuthSession, val needsShopRegistration: Boolean) : AuthResult
    data class Error(val message: String) : AuthResult
}

class ZynvetaRepository(
    private val database: ZynvetaDatabase,
    private val preferences: ShopPreferences,
    private val geminiParser: GeminiTransactionParser = GeminiTransactionParser(),
    private val insightsGenerator: GeminiInsightsGenerator = GeminiInsightsGenerator()
) {
    private val productDao = database.productDao()
    private val customerDao = database.customerDao()
    private val txDao = database.transactionDao()
    private val batchDao = database.auditBatchDao()
    private val authDao = database.authDao()

    val products: Flow<List<ProductEntity>> = productDao.observeAllProducts()
    val customers: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    val transactions: Flow<List<TransactionEntity>> = txDao.observeAllTransactions()
    val auditBatches: Flow<List<AuditBatchEntity>> = batchDao.observeAllBatches()
    val shopSettings: Flow<ShopSettings> = preferences.settingsFlow
    val authSession: Flow<AuthSession> = preferences.authSessionFlow
    val allRegisteredShops: Flow<List<RegisteredShopEntity>> = authDao.observeAllShops()
    val biometricEnabled: Flow<Boolean> = preferences.biometricEnabledFlow
    val biometricSavedEmail: Flow<String> = preferences.biometricSavedEmailFlow

    suspend fun signUp(
        fullName: String,
        phoneOrEmail: String,
        pinOrPassword: String
    ): AuthResult {
        val cleanedName = fullName.trim()
        val cleanedId = phoneOrEmail.trim()
        if (cleanedName.length < 2) {
            return AuthResult.Error("Please enter your full name.")
        }
        if (!AuthSecurity.isValidIdentifier(cleanedId)) {
            return AuthResult.Error("Enter a valid email or phone number.")
        }
        if (pinOrPassword.length < 4) {
            return AuthResult.Error("Use at least 4 characters for your password.")
        }
        val existing = authDao.findUserByIdentifier(cleanedId)
        if (existing != null) {
            return AuthResult.Error("An account with this email already exists. Please log in.")
        }
        val salt = AuthSecurity.generateSaltHex()
        val hash = AuthSecurity.hashSecret(pinOrPassword, salt)
        val userId = authDao.insertUser(
            UserAccountEntity(
                fullName = cleanedName,
                phoneOrEmail = cleanedId,
                passwordSalt = salt,
                passwordHash = hash
            )
        )
        val session = AuthSession(
            isLoggedIn = true,
            userId = userId,
            fullName = cleanedName,
            contact = cleanedId,
            activeShopId = 0L
        )
        preferences.setAuthSession(userId, cleanedName, cleanedId, activeShopId = 0L)
        return AuthResult.Success(session, needsShopRegistration = true)
    }

    suspend fun login(
        phoneOrEmail: String,
        pinOrPassword: String
    ): AuthResult {
        val cleanedId = phoneOrEmail.trim()
        if (cleanedId.isEmpty() || pinOrPassword.isEmpty()) {
            return AuthResult.Error("Enter your email and password to continue.")
        }
        val user = authDao.findUserByIdentifier(cleanedId)
            ?: return AuthResult.Error("No account found for $cleanedId. Create an account first.")
        if (!AuthSecurity.verifySecret(pinOrPassword, user.passwordSalt, user.passwordHash)) {
            return AuthResult.Error("Incorrect password. Please try again.")
        }

        // Optionally refresh backend JWT if a Spring Boot backend URL is configured
        val settings = preferences.getSettings()
        val api = BackendClientFactory.create(settings.backendBaseUrl)
        if (api != null) {
            runCatching {
                val remote = api.login(AuthLoginRequest(cleanedId, pinOrPassword))
                preferences.updateBackendSettings(
                    shopName = remote.shopName,
                    ownerName = user.fullName,
                    shopCode = remote.shopCode,
                    backendBaseUrl = settings.backendBaseUrl,
                    authToken = remote.accessToken
                )
            }
        }

        val shops = authDao.getShopsForUser(user.id)
        val firstShop = shops.firstOrNull()
        val activeShopId = firstShop?.id ?: 0L
        val session = AuthSession(
            isLoggedIn = true,
            userId = user.id,
            fullName = user.fullName,
            contact = user.phoneOrEmail,
            activeShopId = activeShopId
        )
        preferences.setAuthSession(user.id, user.fullName, user.phoneOrEmail, activeShopId)
        if (firstShop != null) {
            preferences.setActiveShop(
                shopId = firstShop.id,
                shopName = firstShop.businessName,
                ownerName = firstShop.ownerName,
                shopCode = firstShop.shopCode
            )
        }
        return AuthResult.Success(session, needsShopRegistration = firstShop == null)
    }

    suspend fun verifyAccountForReset(emailOrPhone: String): Result<String> {
        val cleaned = emailOrPhone.trim()
        if (!AuthSecurity.isValidIdentifier(cleaned)) {
            return Result.failure(IllegalArgumentException("Enter a valid email or phone number."))
        }
        val user = authDao.findUserByIdentifier(cleaned)
            ?: return Result.failure(IllegalArgumentException("No account found for $cleaned."))
        return Result.success(user.phoneOrEmail)
    }

    suspend fun resetPassword(
        emailOrPhone: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> {
        val cleaned = emailOrPhone.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your account email."))
        }
        if (newPassword.length < 4) {
            return Result.failure(IllegalArgumentException("Use at least 4 characters for your new password."))
        }
        if (newPassword != confirmPassword) {
            return Result.failure(IllegalArgumentException("Passwords do not match."))
        }
        val user = authDao.findUserByIdentifier(cleaned)
            ?: return Result.failure(IllegalArgumentException("No account found for $cleaned."))
        val newSalt = AuthSecurity.generateSaltHex()
        val newHash = AuthSecurity.hashSecret(newPassword, newSalt)
        authDao.updatePassword(user.id, newSalt, newHash)
        return Result.success(Unit)
    }

    suspend fun signInWithGoogle(
        fullName: String,
        email: String
    ): AuthResult {
        val cleanedEmail = email.trim()
        if (cleanedEmail.isBlank()) {
            return AuthResult.Error("Google account did not return an email address.")
        }
        val safeName = fullName.trim().ifBlank { cleanedEmail.substringBefore("@") }
        val existing = authDao.findUserByIdentifier(cleanedEmail)
        val user = if (existing != null) {
            existing
        } else {
            val randomSalt = AuthSecurity.generateSaltHex()
            val randomSecret = AuthSecurity.generateSaltHex(24)
            val newId = authDao.insertUser(
                UserAccountEntity(
                    fullName = safeName,
                    phoneOrEmail = cleanedEmail,
                    passwordSalt = randomSalt,
                    passwordHash = AuthSecurity.hashSecret(randomSecret, randomSalt)
                )
            )
            UserAccountEntity(
                id = newId,
                fullName = safeName,
                phoneOrEmail = cleanedEmail,
                passwordSalt = randomSalt,
                passwordHash = AuthSecurity.hashSecret(randomSecret, randomSalt)
            )
        }
        val shops = authDao.getShopsForUser(user.id)
        val firstShop = shops.firstOrNull()
        val activeShopId = firstShop?.id ?: 0L
        val session = AuthSession(
            isLoggedIn = true,
            userId = user.id,
            fullName = user.fullName,
            contact = user.phoneOrEmail,
            activeShopId = activeShopId
        )
        preferences.setAuthSession(user.id, user.fullName, user.phoneOrEmail, activeShopId)
        if (firstShop != null) {
            preferences.setActiveShop(
                shopId = firstShop.id,
                shopName = firstShop.businessName,
                ownerName = firstShop.ownerName,
                shopCode = firstShop.shopCode
            )
        }
        return AuthResult.Success(session, needsShopRegistration = firstShop == null)
    }

    suspend fun registerShop(
        ownerUserId: Long,
        businessName: String,
        category: String,
        county: String,
        ownerName: String,
        phoneNumber: String,
        tillOrPaybill: String,
        registrationNumber: String,
        desiredCode: String
    ): RegisteredShopEntity {
        val code = desiredCode.trim().uppercase().ifBlank {
            AuthSecurity.generateShopCode(county, businessName)
        }
        val entity = RegisteredShopEntity(
            ownerUserId = ownerUserId,
            shopCode = code,
            businessName = businessName.trim(),
            category = category.trim().ifBlank { "General Duka" },
            county = county.trim().ifBlank { "Nairobi" },
            ownerName = ownerName.trim().ifBlank { "Shop Owner" },
            phoneNumber = phoneNumber.trim(),
            tillOrPaybill = tillOrPaybill.trim(),
            registrationNumber = registrationNumber.trim()
        )
        val id = authDao.insertShop(entity)
        val saved = entity.copy(id = id)

        // Optionally sync registration to configured Spring Boot backend
        val settings = preferences.getSettings()
        val api = BackendClientFactory.create(settings.backendBaseUrl)
        if (api != null && phoneNumber.isNotBlank()) {
            runCatching {
                val remote = api.register(
                    RegisterShopApiRequest(
                        shopName = saved.businessName,
                        ownerName = saved.ownerName,
                        phoneNumber = saved.phoneNumber,
                        pin = "1234"
                    )
                )
                preferences.updateBackendSettings(
                    shopName = saved.businessName,
                    ownerName = saved.ownerName,
                    shopCode = remote.shopCode,
                    backendBaseUrl = settings.backendBaseUrl,
                    authToken = remote.accessToken
                )
            }
        }

        preferences.setActiveShop(saved.id, saved.businessName, saved.ownerName, saved.shopCode)
        return saved
    }

    suspend fun switchActiveShop(shop: RegisteredShopEntity) {
        preferences.setActiveShop(shop.id, shop.businessName, shop.ownerName, shop.shopCode)
    }

    suspend fun logout() {
        preferences.clearSession()
    }

    suspend fun setBiometricEnabled(enabled: Boolean, userId: Long, email: String) {
        preferences.setBiometricEnrollment(
            enabled = enabled,
            userId = userId,
            email = email
        )
    }

    suspend fun unlockWithBiometric(): AuthResult {
        val savedUserId = preferences.getBiometricUserId()
            ?: return AuthResult.Error("Fingerprint login is not set up on this device yet.")
        val user = authDao.findUserById(savedUserId)
            ?: return AuthResult.Error("Saved account could not be found. Please log in with email or Google.")
        val shops = authDao.getShopsForUser(user.id)
        val firstShop = shops.firstOrNull()
        val activeShopId = firstShop?.id ?: 0L
        val session = AuthSession(
            isLoggedIn = true,
            userId = user.id,
            fullName = user.fullName,
            contact = user.phoneOrEmail,
            activeShopId = activeShopId
        )
        preferences.setAuthSession(user.id, user.fullName, user.phoneOrEmail, activeShopId)
        if (firstShop != null) {
            preferences.setActiveShop(
                shopId = firstShop.id,
                shopName = firstShop.businessName,
                ownerName = firstShop.ownerName,
                shopCode = firstShop.shopCode
            )
        }
        return AuthResult.Success(session, needsShopRegistration = firstShop == null)
    }

    suspend fun generateBusinessInsights(
        shopName: String,
        shopCategory: String,
        onStreamChunk: (String) -> Unit
    ): ShopInsightsReport {
        val inventory = productDao.getAllProducts()
        val customerList = customerDao.getAllCustomers()
        val txList = txDao.getAllAscending().reversed()
        return insightsGenerator.generateInsights(
            shopName = shopName,
            shopCategory = shopCategory,
            products = inventory,
            customers = customerList,
            transactions = txList,
            onStreamChunk = onStreamChunk
        )
    }

    suspend fun askAiAdvisor(
        question: String,
        shopName: String,
        shopCategory: String,
        onStreamChunk: (String) -> Unit
    ): String {
        val inventory = productDao.getAllProducts()
        val customerList = customerDao.getAllCustomers()
        val txList = txDao.getAllAscending().reversed()
        return insightsGenerator.askAdvisor(
            question = question,
            shopName = shopName,
            shopCategory = shopCategory,
            products = inventory,
            customers = customerList,
            transactions = txList,
            onStreamChunk = onStreamChunk
        )
    }

    suspend fun parseVoiceOrText(
        transcript: String,
        onStreamChunk: (String) -> Unit
    ): ParsedTransaction {
        val inventory = productDao.getAllProducts()
        val customerList = customerDao.getAllCustomers()
        return geminiParser.parseTranscript(
            transcript = transcript,
            inventory = inventory,
            customers = customerList,
            onStreamChunk = onStreamChunk
        )
    }

    suspend fun commitTransaction(parsed: ParsedTransaction): TransactionEntity {
        val now = System.currentTimeMillis()
        val latest = txDao.getLatestTransaction()
        val prevHash = latest?.currentHash ?: HashChainEngine.GENESIS_HASH

        // Resolve or create customer if named
        var customerId: Long? = null
        var customerName = parsed.customerName?.trim()?.takeIf { it.isNotEmpty() }
        if (customerName != null) {
            val existing = customerDao.findByName(customerName)
            if (existing != null) {
                customerId = existing.id
                customerName = existing.name
                when (parsed.intent) {
                    TransactionIntent.SALE -> {
                        if (parsed.balanceDueKes > 0L) {
                            customerDao.updateCustomer(
                                existing.copy(
                                    totalCreditIssuedKes = existing.totalCreditIssuedKes + parsed.balanceDueKes,
                                    balanceDueKes = existing.balanceDueKes + parsed.balanceDueKes,
                                    lastActivityMillis = now
                                )
                            )
                        } else {
                            customerDao.updateCustomer(existing.copy(lastActivityMillis = now))
                        }
                    }
                    TransactionIntent.CREDIT_PAYMENT -> {
                        val paid = parsed.amountPaidKes.coerceAtLeast(parsed.totalAmountKes)
                        customerDao.updateCustomer(
                            existing.copy(
                                totalRepaidKes = existing.totalRepaidKes + paid,
                                balanceDueKes = (existing.balanceDueKes - paid).coerceAtLeast(0L),
                                lastActivityMillis = now
                            )
                        )
                    }
                    else -> Unit
                }
            } else if (parsed.balanceDueKes > 0L || parsed.intent == TransactionIntent.CREDIT_PAYMENT) {
                val createdId = customerDao.insertCustomer(
                    CustomerEntity(
                        name = customerName,
                        phoneNumber = "+254700000000",
                        totalCreditIssuedKes = if (parsed.intent == TransactionIntent.SALE) parsed.balanceDueKes else 0L,
                        totalRepaidKes = if (parsed.intent == TransactionIntent.CREDIT_PAYMENT) parsed.amountPaidKes else 0L,
                        balanceDueKes = if (parsed.intent == TransactionIntent.SALE) parsed.balanceDueKes else 0L,
                        lastActivityMillis = now
                    )
                )
                customerId = createdId
            }
        }

        // Update stock levels for SALE and RESTOCK
        for (item in parsed.items) {
            val match = productDao.findByExactName(item.name)
                ?: productDao.findBestMatch(item.name.split(" ").firstOrNull().orEmpty())
            if (match != null) {
                val updatedQty = when (parsed.intent) {
                    TransactionIntent.SALE -> (match.stockQty - item.quantity).coerceAtLeast(0.0)
                    TransactionIntent.RESTOCK -> match.stockQty + item.quantity
                    else -> match.stockQty
                }
                productDao.updateProduct(match.copy(stockQty = updatedQty, updatedAtMillis = now))
            }
        }

        val itemsJson = encodeItemsJson(parsed.items)
        val totalKes = when (parsed.intent) {
            TransactionIntent.CREDIT_PAYMENT -> parsed.amountPaidKes.coerceAtLeast(parsed.totalAmountKes)
            else -> parsed.totalAmountKes.coerceAtLeast(parsed.amountPaidKes + parsed.balanceDueKes)
        }
        val currentHash = HashChainEngine.computeTransactionHash(
            previousHash = prevHash,
            timestampMillis = now,
            totalAmountKes = totalKes,
            itemsJson = itemsJson,
            customerId = customerId?.toString()
        )

        val summary = parsed.notes.ifBlank {
            parsed.items.joinToString(", ") {
                val qtyLabel = if (it.quantity % 1.0 == 0.0) it.quantity.toLong().toString() else it.quantity.toString()
                "${qtyLabel}x ${it.name}"
            }.ifBlank { parsed.intent.label }
        }

        val entity = TransactionEntity(
            clientTxUuid = UUID.randomUUID().toString(),
            intent = parsed.intent.name,
            paymentStatus = parsed.paymentStatus.name,
            totalAmountKes = totalKes,
            amountPaidKes = parsed.amountPaidKes,
            balanceDueKes = parsed.balanceDueKes,
            customerId = customerId,
            customerName = customerName,
            summary = summary,
            itemsJson = itemsJson,
            rawTranscript = parsed.rawTranscript,
            timestampMillis = now,
            previousHash = prevHash,
            currentHash = currentHash,
            syncStatus = SyncStatus.PENDING.name
        )
        val insertedId = txDao.insertTransaction(entity)
        return entity.copy(id = insertedId)
    }

    suspend fun recordDeniRepayment(customer: CustomerEntity, amountKes: Long, method: String) {
        val safeAmount = amountKes.coerceAtLeast(1L)
        commitTransaction(
            ParsedTransaction(
                intent = TransactionIntent.CREDIT_PAYMENT,
                items = listOf(
                    ParsedLineItem(
                        name = "Deni repayment ($method)",
                        quantity = 1.0,
                        unit = "payment",
                        unitPriceKes = safeAmount,
                        lineTotalKes = safeAmount
                    )
                ),
                paymentStatus = PaymentStatus.PAID,
                totalAmountKes = safeAmount,
                amountPaidKes = safeAmount,
                balanceDueKes = 0L,
                customerName = customer.name,
                notes = "Deni repayment via $method",
                clarificationNeeded = null,
                rawTranscript = "${customer.name} paid KES $safeAmount via $method",
                sourceLabel = "Direct Entry"
            )
        )
    }

    suspend fun verifyLocalChain(): ChainVerificationReport {
        val ascending = txDao.getAllAscending()
        return HashChainEngine.verifyChain(ascending)
    }

    suspend fun upsertProduct(product: ProductEntity) {
        productDao.insertProduct(product.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun adjustStock(product: ProductEntity, delta: Double) {
        val newQty = (product.stockQty + delta).coerceAtLeast(0.0)
        productDao.updateProduct(product.copy(stockQty = newQty, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun upsertCustomer(name: String, phoneNumber: String, openingBalanceKes: Long) {
        customerDao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phoneNumber = phoneNumber.trim(),
                totalCreditIssuedKes = openingBalanceKes.coerceAtLeast(0L),
                totalRepaidKes = 0L,
                balanceDueKes = openingBalanceKes.coerceAtLeast(0L),
                lastActivityMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveBackendSettings(
        shopName: String,
        ownerName: String,
        shopCode: String,
        backendBaseUrl: String,
        authToken: String
    ) {
        preferences.updateBackendSettings(shopName, ownerName, shopCode, backendBaseUrl, authToken)
    }

    /**
     * Syncs PENDING transactions to the Spring Boot backend if a URL is configured.
     * When running offline without a backend server URL, creates a verified local
     * Merkle snapshot batch so the audit trail remains inspectable.
     */
    suspend fun syncPendingTransactions(): SyncResult {
        val pending = txDao.getPendingTransactions()
        if (pending.isEmpty()) {
            return SyncResult.Message("All ledger transactions are already synced.")
        }

        val settings = preferences.getSettings()
        val api = BackendClientFactory.create(settings.backendBaseUrl)

        return if (api != null) {
            try {
                val bearer = if (settings.authToken.startsWith("Bearer ")) {
                    settings.authToken
                } else {
                    "Bearer ${settings.authToken}"
                }
                val request = SyncBatchRequest(
                    shopCode = settings.shopCode,
                    transactions = pending.map { tx ->
                        SyncTransactionPayload(
                            clientTxUuid = tx.clientTxUuid,
                            intent = tx.intent,
                            paymentStatus = tx.paymentStatus,
                            totalAmountKes = tx.totalAmountKes,
                            amountPaidKes = tx.amountPaidKes,
                            balanceDueKes = tx.balanceDueKes,
                            customerId = tx.customerId?.toString(),
                            customerName = tx.customerName,
                            summary = tx.summary,
                            itemsJson = tx.itemsJson,
                            rawTranscript = tx.rawTranscript,
                            timestampMillis = tx.timestampMillis,
                            previousHash = tx.previousHash,
                            currentHash = tx.currentHash
                        )
                    }
                )
                val response = api.syncBatch(bearer, request)
                val now = System.currentTimeMillis()
                if (response.acceptedUuids.isNotEmpty()) {
                    val status = if (!response.blockchainTxHash.isNullOrBlank()) {
                        SyncStatus.ANCHORED.name
                    } else {
                        SyncStatus.SYNCED.name
                    }
                    txDao.updateSyncProof(
                        uuids = response.acceptedUuids,
                        status = status,
                        merkleRoot = response.merkleRoot,
                        txHash = response.blockchainTxHash
                    )
                    if (!response.merkleRoot.isNullOrBlank()) {
                        batchDao.insertBatch(
                            AuditBatchEntity(
                                merkleRoot = response.merkleRoot,
                                txCount = response.acceptedUuids.size,
                                totalSalesKes = pending
                                    .filter { it.intent == TransactionIntent.SALE.name }
                                    .sumOf { it.totalAmountKes },
                                totalDeniKes = pending.sumOf { it.balanceDueKes },
                                anchoredAtMillis = now,
                                networkName = "Cloud Backup",
                                blockchainTxHash = response.blockchainTxHash ?: "cloud-backup"
                            )
                        )
                    }
                    preferences.updateLastSynced(now)
                }
                SyncResult.Success(
                    syncedCount = response.acceptedUuids.size,
                    merkleRoot = response.merkleRoot.orEmpty(),
                    remoteBacked = true
                )
            } catch (e: Exception) {
                SyncResult.Error("Backup failed: ${e.localizedMessage ?: "Unreachable server"}")
            }
        } else {
            val localMerkle = HashChainEngine.computeMerkleRoot(pending.map { it.currentHash })
            val now = System.currentTimeMillis()
            batchDao.insertBatch(
                AuditBatchEntity(
                    merkleRoot = localMerkle,
                    txCount = pending.size,
                    totalSalesKes = pending
                        .filter { it.intent == TransactionIntent.SALE.name }
                        .sumOf { it.totalAmountKes },
                    totalDeniKes = pending.sumOf { it.balanceDueKes },
                    anchoredAtMillis = now,
                    networkName = "Device Backup",
                    blockchainTxHash = "backup-${localMerkle.take(8).uppercase()}"
                )
            )
            txDao.updateSyncProof(
                uuids = pending.map { it.clientTxUuid },
                status = SyncStatus.SYNCED.name,
                merkleRoot = localMerkle,
                txHash = "seal-${localMerkle.take(10).uppercase()}"
            )
            preferences.updateLastSynced(now)
            SyncResult.Success(
                syncedCount = pending.size,
                merkleRoot = localMerkle,
                remoteBacked = false
            )
        }
    }

    private fun encodeItemsJson(items: List<ParsedLineItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("qty", item.quantity)
                    put("unit", item.unit)
                    put("unitPriceKes", item.unitPriceKes)
                }
            )
        }
        return array.toString()
    }
}
