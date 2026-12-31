package com.example.ui.auth

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "YouTubeAuth"
const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"
private const val YOUTUBE_STUDIO_PACKAGE = "com.google.android.apps.youtube.creator"
private const val YOUTUBE_STUDIO_BASE_URL = "https://studio.youtube.com"

sealed class YouTubeAuthResult {
    data class Authorized(val accessToken: String) : YouTubeAuthResult()
    data class ResolutionRequired(val pendingIntent: PendingIntent) : YouTubeAuthResult()
    data class Error(val message: String) : YouTubeAuthResult()
}

suspend fun authorizeYouTube(context: Context): YouTubeAuthResult {
    val activity = context.findActivity()
        ?: return YouTubeAuthResult.Error("No se pudo obtener la pantalla actual.")

    return try {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(YOUTUBE_READONLY_SCOPE)))
            .build()
        val result = Identity.getAuthorizationClient(activity)
            .authorize(request)
            .await()

        val pendingIntent = result.pendingIntent
        when {
            result.hasResolution() && pendingIntent != null -> {
                YouTubeAuthResult.ResolutionRequired(pendingIntent)
            }
            !result.accessToken.isNullOrBlank() -> {
                YouTubeAuthResult.Authorized(result.accessToken.orEmpty())
            }
            else -> {
                YouTubeAuthResult.Error("Google no devolvió permiso de lectura para YouTube.")
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        Log.e(TAG, "YouTube authorization ApiException status=${e.statusCode}", e)
        YouTubeAuthResult.Error(
            "No se pudo autorizar YouTube con Google (código ${e.statusCode})."
        )
    } catch (e: Exception) {
        Log.e(TAG, "YouTube authorization failed", e)
        YouTubeAuthResult.Error(
            e.localizedMessage ?: "No se pudo conectar tu cuenta de Google con YouTube."
        )
    }
}

fun extractYouTubeTokenFromIntent(context: Context, data: Intent?): YouTubeAuthResult {
    val activity = context.findActivity()
        ?: return YouTubeAuthResult.Error("No se pudo completar la autorización de YouTube.")
    if (data == null) {
        return YouTubeAuthResult.Error("Autorización de YouTube cancelada.")
    }
    return try {
        val result = Identity.getAuthorizationClient(activity)
            .getAuthorizationResultFromIntent(data)
        val token = result.accessToken.orEmpty()
        if (token.isNotBlank()) {
            YouTubeAuthResult.Authorized(token)
        } else {
            YouTubeAuthResult.Error("No se recibió token de acceso de YouTube.")
        }
    } catch (e: ApiException) {
        Log.w(TAG, "YouTube auth result ApiException status=${e.statusCode}", e)
        YouTubeAuthResult.Error("Autorización cancelada o rechazada por Google.")
    } catch (e: Exception) {
        Log.e(TAG, "Failed extracting YouTube token from intent", e)
        YouTubeAuthResult.Error("No se pudo leer la autorización de YouTube.")
    }
}

/**
 * Opens the installed YouTube Studio app if present on the device;
 * otherwise falls back to Chrome (or default browser) at studio.youtube.com.
 */
fun openYouTubeStudio(context: Context, channelId: String = ""): Boolean {
    val cleanId = channelId.trim()
    val studioUrl = if (cleanId.isNotBlank()) {
        "$YOUTUBE_STUDIO_BASE_URL/channel/$cleanId"
    } else {
        YOUTUBE_STUDIO_BASE_URL
    }
    val studioUri = studioUrl.toUri()

    // 1. Try launching the YouTube Studio app directly with the channel URL.
    val appIntent = Intent(Intent.ACTION_VIEW, studioUri).apply {
        setPackage(YOUTUBE_STUDIO_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(appIntent)
        return true
    } catch (_: ActivityNotFoundException) {
        // Continue to launch intent fallback.
    }

    // 2. If YouTube Studio is installed but didn't accept the deep link, open the app home.
    val launchIntent = context.packageManager.getLaunchIntentForPackage(YOUTUBE_STUDIO_PACKAGE)
    if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(launchIntent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Fall through to browser.
        }
    }

    // 3. Browser fallback (prefer Chrome).
    val chromeIntent = Intent(Intent.ACTION_VIEW, studioUri).apply {
        setPackage("com.android.chrome")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chromeIntent)
        return true
    } catch (_: ActivityNotFoundException) {
        // Fall through to default browser.
    }

    val browserIntent = Intent(Intent.ACTION_VIEW, studioUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(browserIntent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
