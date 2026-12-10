package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.ApiResult
import com.galib.dghsattendance.data.AttendanceApi
import com.galib.dghsattendance.data.ReportParser
import com.galib.dghsattendance.data.isLoginRedirect
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import com.galib.dghsattendance.ui.theme.AppTypography
import com.galib.dghsattendance.ui.theme.brandDatePickerColors
import com.galib.dghsattendance.ui.theme.brandFieldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private const val DATE_PATTERN = "dd/MM/yyyy"

/** Material's date picker reports dates as UTC midnight, so format them in UTC to avoid a day shift. */
private fun Long.toReportDate(): String =
    Instant.ofEpochMilli(this)
        .atZone(ZoneOffset.UTC)
        .format(DateTimeFormatter.ofPattern(DATE_PATTERN))

@Composable
fun IndividualSearchPage(backStack: NavBackStack<NavKey>) {
    // rememberSaveable: the entered values survive a trip to the report and back.
    var hrisId by rememberSaveable { mutableStateOf("") }
    var hrisIdError by rememberSaveable { mutableStateOf("") }
    var dateRangeError by rememberSaveable { mutableStateOf("") }
    val dateRangePickerState = rememberDateRangePickerState()
    var isDatePickerDialogOpen by rememberSaveable { mutableStateOf(false) }
    // The range the user confirmed in the picker. Only this is used for the search and the field.
    var confirmedStart by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmedEnd by rememberSaveable { mutableStateOf<Long?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val dateRangeText = if (confirmedStart != null && confirmedEnd != null) {
        "${confirmedStart!!.toReportDate()} to ${confirmedEnd!!.toReportDate()}"
    } else {
        ""
    }

    fun validate(): Boolean {
        hrisIdError = when {
            hrisId.isBlank() -> "Required"
            hrisId.toIntOrNull() == null -> "Not a valid HRIS Id"
            else -> ""
        }
        dateRangeError = if (confirmedStart == null || confirmedEnd == null) "Required" else ""

        return hrisIdError.isEmpty() && dateRangeError.isEmpty()
    }

    fun search(start: Long, end: Long) {
        isLoading = true
        scope.launch {
            val result = try {
                AttendanceApi.searchIndividual(
                    hrisId = hrisId,
                    fromDate = start.toReportDate(),
                    toDate = end.toReportDate()
                )
            } finally {
                isLoading = false
            }
            when {
                result.isLoginRedirect() -> {
                    backStack.clear()
                    backStack.add(RouteLogin)
                    SnackbarManager.sendEvent(SnackbarEvent("Session expired. Please log in"))
                }

                result is ApiResult.Redirect -> {
                    SnackbarManager.sendEvent(SnackbarEvent("Unexpected response from the server. Please try again."))
                }

                result is ApiResult.Error -> {
                    SnackbarManager.sendEvent(
                        SnackbarEvent(result.exception.message ?: "Something went wrong")
                    )
                }

                result is ApiResult.Success -> {
                    val report = withContext(Dispatchers.Default) {
                        ReportParser.parseIndividualReport(result.data)
                    }
                    backStack.add(RouteIndividualReport(report))
                }
            }
        }
    }

    fun submit() {
        // Hide the keyboard on every submit, so the result and the button are visible.
        keyboard?.hide()
        focusManager.clearFocus()
        val start = confirmedStart
        val end = confirmedEnd
        if (isLoading || !validate() || start == null || end == null) return
        search(start, end)
    }

    // The form sits in the upper part of the screen and scrolls with the keyboard.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 64.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Search for \nIndividual Report",
                style = AppTypography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                OutlinedTextField(
                    value = hrisId,
                    onValueChange = {
                        hrisId = it
                        if (it.isNotBlank()) hrisIdError = ""
                    },
                    label = { Text("HRIS Id") },
                    isError = hrisIdError.isNotEmpty(),
                    supportingText = if (hrisIdError.isNotEmpty()) {
                        { Text(hrisIdError) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onDone = { submit() }
                    )
                )
            }

            Column {
                Box {
                    OutlinedTextField(
                        value = dateRangeText,
                        onValueChange = {},
                        label = { Text("Date Range") },
                        isError = dateRangeError.isNotEmpty(),
                        supportingText = if (dateRangeError.isNotEmpty()) {
                            { Text(dateRangeError) }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true,
                        trailingIcon = {
                            Icon(
                                painterResource(R.drawable.round_date_range_24),
                                contentDescription = null
                            )
                        }
                    )
                    // A read-only text field swallows taps, so an invisible layer on top opens the picker
                    // from anywhere on the field.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Open date range picker",
                                onClick = { isDatePickerDialogOpen = true }
                            )
                            .semantics { contentDescription = "Select a date range" }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large,
                // Stays enabled while loading so the colours don't fade; taps are ignored instead.
                onClick = { if (!isLoading) submit() }
            ) {
                if (isLoading) CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary
                ) else Text("SEARCH", style = MaterialTheme.typography.titleMedium)
            }
            if (isDatePickerDialogOpen) {
                val start = dateRangePickerState.selectedStartDateMillis
                val end = dateRangePickerState.selectedEndDateMillis
                DatePickerDialog(
                    onDismissRequest = { isDatePickerDialogOpen = false },
                    colors = brandDatePickerColors(),
                    confirmButton = {
                        TextButton(
                            enabled = start != null && end != null,
                            onClick = {
                                if (start != null && end != null) {
                                    confirmedStart = start
                                    confirmedEnd = end
                                    dateRangeError = ""
                                    isDatePickerDialogOpen = false
                                }
                            }
                        ) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { isDatePickerDialogOpen = false }) { Text("CANCEL") }
                    }
                ) {
                    DateRangePicker(dateRangePickerState, colors = brandDatePickerColors())
                }
            }
        }
    }
}
