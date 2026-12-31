package com.mylifeos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.data.preferences.UserPreferences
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
        val prefsRepo = (application as MyLifeApplication).preferencesRepository
        setContent {
            val prefs by prefsRepo.preferences.collectAsState(initial = UserPreferences())
            val darkTheme = when (prefs.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val layoutDirection = if (prefs.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                MyLifeTheme(darkTheme = darkTheme) {
                    MyLifeRootScaffold()
                }
            }
        }
    }
}

@Composable
private fun MyLifeRootScaffold() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: MainDestination.Home.route
    var showQuickAi by remember { mutableStateOf(false) }

    val bottomItems = listOf(
        MainDestination.Home to Icons.Outlined.Home,
        MainDestination.Planner to Icons.Outlined.CalendarMonth,
        MainDestination.Assistant to Icons.Outlined.AutoAwesome,
        MainDestination.Study to Icons.Outlined.MenuBook,
        MainDestination.Life to Icons.Outlined.GridView
    )

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                bottomItems.forEach { (destination, icon) ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(MainDestination.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = stringResource(destination.labelRes)) },
                        label = { Text(stringResource(destination.labelRes)) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute != MainDestination.Assistant.route) {
                FloatingActionButton(
                    onClick = { showQuickAi = true },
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
            composable(MainDestination.Home.route) { PhaseOnePlaceholder(stringResource(R.string.home_greeting_preview)) }
            composable(MainDestination.Planner.route) { PhaseOnePlaceholder(stringResource(R.string.phase2_planner_notice)) }
            composable(MainDestination.Assistant.route) { PhaseOnePlaceholder(stringResource(R.string.phase7_ai_notice)) }
            composable(MainDestination.Study.route) { PhaseOnePlaceholder(stringResource(R.string.phase4_study_notice)) }
            composable(MainDestination.Life.route) { PhaseOnePlaceholder(stringResource(R.string.phase5_life_notice)) }
        }
    }

    if (showQuickAi) {
        // Phase 1 quick AI entry point modal is wired here and completed with full Gemini action layer in Phase 7.
        showQuickAi = false
        navController.navigate(MainDestination.Assistant.route)
    }
}

@Composable
private fun PhaseOnePlaceholder(label: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
    }
}
