package com.mylifeos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.data.preferences.UserPreferences
import com.mylifeos.app.ui.MyLifeViewModel
import com.mylifeos.app.ui.MyLifeViewModelFactory
import com.mylifeos.app.ui.screens.AssistantScreen
import com.mylifeos.app.ui.screens.HomeScreen
import com.mylifeos.app.ui.screens.LifeScreen
import com.mylifeos.app.ui.screens.PlannerScreen
import com.mylifeos.app.ui.screens.SettingsScreen
import com.mylifeos.app.ui.screens.StudyScreen
import com.mylifeos.app.ui.theme.MyLifeTheme

sealed class MainDestination(val route: String, val labelRes: Int) {
    data object Home : MainDestination("home", R.string.nav_home)
    data object Planner : MainDestination("planner", R.string.nav_planner)
    data object Assistant : MainDestination("assistant", R.string.nav_assistant)
    data object Study : MainDestination("study", R.string.nav_study)
    data object Life : MainDestination("life", R.string.nav_life)
    data object Settings : MainDestination("settings", R.string.settings_title)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MyLifeApplication
        val factory = MyLifeViewModelFactory(app)
        setContent {
            val viewModel: MyLifeViewModel = viewModel(factory = factory)
            val prefs by viewModel.preferences.collectAsState(initial = UserPreferences())
            val darkTheme = when (prefs.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val layoutDirection = if (prefs.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                MyLifeTheme(darkTheme = darkTheme) {
                    MyLifeRootScaffold(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyLifeRootScaffold(viewModel: MyLifeViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: MainDestination.Home.route

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(MainDestination.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val bottomItems = listOf(
        MainDestination.Home to Icons.Outlined.Home,
        MainDestination.Planner to Icons.Outlined.CalendarMonth,
        MainDestination.Assistant to Icons.Outlined.AutoAwesome,
        MainDestination.Study to Icons.Outlined.MenuBook,
        MainDestination.Life to Icons.Outlined.GridView
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                navigationIcon = {
                    if (currentRoute == MainDestination.Settings.route) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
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
        },
        bottomBar = {
            if (currentRoute != MainDestination.Settings.route) {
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
            if (currentRoute != MainDestination.Assistant.route && currentRoute != MainDestination.Settings.route) {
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
                    onOpenStudy = { navigateTopLevel(MainDestination.Study.route) }
                )
            }
            composable(MainDestination.Planner.route) { PlannerScreen(viewModel) }
            composable(MainDestination.Assistant.route) { AssistantScreen(viewModel) }
            composable(MainDestination.Study.route) { StudyScreen(viewModel) }
            composable(MainDestination.Life.route) { LifeScreen(viewModel) }
            composable(MainDestination.Settings.route) { SettingsScreen(viewModel) }
        }
    }
}
