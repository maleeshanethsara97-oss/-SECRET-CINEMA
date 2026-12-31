package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.CastMember
import com.example.data.model.CinemaCategories
import com.example.data.model.CinemaCategory
import com.example.data.model.CinemaTitle
import com.example.data.model.CinemaSeason
import com.example.data.model.CinemaEpisode
import com.example.data.model.LicenseType
import com.example.data.model.MediaType
import com.example.data.model.SearchSortOption
import com.example.data.model.StreamSource
import com.example.data.model.WatchProviderLink
import com.example.data.remote.PublicDomainCatalog
import com.example.data.remote.TmdbApiService
import com.example.data.remote.TmdbDetailsDto
import com.example.data.remote.TmdbMediaDto
import com.example.util.UrlValidator
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.ConcurrentHashMap

data class HomeFeedData(
    val featured: List<CinemaTitle> = emptyList(),
    val trending: List<CinemaTitle> = emptyList(),
    val popular: List<CinemaTitle> = emptyList(),
    val latest: List<CinemaTitle> = emptyList(),
    val topRated: List<CinemaTitle> = emptyList(),
    val recommended: List<CinemaTitle> = emptyList(),
    val popularSeries: List<CinemaTitle> = emptyList(),
    val openCinema: List<CinemaTitle> = PublicDomainCatalog.openCinemaTitles,
    val tmdbConfigured: Boolean = false,
    val usedOfflineFallback: Boolean = false
)

data class PagedCatalogResult(
    val items: List<CinemaTitle>,
    val page: Int,
    val totalPages: Int,
    val tmdbConfigured: Boolean
)

