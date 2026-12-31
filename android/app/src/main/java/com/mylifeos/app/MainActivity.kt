package com.mylifeos.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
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

sealed class MainDestination(val route: String, val labelRes: Int) {
    data object Home : MainDestination("home", R.string.nav_home)
    data object Planner : MainDestination("planner", R.string.nav_planner)
    data object Assistant : MainDestination("assistant", R.string.nav_assistant)
    data object Study : MainDestination("study", R.string.nav_study)
    data object Life : MainDestination("life", R.string.nav_life)
    data object Settings : MainDestination("settings", R.string.settings_title)
    data object Analytics : MainDestination("analytics", R.string.nav_analytics)
}

class MainActivity : ComponentActivity() {
    private val pendingRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureRouteFromIntent(intent)
        val app = application as MyLifeApplication
        val factory = MyLifeViewModelFactory(app)
        setContent {
            val viewModel: MyLifeViewModel = viewModel(factory = factory)
            val prefs by viewModel.preferences.collectAsState(initial = UserPreferences())
            val requestedRoute by pendingRoute.collectAsState()
            val darkTheme = when (prefs.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val layoutDirection = if (prefs.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                MyLifeTheme(darkTheme = darkTheme) {
                    MyLifeRootScaffold(
                        viewModel = viewModel,
                        pendingRoute = requestedRoute,
                        onRouteConsumed = { pendingRoute.value = null }
                    )
                }
            }
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyLifeRootScaffold(
    viewModel: MyLifeViewModel,
    pendingRoute: String?,
    onRouteConsumed: () -> Unit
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
            composable(MainDestination.Assistant.route) { AssistantScreen(viewModel) }
            composable(MainDestination.Study.route) { StudyScreen(viewModel) }
            composable(MainDestination.Life.route) { LifeScreen(viewModel) }
            composable(MainDestination.Settings.route) { SettingsScreen(viewModel) }
            composable(MainDestination.Analytics.route) { AnalyticsScreen(viewModel) }
        }
    }
}
