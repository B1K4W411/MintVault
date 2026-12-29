package com.example

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.RecurringExpenseEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.StockHoldingEntity
import com.example.data.local.WealthAccountEntity
import com.example.notifications.BudgetAlertNotifier
import com.example.ui.components.AppPrivacyCurtain
import com.example.ui.components.AddEditBudgetSheet
import com.example.ui.components.AddEditDebtSheet
import com.example.ui.components.AddEditGoalSheet
import com.example.ui.components.AddEditHoldingSheet
import com.example.ui.components.AddEditIncomeSheet
import com.example.ui.components.AddEditRecurringExpenseSheet
import com.example.ui.components.AddExpenseSheet
import com.example.ui.components.ConfirmRestoreBackupDialog
import com.example.ui.components.ContributeGoalSheet
import com.example.ui.components.CurrencyConverterSheet
import com.example.ui.components.EncryptedBackupSheet
import com.example.ui.components.FinancialNewsSheet
import com.example.ui.components.FinancialToolsSheet
import com.example.ui.components.ManageAccountsSheet
import com.example.ui.components.ManualHoldingPriceSheet
import com.example.ui.components.PayDebtSheet
import com.example.ui.components.PickOverviewWidgetSheet
import com.example.ui.components.PrivacyDashboardSheet
import com.example.ui.components.VaultLockScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MintVaultTheme
import com.example.ui.viewmodel.MainFinanceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ROUTE_OVERVIEW = "overview"
private const val ROUTE_BUDGETS = "budgets"
private const val ROUTE_GOALS = "goals"
private const val ROUTE_PORTFOLIO = "portfolio"
private const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    @param:StringRes val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enable screenshot/screen-recording shield before the very first frame is drawn
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { window.setHideOverlayWindows(true) }
        }
        enableEdgeToEdge()
        setContent {
            MintVaultRoot()
        }
    }
}

