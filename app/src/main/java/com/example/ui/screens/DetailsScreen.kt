package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CinemaTitle
import com.example.ui.components.AsyncCinemaImage
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LicenseBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaError
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaGoldTint
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import com.example.ui.viewmodel.UiLoadState
import com.example.util.UrlValidator
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailsScreen(
    titleState: UiLoadState<CinemaTitle>?,
    isInWatchlist: Boolean,
    isInFavorites: Boolean,
    onBack: () -> Unit,
    onWatchNow: (CinemaTitle) -> Unit,
    onToggleWatchlist: (CinemaTitle) -> Unit,
    onToggleFavorite: (CinemaTitle) -> Unit,
    onSimilarClick: (CinemaTitle) -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
    ) {
        when (titleState) {
            null, UiLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaGold)
                }
            }

            is UiLoadState.Error -> {
                EmptyStateView(
                    title = "Details Unavailable",
                    message = titleState.message,
                    actionLabel = stringResource(R.string.retry),
                    onAction = onRetry,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is UiLoadState.Success -> {
                val item = titleState.data
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .testTag("details_screen"),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item(key = "hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                        ) {
                            AsyncCinemaImage(
                                url = item.backdropUrl.ifBlank { item.posterUrl },
                                contentDescription = item.title,
                                fallbackRes = R.drawable.img_cinema_hero,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                CinemaObsidian.copy(alpha = 0.55f),
                                                Color.Transparent,
                                                CinemaObsidian.copy(alpha = 0.92f),
                                                CinemaObsidian
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AsyncCinemaImage(
                                    url = item.posterUrl.ifBlank { item.backdropUrl },
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .width(104.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, CinemaGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    LicenseBadge(item.streamSource.licenseType)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = CinemaWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (item.releaseYear.isNotBlank()) {
                                            Text(item.releaseYear, style = MaterialTheme.typography.labelMedium, color = CinemaSecondaryText)
                                        }
                                        if (item.runtimeMinutes > 0) {
                                            Text("${item.runtimeMinutes} min", style = MaterialTheme.typography.labelMedium, color = CinemaSecondaryText)
                                        }
                                        if (item.rating > 0.0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Star, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", item.rating),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = CinemaBrightGold
                                                )
                                            }
                                        }
                                    }
                                    if (item.genres.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            item.genres.take(4).forEach { g ->
                                                Surface(
                                                    color = CinemaCharcoal,
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(0.5.dp, CinemaCardBorder)
                                                ) {
                                                    Text(
                                                        text = g,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CinemaSecondaryText,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Action CTAs
                    item(key = "actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (item.hasLegalStream) {
                                GoldPrimaryButton(
                                    text = "Watch Now",
                                    icon = Icons.Filled.PlayArrow,
                                    onClick = { onWatchNow(item) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("details_watch_now_button")
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CinemaCharcoal,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CinemaCardBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.unavailable_streaming),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CinemaBrightGold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "SECRET CINEMA only streams public-domain, Creative Commons, or authorized titles. Trailers are never labeled as full movies.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CinemaSecondaryText
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (UrlValidator.isValidHttpsUrl(item.streamSource.trailerUrl)) {
                                    GoldOutlinedButton(
                                        text = "Watch Trailer",
                                        icon = Icons.Filled.Theaters,
                                        onClick = {
                                            UrlValidator.openExternalHttpsUrl(context, item.streamSource.trailerUrl)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("details_trailer_button")
                                    )
                                }
                                if (UrlValidator.isValidHttpsUrl(item.streamSource.officialLink)) {
                                    GoldOutlinedButton(
                                        text = "Official Link",
                                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                                        onClick = {
                                            UrlValidator.openExternalHttpsUrl(context, item.streamSource.officialLink)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("details_official_link_button")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ActionChipButton(
                                    label = if (isInWatchlist) "Saved" else "Watchlist",
                                    icon = if (isInWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    tint = if (isInWatchlist) CinemaBrightGold else CinemaWhite,
                                    onClick = { onToggleWatchlist(item) },
                                    testTag = "details_watchlist_button"
                                )
                                ActionChipButton(
                                    label = if (isInFavorites) "Favorited" else "Favorite",
                                    icon = if (isInFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    tint = if (isInFavorites) CinemaError else CinemaWhite,
                                    onClick = { onToggleFavorite(item) },
                                    testTag = "details_favorite_button"
                                )
                                ActionChipButton(
                                    label = "Share",
                                    icon = Icons.Filled.Share,
                                    tint = CinemaWhite,
                                    onClick = {
                                        UrlValidator.shareTitle(
                                            context,
                                            item.title,
                                            item.releaseYear,
                                            item.streamSource.officialLink.ifBlank { item.streamSource.trailerUrl }
                                        )
                                    },
                                    testTag = "details_share_button"
                                )
                            }
                        }
                    }

                    // Overview
                    item(key = "overview") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text("Synopsis", style = MaterialTheme.typography.titleMedium, color = CinemaBrightGold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.overview.ifBlank { "No synopsis available for this title." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = CinemaWhite.copy(alpha = 0.9f)
                            )
                            if (item.director.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Director: ${item.director}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaSecondaryText
                                )
                            }
                            if (item.streamSource.attribution.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.streamSource.attribution,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaGold
                                )
                            }
                        }
                    }

                    // Complete season and episode metadata from TMDB. Playback appears only when an
                    // authorized video source has been attached by the administrator.
                    if (item.mediaType == com.example.data.model.MediaType.TV) {
                        item(key = "episodes_header") {
                            SectionHeader(title = "Seasons & Episodes")
                            Text(
                                text = if (item.seasons.isEmpty()) "Season information is not available yet." else "${item.seasons.size} seasons · ${item.seasons.sumOf { it.episodes.size }} episodes found",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaSecondaryText,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                        item.seasons.forEach { season ->
                            item(key = "season_${season.seasonNumber}") {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "${season.name}  ·  ${season.episodes.size} episodes",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CinemaBrightGold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    season.episodes.forEach { episode ->
                                        val episodeSource = item.episodeSources.firstOrNull {
                                            it.seasonNumber == episode.seasonNumber && it.episodeNumber == episode.episodeNumber
                                        }
                                        Surface(
                                            color = CinemaCharcoal,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(0.5.dp, CinemaCardBorder),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp)
                                                .then(if (episodeSource != null) Modifier.clickable {
                                                    onWatchNow(item.copy(
                                                        title = "${item.title} · S${episode.seasonNumber}E${episode.episodeNumber}",
                                                        streamSource = item.streamSource.copy(
                                                            videoUrl = episodeSource.videoUrl,
                                                            subtitleSinhalaUrl = episodeSource.subtitleSinhalaUrl,
                                                            subtitleEnglishUrl = episodeSource.subtitleEnglishUrl,
                                                            licenseType = com.example.data.model.LicenseType.AUTHORIZED_UPLOAD
                                                        )
                                                    ))
                                                } else Modifier)
                                        ) {
                                            Column(Modifier.padding(11.dp)) {
                                                Text(
                                                    text = "E${episode.episodeNumber.toString().padStart(2, '0')} · ${episode.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = CinemaWhite
                                                )
                                                if (episode.overview.isNotBlank()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(episode.overview, style = MaterialTheme.typography.bodySmall, color = CinemaSecondaryText, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                                }
                                                val meta = listOf(episode.airDate, if (episode.runtimeMinutes > 0) "${episode.runtimeMinutes} min" else "").filter { it.isNotBlank() }.joinToString(" · ")
                                                if (meta.isNotBlank()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                                                }
                                                Text(if (episodeSource != null) "▶ Play episode" else "No authorized video source added yet.", style = MaterialTheme.typography.labelSmall, color = if (episodeSource != null) CinemaBrightGold else CinemaSecondaryText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Official Watch Providers
                    if (item.watchProviders.isNotEmpty()) {
                        item(key = "providers") {
                            SectionHeader(title = "Official Viewing Providers")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(item.watchProviders, key = { "${it.type}_${it.name}" }) { prov ->
                                    Surface(
                                        color = CinemaCharcoal,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.75.dp, CinemaCardBorder),
                                        modifier = Modifier.clickable(enabled = UrlValidator.isValidHttpsUrl(prov.linkUrl)) {
                                            UrlValidator.openExternalHttpsUrl(context, prov.linkUrl)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (prov.logoUrl.isNotBlank()) {
                                                AsyncCinemaImage(
                                                    url = prov.logoUrl,
                                                    contentDescription = prov.name,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                )
                                            }
                                            Column {
                                                Text(prov.name, style = MaterialTheme.typography.labelLarge, color = CinemaWhite)
                                                Text(prov.type, style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cast
                    if (item.cast.isNotEmpty()) {
                        item(key = "cast") {
                            Spacer(modifier = Modifier.height(8.dp))
                            SectionHeader(title = "Cast")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(item.cast, key = { it.id }) { member ->
                                    Column(
                                        modifier = Modifier.width(86.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AsyncCinemaImage(
                                            url = member.profileUrl,
                                            contentDescription = member.name,
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .border(1.dp, CinemaCardBorder, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = member.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CinemaWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = member.character,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CinemaSecondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Similar Movies
                    if (item.similar.isNotEmpty()) {
                        item(key = "similar") {
                            Spacer(modifier = Modifier.height(10.dp))
                            SectionHeader(title = "Similar Titles")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(item.similar, key = { "sim_${it.id}" }) { sim ->
                                    CinemaPosterCard(item = sim, onClick = { onSimilarClick(sim) })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top floating back button
        Surface(
            color = CinemaObsidian.copy(alpha = 0.72f),
            shape = CircleShape,
            border = BorderStroke(0.75.dp, CinemaGold.copy(alpha = 0.5f)),
            modifier = Modifier
                .statusBarsPadding()
                .padding(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("details_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = CinemaBrightGold
                )
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = CinemaGoldTint.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.75.dp, CinemaCardBorder),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = CinemaWhite)
        }
    }
}
