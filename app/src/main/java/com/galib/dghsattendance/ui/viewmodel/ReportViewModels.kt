package com.galib.dghsattendance.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galib.dghsattendance.data.AttendanceApi
import com.galib.dghsattendance.data.FacilityReport
import com.galib.dghsattendance.data.IndividualReport
import com.galib.dghsattendance.data.ReportParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads an individual report from the search inputs. The route only carries those inputs, so the
 * report is fetched here, not passed through navigation (which would store the whole report).
 */
class IndividualReportViewModel(
    private val hrisId: String,
    private val fromDate: String,
    private val toDate: String
) : ViewModel() {
    private val _state = MutableStateFlow<ReportState<IndividualReport>>(ReportState.Loading)
    val state: StateFlow<ReportState<IndividualReport>> = _state.asStateFlow()
    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        job?.cancel()
        _state.value = ReportState.Loading
        job = viewModelScope.launch {
            _state.value = loadReport(
                fetch = { AttendanceApi.searchIndividual(hrisId, fromDate, toDate) },
                parse = ReportParser::parseIndividualReport
            )
        }
    }
}

/** Loads a facility's daily report from its facility code. */
class FacilityReportViewModel(private val facilityCode: String) : ViewModel() {
    private val _state = MutableStateFlow<ReportState<FacilityReport>>(ReportState.Loading)
    val state: StateFlow<ReportState<FacilityReport>> = _state.asStateFlow()
    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        job?.cancel()
        _state.value = ReportState.Loading
        job = viewModelScope.launch {
            _state.value = loadReport(
                fetch = { AttendanceApi.searchFacility(facilityCode) },
                parse = ReportParser::parseFacilityReport
            )
        }
    }
}
