package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R

/** Title shown in the top bar for each screen. */
@Composable
fun routeTitle(key: NavKey?): String = when (key) {
    RouteHome -> stringResource(R.string.title_home)
    RouteFacilitySearch, is RouteFacilityReport -> stringResource(R.string.title_daily_summary)
    RouteIndividualSearch, is RouteIndividualReport -> stringResource(R.string.title_individual_report)
    else -> ""
}

/**
 * Top app bar for every signed-in screen.
 *
 * - Back arrow when the page was opened from another page.
 * - Check for updates (refresh icon), beside the labelled Log out action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onLogout: () -> Unit,
    onCheckUpdate: () -> Unit,
    checkingForUpdate: Boolean = false
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = {
            if (canGoBack) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.round_arrow_back_24),
                        contentDescription = stringResource(R.string.back)
                    )
                }
            }
        },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (checkingForUpdate) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(onClick = onCheckUpdate) {
                        Icon(
                            painterResource(R.drawable.update),
                            contentDescription = stringResource(R.string.check_for_updates)
                        )
                    }
                }
                TextButton(onClick = onLogout) {
                    Text(stringResource(R.string.log_out), style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
        )
    )
}
