package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class KickChannelResponse(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "slug") val slug: String? = null,
    @Json(name = "followers_count") val followersCount: Int? = null,
    @Json(name = "user") val user: KickUserDto? = null,
    @Json(name = "livestream") val livestream: KickLivestreamDto? = null,
)

@JsonClass(generateAdapter = true)
data class KickUserDto(
    @Json(name = "username") val username: String? = null,
    @Json(name = "profile_pic") val profilePic: String? = null,
)

@JsonClass(generateAdapter = true)
data class KickLivestreamDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "is_live") val isLive: Boolean? = null,
    @Json(name = "session_title") val sessionTitle: String? = null,
    @Json(name = "viewer_count") val viewerCount: Int? = null,
    @Json(name = "categories") val categories: List<KickCategoryDto>? = null,
)

@JsonClass(generateAdapter = true)
data class KickCategoryDto(
    @Json(name = "name") val name: String? = null,
)

interface KickApiService {
    @GET("api/v2/channels/{slug}")
    suspend fun getChannel(@Path("slug") slug: String): Response<KickChannelResponse>
}