@Composable
fun MintVaultRoot(
    viewModel: MainFinanceViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val activityResultOwner = LocalActivityResultRegistryOwner.current
    val backPressedOwner = LocalOnBackPressedDispatcherOwner.current
    val localizedContext = remember(baseContext, state.preferences.language) {
        val locale = state.preferences.language.resolveLocale()
        Locale.setDefault(locale)
        state.preferences.language.createLocalizedContext(baseContext)
    }
    val providedValues = buildList {
        add(LocalContext provides localizedContext)
        add(LocalConfiguration provides localizedContext.resources.configuration)
        if (activityResultOwner != null) {
            add(LocalActivityResultRegistryOwner provides activityResultOwner)
        }
        if (backPressedOwner != null) {
            add(LocalOnBackPressedDispatcherOwner provides backPressedOwner)
        }
    }.toTypedArray()

    CompositionLocalProvider(*providedValues) {
        MintVaultTheme(
            themeMode = state.preferences.themeMode,
            accentColor = state.preferences.accentColor
        ) {
            MintVaultApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MintVaultApp(
    viewModel: MainFinanceViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val newsState by viewModel.newsState.collectAsStateWithLifecycle()
    val fxConverterState by viewModel.fxConverterState.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearchingTickers by viewModel.isSearchingTickers.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val notifier = remember(context) { BudgetAlertNotifier(context) }

    var showExpenseSheet by remember { mutableStateOf(false) }
    var incomeSheetState by remember { mutableStateOf<Pair<Boolean, IncomeEntity?>>(false to null) }
    var debtSheetState by remember { mutableStateOf<Pair<Boolean, WealthAccountEntity?>>(false to null) }
    var payDebtTarget by remember { mutableStateOf<WealthAccountEntity?>(null) }
    var budgetSheetState by remember { mutableStateOf<Pair<Boolean, BudgetCategoryEntity?>>(false to null) }
    var recurringSheetState by remember { mutableStateOf<Pair<Boolean, RecurringExpenseEntity?>>(false to null) }
    var goalSheetState by remember { mutableStateOf<Pair<Boolean, SavingsGoalEntity?>>(false to null) }
    var contributeSheetState by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) }
    var holdingSheetState by remember { mutableStateOf<Pair<Boolean, StockHoldingEntity?>>(false to null) }
    var showAccountsSheet by remember { mutableStateOf(false) }
    var showPickWidgetsSheet by remember { mutableStateOf(false) }
    var showPrivacyDashboardSheet by remember { mutableStateOf(false) }
    var showEncryptedBackupSheet by remember { mutableStateOf(false) }
    var showFinancialToolsSheet by remember { mutableStateOf(false) }
    var showNewsSheet by remember { mutableStateOf(false) }
    var showFxConverterSheet by remember { mutableStateOf(false) }
    var manualPriceTarget by remember { mutableStateOf<StockHoldingEntity?>(null) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingImportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingImportErrorCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var askedNotificationOnce by remember { mutableStateOf(false) }
    var isInPrivacyCurtain by remember { mutableStateOf(false) }

    val activity = remember(context) { context.findFragmentActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Sync FLAG_SECURE dynamically: allow screenshots ONLY while viewing fictional Ghost Mode data
    LaunchedEffect(state.preferences.screenshotProtectionEnabled, state.isGhostMode, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (state.preferences.screenshotProtectionEnabled && !state.isGhostMode) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Privacy curtain in Recent Apps switcher + Auto-Lock lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    isInPrivacyCurtain = true
                    viewModel.onAppMovedToBackground()
                }
                Lifecycle.Event.ON_RESUME -> {
                    isInPrivacyCurtain = false
                    viewModel.onAppReturnedToForeground()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun launchBiometricPrompt(
        title: String = context.getString(R.string.biometric_prompt_title),
        subtitle: String = context.getString(R.string.biometric_prompt_subtitle),
        onSuccess: () -> Unit = { viewModel.unlockViaBiometricSuccess() }
    ) {
        val hostActivity = activity ?: return
        val prompt = BiometricPrompt(
            hostActivity,
            ContextCompat.getMainExecutor(hostActivity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        runCatching { prompt.authenticate(promptInfo) }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && !pass.isNullOrEmpty()) {
            viewModel.exportEncryptedBackup(uri, pass)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val pass = pendingImportPassphrase
        val onErr = pendingImportErrorCallback
        pendingImportPassphrase = null
        pendingImportErrorCallback = null
        if (uri != null && !pass.isNullOrEmpty()) {
            viewModel.prepareEncryptedRestore(uri, pass) { err ->
                onErr?.invoke(err)
            }
        }
    }

    fun requestBackupExport(passphrase: String) {
        val launchPicker = {
            pendingExportPassphrase = passphrase
            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            exportBackupLauncher.launch("mintvault-backup-$dateStamp.mintvault")
        }
        if (state.preferences.appLockEnabled && state.hasPinConfigured && state.canUseBiometrics) {
            launchBiometricPrompt(
                title = "Confirm Export",
                subtitle = "Authenticate before creating an encrypted .mintvault backup",
                onSuccess = launchPicker
            )
        } else {
            launchPicker()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* If granted, subsequent notifications will post to the system tray. */ }

    fun ensureNotificationPermissionIfEnabled() {
        if (
            !askedNotificationOnce &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (state.preferences.expenseNotificationsEnabled || state.preferences.notificationsEnabled) &&
            !notifier.hasPermission()
        ) {
            askedNotificationOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val tabs = remember {
        listOf(
            NavTab(ROUTE_OVERVIEW, R.string.nav_overview, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            NavTab(ROUTE_BUDGETS, R.string.nav_budgets, Icons.Rounded.PieChart, Icons.Outlined.PieChart),
            NavTab(ROUTE_GOALS, R.string.nav_goals, Icons.Rounded.Savings, Icons.Outlined.Savings),
            NavTab(
                ROUTE_PORTFOLIO,
                R.string.nav_portfolio,
                Icons.AutoMirrored.Rounded.ShowChart,
                Icons.AutoMirrored.Outlined.ShowChart
            )
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showChrome = currentRoute != ROUTE_SETTINGS

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && showChrome) {
                NavigationRail(
                    containerColor = colors.surface,
                    contentColor = colors.onSurface
                ) {
                    Spacer(modifier = Modifier.weight(0.2f))
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val tabLabel = stringResource(tab.labelResId)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                if (tab.route == ROUTE_BUDGETS && state.activeAlerts.isNotEmpty()) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = colors.tertiary) {
                                                Text(state.activeAlerts.size.toString())
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = tabLabel)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tabLabel)
                                }
                            },
                            label = { Text(tabLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary,
                                indicatorColor = colors.primaryContainer,
                                unselectedIconColor = colors.onSurfaceVariant,
                                unselectedTextColor = colors.onSurfaceVariant
                            )
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = colors.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (showChrome) {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = when (currentRoute) {
                                            ROUTE_BUDGETS -> stringResource(R.string.nav_budgets)
                                            ROUTE_GOALS -> stringResource(R.string.title_savings_goals)
                                            ROUTE_PORTFOLIO -> stringResource(R.string.nav_portfolio)
                                            else -> stringResource(R.string.app_name)
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.onSurface
                                    )
                                    if (currentRoute == ROUTE_OVERVIEW) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = state.preferences.displayCurrency.code,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.primary
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showFinancialToolsSheet = true },
                                    modifier = Modifier.testTag("wealth_tools_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Calculate,
                                        contentDescription = "Wealth Tools and Assets",
                                        tint = colors.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::togglePrivacyMask,
                                    modifier = Modifier.testTag("privacy_mask_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (state.preferences.privacyMaskEnabled) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = stringResource(R.string.toggle_privacy_mask),
                                        tint = if (state.preferences.privacyMaskEnabled) colors.primary else colors.onSurface
                                    )
                                }
                                if (state.preferences.appLockEnabled && state.hasPinConfigured && !state.isGhostMode) {
                                    IconButton(
                                        onClick = viewModel::lockVaultNow,
                                        modifier = Modifier.testTag("lock_vault_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = stringResource(R.string.lock_vault_now),
                                            tint = colors.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { navController.navigate(ROUTE_SETTINGS) },
                                    modifier = Modifier.testTag("settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.nav_settings),
                                        tint = colors.onSurface
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = colors.background,
                                titleContentColor = colors.onSurface
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && showChrome) {
                        NavigationBar(
                            containerColor = colors.surface,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val tabLabel = stringResource(tab.labelResId)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab.route == ROUTE_BUDGETS && state.activeAlerts.isNotEmpty()) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = colors.tertiary) {
                                                        Text(state.activeAlerts.size.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(icon, contentDescription = tabLabel)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = tabLabel)
                                        }
                                    },
                                    label = { Text(tabLabel) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.primary,
                                        selectedTextColor = colors.primary,
                                        indicatorColor = colors.primaryContainer,
                                        unselectedIconColor = colors.onSurfaceVariant,
                                        unselectedTextColor = colors.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (showChrome) {
                        val (fabLabel, fabAction) = when (currentRoute) {
                            ROUTE_GOALS -> stringResource(R.string.fab_new_goal) to { goalSheetState = true to null }
                            ROUTE_PORTFOLIO -> stringResource(R.string.fab_add_stock) to {
                                viewModel.clearTickerSearch()
                                holdingSheetState = true to null
                            }
                            else -> stringResource(R.string.fab_expense) to {
                                ensureNotificationPermissionIfEnabled()
                                showExpenseSheet = true
                            }
                        }
                        ExtendedFloatingActionButton(
                            onClick = fabAction,
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            modifier = Modifier.testTag("primary_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = fabLabel,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(fabLabel, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (state.isGhostMode) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("ghost_mode_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.tertiaryContainer,
                            border = BorderStroke(1.dp, colors.tertiary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = colors.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Ghost Mode · Fictional Data",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.onTertiaryContainer
                                        )
                                        Text(
                                            text = "Real vault isolated · Screenshots allowed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onTertiaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                                Row {
                                    TextButton(
                                        onClick = viewModel::resetGhostModeData,
                                        modifier = Modifier.testTag("ghost_reset_button")
                                    ) {
                                        Text("Reset", color = colors.tertiary)
                                    }
                                    TextButton(
                                        onClick = viewModel::exitGhostMode,
                                        modifier = Modifier.testTag("ghost_exit_button")
                                    ) {
                                        Text("Exit", color = colors.tertiary)
                                    }
                                }
                            }
                        }
                    } else if (state.isBackupReminderDue && showChrome) {
                        Surface(
                            onClick = { showEncryptedBackupSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("backup_reminder_banner"),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backup,
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Monthly backup due — tap to save an encrypted .mintvault copy.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_OVERVIEW,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        composable(ROUTE_OVERVIEW) {
                            OverviewScreen(
                                state = state,
                                onSelectRange = viewModel::selectNetWorthRange,
                                onManageAccounts = { showAccountsSheet = true },
                                onOpenBudgets = { navigateToTab(ROUTE_BUDGETS) },
                                onOpenGoals = { navigateToTab(ROUTE_GOALS) },
                                onOpenPortfolio = { navigateToTab(ROUTE_PORTFOLIO) },
                                onAddExpense = {
                                    ensureNotificationPermissionIfEnabled()
                                    showExpenseSheet = true
                                },
                                onAddIncome = { incomeSheetState = true to null },
                                onRefreshQuotes = { viewModel.refreshPortfolioQuotes(silentIfEmpty = false) },
                                onCustomizeWidgets = { showPickWidgetsSheet = true },
                                onOpenNews = { showNewsSheet = true },
                                onOpenFxConverter = { showFxConverterSheet = true },
                                onOpenTools = { showFinancialToolsSheet = true }
                            )
                        }
                        composable(ROUTE_BUDGETS) {
                            BudgetsScreen(
                                state = state,
                                onAddCategory = { budgetSheetState = true to null },
                                onEditCategory = { cat -> budgetSheetState = true to cat },
                                onAddExpense = {
                                    ensureNotificationPermissionIfEnabled()
                                    showExpenseSheet = true
                                },
                                onDeleteExpense = viewModel::deleteExpense,
                                onAddIncome = { incomeSheetState = true to null },
                                onEditIncome = { inc -> incomeSheetState = true to inc },
                                onDeleteIncome = viewModel::deleteIncome,
                                onAddDebt = { debtSheetState = true to null },
                                onEditDebt = { debt -> debtSheetState = true to debt },
                                onPayDebt = { debt -> payDebtTarget = debt },
                                onDeleteDebt = viewModel::deleteWealthAccount,
                                onAddRecurring = {
                                    ensureNotificationPermissionIfEnabled()
                                    recurringSheetState = true to null
                                },
                                onEditRecurring = { rec -> recurringSheetState = true to rec },
                                onToggleRecurringActive = viewModel::toggleRecurringExpenseActive
                            )
                        }
                        composable(ROUTE_GOALS) {
                            GoalsScreen(
                                state = state,
                                onCreateGoal = { goalSheetState = true to null },
                                onEditGoal = { goal -> goalSheetState = true to goal },
                                onAdjustGoal = { goal, contribute -> contributeSheetState = goal to contribute }
                            )
                        }
                        composable(ROUTE_PORTFOLIO) {
                            PortfolioScreen(
                                state = state,
                                onAddHolding = {
                                    viewModel.clearTickerSearch()
                                    holdingSheetState = true to null
                                },
                                onEditHolding = { holding ->
                                    viewModel.clearTickerSearch()
                                    holdingSheetState = true to holding
                                },
                                onEditManualPrice = { holding ->
                                    manualPriceTarget = holding
                                },
                                onRefreshQuotes = { viewModel.refreshPortfolioQuotes(silentIfEmpty = false) }
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSelectAccentColor = viewModel::setAccentColor,
                                onSelectCurrency = viewModel::setDisplayCurrency,
                                onToggleNotifications = viewModel::setNotificationsEnabled,
                                onToggleExpenseNotifications = viewModel::setExpenseNotificationsEnabled,
                                onToggleScreenshotProtection = viewModel::setScreenshotProtectionEnabled,
                                onTogglePrivacyMask = viewModel::setPrivacyMaskEnabled,
                                onToggleBiometricUnlock = viewModel::setBiometricUnlockEnabled,
                                onSelectAutoLockTimeout = viewModel::setAutoLockTimeout,
                                onSaveVaultPin = viewModel::setupOrChangePin,
                                onDisableVaultLock = viewModel::disableAppLock,
                                onLockVaultNow = {
                                    navController.popBackStack()
                                    viewModel.lockVaultNow()
                                },
                                onManageAccounts = { showAccountsSheet = true },
                                onOpenPrivacyDashboard = { showPrivacyDashboardSheet = true },
                                onOpenEncryptedBackup = { showEncryptedBackupSheet = true },
                                onOpenFinancialTools = { showFinancialToolsSheet = true },
                                onOpenNews = { showNewsSheet = true },
                                onOpenFxConverter = { showFxConverterSheet = true },
                                onEnterGhostMode = {
                                    viewModel.enterGhostMode()
                                    navController.popBackStack()
                                },
                                onExitGhostMode = viewModel::exitGhostMode,
                                onResetGhostMode = viewModel::resetGhostModeData,
                                onUnlockDarkSide = viewModel::unlockDarkSideEasterEgg,
                                onClearAllData = viewModel::clearAllData,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
        }

        if (state.isVaultLocked) {
            VaultLockScreen(
                canUseBiometrics = state.canUseBiometrics,
                biometricEnabled = state.preferences.biometricUnlockEnabled,
                lockoutSecondsRemaining = state.pinLockoutSecondsRemaining,
                errorMessage = state.pinErrorMessage,
                onSubmitPin = viewModel::submitUnlockPin,
                onRequestBiometricUnlock = { launchBiometricPrompt() },
                modifier = Modifier.testTag("vault_lock_screen")
            )
        }

        if (isInPrivacyCurtain && state.preferences.screenshotProtectionEnabled && !state.isGhostMode) {
            AppPrivacyCurtain()
        }
    }

    if (showExpenseSheet) {
        AddExpenseSheet(
            categories = state.categories,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onCreateCategoryFirst = { budgetSheetState = true to null },
            onMakeRecurringInstead = { recurringSheetState = true to null },
            onSave = { catId, amount, note, ts ->
                viewModel.logExpense(catId, amount, note, ts)
            },
            onDismiss = { showExpenseSheet = false }
        )
    }

    if (incomeSheetState.first) {
        AddEditIncomeSheet(
            existing = incomeSheetState.second,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onSave = { id, sourceName, amount, ts ->
                viewModel.saveIncome(id, sourceName, amount, ts)
            },
            onDelete = viewModel::deleteIncome,
            onDismiss = { incomeSheetState = false to null }
        )
    }

    if (debtSheetState.first) {
        val editingDebt = debtSheetState.second
        val hasLinkedGoal = editingDebt != null && state.savingsGoals.any { it.linkedDebtId == editingDebt.id }
        AddEditDebtSheet(
            existing = editingDebt,
            hasLinkedGoal = hasLinkedGoal,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onSave = { id, name, balanceNative, currencyCode, alreadyPaidNative, monthlyPaymentNative, paymentFrequency, nextPaymentDateMillis, alsoTrackInGoals ->
                viewModel.saveWealthAccount(
                    existingId = id,
                    name = name,
                    accountType = WealthAccountEntity.TYPE_LIABILITY_DEBT,
                    balanceInAccountCurrency = balanceNative,
                    currencyCode = currencyCode,
                    alreadyPaidInAccountCurrency = alreadyPaidNative,
                    monthlyPaymentInAccountCurrency = monthlyPaymentNative,
                    paymentFrequency = paymentFrequency,
                    nextPaymentDateMillis = nextPaymentDateMillis,
                    alsoTrackInGoals = alsoTrackInGoals
                )
            },
            onDelete = viewModel::deleteWealthAccount,
            onDismiss = { debtSheetState = false to null }
        )
    }

    payDebtTarget?.let { debt ->
        PayDebtSheet(
            debt = debt,
            categories = state.categories,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onConfirm = { paymentNative, logCategoryId ->
                viewModel.recordDebtPayment(debt, paymentNative, logCategoryId)
            },
            onDismiss = { payDebtTarget = null }
        )
    }

    if (budgetSheetState.first) {
        AddEditBudgetSheet(
            existing = budgetSheetState.second,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onSave = { id, name, limit, threshold, colorHex, iconKey ->
                viewModel.saveBudgetCategory(id, name, limit, threshold, colorHex, iconKey)
            },
            onDelete = viewModel::deleteBudgetCategory,
            onDismiss = { budgetSheetState = false to null }
        )
    }

    if (recurringSheetState.first) {
        AddEditRecurringExpenseSheet(
            existing = recurringSheetState.second,
            categories = state.categories,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onCreateCategoryFirst = { budgetSheetState = true to null },
            onSave = { id, catId, amount, note, freq, dueMillis, active ->
                viewModel.saveRecurringExpense(id, catId, amount, note, freq, dueMillis, active)
            },
            onDelete = viewModel::deleteRecurringExpense,
            onDismiss = { recurringSheetState = false to null }
        )
    }

    if (goalSheetState.first) {
        AddEditGoalSheet(
            existing = goalSheetState.second,
            debtAccounts = state.wealthAccounts.filter { it.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT },
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onSave = { id, title, target, current, dateMs, colorHex, iconKey, isDebtPayoff, linkedDebtId, paymentAmountDisplay ->
                viewModel.saveSavingsGoal(
                    existingId = id,
                    title = title,
                    targetAmountDisplay = target,
                    currentAmountDisplay = current,
                    targetDateMillis = dateMs,
                    accentColorHex = colorHex,
                    iconKey = iconKey,
                    isDebtPayoff = isDebtPayoff,
                    linkedDebtId = linkedDebtId,
                    paymentAmountDisplay = paymentAmountDisplay
                )
            },
            onDelete = viewModel::deleteSavingsGoal,
            onDismiss = { goalSheetState = false to null }
        )
    }

    contributeSheetState?.let { (goal, isContribute) ->
        ContributeGoalSheet(
            goal = goal,
            initialContribute = isContribute,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onConfirm = { deltaDisplay ->
                viewModel.contributeToGoal(goal, deltaDisplay)
            },
            onDismiss = { contributeSheetState = null }
        )
    }

    if (holdingSheetState.first) {
        AddEditHoldingSheet(
            existing = holdingSheetState.second,
            searchResults = searchResults,
            isSearching = isSearchingTickers,
            onSearchQueryChange = viewModel::searchTickers,
            onSave = { symbol, shares, avgCost, companyName ->
                viewModel.addOrUpdateHolding(symbol, shares, avgCost, companyName)
            },
            onDelete = viewModel::deleteHolding,
            onDismiss = {
                viewModel.clearTickerSearch()
                holdingSheetState = false to null
            }
        )
    }

    if (showAccountsSheet) {
        ManageAccountsSheet(
            accounts = state.wealthAccounts,
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            onSaveAccount = { id, name, type, balanceNative, currencyCode, alreadyPaidNative, monthlyPaymentNative ->
                viewModel.saveWealthAccount(
                    existingId = id,
                    name = name,
                    accountType = type,
                    balanceInAccountCurrency = balanceNative,
                    currencyCode = currencyCode,
                    alreadyPaidInAccountCurrency = alreadyPaidNative,
                    monthlyPaymentInAccountCurrency = monthlyPaymentNative
                )
            },
            onDeleteAccount = viewModel::deleteWealthAccount,
            onDismiss = { showAccountsSheet = false }
        )
    }

    if (showPickWidgetsSheet) {
        PickOverviewWidgetSheet(
            enabledWidgets = state.preferences.enabledOverviewWidgets,
            onToggleWidget = viewModel::toggleOverviewWidget,
            onResetToDefault = viewModel::clearOverviewWidgets,
            onDismiss = { showPickWidgetsSheet = false }
        )
    }

    if (showPrivacyDashboardSheet) {
        PrivacyDashboardSheet(
            offlineOnlyMode = state.preferences.offlineOnlyMode,
            privateNotificationsEnabled = state.preferences.privateNotificationsEnabled,
            autoHideBalancesOnStartup = state.preferences.autoHideBalancesOnStartup,
            autoStockUpdatesEnabled = state.preferences.autoStockUpdatesEnabled,
            fxRatesPerUsd = state.preferences.fxRatesPerUsd,
            authAuditLogs = state.authAuditLogs,
            onToggleOfflineOnly = viewModel::setOfflineOnlyMode,
            onTogglePrivateNotifications = viewModel::setPrivateNotificationsEnabled,
            onToggleAutoHideStartup = viewModel::setAutoHideBalancesOnStartup,
            onToggleAutoStockUpdates = viewModel::setAutoStockUpdatesEnabled,
            onSaveManualFxRate = viewModel::updateManualFxRate,
            onClearAuthLogs = viewModel::clearAuthAuditLogs,
            onDismiss = { showPrivacyDashboardSheet = false }
        )
    }

    if (showEncryptedBackupSheet) {
        EncryptedBackupSheet(
            lastBackupTimestampMillis = state.preferences.lastBackupTimestampMillis,
            monthlyReminderEnabled = state.preferences.monthlyBackupReminderEnabled,
            requiresPinReauth = state.preferences.appLockEnabled && state.hasPinConfigured,
            onToggleReminder = viewModel::setMonthlyBackupReminderEnabled,
            onRequestExport = { passphrase -> requestBackupExport(passphrase) },
            onRequestImport = { passphrase, onError ->
                pendingImportPassphrase = passphrase
                pendingImportErrorCallback = onError
                importBackupLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { showEncryptedBackupSheet = false }
        )
    }

    state.pendingRestoreBackup?.let { backup ->
        ConfirmRestoreBackupDialog(
            backup = backup,
            onConfirm = {
                viewModel.confirmPendingRestore()
                showEncryptedBackupSheet = false
            },
            onCancel = viewModel::cancelPendingRestore
        )
    }

    if (showFinancialToolsSheet) {
        FinancialToolsSheet(
            displayCurrency = state.preferences.displayCurrency,
            ratesPerUsd = state.preferences.fxRatesPerUsd,
            currentInvestedUsd = state.totalPortfolioValueUsd + state.totalManualAssetsUsd,
            monthlyIncomeUsd = state.totalMonthlyIncomeUsd,
            monthlyExpensesUsd = state.totalMonthlySpentUsd,
            savingsRatePercent = state.savingsRatePercent,
            dividends = state.dividends,
            manualAssets = state.manualAssets,
            onSaveDividend = { symbol, amountDisplay, payDateMillis, isReceived, notes ->
                viewModel.saveDividend(
                    symbol = symbol,
                    amountDisplay = amountDisplay,
                    payDateMillis = payDateMillis,
                    isReceived = isReceived,
                    notes = notes
                )
            },
            onToggleDividendReceived = viewModel::toggleDividendReceived,
            onDeleteDividend = viewModel::deleteDividend,
            onSaveManualAsset = { name, assetType, nativeVal, currencyCode, quantity, unitLabel, purchaseDisplay ->
                viewModel.saveManualAsset(
                    name = name,
                    assetType = assetType,
                    nativeValuation = nativeVal,
                    currencyCode = currencyCode,
                    quantity = quantity,
                    unitLabel = unitLabel,
                    purchasePriceDisplay = purchaseDisplay
                )
            },
            onDeleteManualAsset = viewModel::deleteManualAsset,
            onDismiss = { showFinancialToolsSheet = false }
        )
    }

    manualPriceTarget?.let { target ->
        ManualHoldingPriceSheet(
            holding = target,
            onSave = { priceNative, currencyCode ->
                viewModel.updateManualHoldingPrice(target, priceNative, currencyCode)
            },
            onDismiss = { manualPriceTarget = null }
        )
    }

    if (showNewsSheet) {
        FinancialNewsSheet(
            newsState = newsState,
            offlineOnlyMode = state.preferences.offlineOnlyMode,
            onSelectSource = viewModel::selectNewsSource,
            onRefresh = { viewModel.refreshFinancialNews() },
            onDismiss = { showNewsSheet = false }
        )
    }

    if (showFxConverterSheet) {
        CurrencyConverterSheet(
            fxState = fxConverterState,
            offlineOnlyMode = state.preferences.offlineOnlyMode,
            onChangePair = viewModel::loadFxPair,
            onLookupHistoricalDate = viewModel::lookupHistoricalFxDate,
            onDismiss = { showFxConverterSheet = false }
        )
    }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
