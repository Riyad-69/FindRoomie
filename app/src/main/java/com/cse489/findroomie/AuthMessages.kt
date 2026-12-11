package com.cse489.findroomie

import android.content.Context
import com.google.firebase.auth.FirebaseAuthException

/** Maps Firebase auth failures to safe, human-readable messages. */
object AuthMessages {
    fun forError(context: Context, error: Exception): String {
        val code = (error as? FirebaseAuthException)?.errorCode
        val message = when (code) {
            "ERROR_INVALID_EMAIL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_INVALID_LOGIN_CREDENTIALS" -> R.string.error_invalid_credentials
            "ERROR_USER_NOT_FOUND" -> R.string.error_user_not_found
            "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.error_email_in_use
            "ERROR_WEAK_PASSWORD" -> R.string.error_password_short
            "ERROR_TOO_MANY_REQUESTS" -> R.string.error_too_many_requests
            "ERROR_NETWORK_REQUEST_FAILED" -> R.string.error_network
            else -> R.string.error_generic
        }
        return context.getString(message)
    }
}
