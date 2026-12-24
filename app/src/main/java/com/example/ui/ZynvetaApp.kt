package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.util.signOutFromGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_INVENTORY = "inventory"
const val ROUTE_INSIGHTS = "insights"
const val ROUTE_DENI = "deni"
const val ROUTE_PASSPORT = "passport"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(ROUTE_DASHBOARD, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(ROUTE_INVENTORY, "Stock", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    NavDestination(ROUTE_INSIGHTS, "Insights", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavDestination(ROUTE_DENI, "Deni", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavDestination(ROUTE_PASSPORT, "Passport", Icons.Rounded.VerifiedUser, Icons.Outlined.VerifiedUser)
)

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

    var showResetPassword by rememberSaveable { mutableStateOf(false) }
    var resetPrefillEmail by rememberSaveable { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // 1. Account Sign-In Gate (Email/Password or Google)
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
                onClearError = viewModel::clearAuthError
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

        // 3. Main Logged-In Shop Ledger Shell
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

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

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        StorefrontBackground()

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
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
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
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
                            onNavigatePassport = { navigateTo(ROUTE_PASSPORT) }
                        )
                    }
                    composable(ROUTE_INVENTORY) {
                        InventoryScreen(
                            products = products,
                            onAdjustStock = viewModel::adjustStock,
                            onSaveProduct = viewModel::saveProduct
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
                            customers = customers,
                            onRecordRepayment = viewModel::recordRepayment,
                            onAddCustomer = viewModel::addCustomer
                        )
                    }
                    composable(ROUTE_PASSPORT) {
                        PassportScreen(
                            summary = passportSummary,
                            settings = settings,
                            chainReport = chainReport,
                            auditBatches = auditBatches,
                            onVerifyChain = { viewModel.verifyChainIntegrity(announce = true) },
                            onSyncNow = viewModel::syncNow,
                            onSaveSettings = viewModel::saveSettings
                        )
                    }
                }
            }
        }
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
