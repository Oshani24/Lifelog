package com.lifelog.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lifelog.ui.screens.auth.CreateAccountScreen
import com.lifelog.ui.screens.auth.LandingScreen
import com.lifelog.ui.screens.auth.WelcomeBackScreen
import com.lifelog.ui.screens.calendar.CalendarScreen
import com.lifelog.ui.screens.entry.CreateEntryScreen
import com.lifelog.ui.screens.entry.EntryDetailsScreen
import com.lifelog.ui.screens.home.HomeScreen
import com.lifelog.ui.screens.profile.ProfileScreen
import com.lifelog.ui.screens.timeline.TimelineScreen
import com.lifelog.ui.viewmodel.EntryViewModel
import com.lifelog.data.FirebaseAuthRepository
import com.lifelog.data.SettingsRepository
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Landing : Screen("landing", "Landing")
    object CreateAccount : Screen("create_account", "Create Account")
    object WelcomeBack : Screen("welcome_back", "Welcome Back")
    object Home : Screen("home", "Home", Icons.Filled.Home)
    object Timeline : Screen("timeline", "Timeline", Icons.Filled.Timeline)
    object Calendar : Screen("calendar", "Calendar", Icons.Filled.CalendarMonth)
    object Profile : Screen("profile", "Profile", Icons.Filled.Person)
    object CreateEntry : Screen("create_entry", "Add Entry")
    object EntryDetails : Screen("entry_details/{entryId}", "Entry Details") {
        fun createRoute(entryId: String) = "entry_details/$entryId"
    }
    object EditEntry : Screen("edit_entry/{entryId}", "Edit Entry") {
        fun createRoute(entryId: String) = "edit_entry/$entryId"
    }
}

@Composable
fun LifeLogApp(
    viewModel: EntryViewModel = viewModel(),
    settingsRepository: SettingsRepository
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navController = rememberNavController()
    val entries by viewModel.entries.collectAsState()
    val authState by settingsRepository.authStateFlow.collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()
    val authRepository = remember { FirebaseAuthRepository() }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val currentAuthState = authState
    if (currentAuthState == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    val username = currentAuthState.username
    val startDestination = if (currentAuthState.isAccountCreated) {
        Screen.WelcomeBack.route
    } else {
        Screen.Landing.route
    }

    val items = listOf(
        Screen.Home,
        Screen.Timeline,
        Screen.Calendar,
        Screen.Profile
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val showBottomBar = items.any { it.route == currentRoute }
    val showFab = showBottomBar

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    items.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon!!, contentDescription = screen.title) },
                            label = { Text(screen.title) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showFab) {
                FloatingActionButton(onClick = { navController.navigate(Screen.CreateEntry.route) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Entry")
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Landing.route) {
                LandingScreen(
                    onCreateAccount = {
                        authError = null
                        navController.navigate(Screen.CreateAccount.route)
                    },
                    onSignIn = {
                        authError = null
                        navController.navigate(Screen.WelcomeBack.route)
                    }
                )
            }
            composable(Screen.CreateAccount.route) {
                CreateAccountScreen(
                    isLoading = isAuthLoading,
                    externalError = authError,
                    onNavigateBack = {
                        authError = null
                        navController.popBackStack()
                    },
                    onAccountCreated = { name, email, password ->
                        coroutineScope.launch {
                            isAuthLoading = true
                            authError = null
                            val result = authRepository.signUp(name, email, password)
                            isAuthLoading = false
                            result.onSuccess {
                                settingsRepository.createAccount(name, email, password)
                                viewModel.syncWithCloud()
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }.onFailure { e ->
                                authError = e.localizedMessage ?: "Account creation failed."
                            }
                        }
                    },
                    onNavigateToSignIn = {
                        authError = null
                        navController.navigate(Screen.WelcomeBack.route)
                    }
                )
            }
            composable(Screen.WelcomeBack.route) {
                WelcomeBackScreen(
                    authState = currentAuthState,
                    isLoading = isAuthLoading,
                    externalError = authError,
                    onSignIn = { email, password ->
                        coroutineScope.launch {
                            isAuthLoading = true
                            authError = null
                            val result = authRepository.signIn(email, password)
                            isAuthLoading = false
                            result.onSuccess { user ->
                                val displayName = user.displayName?.takeIf { it.isNotBlank() }
                                    ?: currentAuthState.username
                                settingsRepository.createAccount(displayName, email, password)
                                viewModel.syncWithCloud()
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }.onFailure { e ->
                                authError = e.localizedMessage ?: "Sign in failed."
                            }
                        }
                    },
                    onNavigateToCreateAccount = {
                        authError = null
                        navController.navigate(Screen.CreateAccount.route)
                    }
                )
            }
            composable(Screen.Home.route) {
                HomeScreen(
                    entries = entries,
                    username = username,
                    profilePicUri = currentAuthState.profilePicUri,
                    onNavigateToCreateEntry = { navController.navigate(Screen.CreateEntry.route) },
                    onNavigateToEntryDetails = { id -> navController.navigate(Screen.EntryDetails.createRoute(id)) },
                    onNavigateToTimeline = { navController.navigate(Screen.Timeline.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    } },
                    onNavigateToProfile = { navController.navigate(Screen.Profile.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    } }
                )
            }
            composable(Screen.Timeline.route) {
                TimelineScreen(
                    entries = entries,
                    profilePicUri = currentAuthState.profilePicUri,
                    onNavigateToEntryDetails = { id -> navController.navigate(Screen.EntryDetails.createRoute(id)) },
                    onNavigateToProfile = { navController.navigate(Screen.Profile.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    } }
                )
            }
            composable(Screen.Calendar.route) {
                CalendarScreen(
                    entries = entries,
                    profilePicUri = currentAuthState.profilePicUri,
                    onNavigateToEntryDetails = { id -> navController.navigate(Screen.EntryDetails.createRoute(id)) },
                    onNavigateToCreateEntry = { navController.navigate(Screen.CreateEntry.route) },
                    onNavigateToProfile = { navController.navigate(Screen.Profile.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    } }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    settingsRepository = settingsRepository,
                    entries = entries,
                    onSyncNow = {
                        viewModel.syncWithCloud { message ->
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    },
                    onLogout = {
                        authRepository.signOut()
                        authError = null
                        navController.navigate(Screen.WelcomeBack.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.CreateEntry.route) {
                CreateEntryScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSaveEntry = { entry ->
                        viewModel.addEntry(entry)
                        navController.popBackStack()
                    }
                )
            }
            composable(Screen.EntryDetails.route) { backStackEntry ->
                val entryId = backStackEntry.arguments?.getString("entryId")
                val entry = entryId?.let { viewModel.getEntryById(it) }
                EntryDetailsScreen(
                    entry = entry,
                    onNavigateBack = { navController.popBackStack() },
                    onEdit = { 
                        entryId?.let { navController.navigate(Screen.EditEntry.createRoute(it)) } 
                    },
                    onDelete = {
                        entryId?.let { viewModel.deleteEntry(it) }
                        navController.popBackStack()
                    }
                )
            }
            composable(Screen.EditEntry.route) { backStackEntry ->
                val entryId = backStackEntry.arguments?.getString("entryId")
                val entryToEdit = entryId?.let { viewModel.getEntryById(it) }
                CreateEntryScreen(
                    existingEntry = entryToEdit,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveEntry = { updatedEntry ->
                        viewModel.updateEntry(updatedEntry)
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
