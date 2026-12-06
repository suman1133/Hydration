package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutFromFirebase
import com.example.data.model.VolumeUnit
import com.example.data.repository.PartnerRepository
import com.example.ui.HydrationUiEvent
import com.example.ui.HydrationViewModel
import com.example.ui.PartnerViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PartnerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DewdropTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

const val ROUTE_TODAY = "today"
const val ROUTE_PARTNER = "partner"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = ROUTE_TODAY,
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Rounded.WaterDrop,
        unselectedIcon = Icons.Outlined.WaterDrop,
        testTag = "nav_today"
    ),
    TopLevelDestination(
        route = ROUTE_PARTNER,
        labelRes = R.string.nav_partner,
        selectedIcon = Icons.Rounded.Group,
        unselectedIcon = Icons.Outlined.Group,
        testTag = "nav_partner"
    ),
    TopLevelDestination(
        route = ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_history"
    ),
    TopLevelDestination(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DewdropTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            DewdropAuthenticatedApp(currentUser = user)
        }
    }
}

@Composable
fun DewdropAuthenticatedApp(
    currentUser: FirebaseUser
) {
    val currentUserId = currentUser.uid
    val displayName = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Dewdrop User"

    val hydrationViewModel: HydrationViewModel = viewModel(
        key = "hydration_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                HydrationViewModel(app)
            }
        }
    )

    val partnerViewModel: PartnerViewModel = viewModel(
        key = "partner_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PartnerViewModel(
                    repository = PartnerRepository(db),
                    currentUserId = currentUserId,
                    currentDisplayName = displayName
                )
            }
        }
    )

    val uiState by hydrationViewModel.uiState.collectAsStateWithLifecycle()
    val partnerState by partnerViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TODAY
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Refresh local calendar day when returning to foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hydrationViewModel.refreshCurrentDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync local daily hydration summary to Firestore for partner visibility
    LaunchedEffect(
        uiState.isLoading,
        uiState.dailyGoalMl,
        uiState.todayEpochDay,
        uiState.todayTotalMl,
        uiState.currentStreak,
        uiState.todayEntries.firstOrNull()?.id
    ) {
        if (!uiState.isLoading) {
            partnerViewModel.syncFromLocalHydration(
                dailyGoalMl = uiState.dailyGoalMl,
                todayEpochDay = uiState.todayEpochDay,
                todayTotalMl = uiState.todayTotalMl,
                currentStreak = uiState.currentStreak,
                latestEntry = uiState.todayEntries.firstOrNull()
            )
        }
    }

    // Surface partner pairing/unpairing status toast
    LaunchedEffect(partnerState.statusMessage) {
        val message = partnerState.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            partnerViewModel.clearFeedback()
        }
    }

    // One-shot hydration events -> Snackbars with Undo + shared partner log sync
    LaunchedEffect(hydrationViewModel, partnerViewModel) {
        hydrationViewModel.events.collectLatest { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is HydrationUiEvent.EntryAdded -> {
                    partnerViewModel.onLocalEntryAdded(event.entry)
                    val formatted = VolumeUnit.formatWithUnit(
                        event.entry.amountMl,
                        hydrationViewModel.uiState.value.volumeUnit
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_added_format, formatted),
                        actionLabel = context.getString(R.string.snackbar_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        hydrationViewModel.deleteEntry(event.entry)
                    }
                }

                is HydrationUiEvent.EntryDeleted -> {
                    partnerViewModel.onLocalEntryDeleted(event.entry.id)
                    val formatted = VolumeUnit.formatWithUnit(
                        event.entry.amountMl,
                        hydrationViewModel.uiState.value.volumeUnit
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_deleted_format, formatted),
                        actionLabel = context.getString(R.string.snackbar_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        hydrationViewModel.restoreEntry(event.entry)
                        partnerViewModel.onLocalEntryAdded(event.entry)
                    }
                }

                HydrationUiEvent.TestNotificationSent -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_test_notification),
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TODAY,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_TODAY) {
                            TodayScreen(
                                uiState = uiState,
                                onAddIntake = hydrationViewModel::addIntake,
                                onDeleteEntry = hydrationViewModel::deleteEntry,
                                onToggleUnit = hydrationViewModel::setVolumeUnit
                            )
                        }
                        composable(ROUTE_PARTNER) {
                            PartnerScreen(
                                hydrationState = uiState,
                                partnerState = partnerState,
                                onPairWithCode = { code ->
                                    partnerViewModel.pairWithCode(code, uiState.todayEntries)
                                },
                                onUnpair = partnerViewModel::unpair,
                                onCopyFeedback = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.partner_code_copied),
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                }
                            )
                        }
                        composable(ROUTE_HISTORY) {
                            HistoryScreen(
                                uiState = uiState,
                                onSelectDay = hydrationViewModel::selectHistoryDay,
                                onDeleteEntry = hydrationViewModel::deleteEntry
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                accountDisplayName = displayName,
                                onSetDailyGoalMl = hydrationViewModel::setDailyGoalMl,
                                onSetVolumeUnit = hydrationViewModel::setVolumeUnit,
                                onSetRemindersEnabled = hydrationViewModel::setRemindersEnabled,
                                onSetReminderInterval = hydrationViewModel::setReminderIntervalMinutes,
                                onSetReminderWindow = hydrationViewModel::setReminderWindow,
                                onSendTestNotification = hydrationViewModel::sendTestNotification,
                                onSignOut = {
                                    signOutFromFirebase(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
