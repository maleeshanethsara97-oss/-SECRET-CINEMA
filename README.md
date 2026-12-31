# SECRET CINEMA

**ENTER THE WORLD OF CINEMA**

A luxury black-and-gold native Android movie discovery and legal streaming application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 ExoPlayer**, **Retrofit/Moshi**, **TMDB API v3**, and **Firebase (Firestore + Auth via Jetpack Credential Manager)**.

> **Platform Note:** In this environment, Android apps are built natively in **Kotlin + Jetpack Compose + Gradle (Kotlin DSL)** rather than React + Capacitor. This delivers native Media3 ExoPlayer HLS/DASH/MP4 streaming, fluid animations, edge-to-edge system bars, and support for Android 7.0 (API 24) and newer.

## Brand Identity
- **App Name:** SECRET CINEMA
- **Package / Application ID:** `com.secretcinema.app`
- **Palette:** Obsidian Black (`#080808`), Charcoal Surface (`#141414`), Primary Gold (`#D4AF37`), Bright Gold (`#F5D77A`), Pure White (`#FFFFFF`), Muted Silver (`#A0A0A0`)
- **Typography:** Custom bundled Google Fonts — `Cinzel`, `Playfair Display`, and `Inter`

## Key Features
1. **Splash & Luxury Onboarding:** Animated velvet-curtain splash screen with custom gold aperture emblem and 3-slide onboarding persisted via DataStore.
2. **Home Screen:** Featured hero carousel, Continue Watching, My Watchlist quick row, Free Legal Streaming Vault (verified Creative Commons films), Trending, Popular, Latest, Top Rated, Recommended, Popular TV Series, and TMDB attribution footer.
3. **Movies & Series Discovery:** All requested categories & languages (`Action`, `Adventure`, `Horror`, `Comedy`, `Romance`, `Thriller`, `Sci-Fi`, `Fantasy`, `Documentary`, `Anime Movies`, `Sinhala`, `English`, `Korean`, `Indian`, `Japanese`, `Chinese`), sorting, adaptive grid, and pagination.
4. **Search System:** Title & Actor search modes, genre & language filters, live suggestions, and persistent search history.
5. **Movie & Series Details:** Full-screen cinematic backdrop, overlapping poster, cast & crew, official trailers, official viewing provider links, Watchlist & Favorite toggles, similar titles, and honest `"Currently unavailable for streaming."` state when no legal source exists.
6. **Legal Full-Screen Video Player (Media3 ExoPlayer):** Play/Pause, -10s/+10s seek, interactive gold scrubber, subtitle toggle (WebVTT/SRT), video quality selector (`Auto`, `1080p`, `720p`, `480p`), portrait/landscape fullscreen toggle, resume playback, buffering indicator, and network error retry.
7. **User Accounts & Guest Mode:** Browse immediately in Guest Mode; sign in with Google via Jetpack `CredentialManager` to sync Watchlist, Favorites, Watch History, Continue Watching, and playback preferences in Firestore.
8. **Protected Admin Dashboard:** Server-side RBAC-protected console (`firestore.rules`) for administrators to add/edit/remove authorized movies, manage categories, curate featured carousel slots, and view registered users.

## TMDB Attribution & Legal Streaming Notice
> *"This product uses the TMDB API but is not endorsed or certified by TMDB."*

- Configure `TMDB_API_KEY` securely in the **AI Studio Secrets panel** (do not commit `.env` or use `local.properties`).
- Metadata access does not provide streaming rights. Built-in streamable titles are verified **Creative Commons** films (*Tears of Steel*, *Sintel*, *Elephants Dream*, *Big Buck Bunny* — Blender Foundation).

## Build Instructions
- **Debug APK:** `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK:** Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` (or use Android Studio **Build → Generate Signed Bundle / APK**) and run `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/app-release.apk`
- **Firestore Rules Test:** `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`

## TV episode-by-episode sources

For a catalog TV title, set Media type to `tv` in Admin and enter one episode per line:

`season|episode|title|video_https_url|sinhala_subtitle_https_url|english_subtitle_https_url`

Configured episodes become playable from the title's Seasons & Episodes section. Only add video/subtitle URLs you own or are licensed to distribute. See `SECRET_CINEMA_UPGRADE.md` for examples and deployment steps.

## Automated Android build

A GitHub Actions workflow is included at `.github/workflows/android-build.yml`. Run it from the Actions tab to build and download a debug APK artifact. A release APK requires your own private signing keystore and credentials.

## Dual video playback providers

- Add YouTube watch/share links to use the official embedded YouTube player in the Android app.
- Add a direct Internet Archive MP4 URL (`https://archive.org/download/<item-id>/<file>.mp4`) to use Media3 playback.
- Direct MP4 and HLS links are also supported.
- For Internet Archive/direct streams, provide episode-level Sinhala and English `.srt` or `.vtt` URLs in Admin.
- For YouTube, upload caption tracks to YouTube; users choose captions in YouTube's own CC menu. External subtitle URLs are not overlaid on YouTube's player.

The YouTube embed uses the Firebase Hosting origin configured for this project. Enable and deploy Firebase Hosting (`firebase deploy --only hosting`) before relying on YouTube playback. See `SECRET_CINEMA_UPGRADE.md` for details.
