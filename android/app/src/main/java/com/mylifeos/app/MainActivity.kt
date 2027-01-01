package com.mylifeos.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.data.preferences.UserPreferences
import com.mylifeos.app.planner.ReminderNotificationHelper
import com.mylifeos.app.security.AndroidBiometricAppLockController
import com.mylifeos.app.security.AppLockController
import com.mylifeos.app.security.AppLockSessionGuard
import com.mylifeos.app.ui.MyLifeViewModel
import com.mylifeos.app.ui.MyLifeViewModelFactory
import com.mylifeos.app.ui.screens.AnalyticsScreen
import com.mylifeos.app.ui.screens.AssistantScreen
import com.mylifeos.app.ui.screens.HomeScreen
import com.mylifeos.app.ui.screens.LifeScreen
import com.mylifeos.app.ui.screens.PlannerScreen
import com.mylifeos.app.ui.screens.SettingsScreen
import com.mylifeos.app.ui.screens.StudyScreen
import com.mylifeos.app.ui.theme.MyLifeTheme
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicReference

sealed class MainDestination(val route: String, val labelRes: Int) {
    data object Home : MainDestination("home", R.string.nav_home)
    data object Planner : MainDestination("planner", R.string.nav_planner)
    data object Assistant : MainDestination("assistant", R.string.nav_assistant)
    data object Study : MainDestination("study", R.string.nav_study)
    data object Life : MainDestination("life", R.string.nav_life)
    data object Settings : MainDestination("settings", R.string.settings_title)
    data object Analytics : MainDestination("analytics", R.string.nav_analytics)
}

