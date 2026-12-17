package com.galib.dghsattendance.ui.view

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.FacilityInsights
import com.galib.dghsattendance.data.FacilityReport
import com.galib.dghsattendance.data.FacilityReportEntry
import com.galib.dghsattendance.data.FacilityReportSummary
import com.galib.dghsattendance.data.formatDecimal
import com.galib.dghsattendance.data.insights
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import com.galib.dghsattendance.ui.theme.LocalStatusPalette
import com.galib.dghsattendance.ui.theme.brandCardColors
import com.galib.dghsattendance.ui.theme.colorFor
import com.galib.dghsattendance.ui.viewmodel.FacilityReportViewModel
import kotlinx.coroutines.launch

@Composable
fun FacilityReportPage(backStack: NavBackStack<NavKey>, route: RouteFacilityReport) {
    val viewModel: FacilityReportViewModel = viewModel(
        factory = viewModelFactory {
            initializer { FacilityReportViewModel(route.facilityCode) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportScreen(state, backStack, onRetry = viewModel::load) { report ->
        FacilityReportContent(report)
    }
}

@Composable
private fun FacilityReportContent(report: FacilityReport) {
    var nameQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val insights = remember(report) { report.insights() }
    val filteredDetails = remember(report.details, nameQuery, statusFilter) {
        report.details.filter { entry ->
            (nameQuery.isBlank() || entry.name.contains(nameQuery.trim(), ignoreCase = true)) &&
                matchesStatusFilter(entry, statusFilter)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Summary Card
        report.summary?.let { summary ->
            item { SummaryCard(summary = summary) }
            item { AttendanceStatsRow(summary = summary) }
        }
        if (report.details.isNotEmpty()) {
            item { FacilityInsightsCard(insights = insights) }
        }

        // Details Header
        item {
            Text(
                text = stringResource(R.string.staff_details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nameQuery,
                onValueChange = { nameQuery = it },
                label = { Text(stringResource(R.string.search_by_name)) },
                leadingIcon = { Icon(painterResource(R.drawable.round_search_24), contentDescription = null) },
                trailingIcon = {
                    if (nameQuery.isNotEmpty()) {
                        IconButton(onClick = { nameQuery = "" }) {
                            Icon(
                                painterResource(R.drawable.round_clear_24),
                                contentDescription = stringResource(R.string.clear)
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            StatusFilterRow(
                selected = statusFilter,
                counts = insights,
                onSelect = { statusFilter = it }
            )
            if (nameQuery.isNotBlank() || statusFilter != null) {
                Text(
                    text = stringResource(R.string.staff_of_total, filteredDetails.size, report.details.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Staff Detail Entries
        if (filteredDetails.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_staff_records),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredDetails) { entry ->
                StaffEntryCard(entry = entry)
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: FacilityReportSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = summary.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = stringResource(R.string.facility_code, summary.code),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
            )
            SummaryRow(label = stringResource(R.string.division), value = summary.division)
            SummaryRow(label = stringResource(R.string.district), value = summary.district)
            SummaryRow(label = stringResource(R.string.upazila), value = summary.upazila)
            SummaryRow(label = stringResource(R.string.report_date), value = summary.reportDate)
            SummaryRow(label = stringResource(R.string.total_staff), value = summary.totalStaffs)
            if (summary.printedAt.isNotBlank()) {
                SummaryRow(label = stringResource(R.string.generated), value = summary.printedAt)
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/** Staff-list filter. Null means everyone. "Late" filters by status; the rest by attendance type. */
private fun matchesStatusFilter(entry: FacilityReportEntry, filter: String?): Boolean = when (filter) {
    null -> true
    "Late" -> entry.status.equals("Late", ignoreCase = true)
    else -> entry.type.equals(filter, ignoreCase = true)
}

@Composable
private fun StatusFilterRow(
    selected: String?,
    counts: FacilityInsights,
    onSelect: (String?) -> Unit
) {
    val options = listOf(
        null to stringResource(R.string.filter_all, counts.staff),
        "Present" to stringResource(R.string.filter_present, counts.present),
        "Absent" to stringResource(R.string.filter_absent, counts.absent),
        "Leave" to stringResource(R.string.filter_leave, counts.leave),
        "Late" to stringResource(R.string.filter_late, counts.late)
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
private fun FacilityInsightsCard(insights: FacilityInsights) {
    val palette = LocalStatusPalette.current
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
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    R.string.attendance_rate,
                    formatDecimal(insights.attendanceRate, 0),
                    insights.staff
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { insights.attendanceRate / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.onTime,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightTile(stringResource(R.string.tile_on_time), "${insights.onTime}", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_late), "${insights.late}", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_face_verified), "${insights.faceVerified}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightTile(stringResource(R.string.tile_avg_checkin), insights.averageCheckIn ?: "—", Modifier.weight(1f))
                InsightTile(stringResource(R.string.tile_no_checkout), "${insights.missingCheckOut}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AttendanceStatsRow(summary: FacilityReportSummary) {
    val palette = LocalStatusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatChip(
            label = stringResource(R.string.stat_present),
            value = summary.present,
            color = palette.onTime,
            modifier = Modifier.weight(1f)
        )
        StatChip(
            label = stringResource(R.string.stat_on_leave),
            value = summary.leave,
            color = palette.leave,
            modifier = Modifier.weight(1f)
        )
        StatChip(
            label = stringResource(R.string.stat_absent),
            value = summary.absent,
            color = palette.absent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun StaffEntryCard(entry: FacilityReportEntry) {
    val status = if (entry.status.trim().isBlank()) entry.type else entry.status
    val statusColor = LocalStatusPalette.current.colorFor(status)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val copyHint = stringResource(R.string.copy_hint)
    val copiedHint = stringResource(R.string.copied_hris, entry.hrisId)

    Card(
        colors = brandCardColors(),
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onLongClick = {
                copyToClipboard(context, entry.hrisId, entry.name)
                scope.launch { SnackbarManager.sendEvent(SnackbarEvent(copiedHint)) }
            },
            onClick = {
                scope.launch { SnackbarManager.sendEvent(SnackbarEvent(copyHint)) }
            }
        ),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Name + Status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = status,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.designation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(R.string.hris_id_value, entry.hrisId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.mobile.isNotBlank()) {
                DialLink(number = entry.mobile, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            // Duration is worked out from the punches (the site doesn't send one).
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TimeItem(stringResource(R.string.entry_in), entry.inTime)
                TimeItem(stringResource(R.string.entry_out), entry.outTime)
                TimeItem(stringResource(R.string.entry_duration), entry.duration)
            }
        }
    }
}

@Composable
private fun TimeItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium)
    }
}
