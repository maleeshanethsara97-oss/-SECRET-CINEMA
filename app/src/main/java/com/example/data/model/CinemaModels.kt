package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MediaType(val wireValue: String) {
    MOVIE("movie"),
    TV("tv");

    companion object {
        fun fromWire(value: String?): MediaType =
            if (value.equals("tv", ignoreCase = true)) TV else MOVIE
    }
}

enum class LicenseType(val label: String) {
    PUBLIC_DOMAIN("Public Domain"),
    CREATIVE_COMMONS("Creative Commons"),
    AUTHORIZED_UPLOAD("Authorized Upload"),
    OFFICIAL_PROVIDER("Official Provider Link"),
    UNAVAILABLE("Unavailable");

    companion object {
        fun fromLabel(raw: String?): LicenseType =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: UNAVAILABLE
    }
}

enum class SearchSortOption(val label: String) {
    RELEVANCE("Relevance"),
    RATING("Top Rated"),
    NEWEST("Newest"),
    TITLE("A–Z")
}

data class CinemaCategory(
    val id: String,
    val name: String,
    val slug: String,
    val languageCode: String? = null,
    val movieGenreId: Int? = null,
    val tvGenreId: Int? = null,
    val isTvOnly: Boolean = false
)

object CinemaCategories {
    val allMovieCategories: List<CinemaCategory> = listOf(
        CinemaCategory("all", "All", "all"),
        CinemaCategory("sinhala", "Sinhala Movies", "sinhala", languageCode = "si"),
        CinemaCategory("english", "English Movies", "english", languageCode = "en"),
        CinemaCategory("korean", "Korean Movies", "korean", languageCode = "ko"),
        CinemaCategory("indian", "Indian Movies", "indian", languageCode = "hi"),
        CinemaCategory("japanese", "Japanese Movies", "japanese", languageCode = "ja"),
        CinemaCategory("chinese", "Chinese Movies", "chinese", languageCode = "zh"),
        CinemaCategory("anime", "Anime Movies", "anime", languageCode = "ja", movieGenreId = 16),
        CinemaCategory("action", "Action", "action", movieGenreId = 28),
        CinemaCategory("adventure", "Adventure", "adventure", movieGenreId = 12),
        CinemaCategory("horror", "Horror", "horror", movieGenreId = 27),
        CinemaCategory("comedy", "Comedy", "comedy", movieGenreId = 35),
        CinemaCategory("romance", "Romance", "romance", movieGenreId = 10749),
        CinemaCategory("thriller", "Thriller", "thriller", movieGenreId = 53),
        CinemaCategory("scifi", "Sci-Fi", "scifi", movieGenreId = 878),
        CinemaCategory("fantasy", "Fantasy", "fantasy", movieGenreId = 14),
        CinemaCategory("documentary", "Documentary", "documentary", movieGenreId = 99)
    )

    val allTvCategories: List<CinemaCategory> = listOf(
        CinemaCategory("all", "All", "all", isTvOnly = true),
        CinemaCategory("korean_tv", "K-Dramas", "korean-tv", languageCode = "ko", isTvOnly = true),
        CinemaCategory("chinese_tv", "C-Dramas", "chinese-tv", languageCode = "zh", isTvOnly = true),
        CinemaCategory("japanese_tv", "Japanese", "japanese-tv", languageCode = "ja", isTvOnly = true),
        CinemaCategory("anime_tv", "Anime", "anime-tv", languageCode = "ja", tvGenreId = 16, isTvOnly = true),
        CinemaCategory("english_tv", "English", "english-tv", languageCode = "en", isTvOnly = true),
        CinemaCategory("action_tv", "Action & Adventure", "action-tv", tvGenreId = 10759, isTvOnly = true),
        CinemaCategory("drama_tv", "Drama", "drama-tv", tvGenreId = 18, isTvOnly = true),
        CinemaCategory("comedy_tv", "Comedy", "comedy-tv", tvGenreId = 35, isTvOnly = true),
        CinemaCategory("mystery_tv", "Mystery", "mystery-tv", tvGenreId = 9648, isTvOnly = true),
        CinemaCategory("scifi_tv", "Sci-Fi & Fantasy", "scifi-tv", tvGenreId = 10765, isTvOnly = true),
        CinemaCategory("doc_tv", "Documentary", "doc-tv", tvGenreId = 99, isTvOnly = true)
    )

