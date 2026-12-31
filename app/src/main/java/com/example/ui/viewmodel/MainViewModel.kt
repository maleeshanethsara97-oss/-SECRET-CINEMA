package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.firebase.AuthHelper
import com.example.data.firebase.AuthResult
import com.example.data.firebase.FirestoreErrorHandler
import com.example.data.local.LocalSettings
import com.example.data.model.CatalogMovieDoc
import com.example.data.model.CategoryDoc
import com.example.data.model.CinemaCategories
import com.example.data.model.CinemaCategory
import com.example.data.model.CinemaTitle
import com.example.data.model.FeaturedSlotDoc
import com.example.data.model.MediaType
import com.example.data.model.SearchSortOption
import com.example.data.model.UserProfileDoc
import com.example.data.repository.HomeFeedData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Success<T>(val data: T) : UiLoadState<T>
    data class Error(val message: String) : UiLoadState<Nothing>
}

data class CatalogTabState(
    val selectedCategory: CinemaCategory,
    val items: List<CinemaTitle> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val tmdbConfigured: Boolean = false
)

data class SearchUiState(
    val query: String = "",
    val selectedGenre: String? = null,
    val selectedLanguage: String? = null,
    val sortOption: SearchSortOption = SearchSortOption.RELEVANCE,
    val results: List<CinemaTitle> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false
)

