package com.galib.dghsattendance.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.AppUpdater
import com.galib.dghsattendance.data.ReleaseInfo
import com.galib.dghsattendance.data.UpdateCheck
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateUiState
}

/**
 * Owns the update flow for the whole app: manual check, pending update on launch, download and
 * install. Messages go to the snackbar, so they show on whatever screen is open.
 */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val updater = AppUpdater(application)
    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    /** Set while a manual check is running, so repeated taps don't start more checks. */
    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()

    private var downloadJob: Job? = null

    init {
        // An update found by the weekly check (or an earlier manual check) that hasn't been installed yet.
        updater.pendingUpdate()?.let { _state.value = UpdateUiState.Available(it) }
    }

    fun checkForUpdates() {
        if (_checking.value || _state.value is UpdateUiState.Downloading) return
        _checking.value = true
        viewModelScope.launch {
            try {
                when (val check = updater.checkManually()) {
                    is UpdateCheck.Available -> _state.value = UpdateUiState.Available(check.release)
                    is UpdateCheck.UpToDate -> message(R.string.up_to_date)
                    is UpdateCheck.Failed -> message(check.message)
                }
            } finally {
                _checking.value = false
            }
        }
    }

    fun startUpdate(release: ReleaseInfo) {
        if (downloadJob?.isActive == true) return
        if (!updater.canInstallPackages()) {
            // Send the user to the setting that allows installs, then they tap Update again.
            getApplication<Application>().startActivity(updater.unknownSourcesSettingsIntent())
            _state.value = UpdateUiState.Available(release)
            viewModelScope.launch { message(R.string.allow_install_then_retry) }
            return
        }
        _state.value = UpdateUiState.Downloading(release, 0f)
        downloadJob = viewModelScope.launch {
            try {
                val apk = updater.download(release) { progress ->
                    _state.update { if (it is UpdateUiState.Downloading) it.copy(progress = progress) else it }
                }
                val intent = updater.installIntent(apk)
                val app = getApplication<Application>()
                if (intent.resolveActivity(app.packageManager) == null) {
                    _state.value = UpdateUiState.Idle
                    message(R.string.no_installer)
                } else {
                    app.startActivity(intent)
                    _state.value = UpdateUiState.Idle
                }
            } catch (e: CancellationException) {
                _state.value = UpdateUiState.Idle
                throw e
            } catch (e: Exception) {
                _state.value = UpdateUiState.Idle
                message(e.message ?: getApplication<Application>().getString(R.string.update_failed))
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        _state.value = UpdateUiState.Idle
    }

    fun skip(release: ReleaseInfo) {
        updater.skip(release.version)
        _state.value = UpdateUiState.Idle
    }

    /** Closes the prompt. The update stays pending and is offered again on the next launch. */
    fun later() {
        _state.value = UpdateUiState.Idle
    }

    private suspend fun message(text: String) = SnackbarManager.sendEvent(SnackbarEvent(text))

    private suspend fun message(resId: Int) = message(getApplication<Application>().getString(resId))
}
