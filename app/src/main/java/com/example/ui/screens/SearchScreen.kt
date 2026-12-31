package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.model.CinemaCategories
import com.example.data.model.CinemaTitle
import com.example.data.model.SearchSortOption
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaGoldTint
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import com.example.ui.viewmodel.SearchUiState

private val suggestedQueries = listOf("Sintel", "Tears of Steel", "Sci-Fi", "Action", "Korean", "Anime")
private val quickGenres = listOf("Action", "Adventure", "Comedy", "Documentary", "Fantasy", "Horror", "Romance", "Sci-Fi", "Thriller")

@Composable
fun SearchScreen(
    searchState: SearchUiState,
    searchHistory: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onFiltersChange: (genre: String?, language: String?, sort: SearchSortOption) -> Unit,
    onClearHistory: () -> Unit,
    onTitleClick: (CinemaTitle) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding()
            .testTag("search_screen")
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            color = CinemaBrightGold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        OutlinedTextField(
            value = searchState.query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search movies, series, or actors...", color = CinemaSecondaryText) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CinemaGold) },
            trailingIcon = {
                if (searchState.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = CinemaSecondaryText)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CinemaCharcoal,
                unfocusedContainerColor = CinemaCharcoal,
                focusedBorderColor = CinemaGold,
                unfocusedBorderColor = CinemaCardBorder,
                focusedTextColor = CinemaWhite,
                unfocusedTextColor = CinemaWhite,
                cursorColor = CinemaBrightGold
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                onSubmitQuery(searchState.query)
                keyboard?.hide()
            }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Sort row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchSortOption.entries) { option ->
                val selected = searchState.sortOption == option
                FilterChip(
                    selected = selected,
                    onClick = {
                        onFiltersChange(searchState.selectedGenre, searchState.selectedLanguage, option)
                    },
                    label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                    border = BorderStroke(1.dp, if (selected) CinemaGold else CinemaCardBorder),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CinemaCharcoal,
                        labelColor = CinemaSecondaryText,
                        selectedContainerColor = CinemaGoldTint,
                        selectedLabelColor = CinemaBrightGold
                    )
                )
            }
        }

        // Genre filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickGenres) { genre ->
                val selected = searchState.selectedGenre == genre
                FilterChip(
                    selected = selected,
                    onClick = {
                        val next = if (selected) null else genre
                        onFiltersChange(next, searchState.selectedLanguage, searchState.sortOption)
                    },
                    label = { Text(genre, style = MaterialTheme.typography.labelSmall) },
                    border = BorderStroke(1.dp, if (selected) CinemaGold else CinemaCardBorder),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CinemaObsidian,
                        labelColor = CinemaSecondaryText,
                        selectedContainerColor = CinemaGoldTint,
                        selectedLabelColor = CinemaBrightGold
                    )
                )
            }
        }

        // Language filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CinemaCategories.languageFilterOptions.drop(1)) { (code, label) ->
                val selected = searchState.selectedLanguage == code
                FilterChip(
                    selected = selected,
                    onClick = {
                        val next = if (selected) null else code
                        onFiltersChange(searchState.selectedGenre, next, searchState.sortOption)
                    },
                    label = { Text(label.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) },
                    border = BorderStroke(1.dp, if (selected) CinemaGold else CinemaCardBorder),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CinemaObsidian,
                        labelColor = CinemaSecondaryText,
                        selectedContainerColor = CinemaGoldTint,
                        selectedLabelColor = CinemaBrightGold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (searchHistory.isNotEmpty() && searchState.query.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = CinemaSecondaryText)
                TextButton(onClick = onClearHistory) {
                    Text("Clear", color = CinemaGold, style = MaterialTheme.typography.labelMedium)
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(searchHistory) { q ->
                    Surface(
                        color = CinemaCharcoal,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.75.dp, CinemaCardBorder),
                        modifier = Modifier.clickable { onSubmitQuery(q) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                            Text(q, style = MaterialTheme.typography.bodySmall, color = CinemaWhite)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        } else if (searchState.query.isBlank()) {
            Text(
                text = "Suggestions",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaSecondaryText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestedQueries) { q ->
                    Surface(
                        color = CinemaCharcoal,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.75.dp, CinemaCardBorder),
                        modifier = Modifier.clickable { onSubmitQuery(q) }
                    ) {
                        Text(
                            text = q,
                            style = MaterialTheme.typography.bodySmall,
                            color = CinemaBrightGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        when {
            searchState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaGold)
                }
            }

            searchState.results.isEmpty() -> {
                EmptyStateView(
                    title = "No Matches Found",
                    message = "Try a different movie title, actor name, genre, or clear your language filter."
                )
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 116.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "${searchState.results.size} result${if (searchState.results.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CinemaSecondaryText
                        )
                    }
                    items(searchState.results, key = { "sr_${it.id}" }) { item ->
                        CinemaPosterCard(
                            item = item,
                            onClick = { onTitleClick(item) },
                            width = 160.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
