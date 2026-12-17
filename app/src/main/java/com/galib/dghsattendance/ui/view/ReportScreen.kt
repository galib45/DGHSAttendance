package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import com.galib.dghsattendance.ui.viewmodel.ReportState

/**
 * Shows a report's loading, error and content states. A session that has expired sends the user
 * to the login page, with a message.
 */
@Composable
fun <T> ReportScreen(
    state: ReportState<T>,
    backStack: NavBackStack<NavKey>,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit
) {
    val expiredMessage = stringResource(R.string.session_expired)
    LaunchedEffect(state) {
        if (state is ReportState.SessionExpired) {
            backStack.clear()
            backStack.add(RouteLogin)
            SnackbarManager.sendEvent(SnackbarEvent(expiredMessage))
        }
    }

    when (state) {
        is ReportState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        is ReportState.Loaded -> content(state.report)

        is ReportState.Failed -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }

        // The sign-in page is shown instead, so there's nothing to draw here.
        is ReportState.SessionExpired -> Box(modifier = Modifier.fillMaxSize())
    }
}