class MainActivity : FragmentActivity() {
    private val pendingRoute = MutableStateFlow<String?>(null)
    private val latestPrefsRef = AtomicReference<UserPreferences?>(null)
    private lateinit var appLockGuard: AppLockSessionGuard
    private lateinit var appLockController: AndroidBiometricAppLockController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureRouteFromIntent(intent)
        val app = application as MyLifeApplication
        appLockGuard = app.appLockGuard
        appLockController = AndroidBiometricAppLockController(
            activity = this,
            lockEnabledProvider = { latestPrefsRef.get()?.appLockEnabled == true }
        )
        val factory = MyLifeViewModelFactory(app)
        setContent {
            val viewModel: MyLifeViewModel = viewModel(factory = factory)
            val loadedPrefs by app.preferencesRepository.preferences.collectAsState(initial = null)
            val requestedRoute by pendingRoute.collectAsState()
            val isUnlocked by appLockGuard.isUnlocked.collectAsState()
            var lockError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(loadedPrefs) {
                if (loadedPrefs != null) {
                    latestPrefsRef.set(loadedPrefs)
                    val p = loadedPrefs!!
                    if (p.appLockEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        appLockGuard.onAppStarted(
                            lockEnabled = true,
                            lockOnBackground = p.appLockOnBackground,
                            timeoutSeconds = p.appLockTimeoutSeconds
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        appLockGuard.markUnlocked()
                    }
                }
            }

            val prefs = loadedPrefs ?: UserPreferences()
            val darkTheme = when (prefs.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val layoutDirection = if (prefs.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                MyLifeTheme(darkTheme = darkTheme) {
                    when {
                        loadedPrefs == null -> {
                            // Avoid flashing sensitive content before DataStore finishes loading lock status.
                            Surface(modifier = Modifier.fillMaxSize()) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            }
                        }
                        prefs.appLockEnabled && !isUnlocked -> {
                            val triggerPrompt: () -> Unit = {
                                lockError = null
                                appLockController.requestUnlock(
                                    title = "Unlock MyLife OS",
                                    subtitle = "Confirm with biometrics or your device screen lock",
                                    onAuthenticated = {
                                        lockError = null
                                        appLockGuard.markUnlocked()
                                    },
                                    onError = { message -> lockError = message }
                                )
                            }
                            LaunchedEffect(Unit) {
                                triggerPrompt()
                            }
                            MyLifeLockGateScreen(
                                errorMessage = lockError,
                                onUnlockClick = triggerPrompt
                            )
                        }
                        else -> {
                            MyLifeRootScaffold(
                                viewModel = viewModel,
                                pendingRoute = requestedRoute,
                                onRouteConsumed = { pendingRoute.value = null },
                                appLockController = appLockController,
                                appLockGuard = appLockGuard
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val prefs = latestPrefsRef.get() ?: return
        appLockGuard.onAppStarted(
            lockEnabled = prefs.appLockEnabled,
            lockOnBackground = prefs.appLockOnBackground,
            timeoutSeconds = prefs.appLockTimeoutSeconds
        )
    }

    override fun onStop() {
        val prefs = latestPrefsRef.get()
        if (prefs != null) {
            appLockGuard.onAppStopped(
                lockEnabled = prefs.appLockEnabled,
                lockOnBackground = prefs.appLockOnBackground,
                isChangingConfigurations = isChangingConfigurations
            )
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureRouteFromIntent(intent)
    }

    private fun captureRouteFromIntent(intent: Intent?) {
        val route = intent?.getStringExtra(ReminderNotificationHelper.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingRoute.value = route
        }
    }
}

@Composable
private fun MyLifeLockGateScreen(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "MyLife OS is locked",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Authenticate with Android biometrics or your device screen lock to view your personal records.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Button(onClick = onUnlockClick) {
                Text("Unlock")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyLifeRootScaffold(
    viewModel: MyLifeViewModel,
    pendingRoute: String?,
    onRouteConsumed: () -> Unit,
    appLockController: AppLockController,
    appLockGuard: AppLockSessionGuard
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: MainDestination.Home.route
    val isBusy by viewModel.isBusy.collectAsState()
    val uiError by viewModel.uiError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshReminderStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiError) {
        val message = uiError
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearUiError()
        }
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(MainDestination.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingRoute) {
        if (pendingRoute == MainDestination.Planner.route) {
            navigateTopLevel(MainDestination.Planner.route)
            onRouteConsumed()
        }
    }

    val bottomItems = listOf(
        MainDestination.Home to Icons.Outlined.Home,
        MainDestination.Planner to Icons.Outlined.CalendarMonth,
        MainDestination.Assistant to Icons.Outlined.AutoAwesome,
        MainDestination.Study to Icons.Outlined.MenuBook,
        MainDestination.Life to Icons.Outlined.GridView
    )

    val isSecondaryRoute = currentRoute == MainDestination.Settings.route ||
        currentRoute == MainDestination.Analytics.route

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            if (currentRoute == MainDestination.Analytics.route) {
                                stringResource(R.string.nav_analytics)
                            } else {
                                stringResource(R.string.app_name)
                            }
                        )
                    },
                    navigationIcon = {
                        if (isSecondaryRoute) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back)
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentRoute != MainDestination.Settings.route) {
                            IconButton(
                                onClick = {
                                    navController.navigate(MainDestination.Settings.route) {
                                        launchSingleTop = true
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.settings_title)
                                )
                            }
                        }
                    }
                )
                if (isBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        bottomBar = {
            if (!isSecondaryRoute) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomItems.forEach { (destination, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = { navigateTopLevel(destination.route) },
                            icon = { Icon(icon, contentDescription = stringResource(destination.labelRes)) },
                            label = { Text(stringResource(destination.labelRes)) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute != MainDestination.Assistant.route && !isSecondaryRoute) {
                FloatingActionButton(
                    onClick = { navigateTopLevel(MainDestination.Assistant.route) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = stringResource(R.string.nav_assistant))
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = MainDestination.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(MainDestination.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenPlanner = { navigateTopLevel(MainDestination.Planner.route) },
                    onOpenStudy = { navigateTopLevel(MainDestination.Study.route) },
                    onOpenAnalytics = {
                        navController.navigate(MainDestination.Analytics.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(MainDestination.Planner.route) { PlannerScreen(viewModel) }
            composable(MainDestination.Assistant.route) {
                AssistantScreen(
                    viewModel = viewModel,
                    onNavigate = { route ->
                        when (route) {
                            MainDestination.Settings.route,
                            MainDestination.Analytics.route -> navController.navigate(route) { launchSingleTop = true }
                            MainDestination.Home.route,
                            MainDestination.Planner.route,
                            MainDestination.Study.route,
                            MainDestination.Life.route -> navigateTopLevel(route)
                        }
                    }
                )
            }
            composable(MainDestination.Study.route) { StudyScreen(viewModel) }
            composable(MainDestination.Life.route) { LifeScreen(viewModel) }
            composable(MainDestination.Settings.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    appLockController = appLockController,
                    onAllowTransientSystemUi = { appLockGuard.allowTransientSystemUi() },
                    onLockNow = { appLockGuard.lockNow() },
                    onMarkUnlocked = { appLockGuard.markUnlocked() }
                )
            }
            composable(MainDestination.Analytics.route) { AnalyticsScreen(viewModel) }
        }
    }
}
