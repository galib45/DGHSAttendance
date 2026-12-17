package com.galib.dghsattendance.domain

import androidx.compose.material3.SnackbarDuration
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

data class SnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val duration: SnackbarDuration = SnackbarDuration.Short,
    /** Runs when the user taps the action. */
    val onAction: (() -> Unit)? = null,
    /** Runs when the message goes away without the action being tapped. */
    val onDismiss: (() -> Unit)? = null
)

object SnackbarManager {
    // Buffered, so a message sent while no screen is collecting is kept, and senders don't wait for it to be read.
    private val _events = Channel<SnackbarEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    suspend fun sendEvent(event: SnackbarEvent) {
        _events.send(event)
    }
}
