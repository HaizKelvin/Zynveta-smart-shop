package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ShopSwitcherSheet
import com.example.ui.components.StorefrontBackground
import com.example.ui.components.VoiceTransactionSheet
import com.example.ui.screens.AiInsightsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeniScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PassportScreen
import com.example.ui.screens.RegisterShopScreen
import com.example.ui.screens.ResetPasswordScreen
import com.example.ui.theme.BrassBright
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedTeal
import com.example.util.BiometricAuthHelper
import com.example.util.signOutFromGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_INVENTORY = "inventory"
const val ROUTE_INSIGHTS = "insights"
const val ROUTE_DENI = "deni"
const val ROUTE_PASSPORT = "passport"

private data class NavDestination(
    val route: String,
    val label: String,
    val subtitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        ROUTE_DASHBOARD,
        "Home",
        "Today's sales, alerts & recent entries",
        Icons.Rounded.Home,
        Icons.Outlined.Home
    ),
    NavDestination(
        ROUTE_INVENTORY,
        "Stock",
        "Items, prices, low stock & CSV export",
        Icons.Rounded.Inventory2,
        Icons.Outlined.Inventory2
    ),
    NavDestination(
        ROUTE_INSIGHTS,
        "Insights",
        "Sales charts & business tips",
        Icons.Rounded.AutoAwesome,
        Icons.Outlined.AutoAwesome
    ),
    NavDestination(
        ROUTE_DENI,
        "Deni",
        "Customer credit balances & reminders",
        Icons.Rounded.AccountBalanceWallet,
        Icons.Outlined.AccountBalanceWallet
    ),
    NavDestination(
        ROUTE_PASSPORT,
        "Passport",
        "PDF, spreadsheet & backup reports",
        Icons.Rounded.VerifiedUser,
        Icons.Outlined.VerifiedUser
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZynvetaApp(
    viewModel: ZynvetaViewModel = viewModel()
) {
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val resetState by viewModel.resetState.collectAsStateWithLifecycle()
    val resetLoading by viewModel.resetLoading.collectAsStateWithLifecycle()
    val resetError by viewModel.resetError.collectAsStateWithLifecycle()
    val showRegisterShop by viewModel.showRegisterShop.collectAsStateWithLifecycle()
    val registeredShops by viewModel.registeredShops.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val biometricSavedEmail by viewModel.biometricSavedEmail.collectAsStateWithLifecycle()

    var showResetPassword by rememberSaveable { mutableStateOf(false) }
    var resetPrefillEmail by rememberSaveable { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val biometricAvailable = remember(context) { BiometricAuthHelper.isBiometricAvailable(context) }

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val showSnackbar: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // 1. Account Sign-In Gate (Email/Password, Google, or Fingerprint)
    val signedInUser = firebaseUser
    val isSignedIn = signedInUser != null || authSession.isLoggedIn
    if (!isSignedIn) {
        if (showResetPassword) {
            ResetPasswordScreen(
                state = resetState,
                initialEmail = resetPrefillEmail,
                isLoading = resetLoading,
                errorMessage = resetError,
                useAuthBackground = true,
                isSignedInFlow = false,
                onVerifyEmail = viewModel::verifyEmailForReset,
                onChangeEmail = viewModel::backToResetEmailStep,
                onSubmitNewPassword = viewModel::submitPasswordReset,
                onClearError = viewModel::clearResetError,
                onDone = {
                    val current = resetState
                    if (current is ResetPasswordUiState.Success) {
                        resetPrefillEmail = current.email
                    }
                    showResetPassword = false
                },
                onBack = { showResetPassword = false }
            )
        } else {
            AuthScreen(
                isLoading = authLoading,
                errorMessage = authError,
                initialEmail = resetPrefillEmail,
                onLogin = viewModel::login,
                onSignUp = viewModel::signUp,
                onForgotPassword = { draft ->
                    resetPrefillEmail = draft
                    viewModel.startPasswordReset(draft, skipToNewPassword = false)
                    showResetPassword = true
                },
                onGoogleSignInSuccess = { name, email ->
                    firebaseUser = Firebase.auth.currentUser
                    viewModel.completeGoogleSignIn(name, email)
                },
                onGoogleSignInError = viewModel::setAuthError,
                onClearError = viewModel::clearAuthError,
                biometricAvailable = biometricAvailable,
                biometricEnabled = biometricEnabled,
                biometricSavedEmail = biometricSavedEmail,
                onBiometricSuccess = viewModel::unlockWithBiometric
            )
        }
        return
    }

    val sessionKey = signedInUser?.uid ?: "account-${authSession.userId}"
    key(sessionKey) {
        if (signedInUser != null) {
            LaunchedEffect(signedInUser.uid) {
                val email = signedInUser.email.orEmpty()
                val displayName = signedInUser.displayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@").ifBlank { "Shop Owner" }
                if (email.isNotBlank() && (!authSession.isLoggedIn || authSession.contact != email)) {
                    viewModel.syncFirebaseUser(displayName, email)
                }
            }
        }

        // 2. Signed-in Password Change or Business / Shop Registration Screen
        if (showResetPassword && signedInUser == null) {
            ResetPasswordScreen(
                state = resetState,
                initialEmail = authSession.contact,
                isLoading = resetLoading,
                errorMessage = resetError,
                useAuthBackground = false,
                isSignedInFlow = true,
                onVerifyEmail = viewModel::verifyEmailForReset,
                onChangeEmail = viewModel::backToResetEmailStep,
                onSubmitNewPassword = viewModel::submitPasswordReset,
                onClearError = viewModel::clearResetError,
                onDone = { showResetPassword = false },
                onBack = { showResetPassword = false }
            )
        } else if (showRegisterShop) {
            val userShops = registeredShops.filter { it.ownerUserId == authSession.userId }
            RegisterShopScreen(
                defaultOwnerName = authSession.fullName.ifBlank { signedInUser?.displayName.orEmpty() },
                defaultPhone = authSession.contact.ifBlank { signedInUser?.email.orEmpty() },
                canGoBack = userShops.isNotEmpty(),
                onBack = viewModel::closeRegisterShop,
                onRegister = viewModel::registerShop
            )
        } else {

            // 3. Main Logged-In Shop Ledger Shell (Top Pages Access Menu, no bottom nav bar)
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD
            val activeDestination = NAV_DESTINATIONS.find { it.route == currentRoute } ?: NAV_DESTINATIONS.first()

            val products by viewModel.products.collectAsStateWithLifecycle()
            val customers by viewModel.customers.collectAsStateWithLifecycle()
            val transactions by viewModel.transactions.collectAsStateWithLifecycle()
            val auditBatches by viewModel.auditBatches.collectAsStateWithLifecycle()
            val settings by viewModel.shopSettings.collectAsStateWithLifecycle()
            val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
            val weeklySales by viewModel.weeklySalesPoints.collectAsStateWithLifecycle()
            val moneyFlow by viewModel.moneyFlowTotals.collectAsStateWithLifecycle()
            val passportSummary by viewModel.passportSummary.collectAsStateWithLifecycle()
            val aiState by viewModel.aiState.collectAsStateWithLifecycle()
            val insightsState by viewModel.insightsState.collectAsStateWithLifecycle()
            val askState by viewModel.askState.collectAsStateWithLifecycle()
            val chainReport by viewModel.chainReport.collectAsStateWithLifecycle()
            val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

            var showVoiceSheet by rememberSaveable { mutableStateOf(false) }
            var showShopSwitcher by rememberSaveable { mutableStateOf(false) }
            var showPagesSheet by rememberSaveable { mutableStateOf(false) }

            val navigateTo: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                StorefrontBackground()

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Top Pages Access Button
                                    IconButton(
                                        onClick = { showPagesSheet = true },
                                        modifier = Modifier.testTag("top_pages_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GridView,
                                            contentDescription = "Open pages menu",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showPagesSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (currentRoute == ROUTE_DASHBOARD) "Zynveta" else activeDestination.label,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${settings.shopName} • Tap menu for pages",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Quick Shop / Account / Fingerprint Button
                                    IconButton(
                                        onClick = { showShopSwitcher = true },
                                        modifier = Modifier.testTag("top_account_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = "Switch shop or manage security",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentRoute != ROUTE_PASSPORT && currentRoute != ROUTE_INSIGHTS) {
                            FloatingActionButton(
                                onClick = { showVoiceSheet = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = BrassBright,
                                modifier = Modifier.testTag("mic_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Record voice transaction"
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                settings = settings,
                                metrics = metrics,
                                weeklySales = weeklySales,
                                transactions = transactions,
                                chainReport = chainReport,
                                isSyncing = isSyncing,
                                onOpenVoiceSheet = { showVoiceSheet = true },
                                onOpenShopSwitcher = { showShopSwitcher = true },
                                onSyncNow = viewModel::syncNow,
                                onNavigateInventory = { navigateTo(ROUTE_INVENTORY) },
                                onNavigateInsights = { navigateTo(ROUTE_INSIGHTS) },
                                onNavigateDeni = { navigateTo(ROUTE_DENI) },
                                onNavigatePassport = { navigateTo(ROUTE_PASSPORT) },
                                onExportFeedback = showSnackbar
                            )
                        }
                        composable(ROUTE_INVENTORY) {
                            InventoryScreen(
                                shopName = settings.shopName,
                                shopCode = settings.shopCode,
                                products = products,
                                onAdjustStock = viewModel::adjustStock,
                                onSaveProduct = viewModel::saveProduct,
                                onExportFeedback = showSnackbar
                            )
                        }
                        composable(ROUTE_INSIGHTS) {
                            AiInsightsScreen(
                                shopName = settings.shopName,
                                insightsState = insightsState,
                                askState = askState,
                                weeklySales = weeklySales,
                                cashCollectedKes = moneyFlow.first,
                                deniIssuedKes = moneyFlow.second,
                                expensesKes = moneyFlow.third,
                                onGenerateInsights = viewModel::generateBusinessInsights,
                                onAskQuestion = viewModel::askAiAdvisor
                            )
                        }
                        composable(ROUTE_DENI) {
                            DeniScreen(
                                shopName = settings.shopName,
                                shopCode = settings.shopCode,
                                customers = customers,
                                onRecordRepayment = viewModel::recordRepayment,
                                onAddCustomer = viewModel::addCustomer,
                                onExportFeedback = showSnackbar
                            )
                        }
                        composable(ROUTE_PASSPORT) {
                            PassportScreen(
                                summary = passportSummary,
                                settings = settings,
                                transactions = transactions,
                                chainReport = chainReport,
                                auditBatches = auditBatches,
                                onVerifyChain = { viewModel.verifyChainIntegrity(announce = true) },
                                onSyncNow = viewModel::syncNow,
                                onSaveSettings = viewModel::saveSettings,
                                onExportFeedback = showSnackbar
                            )
                        }
                    }
                }
            }

            if (showPagesSheet) {
                PagesMenuSheet(
                    shopName = settings.shopName,
                    currentRoute = currentRoute,
                    onSelectRoute = { route ->
                        showPagesSheet = false
                        navigateTo(route)
                    },
                    onOpenSecurity = {
                        showPagesSheet = false
                        showShopSwitcher = true
                    },
                    onSyncNow = {
                        showPagesSheet = false
                        viewModel.syncNow()
                    },
                    onDismiss = { showPagesSheet = false }
                )
            }

            if (showVoiceSheet) {
                VoiceTransactionSheet(
                    aiState = aiState,
                    onDismiss = {
                        showVoiceSheet = false
                        viewModel.resetAiState()
                    },
                    onListeningChange = viewModel::setVoiceListening,
                    onParseRequested = viewModel::parseTranscript,
                    onConfirmSave = { parsed ->
                        viewModel.saveParsedTransaction(parsed)
                        showVoiceSheet = false
                    },
                    onResetAiState = viewModel::resetAiState
                )
            }

            if (showShopSwitcher) {
                val userShops = registeredShops.filter { it.ownerUserId == authSession.userId }
                    .ifEmpty { registeredShops }
                ShopSwitcherSheet(
                    session = authSession,
                    shops = userShops,
                    onSelectShop = { shop ->
                        viewModel.switchShop(shop)
                        showShopSwitcher = false
                    },
                    onAddNewShop = {
                        showShopSwitcher = false
                        viewModel.openRegisterShop()
                    },
                    onChangePassword = if (firebaseUser == null) {
                        {
                            showShopSwitcher = false
                            viewModel.startPasswordReset(authSession.contact, skipToNewPassword = true)
                            showResetPassword = true
                        }
                    } else null,
                    biometricAvailable = biometricAvailable,
                    biometricEnabled = biometricEnabled,
                    onToggleBiometric = viewModel::setBiometricEnabled,
                    onBiometricMessage = showSnackbar,
                    onLogout = {
                        showShopSwitcher = false
                        if (firebaseUser != null) {
                            signOutFromGoogle(credentialManager, scope) {
                                viewModel.logout()
                            }
                        } else {
                            viewModel.logout()
                        }
                    },
                    onDismiss = { showShopSwitcher = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PagesMenuSheet(
    shopName: String,
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    onOpenSecurity: () -> Unit,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Dashboard Pages",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = shopName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            NAV_DESTINATIONS.forEach { dest ->
                val selected = currentRoute == dest.route
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectRoute(dest.route) }
                        .testTag("page_menu_${dest.route}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    tint = if (selected) BrassBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dest.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Current page",
                                tint = VerifiedTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSecurity,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("page_menu_security_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Account", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSyncNow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("page_menu_backup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back Up", maxLines = 1)
                }
            }
        }
    }
}
