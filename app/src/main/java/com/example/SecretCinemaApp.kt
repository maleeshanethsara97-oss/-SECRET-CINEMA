package com.example

import android.app.Application
import com.example.data.firebase.CinemaFirestoreRepository
import com.example.data.local.PreferencesManager
import com.example.data.remote.TmdbApiService
import com.example.data.repository.CinemaRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.moshi.Moshi
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val preferencesManager: PreferencesManager = PreferencesManager(application)

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    val firestore: FirebaseFirestore by lazy {
        val dbId = application.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    val firestoreRepository: CinemaFirestoreRepository by lazy {
        CinemaFirestoreRepository(firestore, auth)
    }

    private val tmdbApi: TmdbApiService by lazy {
        val cacheDir = File(application.cacheDir, "tmdb_http_cache")
        val cache = Cache(cacheDir, 15L * 1024L * 1024L)

        val apiKeyInterceptor = Interceptor { chain ->
            val original = chain.request()
            val key = BuildConfig.TMDB_API_KEY.trim()
            val url = original.url.newBuilder()
                .addQueryParameter("api_key", key)
                .build()
            val req = original.newBuilder().url(url).build()
            chain.proceed(req)
        }

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(apiKeyInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder().build()

        Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TmdbApiService::class.java)
    }

    val cinemaRepository: CinemaRepository by lazy {
        CinemaRepository(tmdbApi)
    }
}

class SecretCinemaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        container = AppContainer(this)
    }
}
