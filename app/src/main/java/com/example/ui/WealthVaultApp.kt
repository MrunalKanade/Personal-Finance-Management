package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AppPrefsStore
import com.example.core.IndianFormatters
import com.example.core.onGoogleSignInClicked
import com.example.core.performSignOut
import com.example.data.AiAssistantService
import com.example.data.WealthRepository
import com.example.ui.components.VaultCard
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CashFlowScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GlobalSearchDialog
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TotpVerifyScreen
import com.example.ui.screens.VaultAndToolsScreen
import com.example.ui.theme.Gold400
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Navy900
import com.example.ui.viewmodel.DataLoadState
import com.example.ui.viewmodel.WealthViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class NavDestination(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
    val shortcutHint: String
)

private val primaryDestinations = listOf(
    NavDestination(R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard", "Ctrl+1"),
    NavDestination(R.string.nav_portfolio, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_portfolio", "Ctrl+2"),
    NavDestination(R.string.nav_cashflow, Icons.Filled.SwapVert, Icons.Outlined.SwapVert, "nav_cashflow", "Ctrl+3"),
    NavDestination(R.string.nav_vault, Icons.Filled.FolderShared, Icons.Outlined.FolderShared, "nav_vault", "Ctrl+4"),
    NavDestination(R.string.nav_assistant, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_assistant", "Ctrl+5"),
    NavDestination(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings", "Ctrl+6")
)

@Composable
fun WealthVaultApp(
    onThemeModeChanged: (String) -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWealthShell(
                uid = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                onThemeModeChanged = onThemeModeChanged
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWealthShell(
    uid: String,
    displayName: String,
    email: String,
    onThemeModeChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: WealthViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                WealthViewModel(
                    repository = WealthRepository(context.applicationContext),
                    aiService = AiAssistantService(),
                    userDisplayName = displayName,
                    userEmail = email
                )
            }
        }
    )

    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableIntStateOf(0) }
    var portfolioSubTab by remember { mutableIntStateOf(0) }
    var vaultSubTab by remember { mutableIntStateOf(0) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var totpVerifiedThisSession by remember(uid) { mutableStateOf(false) }
    var currentDeviceId by remember { mutableStateOf("dev_local") }

    // Record login session on authenticated startup
    LaunchedEffect(uid) {
        val devId = AppPrefsStore.getOrCreateDeviceSessionId(context)
        currentDeviceId = devId
        val modelName = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Android Device" }
        vm.recordCurrentSession(devId, modelName)
    }

    // Keep DataStore & WealthVaultTheme synced with Firestore profile theme preference
    LaunchedEffect(state.profile?.themeMode) {
        val mode = state.profile?.themeMode
        if (!mode.isNullOrBlank()) {
            AppPrefsStore.setThemeMode(context, mode)
            onThemeModeChanged(mode)
        }
    }

    // Apply user's default Dashboard period once profile loads
    var appliedDefaultPeriod by remember(uid) { mutableStateOf(false) }
    LaunchedEffect(state.profile?.defaultDashboardPeriod) {
        val def = state.profile?.defaultDashboardPeriod
        if (!appliedDefaultPeriod && !def.isNullOrBlank()) {
            vm.setDashboardPeriod(def)
            appliedDefaultPeriod = true
        }
    }

    BackHandler(enabled = currentTab != 0) {
        currentTab = 0
    }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val handleSignOut: () -> Unit = {
        totpVerifiedThisSession = false
        performSignOut(credentialManager = credentialManager, scope = scope)
    }

    // Enforce TOTP 2FA gate before rendering financial data when enabled
    val activeProfile = state.profile
    if (state.loadState is DataLoadState.Ready && activeProfile != null && activeProfile.totpEnabled && !totpVerifiedThisSession) {
        TotpVerifyScreen(
            uid = uid,
            profile = activeProfile,
            viewModel = vm,
            onVerified = { totpVerifiedThisSession = true },
            onSignOut = handleSignOut
        )
        return
    }

    val compactSidebar = activeProfile?.sidebarCompact ?: false
    val mobileBarDestinations = primaryDestinations.take(5)

    // Breakpoints:
    //  < 600.dp        -> Mobile phone (bottom NavigationBar w/ 5 tabs + Settings in TopAppBar)
    //  600..1023.dp    -> Tablet / foldable (compact NavigationRail w/ 6 destinations)
    //  >= 1024.dp      -> Laptop / Desktop / ChromeOS (permanent left sidebar drawer w/ Ctrl+1–6)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                    when (event.key) {
                        Key.One -> { currentTab = 0; true }
                        Key.Two -> { currentTab = 1; true }
                        Key.Three -> { currentTab = 2; true }
                        Key.Four -> { currentTab = 3; true }
                        Key.Five -> { currentTab = 4; true }
                        Key.Six -> { currentTab = 5; true }
                        else -> false
                    }
                } else false
            }
    ) {
        val useSidebar = maxWidth >= 1024.dp
        val useRail = maxWidth >= 600.dp && !useSidebar
        val contentMaxWidth = if (maxWidth >= 1024.dp) 1280.dp else 880.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useSidebar) {
                DesktopSidebar(
                    currentTab = currentTab,
                    compact = compactSidebar,
                    onSelectTab = { currentTab = it },
                    netWorthText = IndianFormatters.formatCompactInr(state.netWorth, state.hideBalances),
                    overdueCount = state.overdueReminderCount,
                    userName = activeProfile?.displayName?.ifBlank { displayName } ?: "WealthVault Owner",
                    userEmail = email,
                    hideBalances = state.hideBalances,
                    onTogglePrivacy = vm::toggleHideBalances,
                    onSignOut = handleSignOut
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!useSidebar) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_wealthvault_badge),
                                        contentDescription = "WealthVault logo",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (useSidebar) stringResource(primaryDestinations[currentTab].titleRes)
                                        else stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (useSidebar) "INR (₹) • ${IndianFormatters.isoToDisplay(IndianFormatters.todayIso())} • Ctrl+1–6 to switch"
                                        else stringResource(primaryDestinations[currentTab].titleRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("topbar_global_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search WealthVault"
                                )
                            }
                            IconButton(
                                onClick = vm::toggleHideBalances,
                                modifier = Modifier.testTag("topbar_privacy_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.hideBalances) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = stringResource(R.string.privacy_toggle_desc)
                                )
                            }
                            if (!useSidebar && !useRail) {
                                IconButton(
                                    onClick = { currentTab = 5 },
                                    modifier = Modifier.testTag("topbar_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = if (currentTab == 5) Icons.Filled.Settings else Icons.Outlined.Settings,
                                        contentDescription = "Settings"
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail && !useSidebar) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            mobileBarDestinations.forEachIndexed { idx, dest ->
                                val selected = currentTab == idx
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = idx },
                                    modifier = Modifier.testTag(dest.tag),
                                    icon = {
                                        val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
                                        if (idx == 3 && state.overdueReminderCount > 0) {
                                            BadgedBox(badge = { Badge { Text("${state.overdueReminderCount}") } }) {
                                                Icon(iconVector, contentDescription = stringResource(dest.titleRes))
                                            }
                                        } else {
                                            Icon(iconVector, contentDescription = stringResource(dest.titleRes))
                                        }
                                    },
                                    label = { Text(stringResource(dest.titleRes), maxLines = 1) }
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
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            primaryDestinations.forEachIndexed { idx, dest ->
                                val selected = currentTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = idx },
                                    modifier = Modifier.testTag(dest.tag),
                                    icon = {
                                        val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
                                        if (idx == 3 && state.overdueReminderCount > 0) {
                                            BadgedBox(badge = { Badge { Text("${state.overdueReminderCount}") } }) {
                                                Icon(iconVector, contentDescription = stringResource(dest.titleRes))
                                            }
                                        } else {
                                            Icon(iconVector, contentDescription = stringResource(dest.titleRes))
                                        }
                                    },
                                    label = { Text(stringResource(dest.titleRes), maxLines = 1) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = contentMaxWidth)

                        when (val load = state.loadState) {
                            DataLoadState.Loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text("Unlocking your WealthVault...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            is DataLoadState.Error -> {
                                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                                    VaultCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Unable to load vault data", style = MaterialTheme.typography.titleMedium)
                                            Text(load.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }

                            DataLoadState.Ready -> {
                                when (currentTab) {
                                    0 -> DashboardScreen(
                                        state = state,
                                        viewModel = vm,
                                        onSelectPeriod = vm::setDashboardPeriod,
                                        onToggleHideBalances = vm::toggleHideBalances,
                                        onCaptureSnapshot = vm::captureMonthlySnapshot,
                                        onNavigateTab = { currentTab = it },
                                        onNavigatePortfolioSection = { subTab ->
                                            portfolioSubTab = subTab
                                            currentTab = 1
                                        },
                                        onEditSavings = vm::updateSavingsBalance,
                                        onOpenSettingsProfile = { currentTab = 5 },
                                        modifier = contentModifier
                                    )

                                    1 -> PortfolioScreen(
                                        state = state,
                                        viewModel = vm,
                                        initialTab = portfolioSubTab,
                                        onTabChanged = { portfolioSubTab = it },
                                        modifier = contentModifier
                                    )

                                    2 -> CashFlowScreen(
                                        state = state,
                                        viewModel = vm,
                                        modifier = contentModifier
                                    )

                                    3 -> VaultAndToolsScreen(
                                        state = state,
                                        viewModel = vm,
                                        userEmail = email,
                                        userDisplayName = activeProfile?.displayName?.ifBlank { displayName } ?: displayName,
                                        initialTab = vaultSubTab,
                                        onTabChanged = { vaultSubTab = it },
                                        onSignOut = handleSignOut,
                                        onOpenSettings = { currentTab = 5 },
                                        onFeedback = { msg ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        },
                                        modifier = contentModifier
                                    )

                                    4 -> AiAssistantScreen(
                                        state = state,
                                        viewModel = vm,
                                        modifier = contentModifier
                                    )

                                    5 -> SettingsScreen(
                                        state = state,
                                        viewModel = vm,
                                        currentDeviceId = currentDeviceId,
                                        onSignOut = handleSignOut,
                                        onRequestGoogleReauth = { onSuccess ->
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = onSuccess,
                                                onAuthError = { err ->
                                                    scope.launch { snackbarHostState.showSnackbar(err) }
                                                },
                                                scope = scope
                                            )
                                        },
                                        onOpenReports = {
                                            vaultSubTab = 2
                                            currentTab = 3
                                        },
                                        onOpenRecycleBin = {
                                            vaultSubTab = 4
                                            currentTab = 3
                                        },
                                        onThemeModeChanged = onThemeModeChanged,
                                        onBackToDashboard = { currentTab = 0 },
                                        modifier = contentModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            state = state,
            onSelectResult = { tab, subTab ->
                when (tab) {
                    1 -> portfolioSubTab = subTab
                    3 -> vaultSubTab = subTab
                }
                currentTab = tab
            },
            onDismiss = { showGlobalSearch = false }
        )
    }
}

@Composable
private fun DesktopSidebar(
    currentTab: Int,
    compact: Boolean,
    onSelectTab: (Int) -> Unit,
    netWorthText: String,
    overdueCount: Int,
    userName: String,
    userEmail: String,
    hideBalances: Boolean,
    onTogglePrivacy: () -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(if (compact) 204.dp else 248.dp)
            .fillMaxHeight(),
        color = Navy900
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Brand mark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_wealthvault_badge),
                    contentDescription = "WealthVault emblem",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column {
                    Text("WealthVault", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (!compact) {
                        Text("Personal Finance", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Quick Net Worth badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("NET WORTH", style = MaterialTheme.typography.labelSmall, color = Gold400)
                        Text(
                            netWorthText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onTogglePrivacy) {
                        Icon(
                            if (hideBalances) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = "Toggle balance visibility",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Navigation items
            primaryDestinations.forEachIndexed { idx, dest ->
                val selected = currentTab == idx
                val bg = if (selected) Gold400.copy(alpha = 0.16f) else Color.Transparent
                val fg = if (selected) Gold400 else Color(0xFFCBD5E1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { onSelectTab(idx) }
                        .padding(horizontal = 12.dp)
                        .testTag("sidebar_${dest.tag}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(dest.titleRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else fg
                        )
                    }
                    if (idx == 3 && overdueCount > 0) {
                        Badge { Text("$overdueCount") }
                    } else if (!compact) {
                        Text(
                            text = dest.shortcutHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(Modifier.height(4.dp))

            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(userName, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(userEmail, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.sign_out), color = Color(0xFFCBD5E1))
                }
            }
        }
    }
}
