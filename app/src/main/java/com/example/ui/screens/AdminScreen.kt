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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CatalogMovieDoc
import com.example.data.model.CategoryDoc
import com.example.data.model.FeaturedSlotDoc
import com.example.data.model.UserProfileDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaError
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaGoldTint
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import com.example.ui.viewmodel.MainUiState

@Composable
fun AdminScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSaveMovie: (CatalogMovieDoc, String?) -> Unit,
    onDeleteMovie: (String) -> Unit,
    onSaveCategory: (String, String, Int, Boolean, String?) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveFeatured: (String, String, String, String, Int, Boolean, String?) -> Unit,
    onDeleteFeatured: (String) -> Unit,
    onRefreshUsers: () -> Unit,
    onToggleUserRole: (UserProfileDoc, Boolean) -> Unit
) {
    if (!state.isAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CinemaObsidian)
        ) {
            EmptyStateView(
                title = "Access Restricted",
                message = "The Admin Dashboard requires verified administrator permissions.",
                actionLabel = "Go Back",
                onAction = onBack,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingMovie by remember { mutableStateOf<CatalogMovieDoc?>(null) }
    var showMovieDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryDoc?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingFeatured by remember { mutableStateOf<FeaturedSlotDoc?>(null) }
    var showFeaturedDialog by remember { mutableStateOf(false) }

    val tabs = listOf("Movies", "Categories", "Featured", "Users")

    Scaffold(
        containerColor = CinemaObsidian,
        floatingActionButton = {
            if (selectedTab < 3) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> { editingMovie = null; showMovieDialog = true }
                            1 -> { editingCategory = null; showCategoryDialog = true }
                            2 -> { editingFeatured = null; showFeaturedDialog = true }
                        }
                    },
                    containerColor = CinemaGold,
                    contentColor = CinemaObsidian,
                    modifier = Modifier.testTag("admin_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add item")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .testTag("admin_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = CinemaBrightGold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge, color = CinemaBrightGold)
                    Text("Protected by server-side Firestore RBAC", style = MaterialTheme.typography.labelSmall, color = CinemaSecondaryText)
                }
                if (selectedTab == 3) {
                    IconButton(onClick = onRefreshUsers) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh users", tint = CinemaGold)
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CinemaCharcoal,
                contentColor = CinemaBrightGold,
                indicator = { positions ->
                    if (selectedTab < positions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = CinemaGold
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) CinemaBrightGold else CinemaSecondaryText
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminMoviesList(
                    movies = state.catalogMovies,
                    onEdit = { editingMovie = it; showMovieDialog = true },
                    onDelete = onDeleteMovie
                )
                1 -> AdminCategoriesList(
                    categories = state.categories,
                    onEdit = { editingCategory = it; showCategoryDialog = true },
                    onDelete = onDeleteCategory
                )
                2 -> AdminFeaturedList(
                    slots = state.featuredSlots,
                    onEdit = { editingFeatured = it; showFeaturedDialog = true },
                    onDelete = onDeleteFeatured
                )
                3 -> AdminUsersList(
                    users = state.adminUsers,
                    currentUid = state.currentUser?.uid.orEmpty(),
                    onToggleRole = onToggleUserRole
                )
            }
        }
    }

    if (showMovieDialog) {
        MovieEditorDialog(
            initial = editingMovie,
            onDismiss = { showMovieDialog = false },
            onSave = { doc ->
                onSaveMovie(doc, editingMovie?.id)
                showMovieDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            initial = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { name, slug, order, active ->
                onSaveCategory(name, slug, order, active, editingCategory?.id)
                showCategoryDialog = false
            }
        )
    }

    if (showFeaturedDialog) {
        FeaturedEditorDialog(
            initial = editingFeatured,
            onDismiss = { showFeaturedDialog = false },
            onSave = { movieId, title, subtitle, backdrop, order, active ->
                onSaveFeatured(movieId, title, subtitle, backdrop, order, active, editingFeatured?.id)
                showFeaturedDialog = false
            }
        )
    }
}

@Composable
private fun AdminMoviesList(
    movies: List<CatalogMovieDoc>,
    onEdit: (CatalogMovieDoc) -> Unit,
    onDelete: (String) -> Unit
) {
    if (movies.isEmpty()) {
        EmptyStateView(
            title = "No Vault Movies Yet",
            message = "Tap + to add an authorized public-domain, Creative Commons, or licensed video."
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(movies, key = { it.id }) { m ->
            Surface(
                color = CinemaCharcoal,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, CinemaCardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = CinemaWhite)
                        Text(
                            text = "${m.licenseType} • ${if (m.published) "Published" else "Draft"}${if (m.featured) " • Featured" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaGold
                        )
                    }
                    IconButton(onClick = { onEdit(m) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit movie", tint = CinemaBrightGold)
                    }
                    IconButton(onClick = { onDelete(m.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete movie", tint = CinemaError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesList(
    categories: List<CategoryDoc>,
    onEdit: (CategoryDoc) -> Unit,
    onDelete: (String) -> Unit
) {
    if (categories.isEmpty()) {
        EmptyStateView(title = "No Custom Categories", message = "Tap + to manage curated categories.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(categories, key = { it.id }) { c ->
            Surface(
                color = CinemaCharcoal,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, CinemaCardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium, color = CinemaWhite)
                        Text("Slug: ${c.slug} • Order: ${c.displayOrder} • ${if (c.active) "Active" else "Hidden"}", style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                    }
                    IconButton(onClick = { onEdit(c) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit category", tint = CinemaBrightGold)
                    }
                    IconButton(onClick = { onDelete(c.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = CinemaError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFeaturedList(
    slots: List<FeaturedSlotDoc>,
    onEdit: (FeaturedSlotDoc) -> Unit,
    onDelete: (String) -> Unit
) {
    if (slots.isEmpty()) {
        EmptyStateView(title = "No Featured Slots", message = "Tap + to promote a licensed title to the hero banner.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(slots, key = { it.id }) { s ->
            Surface(
                color = CinemaCharcoal,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, CinemaCardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, color = CinemaWhite)
                        Text("Ref: ${s.movieId} • Order: ${s.displayOrder} • ${if (s.active) "Active" else "Paused"}", style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                    }
                    IconButton(onClick = { onEdit(s) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit slot", tint = CinemaBrightGold)
                    }
                    IconButton(onClick = { onDelete(s.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete slot", tint = CinemaError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersList(
    users: List<UserProfileDoc>,
    currentUid: String,
    onToggleRole: (UserProfileDoc, Boolean) -> Unit
) {
    if (users.isEmpty()) {
        EmptyStateView(title = "No Users Loaded", message = "Tap the refresh icon to load registered users.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(users, key = { it.id }) { u ->
            val uid = u.userId.ifBlank { u.id }
            val isSelf = uid == currentUid
            val isAdmin = u.role == "admin"
            Surface(
                color = CinemaCharcoal,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, CinemaCardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.displayName.ifBlank { "Member" }, style = MaterialTheme.typography.titleMedium, color = CinemaWhite)
                        Text(u.email.ifBlank { uid }, style = MaterialTheme.typography.bodySmall, color = CinemaSecondaryText)
                        Text("Role: ${u.role.uppercase()}", style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                    }
                    if (!isSelf) {
                        TextButton(onClick = { onToggleRole(u, !isAdmin) }) {
                            Text(if (isAdmin) "Revoke" else "Make Admin", color = CinemaBrightGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieEditorDialog(
    initial: CatalogMovieDoc?,
    onDismiss: () -> Unit,
    onSave: (CatalogMovieDoc) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var overview by remember { mutableStateOf(initial?.overview.orEmpty()) }
    var mediaType by remember { mutableStateOf(initial?.mediaType ?: "movie") }
    var posterUrl by remember { mutableStateOf(initial?.posterUrl.orEmpty()) }
    var backdropUrl by remember { mutableStateOf(initial?.backdropUrl.orEmpty()) }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl.orEmpty()) }
    var subtitleUrl by remember { mutableStateOf(initial?.subtitleUrl.orEmpty()) }
    var subtitleSinhalaUrl by remember { mutableStateOf(initial?.subtitleSinhalaUrl.orEmpty()) }
    var subtitleEnglishUrl by remember { mutableStateOf(initial?.subtitleEnglishUrl.orEmpty()) }
    var episodeSourcesText by remember { mutableStateOf(initial?.episodeSourcesText.orEmpty()) }
    var trailerUrl by remember { mutableStateOf(initial?.trailerUrl.orEmpty()) }
    var officialLink by remember { mutableStateOf(initial?.officialLink.orEmpty()) }
    var releaseYear by remember { mutableStateOf(initial?.releaseYear.orEmpty()) }
    var runtime by remember { mutableStateOf(initial?.runtimeMinutes?.takeIf { it > 0 }?.toString().orEmpty()) }
    var genres by remember { mutableStateOf(initial?.genres?.joinToString(", ").orEmpty()) }
    var language by remember { mutableStateOf(initial?.language ?: "en") }
    var licenseType by remember { mutableStateOf(initial?.licenseType ?: "Public Domain") }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaCharcoal,
        title = { Text(if (initial == null) "Add Vault Movie" else "Edit Vault Movie", color = CinemaBrightGold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminField(title, { title = it }, "Title *")
                AdminField(overview, { overview = it }, "Overview")
                AdminField(mediaType, { mediaType = it.lowercase() }, "Media type: movie or tv")
                AdminField(releaseYear, { releaseYear = it }, "Release Year")
                AdminField(runtime, { runtime = it }, "Runtime (min)")
                AdminField(language, { language = it }, "Language (en, si, ko...)")
                AdminField(genres, { genres = it }, "Genres (comma separated)")
                AdminField(posterUrl, { posterUrl = it }, "Poster URL (https://)")
                AdminField(backdropUrl, { backdropUrl = it }, "Banner / Backdrop URL (https://)")
                AdminField(videoUrl, { videoUrl = it }, "Video URL (YouTube / archive.org MP4 / direct MP4 or HLS)")
                AdminField(subtitleUrl, { subtitleUrl = it }, "Legacy / default subtitle URL")
                AdminField(subtitleSinhalaUrl, { subtitleSinhalaUrl = it }, "Sinhala subtitle URL (.vtt/.srt https://)")
                AdminField(subtitleEnglishUrl, { subtitleEnglishUrl = it }, "English subtitle URL (.vtt/.srt https://)")
                Text("TV episode streams (one episode per line)", color = CinemaBrightGold, style = MaterialTheme.typography.labelLarge)
                Text("YouTube links use the official YouTube player. For external Sinhala / English subtitle files, use a direct MP4 or an Internet Archive /download/... MP4 link. YouTube captions must be uploaded to YouTube and selected in its player.", color = CinemaSecondaryText, style = MaterialTheme.typography.labelSmall)
                OutlinedTextField(
                    value = episodeSourcesText,
                    onValueChange = { episodeSourcesText = it },
                    label = { Text("S|E|Title|Video URL|Sinhala URL|English URL") },
                    minLines = 4,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold, unfocusedBorderColor = CinemaCardBorder,
                        focusedLabelColor = CinemaBrightGold, unfocusedLabelColor = CinemaSecondaryText,
                        focusedTextColor = CinemaWhite, unfocusedTextColor = CinemaWhite, cursorColor = CinemaGold
                    )
                )
                Text("Example IA: 1|1|Episode 1|https://archive.org/download/your-item/episode01.mp4|https://your-site/si.vtt|https://your-site/en.vtt\nExample YouTube: 1|2|Episode 2|https://youtu.be/VIDEO_ID", color = CinemaSecondaryText, style = MaterialTheme.typography.labelSmall)
                AdminField(trailerUrl, { trailerUrl = it }, "Trailer URL (https://)")
                AdminField(officialLink, { officialLink = it }, "Official Provider Link (https://)")
                AdminField(licenseType, { licenseType = it }, "License (Public Domain / Creative Commons / Authorized Upload)")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Featured", color = CinemaWhite)
                    Switch(checked = featured, onCheckedChange = { featured = it }, colors = SwitchDefaults.colors(checkedTrackColor = CinemaGold))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published", color = CinemaWhite)
                    Switch(checked = published, onCheckedChange = { published = it }, colors = SwitchDefaults.colors(checkedTrackColor = CinemaGold))
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Save",
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        CatalogMovieDoc(
                            title = title,
                            overview = overview,
                            mediaType = if (mediaType == "tv") "tv" else "movie",
                            posterUrl = posterUrl,
                            backdropUrl = backdropUrl,
                            releaseYear = releaseYear,
                            runtimeMinutes = runtime.toIntOrNull() ?: 0,
                            rating = initial?.rating ?: 0.0,
                            language = language.ifBlank { "en" },
                            genres = genres.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            videoUrl = videoUrl,
                            subtitleUrl = subtitleUrl,
                            subtitleSinhalaUrl = subtitleSinhalaUrl,
                            subtitleEnglishUrl = subtitleEnglishUrl,
                            episodeSourcesText = episodeSourcesText,
                            trailerUrl = trailerUrl,
                            officialLink = officialLink,
                            licenseType = licenseType,
                            featured = featured,
                            published = published
                        )
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CinemaSecondaryText) }
        }
    )
}

@Composable
private fun CategoryEditorDialog(
    initial: CategoryDoc?,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var slug by remember { mutableStateOf(initial?.slug.orEmpty()) }
    var order by remember { mutableStateOf(initial?.displayOrder?.toString() ?: "0") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaCharcoal,
        title = { Text(if (initial == null) "Add Category" else "Edit Category", color = CinemaBrightGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminField(name, { name = it }, "Category Name *")
                AdminField(slug, { slug = it }, "Slug (lowercase-dashes)")
                AdminField(order, { order = it }, "Display Order")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active", color = CinemaWhite)
                    Switch(checked = active, onCheckedChange = { active = it }, colors = SwitchDefaults.colors(checkedTrackColor = CinemaGold))
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Save",
                enabled = name.isNotBlank(),
                onClick = { onSave(name, slug, order.toIntOrNull() ?: 0, active) }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = CinemaSecondaryText) } }
    )
}

@Composable
private fun FeaturedEditorDialog(
    initial: FeaturedSlotDoc?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, Boolean) -> Unit
) {
    var movieId by remember { mutableStateOf(initial?.movieId.orEmpty()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var backdropUrl by remember { mutableStateOf(initial?.backdropUrl.orEmpty()) }
    var order by remember { mutableStateOf(initial?.displayOrder?.toString() ?: "0") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaCharcoal,
        title = { Text(if (initial == null) "Add Featured Slot" else "Edit Featured Slot", color = CinemaBrightGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminField(movieId, { movieId = it }, "Movie ID *")
                AdminField(title, { title = it }, "Headline Title *")
                AdminField(subtitle, { subtitle = it }, "Subtitle")
                AdminField(backdropUrl, { backdropUrl = it }, "Backdrop URL (https://)")
                AdminField(order, { order = it }, "Display Order")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active", color = CinemaWhite)
                    Switch(checked = active, onCheckedChange = { active = it }, colors = SwitchDefaults.colors(checkedTrackColor = CinemaGold))
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Save",
                enabled = movieId.isNotBlank() && title.isNotBlank(),
                onClick = { onSave(movieId, title, subtitle, backdropUrl, order.toIntOrNull() ?: 0, active) }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = CinemaSecondaryText) } }
    )
}

@Composable
private fun AdminField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CinemaGold,
            unfocusedBorderColor = CinemaCardBorder,
            focusedLabelColor = CinemaBrightGold,
            unfocusedLabelColor = CinemaSecondaryText,
            focusedTextColor = CinemaWhite,
            unfocusedTextColor = CinemaWhite,
            cursorColor = CinemaGold
        )
    )
}
