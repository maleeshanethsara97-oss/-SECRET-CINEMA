package com.example.data.remote

import com.example.data.model.CastMember
import com.example.data.model.CinemaTitle
import com.example.data.model.LicenseType
import com.example.data.model.MediaType
import com.example.data.model.StreamSource
import com.example.data.model.WatchProviderLink

/**
 * Verified Creative Commons / open-cinema titles distributed by the Blender Foundation
 * and served over HTTPS from Google's public video sample bucket.
 */
object PublicDomainCatalog {
    val openCinemaTitles: List<CinemaTitle> = listOf(
        CinemaTitle(
            id = "open_tears_of_steel",
            mediaType = MediaType.MOVIE,
            title = "Tears of Steel",
            overview = "In a dystopian Amsterdam, a group of warriors and scientists gather at the Oude Kerk in a desperate attempt to save the world from destructive robots using a fragile memory projection.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            releaseYear = "2012",
            releaseDate = "2012-09-26",
            runtimeMinutes = 12,
            rating = 7.4,
            language = "en",
            genres = listOf("Sci-Fi", "Action"),
            cast = listOf(
                CastMember("tos_1", "Derek de Lint", "Old Thom"),
                CastMember("tos_2", "Sergio Hasselbaink", "Barley"),
                CastMember("tos_3", "Denise Rebergen", "Celia")
            ),
            director = "Ian Hubert",
            streamSource = StreamSource(
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                trailerLabel = "Full Open Film (CC BY 3.0)",
                officialLink = "https://mango.blender.org/",
                licenseType = LicenseType.CREATIVE_COMMONS,
                qualityOptions = listOf("Auto", "1080p", "720p", "480p"),
                attribution = "(CC) Blender Foundation | mango.blender.org"
            ),
            watchProviders = listOf(
                WatchProviderLink(
                    name = "Blender Studio",
                    type = "Official Free Stream",
                    linkUrl = "https://mango.blender.org/"
                )
            ),
            featured = true,
            published = true
        ),
        CinemaTitle(
            id = "open_sintel",
            mediaType = MediaType.MOVIE,
            title = "Sintel",
            overview = "A lonely young woman searches across rugged peaks and ancient cities to rescue a baby dragon she once nursed back to health in this acclaimed animated fantasy short.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            releaseYear = "2010",
            releaseDate = "2010-09-27",
            runtimeMinutes = 15,
            rating = 8.1,
            language = "en",
            genres = listOf("Fantasy", "Adventure", "Anime"),
            cast = listOf(
                CastMember("sin_1", "Halina Reijn", "Sintel"),
                CastMember("sin_2", "Thom Hoffman", "Shaman")
            ),
            director = "Colin Levy",
            streamSource = StreamSource(
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                trailerLabel = "Full Open Film (CC BY 3.0)",
                officialLink = "https://durian.blender.org/",
                licenseType = LicenseType.CREATIVE_COMMONS,
                qualityOptions = listOf("Auto", "1080p", "720p", "480p"),
                attribution = "(CC) Blender Foundation | durian.blender.org"
            ),
            watchProviders = listOf(
                WatchProviderLink(
                    name = "Blender Foundation",
                    type = "Official Free Stream",
                    linkUrl = "https://durian.blender.org/"
                )
            ),
            featured = true,
            published = true
        ),
        CinemaTitle(
            id = "open_elephants_dream",
            mediaType = MediaType.MOVIE,
            title = "Elephants Dream",
            overview = "Two travellers explore a surreal, infinite mechanical labyrinth where reality bends to imagination and conflicting perspectives collide inside the Machine.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            releaseYear = "2006",
            releaseDate = "2006-03-24",
            runtimeMinutes = 11,
            rating = 6.9,
            language = "en",
            genres = listOf("Sci-Fi", "Thriller", "Fantasy"),
            cast = listOf(
                CastMember("ed_1", "Tygo Gernandt", "Proog"),
                CastMember("ed_2", "Cas Jansen", "Emo")
            ),
            director = "Bassam Kurdali",
            streamSource = StreamSource(
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                trailerLabel = "Full Open Film (CC BY 2.5)",
                officialLink = "https://orange.blender.org/",
                licenseType = LicenseType.CREATIVE_COMMONS,
                qualityOptions = listOf("Auto", "1080p", "720p", "480p"),
                attribution = "(CC) Blender Foundation | orange.blender.org"
            ),
            watchProviders = listOf(
                WatchProviderLink(
                    name = "Blender Orange",
                    type = "Official Free Stream",
                    linkUrl = "https://orange.blender.org/"
                )
            ),
            featured = true,
            published = true
        ),
        CinemaTitle(
            id = "open_big_buck_bunny",
            mediaType = MediaType.MOVIE,
            title = "Big Buck Bunny",
            overview = "When a gentle giant rabbit's peaceful morning is ruined by a trio of mischievous forest rodents, he hatches an elaborate, slapstick scheme of comedic payback.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            releaseYear = "2008",
            releaseDate = "2008-05-30",
            runtimeMinutes = 10,
            rating = 7.2,
            language = "en",
            genres = listOf("Comedy", "Adventure"),
            cast = listOf(
                CastMember("bbb_1", "Blender Peach Team", "Original Production")
            ),
            director = "Sacha Goedegebure",
            streamSource = StreamSource(
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                trailerLabel = "Full Open Film (CC BY 3.0)",
                officialLink = "https://peach.blender.org/",
                licenseType = LicenseType.CREATIVE_COMMONS,
                qualityOptions = listOf("Auto", "1080p", "720p", "480p"),
                attribution = "(CC) Blender Foundation | peach.blender.org"
            ),
            watchProviders = listOf(
                WatchProviderLink(
                    name = "Blender Peach",
                    type = "Official Free Stream",
                    linkUrl = "https://peach.blender.org/"
                )
            ),
            featured = false,
            published = true
        )
    )

    fun findById(id: String): CinemaTitle? = openCinemaTitles.firstOrNull { it.id == id }
}
