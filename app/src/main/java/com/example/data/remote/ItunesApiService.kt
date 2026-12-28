package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ItunesPodcastDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ItunesPodcastDto(
    val collectionId: Long? = null,
    val trackId: Long? = null,
    val artistName: String? = null,
    val collectionName: String? = null,
    val trackName: String? = null,
    val feedUrl: String? = null,
    val artworkUrl100: String? = null,
    val artworkUrl600: String? = null,
    val primaryGenreName: String? = null,
    val trackCount: Int? = null,
    val collectionExplicitness: String? = null,
    val trackViewUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesTopRssResponse(
    val feed: ItunesTopFeed? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesTopFeed(
    val entry: List<ItunesTopEntry> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ItunesTopEntry(
    val id: ItunesIdWrapper? = null,
    @param:Json(name = "im:name") val name: ItunesLabel? = null,
    @param:Json(name = "im:artist") val artist: ItunesLabel? = null,
    @param:Json(name = "im:image") val images: List<ItunesLabel> = emptyList(),
    val summary: ItunesLabel? = null,
    val category: ItunesCategoryWrapper? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesIdWrapper(
    val attributes: ItunesIdAttributes? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesIdAttributes(
    @param:Json(name = "im:id") val id: String? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesLabel(
    val label: String? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesCategoryWrapper(
    val attributes: ItunesCategoryAttributes? = null,
)

@JsonClass(generateAdapter = true)
data class ItunesCategoryAttributes(
    val label: String? = null,
)

interface ItunesApiService {
    @GET("search")
    suspend fun searchPodcasts(
        @Query("term") term: String,
        @Query("media") media: String = "podcast",
        @Query("entity") entity: String = "podcast",
        @Query("limit") limit: Int = 25,
    ): ItunesSearchResponse

    @GET("lookup")
    suspend fun lookupPodcasts(
        @Query("id") ids: String,
        @Query("entity") entity: String = "podcast",
    ): ItunesSearchResponse

    @GET("{country}/rss/toppodcasts/limit={limit}/genre={genre}/json")
    suspend fun topPodcastsByGenre(
        @Path("country") country: String = "us",
        @Path("limit") limit: Int = 20,
        @Path("genre") genre: Int,
    ): ItunesTopRssResponse

    @GET("{country}/rss/toppodcasts/limit={limit}/json")
    suspend fun topPodcasts(
        @Path("country") country: String = "us",
        @Path("limit") limit: Int = 24,
    ): ItunesTopRssResponse
}
