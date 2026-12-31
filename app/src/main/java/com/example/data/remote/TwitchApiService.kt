package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class TwitchUsersResponse(
    @Json(name = "data") val data: List<TwitchUserDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TwitchUserDto(
    @Json(name = "id") val id: String,
    @Json(name = "login") val login: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "profile_image_url") val profileImageUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class TwitchStreamsResponse(
    @Json(name = "data") val data: List<TwitchStreamDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TwitchStreamDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String? = null,
    @Json(name = "game_name") val gameName: String? = null,
    @Json(name = "viewer_count") val viewerCount: Int = 0,
    @Json(name = "type") val type: String? = null,
)

@JsonClass(generateAdapter = true)
data class TwitchFollowersResponse(
    @Json(name = "total") val total: Int = 0,
)

@JsonClass(generateAdapter = true)
data class TwitchDeviceCodeResponse(
    @Json(name = "device_code") val deviceCode: String,
    @Json(name = "user_code") val userCode: String,
    @Json(name = "verification_uri") val verificationUri: String,
    @Json(name = "expires_in") val expiresIn: Int = 1800,
    @Json(name = "interval") val interval: Int = 5,
)

@JsonClass(generateAdapter = true)
data class TwitchTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Int = 0,
    @Json(name = "token_type") val tokenType: String? = null,
)

interface TwitchAuthService {
    @FormUrlEncoded
    @POST("oauth2/device")
    suspend fun requestDeviceCode(
        @Field("client_id") clientId: String,
        @Field("scope") scope: String,
    ): Response<TwitchDeviceCodeResponse>

    @FormUrlEncoded
    @POST("oauth2/token")
    suspend fun pollDeviceToken(
        @Field("client_id") clientId: String,
        @Field("device_code") deviceCode: String,
        @Field("grant_type") grantType: String = "urn:ietf:params:oauth:grant-type:device_code",
    ): Response<TwitchTokenResponse>

    @FormUrlEncoded
    @POST("oauth2/token")
    suspend fun refreshToken(
        @Field("client_id") clientId: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String = "refresh_token",
    ): Response<TwitchTokenResponse>
}

interface TwitchApiService {
    @GET("helix/users")
    suspend fun getAuthenticatedUser(
        @Header("Client-Id") clientId: String,
        @Header("Authorization") authorization: String,
    ): Response<TwitchUsersResponse>

    @GET("helix/users")
    suspend fun getUsers(
        @Header("Client-Id") clientId: String,
        @Header("Authorization") authorization: String,
        @Query("login") login: String,
    ): Response<TwitchUsersResponse>

    @GET("helix/streams")
    suspend fun getStreams(
        @Header("Client-Id") clientId: String,
        @Header("Authorization") authorization: String,
        @Query("user_login") userLogin: String,
    ): Response<TwitchStreamsResponse>

    @GET("helix/streams")
    suspend fun getStreamsByUserId(
        @Header("Client-Id") clientId: String,
        @Header("Authorization") authorization: String,
        @Query("user_id") userId: String,
    ): Response<TwitchStreamsResponse>

    @GET("helix/channels/followers")
    suspend fun getChannelFollowers(
        @Header("Client-Id") clientId: String,
        @Header("Authorization") authorization: String,
        @Query("broadcaster_id") broadcasterId: String,
        @Query("first") first: Int = 1,
    ): Response<TwitchFollowersResponse>
}
