package io.github.zeroone3010.yablogwriter

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.zeroone3010.yablogwriter.ui.AppViewModel.UiEvent
import io.github.zeroone3010.yablogwriter.ui.AppViewModel
import io.github.zeroone3010.yablogwriter.ui.screens.ComposeScreen
import io.github.zeroone3010.yablogwriter.ui.screens.DraftsScreen
import io.github.zeroone3010.yablogwriter.ui.screens.SettingsScreen
import io.github.zeroone3010.yablogwriter.ui.theme.MicroblogWriterTheme

private const val ROUTE_DRAFTS = "drafts"
private const val ROUTE_COMPOSE = "compose"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SETTINGS_WITH_ARGS = "settings?focusAccount={focusAccount}"
private const val ROUTE_SETTINGS_ACCOUNT = "settings?focusAccount=true"

data class NavItem(val route: String, val label: String, val icon: @Composable () -> Unit)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MicroblogWriterApp(
                authRedirectUri = intent?.data,
                onAuthRedirectConsumed = ::clearCallbackIntentData
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        setContent {
            MicroblogWriterApp(
                authRedirectUri = intent.data,
                onAuthRedirectConsumed = ::clearCallbackIntentData
            )
        }
    }

    private fun clearCallbackIntentData() {
        val currentIntent = intent ?: return
        if (currentIntent.data != null) {
            currentIntent.data = null
            setIntent(currentIntent)
        }
    }
}

@Composable
fun MicroblogWriterApp(
    authRedirectUri: Uri? = null,
    onAuthRedirectConsumed: () -> Unit = {},
    appViewModel: AppViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by appViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val beginSignIn: (String) -> Unit = { me ->
        appViewModel.beginSignIn(me) { url ->
            val viewIntent = Intent(Intent.ACTION_VIEW, url.toUri())
            navController.context.startActivity(viewIntent)
        }
    }

    LaunchedEffect(authRedirectUri) {
        authRedirectUri?.let { uri ->
            appViewModel.handleAuthRedirect(uri)
            onAuthRedirectConsumed()
        }
    }
    LaunchedEffect(Unit) {
        appViewModel.events.collect { event ->
            when (event) {
                UiEvent.NavigateToPosts -> {
                    navController.navigate(ROUTE_DRAFTS) {
                        popUpTo(ROUTE_DRAFTS) { inclusive = false }
                        launchSingleTop = true
                        restoreState = false
                    }
                }

                is UiEvent.PromptOpenInBrowser -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Post published.",
                        actionLabel = "Open published post",
                        withDismissAction = true
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        val browserIntent = Intent(Intent.ACTION_VIEW, event.url.toUri())
                        navController.context.startActivity(browserIntent)
                    }
                }
            }
        }
    }
    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = message, withDismissAction = true)
        appViewModel.clearStatusMessage()
    }

    val items = listOf(
        NavItem(ROUTE_DRAFTS, "Posts") { Icon(Icons.AutoMirrored.Filled.List, null) },
        NavItem(ROUTE_SETTINGS, "Settings") { Icon(Icons.Filled.Settings, null) }
    )
    var composeFocusMode by remember { mutableStateOf(false) }

    MicroblogWriterTheme(theme = uiState.settings.theme) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                AnimatedVisibility(
                    visible = !composeFocusMode,
                    enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 },
                    exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 2 }
                ) {
                    NavigationBar {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val destination = navBackStackEntry?.destination
                        items.forEach { item ->
                            NavigationBarItem(
                                selected = destination?.hierarchy?.any { navDestination ->
                                    val route = navDestination.route
                                    route == item.route || route?.startsWith("${item.route}?") == true
                                } == true,
                                onClick = {
                                    val fromCompose = destination?.route?.startsWith(ROUTE_COMPOSE) == true

                                    if (fromCompose) {
                                        appViewModel.saveDraft()
                                    }

                                    when (item.route) {
                                        ROUTE_DRAFTS -> {
                                            navController.navigate(ROUTE_DRAFTS) {
                                                popUpTo(ROUTE_DRAFTS) {
                                                    inclusive = false
                                                }
                                                launchSingleTop = true
                                                restoreState = false
                                            }
                                        }

                                        ROUTE_SETTINGS -> {
                                            navController.navigate(ROUTE_SETTINGS) {
                                                launchSingleTop = true
                                                restoreState = false
                                            }
                                        }
                                    }
                                },
                                icon = item.icon,
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(navController = navController, startDestination = ROUTE_DRAFTS, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
                composable(ROUTE_DRAFTS) {
                    DraftsScreen(
                        uiState = uiState,
                        vm = appViewModel,
                        onOpenEditor = { navController.navigate(ROUTE_COMPOSE) }
                    )
                }
                composable(ROUTE_COMPOSE) {
                    ComposeScreen(
                        uiState = uiState,
                        vm = appViewModel,
                        onRequireAuth = { navController.navigate(ROUTE_SETTINGS_ACCOUNT) },
                        onFocusModeChange = { composeFocusMode = it }
                    )
                }
                composable(
                    route = ROUTE_SETTINGS_WITH_ARGS,
                    arguments = listOf(navArgument("focusAccount") { type = NavType.BoolType; defaultValue = false })
                ) { backStackEntry ->
                    SettingsScreen(
                        uiState = uiState,
                        vm = appViewModel,
                        focusAccountSection = backStackEntry.arguments?.getBoolean("focusAccount") == true,
                        onStartSignIn = beginSignIn,
                        onLogout = appViewModel::logout
                    )
                }
            }
        }
    }
}
