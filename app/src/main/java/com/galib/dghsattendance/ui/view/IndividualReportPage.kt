package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import coil3.compose.AsyncImage
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.IndividualInsights
import com.galib.dghsattendance.data.IndividualReport
import com.galib.dghsattendance.data.IndividualReportEntry
import com.galib.dghsattendance.data.IndividualReportSummary
import com.galib.dghsattendance.data.formatDecimal
import com.galib.dghsattendance.data.insights
import com.galib.dghsattendance.ui.theme.LocalStatusPalette
import com.galib.dghsattendance.ui.theme.brandCardColors
import com.galib.dghsattendance.ui.theme.colorFor
import com.galib.dghsattendance.ui.viewmodel.IndividualReportViewModel

@Composable
fun IndividualReportPage(backStack: NavBackStack<NavKey>, route: RouteIndividualReport) {
    val viewModel: IndividualReportViewModel = viewModel(
        factory = viewModelFactory {
            initializer { IndividualReportViewModel(route.hrisId, route.fromDate, route.toDate) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportScreen(state, backStack, onRetry = viewModel::load) { report ->
        IndividualReportContent(report)
    }
}

@Composable
private fun IndividualReportContent(report: IndividualReport) {
    val insights = remember(report) { report.insights() }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val filteredDetails = remember(report.details, statusFilter) {
        report.details.filter { entry -> matchesStatusFilter(entry, statusFilter) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        report.summary?.let { summary ->
            item { SummaryCard(summary = summary) }
        }
        if (report.details.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_attendance_records),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        } else {
            item { InsightsCard(insights = insights) }
            // The filter row stays even when a filter matches nothing, so the user can always switch back.
            item {
                Text(
                    text = stringResource(R.string.attendance_details),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
                StatusFilterRow(
                    selected = statusFilter,
                    counts = insights,
                    onSelect = { statusFilter = it }
                )
            }
            if (filteredDetails.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.no_entries_match),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(filteredDetails) { entry ->
                    AttendanceEntryCard(entry = entry)
                }
            }
        }
    }
}

private fun matchesStatusFilter(entry: IndividualReportEntry, filter: String?): Boolean = when (filter) {
    null -> true
    "Late" -> entry.status.equals("Late", ignoreCase = true)
    "On Time" -> entry.status.equals("On Time", ignoreCase = true)
    "Absent" -> entry.type.equals("Absent", ignoreCase = true)
    "Others" -> !entry.status.equals("Late", ignoreCase = true) &&
            !entry.status.equals("On Time", ignoreCase = true) &&
            !entry.type.equals("Absent", ignoreCase = true)
    else -> true
}

@Composable
private fun StatusFilterRow(
    selected: String?,
    counts: IndividualInsights,
    onSelect: (String?) -> Unit
) {
    val options = listOf(
        null to stringResource(R.string.filter_all, counts.days),
        "Absent" to stringResource(R.string.filter_absent, counts.absent),
        "On Time" to stringResource(R.string.filter_on_time, counts.onTime),
        "Late" to stringResource(R.string.filter_late, counts.late),
        "Others" to stringResource(R.string.filter_others)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun SummaryCard(summary: IndividualReportSummary) {
    val palette = LocalStatusPalette.current
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = summary.hrmImageUrl.ifBlank { summary.biometricImage },
                    contentDescription = stringResource(R.string.profile_photo),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        summary.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = onContainer
                    )
                    Text(
                        summary.designation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer
                    )
                    Text(
                        stringResource(R.string.hris_id_value, summary.hrisId),
                        style = MaterialTheme.typography.bodySmall,
                        color = onContainer.copy(alpha = 0.8f)
                    )
                    if (summary.mobile.isNotBlank()) {
                        DialLink(number = summary.mobile, color = onContainer)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = onContainer.copy(alpha = 0.2f))
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.round_date_range_24),
                    contentDescription = null,
                    tint = onContainer,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(summary.dateRange, style = MaterialTheme.typography.bodyMedium, color = onContainer)
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${formatDecimal(summary.percentage, 1)}%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = onContainer
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.attendance_word),
                    style = MaterialTheme.typography.bodyMedium,
                    color = onContainer,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { summary.percentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = when {
                    summary.percentage >= 80f -> palette.onTime
                    summary.percentage >= 60f -> palette.late
                    else -> palette.absent
                },
                trackColor = onContainer.copy(alpha = 0.15f)
            )

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip(stringResource(R.string.stat_present), summary.present, palette.onTime, Modifier.weight(1f))
                StatChip(stringResource(R.string.stat_absent), summary.absent, palette.absent, Modifier.weight(1f))
                StatChip(stringResource(R.string.stat_leave), summary.leave, palette.leave, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip(stringResource(R.string.stat_total), summary.totalDays, onContainer, Modifier.weight(1f))
                StatChip(stringResource(R.string.stat_weekend), summary.weekend, palette.holiday, Modifier.weight(1f))
                StatChip(stringResource(R.string.stat_holiday), summary.holiday, palette.holiday, Modifier.weight(1f))
            }

            if (summary.printedAt.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.report_generated, summary.printedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = onContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: Int, valueColor: Color, modifier: Modifier = Modifier) {
    // One item for screen readers: "9 Total" rather than "9" and "Total" as separate stops.
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.3f))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "$value",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InsightsCard(insights: IndividualInsights) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.insights),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightTile(stringResource(R.string.tile_on_time), "${insights.onTime}", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_late), "${insights.late}", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_days), "${insights.days}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightTile(stringResource(R.string.tile_avg_checkin_am), insights.averageCheckIn ?: "—", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_avg_hours), insights.averageDailyHours ?: "—", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightTile(stringResource(R.string.tile_total_hours), insights.totalHours ?: "—", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_no_checkout), "${insights.missingCheckOut}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AttendanceEntryCard(entry: IndividualReportEntry) {
    val status = if (entry.status.trim().isBlank()) entry.type else entry.status
    Card(
        colors = brandCardColors(),
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        entry.date,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusBadge(status, LocalStatusPalette.current.colorFor(status))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    entry.facilityName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TimeItem(stringResource(R.string.entry_in), entry.inTime)
                    TimeItem(stringResource(R.string.entry_out), entry.outTime)
                    TimeItem(stringResource(R.string.entry_duration), entry.duration)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun TimeItem(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
