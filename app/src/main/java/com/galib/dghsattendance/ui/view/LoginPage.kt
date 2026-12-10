package com.galib.dghsattendance.ui.view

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.galib.dghsattendance.R
import com.galib.dghsattendance.data.ApiException
import com.galib.dghsattendance.data.ApiResult
import com.galib.dghsattendance.data.AttendanceApi
import com.galib.dghsattendance.data.LoginPreferences
import com.galib.dghsattendance.data.isLoginRedirect
import androidx.compose.ui.platform.LocalContext
import com.galib.dghsattendance.domain.SnackbarEvent
import com.galib.dghsattendance.domain.SnackbarManager
import com.galib.dghsattendance.ui.theme.AppTypography
import com.galib.dghsattendance.ui.theme.brandFieldColors
import kotlinx.coroutines.launch

private const val REJECTED_MESSAGE = "Could not log in. Check your HRM email and password."

@Composable
fun LoginPage(backStack: NavBackStack<NavKey>) {
    val context = LocalContext.current
    // Start with the email from the last successful sign-in, so the user only types the password.
    var email by remember { mutableStateOf(LoginPreferences.savedEmail(context)) }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun validate(): Boolean {
        emailError = if (email.isBlank()) "Enter your HRM email" else ""
        passwordError = if (password.isBlank()) "Enter your HRM password" else ""

        return emailError.isEmpty() && passwordError.isEmpty()
    }

    fun submit() {
        // Hide the keyboard on every submit, so the result and the button are visible.
        keyboard?.hide()
        focusManager.clearFocus()
        loginError = null
        if (isLoading || !validate()) return
        isLoading = true
        scope.launch {
            val result = try {
                AttendanceApi.login(email, password)
            } finally {
                isLoading = false
            }
            when {
                // The server answers a failed login with the login page (200), a redirect to it,
                // or a 4xx status. Those all mean the credentials were rejected.
                result is ApiResult.Success || result.isLoginRedirect() ||
                    (result is ApiResult.Error && result.exception is ApiException.HttpError) ->
                    loginError = REJECTED_MESSAGE

                result is ApiResult.Error ->
                    loginError = result.exception.message ?: "Could not log in"

                else -> {
                    LoginPreferences.saveEmail(context, email)
                    SnackbarManager.sendEvent(SnackbarEvent("Successfully logged in"))
                    backStack.removeLastOrNull()
                    backStack.add(RouteHome)
                }
            }
        }
    }

    // The form sits in the upper part of the screen and scrolls with the keyboard.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 48.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Biometric \nAttendance System",
                style = AppTypography.headlineLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Sign in with your HRM account",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    if (it.isNotBlank()) emailError = ""
                    loginError = null
                },
                label = { Text("HRM Email") },
                isError = emailError.isNotEmpty(),
                supportingText = if (emailError.isNotEmpty()) {
                    { Text(emailError) }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentType = ContentType.EmailAddress },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    if (it.isNotBlank()) passwordError = ""
                    loginError = null
                },
                label = { Text("HRM Password") },
                trailingIcon = {
                    val toggleLabel = if (passwordVisible) "Hide password" else "Show password"
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            painterResource(
                                if (passwordVisible) R.drawable.round_visibility_off_24 else R.drawable.round_visibility_24
                            ),
                            contentDescription = toggleLabel
                        )
                    }
                },
                isError = passwordError.isNotEmpty(),
                supportingText = if (passwordError.isNotEmpty()) {
                    { Text(passwordError) }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentType = ContentType.Password },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                // Done on the keyboard submits the form, so the button never has to be reached under the keyboard.
                keyboardActions = KeyboardActions(onDone = { submit() })
            )

            // Persistent message: stays on screen until the user changes something, and screen readers announce it.
            loginError?.let { message ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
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
                    modifier = Modifier.height(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                ) else Text("LOGIN", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
