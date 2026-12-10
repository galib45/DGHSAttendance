package com.galib.dghsattendance.ui.view

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R

/** Title shown in the top bar for each screen. */
fun routeTitle(key: NavKey?): String = when (key) {
    RouteHome -> "Home"
    RouteFacilitySearch, is RouteFacilityReport -> "Daily Summary"
    RouteIndividualSearch, is RouteIndividualReport -> "Individual Report"
    else -> ""
}

/**
 * Top app bar for every signed-in screen.
 *
 * - Back arrow when the page was opened from another page.
 * - Home icon to jump straight to the home page from anywhere.
 * - A labelled "Log out" action, so logging out is never a mystery.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onLogout: () -> Unit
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
                    Icon(painterResource(R.drawable.ic_nav_back), contentDescription = "Back")
                }
            }
        },
        actions = {
            TextButton(onClick = onLogout) {
                Text("Log out", style = MaterialTheme.typography.labelLarge)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
//            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
//            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
//            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    )
}
