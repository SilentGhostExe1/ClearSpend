package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.FirebaseAiRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FirestoreFinanceRepository
import com.example.data.remote.FsTransaction
import com.example.firebase.AppAnalytics
import com.example.firebase.configureAppCheck
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.i18n.EnStrings
import com.example.ui.i18n.EsStrings
import com.example.ui.i18n.FrStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.ui.screens.AddTransactionSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.ClairBudgetTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ClairBudgetViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val prefsRepository = UserPreferencesRepository(applicationContext)
        val aiRepository = FirebaseAiRepository()

        setContent {
            ClearSpendRoot(
                prefsRepository = prefsRepository,
                aiRepository = aiRepository
            )
        }
    }
}

@Composable
private fun ClearSpendRoot(
    prefsRepository: UserPreferencesRepository,
    aiRepository: FirebaseAiRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val localPrefs by prefsRepository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.local.UserPreferences()
    )
    val firebaseReady = remember(context) {
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }
    var currentUser by remember(firebaseReady) {
        mutableStateOf(
            if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var checkedAutoSignIn by remember(firebaseReady) {
        mutableStateOf(!firebaseReady || currentUser != null)
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) return@DisposableEffect onDispose { }
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(firebaseReady) {
        if (!firebaseReady) {
            checkedAutoSignIn = true
            return@LaunchedEffect
        }
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                    checkedAutoSignIn = true
                },
                onUnauthenticated = {
                    checkedAutoSignIn = true
                },
                scope = scope
            )
        } else {
            checkedAutoSignIn = true
        }
    }

    val strings = when (localPrefs.language) {
        "en" -> EnStrings
        "es" -> EsStrings
        else -> FrStrings
    }

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        availableUpdate = AppUpdateChecker.checkForUpdate()
    }

    val user = currentUser
    Box(modifier = Modifier.fillMaxSize()) {
    if (user == null) {
        ClairBudgetTheme(themeMode = localPrefs.themeMode) {
            CompositionLocalProvider(LocalAppStrings provides strings) {
                if (!checkedAutoSignIn) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    AuthScreen(
                        language = localPrefs.language,
                        onLanguageSelected = { lang ->
                            scope.launch { prefsRepository.setLanguage(lang) }
                        },
                        onAuthSuccess = {
                            if (firebaseReady) {
                                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                            }
                        }
                    )
                }
            }
        }
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty()
        key(uid) {
            val financeRepository = remember(uid) { FirestoreFinanceRepository(context.applicationContext) }
            val factory = remember(uid) {
                ClairBudgetViewModel.Factory(
                    userId = uid,
                    userEmail = email,
                    userDisplayName = displayName,
                    financeRepository = financeRepository,
                    prefsRepository = prefsRepository,
                    aiRepository = aiRepository
                )
            }
            val viewModel: ClairBudgetViewModel = viewModel(key = uid, factory = factory)
            ClairBudgetApp(
                viewModel = viewModel,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }

    availableUpdate?.let { update ->
        ClairBudgetTheme(themeMode = localPrefs.themeMode) {
            UpdateAvailableDialog(
                update = update,
                language = localPrefs.language,
                onDownload = {
                    availableUpdate = null
                    runCatching {
                        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(openIntent)
                    }
                },
                onDismiss = { availableUpdate = null }
            )
        }
    }
    }
}

