package com.example.ui.auth

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

private const val INSTAGRAM_PACKAGE = "com.instagram.android"
private const val INSTAGRAM_BASE_URL = "https://www.instagram.com"

fun openInstagramLoginInChrome(context: Context, authUrl: String): Boolean {
    val uri = authUrl.toUri()
    val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.android.chrome")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chromeIntent)
        return true
    } catch (_: ActivityNotFoundException) {
        // Fall through to default browser.
    }

    val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(browserIntent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/**
 * Opens the user's Instagram profile in the installed Instagram app when available;
 * otherwise falls back to Chrome or the default browser.
 */
fun openInstagramProfile(context: Context, username: String = ""): Boolean {
    val cleanUser = username.trim().removePrefix("@")
    val targetUrl = if (cleanUser.isNotBlank()) {
        "$INSTAGRAM_BASE_URL/$cleanUser/"
    } else {
        INSTAGRAM_BASE_URL
    }
    val targetUri = targetUrl.toUri()

    val appIntent = Intent(Intent.ACTION_VIEW, targetUri).apply {
        setPackage(INSTAGRAM_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(appIntent)
        return true
    } catch (_: ActivityNotFoundException) {
        // Fall through to app home or browser.
    }

    if (cleanUser.isBlank()) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(INSTAGRAM_PACKAGE)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(launchIntent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Fall through to browser.
            }
        }
    }

    return openInstagramLoginInChrome(context, targetUrl)
}