data class MainUiState(
    val settings: LocalSettings = LocalSettings(),
    val isSignedIn: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val userProfile: UserProfileDoc? = null,
    val isAdmin: Boolean = false,
    val authLoading: Boolean = false,
    val homeFeed: UiLoadState<HomeFeedData> = UiLoadState.Loading,
    val watchlist: List<CinemaTitle> = emptyList(),
    val favorites: List<CinemaTitle> = emptyList(),
    val watchHistory: List<CinemaTitle> = emptyList(),
    val continueWatching: List<CinemaTitle> = emptyList(),
    val catalogMovies: List<CatalogMovieDoc> = emptyList(),
    val categories: List<CategoryDoc> = emptyList(),
    val featuredSlots: List<FeaturedSlotDoc> = emptyList(),
    val adminUsers: List<UserProfileDoc> = emptyList(),
    val moviesTab: CatalogTabState = CatalogTabState(CinemaCategories.allMovieCategories.first()),
    val seriesTab: CatalogTabState = CatalogTabState(CinemaCategories.allTvCategories.first()),
    val searchState: SearchUiState = SearchUiState(),
    val selectedTitle: UiLoadState<CinemaTitle>? = null
)

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {
    private val prefs = container.preferencesManager
    private val cinemaRepo = container.cinemaRepository
    private val fsRepo = container.firestoreRepository
    private val auth = container.auth

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var userListenersJob: Job? = null
    private var catalogListenerJob: Job? = null
    private var searchJob: Job? = null
    private val titleCache = mutableMapOf<String, CinemaTitle>()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        handleAuthUserChanged(user)
    }

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        auth.addAuthStateListener(authStateListener)
        loadHomeFeed(forceRefresh = false)
        selectMovieCategory(CinemaCategories.allMovieCategories.first())
        selectSeriesCategory(CinemaCategories.allTvCategories.first())
        runSearch("")
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        userListenersJob?.cancel()
        catalogListenerJob?.cancel()
    }

    private fun handleAuthUserChanged(user: FirebaseUser?) {
        userListenersJob?.cancel()
        catalogListenerJob?.cancel()

        if (user == null) {
            _uiState.update {
                it.copy(
                    isSignedIn = false,
                    currentUser = null,
                    userProfile = null,
                    isAdmin = false,
                    watchlist = emptyList(),
                    favorites = emptyList(),
                    watchHistory = emptyList(),
                    continueWatching = emptyList(),
                    catalogMovies = emptyList(),
                    categories = emptyList(),
                    featuredSlots = emptyList(),
                    adminUsers = emptyList()
                )
            }
            return
        }

        _uiState.update { it.copy(isSignedIn = true, currentUser = user) }
        userListenersJob = viewModelScope.launch {
            val isAdmin = fsRepo.checkIsAdmin(user)
            _uiState.update { it.copy(isAdmin = isAdmin) }
            fsRepo.ensureUserProfile(user).onSuccess { profile ->
                _uiState.update { it.copy(userProfile = profile) }
            }.onFailure { err ->
                _events.tryEmit(FirestoreErrorHandler.userMessage(err, "profile sync"))
            }

            launch {
                fsRepo.observeWatchlist(user.uid).collect { list ->
                    _uiState.update { it.copy(watchlist = list.map { d -> d.toCinemaTitle() }) }
                }
            }
            launch {
                fsRepo.observeFavorites(user.uid).collect { list ->
                    _uiState.update { it.copy(favorites = list.map { d -> d.toCinemaTitle() }) }
                }
            }
            launch {
                fsRepo.observeHistory(user.uid).collect { list ->
                    _uiState.update { it.copy(watchHistory = list.map { d -> d.toCinemaTitle() }) }
                }
            }
            launch {
                fsRepo.observeContinueWatching(user.uid).collect { list ->
                    _uiState.update { it.copy(continueWatching = list.map { d -> d.toCinemaTitle() }) }
                }
            }

            catalogListenerJob = launch {
                launch {
                    fsRepo.observeCatalogMovies(includeUnpublished = isAdmin).collect { docs ->
                        _uiState.update { it.copy(catalogMovies = docs) }
                    }
                }
                launch {
                    fsRepo.observeCategories(includeInactive = isAdmin).collect { docs ->
                        _uiState.update { it.copy(categories = docs) }
                    }
                }
                launch {
                    fsRepo.observeFeaturedSlots(includeInactive = isAdmin).collect { docs ->
                        _uiState.update { it.copy(featuredSlots = docs) }
                    }
                }
            }

            if (isAdmin) {
                refreshAdminUsers()
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingCompleted(true) }
    }

    fun signInWithGoogle(context: Context) {
        if (_uiState.value.authLoading) return
        _uiState.update { it.copy(authLoading = true) }
        viewModelScope.launch {
            when (val result = AuthHelper.signInWithGoogle(context, auth)) {
                is AuthResult.Success -> {
                    _events.tryEmit("Welcome to SECRET CINEMA, ${result.user.displayName ?: "Member"}.")
                }
                AuthResult.Cancelled -> Unit
                is AuthResult.Failure -> _events.tryEmit(result.message)
            }
            _uiState.update { it.copy(authLoading = false) }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            AuthHelper.signOut(context, auth)
            _events.tryEmit("Signed out. Browsing in Guest Mode.")
        }
    }

    fun loadHomeFeed(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (forceRefresh || _uiState.value.homeFeed !is UiLoadState.Success) {
                _uiState.update { it.copy(homeFeed = UiLoadState.Loading) }
            }
            runCatching { cinemaRepo.loadHomeFeed(forceRefresh) }
                .onSuccess { feed ->
                    (feed.featured + feed.trending + feed.popular + feed.latest + feed.topRated + feed.recommended + feed.popularSeries + feed.openCinema)
                        .forEach { titleCache[it.id] = it }
                    _uiState.update { it.copy(homeFeed = UiLoadState.Success(feed)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(homeFeed = UiLoadState.Error(err.message ?: "Unable to load cinema feed."))
                    }
                }
        }
    }

    fun selectMovieCategory(category: CinemaCategory) {
        _uiState.update {
            it.copy(moviesTab = CatalogTabState(selectedCategory = category, isLoading = true))
        }
        viewModelScope.launch {
            val res = cinemaRepo.loadMoviesByCategory(category, page = 1)
            res.items.forEach { titleCache[it.id] = it }
            _uiState.update {
                it.copy(
                    moviesTab = it.moviesTab.copy(
                        items = res.items,
                        page = res.page,
                        totalPages = res.totalPages,
                        isLoading = false,
                        tmdbConfigured = res.tmdbConfigured
                    )
                )
            }
        }
    }

    fun loadMoreMovies() {
        val tab = _uiState.value.moviesTab
        if (tab.isLoading || tab.isLoadingMore || tab.page >= tab.totalPages) return
        _uiState.update { it.copy(moviesTab = tab.copy(isLoadingMore = true)) }
        viewModelScope.launch {
            val nextPage = tab.page + 1
            val res = cinemaRepo.loadMoviesByCategory(tab.selectedCategory, nextPage)
            res.items.forEach { titleCache[it.id] = it }
            _uiState.update {
                it.copy(
                    moviesTab = it.moviesTab.copy(
                        items = (it.moviesTab.items + res.items).distinctBy { m -> m.id },
                        page = res.page,
                        totalPages = res.totalPages,
                        isLoadingMore = false
                    )
                )
            }
        }
    }

    fun selectSeriesCategory(category: CinemaCategory) {
        _uiState.update {
            it.copy(seriesTab = CatalogTabState(selectedCategory = category, isLoading = true))
        }
        viewModelScope.launch {
            val res = cinemaRepo.loadSeriesByCategory(category, page = 1)
            res.items.forEach { titleCache[it.id] = it }
            _uiState.update {
                it.copy(
                    seriesTab = it.seriesTab.copy(
                        items = res.items,
                        page = res.page,
                        totalPages = res.totalPages,
                        isLoading = false,
                        tmdbConfigured = res.tmdbConfigured
                    )
                )
            }
        }
    }

    fun loadMoreSeries() {
        val tab = _uiState.value.seriesTab
        if (tab.isLoading || tab.isLoadingMore || tab.page >= tab.totalPages) return
        _uiState.update { it.copy(seriesTab = tab.copy(isLoadingMore = true)) }
        viewModelScope.launch {
            val nextPage = tab.page + 1
            val res = cinemaRepo.loadSeriesByCategory(tab.selectedCategory, nextPage)
            res.items.forEach { titleCache[it.id] = it }
            _uiState.update {
                it.copy(
                    seriesTab = it.seriesTab.copy(
                        items = (it.seriesTab.items + res.items).distinctBy { m -> m.id },
                        page = res.page,
                        totalPages = res.totalPages,
                        isLoadingMore = false
                    )
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchState = it.searchState.copy(query = query)) }
        runSearch(query)
    }

    fun submitSearchQuery(query: String) {
        viewModelScope.launch { prefs.addSearchQuery(query) }
        updateSearchQuery(query)
    }

    fun updateSearchFilters(genre: String?, language: String?, sort: SearchSortOption) {
        _uiState.update {
            it.copy(
                searchState = it.searchState.copy(
                    selectedGenre = genre,
                    selectedLanguage = language,
                    sortOption = sort
                )
            )
        }
        runSearch(_uiState.value.searchState.query)
    }

    fun clearSearchHistory() {
        viewModelScope.launch { prefs.clearSearchHistory() }
    }

    private fun runSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val state = _uiState.value.searchState
            _uiState.update { it.copy(searchState = it.searchState.copy(isLoading = true)) }
            val catalogTitles = _uiState.value.catalogMovies.filter { it.published }.map { it.toCinemaTitle() }
            val results = cinemaRepo.search(
                query = query,
                genreName = state.selectedGenre,
                languageCode = state.selectedLanguage,
                sortOption = state.sortOption,
                catalogExtras = catalogTitles
            )
            results.forEach { titleCache[it.id] = it }
            _uiState.update {
                it.copy(
                    searchState = it.searchState.copy(
                        results = results,
                        isLoading = false,
                        hasSearched = query.isNotBlank() || state.selectedGenre != null || state.selectedLanguage != null
                    )
                )
            }
        }
    }

    fun loadTitleDetails(titleId: String, mediaType: MediaType) {
        val catalogExtras = _uiState.value.catalogMovies.map { it.toCinemaTitle() }
        val cached = titleCache[titleId] ?: catalogExtras.firstOrNull { it.id == titleId }
        if (cached != null && !titleId.startsWith("tmdb_")) {
            _uiState.update { it.copy(selectedTitle = UiLoadState.Success(cached)) }
            return
        }
        _uiState.update { it.copy(selectedTitle = UiLoadState.Loading) }
        viewModelScope.launch {
            val details = cinemaRepo.getTitleDetails(titleId, mediaType, catalogExtras)
            if (details != null) {
                titleCache[details.id] = details
                _uiState.update { it.copy(selectedTitle = UiLoadState.Success(details)) }
            } else if (cached != null) {
                _uiState.update { it.copy(selectedTitle = UiLoadState.Success(cached)) }
            } else {
                _uiState.update {
                    it.copy(selectedTitle = UiLoadState.Error("Unable to load title details."))
                }
            }
        }
    }

    fun findCachedTitle(titleId: String): CinemaTitle? {
        return titleCache[titleId]
            ?: _uiState.value.catalogMovies.map { it.toCinemaTitle() }.firstOrNull { it.id == titleId }
            ?: _uiState.value.continueWatching.firstOrNull { it.id == titleId }
            ?: _uiState.value.watchHistory.firstOrNull { it.id == titleId }
    }

    fun cacheTitle(title: CinemaTitle) {
        titleCache[title.id] = title
    }

    fun isInWatchlist(titleId: String): Boolean {
        val safe = titleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return _uiState.value.watchlist.any { it.id == titleId || it.safeDocId == safe }
    }

    fun isInFavorites(titleId: String): Boolean {
        val safe = titleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return _uiState.value.favorites.any { it.id == titleId || it.safeDocId == safe }
    }

    fun toggleWatchlist(title: CinemaTitle) {
        if (!_uiState.value.isSignedIn) {
            _events.tryEmit("Sign in with Google on the Profile tab to save your Watchlist.")
            return
        }
        val currentlySaved = isInWatchlist(title.id)
        viewModelScope.launch {
            fsRepo.toggleWatchlist(title, currentlySaved)
                .onSuccess { added ->
                    _events.tryEmit(if (added) "Added to Watchlist." else "Removed from Watchlist.")
                }
                .onFailure { err ->
                    _events.tryEmit(FirestoreErrorHandler.userMessage(err, "watchlist update"))
                }
        }
    }

    fun toggleFavorite(title: CinemaTitle) {
        if (!_uiState.value.isSignedIn) {
            _events.tryEmit("Sign in with Google on the Profile tab to save Favorites.")
            return
        }
        val currentlySaved = isInFavorites(title.id)
        viewModelScope.launch {
            fsRepo.toggleFavorite(title, currentlySaved)
                .onSuccess { added ->
                    _events.tryEmit(if (added) "Added to Favorites." else "Removed from Favorites.")
                }
                .onFailure { err ->
                    _events.tryEmit(FirestoreErrorHandler.userMessage(err, "favorites update"))
                }
        }
    }

    suspend fun getResumePositionMs(movieId: String): Long {
        val cloudPos = _uiState.value.continueWatching.firstOrNull { it.id == movieId }?.progressMs ?: 0L
        val (localPos, _) = prefs.getPlaybackPosition(movieId)
        return maxOf(cloudPos, localPos)
    }

    fun savePlaybackProgress(title: CinemaTitle, progressMs: Long, durationMs: Long, quality: String) {
        viewModelScope.launch {
            prefs.savePlaybackPosition(title.id, progressMs, durationMs)
            if (_uiState.value.isSignedIn) {
                fsRepo.recordWatchProgress(title, progressMs, durationMs, quality)
            }
        }
    }

    fun updatePreferredQuality(quality: String) {
        viewModelScope.launch {
            prefs.setPreferredQuality(quality)
            if (_uiState.value.isSignedIn) {
                val s = _uiState.value.settings
                fsRepo.updateUserSettings(s.preferredLanguage, quality, s.autoplayTrailers)
            }
        }
    }

    fun updatePreferredLanguage(lang: String) {
        viewModelScope.launch {
            prefs.setPreferredLanguage(lang)
            if (_uiState.value.isSignedIn) {
                val s = _uiState.value.settings
                fsRepo.updateUserSettings(lang, s.preferredQuality, s.autoplayTrailers)
            }
        }
    }

    fun updateSubtitlesEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setSubtitlesEnabled(enabled) }
    }

    fun updateAutoplayTrailers(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAutoplayTrailers(enabled)
            if (_uiState.value.isSignedIn) {
                val s = _uiState.value.settings
                fsRepo.updateUserSettings(s.preferredLanguage, s.preferredQuality, enabled)
            }
        }
    }

    // ---------- Admin Operations ----------

    fun saveAdminMovie(movie: CatalogMovieDoc, existingId: String?) {
        if (!_uiState.value.isAdmin) {
            _events.tryEmit("Administrator permission required.")
            return
        }
        viewModelScope.launch {
            fsRepo.saveCatalogMovie(movie, existingId)
                .onSuccess { _events.tryEmit(if (existingId.isNullOrBlank()) "Movie added to catalog." else "Movie updated.") }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "save movie")) }
        }
    }

    fun deleteAdminMovie(movieId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.deleteCatalogMovie(movieId)
                .onSuccess { _events.tryEmit("Movie removed from catalog.") }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "delete movie")) }
        }
    }

    fun saveAdminCategory(name: String, slug: String, order: Int, active: Boolean, existingId: String?) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.saveCategory(name, slug, order, active, existingId)
                .onSuccess { _events.tryEmit("Category saved.") }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "save category")) }
        }
    }

    fun deleteAdminCategory(categoryId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.deleteCategory(categoryId)
                .onSuccess { _events.tryEmit("Category deleted.") }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "delete category")) }
        }
    }

    fun saveAdminFeatured(movieId: String, title: String, subtitle: String, backdropUrl: String, order: Int, active: Boolean, existingId: String?) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.saveFeaturedSlot(movieId, title, subtitle, backdropUrl, order, active, existingId)
                .onSuccess { _events.tryEmit("Featured slot saved.") }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "save featured slot")) }
        }
    }

    fun deleteAdminFeatured(slotId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.deleteFeaturedSlot(slotId)
                .onSuccess { _events.tryEmit("Featured slot removed.") }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "delete featured slot")) }
        }
    }

    fun refreshAdminUsers() {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.listAllUsersForAdmin()
                .onSuccess { users -> _uiState.update { it.copy(adminUsers = users) } }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "load users")) }
        }
    }

    fun toggleUserAdminRole(target: UserProfileDoc, makeAdmin: Boolean) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            fsRepo.updateUserRole(target.userId.ifBlank { target.id }, target.email, makeAdmin)
                .onSuccess {
                    _events.tryEmit(if (makeAdmin) "Granted admin access." else "Revoked admin access.")
                    refreshAdminUsers()
                }
                .onFailure { _events.tryEmit(FirestoreErrorHandler.userMessage(it, "update role")) }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