@Composable
fun ClairBudgetApp(
    viewModel: ClairBudgetViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = when (state.preferences.language) {
        "en" -> EnStrings
        "es" -> EsStrings
        else -> FrStrings
    }
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<FsTransaction?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(state.isReady, state.preferences.onboardingDone, state.currentTab) {
        if (state.isReady && state.preferences.onboardingDone) {
            AppAnalytics.logScreenView(context, state.currentTab.name.lowercase())
        }
    }

    ClairBudgetTheme(themeMode = state.preferences.themeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            if (!state.isReady) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                return@CompositionLocalProvider
            }

            if (!state.preferences.onboardingDone) {
                OnboardingScreen(
                    initialLanguage = state.preferences.language,
                    initialCurrency = state.preferences.currency,
                    initialIncome = state.preferences.monthlyIncome,
                    onLanguageSelected = viewModel::setLanguage,
                    onComplete = viewModel::completeOnboarding
                )
                return@CompositionLocalProvider
            }

            BackHandler(enabled = state.currentTab != AppTab.HOME) {
                viewModel.selectTab(AppTab.HOME)
            }

            val navItems = listOf(
                Triple(AppTab.HOME, strings.navHome, Icons.Rounded.Dashboard to Icons.Outlined.Dashboard),
                Triple(AppTab.BUDGET, strings.navBudget, Icons.Rounded.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
                Triple(AppTab.INSIGHTS, strings.navInsights, Icons.Rounded.AutoAwesome to Icons.Outlined.AutoAwesome),
                Triple(AppTab.TRANSACTIONS, strings.navTransactions, Icons.Rounded.ReceiptLong to Icons.Outlined.ReceiptLong)
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (state.currentTab != AppTab.INSIGHTS) {
                            if (useRail) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        editingTransaction = null
                                        showAddSheet = true
                                    },
                                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    text = { Text(strings.addAction) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("add_transaction_fab")
                                )
                            } else {
                                FloatingActionButton(
                                    onClick = {
                                        editingTransaction = null
                                        showAddSheet = true
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("add_transaction_fab")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.addAction)
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                navItems.forEach { (tab, label, icons) ->
                                    val selected = state.currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) icons.first else icons.second,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                                navItems.forEach { (tab, label, icons) ->
                                    val selected = state.currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) icons.first else icons.second,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            Crossfade(targetState = state.currentTab, label = "tab_crossfade") { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        state = state,
                                        onOpenSettings = { showSettingsSheet = true },
                                        onOpenInsights = { viewModel.selectTab(AppTab.INSIGHTS) },
                                        onOpenTransactions = { viewModel.selectTab(AppTab.TRANSACTIONS) },
                                        onTransactionClick = { tx ->
                                            editingTransaction = tx
                                            showAddSheet = true
                                        }
                                    )
                                    AppTab.BUDGET -> BudgetScreen(
                                        state = state,
                                        onUpsertBudget = viewModel::upsertBudget,
                                        onSaveGoal = viewModel::saveGoal,
                                        onContributeGoal = viewModel::contributeToGoal
                                    )
                                    AppTab.INSIGHTS -> InsightsScreen(
                                        state = state,
                                        onRefreshInsights = viewModel::refreshInsights,
                                        onSendCoachMessage = viewModel::sendCoachMessage,
                                        onClearChat = viewModel::clearCoachChat,
                                        onOpenBudget = { viewModel.selectTab(AppTab.BUDGET) }
                                    )
                                    AppTab.TRANSACTIONS -> TransactionsScreen(
                                        state = state,
                                        onTransactionClick = { tx ->
                                            editingTransaction = tx
                                            showAddSheet = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showAddSheet) {
                AddTransactionSheet(
                    existing = editingTransaction,
                    budgets = state.budgets,
                    currency = state.preferences.currency,
                    language = state.preferences.language,
                    isParsing = state.isParsingInput,
                    isLiveGeminiEnabled = state.isLiveGeminiEnabled,
                    onDismiss = {
                        showAddSheet = false
                        editingTransaction = null
                    },
                    onSave = { tx ->
                        viewModel.saveTransaction(tx, strings.savedSnackbar)
                        showAddSheet = false
                        editingTransaction = null
                    },
                    onDelete = { id ->
                        viewModel.deleteTransaction(id, strings.deletedSnackbar)
                        showAddSheet = false
                        editingTransaction = null
                    },
                    onParseSmartText = { raw, onDone ->
                        viewModel.parseSmartText(raw, state.preferences.language, onDone)
                    },
                    onExtractReceipt = { uri, onDone ->
                        viewModel.extractReceiptDraft(context, uri, state.preferences.language, onDone)
                    }
                )
            }

            if (showSettingsSheet) {
                SettingsSheet(
                    preferences = state.preferences,
                    userDisplayName = state.userDisplayName,
                    userEmail = state.userEmail,
                    onSetLanguage = viewModel::setLanguage,
                    onSetCurrency = viewModel::setCurrency,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetMonthlyIncome = viewModel::setMonthlyIncome,
                    onResetDemo = { viewModel.resetSampleData(strings.settingsResetDone) },
                    onClearTransactions = { viewModel.clearAllTransactions(strings.settingsClearedDone) },
                    onSignOut = onSignOut,
                    onDismiss = { showSettingsSheet = false }
                )
            }
        }
    }
}
