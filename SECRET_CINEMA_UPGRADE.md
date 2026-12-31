# SECRET CINEMA – Movies, K-Dramas & C-Dramas upgrade

## Added in this project update

- TMDB TV season endpoint integration (`tv/{id}/season/{season_number}`).
- TV detail loading now fetches every season exposed by TMDB and each season's episode list.
- Series detail pages display season headings and episode metadata (episode number, title, synopsis, air date and runtime).
- Added a dedicated C-Dramas catalog filter alongside K-Dramas.
- Admin movie editor now accepts separate Sinhala and English subtitle URLs (SRT or WebVTT over HTTPS), while retaining the legacy subtitle field.
- Media3 player loads both configured subtitle tracks and labels them Sinhala / English.
- Watch-provider selection prefers Sri Lanka (LK), then US, then the first available provider region.
- Existing admin-managed authorized video URLs and official provider links remain supported.

## Configure TMDB

1. Create a TMDB API key: https://developer.themoviedb.org/docs/getting-started
2. Copy `.env.example` to `.env` in the project root.
3. Set `TMDB_API_KEY=YOUR_TMDB_API_KEY` in `.env`.
4. Do not commit `.env` or publish your API key.

TMDB provides discovery metadata and episode listings. It does not provide the actual movie or episode video files. A title/episode is playable only when an authorized video URL has been added by an administrator or an official provider link is available. Provider links may open the provider's own app/site rather than play inside SECRET CINEMA.

## Add authorized video and subtitles

Open the app's Admin area and create/edit a catalog item. Add an HTTPS video URL that you own or are licensed to distribute. Add Sinhala and/or English subtitle HTTPS URLs ending in `.srt` or `.vtt`. Use only media and subtitle files for which you have distribution rights.

Note: The current admin catalog editor stores a video source per catalog title. TMDB season/episode metadata is displayed automatically; episode-specific video-source administration is a follow-up schema/UI task and is not silently inferred from a series-level URL.

## Build

```bash
cp .env.example .env
# Edit .env and insert your TMDB API key
chmod +x gradlew
./gradlew clean :app:assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## Validation note

The project could not be compiled in the current build environment because the Gradle wrapper distribution could not be downloaded (network DNS access to `services.gradle.org` was unavailable). Run the build command above in Android Studio or a machine with Gradle distribution access before publishing.

## Episode-by-episode catalog setup

The Admin Dashboard supports a TV catalog item's episode source list. Set **Media type** to `tv`, then enter one episode per line using this exact format:

```text
season|episode|title|video_https_url|sinhala_subtitle_https_url|english_subtitle_https_url
```

Example (replace all URLs with media you own or are licensed to distribute):

```text
1|1|Episode 1|https://media.example.org/s1e1.m3u8|https://media.example.org/s1e1-si.vtt|https://media.example.org/s1e1-en.vtt
1|2|Episode 2|https://media.example.org/s1e2.m3u8|https://media.example.org/s1e2-si.vtt|https://media.example.org/s1e2-en.vtt
2|1|Season 2 Episode 1|https://media.example.org/s2e1.m3u8||https://media.example.org/s2e1-en.vtt
```

Only valid HTTPS video URLs are included in the playable episode list. On the series details screen, configured episodes show **Play episode** and open the built-in Media3 player with the corresponding subtitle tracks. Unconfigured TMDB episodes remain metadata-only.

## GitHub Actions build

A workflow is included at `.github/workflows/android-build.yml`. Push the project to a private or public GitHub repository, optionally add a repository secret named `TMDB_API_KEY`, then run **Actions → SECRET CINEMA Android Build → Run workflow**. The debug APK is published as a workflow artifact. A production release still needs a private signing keystore and securely configured signing credentials.

## Deployment checklist (hosting / backend setup)

- Confirm you control the Firebase project referenced by `app/google-services.json`.
- Enable Firebase Authentication and the Google provider; configure the Android SHA-1/SHA-256 fingerprints for the signing certificate used to distribute the app.
- Create/confirm the Firestore database and deploy the updated `firestore.rules` rules.
- Confirm the admin identity in the rules is yours; change the bootstrap admin email before public launch if it is not.
- Add the TMDB API key to the build environment / AI Studio Secrets. Do not commit a real key.
- Host authorized video and subtitle files on a provider that supports HTTPS byte-range/HLS delivery and configure the resulting URLs in the Admin Dashboard. Do not upload copyrighted movies without distribution rights.
- Test Google sign-in, catalog reads/writes, playback, subtitles, and network failures on a real Android device before public release.

Firebase Hosting is not a video CDN and does not host an Android APK as an installed app. The app uses Firebase Auth/Firestore for account/catalog data; actual video delivery must be hosted separately by a rights-cleared media host or official provider.

## Build validation status

The source update has been packaged, but compilation has not been verified in this execution environment: the Gradle wrapper could not download Gradle 9.3.1 because `services.gradle.org` DNS/network access was unavailable. Use the included GitHub Actions workflow or Android Studio to perform the first real build and address any build-time issues it reports.

## Dual video provider integration (YouTube + Internet Archive)

The Android player now routes source URLs by provider:

- YouTube watch, `youtu.be`, `/embed/`, and `/shorts/` links are opened in the official YouTube iframe player inside Android WebView. The app does not extract YouTube media URLs or send them to ExoPlayer.
- Internet Archive links must be canonical direct file URLs such as `https://archive.org/download/<identifier>/<filename>.mp4` (or a supported HLS file). These are played with Media3 ExoPlayer.
- Direct HTTPS MP4/HLS sources also use Media3 ExoPlayer.
- Sinhala and English external `.srt` / `.vtt` subtitle URLs are attached as Media3 subtitle tracks for Internet Archive and direct MP4/HLS streams.
- YouTube captions are controlled by YouTube. Add Sinhala/English caption tracks to the YouTube video itself; external subtitle URLs are not drawn over the YouTube player.

### Firebase Hosting origin required for YouTube embeds

The YouTube WebView uses `https://gen-lang-client-0235902362.web.app` as its base origin and iframe `origin`. This is the Firebase Hosting default domain for the Firebase project in `app/google-services.json`. Enable Firebase Hosting for that project and deploy the included `hosting/public` site before expecting YouTube embeds to work. YouTube's embedded-player requirements include a valid HTTP Referer / client identification; an undeployed or unavailable Hosting domain can cause error 153.

Deploy after installing Firebase CLI and signing in:

```bash
npm install -g firebase-tools
firebase login
firebase use gen-lang-client-0235902362
firebase deploy --only hosting
```

If Firebase assigns a different Hosting domain, update `hostingOrigin` in `PlayerScreen.kt` to that verified HTTPS domain, then rebuild the APK.

### Admin episode source format

One episode per line:

```text
season|episode|title|video-url|sinhala-subtitle-url|english-subtitle-url
```

Examples:

```text
1|1|Episode 1|https://archive.org/download/example-item/episode01.mp4|https://captions.example/ep01-si.vtt|https://captions.example/ep01-en.vtt
1|2|Episode 2|https://youtu.be/abcdefghijk
```

Use a public-domain, Creative Commons, or otherwise authorized source only. Internet Archive hosting is not a guarantee that a given item is licensed for redistribution; check the item's rights and terms before using it. YouTube Unlisted is not private and is not a substitute for a streaming license.
