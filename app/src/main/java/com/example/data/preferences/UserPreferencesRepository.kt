package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.HistoryRange
import com.example.domain.PlatformFilter
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "streampulse_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultFilter: PlatformFilter = PlatformFilter.ALL,
    val defaultRange: HistoryRange = HistoryRange.LAST_30,
    val hasCompletedOnboarding: Boolean = false,
    val hasSkippedGoogleAuth: Boolean = false,
    val twitchOAuthToken: String = "",
    val twitchOAuthRefreshToken: String = "",
    val twitchPendingOAuthState: String = "",
    val youtubeAccessToken: String = "",
    val youtubeChannelId: String = "",
    val youtubeVideoCount: Int = 0,
    val youtubeTotalViews: Long = 0L,
    val instagramAccessToken: String = "",
    val instagramUserId: String = "",
    val instagramMediaCount: Int = 0,
    val instagramFollowsCount: Int = 0,
    val instagramReach: Long = 0L,
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_FILTER = stringPreferencesKey("default_filter")
        val DEFAULT_RANGE = stringPreferencesKey("default_range")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_SKIPPED_GOOGLE_AUTH = booleanPreferencesKey("has_skipped_google_auth")
        val TWITCH_OAUTH_TOKEN = stringPreferencesKey("twitch_oauth_token")
        val TWITCH_OAUTH_REFRESH_TOKEN = stringPreferencesKey("twitch_oauth_refresh_token")
        val TWITCH_PENDING_OAUTH_STATE = stringPreferencesKey("twitch_pending_oauth_state")
        val YOUTUBE_ACCESS_TOKEN = stringPreferencesKey("youtube_access_token")
        val YOUTUBE_CHANNEL_ID = stringPreferencesKey("youtube_channel_id")
        val YOUTUBE_VIDEO_COUNT = intPreferencesKey("youtube_video_count")
        val YOUTUBE_TOTAL_VIEWS = longPreferencesKey("youtube_total_views")
        val INSTAGRAM_ACCESS_TOKEN = stringPreferencesKey("instagram_access_token")
        val INSTAGRAM_USER_ID = stringPreferencesKey("instagram_user_id")
        val INSTAGRAM_MEDIA_COUNT = intPreferencesKey("instagram_media_count")
        val INSTAGRAM_FOLLOWS_COUNT = intPreferencesKey("instagram_follows_count")
        val INSTAGRAM_REACH = longPreferencesKey("instagram_reach")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK

        val filter = prefs[Keys.DEFAULT_FILTER]?.let { name ->
            PlatformFilter.entries.firstOrNull { it.name == name }
        } ?: PlatformFilter.ALL

        val range = prefs[Keys.DEFAULT_RANGE]?.let { name ->
            HistoryRange.entries.firstOrNull { it.name == name }
        } ?: HistoryRange.LAST_30

        UserPreferences(
            themeMode = theme,
            defaultFilter = filter,
            defaultRange = range,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            hasSkippedGoogleAuth = prefs[Keys.HAS_SKIPPED_GOOGLE_AUTH] ?: false,
            twitchOAuthToken = prefs[Keys.TWITCH_OAUTH_TOKEN].orEmpty(),
            twitchOAuthRefreshToken = prefs[Keys.TWITCH_OAUTH_REFRESH_TOKEN].orEmpty(),
            twitchPendingOAuthState = prefs[Keys.TWITCH_PENDING_OAUTH_STATE].orEmpty(),
            youtubeAccessToken = prefs[Keys.YOUTUBE_ACCESS_TOKEN].orEmpty(),
            youtubeChannelId = prefs[Keys.YOUTUBE_CHANNEL_ID].orEmpty(),
            youtubeVideoCount = prefs[Keys.YOUTUBE_VIDEO_COUNT] ?: 0,
            youtubeTotalViews = prefs[Keys.YOUTUBE_TOTAL_VIEWS] ?: 0L,
            instagramAccessToken = prefs[Keys.INSTAGRAM_ACCESS_TOKEN].orEmpty(),
            instagramUserId = prefs[Keys.INSTAGRAM_USER_ID].orEmpty(),
            instagramMediaCount = prefs[Keys.INSTAGRAM_MEDIA_COUNT] ?: 0,
            instagramFollowsCount = prefs[Keys.INSTAGRAM_FOLLOWS_COUNT] ?: 0,
            instagramReach = prefs[Keys.INSTAGRAM_REACH] ?: 0L,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDefaultFilter(filter: PlatformFilter) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_FILTER] = filter.name
        }
    }

    suspend fun setDefaultRange(range: HistoryRange) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_RANGE] = range.name
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun setHasSkippedGoogleAuth(skipped: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_SKIPPED_GOOGLE_AUTH] = skipped
        }
    }

    suspend fun saveTwitchOAuthToken(token: String, refreshToken: String = "") {
        context.dataStore.edit { prefs ->
            prefs[Keys.TWITCH_OAUTH_TOKEN] = token.trim()
            if (refreshToken.isNotBlank()) {
                prefs[Keys.TWITCH_OAUTH_REFRESH_TOKEN] = refreshToken.trim()
            } else {
                prefs.remove(Keys.TWITCH_OAUTH_REFRESH_TOKEN)
            }
            prefs.remove(Keys.TWITCH_PENDING_OAUTH_STATE)
        }
    }

    suspend fun clearTwitchOAuthToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.TWITCH_OAUTH_TOKEN)
            prefs.remove(Keys.TWITCH_OAUTH_REFRESH_TOKEN)
            prefs.remove(Keys.TWITCH_PENDING_OAUTH_STATE)
        }
    }

    suspend fun savePendingOAuthState(state: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TWITCH_PENDING_OAUTH_STATE] = state
        }
    }

    suspend fun saveYouTubeAccessToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YOUTUBE_ACCESS_TOKEN] = token.trim()
        }
    }

    suspend fun saveYouTubeChannelStats(
        channelId: String,
        videoCount: Int,
        totalViews: Long,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YOUTUBE_CHANNEL_ID] = channelId.trim()
            prefs[Keys.YOUTUBE_VIDEO_COUNT] = videoCount.coerceAtLeast(0)
            prefs[Keys.YOUTUBE_TOTAL_VIEWS] = totalViews.coerceAtLeast(0L)
        }
    }

    suspend fun clearYouTubeSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.YOUTUBE_ACCESS_TOKEN)
            prefs.remove(Keys.YOUTUBE_CHANNEL_ID)
            prefs.remove(Keys.YOUTUBE_VIDEO_COUNT)
            prefs.remove(Keys.YOUTUBE_TOTAL_VIEWS)
        }
    }

    suspend fun saveInstagramAccessToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INSTAGRAM_ACCESS_TOKEN] = token.trim()
        }
    }

    suspend fun saveInstagramStats(
        userId: String,
        mediaCount: Int,
        followsCount: Int,
        reach: Long,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INSTAGRAM_USER_ID] = userId.trim()
            prefs[Keys.INSTAGRAM_MEDIA_COUNT] = mediaCount.coerceAtLeast(0)
            prefs[Keys.INSTAGRAM_FOLLOWS_COUNT] = followsCount.coerceAtLeast(0)
            prefs[Keys.INSTAGRAM_REACH] = reach.coerceAtLeast(0L)
        }
    }

    suspend fun clearInstagramSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.INSTAGRAM_ACCESS_TOKEN)
            prefs.remove(Keys.INSTAGRAM_USER_ID)
            prefs.remove(Keys.INSTAGRAM_MEDIA_COUNT)
            prefs.remove(Keys.INSTAGRAM_FOLLOWS_COUNT)
            prefs.remove(Keys.INSTAGRAM_REACH)
        }
    }
}
