package com.galib.dghsattendance.ui.view

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.galib.dghsattendance.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A small metric tile used in the insight cards of both report screens. */
@Composable
fun InsightTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Opens the phone's dialler with the number. Nothing is dialled until the user confirms. */
@Composable
fun DialLink(number: String, color: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val callLabel = stringResource(R.string.call_number, number)
    Text(
        text = number,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = modifier
            .padding(top = 4.dp)
            .clickable(onClickLabel = callLabel) {
                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$number".toUri()))
            }
    )
}
