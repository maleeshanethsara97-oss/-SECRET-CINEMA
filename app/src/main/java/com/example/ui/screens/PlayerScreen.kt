package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.CinemaTitle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import com.example.util.UrlValidator
import com.example.util.VideoSourceResolver
import com.example.util.VideoSourceType
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    title: CinemaTitle?,
    initialQuality: String,
    initialSubtitlesEnabled: Boolean,
    loadResumePositionMs: suspend (String) -> Long,
    onSaveProgress: (CinemaTitle, Long, Long, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    if (title == null || !title.hasLegalStream || !UrlValidator.isValidHttpsUrl(title.streamSource.videoUrl) ||
        VideoSourceResolver.type(title.streamSource.videoUrl) == VideoSourceType.UNSUPPORTED) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CinemaObsidian)
        ) {
            EmptyStateView(
                title = stringResource(R.string.unavailable_streaming),
                message = "No authorized HTTPS video stream is attached to this title.",
                actionLabel = "Go Back",
                onAction = onBack,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        return
    }

    // YouTube must be played through its official embedded player. Do not extract or pass
    // YouTube media URLs to ExoPlayer. External subtitle URLs are supported on direct/Archive
    // media; YouTube captions are controlled by the YouTube player itself.
    if (VideoSourceResolver.type(title.streamSource.videoUrl) == VideoSourceType.YOUTUBE_EMBED) {
        YouTubeEmbeddedPlayer(
            title = title,
            subtitlesEnabled = initialSubtitlesEnabled,
            onBack = onBack
        )
        return
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var selectedQuality by remember { mutableStateOf(initialQuality.ifBlank { "auto" }) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var subtitlesEnabled by remember { mutableStateOf(initialSubtitlesEnabled) }
    var selectedSubtitleLanguage by remember { mutableStateOf("si") }
    var showSubtitleMenu by remember { mutableStateOf(false) }

    val exoPlayer = remember(title.streamSource.videoUrl) {
        val builder = MediaItem.Builder().setUri(Uri.parse(title.streamSource.videoUrl))
        val subtitleConfigs = listOf(
            title.streamSource.subtitleSinhalaUrl to "si",
            title.streamSource.subtitleEnglishUrl to "en",
            title.streamSource.subtitleUrl to "en"
        ).distinctBy { it.first }.filter { UrlValidator.isValidHttpsUrl(it.first) }.mapIndexed { index, (url, language) ->
            val mime = if (url.substringBefore('?').endsWith(".srt", ignoreCase = true)) {
                MimeTypes.APPLICATION_SUBRIP
            } else {
                MimeTypes.TEXT_VTT
            }
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
                .setMimeType(mime)
                .setLanguage(language)
                .setLabel(if (language == "si") "Sinhala" else "English")
                .setSelectionFlags(if (index == 0) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }
        if (subtitleConfigs.isNotEmpty()) builder.setSubtitleConfigurations(subtitleConfigs)
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(builder.build())
            playWhenReady = true
            prepare()
        }
    }

    // Resume playback position
    LaunchedEffect(exoPlayer, title.id) {
        val resumeMs = loadResumePositionMs(title.id)
        if (resumeMs > 2_000L) {
            exoPlayer.seekTo(resumeMs)
        }
    }

    // Apply quality cap & subtitle preference
    LaunchedEffect(selectedQuality, subtitlesEnabled, selectedSubtitleLanguage) {
        val maxHeight = when (selectedQuality.lowercase()) {
            "1080p" -> 1080
            "720p" -> 720
            "480p" -> 480
            else -> Int.MAX_VALUE
        }
        val params = exoPlayer.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, maxHeight)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .setPreferredTextLanguage(selectedSubtitleLanguage)
            .build()
        exoPlayer.trackSelectionParameters = params
    }

    // Keep screen on + immersive fullscreen toggle
    DisposableEffect(activity, isFullscreen) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Player listener & cleanup
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    errorMessage = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = "Playback failed (${error.errorCodeName}). Check your connection and try again."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            onSaveProgress(title, pos, dur, selectedQuality)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let {
                WindowCompat.getInsetsController(it, it.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Poll playback position & persist periodically
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            if (!isSeeking) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }
            tick++
            if (tick % 10 == 0 && durationMs > 0L && positionMs > 1_000L) {
                onSaveProgress(title, positionMs, durationMs, selectedQuality)
            }
            delay(500)
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying && errorMessage == null) {
            delay(4500)
            controlsVisible = false
        }
    }

    val qualityOptions = title.streamSource.qualityOptions.ifEmpty {
        listOf("Auto", "1080p", "720p", "480p")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
            .testTag("player_root")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = CinemaGold,
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.Center)
            )
        }

        errorMessage?.let { msg ->
            Surface(
                color = CinemaObsidian.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Stream Error",
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaBrightGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaSecondaryText
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = stringResource(R.string.retry),
                        onClick = {
                            errorMessage = null
                            isBuffering = true
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                        modifier = Modifier.testTag("player_retry_button")
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible || errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = CinemaBrightGold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = title.streamSource.licenseType.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaGold
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showSubtitleMenu = true },
                            modifier = Modifier.testTag("player_subtitles_button")
                        ) {
                            Icon(
                                imageVector = if (subtitlesEnabled) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionOff,
                                contentDescription = stringResource(R.string.cd_subtitles),
                                tint = if (subtitlesEnabled) CinemaBrightGold else CinemaSecondaryText
                            )
                        }
                        DropdownMenu(
                            expanded = showSubtitleMenu,
                            onDismissRequest = { showSubtitleMenu = false },
                            containerColor = CinemaCharcoal
                        ) {
                            listOf("si" to "Sinhala", "en" to "English").forEach { (language, label) ->
                                DropdownMenuItem(
                                    text = { Text(if (subtitlesEnabled && selectedSubtitleLanguage == language) "$label ✓" else label, color = CinemaWhite) },
                                    onClick = {
                                        selectedSubtitleLanguage = language
                                        subtitlesEnabled = true
                                        showSubtitleMenu = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Off", color = CinemaWhite) },
                                onClick = {
                                    subtitlesEnabled = false
                                    showSubtitleMenu = false
                                }
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showQualityMenu = true },
                            modifier = Modifier.testTag("player_quality_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HighQuality,
                                contentDescription = stringResource(R.string.cd_quality),
                                tint = CinemaBrightGold
                            )
                        }
                        DropdownMenu(
                            expanded = showQualityMenu,
                            onDismissRequest = { showQualityMenu = false },
                            containerColor = CinemaCharcoal
                        ) {
                            qualityOptions.forEach { q ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (selectedQuality.equals(q, ignoreCase = true)) "$q ✓" else q,
                                            color = if (selectedQuality.equals(q, ignoreCase = true)) CinemaBrightGold else CinemaWhite
                                        )
                                    },
                                    onClick = {
                                        selectedQuality = q.lowercase()
                                        showQualityMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            positionMs = target
                        },
                        modifier = Modifier.testTag("player_rewind_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = CinemaWhite,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Surface(
                        color = CinemaGold,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("player_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                                tint = CinemaObsidian,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition + 10_000L)
                                .coerceAtMost(durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE)
                            exoPlayer.seekTo(target)
                            positionMs = target
                        },
                        modifier = Modifier.testTag("player_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = CinemaWhite,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                // Bottom seekbar & fullscreen
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Slider(
                        value = if (durationMs > 0L) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                        onValueChange = {
                            isSeeking = true
                            positionMs = it.toLong()
                        },
                        onValueChangeFinished = {
                            exoPlayer.seekTo(positionMs)
                            isSeeking = false
                        },
                        valueRange = 0f..(durationMs.takeIf { it > 0L }?.toFloat() ?: 1f),
                        colors = SliderDefaults.colors(
                            thumbColor = CinemaBrightGold,
                            activeTrackColor = CinemaGold,
                            inactiveTrackColor = CinemaCharcoal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CinemaWhite
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = selectedQuality.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaGold,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            IconButton(
                                onClick = { isFullscreen = !isFullscreen },
                                modifier = Modifier.testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                    contentDescription = stringResource(R.string.cd_fullscreen),
                                    tint = CinemaBrightGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}


/** Official YouTube iframe embed rendered in the Android system WebView. */
@Composable
private fun YouTubeEmbeddedPlayer(
    title: CinemaTitle,
    subtitlesEnabled: Boolean,
    onBack: () -> Unit
) {
    val videoId = VideoSourceResolver.youtubeVideoId(title.streamSource.videoUrl)
    val hostingOrigin = "https://gen-lang-client-0235902362.web.app"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = CinemaBrightGold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title.title, color = CinemaWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Official YouTube player", color = CinemaGold, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (videoId == null) {
            Text("Invalid YouTube video link.", color = CinemaWhite, modifier = Modifier.padding(20.dp))
        } else {
            val captionParams = if (subtitlesEnabled) "&cc_load_policy=1&cc_lang_pref=si" else "&cc_load_policy=0"
            val html = """
                <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
                <meta name="referrer" content="strict-origin-when-cross-origin">
                <style>html,body,#player{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden}</style>
                </head><body><div id="player"></div>
                <iframe width="100%" height="100%"
                  src="https://www.youtube.com/embed/$videoId?playsinline=1&rel=0&enablejsapi=1&origin=$hostingOrigin$captionParams"
                  title="YouTube video player" frameborder="0"
                  allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                  referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
                </body></html>
            """.trimIndent()
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { ctx ->
                    WebView(ctx).apply {
                        tag = "$videoId|$subtitlesEnabled"
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.setSupportMultipleWindows(false)
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        setBackgroundColor(android.graphics.Color.BLACK)
                        // The Firebase Hosting origin is the app's verified embed origin and
                        // supplies the Referer required by YouTube's embedded-player policy.
                        loadDataWithBaseURL(hostingOrigin, html, "text/html", "UTF-8", null)
                    }
                },
                update = { view ->
                    // Recreate only when URL/caption preference changes to avoid unnecessary reloads.
                    val marker = "$videoId|$subtitlesEnabled"
                    if (view.tag != marker) {
                        view.tag = marker
                        view.loadDataWithBaseURL(hostingOrigin, html, "text/html", "UTF-8", null)
                    }
                },
                onRelease = { webView ->
                    webView.stopLoading()
                    webView.loadUrl("about:blank")
                    webView.destroy()
                }
            )
        }
        Text(
            text = "YouTube captions are managed by YouTube; use its CC menu to choose Sinhala or English. External subtitle files are supported for Internet Archive / direct video streams.",
            color = CinemaSecondaryText,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
