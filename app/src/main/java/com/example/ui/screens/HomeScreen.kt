package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CinemaTitle
import com.example.data.repository.HomeFeedData
import com.example.ui.components.AsyncCinemaImage
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LicenseBadge
import com.example.ui.components.SecretCinemaWordmark
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerPosterCard
import com.example.ui.components.TmdbAttributionFooter
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaGoldTint
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.UiLoadState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun HomeScreen(
    state: MainUiState,
    onTitleClick: (CinemaTitle) -> Unit,
    onWatchClick: (CinemaTitle) -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSeeAllMovies: () -> Unit,
    onSeeAllSeries: () -> Unit,
    onRetry: () -> Unit
) {
    val catalogTitles = state.catalogMovies.filter { it.published }.map { it.toCinemaTitle() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SecretCinemaWordmark(compact = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = CinemaBrightGold
                        )
                    }
                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier.testTag("home_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = stringResource(R.string.cd_profile),
                            tint = CinemaBrightGold
                        )
                    }
                }
            }
        }

        when (val feedState = state.homeFeed) {
            UiLoadState.Loading -> {
                item(key = "hero_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(CinemaCharcoal)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_cinema_hero),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                item(key = "shimmer_row") {
                    Spacer(modifier = Modifier.height(20.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(4) { ShimmerPosterCard() }
                    }
                }
            }

            is UiLoadState.Error -> {
                item(key = "error") {
                    EmptyStateView(
                        title = "Connection Interrupted",
                        message = feedState.message,
                        actionLabel = stringResource(R.string.retry),
                        onAction = onRetry,
                        modifier = Modifier.padding(top = 64.dp)
                    )
                }
            }

            is UiLoadState.Success -> {
                val feed: HomeFeedData = feedState.data
                val heroItems = (catalogTitles.filter { it.featured } + feed.featured)
                    .distinctBy { it.id }
                    .ifEmpty { feed.openCinema }

                item(key = "hero_carousel") {
                    FeaturedHeroCarousel(
                        items = heroItems,
                        onTitleClick = onTitleClick,
                        onWatchClick = onWatchClick
                    )
                }

                if (!feed.tmdbConfigured) {
                    item(key = "tmdb_notice") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            color = CinemaGoldTint,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = CinemaBrightGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Showing the verified Open Cinema Vault. Add TMDB_API_KEY in AI Studio Secrets to unlock full global TMDB movies & TV series.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaWhite
                                )
                            }
                        }
                    }
                } else if (feed.usedOfflineFallback) {
                    item(key = "offline_notice") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            color = CinemaCharcoal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CinemaCardBorder)
                        ) {
                            Text(
                                text = "Live TMDB feed unreachable — displaying verified Open Cinema titles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaSecondaryText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (state.continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        SectionHeader(title = "Continue Watching")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.continueWatching, key = { "cw_${it.id}" }) { item ->
                                CinemaPosterCard(
                                    item = item,
                                    onClick = { onTitleClick(item) },
                                    showProgress = true
                                )
                            }
                        }
                    }
                }

                if (state.watchlist.isNotEmpty()) {
                    item(key = "watchlist_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Your Watchlist")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.watchlist, key = { "wl_${it.id}" }) { item ->
                                CinemaPosterCard(item = item, onClick = { onTitleClick(item) })
                            }
                        }
                    }
                }

                if (catalogTitles.isNotEmpty()) {
                    item(key = "admin_vault") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(
                            title = "Licensed Vault Originals",
                            subtitle = "Curated by SECRET CINEMA administrators"
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(catalogTitles, key = { "cat_${it.id}" }) { item ->
                                CinemaPosterCard(item = item, onClick = { onTitleClick(item) })
                            }
                        }
                    }
                }

                item(key = "open_cinema_row") {
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader(
                        title = "Watch Free • Open Cinema",
                        subtitle = "Verified Creative Commons & public-domain films"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(feed.openCinema, key = { "open_${it.id}" }) { item ->
                            CinemaPosterCard(item = item, onClick = { onTitleClick(item) })
                        }
                    }
                }

                if (feed.trending.isNotEmpty()) {
                    item(key = "trending_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Trending Movies", actionLabel = "See All", onAction = onSeeAllMovies)
                        PosterCarousel(feed.trending, "trend", onTitleClick)
                    }
                }

                if (feed.popular.isNotEmpty()) {
                    item(key = "popular_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Popular Movies", actionLabel = "Explore", onAction = onSeeAllMovies)
                        PosterCarousel(feed.popular, "pop", onTitleClick)
                    }
                }

                if (feed.latest.isNotEmpty()) {
                    item(key = "latest_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Latest Movies")
                        PosterCarousel(feed.latest, "latest", onTitleClick)
                    }
                }

                if (feed.topRated.isNotEmpty()) {
                    item(key = "top_rated_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Top Rated Movies")
                        PosterCarousel(feed.topRated, "top", onTitleClick)
                    }
                }

                if (feed.recommended.isNotEmpty()) {
                    item(key = "recommended_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Recommended for You")
                        PosterCarousel(feed.recommended, "rec", onTitleClick)
                    }
                }

                if (feed.popularSeries.isNotEmpty()) {
                    item(key = "popular_series_row") {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Popular TV Series", actionLabel = "See All", onAction = onSeeAllSeries)
                        PosterCarousel(feed.popularSeries, "tv", onTitleClick)
                    }
                }

                item(key = "attribution") {
                    TmdbAttributionFooter()
                }
            }
        }
    }
}

@Composable
private fun PosterCarousel(
    items: List<CinemaTitle>,
    prefix: String,
    onTitleClick: (CinemaTitle) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { "${prefix}_${it.id}" }) { item ->
            CinemaPosterCard(item = item, onClick = { onTitleClick(item) })
        }
    }
}

@Composable
private fun FeaturedHeroCarousel(
    items: List<CinemaTitle>,
    onTitleClick: (CinemaTitle) -> Unit,
    onWatchClick: (CinemaTitle) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size.coerceAtLeast(1) })
    LaunchedEffect(items.size) {
        if (items.size > 1) {
            while (true) {
                delay(6000)
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp
        ) { page ->
            val item = items[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CinemaCharcoal)
                    .clickable { onTitleClick(item) }
                    .testTag("hero_card_${item.id}")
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
                                    Color.Transparent,
                                    CinemaObsidian.copy(alpha = 0.45f),
                                    CinemaObsidian.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LicenseBadge(item.streamSource.licenseType)
                    if (item.hasLegalStream) {
                        Surface(
                            color = CinemaObsidian.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = CinemaGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "LEGAL HD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaBrightGold
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = CinemaWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (item.rating > 0.0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = CinemaGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", item.rating),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CinemaBrightGold
                                )
                            }
                        }
                        if (item.releaseYear.isNotBlank()) {
                            Text(
                                text = item.releaseYear,
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaSecondaryText
                            )
                        }
                        if (item.genres.isNotEmpty()) {
                            Text(
                                text = item.genres.take(2).joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaSecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (item.hasLegalStream) {
                            GoldPrimaryButton(
                                text = "Watch Now",
                                icon = Icons.Filled.PlayArrow,
                                onClick = { onWatchClick(item) },
                                modifier = Modifier.testTag("hero_watch_button")
                            )
                        }
                        GoldOutlinedButton(
                            text = "Details",
                            icon = Icons.Filled.Info,
                            onClick = { onTitleClick(item) },
                            modifier = Modifier.testTag("hero_details_button")
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(items.size.coerceAtMost(8)) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(4.dp)
                        .width(if (active) 22.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) CinemaGold else CinemaCardBorder)
                )
            }
        }
    }
}