    val languageFilterOptions: List<Pair<String, String>> = listOf(
        "" to "Any Language",
        "si" to "Sinhala (SI)",
        "en" to "English (EN)",
        "ko" to "Korean (KO)",
        "hi" to "Hindi / Indian (HI)",
        "ta" to "Tamil (TA)",
        "ja" to "Japanese (JA)",
        "zh" to "Chinese (ZH)"
    )

    private val tmdbGenreMap = mapOf(
        28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy",
        80 to "Crime", 99 to "Documentary", 18 to "Drama", 10751 to "Family",
        14 to "Fantasy", 36 to "History", 27 to "Horror", 10402 to "Music",
        9648 to "Mystery", 10749 to "Romance", 878 to "Sci-Fi", 10770 to "TV Movie",
        53 to "Thriller", 10752 to "War", 37 to "Western",
        10759 to "Action & Adventure", 10762 to "Kids", 10763 to "News",
        10764 to "Reality", 10765 to "Sci-Fi & Fantasy", 10766 to "Soap",
        10767 to "Talk", 10768 to "War & Politics"
    )

    fun genreName(id: Int): String? = tmdbGenreMap[id]
}

data class CastMember(
    val id: String,
    val name: String,
    val character: String,
    val profileUrl: String = ""
)

data class WatchProviderLink(
    val name: String,
    val type: String, // Stream, Rent, Buy
    val logoUrl: String = "",
    val linkUrl: String = ""
)

data class StreamSource(
    val videoUrl: String = "",
    val subtitleUrl: String = "",
    val subtitleSinhalaUrl: String = "",
    val subtitleEnglishUrl: String = "",
    val trailerUrl: String = "",
    val trailerLabel: String = "",
    val officialLink: String = "",
    val licenseType: LicenseType = LicenseType.UNAVAILABLE,
    val qualityOptions: List<String> = emptyList(),
    val attribution: String = ""
) {
    val hasPlayableMovie: Boolean
        get() = videoUrl.startsWith("https://", ignoreCase = true) &&
            licenseType != LicenseType.UNAVAILABLE &&
            licenseType != LicenseType.OFFICIAL_PROVIDER
}

data class CinemaEpisode(
    val id: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String = "",
    val stillUrl: String = "",
    val airDate: String = "",
    val runtimeMinutes: Int = 0
)

data class CinemaSeason(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
    val episodes: List<CinemaEpisode> = emptyList()
)

data class CinemaEpisodeSource(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val videoUrl: String,
    val subtitleSinhalaUrl: String = "",
    val subtitleEnglishUrl: String = ""
)

data class CinemaTitle(
    val id: String,
    val tmdbId: Int? = null,
    val mediaType: MediaType = MediaType.MOVIE,
    val title: String,
    val overview: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseYear: String = "",
    val releaseDate: String = "",
    val runtimeMinutes: Int = 0,
    val rating: Double = 0.0,
    val language: String = "en",
    val genres: List<String> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val director: String = "",
    val streamSource: StreamSource = StreamSource(),
    val watchProviders: List<WatchProviderLink> = emptyList(),
    val similar: List<CinemaTitle> = emptyList(),
    val seasons: List<CinemaSeason> = emptyList(),
    val episodeSources: List<CinemaEpisodeSource> = emptyList(),
    val fromCatalog: Boolean = false,
    val featured: Boolean = false,
    val published: Boolean = true,
    val progressMs: Long = 0L,
    val durationMs: Long = 0L
) {
    val safeDocId: String
        get() = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    val hasLegalStream: Boolean
        get() = streamSource.hasPlayableMovie

    val progressFraction: Float
        get() = if (durationMs > 0L) (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

// ---------- Firestore Documents ----------

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = "user",
    val preferredLanguage: String = "en",
    val preferredQuality: String = "auto",
    val autoplayTrailers: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedTitleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val movieId: String = "",
    val mediaType: String = "movie",
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseYear: String = "",
    val rating: Double = 0.0,
    val createdAt: Timestamp? = null
) {
    fun toCinemaTitle(): CinemaTitle = CinemaTitle(
        id = movieId,
        tmdbId = movieId.removePrefix("tmdb_movie_").removePrefix("tmdb_tv_").toIntOrNull(),
        mediaType = MediaType.fromWire(mediaType),
        title = title,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseYear = releaseYear,
        rating = rating
    )
}

@Keep
@IgnoreExtraProperties
data class WatchEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val movieId: String = "",
    val mediaType: String = "movie",
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseYear: String = "",
    val rating: Double = 0.0,
    val videoUrl: String = "",
    val subtitleUrl: String = "",
    val licenseType: String = "",
    val quality: String = "auto",
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCinemaTitle(): CinemaTitle = CinemaTitle(
        id = movieId,
        tmdbId = movieId.removePrefix("tmdb_movie_").removePrefix("tmdb_tv_").toIntOrNull(),
        mediaType = MediaType.fromWire(mediaType),
        title = title,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseYear = releaseYear,
        rating = rating,
        progressMs = progressMs,
        durationMs = durationMs,
        streamSource = if (videoUrl.startsWith("https://")) {
            StreamSource(
                videoUrl = videoUrl,
                subtitleUrl = subtitleUrl,
                licenseType = LicenseType.fromLabel(licenseType).takeUnless { it == LicenseType.UNAVAILABLE }
                    ?: LicenseType.PUBLIC_DOMAIN
            )
        } else {
            StreamSource()
        }
    )
}

