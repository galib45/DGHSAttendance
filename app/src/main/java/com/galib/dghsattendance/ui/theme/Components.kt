package com.galib.dghsattendance.ui.theme

import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CardColors
import androidx.compose.runtime.Composable

/** Text fields: teal focus ring, tinted fill, readable labels in both themes. */
@Composable
fun brandFieldColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = scheme.primary,
        unfocusedBorderColor = scheme.outline,
        errorBorderColor = scheme.error,
        focusedLabelColor = scheme.primary,
        unfocusedLabelColor = scheme.onSurfaceVariant,
        cursorColor = scheme.primary,
        focusedContainerColor = scheme.surfaceContainerHighest,
        unfocusedContainerColor = scheme.surfaceContainerHigh,
        focusedTrailingIconColor = scheme.primary,
        unfocusedTrailingIconColor = scheme.onSurfaceVariant,
        focusedLeadingIconColor = scheme.primary,
        unfocusedLeadingIconColor = scheme.onSurfaceVariant,
        focusedPlaceholderColor = scheme.onSurfaceVariant,
        unfocusedPlaceholderColor = scheme.onSurfaceVariant,
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        focusedSupportingTextColor = scheme.error,
        errorSupportingTextColor = scheme.error,
    )
}

/** Content cards on the report and search screens: a teal-tinted surface. */
@Composable
fun brandCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f),
    contentColor = MaterialTheme.colorScheme.onSurface
)

/** Date picker dialog and range picker: a deeper teal panel so the calendar reads as part of the brand. */
@Composable
fun brandDatePickerColors(): DatePickerColors {
    val scheme = MaterialTheme.colorScheme
    val text = scheme.onPrimaryContainer
    return DatePickerDefaults.colors(
        containerColor = scheme.primaryContainer,
        titleContentColor = text,
        headlineContentColor = text,
        weekdayContentColor = text.copy(alpha = 0.85f),
        navigationContentColor = text,
        yearContentColor = text,
        currentYearContentColor = text,
        selectedYearContainerColor = scheme.primary,
        selectedYearContentColor = scheme.onPrimary,
        dayContentColor = text,
        selectedDayContainerColor = scheme.primary,
        selectedDayContentColor = scheme.onPrimary,
        todayContentColor = text,
        todayDateBorderColor = text,
        dayInSelectionRangeContainerColor = scheme.surfaceContainer.copy(alpha = 0.3f),
        dayInSelectionRangeContentColor = scheme.onSurface,
    )
}