package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.StreamPulseApp
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingTwitchRedirectUri = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingTwitchRedirectUri.value = intent?.data
        setContent {
            val redirectUri by pendingTwitchRedirectUri.collectAsStateWithLifecycle()
            StreamPulseApp(
                pendingTwitchRedirectUri = redirectUri,
                onConsumeTwitchRedirectUri = { pendingTwitchRedirectUri.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTwitchRedirectUri.value = intent.data
    }
}
