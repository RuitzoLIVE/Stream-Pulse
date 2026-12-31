package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface InstagramApiService {
    @GET("v22.0/me")
    suspend fun getMe(
        @Query("fields") fields: String = "user_id,username,name,account_type,profile_picture_url,followers_count,follows_count,media_count",
        @Query("access_token") accessToken: String,
    ): Response<InstagramProfileResponse>

    @GET("v22.0/{userId}/insights")
    suspend fun getAccountInsights(
        @Path("userId") userId: String,
        @Query("metric") metric: String = "reach,views",
        @Query("period") period: String = "day",
        @Query("metric_type") metricType: String = "total_value",
        @Query("access_token") accessToken: String,
    ): Response<InstagramInsightsResponse>

    @GET("v22.0/{userId}/live_media")
    suspend fun getLiveMedia(
        @Path("userId") userId: String,
        @Query("fields") fields: String = "id,caption,media_type,timestamp",
        @Query("access_token") accessToken: String,
    ): Response<InstagramLiveMediaResponse>
}

@JsonClass(generateAdapter = true)
data class InstagramProfileResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "username") val username: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "account_type") val accountType: String? = null,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null,
    @Json(name = "followers_count") val followersCount: Int? = null,
    @Json(name = "follows_count") val followsCount: Int? = null,
    @Json(name = "media_count") val mediaCount: Int? = null,
)

@JsonClass(generateAdapter = true)
data class InstagramInsightsResponse(
    @Json(name = "data") val data: List<InstagramInsightItem>? = null,
)

@JsonClass(generateAdapter = true)
data class InstagramInsightItem(
    @Json(name = "name") val name: String? = null,
    @Json(name = "total_value") val totalValue: InstagramInsightTotalValue? = null,
)

@JsonClass(generateAdapter = true)
data class InstagramInsightTotalValue(
    @Json(name = "value") val value: Long? = null,
)

@JsonClass(generateAdapter = true)
data class InstagramLiveMediaResponse(
    @Json(name = "data") val data: List<InstagramLiveMediaItem>? = null,
)

@JsonClass(generateAdapter = true)
data class InstagramLiveMediaItem(
    @Json(name = "id") val id: String? = null,
    @Json(name = "caption") val caption: String? = null,
    @Json(name = "media_type") val mediaType: String? = null,
    @Json(name = "timestamp") val timestamp: String? = null,
)
