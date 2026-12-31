package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CinemaCategories
import com.example.data.model.CinemaCategory
import com.example.data.model.CinemaTitle
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.EmptyStateView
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
import com.example.ui.viewmodel.CatalogTabState

@Composable
fun MoviesScreen(
    tabState: CatalogTabState,
    onSelectCategory: (CinemaCategory) -> Unit,
    onLoadMore: () -> Unit,
    onTitleClick: (CinemaTitle) -> Unit
) {
    CatalogBrowserScreen(
        heading = "Movies",
        subheading = "World cinema across 17 curated categories",
        categories = CinemaCategories.allMovieCategories,
        tabState = tabState,
        onSelectCategory = onSelectCategory,
        onLoadMore = onLoadMore,
        onTitleClick = onTitleClick,
        testTagPrefix = "movies"
    )
}

@Composable
fun SeriesScreen(
    tabState: CatalogTabState,
    onSelectCategory: (CinemaCategory) -> Unit,
    onLoadMore: () -> Unit,
    onTitleClick: (CinemaTitle) -> Unit
) {
    CatalogBrowserScreen(
        heading = "TV Series",
        subheading = "Acclaimed dramas, anime & global series",
        categories = CinemaCategories.allTvCategories,
        tabState = tabState,
        onSelectCategory = onSelectCategory,
        onLoadMore = onLoadMore,
        onTitleClick = onTitleClick,
        testTagPrefix = "series"
    )
}

@Composable
private fun CatalogBrowserScreen(
    heading: String,
    subheading: String,
    categories: List<CinemaCategory>,
    tabState: CatalogTabState,
    onSelectCategory: (CinemaCategory) -> Unit,
    onLoadMore: () -> Unit,
    onTitleClick: (CinemaTitle) -> Unit,
    testTagPrefix: String
) {
    val gridState = rememberLazyGridState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore, tabState.page, tabState.totalPages) {
        if (shouldLoadMore && !tabState.isLoading && !tabState.isLoadingMore && tabState.page < tabState.totalPages) {
            onLoadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding()
            .testTag("${testTagPrefix}_screen")
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = heading,
                style = MaterialTheme.typography.headlineLarge,
                color = CinemaBrightGold
            )
            Text(
                text = subheading,
                style = MaterialTheme.typography.bodySmall,
                color = CinemaSecondaryText
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories, key = { "${testTagPrefix}_cat_${it.id}" }) { cat ->
                val selected = tabState.selectedCategory.id == cat.id
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) CinemaGold else CinemaCardBorder
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CinemaCharcoal,
                        labelColor = CinemaWhite,
                        selectedContainerColor = CinemaGoldTint,
                        selectedLabelColor = CinemaBrightGold
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_chip_${cat.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            tabState.isLoading -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(9) { ShimmerPosterCard(width = 120.dp) }
                }
            }

            tabState.items.isEmpty() -> {
                val msg = if (!tabState.tmdbConfigured) {
                    "Add TMDB_API_KEY in AI Studio Secrets to browse full TMDB ${heading.lowercase()} categories. Open-cinema movies remain available under Movies → All."
                } else {
                    "No titles found in ${tabState.selectedCategory.name} right now. Try another category."
                }
                EmptyStateView(
                    title = "No Titles Available",
                    message = msg,
                    modifier = Modifier.padding(top = 48.dp)
                )
            }

            else -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 116.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tabState.items, key = { "${testTagPrefix}_${it.id}" }) { item ->
                        CinemaPosterCard(
                            item = item,
                            onClick = { onTitleClick(item) },
                            width = 160.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (tabState.isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = CinemaGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        TmdbAttributionFooter()
                    }
                }
            }
        }
    }
}
