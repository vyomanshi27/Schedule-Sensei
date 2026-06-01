package com.example.schedulesensei.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.schedulesensei.R
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.repository.SettingsRepository
import com.example.schedulesensei.nlp.NlpExtractor
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.ui.onboarding.OnboardingScreen
import com.example.schedulesensei.ui.screens.HistoryScreen
import com.example.schedulesensei.ui.screens.PendingScreen
import com.example.schedulesensei.ui.screens.ScheduleScreen
import com.example.schedulesensei.ui.screens.SettingsScreen
import com.example.schedulesensei.ui.theme.ScheduleSenseiTheme
import com.example.schedulesensei.ui.viewmodel.MainViewModel
import com.example.schedulesensei.ui.viewmodel.PendingEventsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import androidx.navigation.NavHostController

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var nlpExtractor: NlpExtractor
    @Inject lateinit var eventRepository: EventRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            handleSharedText(intent.getStringExtra(Intent.EXTRA_TEXT))
        }

        val onboardingDone = runBlocking { settingsRepository.onboardingCompleted.first() }

        setContent {
            ScheduleSenseiTheme {
                val navController = rememberNavController()
                var showOnboarding by remember { mutableStateOf(!onboardingDone) }

                if (showOnboarding) {
                    OnboardingScreen(onFinished = { showOnboarding = false })
                } else {
                    MainApp(navController)
                }
            }
        }
    }

    private fun handleSharedText(text: String?) {
        text?.let {
            CoroutineScope(Dispatchers.IO).launch {
                val events = nlpExtractor.extractEvents(it, "Manual Share")
                events.forEach { event ->
                    eventRepository.insertEvent(event.copy(status = EventStatus.PENDING))
                }
            }
        }
    }
}

@Composable
fun MainApp(navController: NavHostController) {
    val snackbarHostState = remember { SnackbarHostState() }
    val mainViewModel: MainViewModel = hiltViewModel()
    val pendingViewModel: PendingEventsViewModel = hiltViewModel()
    
    // Improvement 7: Listen for background auto-adds and show Undo Snackbar
    LaunchedEffect(Unit) {
        mainViewModel.autoAddEvents.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = "Auto-added: ${event.title}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long // Long is ~10s in M3
            )
            if (result == SnackbarResult.ActionPerformed) {
                mainViewModel.undoAutoAdd(event)
            }
        }
    }

    val items = listOf(
        Screen.Schedule,
        Screen.Pending,
        Screen.History,
        Screen.Settings
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(stringResource(screen.resourceId)) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController, startDestination = Screen.Schedule.route, Modifier.padding(innerPadding)) {
            composable(Screen.Schedule.route) { ScheduleScreen(hiltViewModel()) }
            composable(Screen.Pending.route) { 
                PendingScreen(viewModel = pendingViewModel, snackbarHostState = snackbarHostState) 
            }
            composable(Screen.History.route) { HistoryScreen(hiltViewModel()) }
            composable(Screen.Settings.route) { SettingsScreen(hiltViewModel()) }
        }
    }
}

sealed class Screen(val route: String, val resourceId: Int, val icon: ImageVector) {
    object Schedule : Screen("schedule", R.string.schedule_tab, Icons.Default.DateRange)
    object Pending : Screen("pending", R.string.pending_tab, Icons.Default.List)
    object History : Screen("history", R.string.history_tab, Icons.Default.History)
    object Settings : Screen("settings", R.string.settings_tab, Icons.Default.Settings)
}
