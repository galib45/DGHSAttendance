package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.ApiResult
import com.galib.dghsattendance.data.AttendanceApi
import com.galib.dghsattendance.data.ReleaseInfo
import com.galib.dghsattendance.data.formatDecimal
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import com.galib.dghsattendance.ui.theme.AppTheme
import com.galib.dghsattendance.ui.viewmodel.FacilitySearchViewModel
import com.galib.dghsattendance.ui.viewmodel.UpdateUiState
import com.galib.dghsattendance.ui.viewmodel.UpdateViewModel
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
    val updateViewModel: UpdateViewModel = viewModel()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val checkingForUpdate by updateViewModel.checking.collectAsStateWithLifecycle()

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
                        SnackbarResult.ActionPerformed -> event.onAction?.invoke()
                        SnackbarResult.Dismissed -> event.onDismiss?.invoke()
                    }
                }
            }
        }
    }

    // Re-check the session whenever the app comes to the foreground.
    LifecycleResumeEffect(Unit) {
        scope.launch { verifySession(backStack, app.getString(R.string.session_expired)) }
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
                            onLogout = { logout() },
                            onCheckUpdate = { updateViewModel.checkForUpdates() },
                            checkingForUpdate = checkingForUpdate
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
                        entry<RouteIndividualReport> { route ->
                            IndividualReportPage(backStack, route)
                        }
                        entry<RouteFacilitySearch> {
                            FacilitySearchPage(
                                backStack,
                                viewModel(factory = FacilitySearchViewModel.Factory(app.facilityRepository))
                            )
                        }
                        entry<RouteFacilityReport> { route ->
                            FacilityReportPage(backStack, route)
                        }
                    },
                )
            }
        }

        screen()

        when (val state = updateState) {
            is UpdateUiState.Available -> UpdateDialog(
                release = state.release,
                onUpdate = { updateViewModel.startUpdate(state.release) },
                onSkip = { updateViewModel.skip(state.release) },
                onLater = { updateViewModel.later() }
            )
            is UpdateUiState.Downloading -> DownloadDialog(
                progress = state.progress,
                onCancel = { updateViewModel.cancelDownload() }
            )
            UpdateUiState.Idle -> Unit
        }
    }
}

/** Adds a report to the back stack, unless the report is already the top screen (a double tap). */
fun NavBackStack<NavKey>.pushReport(route: NavKey) {
    if (lastOrNull()?.javaClass != route.javaClass) add(route)
}

/**
 * Prompt shown when an update is available. "Later" keeps the update pending for the next launch;
 * "Skip" hides this version until a newer one is released.
 */
@Composable
fun UpdateDialog(
    release: ReleaseInfo,
    onUpdate: () -> Unit,
    onSkip: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        title = {
            Text(stringResource(R.string.update_available_title), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(release.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.update_size, formatFileSize(release.sizeBytes)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.release_notes),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = release.changelog.ifBlank { stringResource(R.string.no_release_notes) },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onUpdate) { Text(stringResource(R.string.update_now)) }
        },
        dismissButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onLater) { Text(stringResource(R.string.later)) }
                TextButton(onClick = onSkip) { Text(stringResource(R.string.skip_this_version)) }
            }
        }
    )
}

/** Progress while the APK downloads. Only Cancel closes it, so a stray tap can't abandon the download. */
@Composable
fun DownloadDialog(progress: Float, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = {
            Text(stringResource(R.string.downloading_update), style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    )
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 * 1024 -> "${formatDecimal(bytes / (1024.0 * 1024 * 1024), 1)} GB"
    bytes >= 1024 * 1024 -> "${formatDecimal(bytes / (1024.0 * 1024), 1)} MB"
    bytes >= 1024 -> "${formatDecimal(bytes / 1024.0, 1)} KB"
    else -> "$bytes B"
}

/** Last time an offline notice was shown. Used so a dropped connection doesn't repeat the message on every resume. */
private object OfflineNotice {
    var lastShownAt = 0L
    const val GAP_MILLIS = 10 * 60 * 1000L
}

/**
 * Checks the server session and adjusts navigation.
 *
 * - On the splash screen (cold start): signed in goes to Home; otherwise Login.
 * - Elsewhere: only an expired session moves the user to Login. Network errors just show a
 *   message, so the user keeps the screen they were on.
 */
private suspend fun verifySession(backStack: NavBackStack<NavKey>, expiredMessage: String) {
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
                SnackbarManager.sendEvent(SnackbarEvent(expiredMessage))
            }
        }

        result is ApiResult.Error -> {
            // A cold start can't be verified offline, so let the user see the login screen.
            if (onSplash) goToLogin()
            val now = System.currentTimeMillis()
            if (onSplash || now - OfflineNotice.lastShownAt > OfflineNotice.GAP_MILLIS) {
                OfflineNotice.lastShownAt = now
                SnackbarManager.sendEvent(
                    SnackbarEvent(
                        result.exception.message ?: "",
                        duration = SnackbarDuration.Long
                    )
                )
            }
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

/** Only the search inputs are stored in the route. The report is loaded by its screen. */
@Serializable
data class RouteIndividualReport(
    val hrisId: String,
    val fromDate: String,
    val toDate: String
) : NavKey

@Serializable
data object RouteFacilitySearch : NavKey

/** Only the facility code is stored in the route. The report is loaded by its screen. */
@Serializable
data class RouteFacilityReport(
    val facilityCode: String
) : NavKey
