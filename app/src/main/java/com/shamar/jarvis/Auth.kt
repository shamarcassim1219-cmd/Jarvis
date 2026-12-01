package com.shamar.jarvis

import android.app.Activity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

object Auth {
    /** Returns null on success, otherwise an error message to show. */
    suspend fun signIn(activity: Activity): String? {
        if (Config.WEB_CLIENT_ID.startsWith("PASTE")) {
            return tr(
                "Google client ID තවම දාලා නැහැ. Config.kt එකේ දාන්න.",
                "Google client ID isn't set yet. Add it in Config.kt."
            )
        }
        return try {
            val cm = CredentialManager.create(activity)
            val option = GetSignInWithGoogleOption.Builder(Config.WEB_CLIENT_ID).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = cm.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val g = GoogleIdTokenCredential.createFrom(cred.data)
                Prefs.login(g.displayName ?: g.id, g.id)
                null
            } else {
                tr("Google ගිණුම ලබා ගන්න බැරි වුණා.", "Couldn't get the Google account.")
            }
        } catch (e: GetCredentialCancellationException) {
            tr("Sign in එක අවලංගු කළා.", "Sign in was cancelled.")
        } catch (e: Exception) {
            tr("Sign in අසාර්ථකයි: ", "Sign in failed: ") + (e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun signOut(activity: Activity) {
        try {
            CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
        }
    }
}
