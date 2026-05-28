package com.example.toktokfood

import android.content.Context
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

fun Throwable?.toAuthUserMessage(context: Context): String {
    if (this == null) return context.getString(R.string.auth_err_generic)
    return when (this) {
        is FirebaseAuthWeakPasswordException ->
            context.getString(R.string.auth_err_weak_password)
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException ->
            context.getString(R.string.auth_err_invalid_credentials)
        is FirebaseAuthUserCollisionException ->
            context.getString(R.string.auth_err_email_in_use)
        is FirebaseAuthException -> when (errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                context.getString(R.string.auth_err_email_in_use)
            "ERROR_INVALID_EMAIL" ->
                context.getString(R.string.auth_err_invalid_email)
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND",
            "ERROR_INVALID_CREDENTIAL" ->
                context.getString(R.string.auth_err_invalid_credentials)
            "ERROR_TOO_MANY_REQUESTS" ->
                context.getString(R.string.auth_err_too_many_requests)
            "ERROR_OPERATION_NOT_ALLOWED" ->
                context.getString(R.string.auth_err_not_allowed)
            else ->
                localizedMessage?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.auth_err_generic)
        }
        else ->
            localizedMessage?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.auth_err_generic)
    }
}
