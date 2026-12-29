package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.SetupScreen

private data class NavItem(
    val destination: RelayDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItem(
        destination = RelayDestination.RELAY,
        labelRes = R.string.nav_relay,
        selectedIcon = Icons.Rounded.WifiTethering,
        unselectedIcon = Icons.Outlined.WifiTethering,
        testTag = "nav_tab_relay"
    ),
    NavItem(
        destination = RelayDestination.LOGS,
        labelRes = R.string.nav_logs,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_logs"
    ),
    NavItem(
        destination = RelayDestination.SETUP,
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_setup"
    )
)

@Composable
fun RelayApp(viewModel: RelayViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val filteredLogs by viewModel.filteredLogs.collectAsStateWithLifecycle()
    val totalLogsCount by viewModel.totalLogsCount.collectAsStateWithLifecycle()
    val activeFilter by viewModel.logFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val setupDraft by viewModel.setupDraft.collectAsStateWithLifecycle()
    val setupFeedback by viewModel.setupFeedback.collectAsStateWithLifecycle()
    val retryingLogIds by viewModel.retryingLogIds.collectAsStateWithLifecycle()

    fun checkSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED

    fun checkNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    var smsGranted by remember { mutableStateOf(checkSmsPermission()) }
    var notifGranted by remember { mutableStateOf(checkNotificationPermission()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                smsGranted = checkSmsPermission()
                notifGranted = checkNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        smsGranted = granted
        if (!granted) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back handler for secondary tabs returns smoothly to the primary Relay dashboard
    BackHandler(enabled = destination != RelayDestination.RELAY) {
        viewModel.navigateTo(RelayDestination.RELAY)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { item ->
                            val selected = destination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0))
                    ) {
                        navItems.forEach { item ->
                            val selected = destination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when (destination) {
                        RelayDestination.RELAY -> DashboardScreen(
                            state = dashboardState,
                            smsPermissionGranted = smsGranted,
                            needsNotificationPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted,
                            isSendingTest = setupFeedback.isSendingTest,
                            retryingLogIds = retryingLogIds,
                            onToggleForwarding = { enabled ->
                                if (enabled && !smsGranted) {
                                    smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                                }
                                viewModel.toggleForwarding(enabled)
                            },
                            onRequestSmsPermission = {
                                smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                            },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSendTestMessage = { viewModel.sendTestMessage(useDraft = false) },
                            onOpenSetup = { viewModel.navigateTo(RelayDestination.SETUP) },
                            onOpenLogs = { viewModel.navigateTo(RelayDestination.LOGS) },
                            onRetryLog = viewModel::retryLog,
                            onDeleteLog = viewModel::deleteLog,
                            modifier = contentModifier
                        )

                        RelayDestination.LOGS -> LogsScreen(
                            logs = filteredLogs,
                            totalLogsCount = totalLogsCount,
                            activeFilter = activeFilter,
                            searchQuery = searchQuery,
                            retryingLogIds = retryingLogIds,
                            onFilterSelected = viewModel::updateLogFilter,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onRetryLog = viewModel::retryLog,
                            onDeleteLog = viewModel::deleteLog,
                            onClearAllLogs = viewModel::clearAllLogs,
                            modifier = contentModifier
                        )

                        RelayDestination.SETUP -> SetupScreen(
                            draft = setupDraft,
                            feedback = setupFeedback,
                            isCurrentlyEnabled = dashboardState.settings.isForwardingEnabled,
                            onUpdateDraft = viewModel::updateDraft,
                            onVerifyBot = viewModel::verifyBot,
                            onDiscoverGroups = viewModel::discoverGroups,
                            onSelectChat = viewModel::selectDiscoveredChat,
                            onDismissChatPicker = viewModel::dismissChatPicker,
                            onSave = { enableAfterSave ->
                                if (enableAfterSave && !smsGranted) {
                                    smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                                }
                                viewModel.saveSetup(enableAfterSave)
                            },
                            onDiscard = viewModel::discardDraftChanges,
                            onSendTest = { viewModel.sendTestMessage(useDraft = true) },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
