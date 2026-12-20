package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

private fun resolveWebClientId(context: Context): String? =
  try {
    context.getString(R.string.default_web_client_id).trim().takeIf { it.isNotEmpty() }
  } catch (e: Exception) {
    Log.e(AUTH_TAG, "Missing R.string.default_web_client_id", e)
    null
  }

/**
 * Silent auto-sign-in attempt on startup using GetGoogleIdOption (one option per request).
 * Returns the launched [Job] so interactive sign-in can cancel it before opening its sheet.
 */
fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager?,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
): Job? {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return null
  }
  if (credentialManager == null) {
    onUnauthenticated()
    return null
  }
  val activity = context.findActivity() ?: run {
    onUnauthenticated()
    return null
  }
  val clientId = resolveWebClientId(context) ?: run {
    onUnauthenticated()
    return null
  }

  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(true)
    .build()

  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()

  return scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.d(AUTH_TAG, "Silent auto-sign-in unavailable: ${e::class.java.simpleName}: ${e.message}")
      onUnauthenticated()
    }
  }
}

/**
 * Interactive Google Sign-In flow via Jetpack Credential Manager + Firebase Auth.
 * Uses GetSignInWithGoogleOption exclusively (one option per request).
 */
fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: (String) -> Unit = {},
): Job? {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return null
  }
  if (credentialManager == null) {
    onAuthError(context.getString(R.string.error_auth_unsupported))
    return null
  }
  val activity = context.findActivity() ?: run {
    Log.e(AUTH_TAG, "Unable to unwrap Activity from context: ${context::class.java.name}")
    onAuthError(context.getString(R.string.error_auth_no_activity))
    return null
  }
  val clientId = resolveWebClientId(context) ?: run {
    onAuthError(context.getString(R.string.error_auth_missing_client_id))
    return null
  }

  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()

  return scope.launch {
    try {
      Log.i(AUTH_TAG, "Launching interactive Google Sign-In via Credential Manager")
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        Log.i(AUTH_TAG, "Firebase Google Sign-In succeeded")
        onAuthSuccess()
      } else {
        Log.w(AUTH_TAG, "Unexpected credential type: ${cred::class.java.name} / ${cred.type}")
        onAuthError("نوع بيانات الاعتماد المستلمة غير مدعوم.")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
      onAuthCancelled(context.getString(R.string.error_auth_cancelled_detailed))
    } catch (e: CancellationException) {
      // Rethrow so LeftCompositionCancellationException on AuthScreen unmount never logs as failure
      throw e
    } catch (e: Exception) {
      Log.e(AUTH_TAG, "Google Sign-In failed: ${e::class.java.simpleName} (${e.message})", e)
      onAuthError(mapAuthErrorMessage(context, e))
    }
  }
}

private fun mapAuthErrorMessage(context: Context, error: Exception): String = when (error) {
  is NoCredentialException -> context.getString(R.string.error_auth_no_credential)
  is GetCredentialProviderConfigurationException ->
    context.getString(R.string.error_auth_provider_config)
  is GetCredentialUnsupportedException ->
    context.getString(R.string.error_auth_unsupported)
  is GetCredentialInterruptedException ->
    context.getString(R.string.error_auth_interrupted)
  is GetCredentialCustomException -> {
    val detail = error.message?.takeIf { it.isNotBlank() }
    if (detail != null && (detail.contains("developer", ignoreCase = true) || detail.contains("10"))) {
      context.getString(R.string.error_auth_invalid_config)
    } else {
      "${context.getString(R.string.error_auth_provider_config)} (${error.type})"
    }
  }
  is GetCredentialException -> {
    val detail = error.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: error.message
    if (detail != null) {
      "فشل تسجيل الدخول بحساب Google: $detail"
    } else {
      context.getString(R.string.error_auth_provider_config)
    }
  }
  is FirebaseNetworkException -> context.getString(R.string.error_auth_network)
  is FirebaseAuthException -> when (error.errorCode) {
    "ERROR_OPERATION_NOT_ALLOWED" -> context.getString(R.string.error_auth_disabled_provider)
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_INVALID_OAUTH_CLIENT",
    "ERROR_APP_NOT_AUTHORIZED" -> context.getString(R.string.error_auth_invalid_config)
    "ERROR_NETWORK_REQUEST_FAILED" -> context.getString(R.string.error_auth_network)
    "ERROR_USER_DISABLED" -> context.getString(R.string.error_auth_user_disabled)
    "ERROR_TOO_MANY_REQUESTS" -> context.getString(R.string.error_auth_too_many_requests)
    else -> "فشل التحقق من الحساب (${error.errorCode}): ${error.localizedMessage ?: "يرجى المحاولة مرة أخرى."}"
  }
  else -> error.localizedMessage?.takeIf { it.isNotBlank() }
    ?: "فشل تسجيل الدخول بحساب Google. يرجى المحاولة مرة أخرى."
}

fun performSignOut(
  credentialManager: CredentialManager?,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager?.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}
