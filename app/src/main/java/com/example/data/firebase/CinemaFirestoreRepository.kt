package com.example.data.firebase

import android.util.Log
import com.example.data.model.CatalogMovieDoc
import com.example.data.model.CategoryDoc
import com.example.data.model.CinemaTitle
import com.example.data.model.FeaturedSlotDoc
import com.example.data.model.SavedTitleDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.WatchEntryDoc
import com.example.util.UrlValidator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await

class CinemaFirestoreRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    companion object {
        private const val TAG = "SecretCinemaRepo"
        const val BOOTSTRAP_ADMIN_EMAIL = "wishvajithdulan19@gmail.com"
    }

    private fun currentUid(): String? = auth.currentUser?.uid

    suspend fun checkIsAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        val email = user.email.orEmpty()
        if (email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return runCatching {
            val doc = firestore.collection("admins").document(user.uid).get().await()
            doc.exists()
        }.getOrDefault(false)
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfileDoc> {
        return runCatching {
            val uid = user.uid
            val docRef = firestore.collection("users").document(uid)
            val snap = docRef.get().await()
            val isAdmin = checkIsAdmin(user)
            val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Cinema Member")
                .trim().take(80).ifBlank { "Cinema Member" }
            val safeEmail = user.email.orEmpty().trim().take(180)
            val safePhoto = UrlValidator.sanitizeHttpsOrEmpty(user.photoUrl?.toString())

            if (!snap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "role" to if (isAdmin) "admin" else "user",
                    "preferredLanguage" to "en",
                    "preferredQuality" to "auto",
                    "autoplayTrailers" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                docRef.get().await().toObject(UserProfileDoc::class.java)
                    ?: UserProfileDoc(
                        id = uid,
                        userId = uid,
                        displayName = safeName,
                        email = safeEmail,
                        photoUrl = safePhoto,
                        role = if (isAdmin) "admin" else "user"
                    )
            } else {
                val update = hashMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(update).await()
                docRef.get().await().toObject(UserProfileDoc::class.java)
                    ?: UserProfileDoc(id = uid, userId = uid, displayName = safeName)
            }
        }
    }

    suspend fun updateUserSettings(
        preferredLanguage: String,
        preferredQuality: String,
        autoplayTrailers: Boolean
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeQuality = preferredQuality.lowercase().takeIf { it in listOf("auto", "1080p", "720p", "480p") } ?: "auto"
        return runCatching {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to preferredLanguage.take(10),
                    "preferredQuality" to safeQuality,
                    "autoplayTrailers" to autoplayTrailers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    fun observeWatchlist(uid: String): Flow<List<SavedTitleDoc>> = observeSavedSubcollection(uid, "watchlist")
    fun observeFavorites(uid: String): Flow<List<SavedTitleDoc>> = observeSavedSubcollection(uid, "favorites")

    private fun observeSavedSubcollection(uid: String, subcollection: String): Flow<List<SavedTitleDoc>> {
        if (uid.isBlank() || currentUid() != uid) return emptyFlow()
        return callbackFlow {
            val registration = firestore.collection("users")
                .document(uid)
                .collection(subcollection)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Listener error on $subcollection", error)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val items = snapshot?.documents?.mapNotNull {
                        it.toObject(SavedTitleDoc::class.java)
                    }.orEmpty()
                    trySend(items)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun toggleWatchlist(title: CinemaTitle, currentlySaved: Boolean): Result<Boolean> =
        toggleSavedTitle("watchlist", title, currentlySaved)

    suspend fun toggleFavorite(title: CinemaTitle, currentlySaved: Boolean): Result<Boolean> =
        toggleSavedTitle("favorites", title, currentlySaved)

    private suspend fun toggleSavedTitle(
        subcollection: String,
        title: CinemaTitle,
        currentlySaved: Boolean
    ): Result<Boolean> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Sign in required"))
        val docId = UrlValidator.sanitizeDocId(title.safeDocId)
        val ref = firestore.collection("users").document(uid).collection(subcollection).document(docId)
        return runCatching {
            if (currentlySaved) {
                ref.delete().await()
                false
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "movieId" to docId,
                    "mediaType" to title.mediaType.wireValue,
                    "title" to title.title.take(200).ifBlank { "Untitled" },
                    "posterUrl" to UrlValidator.sanitizeHttpsOrEmpty(title.posterUrl),
                    "backdropUrl" to UrlValidator.sanitizeHttpsOrEmpty(title.backdropUrl),
                    "releaseYear" to title.releaseYear.take(10),
                    "rating" to title.rating.coerceIn(0.0, 10.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                true
            }
        }
    }

    fun observeHistory(uid: String): Flow<List<WatchEntryDoc>> = observeWatchSubcollection(uid, "history")
    fun observeContinueWatching(uid: String): Flow<List<WatchEntryDoc>> = observeWatchSubcollection(uid, "continueWatching")

    private fun observeWatchSubcollection(uid: String, subcollection: String): Flow<List<WatchEntryDoc>> {
        if (uid.isBlank() || currentUid() != uid) return emptyFlow()
        return callbackFlow {
            val registration = firestore.collection("users")
                .document(uid)
                .collection(subcollection)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Listener error on $subcollection", error)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val items = snapshot?.documents?.mapNotNull {
                        it.toObject(WatchEntryDoc::class.java)
                    }.orEmpty()
                    trySend(items)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun recordWatchProgress(
        title: CinemaTitle,
        progressMs: Long,
        durationMs: Long,
        quality: String
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val docId = UrlValidator.sanitizeDocId(title.safeDocId)
        val safeProgress = progressMs.coerceAtLeast(0L)
        val safeDuration = durationMs.coerceAtLeast(0L)
        return runCatching {
            upsertWatchDoc(uid, "history", docId, title, safeProgress, safeDuration, quality)
            val cwRef = firestore.collection("users").document(uid)
                .collection("continueWatching").document(docId)
            val completed = safeDuration > 0L && safeProgress >= (safeDuration * 0.95).toLong()
            if (completed) {
                cwRef.delete().await()
            } else if (safeProgress > 1_000L || safeDuration == 0L) {
                upsertWatchDoc(uid, "continueWatching", docId, title, safeProgress, safeDuration, quality)
            }
            Unit
        }
    }

    private suspend fun upsertWatchDoc(
        uid: String,
        subcollection: String,
        docId: String,
        title: CinemaTitle,
        progressMs: Long,
        durationMs: Long,
        quality: String
    ) {
        val ref = firestore.collection("users").document(uid).collection(subcollection).document(docId)
        val existing = ref.get().await()
        val videoUrl = UrlValidator.sanitizeHttpsOrEmpty(title.streamSource.videoUrl)
        val subtitleUrl = UrlValidator.sanitizeHttpsOrEmpty(title.streamSource.subtitleUrl)
        if (!existing.exists()) {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "movieId" to docId,
                "mediaType" to title.mediaType.wireValue,
                "title" to title.title.take(200).ifBlank { "Untitled" },
                "posterUrl" to UrlValidator.sanitizeHttpsOrEmpty(title.posterUrl),
                "backdropUrl" to UrlValidator.sanitizeHttpsOrEmpty(title.backdropUrl),
                "releaseYear" to title.releaseYear.take(10),
                "rating" to title.rating.coerceIn(0.0, 10.0),
                "videoUrl" to videoUrl,
                "subtitleUrl" to subtitleUrl,
                "licenseType" to title.streamSource.licenseType.label.take(60),
                "quality" to quality.take(20),
                "progressMs" to progressMs,
                "durationMs" to durationMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "title" to title.title.take(200).ifBlank { "Untitled" },
                "posterUrl" to UrlValidator.sanitizeHttpsOrEmpty(title.posterUrl),
                "backdropUrl" to UrlValidator.sanitizeHttpsOrEmpty(title.backdropUrl),
                "releaseYear" to title.releaseYear.take(10),
                "rating" to title.rating.coerceIn(0.0, 10.0),
                "videoUrl" to videoUrl,
                "subtitleUrl" to subtitleUrl,
                "licenseType" to title.streamSource.licenseType.label.take(60),
                "quality" to quality.take(20),
                "progressMs" to progressMs,
                "durationMs" to durationMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
        }
    }

    // ---------- Shared Licensed Catalog ----------

    fun observeCatalogMovies(includeUnpublished: Boolean): Flow<List<CatalogMovieDoc>> {
        if (auth.currentUser == null) return emptyFlow()
        return callbackFlow {
            val baseRef = firestore.collection("catalogMovies")
            val query = if (includeUnpublished) {
                baseRef.orderBy("updatedAt", Query.Direction.DESCENDING).limit(100)
            } else {
                baseRef.whereEqualTo("published", true).limit(100)
            }
            val registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Catalog listener error", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull {
                    it.toObject(CatalogMovieDoc::class.java)
                }.orEmpty()
                trySend(list)
            }
            awaitClose { registration.remove() }
        }
    }

    fun observeCategories(includeInactive: Boolean): Flow<List<CategoryDoc>> {
        if (auth.currentUser == null) return emptyFlow()
        return callbackFlow {
            val baseRef = firestore.collection("categories")
            val query = if (includeInactive) {
                baseRef.limit(100)
            } else {
                baseRef.whereEqualTo("active", true).limit(100)
            }
            val registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Categories listener error", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull {
                    it.toObject(CategoryDoc::class.java)
                }?.sortedBy { it.displayOrder }.orEmpty()
                trySend(list)
            }
            awaitClose { registration.remove() }
        }
    }

    fun observeFeaturedSlots(includeInactive: Boolean): Flow<List<FeaturedSlotDoc>> {
        if (auth.currentUser == null) return emptyFlow()
        return callbackFlow {
            val baseRef = firestore.collection("featured")
            val query = if (includeInactive) {
                baseRef.limit(50)
            } else {
                baseRef.whereEqualTo("active", true).limit(50)
            }
            val registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Featured listener error", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull {
                    it.toObject(FeaturedSlotDoc::class.java)
                }?.sortedBy { it.displayOrder }.orEmpty()
                trySend(list)
            }
            awaitClose { registration.remove() }
        }
    }

    // ---------- Admin CRUD ----------

    suspend fun saveCatalogMovie(movie: CatalogMovieDoc, existingId: String?): Result<String> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Admin sign-in required"))
        return runCatching {
            val docId = existingId?.takeIf { it.isNotBlank() }?.let { UrlValidator.sanitizeDocId(it) }
                ?: firestore.collection("catalogMovies").document().id
            val ref = firestore.collection("catalogMovies").document(docId)
            val safeLicense = movie.licenseType.takeIf {
                it in listOf("Public Domain", "Creative Commons", "Authorized Upload", "Official Provider Link")
            } ?: "Public Domain"
            val common = hashMapOf<String, Any>(
                "title" to movie.title.trim().take(200),
                "overview" to movie.overview.trim().take(4000),
                "mediaType" to if (movie.mediaType == "tv") "tv" else "movie",
                "posterUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.posterUrl),
                "backdropUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.backdropUrl),
                "releaseYear" to movie.releaseYear.trim().take(10),
                "runtimeMinutes" to movie.runtimeMinutes.coerceIn(0, 1200),
                "rating" to movie.rating.coerceIn(0.0, 10.0),
                "language" to movie.language.trim().take(16).ifBlank { "en" },
                "genres" to movie.genres.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(10),
                "castNames" to movie.castNames.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(20),
                "videoUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.videoUrl),
                "subtitleUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.subtitleUrl),
                "subtitleSinhalaUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.subtitleSinhalaUrl),
                "subtitleEnglishUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.subtitleEnglishUrl),
                "episodeSourcesText" to movie.episodeSourcesText.trim().take(100000),
                "trailerUrl" to UrlValidator.sanitizeHttpsOrEmpty(movie.trailerUrl),
                "officialLink" to UrlValidator.sanitizeHttpsOrEmpty(movie.officialLink),
                "licenseType" to safeLicense,
                "qualityOptions" to movie.qualityOptions.map { it.trim().take(20) }.filter { it.isNotEmpty() }.take(6),
                "featured" to movie.featured,
                "published" to movie.published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                common["createdBy"] = uid
                common["createdAt"] = FieldValue.serverTimestamp()
                ref.set(common).await()
            } else {
                ref.update(common).await()
            }
            docId
        }
    }

    suspend fun deleteCatalogMovie(movieId: String): Result<Unit> = runCatching {
        val docId = UrlValidator.sanitizeDocId(movieId)
        firestore.collection("catalogMovies").document(docId).delete().await()
        Unit
    }

    suspend fun saveCategory(name: String, slugInput: String, order: Int, active: Boolean, existingId: String?): Result<Unit> =
        runCatching {
            val slug = UrlValidator.sanitizeSlug(slugInput.ifBlank { name })
            val docId = existingId?.takeIf { it.isNotBlank() }?.let { UrlValidator.sanitizeDocId(it) }
                ?: UrlValidator.sanitizeDocId(slug)
            val ref = firestore.collection("categories").document(docId)
            val map = hashMapOf<String, Any>(
                "name" to name.trim().take(60),
                "slug" to slug,
                "displayOrder" to order.coerceIn(0, 1000),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                map["createdAt"] = FieldValue.serverTimestamp()
                ref.set(map).await()
            } else {
                ref.update(map).await()
            }
            Unit
        }

    suspend fun deleteCategory(categoryId: String): Result<Unit> = runCatching {
        firestore.collection("categories").document(UrlValidator.sanitizeDocId(categoryId)).delete().await()
        Unit
    }

    suspend fun saveFeaturedSlot(
        movieId: String,
        title: String,
        subtitle: String,
        backdropUrl: String,
        order: Int,
        active: Boolean,
        existingId: String?
    ): Result<Unit> = runCatching {
        val docId = existingId?.takeIf { it.isNotBlank() }?.let { UrlValidator.sanitizeDocId(it) }
            ?: firestore.collection("featured").document().id
        val ref = firestore.collection("featured").document(docId)
        val map = hashMapOf<String, Any>(
            "movieId" to UrlValidator.sanitizeDocId(movieId),
            "title" to title.trim().take(160),
            "subtitle" to subtitle.trim().take(400),
            "backdropUrl" to UrlValidator.sanitizeHttpsOrEmpty(backdropUrl),
            "displayOrder" to order.coerceIn(0, 100),
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            map["createdAt"] = FieldValue.serverTimestamp()
            ref.set(map).await()
        } else {
            ref.update(map).await()
        }
        Unit
    }

    suspend fun deleteFeaturedSlot(slotId: String): Result<Unit> = runCatching {
        firestore.collection("featured").document(UrlValidator.sanitizeDocId(slotId)).delete().await()
        Unit
    }

    suspend fun listAllUsersForAdmin(): Result<List<UserProfileDoc>> = runCatching {
        firestore.collection("users").limit(100).get().await()
            .documents.mapNotNull { it.toObject(UserProfileDoc::class.java) }
    }

    suspend fun updateUserRole(targetUserId: String, targetEmail: String, makeAdmin: Boolean): Result<Unit> =
        runCatching {
            val safeUid = UrlValidator.sanitizeDocId(targetUserId)
            val role = if (makeAdmin) "admin" else "user"
            firestore.collection("users").document(safeUid).update(
                mapOf(
                    "role" to role,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val adminRef = firestore.collection("admins").document(safeUid)
            if (makeAdmin && targetEmail.isNotBlank()) {
                adminRef.set(
                    mapOf(
                        "email" to targetEmail.trim().take(180),
                        "grantedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (!makeAdmin) {
                adminRef.delete().await()
            }
            Unit
        }
}