/** One episode per line: season|episode|title|video HTTPS URL|Sinhala VTT/SRT URL|English VTT/SRT URL */
private fun parseEpisodeSources(raw: String): List<CinemaEpisodeSource> = raw.lineSequence().mapNotNull { line ->
    val parts = line.split('|').map { it.trim() }
    if (parts.size < 4) return@mapNotNull null
    val season = parts[0].toIntOrNull() ?: return@mapNotNull null
    val episode = parts[1].toIntOrNull() ?: return@mapNotNull null
    val video = parts[3]
    if (season < 0 || episode < 1 || !video.startsWith("https://", true)) return@mapNotNull null
    CinemaEpisodeSource(season, episode, parts[2].ifBlank { "Episode $episode" }, video,
        parts.getOrNull(4).orEmpty(), parts.getOrNull(5).orEmpty())
}.distinctBy { it.seasonNumber to it.episodeNumber }.toList()

@Keep
@IgnoreExtraProperties
data class CatalogMovieDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val overview: String = "",
    val mediaType: String = "movie",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseYear: String = "",
    val runtimeMinutes: Int = 0,
    val rating: Double = 0.0,
    val language: String = "en",
    val genres: List<String> = emptyList(),
    val castNames: List<String> = emptyList(),
    val videoUrl: String = "",
    val subtitleUrl: String = "",
    val subtitleSinhalaUrl: String = "",
    val subtitleEnglishUrl: String = "",
    val episodeSourcesText: String = "",
    val trailerUrl: String = "",
    val officialLink: String = "",
    val licenseType: String = "Public Domain",
    val qualityOptions: List<String> = emptyList(),
    val featured: Boolean = false,
    val published: Boolean = true,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCinemaTitle(): CinemaTitle = CinemaTitle(
        id = "cat_${id}",
        mediaType = MediaType.fromWire(mediaType),
        title = title,
        overview = overview,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseYear = releaseYear,
        runtimeMinutes = runtimeMinutes,
        rating = rating,
        language = language,
        genres = genres,
        cast = castNames.mapIndexed { idx, name -> CastMember("cat_cast_$idx", name, "Cast") },
        streamSource = StreamSource(
            videoUrl = videoUrl,
            subtitleUrl = subtitleUrl,
            subtitleSinhalaUrl = subtitleSinhalaUrl,
            subtitleEnglishUrl = subtitleEnglishUrl,
            trailerUrl = trailerUrl,
            officialLink = officialLink,
            licenseType = LicenseType.fromLabel(licenseType),
            qualityOptions = qualityOptions.ifEmpty { if (videoUrl.isNotBlank()) listOf("Auto", "1080p", "720p") else emptyList() },
            attribution = "SECRET CINEMA Licensed Vault • $licenseType"
        ),
        seasons = parseEpisodeSources(episodeSourcesText).groupBy { it.seasonNumber }.toSortedMap().map { (seasonNo, sources) ->
            CinemaSeason(seasonNo, "Season $seasonNo", sources.size, sources.map { src ->
                CinemaEpisode(-((seasonNo * 1000) + src.episodeNumber), seasonNo, src.episodeNumber, src.title)
            })
        },
        episodeSources = parseEpisodeSources(episodeSourcesText),
        fromCatalog = true,
        featured = featured,
        published = published
    )
}

@Keep
@IgnoreExtraProperties
data class CategoryDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val displayOrder: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeaturedSlotDoc(
    @DocumentId val id: String = "",
    val movieId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val backdropUrl: String = "",
    val displayOrder: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
