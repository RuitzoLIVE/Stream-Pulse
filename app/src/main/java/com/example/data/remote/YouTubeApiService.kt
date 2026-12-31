package com.example.data.remote

import com.squareup.moshi.Json
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface YouTubeApiService {
    @GET("youtube/v3/channels")
    suspend fun getMyChannels(
        @Header("Authorization") authorization: String,
        @Query("part") part: String = "snippet,statistics",
        @Query("mine") mine: Boolean = true,
        @Query("maxResults") maxResults: Int = 50,
    ): Response<YouTubeChannelsResponse>

    @GET("youtube/v3/channels")
    suspend fun getChannelById(
        @Header("Authorization") authorization: String,
        @Query("id") channelId: String,
        @Query("part") part: String = "snippet,statistics",
    ): Response<YouTubeChannelsResponse>

    @GET("youtube/v3/search")
    suspend fun findActiveLiveVideo(
        @Header("Authorization") authorization: String,
        @Query("channelId") channelId: String,
        @Query("part") part: String = "id",
        @Query("eventType") eventType: String = "live",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 1,
    ): Response<YouTubeSearchResponse>

    @GET("youtube/v3/videos")
    suspend fun getVideoDetails(
        @Header("Authorization") authorization: String,
        @Query("id") videoId: String,
        @Query("part") part: String = "snippet,liveStreamingDetails",
    ): Response<YouTubeVideosResponse>
}

data class YouTubeChannelsResponse(
    @Json(name = "items") val items: List<YouTubeChannelItem>? = null,
)

data class YouTubeChannelItem(
    @Json(name = "id") val id: String,
    @Json(name = "snippet") val snippet: YouTubeChannelSnippet? = null,
    @Json(name = "statistics") val statistics: YouTubeChannelStatistics? = null,
)

data class YouTubeChannelSnippet(
    @Json(name = "title") val title: String? = null,
    @Json(name = "customUrl") val customUrl: String? = null,
    @Json(name = "thumbnails") val thumbnails: YouTubeThumbnails? = null,
)

data class YouTubeThumbnails(
    @Json(name = "high") val high: YouTubeThumbnail? = null,
    @Json(name = "medium") val medium: YouTubeThumbnail? = null,
    @Json(name = "default") val default: YouTubeThumbnail? = null,
)

data class YouTubeThumbnail(
    @Json(name = "url") val url: String? = null,
)

data class YouTubeChannelStatistics(
    @Json(name = "viewCount") val viewCount: String? = null,
    @Json(name = "subscriberCount") val subscriberCount: String? = null,
    @Json(name = "videoCount") val videoCount: String? = null,
    @Json(name = "hiddenSubscriberCount") val hiddenSubscriberCount: Boolean? = null,
)

data class YouTubeSearchResponse(
    @Json(name = "items") val items: List<YouTubeSearchItem>? = null,
)

data class YouTubeSearchItem(
    @Json(name = "id") val id: YouTubeSearchId? = null,
)

data class YouTubeSearchId(
    @Json(name = "videoId") val videoId: String? = null,
)

data class YouTubeVideosResponse(
    @Json(name = "items") val items: List<YouTubeVideoItem>? = null,
)

data class YouTubeVideoItem(
    @Json(name = "id") val id: String,
    @Json(name = "snippet") val snippet: YouTubeVideoSnippet? = null,
    @Json(name = "liveStreamingDetails") val liveStreamingDetails: YouTubeLiveDetails? = null,
)

data class YouTubeVideoSnippet(
    @Json(name = "title") val title: String? = null,
    @Json(name = "liveBroadcastContent") val liveBroadcastContent: String? = null,
)

data class YouTubeLiveDetails(
    @Json(name = "concurrentViewers") val concurrentViewers: String? = null,
    @Json(name = "actualStartTime") val actualStartTime: String? = null,
    @Json(name = "actualEndTime") val actualEndTime: String? = null,
)
