package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {
    private const val KICK_BASE_URL = "https://kick.com/"
    private const val TWITCH_BASE_URL = "https://api.twitch.tv/"
    private const val TWITCH_AUTH_BASE_URL = "https://id.twitch.tv/"
    private const val YOUTUBE_BASE_URL = "https://www.googleapis.com/"
    private const val INSTAGRAM_BASE_URL = "https://graph.instagram.com/"
    const val TWITCH_OAUTH_SCOPE = "moderator:read:followers"
    const val INSTAGRAM_OAUTH_SCOPE = "instagram_business_basic,instagram_business_manage_insights"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "StreamPulse-Android/1.0")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val kickApi: KickApiService by lazy {
        Retrofit.Builder()
            .baseUrl(KICK_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(KickApiService::class.java)
    }

    val twitchApi: TwitchApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TWITCH_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TwitchApiService::class.java)
    }

    val twitchAuthApi: TwitchAuthService by lazy {
        Retrofit.Builder()
            .baseUrl(TWITCH_AUTH_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TwitchAuthService::class.java)
    }

    val youTubeApi: YouTubeApiService by lazy {
        Retrofit.Builder()
            .baseUrl(YOUTUBE_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeApiService::class.java)
    }

    val instagramApi: InstagramApiService by lazy {
        Retrofit.Builder()
            .baseUrl(INSTAGRAM_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(InstagramApiService::class.java)
    }

    fun sanitizedTwitchClientId(): String =
        BuildConfig.TWITCH_CLIENT_ID
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()

    fun sanitizedTwitchAccessToken(): String =
        BuildConfig.TWITCH_ACCESS_TOKEN
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
            .replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "")
            .trim()

    const val TWITCH_OAUTH_REDIRECT_HOST = "ais-pre-6s4i2dm3qvlsubjjau4nty-826855105655.us-east1.run.app"
    const val TWITCH_OAUTH_REDIRECT_URI = "https://$TWITCH_OAUTH_REDIRECT_HOST"

    fun hasTwitchClientId(): Boolean {
        val clientId = sanitizedTwitchClientId()
        return clientId.isNotBlank() && !clientId.startsWith("YOUR_", ignoreCase = true)
    }

    fun hasTwitchCredentials(): Boolean {
        val token = sanitizedTwitchAccessToken()
        return hasTwitchClientId() &&
            token.isNotBlank() &&
            !token.startsWith("YOUR_", ignoreCase = true)
    }

    fun buildTwitchOAuthUrl(state: String): String {
        val clientId = android.net.Uri.encode(sanitizedTwitchClientId())
        val redirect = android.net.Uri.encode(TWITCH_OAUTH_REDIRECT_URI)
        val scopes = android.net.Uri.encode(TWITCH_OAUTH_SCOPE)
        val encodedState = android.net.Uri.encode(state)
        return "https://id.twitch.tv/oauth2/authorize" +
            "?response_type=token" +
            "&client_id=$clientId" +
            "&redirect_uri=$redirect" +
            "&scope=$scopes" +
            "&state=$encodedState" +
            "&force_verify=true"
    }

    fun sanitizedInstagramAppId(): String =
        BuildConfig.INSTAGRAM_APP_ID
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()

    fun sanitizedInstagramAccessToken(): String =
        BuildConfig.INSTAGRAM_ACCESS_TOKEN
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
            .replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "")
            .trim()

    fun hasInstagramAppId(): Boolean {
        val appId = sanitizedInstagramAppId()
        return appId.isNotBlank() && !appId.startsWith("YOUR_", ignoreCase = true)
    }

    fun hasInstagramAccessToken(): Boolean {
        val token = sanitizedInstagramAccessToken()
        return token.isNotBlank() && !token.startsWith("YOUR_", ignoreCase = true)
    }

    fun buildInstagramOAuthUrl(state: String): String {
        val clientId = android.net.Uri.encode(sanitizedInstagramAppId())
        val redirect = android.net.Uri.encode(TWITCH_OAUTH_REDIRECT_URI)
        val scopes = android.net.Uri.encode(INSTAGRAM_OAUTH_SCOPE)
        val encodedState = android.net.Uri.encode(state)
        return "https://www.instagram.com/oauth/authorize" +
            "?enable_fb_login=0" +
            "&force_authentication=1" +
            "&client_id=$clientId" +
            "&redirect_uri=$redirect" +
            "&response_type=code" +
            "&scope=$scopes" +
            "&state=$encodedState"
    }
}
