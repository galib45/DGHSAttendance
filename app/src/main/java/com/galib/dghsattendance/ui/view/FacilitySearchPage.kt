package com.galib.dghsattendance.ui.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.FacilityEntity
import com.galib.dghsattendance.ui.theme.brandCardColors
import com.galib.dghsattendance.ui.viewmodel.FacilitySearchViewModel

@Composable
fun FacilitySearchPage(backStack: NavBackStack<NavKey>, viewModel: FacilitySearchViewModel) {
    val divisions by viewModel.divisions.collectAsStateWithLifecycle()
    val districts by viewModel.districts.collectAsStateWithLifecycle()
    val upazilas  by viewModel.upazilas.collectAsStateWithLifecycle()
    val facilities by viewModel.facilities.collectAsStateWithLifecycle()

    val selectedDivision by viewModel.selectedDivision.collectAsStateWithLifecycle()
    val selectedDistrict by viewModel.selectedDistrict.collectAsStateWithLifecycle()
    val selectedUpazila  by viewModel.selectedUpazila.collectAsStateWithLifecycle()

    var nameQuery by rememberSaveable { mutableStateOf("") }

    val filteredFacilities = remember(facilities, nameQuery) {
        if (nameQuery.isBlank()) facilities
        else facilities.filter { it.name.contains(nameQuery.trim(), ignoreCase = true) }
    }

    val divisionLabel = stringResource(R.string.division)
    val districtLabel = stringResource(R.string.district)
    val upazilaLabel = stringResource(R.string.upazila)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FacilityDropdown(
            label     = divisionLabel,
            items     = divisions,
            selected  = selectedDivision,
            itemLabel = { it.name },
            onSelect  = viewModel::selectDivision
        )
        FacilityDropdown(
            label     = districtLabel,
            items     = districts,
            selected  = selectedDistrict,
            itemLabel = { it.name },
            onSelect  = viewModel::selectDistrict,
            onClear   = { viewModel.selectDistrict(null) },
            enabled   = selectedDivision != null
        )
        FacilityDropdown(
            label     = upazilaLabel,
            items     = upazilas,
            selected  = selectedUpazila,
            itemLabel = { it.name },
            onSelect  = viewModel::selectUpazila,
            onClear   = { viewModel.selectUpazila(null) },
            enabled   = selectedDistrict != null
        )

        HorizontalDivider()

        OutlinedTextField(
            value         = nameQuery,
            onValueChange = { nameQuery = it },
            label         = { Text(stringResource(R.string.search_by_name)) },
            leadingIcon   = { Icon(painterResource(R.drawable.round_search_24), contentDescription = null) },
            trailingIcon  = {
                if (nameQuery.isNotEmpty()) {
                    IconButton(onClick = { nameQuery = "" }) {
                        Icon(
                            painterResource(R.drawable.round_clear_24),
                            contentDescription = stringResource(R.string.clear_search)
                        )
                    }
                }
            },
            singleLine    = true,
            modifier      = Modifier.fillMaxWidth()
        )

        Text(
            text  = if (selectedDivision == null) {
                stringResource(R.string.choose_division_hint)
            } else {
                pluralStringResource(R.plurals.facility_count, filteredFacilities.size, filteredFacilities.size)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filteredFacilities, key = { it.id }) { facility ->
                FacilityCard(facility, onClick = {
                    backStack.pushReport(RouteFacilityReport(facilityCode = facility.code))
                })
            }
        }
    }
}

@Composable
fun FacilityCard(facility: FacilityEntity, onClick: (FacilityEntity) -> Unit) {
    Card(
        colors = brandCardColors(),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(facility) }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(facility.name, style = MaterialTheme.typography.titleSmall)
            Text(
                facility.type, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.facility_code, facility.code),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> FacilityDropdown(
    label: String,
    items: List<T>,
    selected: T?,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onClear: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val selectLabel = stringResource(R.string.select_item, label)
    val clearLabel = stringResource(R.string.clear_item, label)

    ExposedDropdownMenuBox(
        expanded         = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded }
    ) {
        OutlinedTextField(
            value         = selected?.let(itemLabel) ?: selectLabel,
            onValueChange = {},
            readOnly      = true,
            label         = { Text(label) },
            enabled       = enabled,
            trailingIcon  = {
                if (selected != null && onClear != null) {
                    IconButton(onClick = {
                        onClear()
                        expanded = false
                    }) {
                        Icon(painterResource(R.drawable.round_clear_24), contentDescription = clearLabel)
                    }
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded)
                }
            },
            modifier      = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text    = { Text(itemLabel(item)) },
                    onClick = { onSelect(item); expanded = false }
                )
            }
        }
    }
}
