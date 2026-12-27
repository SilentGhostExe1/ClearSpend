package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

/**
 * Unwraps ContextWrapper (e.g., Compose ModalBottomSheet / AlertDialog ContextThemeWrapper)
 * safely down to the host Activity.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Looks up the Google Sign-In web client ID generated from google-services.json
 * without failing compilation when that file is excluded from public CI builds.
 */
private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

/**
 * Silent auto-sign-in attempt on app startup using previously authorized accounts only.
 * Always falls back cleanly to the interactive AuthScreen when no credential is available.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (runCatching { FirebaseApp.getApps(context).isEmpty() }.getOrDefault(true)) {
        onUnauthenticated()
        return
    }
    if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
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
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive 1-tap Google Sign-In flow via Jetpack Credential Manager.
 * Uses a single GetSignInWithGoogleOption per GetCredentialRequest for API 36 compatibility.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    if (runCatching { FirebaseApp.getApps(context).isEmpty() }.getOrDefault(true)) {
        Log.e(TAG, "FirebaseApp is not initialized (missing google-services.json).")
        onAuthError("Service de connexion temporairement indisponible. Veuillez réessayer plus tard.")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        Log.e(TAG, "default_web_client_id missing (missing google-services.json).")
        onAuthError("Service de connexion temporairement indisponible. Veuillez réessayer plus tard.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            val msg = e.message.orEmpty()
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: $msg", e)
            val isConfigError = msg.contains("28444") ||
                msg.contains("DEVELOPER", ignoreCase = true) ||
                msg.contains("not set up", ignoreCase = true) ||
                msg.contains("reauth", ignoreCase = true) ||
                msg.contains("10:") ||
                msg.contains("SHA", ignoreCase = true)
            if (isConfigError) {
                onAuthError("Erreur de configuration Google Sign-In : $msg")
            } else {
                onAuthCancelled()
            }
        } catch (e: CancellationException) {
            // Preserve coroutine cancellation when AuthStateListener unmounts AuthScreen.
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }
}

/**
 * Clears Credential Manager state and signs out from Firebase Auth inside NonCancellable
 * so UI unmount cannot interrupt teardown or leave dangling authenticated listeners.
 */
fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
