package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.galib.dghsattendance.App
import com.galib.dghsattendance.data.ApiResult
import com.galib.dghsattendance.data.AttendanceApi
import com.galib.dghsattendance.data.FacilityReport
import com.galib.dghsattendance.data.IndividualReport
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import com.galib.dghsattendance.ui.theme.AppTheme
import com.galib.dghsattendance.ui.viewmodel.FacilitySearchViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Router() {
    val backStack = rememberNavBackStack(RouteSplash)
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val app = LocalContext.current.applicationContext as App

    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            SnackbarManager.events.collect { event ->
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = event.duration,
                        withDismissAction = event.onDismiss != null
                    )

                    when (result) {
                        SnackbarResult.Dismissed -> event.onAction?.invoke()
                        SnackbarResult.ActionPerformed -> event.onDismiss?.invoke()
                    }
                }
            }
        }
    }

    // Re-check the session whenever the app comes to the foreground.
    LifecycleResumeEffect(Unit) {
        scope.launch { verifySession(backStack) }
        onPauseOrDispose {}
    }

    AppTheme(dynamicColor = false) {
        val current = backStack.lastOrNull()
        // The top bar and side menu appear on every signed-in screen, not on splash or login.
        val showChrome = current != null && current != RouteSplash && current != RouteLogin

        // A brand gradient behind every screen, including the status bar. It fades slowly
        // so the teal stays visible over the top half and only reaches the background at the bottom.
        val top = MaterialTheme.colorScheme.primaryContainer
        val bottom = MaterialTheme.colorScheme.background
        val brandBackground = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to top,
                0.3f to lerp(top, bottom, 0.4f),
                1f to bottom
            )
        )

        // Home is one tap from the top bar, so going home never means backing out page by page.
        fun goHome() {
            backStack.clear()
            backStack.add(RouteHome)
        }

        fun logout() {
            AttendanceApi.logout()
            backStack.clear()
            backStack.add(RouteLogin)
        }

        val screen: @Composable () -> Unit = {
            Scaffold(
                modifier = Modifier.background(brandBackground),
                containerColor = Color.Transparent,
                // Transparent containers would otherwise make text fall back to black.
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = {
                    if (showChrome) {
                        AppTopBar(
                            title = routeTitle(current),
                            canGoBack = backStack.size > 1,
                            onBack = { backStack.removeLastOrNull() },
                            onHome = { goHome() },
                            onLogout = { logout() }
                        )
                    }
                },
                // imePadding keeps messages visible above the on-screen keyboard (the app draws edge to edge).
                snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.imePadding()) }
            ) { innerPadding ->
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    modifier = Modifier.padding(innerPadding),
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator()
                    ),
                    entryProvider = entryProvider {
                        entry<RouteSplash> {
                            SplashPage(backStack)
                        }
                        entry<RouteHome> { HomePage(backStack) }
                        entry<RouteLogin> { LoginPage(backStack) }
                        entry<RouteIndividualSearch> { IndividualSearchPage(backStack) }
                        entry<RouteIndividualReport> { data ->
                            IndividualReportPage(backStack, data.report)
                        }
                        entry<RouteFacilitySearch> {
                            FacilitySearchPage(
                                backStack,
                                viewModel(factory = FacilitySearchViewModel.Factory(app.facilityRepository))
                            )
                        }
                        entry<RouteFacilityReport> { data ->
                            FacilityReportPage(backStack, data.report)
                        }
                    },
                )
            }
        }

        screen()
    }
}

/**
 * Checks the server session and adjusts navigation.
 *
 * - On the splash screen (cold start): signed in goes to Home; otherwise Login.
 * - Elsewhere: only an expired session moves the user to Login. Network errors just show a
 *   message, so the user keeps the screen they were on.
 */
private suspend fun verifySession(backStack: NavBackStack<NavKey>) {
    val onSplash = backStack.size == 1 && backStack.last() == RouteSplash
    val result = AttendanceApi.checkIfLoggedIn()

    fun goToLogin() {
        backStack.clear()
        backStack.add(RouteLogin)
    }

    when {
        result is ApiResult.Success -> {
            if (onSplash) {
                backStack.clear()
                backStack.add(RouteHome)
            }
        }

        result is ApiResult.Redirect -> {
            goToLogin()
            if (!onSplash) {
                SnackbarManager.sendEvent(SnackbarEvent("Session expired. Please log in"))
            }
        }

        result is ApiResult.Error -> {
            // A cold start can't be verified offline, so let the user see the login screen.
            if (onSplash) goToLogin()
            SnackbarManager.sendEvent(
                SnackbarEvent(
                    result.exception.message ?: "",
                    duration = SnackbarDuration.Long
                )
            )
        }
    }
}

@Serializable
data object RouteSplash : NavKey

@Serializable
data object RouteHome : NavKey

@Serializable
data object RouteLogin : NavKey

@Serializable
data object RouteIndividualSearch : NavKey

@Serializable
data class RouteIndividualReport(
    val report: IndividualReport
) : NavKey

@Serializable
data object RouteFacilitySearch : NavKey

@Serializable
data class RouteFacilityReport(
    val report: FacilityReport
) : NavKey
