package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuditBatchEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DatabaseSeeder
import com.example.data.local.ProductEntity
import com.example.data.local.RegisteredShopEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.ZynvetaDatabase
import com.example.data.preferences.ShopPreferences
import com.example.data.repository.AuthResult
import com.example.data.repository.SyncResult
import com.example.data.repository.ZynvetaRepository
import com.example.domain.AiAskUiState
import com.example.domain.AiInsightsUiState
import com.example.domain.AiParseState
import com.example.domain.AuthSession
import com.example.domain.ChainVerificationReport
import com.example.domain.DailySalesPoint
import com.example.domain.HashChainEngine
import com.example.domain.ParsedTransaction
import com.example.domain.PassportSummary
import com.example.domain.ShopSettings
import com.example.domain.SyncStatus
import com.example.domain.TransactionIntent
import com.example.worker.LedgerSyncWorker
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private const val TAG = "ZynvetaViewModel"

data class DashboardMetrics(
    val cashSalesTodayKes: Long = 0L,
    val totalDeniOwedKes: Long = 0L,
    val lowStockCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val totalEntries: Int = 0,
    val latestHash: String = HashChainEngine.GENESIS_HASH
)

sealed interface ResetPasswordUiState {
    data object EnterEmail : ResetPasswordUiState
    data class CreateNewPassword(val email: String) : ResetPasswordUiState
    data class Success(val email: String) : ResetPasswordUiState
}

class ZynvetaViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ZynvetaDatabase.getInstance(application)
    private val preferences = ShopPreferences(application)
    private val repository = ZynvetaRepository(database, preferences)

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditBatches: StateFlow<List<AuditBatchEntity>> = repository.auditBatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopSettings: StateFlow<ShopSettings> = repository.shopSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings())

    val authSession: StateFlow<AuthSession> = repository.authSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthSession())

    val registeredShops: StateFlow<List<RegisteredShopEntity>> = repository.allRegisteredShops
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val biometricEnabled: StateFlow<Boolean> = repository.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val biometricSavedEmail: StateFlow<String> = repository.biometricSavedEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val weeklySalesPoints: StateFlow<List<DailySalesPoint>> = combine(transactions) { arr ->
        val txList = arr.first()
        val dayLabelFormat = SimpleDateFormat("EEE", Locale.US)
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (6 downTo 0).map { daysAgo ->
            val start = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }.timeInMillis
            val end = start + 86_400_000L
            val dayTxs = txList.filter { it.timestampMillis in start until end }
            val sales = dayTxs
                .filter { it.intent == TransactionIntent.SALE.name }
                .sumOf { it.totalAmountKes }
            val cash = dayTxs
                .filter { it.intent == TransactionIntent.SALE.name || it.intent == TransactionIntent.CREDIT_PAYMENT.name }
                .sumOf { it.amountPaidKes }
            DailySalesPoint(
                label = if (daysAgo == 0) "Today" else dayLabelFormat.format(start),
                salesKes = sales,
                cashCollectedKes = cash,
                isToday = daysAgo == 0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moneyFlowTotals: StateFlow<Triple<Long, Long, Long>> = combine(transactions) { arr ->
        val txList = arr.first()
        val cashIn = txList
            .filter { it.intent == TransactionIntent.SALE.name || it.intent == TransactionIntent.CREDIT_PAYMENT.name }
            .sumOf { it.amountPaidKes }
        val deniOut = txList
            .filter { it.intent == TransactionIntent.SALE.name }
            .sumOf { it.balanceDueKes }
        val expenses = txList
            .filter { it.intent == TransactionIntent.EXPENSE.name }
            .sumOf { it.totalAmountKes }
        Triple(cashIn, deniOut, expenses)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple(0L, 0L, 0L))

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        products,
        customers,
        transactions
    ) { productList, customerList, txList ->
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val cashToday = txList
            .filter {
                it.timestampMillis >= startOfDay &&
                    (it.intent == TransactionIntent.SALE.name || it.intent == TransactionIntent.CREDIT_PAYMENT.name)
            }
            .sumOf { it.amountPaidKes }

        DashboardMetrics(
            cashSalesTodayKes = cashToday,
            totalDeniOwedKes = customerList.sumOf { it.balanceDueKes },
            lowStockCount = productList.count { it.isLowStock },
            pendingSyncCount = txList.count { it.syncStatus == SyncStatus.PENDING.name },
            totalEntries = txList.size,
            latestHash = txList.firstOrNull()?.currentHash ?: HashChainEngine.GENESIS_HASH
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val passportSummary: StateFlow<PassportSummary> = combine(
        shopSettings,
        customers,
        transactions,
        auditBatches
    ) { settings, customerList, txList, batchList ->
        val totalRevenue = txList
            .filter { it.intent == TransactionIntent.SALE.name }
            .sumOf { it.totalAmountKes }
        val cashCollected = txList
            .filter { it.intent == TransactionIntent.SALE.name || it.intent == TransactionIntent.CREDIT_PAYMENT.name }
            .sumOf { it.amountPaidKes }
        val totalIssued = customerList.sumOf { it.totalCreditIssuedKes }
        val totalRepaid = customerList.sumOf { it.totalRepaidKes }
        val outstanding = customerList.sumOf { it.balanceDueKes }
        val ratio = if (totalIssued <= 0L) 100
        else ((totalRepaid.toDouble() / totalIssued.toDouble()) * 100.0).toInt().coerceIn(0, 100)

        val tier = when {
            ratio >= 85 && txList.size >= 5 -> "Tier A • Strong"
            ratio >= 65 -> "Tier B • Steady"
            else -> "Tier C • Building"
        }

        val merkle = batchList.firstOrNull()?.merkleRoot
            ?: HashChainEngine.computeMerkleRoot(txList.reversed().map { it.currentHash })

        PassportSummary(
            shopName = settings.shopName,
            ownerName = settings.ownerName,
            shopCode = settings.shopCode,
            totalRevenueKes = totalRevenue,
            totalCashCollectedKes = cashCollected,
            totalCreditIssuedKes = totalIssued,
            totalDeniRepaidKes = totalRepaid,
            outstandingDeniKes = outstanding,
            repaymentRatioPercent = ratio,
            totalTransactions = txList.size,
            syncedCount = txList.count { it.syncStatus == SyncStatus.SYNCED.name },
            anchoredCount = txList.count { it.syncStatus == SyncStatus.ANCHORED.name },
            pendingCount = txList.count { it.syncStatus == SyncStatus.PENDING.name },
            latestMerkleRoot = merkle,
            latestTxHash = batchList.firstOrNull()?.blockchainTxHash,
            creditTier = tier
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PassportSummary(
            shopName = "My Shop",
            ownerName = "Shop Owner",
            shopCode = "NEW-SHOP",
            totalRevenueKes = 0L,
            totalCashCollectedKes = 0L,
            totalCreditIssuedKes = 0L,
            totalDeniRepaidKes = 0L,
            outstandingDeniKes = 0L,
            repaymentRatioPercent = 100,
            totalTransactions = 0,
            syncedCount = 0,
            anchoredCount = 0,
            pendingCount = 0,
            latestMerkleRoot = HashChainEngine.GENESIS_HASH,
            latestTxHash = null,
            creditTier = "Tier B • Steady"
        )
    )

    private val _aiState = MutableStateFlow<AiParseState>(AiParseState.Idle)
    val aiState: StateFlow<AiParseState> = _aiState.asStateFlow()

    private val _insightsState = MutableStateFlow<AiInsightsUiState>(AiInsightsUiState.Idle)
    val insightsState: StateFlow<AiInsightsUiState> = _insightsState.asStateFlow()

    private val _askState = MutableStateFlow<AiAskUiState>(AiAskUiState.Idle)
    val askState: StateFlow<AiAskUiState> = _askState.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _resetState = MutableStateFlow<ResetPasswordUiState>(ResetPasswordUiState.EnterEmail)
    val resetState: StateFlow<ResetPasswordUiState> = _resetState.asStateFlow()

    private val _resetLoading = MutableStateFlow(false)
    val resetLoading: StateFlow<Boolean> = _resetLoading.asStateFlow()

    private val _resetError = MutableStateFlow<String?>(null)
    val resetError: StateFlow<String?> = _resetError.asStateFlow()

    private val _showRegisterShop = MutableStateFlow(false)
    val showRegisterShop: StateFlow<Boolean> = _showRegisterShop.asStateFlow()

    private val _chainReport = MutableStateFlow<ChainVerificationReport?>(null)
    val chainReport: StateFlow<ChainVerificationReport?> = _chainReport.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            if (!preferences.hasPurgedLegacySamples()) {
                withContext(Dispatchers.IO) {
                    DatabaseSeeder.removeLegacySampleDataIfPresent(database)
                }
                preferences.markLegacySamplesPurged()
            }
            verifyChainIntegrity(announce = false)
            LedgerSyncWorker.schedulePeriodicSync(getApplication())
        }
        // Automatically validate record integrity whenever transactions change
        viewModelScope.launch {
            repository.transactions.collect {
                verifyChainIntegrity(announce = false)
            }
        }
    }

    fun setVoiceListening(active: Boolean) {
        _aiState.value = if (active) AiParseState.Listening else AiParseState.Idle
    }

    fun resetAiState() {
        _aiState.value = AiParseState.Idle
    }

    fun parseTranscript(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) {
            _aiState.value = AiParseState.Error("Please speak or type a transaction first.")
            return
        }
        viewModelScope.launch {
            _aiState.value = AiParseState.Analyzing
            try {
                val parsed = repository.parseVoiceOrText(cleaned) { partial ->
                    if (partial.isNotBlank()) {
                        _aiState.value = AiParseState.Streaming(partial)
                    }
                }
                _aiState.value = AiParseState.Parsed(parsed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini parsing timed out", e)
                _aiState.value = AiParseState.Error("AI parsing timed out. Check connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini parsing failed", e)
                _aiState.value = AiParseState.Error(
                    e.localizedMessage ?: "Could not parse transaction. Please try again."
                )
            }
        }
    }

    fun saveParsedTransaction(parsed: ParsedTransaction) {
        viewModelScope.launch {
            try {
                val saved = repository.commitTransaction(parsed)
                _aiState.value = AiParseState.Idle
                verifyChainIntegrity(announce = false)
                LedgerSyncWorker.enqueueImmediateSync(getApplication())
                _events.emit("Entry saved")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save transaction", e)
                _events.emit("Could not save entry: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun verifyChainIntegrity(announce: Boolean = false) {
        viewModelScope.launch {
            val report = repository.verifyLocalChain()
            _chainReport.value = report
            if (announce) {
                val msg = if (report.isIntact) {
                    "All ${report.totalTransactions} records are up to date."
                } else {
                    "Some records need attention (${report.brokenTransactionIds.size})."
                }
                _events.emit(msg)
            }
        }
    }

    fun syncNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                when (val result = repository.syncPendingTransactions()) {
                    is SyncResult.Success -> {
                        _events.emit("Backed up ${result.syncedCount} records")
                    }
                    is SyncResult.Message -> _events.emit(result.text)
                    is SyncResult.Error -> _events.emit(result.message)
                }
                verifyChainIntegrity(announce = false)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun adjustStock(product: ProductEntity, delta: Double) {
        viewModelScope.launch {
            repository.adjustStock(product, delta)
        }
    }

    fun saveProduct(
        id: Long,
        name: String,
        category: String,
        unit: String,
        unitPriceKes: Long,
        costPriceKes: Long,
        stockQty: Double,
        lowThreshold: Double
    ) {
        viewModelScope.launch {
            val sku = name.uppercase()
                .filter { it.isLetterOrDigit() }
                .take(4)
                .ifBlank { "ITEM" } + "-" + (100..999).random()
            repository.upsertProduct(
                ProductEntity(
                    id = id,
                    sku = if (id == 0L) sku else "SKU-$id",
                    name = name.trim(),
                    category = category.trim().ifBlank { "General" },
                    unit = unit.trim().ifBlank { "unit" },
                    unitPriceKes = unitPriceKes.coerceAtLeast(0L),
                    costPriceKes = costPriceKes.coerceAtLeast(0L),
                    stockQty = stockQty.coerceAtLeast(0.0),
                    lowStockThreshold = lowThreshold.coerceAtLeast(0.0)
                )
            )
            _events.emit("Stock item saved.")
        }
    }

    fun recordRepayment(customer: CustomerEntity, amountKes: Long, method: String) {
        viewModelScope.launch {
            repository.recordDeniRepayment(customer, amountKes, method)
            verifyChainIntegrity(announce = false)
            _events.emit("Recorded ${com.example.util.Formatters.formatKes(amountKes)} from ${customer.name}")
        }
    }

    fun addCustomer(name: String, phone: String, openingDeniKes: Long) {
        viewModelScope.launch {
            repository.upsertCustomer(name, phone, openingDeniKes)
            _events.emit("Added customer ${name.trim()}")
        }
    }

    fun saveSettings(
        shopName: String,
        ownerName: String,
        shopCode: String,
        backendUrl: String,
        authToken: String
    ) {
        viewModelScope.launch {
            repository.saveBackendSettings(shopName, ownerName, shopCode, backendUrl, authToken)
            _events.emit("Settings saved.")
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setAuthError(message: String) {
        _authError.value = message
    }

    fun syncFirebaseUser(fullName: String, email: String) {
        if (email.isBlank() || _authLoading.value) return
        viewModelScope.launch {
            when (val result = repository.signInWithGoogle(fullName, email)) {
                is AuthResult.Success -> {
                    _showRegisterShop.value = result.needsShopRegistration
                }
                is AuthResult.Error -> _authError.value = result.message
            }
        }
    }

    fun completeGoogleSignIn(fullName: String, email: String) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                when (val result = repository.signInWithGoogle(fullName, email)) {
                    is AuthResult.Success -> {
                        _showRegisterShop.value = result.needsShopRegistration
                        val greeting = if (result.needsShopRegistration) {
                            "Signed in! Register your shop next."
                        } else {
                            "Welcome back, ${result.session.fullName}!"
                        }
                        _events.emit(greeting)
                    }
                    is AuthResult.Error -> _authError.value = result.message
                }
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun login(phoneOrEmail: String, pin: String) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                when (val result = repository.login(phoneOrEmail, pin)) {
                    is AuthResult.Success -> {
                        _showRegisterShop.value = result.needsShopRegistration
                        _events.emit("Welcome back, ${result.session.fullName}!")
                    }
                    is AuthResult.Error -> _authError.value = result.message
                }
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun signUp(fullName: String, phoneOrEmail: String, pin: String) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                when (val result = repository.signUp(fullName, phoneOrEmail, pin)) {
                    is AuthResult.Success -> {
                        _showRegisterShop.value = true
                        _events.emit("Account created! Now register your business.")
                    }
                    is AuthResult.Error -> _authError.value = result.message
                }
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun startPasswordReset(prefillEmail: String = "", skipToNewPassword: Boolean = false) {
        _resetError.value = null
        _resetLoading.value = false
        val cleaned = prefillEmail.trim()
        _resetState.value = if (skipToNewPassword && cleaned.isNotBlank()) {
            ResetPasswordUiState.CreateNewPassword(cleaned)
        } else {
            ResetPasswordUiState.EnterEmail
        }
    }

    fun clearResetError() {
        _resetError.value = null
    }

    fun backToResetEmailStep() {
        _resetError.value = null
        _resetState.value = ResetPasswordUiState.EnterEmail
    }

    fun verifyEmailForReset(emailOrPhone: String) {
        if (_resetLoading.value) return
        viewModelScope.launch {
            _resetLoading.value = true
            _resetError.value = null
            try {
                repository.verifyAccountForReset(emailOrPhone)
                    .onSuccess { matched ->
                        _resetState.value = ResetPasswordUiState.CreateNewPassword(matched)
                    }
                    .onFailure { err ->
                        _resetError.value = err.message ?: "Could not find that account."
                    }
            } finally {
                _resetLoading.value = false
            }
        }
    }

    fun submitPasswordReset(emailOrPhone: String, newPassword: String, confirmPassword: String) {
        if (_resetLoading.value) return
        viewModelScope.launch {
            _resetLoading.value = true
            _resetError.value = null
            try {
                repository.resetPassword(emailOrPhone, newPassword, confirmPassword)
                    .onSuccess {
                        _resetState.value = ResetPasswordUiState.Success(emailOrPhone.trim())
                    }
                    .onFailure { err ->
                        _resetError.value = err.message ?: "Could not update password."
                    }
            } finally {
                _resetLoading.value = false
            }
        }
    }

    fun openRegisterShop() {
        _showRegisterShop.value = true
    }

    fun closeRegisterShop() {
        _showRegisterShop.value = false
    }

    fun registerShop(
        businessName: String,
        category: String,
        county: String,
        ownerName: String,
        phoneNumber: String,
        tillOrPaybill: String,
        registrationNumber: String,
        shopCode: String
    ) {
        viewModelScope.launch {
            try {
                val saved = repository.registerShop(
                    ownerUserId = authSession.value.userId,
                    businessName = businessName,
                    category = category,
                    county = county,
                    ownerName = ownerName,
                    phoneNumber = phoneNumber,
                    tillOrPaybill = tillOrPaybill,
                    registrationNumber = registrationNumber,
                    desiredCode = shopCode
                )
                _showRegisterShop.value = false
                _events.emit("Registered ${saved.businessName} (${saved.shopCode})")
            } catch (e: Exception) {
                Log.e(TAG, "Shop registration failed", e)
                _events.emit("Could not register shop: ${e.localizedMessage ?: "Try again"}")
            }
        }
    }

    fun switchShop(shop: RegisteredShopEntity) {
        viewModelScope.launch {
            repository.switchActiveShop(shop)
            _insightsState.value = AiInsightsUiState.Idle
            _askState.value = AiAskUiState.Idle
            _events.emit("Switched to ${shop.businessName}")
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _showRegisterShop.value = false
            _authError.value = null
            _insightsState.value = AiInsightsUiState.Idle
            _askState.value = AiAskUiState.Idle
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val session = authSession.value
            if (enabled && session.userId <= 0L) {
                _events.emit("Please sign in again before turning on fingerprint login.")
                return@launch
            }
            repository.setBiometricEnabled(
                enabled = enabled,
                userId = session.userId,
                email = session.contact
            )
            _events.emit(
                if (enabled) "Fingerprint login turned on."
                else "Fingerprint login turned off."
            )
        }
    }

    fun unlockWithBiometric() {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                when (val result = repository.unlockWithBiometric()) {
                    is AuthResult.Success -> {
                        _showRegisterShop.value = result.needsShopRegistration
                        _events.emit("Welcome back, ${result.session.fullName}!")
                    }
                    is AuthResult.Error -> _authError.value = result.message
                }
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun generateBusinessInsights() {
        if (_insightsState.value is AiInsightsUiState.Loading || _insightsState.value is AiInsightsUiState.Streaming) {
            return
        }
        viewModelScope.launch {
            _insightsState.value = AiInsightsUiState.Loading
            try {
                val activeShop = registeredShops.value.find { it.id == authSession.value.activeShopId }
                val report = repository.generateBusinessInsights(
                    shopName = shopSettings.value.shopName,
                    shopCategory = activeShop?.category ?: "General Duka"
                ) { partial ->
                    if (partial.isNotBlank()) {
                        _insightsState.value = AiInsightsUiState.Streaming(partial)
                    }
                }
                _insightsState.value = AiInsightsUiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI insights timed out", e)
                _insightsState.value = AiInsightsUiState.Error("AI analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI insights failed", e)
                _insightsState.value = AiInsightsUiState.Error(
                    e.localizedMessage ?: "Could not generate AI insights right now."
                )
            }
        }
    }

    fun askAiAdvisor(question: String) {
        val cleaned = question.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _askState.value = AiAskUiState.Loading
            try {
                val activeShop = registeredShops.value.find { it.id == authSession.value.activeShopId }
                val answer = repository.askAiAdvisor(
                    question = cleaned,
                    shopName = shopSettings.value.shopName,
                    shopCategory = activeShop?.category ?: "General Duka"
                ) { partial ->
                    if (partial.isNotBlank()) {
                        _askState.value = AiAskUiState.Streaming(partial)
                    }
                }
                _askState.value = AiAskUiState.Success(answer)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI advisor timed out", e)
                _askState.value = AiAskUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI advisor failed", e)
                _askState.value = AiAskUiState.Error(
                    e.localizedMessage ?: "Could not reach AI advisor right now."
                )
            }
        }
    }
}