class CinemaRepository(
    private val tmdbApi: TmdbApiService
) {
    companion object {
        private const val TAG = "CinemaRepository"
        private const val IMAGE_BASE = "https://image.tmdb.org/t/p"
        private const val CACHE_TTL_MS = 5 * 60 * 1000L
    }

    private data class CacheEntry<T>(val data: T, val timestampMs: Long)

    private val feedCache = ConcurrentHashMap<String, CacheEntry<HomeFeedData>>()
    private val detailsCache = ConcurrentHashMap<String, CacheEntry<CinemaTitle>>()

    val isTmdbConfigured: Boolean
        get() {
            val key = BuildConfig.TMDB_API_KEY.trim()
            return key.isNotEmpty() && !key.equals("MY_TMDB_API_KEY", ignoreCase = true)
        }

    suspend fun loadHomeFeed(forceRefresh: Boolean = false): HomeFeedData {
        val cacheKey = "home"
        if (!forceRefresh) {
            feedCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.timestampMs < CACHE_TTL_MS }?.let {
                return it.data
            }
        }

        val openFilms = PublicDomainCatalog.openCinemaTitles
        if (!isTmdbConfigured) {
            return HomeFeedData(
                featured = openFilms,
                trending = openFilms,
                popular = openFilms.reversed(),
                latest = openFilms,
                topRated = openFilms.sortedByDescending { it.rating },
                recommended = openFilms.shuffled().take(4),
                popularSeries = emptyList(),
                openCinema = openFilms,
                tmdbConfigured = false,
                usedOfflineFallback = false
            )
        }

        return try {
            coroutineScope {
                val trendingDef = async { runCatching { tmdbApi.getTrendingMovies(1).results.map { it.toCinemaTitle(MediaType.MOVIE) } }.getOrDefault(emptyList()) }
                val popularDef = async { runCatching { tmdbApi.getPopularMovies(1).results.map { it.toCinemaTitle(MediaType.MOVIE) } }.getOrDefault(emptyList()) }
                val latestDef = async { runCatching { tmdbApi.getNowPlayingMovies(1).results.map { it.toCinemaTitle(MediaType.MOVIE) } }.getOrDefault(emptyList()) }
                val topRatedDef = async { runCatching { tmdbApi.getTopRatedMovies(1).results.map { it.toCinemaTitle(MediaType.MOVIE) } }.getOrDefault(emptyList()) }
                val tvDef = async { runCatching { tmdbApi.getPopularTv(1).results.map { it.toCinemaTitle(MediaType.TV) } }.getOrDefault(emptyList()) }

                val trending = trendingDef.await()
                val popular = popularDef.await()
                val latest = latestDef.await()
                val topRated = topRatedDef.await()
                val series = tvDef.await()

                val allEmpty = trending.isEmpty() && popular.isEmpty() && latest.isEmpty() && topRated.isEmpty()
                val feed = if (allEmpty) {
                    HomeFeedData(
                        featured = openFilms,
                        trending = openFilms,
                        popular = openFilms.reversed(),
                        latest = openFilms,
                        topRated = openFilms.sortedByDescending { it.rating },
                        recommended = openFilms,
                        popularSeries = emptyList(),
                        openCinema = openFilms,
                        tmdbConfigured = true,
                        usedOfflineFallback = true
                    )
                } else {
                    val featuredPool = (openFilms.take(2) + trending.take(4)).distinctBy { it.id }
                    val recommended = (topRated.take(6) + popular.drop(2).take(6)).distinctBy { it.id }
                    HomeFeedData(
                        featured = featuredPool,
                        trending = trending,
                        popular = popular,
                        latest = latest,
                        topRated = topRated,
                        recommended = recommended,
                        popularSeries = series,
                        openCinema = openFilms,
                        tmdbConfigured = true,
                        usedOfflineFallback = false
                    )
                }
                feedCache[cacheKey] = CacheEntry(feed, System.currentTimeMillis())
                feed
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load TMDB home feed", e)
            HomeFeedData(
                featured = openFilms,
                trending = openFilms,
                popular = openFilms,
                latest = openFilms,
                topRated = openFilms.sortedByDescending { it.rating },
                recommended = openFilms,
                openCinema = openFilms,
                tmdbConfigured = true,
                usedOfflineFallback = true
            )
        }
    }

    suspend fun loadMoviesByCategory(category: CinemaCategory, page: Int): PagedCatalogResult {
        if (!isTmdbConfigured) {
            val filtered = filterLocalOpenCatalog(category)
            return PagedCatalogResult(filtered, page = 1, totalPages = 1, tmdbConfigured = false)
        }
        return try {
            val response = if (category.id == "all") {
                tmdbApi.getPopularMovies(page)
            } else {
                tmdbApi.discoverMovies(
                    page = page,
                    originalLanguage = category.languageCode,
                    genres = category.movieGenreId?.toString()
                )
            }
            val items = response.results.map { it.toCinemaTitle(MediaType.MOVIE) }
            PagedCatalogResult(
                items = items,
                page = response.page,
                totalPages = response.totalPages.coerceAtLeast(1),
                tmdbConfigured = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Movie category fetch failed for ${category.name}", e)
            PagedCatalogResult(
                items = if (page == 1) filterLocalOpenCatalog(category) else emptyList(),
                page = page,
                totalPages = 1,
                tmdbConfigured = true
            )
        }
    }

    suspend fun loadSeriesByCategory(category: CinemaCategory, page: Int): PagedCatalogResult {
        if (!isTmdbConfigured) {
            return PagedCatalogResult(emptyList(), page = 1, totalPages = 1, tmdbConfigured = false)
        }
        return try {
            val response = if (category.id == "all") {
                tmdbApi.getPopularTv(page)
            } else {
                tmdbApi.discoverTv(
                    page = page,
                    originalLanguage = category.languageCode,
                    genres = category.tvGenreId?.toString()
                )
            }
            PagedCatalogResult(
                items = response.results.map { it.toCinemaTitle(MediaType.TV) },
                page = response.page,
                totalPages = response.totalPages.coerceAtLeast(1),
                tmdbConfigured = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Series fetch failed for ${category.name}", e)
            PagedCatalogResult(emptyList(), page = page, totalPages = 1, tmdbConfigured = true)
        }
    }

    suspend fun search(
        query: String,
        genreName: String?,
        languageCode: String?,
        sortOption: SearchSortOption,
        catalogExtras: List<CinemaTitle>
    ): List<CinemaTitle> {
        val trimmed = query.trim()
        val localPool = (PublicDomainCatalog.openCinemaTitles + catalogExtras).distinctBy { it.id }

        val localMatches = localPool.filter { item ->
            val qOk = trimmed.isEmpty() ||
                item.title.contains(trimmed, ignoreCase = true) ||
                item.overview.contains(trimmed, ignoreCase = true) ||
                item.cast.any { it.name.contains(trimmed, ignoreCase = true) } ||
                item.genres.any { it.contains(trimmed, ignoreCase = true) }
            val gOk = genreName.isNullOrBlank() || item.genres.any { it.equals(genreName, ignoreCase = true) }
            val lOk = languageCode.isNullOrBlank() || item.language.equals(languageCode, ignoreCase = true)
            qOk && gOk && lOk
        }

        val remoteMatches = if (isTmdbConfigured && trimmed.isNotBlank()) {
            try {
                val results = tmdbApi.searchMulti(query = trimmed, page = 1).results
                val expanded = mutableListOf<CinemaTitle>()
                for (dto in results) {
                    when (dto.mediaType) {
                        "person" -> {
                            dto.knownFor?.forEach { work ->
                                val mt = if (work.mediaType == "tv") MediaType.TV else MediaType.MOVIE
                                expanded.add(work.toCinemaTitle(mt))
                            }
                        }
                        "tv" -> expanded.add(dto.toCinemaTitle(MediaType.TV))
                        else -> expanded.add(dto.toCinemaTitle(MediaType.MOVIE))
                    }
                }
                expanded.distinctBy { it.id }.filter { item ->
                    val gOk = genreName.isNullOrBlank() || item.genres.any { it.equals(genreName, ignoreCase = true) }
                    val lOk = languageCode.isNullOrBlank() || item.language.equals(languageCode, ignoreCase = true)
                    gOk && lOk
                }
            } catch (e: Exception) {
                Log.e(TAG, "Search failed for '$trimmed'", e)
                emptyList()
            }
        } else {
            emptyList()
        }

        val combined = (localMatches + remoteMatches).distinctBy { it.id }
        return when (sortOption) {
            SearchSortOption.RELEVANCE -> combined
            SearchSortOption.RATING -> combined.sortedByDescending { it.rating }
            SearchSortOption.NEWEST -> combined.sortedByDescending { it.releaseYear.toIntOrNull() ?: 0 }
            SearchSortOption.TITLE -> combined.sortedBy { it.title.lowercase() }
        }
    }

    suspend fun getTitleDetails(titleId: String, mediaType: MediaType, catalogExtras: List<CinemaTitle>): CinemaTitle? {
        PublicDomainCatalog.findById(titleId)?.let { return it }
        catalogExtras.firstOrNull { it.id == titleId }?.let { return it }

        detailsCache[titleId]?.takeIf { System.currentTimeMillis() - it.timestampMs < CACHE_TTL_MS }?.let {
            return it.data
        }

        val tmdbId = titleId.removePrefix("tmdb_movie_").removePrefix("tmdb_tv_").toIntOrNull() ?: return null
        if (!isTmdbConfigured) return null

        return try {
            val details = if (mediaType == MediaType.TV) {
                tmdbApi.getTvDetails(tmdbId)
            } else {
                tmdbApi.getMovieDetails(tmdbId)
            }
            var mapped = details.toCinemaTitle(mediaType)
            if (mediaType == MediaType.TV) {
                val seasons = details.seasons
                    .filter { it.seasonNumber >= 0 }
                    .sortedBy { it.seasonNumber }
                    .mapNotNull { summary ->
                        runCatching {
                            val season = tmdbApi.getTvSeason(tmdbId, summary.seasonNumber)
                            CinemaSeason(
                                seasonNumber = summary.seasonNumber,
                                name = summary.name.ifBlank { "Season ${summary.seasonNumber}" },
                                episodeCount = summary.episodeCount,
                                episodes = season.episodes.sortedBy { it.episodeNumber }.map { ep ->
                                    CinemaEpisode(
                                        id = ep.id, seasonNumber = ep.seasonNumber,
                                        episodeNumber = ep.episodeNumber, title = ep.name,
                                        overview = ep.overview.orEmpty(),
                                        stillUrl = ep.stillPath?.let { "$IMAGE_BASE/w500$it" }.orEmpty(),
                                        airDate = ep.airDate.orEmpty(), runtimeMinutes = ep.runtime ?: 0
                                    )
                                }
                            )
                        }.getOrNull()
                    }
                mapped = mapped.copy(seasons = seasons)
            }
            detailsCache[titleId] = CacheEntry(mapped, System.currentTimeMillis())
            mapped
        } catch (e: Exception) {
            Log.e(TAG, "Details fetch failed for $titleId", e)
            null
        }
    }

    private fun filterLocalOpenCatalog(category: CinemaCategory): List<CinemaTitle> {
        if (category.id == "all") return PublicDomainCatalog.openCinemaTitles
        return PublicDomainCatalog.openCinemaTitles.filter { title ->
            val langMatch = category.languageCode == null || title.language.equals(category.languageCode, ignoreCase = true)
            val genreName = category.movieGenreId?.let { CinemaCategories.genreName(it) }
            val genreMatch = genreName == null || title.genres.any {
                it.equals(genreName, ignoreCase = true) ||
                    (category.id == "anime" && it.equals("Anime", ignoreCase = true))
            }
            langMatch && genreMatch
        }
    }

    private fun TmdbMediaDto.toCinemaTitle(fallbackType: MediaType): CinemaTitle {
        val type = when (mediaType) {
            "tv" -> MediaType.TV
            "movie" -> MediaType.MOVIE
            else -> fallbackType
        }
        val date = releaseDate ?: firstAirDate.orEmpty()
        val year = date.take(4)
        return CinemaTitle(
            id = "tmdb_${type.wireValue}_$id",
            tmdbId = id,
            mediaType = type,
            title = (title ?: name).orEmpty().ifBlank { "Untitled" },
            overview = overview.orEmpty(),
            posterUrl = posterPath?.let { "$IMAGE_BASE/w500$it" }.orEmpty(),
            backdropUrl = backdropPath?.let { "$IMAGE_BASE/w1280$it" }.orEmpty(),
            releaseYear = year,
            releaseDate = date,
            rating = voteAverage ?: 0.0,
            language = originalLanguage.orEmpty().ifBlank { "en" },
            genres = genreIds.mapNotNull { CinemaCategories.genreName(it) },
            streamSource = StreamSource(licenseType = LicenseType.UNAVAILABLE)
        )
    }

    private fun TmdbDetailsDto.toCinemaTitle(mediaType: MediaType): CinemaTitle {
        val date = releaseDate ?: firstAirDate.orEmpty()
        val year = date.take(4)
        val officialTrailer = videos?.results
            ?.sortedByDescending { (it.official == true) && it.type.equals("Trailer", ignoreCase = true) }
            ?.firstOrNull { it.site.equals("YouTube", ignoreCase = true) && !it.key.isNullOrBlank() }
        val trailerUrl = officialTrailer?.key?.let { key ->
            val safeKey = key.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
            if (safeKey.isNotBlank()) "https://www.youtube.com/watch?v=$safeKey" else ""
        }.orEmpty()

        val countryData = watchProviders?.results?.get("LK")
            ?: watchProviders?.results?.get("US")
            ?: watchProviders?.results?.values?.firstOrNull()
        val officialLink = UrlValidator.sanitizeHttpsOrEmpty(countryData?.link)

        val providerLinks = mutableListOf<WatchProviderLink>()
        countryData?.flatrate?.take(5)?.forEach {
            providerLinks.add(
                WatchProviderLink(
                    name = it.providerName,
                    type = "Stream",
                    logoUrl = it.logoPath?.let { p -> "$IMAGE_BASE/w92$p" }.orEmpty(),
                    linkUrl = officialLink
                )
            )
        }
        countryData?.rent?.take(3)?.forEach {
            providerLinks.add(
                WatchProviderLink(
                    name = it.providerName,
                    type = "Rent",
                    logoUrl = it.logoPath?.let { p -> "$IMAGE_BASE/w92$p" }.orEmpty(),
                    linkUrl = officialLink
                )
            )
        }
        countryData?.buy?.take(3)?.forEach {
            providerLinks.add(
                WatchProviderLink(
                    name = it.providerName,
                    type = "Buy",
                    logoUrl = it.logoPath?.let { p -> "$IMAGE_BASE/w92$p" }.orEmpty(),
                    linkUrl = officialLink
                )
            )
        }

        val director = credits?.crew
            ?.firstOrNull { it.job.equals("Director", ignoreCase = true) }
            ?.name.orEmpty()

        val cast = credits?.cast?.take(16)?.map { member ->
            CastMember(
                id = member.id.toString(),
                name = member.name,
                character = member.character.orEmpty(),
                profileUrl = member.profilePath?.let { "$IMAGE_BASE/w185$it" }.orEmpty()
            )
        }.orEmpty()

        val similarList = similar?.results?.take(12)?.map { it.toCinemaTitle(mediaType) }.orEmpty()

        return CinemaTitle(
            id = "tmdb_${mediaType.wireValue}_$id",
            tmdbId = id,
            mediaType = mediaType,
            title = (title ?: name).orEmpty().ifBlank { "Untitled" },
            overview = overview.orEmpty(),
            posterUrl = posterPath?.let { "$IMAGE_BASE/w500$it" }.orEmpty(),
            backdropUrl = backdropPath?.let { "$IMAGE_BASE/w1280$it" }.orEmpty(),
            releaseYear = year,
            releaseDate = date,
            runtimeMinutes = runtime ?: episodeRunTime?.firstOrNull() ?: 0,
            rating = voteAverage ?: 0.0,
            language = originalLanguage.orEmpty().ifBlank { "en" },
            genres = genres.map { it.name },
            cast = cast,
            director = director,
            streamSource = StreamSource(
                trailerUrl = trailerUrl,
                trailerLabel = officialTrailer?.name ?: "Official Trailer",
                officialLink = officialLink,
                licenseType = if (providerLinks.isNotEmpty() || officialLink.isNotBlank()) {
                    LicenseType.OFFICIAL_PROVIDER
                } else {
                    LicenseType.UNAVAILABLE
                },
                attribution = "Metadata provided by TMDB. Streaming rights belong to official providers."
            ),
            watchProviders = providerLinks,
            similar = similarList
        )
    }
}
