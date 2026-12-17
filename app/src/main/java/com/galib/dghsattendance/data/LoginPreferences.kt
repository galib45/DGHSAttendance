package com.galib.dghsattendance.data

import android.content.Context
import androidx.core.content.edit

/**
 * Remembers the HRM email between app launches and phone restarts.
 *
 * Only the email is stored, in the app's private SharedPreferences. The password is never saved.
 * Logging out keeps the email, so the next sign-in starts with it filled in.
 */
object LoginPreferences {
    private const val PREFS = "login_prefs"
    private const val KEY_EMAIL = "email"

    fun savedEmail(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EMAIL, "")
            .orEmpty()

    fun saveEmail(context: Context, email: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_EMAIL, email.trim())
        }
    }
}
