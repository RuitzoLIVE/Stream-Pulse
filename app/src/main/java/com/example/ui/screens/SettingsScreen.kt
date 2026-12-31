package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.StreamPulseUiState
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.auth.signInWithGoogleInteractive
import com.example.ui.theme.LocalPlatformColors
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: StreamPulseUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onReopenOnboarding: () -> Unit,
    onClearHistory: () -> Unit,
    onGoogleSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val platformColors = LocalPlatformColors.current
    var showConfirmClear by remember { mutableStateOf(false) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var googleSignInError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Google Account
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.account_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (state.isCloudSyncActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.accountPhotoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = state.accountPhotoUrl,
                                    contentDescription = state.accountDisplayName.ifBlank {
                                        stringResource(R.string.account_default_name)
                                    },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = platformColors.unified,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.accountDisplayName.ifBlank {
                                        stringResource(R.string.account_default_name)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (state.accountEmail.isNotBlank()) {
                                    Text(
                                        text = state.accountEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onGoogleSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.account_sign_out))
                        }
                    } else {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.account_local_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.account_local_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (!googleSignInError.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = googleSignInError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        GoogleSignInButton(
                            isLoading = isGoogleSigningIn,
                            onClick = {
                                googleSignInError = null
                                isGoogleSigningIn = true
                                scope.launch {
                                    val result = signInWithGoogleInteractive(context)
                                    result.onFailure { throwable ->
                                        if (throwable !is GetCredentialCancellationException) {
                                            googleSignInError = throwable.localizedMessage
                                                ?: context.getString(R.string.auth_error_generic)
                                        }
                                    }
                                    isGoogleSigningIn = false
                                }
                            },
                        )
                    }
                }
            }
        }

        // Theme Selector
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.theme_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val options = listOf(
                            ThemeMode.DARK to stringResource(R.string.theme_dark),
                            ThemeMode.LIGHT to stringResource(R.string.theme_light),
                            ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        )
                        options.forEach { (mode, label) ->
                            val selected = state.themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) platformColors.twitch.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) platformColors.twitch else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { onSelectTheme(mode) }
                                    .testTag("theme_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) platformColors.twitch else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Integration Status
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.connections_status_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    StatusRow(
                        label = "Twitch Helix API",
                        status = if (state.isTwitchApiReady) {
                            stringResource(R.string.twitch_api_ready)
                        } else {
                            stringResource(R.string.twitch_api_missing)
                        },
                        isReady = state.isTwitchApiReady,
                        accent = platformColors.twitch,
                        leadingLogo = {
                            com.example.ui.components.PlatformBrandChip(
                                platform = com.example.domain.PlatformType.TWITCH,
                                size = 34.dp,
                            )
                        },
                    )
                    StatusRow(
                        label = stringResource(R.string.firestore_status_label),
                        status = stringResource(
                            if (state.isCloudSyncActive) R.string.firestore_status_ready
                            else R.string.firestore_status_local
                        ),
                        isReady = state.isCloudSyncActive,
                        accent = platformColors.unified,
                        leadingLogo = {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) {
                                com.example.ui.components.GoogleBrandLogo(
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        },
                    )
                    StatusRow(
                        label = "Kick Public API",
                        status = stringResource(R.string.kick_api_ready),
                        isReady = true,
                        accent = platformColors.kick,
                        leadingLogo = {
                            com.example.ui.components.PlatformBrandChip(
                                platform = com.example.domain.PlatformType.KICK,
                                size = 34.dp,
                            )
                        },
                    )
                    StatusRow(
                        label = stringResource(R.string.youtube_status_label),
                        status = stringResource(
                            if (state.isYouTubeConnected) R.string.youtube_status_connected
                            else R.string.youtube_status_ready
                        ),
                        isReady = state.isYouTubeConnected,
                        accent = platformColors.youtube,
                        leadingLogo = {
                            com.example.ui.components.PlatformBrandChip(
                                platform = com.example.domain.PlatformType.YOUTUBE,
                                size = 34.dp,
                            )
                        },
                    )
                    StatusRow(
                        label = stringResource(R.string.instagram_status_label),
                        status = stringResource(
                            if (state.isInstagramConnected) R.string.instagram_status_connected
                            else R.string.instagram_status_ready
                        ),
                        isReady = state.isInstagramConnected,
                        accent = platformColors.instagram,
                        leadingLogo = {
                            com.example.ui.components.PlatformBrandChip(
                                platform = com.example.domain.PlatformType.INSTAGRAM,
                                size = 34.dp,
                            )
                        },
                    )
                    OutlinedButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reopen_onboarding_button"),
                    ) {
                        Text(stringResource(R.string.onboarding_reopen))
                    }
                }
            }
        }

        // Data Management
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (state.isCloudSyncActive) R.string.data_section
                            else R.string.data_section_local
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (state.isCloudSyncActive) R.string.export_note
                                else R.string.export_note_local
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { showConfirmClear = true },
                        enabled = state.allSnapshots.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_history_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (state.allSnapshots.isNotEmpty()) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.clear_history))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.clear_history_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        if (state.isCloudSyncActive) R.string.clear_history_confirm_body
                        else R.string.clear_history_confirm_body_local
                    )
                )
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClear = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("confirm_clear_history_button"),
                ) {
                    Text(stringResource(R.string.clear_history))
                }
            },
        )
    }
}

@Composable
private fun StatusRow(
    label: String,
    status: String,
    isReady: Boolean,
    accent: Color,
    leadingLogo: (@Composable () -> Unit)? = null,
) {
    val platformColors = LocalPlatformColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingLogo != null) {
            leadingLogo()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = status,
            tint = if (isReady) accent else platformColors.warning,
            modifier = Modifier.size(22.dp),
        )
    }
}
