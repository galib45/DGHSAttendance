package com.galib.dghsattendance.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.ApiException
import com.galib.dghsattendance.data.ApiResult
import com.galib.dghsattendance.data.AttendanceApi
import com.galib.dghsattendance.data.LoginPreferences
import com.galib.dghsattendance.data.isLoginRedirect
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val loginError: String? = null,
    val passwordVisible: Boolean = false,
    val isLoading: Boolean = false
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(
        // Start with the email from the last successful sign-in, so the user only types the password.
        LoginUiState(email = LoginPreferences.savedEmail(application))
    )
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update {
        it.copy(
            email = value,
            emailError = if (value.isNotBlank()) null else it.emailError,
            loginError = null
        )
    }

    fun onPasswordChange(value: String) = _state.update {
        it.copy(
            password = value,
            passwordError = if (value.isNotBlank()) null else it.passwordError,
            loginError = null
        )
    }

    fun togglePasswordVisibility() = _state.update { it.copy(passwordVisible = !it.passwordVisible) }

    /** Signs in. [onSuccess] runs once the server has accepted the credentials. */
    fun submit(onSuccess: () -> Unit) {
        val current = _state.value
        if (current.isLoading) return

        val app = getApplication<Application>()
        val emailError = if (current.email.isBlank()) app.getString(R.string.error_enter_email) else null
        val passwordError = if (current.password.isBlank()) app.getString(R.string.error_enter_password) else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _state.update { it.copy(emailError = null, passwordError = null, loginError = null, isLoading = true) }
        viewModelScope.launch {
            val result = AttendanceApi.login(current.email, current.password)
            _state.update { it.copy(isLoading = false) }
            when {
                // The server answers a failed login with the login page (200), a redirect to it,
                // or a 4xx status. Those all mean the credentials were rejected.
                result is ApiResult.Success || result.isLoginRedirect() ||
                    (result is ApiResult.Error && result.exception is ApiException.HttpError) ->
                    setLoginError(app.getString(R.string.login_rejected))

                result is ApiResult.Error ->
                    setLoginError(result.exception.message ?: app.getString(R.string.login_failed))

                else -> {
                    LoginPreferences.saveEmail(app, current.email)
                    SnackbarManager.sendEvent(SnackbarEvent(app.getString(R.string.logged_in)))
                    onSuccess()
                }
            }
        }
    }

    private fun setLoginError(message: String) = _state.update { it.copy(loginError = message) }
}
