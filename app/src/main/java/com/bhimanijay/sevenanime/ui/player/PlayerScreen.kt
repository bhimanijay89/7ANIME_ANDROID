package com.bhimanijay.sevenanime.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.R
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.AnimeEpisode
import com.bhimanijay.sevenanime.data.model.PlaybackSource
import com.bhimanijay.sevenanime.data.model.SkipSegment
import com.bhimanijay.sevenanime.data.model.SkipSegmentType
import com.bhimanijay.sevenanime.data.player.PlaybackResolver
import com.bhimanijay.sevenanime.data.repository.SkipTimesRepository
import com.bhimanijay.sevenanime.ui.components.glass.LocalSevenAnimeGlassBackdrop
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownMenu
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownOption
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownTrigger
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassSwitch
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassContainer
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.home.FilterChipPill
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeFiller
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassFill
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeStarGold
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurface
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeWarning
import kotlinx.coroutines.delay

private enum class PlayerDialogMode {
    NONE,
    SETTINGS,
    TRACKS
}

private data class ExoTrackOption(
    val trackType: Int,
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val selected: Boolean
)

/**
 * Pure Native Media3 ExoPlayer Screen (Phone + Android TV).
 * - Replaces legacy WebView iframe embeds completely.
 * - Matches `E:\7ANIME_NEW` Player Overlay (Title Logo + Metadata line + ONLY `<epNum> <epTitle>`).
 * - Multi-Source Intro/Outro Skip System with floating D-Pad focusable Skip Pill + persisted Auto-Skip toggle.
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    anilistId: Int,
    episodeNumber: Int = 1,
    onBackClick: () -> Unit,
    playerViewModel: PlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isTv = rememberIsTvDevice()
    val state by playerViewModel.state.collectAsState()
    val autoSkip by SessionStore.autoSkipEnabled.collectAsState()
    val autoNext by SessionStore.autoNextEnabled.collectAsState()
    val ambientLightEnabled by SessionStore.ambientLightEnabled.collectAsState()

    var isFullscreen by remember(isTv) { mutableStateOf(isTv) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }
    var activeDialog by remember { mutableStateOf(PlayerDialogMode.NONE) }
    var openPlayerDropdown by remember { mutableStateOf<String?>(null) }
    var showTvEpisodesDrawer by remember { mutableStateOf(false) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var hasStartedPlayback by remember { mutableStateOf(false) }
    var playerErrorMsg by remember { mutableStateOf<String?>(null) }
    var osdBanner by remember { mutableStateOf<String?>(null) }

    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionSec by remember { mutableFloatStateOf(0f) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var fallbackIndex by remember { mutableIntStateOf(0) }
    var s1AutoFailedOver by remember(anilistId, episodeNumber) { mutableStateOf(false) }
    var streamRetryNonce by remember { mutableIntStateOf(0) }

    val autoSkippedIds = remember { mutableStateListOf<String>() }
    val audioTrackOptions = remember { mutableStateListOf<ExoTrackOption>() }
    val subtitleTrackOptions = remember { mutableStateListOf<ExoTrackOption>() }

    val ambientPalette = rememberAmbientLightPalette(
        enabled = ambientLightEnabled,
        isPlaying = isPlaying,
        hasStartedPlayback = hasStartedPlayback,
        isTv = isTv,
        playerViewRef = playerViewRef,
        fallbackArtUrl = state.anime?.banner ?: state.anime?.cover ?: state.anime?.poster,
    )

    val stageFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val skipPillFocusRequester = remember { FocusRequester() }

    LaunchedEffect(anilistId, episodeNumber) {
        autoSkippedIds.clear()
        fallbackIndex = 0
        playerViewModel.loadPlayback(anilistId = anilistId, episodeNumber = episodeNumber)
    }

    // Keep screen awake while in player
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Fullscreen orientation & immersive bars (Phone)
    DisposableEffect(activity, isFullscreen, isTv) {
        if (activity != null && !isTv) {
            val window = activity.window
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (activity != null && !isTv) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val insetsController = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val directSource = state.playbackSource as? PlaybackSource.Direct
    val candidateUrls = remember(directSource) {
        if (directSource == null) emptyList()
        else (listOf(directSource.url) + directSource.fallbackUrls).distinct()
    }
    val activeStreamUrl = candidateUrls.getOrNull(fallbackIndex)
    val activeReferer = directSource?.referer

    // Build ExoPlayer once per screen lifecycle
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(Unit) {
        onDispose {
            val posSec = (exoPlayer.currentPosition / 1000L).toInt()
            val durSec = (exoPlayer.duration.coerceAtLeast(0L) / 1000L).toInt()
            if (posSec > 3) {
                playerViewModel.saveProgress(posSec, durSec)
            }
            exoPlayer.release()
        }
    }

    // Configure MediaItem whenever resolved stream URL changes
    LaunchedEffect(activeStreamUrl, activeReferer, streamRetryNonce) {
        val url = activeStreamUrl ?: return@LaunchedEffect
        playerErrorMsg = null
        isBuffering = true
        hasStartedPlayback = false

        val chromeUa =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        val effectiveOrigin = PlaybackResolver.extractOriginFromReferer(activeReferer)

        // Attach Referer, Origin, and Chrome User-Agent to EVERY HLS request (.m3u8, .ts/.m4s, and .vtt subtitles)
        val playerOkHttp = RetrofitClient.externalHttpClient.newBuilder()
            .addInterceptor { chain ->
                val orig = chain.request()
                val reqBuilder = orig.newBuilder()
                    .header("User-Agent", chromeUa)
                    .header("Accept", "*/*")
                if (!activeReferer.isNullOrBlank()) {
                    reqBuilder.header("Referer", activeReferer)
                }
                if (!effectiveOrigin.isNullOrBlank()) {
                    reqBuilder.header("Origin", effectiveOrigin)
                }
                chain.proceed(reqBuilder.build())
            }
            .build()

        val dataSourceFactory = OkHttpDataSource.Factory(playerOkHttp)
            .setUserAgent(chromeUa)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val subtitles = directSource?.subtitles.orEmpty().map { sub ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage(sub.lang ?: "und")
                .setLabel(sub.label)
                .setSelectionFlags(if (sub.default) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(url)
            .setSubtitleConfigurations(subtitles)

        if (directSource?.mimeType == "application/x-mpegURL" || url.contains(".m3u8", true)) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        } else if (directSource?.mimeType == "video/mp4" || url.contains(".mp4", true)) {
            mediaItemBuilder.setMimeType(MimeTypes.VIDEO_MP4)
        }

        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaSource(mediaSourceFactory.createMediaSource(mediaItemBuilder.build()))
        exoPlayer.prepare()
        if (state.resumePositionSec > 3) {
            exoPlayer.seekTo(state.resumePositionSec * 1000L)
        }
        exoPlayer.playWhenReady = true
        exoPlayer.play()
    }

    // ExoPlayer listener for state, tracks, errors, failover, and auto-next
    DisposableEffect(exoPlayer, candidateUrls, autoNext, state.server, s1AutoFailedOver) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    hasStartedPlayback = true
                    playerErrorMsg = null
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    val durSec = (exoPlayer.duration.coerceAtLeast(0L) / 1000L).toInt()
                    if (durSec > 0) {
                        durationMs = exoPlayer.duration
                        playerViewModel.refreshSkipTimesForDuration(durSec)
                    }
                    if (exoPlayer.playWhenReady && !exoPlayer.isPlaying) {
                        exoPlayer.play()
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                    val durSec = (exoPlayer.duration.coerceAtLeast(0L) / 1000L).toInt()
                    playerViewModel.saveProgress(durSec, durSec)
                    if (autoNext && state.currentEpisodeNumber < state.totalEpisodes) {
                        playerViewModel.selectEpisode(state.currentEpisodeNumber + 1)
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                audioTrackOptions.clear()
                subtitleTrackOptions.clear()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = fmt.label?.takeIf { it.isNotBlank() }
                                ?: fmt.language?.uppercase()
                                ?: "Audio ${audioTrackOptions.size + 1}"
                            audioTrackOptions.add(
                                ExoTrackOption(
                                    trackType = C.TRACK_TYPE_AUDIO,
                                    groupIndex = gIdx,
                                    trackIndex = tIdx,
                                    label = label,
                                    selected = group.isTrackSelected(tIdx)
                                )
                            )
                        }
                    } else if (group.type == C.TRACK_TYPE_TEXT) {
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = fmt.label?.takeIf { it.isNotBlank() }
                                ?: fmt.language?.uppercase()
                                ?: "Subtitle ${subtitleTrackOptions.size + 1}"
                            subtitleTrackOptions.add(
                                ExoTrackOption(
                                    trackType = C.TRACK_TYPE_TEXT,
                                    groupIndex = gIdx,
                                    trackIndex = tIdx,
                                    label = label,
                                    selected = group.isTrackSelected(tIdx)
                                )
                            )
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(
                    "PlayerError",
                    "Playback failed [${error.errorCodeName}] on ${state.server} (fb=$fallbackIndex/${candidateUrls.size}): ${error.message}",
                    error
                )
                isBuffering = false
                if (fallbackIndex + 1 < candidateUrls.size) {
                    fallbackIndex += 1
                } else if (state.server == "server1" && !s1AutoFailedOver) {
                    s1AutoFailedOver = true
                    fallbackIndex = 0
                    osdBanner = "Server 1 unavailable · Switching to Server 3"
                    playerViewModel.selectServer("server3", (positionMs / 1000L).toInt())
                } else {
                    playerErrorMsg = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Stream playback failed (${error.errorCodeName}). Try switching server."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Playback progress ticker, history sync (every 10s), and auto-skip enforcement
    LaunchedEffect(exoPlayer, state.skipSegments, autoSkip) {
        var lastSavedAtMs = 0L
        while (true) {
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            if (exoPlayer.duration > 0) {
                durationMs = exoPlayer.duration
            }

            val currentSec = positionMs / 1000.0
            val activeSeg = SkipTimesRepository.findActiveSkipSegment(state.skipSegments, currentSec)
            if (activeSeg != null &&
                autoSkip &&
                (activeSeg.skipType == SkipSegmentType.OP || activeSeg.skipType == SkipSegmentType.ED) &&
                !autoSkippedIds.contains(activeSeg.skipId)
            ) {
                autoSkippedIds.add(activeSeg.skipId)
                exoPlayer.seekTo((activeSeg.endTimeSec * 1000.0).toLong())
                osdBanner = "Skipped ${activeSeg.label}"
            }

            val now = System.currentTimeMillis()
            if (exoPlayer.isPlaying && now - lastSavedAtMs >= 10_000L && positionMs > 3000L) {
                lastSavedAtMs = now
                playerViewModel.saveProgress(
                    progressSec = (positionMs / 1000L).toInt(),
                    durationSec = (durationMs / 1000L).toInt()
                )
            }
            delay(400L)
        }
    }

    // Clear OSD banner after 2s
    LaunchedEffect(osdBanner) {
        if (osdBanner != null) {
            delay(2000L)
            osdBanner = null
        }
    }

    // Auto-hide controls after 3.2s when playing and no modal is open
    LaunchedEffect(controlsInteractionTick, isPlaying, activeDialog) {
        if (!isPlaying || activeDialog != PlayerDialogMode.NONE) {
            controlsVisible = true
            return@LaunchedEffect
        }
        delay(3200L)
        controlsVisible = false
    }

    val activeSkipSegment = remember(state.skipSegments, positionMs) {
        SkipTimesRepository.findActiveSkipSegment(state.skipSegments, positionMs / 1000.0)
    }

    fun wakeControls() {
        controlsVisible = true
        controlsInteractionTick += 1
    }

    fun togglePlayPause() {
        when {
            exoPlayer.playbackState == Player.STATE_ENDED -> {
                exoPlayer.seekTo(0L)
                positionMs = 0L
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            }
            exoPlayer.playbackState == Player.STATE_IDLE -> {
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            }
            exoPlayer.isPlaying -> {
                exoPlayer.playWhenReady = false
                exoPlayer.pause()
            }
            else -> {
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            }
        }
        wakeControls()
    }

    fun seekBy(deltaSec: Int) {
        val nextMs = (exoPlayer.currentPosition + deltaSec * 1000L)
            .coerceIn(0L, durationMs.coerceAtLeast(exoPlayer.currentPosition + deltaSec * 1000L))
        exoPlayer.seekTo(nextMs)
        positionMs = nextMs
        osdBanner = if (deltaSec >= 0) "+${deltaSec}s" else "${deltaSec}s"
        wakeControls()
    }

    fun skipActiveSegment(seg: SkipSegment) {
        autoSkippedIds.add(seg.skipId)
        val targetMs = (seg.endTimeSec * 1000.0).toLong()
        exoPlayer.seekTo(targetMs)
        positionMs = targetMs
        osdBanner = "Skipped ${seg.label}"
        wakeControls()
    }

    // Hardware Back Priority Chain: Close Dropdowns/Drawer/Dialogs -> Exit Fullscreen -> Exit Player
    BackHandler {
        when {
            openPlayerDropdown != null -> openPlayerDropdown = null
            showTvEpisodesDrawer -> showTvEpisodesDrawer = false
            activeDialog != PlayerDialogMode.NONE -> activeDialog = PlayerDialogMode.NONE
            !isTv && isFullscreen -> isFullscreen = false
            else -> {
                val posSec = (exoPlayer.currentPosition / 1000L).toInt()
                val durSec = (exoPlayer.duration.coerceAtLeast(0L) / 1000L).toInt()
                if (posSec > 2) playerViewModel.saveProgress(posSec, durSec)
                playerViewModel.clearState()
                onBackClick()
            }
        }
    }

    val episodesPerPage = 50
    val totalEpisodes = state.totalEpisodes.coerceAtLeast(1)
    var selectedEpPage by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.currentEpisodeNumber) {
        selectedEpPage = (state.currentEpisodeNumber - 1) / episodesPerPage
    }

    // Settings / Track Picker Dialogs
    if (activeDialog == PlayerDialogMode.SETTINGS) {
        PlayerSettingsDialog(
            playbackSpeed = playbackSpeed,
            ambientLight = ambientLightEnabled,
            autoSkip = autoSkip,
            autoNext = autoNext,
            onSelectSpeed = { speed ->
                playbackSpeed = speed
                exoPlayer.playbackParameters = PlaybackParameters(speed)
            },
            onToggleAmbientLight = { SessionStore.setAmbientLightEnabled(it) },
            onToggleAutoSkip = { SessionStore.setAutoSkipEnabled(it) },
            onToggleAutoNext = { SessionStore.setAutoNextEnabled(it) },
            onOpenTracks = { activeDialog = PlayerDialogMode.TRACKS },
            onDismiss = { activeDialog = PlayerDialogMode.NONE }
        )
    } else if (activeDialog == PlayerDialogMode.TRACKS) {
        PlayerTracksDialog(
            audioTracks = audioTrackOptions,
            subtitleTracks = subtitleTrackOptions,
            serverLanguages = directSource?.languages.orEmpty(),
            selectedServerLang = state.selectedLangCode,
            currentServer = state.server,
            currentAudioMode = state.language,
            onSelectExoTrack = { opt ->
                val tracks = exoPlayer.currentTracks
                val group = tracks.groups.getOrNull(opt.groupIndex)?.mediaTrackGroup
                if (group != null) {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(opt.trackType, false)
                        .setOverrideForType(TrackSelectionOverride(group, opt.trackIndex))
                        .build()
                }
            },
            onDisableSubtitles = {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            },
            onSwitchAudioMode = { mode ->
                playerViewModel.selectAudioMode(mode, (positionMs / 1000L).toInt())
                activeDialog = PlayerDialogMode.NONE
            },
            onSelectServer2Lang = { code ->
                playerViewModel.selectServer2Language(code, (positionMs / 1000L).toInt())
                activeDialog = PlayerDialogMode.NONE
            },
            onDismiss = { activeDialog = PlayerDialogMode.NONE }
        )
    }

    // ── Video Stage Composable (Reused identically in Fullscreen & Inline Phone Mode) ──
    val videoStage: @Composable (Modifier) -> Unit = { stageModifier ->
        Box(
            modifier = stageModifier
                .background(Color.Black)
                .focusRequester(stageFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        KeyEvent.KEYCODE_MEDIA_PLAY,
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            togglePlayPause()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            if (!controlsVisible) {
                                togglePlayPause()
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!controlsVisible) {
                                seekBy(-10)
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!controlsVisible) {
                                seekBy(10)
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (!controlsVisible) {
                                wakeControls()
                                if (activeSkipSegment != null && !autoSkip) {
                                    runCatching { skipPillFocusRequester.requestFocus() }
                                } else {
                                    runCatching { playPauseFocusRequester.requestFocus() }
                                }
                                true
                            } else {
                                wakeControls()
                                false
                            }
                        }
                        else -> false
                    }
                }
        ) {
            // Native Media3 TextureView-backed PlayerView (eliminates SurfaceView black-screen bugs in Compose)
            Box(modifier = Modifier.fillMaxSize()) {
                if (activeStreamUrl != null) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(
                                R.layout.exo_player_texture_view,
                                null,
                                false
                            ) as PlayerView).apply {
                                keepScreenOn = true
                                player = exoPlayer
                                playerViewRef = this
                                setOnClickListener {
                                    openPlayerDropdown = null
                                    if (controlsVisible) {
                                        controlsVisible = false
                                    } else {
                                        wakeControls()
                                    }
                                }
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) view.player = exoPlayer
                            view.subtitleView?.apply {
                                setBottomPaddingFraction(
                                    if (controlsVisible) {
                                        if (isFullscreen) 0.26f else 0.34f
                                    } else {
                                        0.08f
                                    }
                                )
                                setFractionalTextSize(if (isFullscreen) 0.050f else 0.056f)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Loading / Error States (cleanly separated from Play button & episode overlay)
            val isInitialConnecting = state.isLoadingStream ||
                (activeStreamUrl != null && isBuffering && !hasStartedPlayback && playerErrorMsg == null)
            val blockingError = playerErrorMsg ?: (state.playbackSource as? PlaybackSource.Unsupported)?.reason

            if (isInitialConnecting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = if (isFullscreen) Alignment.Center else androidx.compose.ui.BiasAlignment(0f, -0.10f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xD4120E1C),
                        border = BorderStroke(1.dp, SevenAnimeGlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = SevenAnimePrimaryLight,
                                modifier = Modifier.size(30.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (state.isLoadingStream) "Connecting to ${state.server}..." else "Buffering...",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else if (blockingError != null && (activeStreamUrl == null || playerErrorMsg != null)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.84f))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = blockingError,
                            color = SevenAnimeError,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChipPill(
                                label = "Retry",
                                selected = true,
                                onClick = {
                                    playerErrorMsg = null
                                    fallbackIndex = 0
                                    if (activeStreamUrl != null) {
                                        streamRetryNonce += 1
                                    } else {
                                        playerViewModel.selectServer(state.server, (positionMs / 1000L).toInt())
                                    }
                                }
                            )
                            if (state.server != "server2") {
                                FilterChipPill(
                                    label = "Switch to Server 2",
                                    selected = false,
                                    onClick = {
                                        fallbackIndex = 0
                                        playerViewModel.selectServer("server2", (positionMs / 1000L).toInt())
                                    }
                                )
                            }
                            if (state.server != "server3") {
                                FilterChipPill(
                                    label = "Server 3",
                                    selected = false,
                                    onClick = {
                                        fallbackIndex = 0
                                        playerViewModel.selectServer("server3", (positionMs / 1000L).toInt())
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Transient OSD Pill (-10s / +10s / Skipped Intro)
            if (osdBanner != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC120E1B))
                        .border(1.dp, SevenAnimeGlassBorder, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = osdBanner!!,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            // Floating Skip Intro / Skip Outro / Skip Recap Pill (Visible during [start, end - 1])
            val showSkipPill = activeSkipSegment != null &&
                (!autoSkip || (activeSkipSegment.skipType != SkipSegmentType.OP && activeSkipSegment.skipType != SkipSegmentType.ED) ||
                    autoSkippedIds.contains(activeSkipSegment.skipId))

            if (showSkipPill) {
                val seg = activeSkipSegment!!
                val skipInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = if (isFullscreen) 28.dp else 14.dp,
                            bottom = if (isFullscreen) 92.dp else 74.dp
                        )
                        .focusRequester(skipPillFocusRequester)
                        .tvFocusableClickable(
                            shape = CircleShape,
                            focusedScale = 1.07f,
                            interactionSource = skipInteraction,
                            onClick = { skipActiveSegment(seg) }
                        )
                        .sevenAnimeGlass(
                            shape = CircleShape,
                            variant = SevenAnimeGlassVariant.ACCENT,
                            isSelected = true,
                            interactive = true,
                            interactionSource = skipInteraction,
                            borderWidth = 1.4.dp,
                        )
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = null,
                        tint = SevenAnimePrimaryLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = seg.buttonLabel,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            // ── Exact E:\7ANIME_NEW Overlay Controls + Paused Title/Metadata/Episode Line ──
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x990A0810),
                                    Color(0x280A0810),
                                    Color(0xCC0A0810)
                                )
                            )
                        )
                ) {
                    // Top Bar inside player: Back + Server Switch + Audio/Subtitles + Settings
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(
                                horizontal = if (isFullscreen) 24.dp else 10.dp,
                                vertical = if (isFullscreen) 16.dp else 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SevenAnimeGlassIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            size = 38.dp,
                            iconSize = 20.dp,
                            onClick = {
                                if (!isTv && isFullscreen) isFullscreen = false else onBackClick()
                            },
                        )

                        Row(
                            modifier = Modifier.sevenAnimeGlassContainer(spacing = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isFullscreen) {
                                // Server Glass Dropdown
                                val serverOptions = remember {
                                    PlaybackResolver.SERVERS.map { srv ->
                                        SevenAnimeGlassDropdownOption(
                                            value = srv.id,
                                            label = srv.label,
                                            subtitle = srv.subtitle,
                                        )
                                    }
                                }
                                val currentServerLabel = PlaybackResolver.SERVERS.firstOrNull { it.id == state.server }?.label ?: "Server 1"
                                Box {
                                    SevenAnimeGlassDropdownTrigger(
                                        label = currentServerLabel,
                                        isExpanded = openPlayerDropdown == "server",
                                        isSelectedHighlight = true,
                                        height = 34.dp,
                                        onClick = {
                                            wakeControls()
                                            openPlayerDropdown = if (openPlayerDropdown == "server") null else "server"
                                        },
                                    )
                                    SevenAnimeGlassDropdownMenu(
                                        expanded = openPlayerDropdown == "server",
                                        onDismissRequest = { openPlayerDropdown = null },
                                        options = serverOptions,
                                        selectedValue = state.server,
                                        onSelect = { opt ->
                                            fallbackIndex = 0
                                            playerViewModel.selectServer(opt.value, (positionMs / 1000L).toInt())
                                        },
                                        yOffsetDp = 40.dp,
                                    )
                                }

                                // Audio / Language Glass Dropdown
                                val audioMenuOptions = remember(state.server, state.language, state.selectedLangCode, directSource?.languages) {
                                    if (state.server == "server2") {
                                        val langs = directSource?.languages.orEmpty().ifEmpty {
                                            listOf(
                                                com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto("hin", "Hindi"),
                                                com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto("eng", "English"),
                                                com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto("jpn", "Japanese"),
                                            )
                                        }
                                        langs.map { lang -> SevenAnimeGlassDropdownOption(lang.code, lang.label) }
                                    } else {
                                        listOf(
                                            SevenAnimeGlassDropdownOption("sub", "SUB", "Japanese Audio"),
                                            SevenAnimeGlassDropdownOption("dub", "DUB", "English Audio"),
                                        )
                                    }
                                }
                                val currentAudioKey = if (state.server == "server2") (state.selectedLangCode ?: "hin") else state.language
                                val currentAudioLabel = audioMenuOptions.firstOrNull { it.value.equals(currentAudioKey, true) }?.label
                                    ?: currentAudioKey.uppercase()
                                Box {
                                    SevenAnimeGlassDropdownTrigger(
                                        label = currentAudioLabel,
                                        isExpanded = openPlayerDropdown == "audio",
                                        isSelectedHighlight = false,
                                        height = 34.dp,
                                        onClick = {
                                            wakeControls()
                                            openPlayerDropdown = if (openPlayerDropdown == "audio") null else "audio"
                                        },
                                    )
                                    SevenAnimeGlassDropdownMenu(
                                        expanded = openPlayerDropdown == "audio",
                                        onDismissRequest = { openPlayerDropdown = null },
                                        options = audioMenuOptions,
                                        selectedValue = currentAudioKey,
                                        onSelect = { opt ->
                                            fallbackIndex = 0
                                            if (state.server == "server2") {
                                                playerViewModel.selectServer2Language(opt.value, (positionMs / 1000L).toInt())
                                            } else {
                                                playerViewModel.selectAudioMode(opt.value, (positionMs / 1000L).toInt())
                                            }
                                        },
                                        yOffsetDp = 40.dp,
                                    )
                                }

                                // Subtitles Glass Dropdown (Off + live Exo tracks)
                                val subMenuOptions = remember(subtitleTrackOptions.toList()) {
                                    listOf(SevenAnimeGlassDropdownOption(-1, "Subs Off")) +
                                        subtitleTrackOptions.mapIndexed { idx, tr ->
                                            SevenAnimeGlassDropdownOption(idx, tr.label)
                                        }
                                }
                                val selectedSubIdx = subtitleTrackOptions.indexOfFirst { it.selected }
                                Box {
                                    SevenAnimeGlassDropdownTrigger(
                                        label = if (selectedSubIdx >= 0) subtitleTrackOptions[selectedSubIdx].label else "Subs",
                                        isExpanded = openPlayerDropdown == "subs",
                                        isSelectedHighlight = selectedSubIdx >= 0,
                                        height = 34.dp,
                                        onClick = {
                                            wakeControls()
                                            openPlayerDropdown = if (openPlayerDropdown == "subs") null else "subs"
                                        },
                                    )
                                    SevenAnimeGlassDropdownMenu(
                                        expanded = openPlayerDropdown == "subs",
                                        onDismissRequest = { openPlayerDropdown = null },
                                        options = subMenuOptions,
                                        selectedValue = selectedSubIdx,
                                        onSelect = { opt ->
                                            if (opt.value < 0) {
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                    .build()
                                            } else {
                                                val tr = subtitleTrackOptions.getOrNull(opt.value) ?: return@SevenAnimeGlassDropdownMenu
                                                val tracks = exoPlayer.currentTracks
                                                val group = tracks.groups.getOrNull(tr.groupIndex) ?: return@SevenAnimeGlassDropdownMenu
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tr.trackIndex))
                                                    .build()
                                            }
                                        },
                                        yOffsetDp = 40.dp,
                                    )
                                }

                                // Quick Ambient Light Toggle Pill
                                SevenAnimeGlassIconButton(
                                    icon = Icons.Default.AutoAwesome,
                                    contentDescription = "Ambient Light",
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    selected = ambientLightEnabled,
                                    tint = if (ambientLightEnabled) SevenAnimePrimaryLight else Color.White.copy(alpha = 0.72f),
                                    onClick = {
                                        SessionStore.setAmbientLightEnabled(!ambientLightEnabled)
                                        osdBanner = if (!ambientLightEnabled) "Ambient Light On" else "Ambient Light Off"
                                        wakeControls()
                                    },
                                )

                                if (isTv) {
                                    PlayerIconBtn(
                                        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        desc = "Episodes",
                                        size = 36.dp,
                                        onClick = {
                                            controlsVisible = false
                                            showTvEpisodesDrawer = true
                                        }
                                    )
                                }
                            } else {
                                SevenAnimeGlassIconButton(
                                    icon = Icons.Default.AutoAwesome,
                                    contentDescription = "Ambient Light",
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    selected = ambientLightEnabled,
                                    tint = if (ambientLightEnabled) SevenAnimePrimaryLight else Color.White.copy(alpha = 0.72f),
                                    onClick = {
                                        SessionStore.setAmbientLightEnabled(!ambientLightEnabled)
                                        osdBanner = if (!ambientLightEnabled) "Ambient Light On" else "Ambient Light Off"
                                        wakeControls()
                                    },
                                )
                                PlayerIconBtn(
                                    icon = Icons.Default.GraphicEq,
                                    desc = "Audio & Language",
                                    size = 36.dp,
                                    onClick = { activeDialog = PlayerDialogMode.TRACKS }
                                )
                                PlayerIconBtn(
                                    icon = Icons.Default.ClosedCaption,
                                    desc = "Subtitles",
                                    size = 36.dp,
                                    onClick = { activeDialog = PlayerDialogMode.TRACKS }
                                )
                            }
                            PlayerIconBtn(
                                icon = Icons.Default.Settings,
                                desc = "Player Settings",
                                size = 36.dp,
                                onClick = { activeDialog = PlayerDialogMode.SETTINGS }
                            )
                        }
                    }

                    // Center Transport Cluster (-10s | Play/Pause | +10s) compact glass controls
                    if (!isInitialConnecting) {
                        val centerPlaySize = if (isFullscreen) 56.dp else 46.dp
                        val centerSeekSize = if (isFullscreen) 44.dp else 36.dp
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 24.dp else 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerIconBtn(
                                icon = Icons.Default.Replay10,
                                desc = "Rewind 10s",
                                size = centerSeekSize,
                                onClick = { seekBy(-10) }
                            )
                            SevenAnimeGlassIconButton(
                                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                size = centerPlaySize,
                                iconSize = if (isFullscreen) 28.dp else 24.dp,
                                modifier = Modifier.focusRequester(playPauseFocusRequester),
                                onClick = { togglePlayPause() },
                            )
                            PlayerIconBtn(
                                icon = Icons.Default.Forward10,
                                desc = "Forward 10s",
                                size = centerSeekSize,
                                onClick = { seekBy(10) }
                            )
                        }
                    }

                    // Title Logo + Metadata + `<ep> <title>` overlay ONLY in Fullscreen/Landscape
                    // (in portrait it is already displayed cleanly below the video frame).
                    if (isFullscreen && !isInitialConnecting) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(
                                    start = 28.dp,
                                    end = 220.dp,
                                    bottom = 104.dp
                                )
                        ) {
                            var logoErr by remember(state.titleLogoUrl) { mutableStateOf(false) }
                            val logoUrl = if (!logoErr) state.titleLogoUrl else null
                            if (!logoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = logoUrl,
                                    contentDescription = state.anime?.title ?: "Anime",
                                    modifier = Modifier
                                        .heightIn(max = if (isFullscreen) 64.dp else 40.dp)
                                        .widthIn(max = if (isFullscreen) 240.dp else 160.dp),
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.CenterStart,
                                    onError = { logoErr = true }
                                )
                            } else {
                                Text(
                                    text = state.anime?.title ?: "Anime Player",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isFullscreen) 22.sp else 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Metadata line: ★ Rating · EP X · Year · Genres
                            val metaParts = buildList {
                                state.anime?.rating?.takeIf { it > 0.0 }?.let {
                                    add("★ ${String.format("%.1f", it)}")
                                }
                                add("EP ${state.currentEpisodeNumber}")
                                state.anime?.year?.let { add(it.toString()) }
                                state.anime?.genres.orEmpty().take(3).forEach { add(it) }
                            }
                            Text(
                                text = metaParts.joinToString(" · "),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = if (isFullscreen) 12.5.sp else 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // ONLY `<episodeNumber> <episodeTitle>` (or fallback `Episode X`)
                            Text(
                                text = formatConciseEpisodeLabel(
                                    state.currentEpisodeNumber,
                                    state.currentEpisodeTitle
                                ),
                                color = SevenAnimePrimaryLight,
                                fontSize = if (isFullscreen) 14.sp else 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Bottom Seekbar + Control Row
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isFullscreen) 24.dp else 12.dp,
                                vertical = if (isFullscreen) 14.dp else 6.dp
                            )
                    ) {
                        val totalSec = (durationMs / 1000f).coerceAtLeast(1f)
                        val currentSec = if (isScrubbing) scrubPositionSec else (positionMs / 1000f)

                        Slider(
                            value = currentSec.coerceIn(0f, totalSec),
                            onValueChange = { next ->
                                isScrubbing = true
                                scrubPositionSec = next
                                wakeControls()
                            },
                            onValueChangeFinished = {
                                isScrubbing = false
                                exoPlayer.seekTo((scrubPositionSec * 1000f).toLong())
                                positionMs = (scrubPositionSec * 1000f).toLong()
                            },
                            valueRange = 0f..totalSec,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = SevenAnimeNeonPurple,
                                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                            ),
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(if (isScrubbing) 13.dp else 10.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, SevenAnimePrimaryLight, CircleShape)
                                )
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(2.5.dp),
                                    thumbTrackGapSize = 0.dp,
                                    drawStopIndicator = null,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = SevenAnimeNeonPurple,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlayerIconBtn(
                                    icon = Icons.Default.SkipPrevious,
                                    desc = "Previous Episode",
                                    enabled = state.currentEpisodeNumber > 1,
                                    size = 34.dp,
                                    onClick = {
                                        if (state.currentEpisodeNumber > 1) {
                                            playerViewModel.selectEpisode(state.currentEpisodeNumber - 1)
                                        }
                                    }
                                )
                                PlayerIconBtn(
                                    icon = Icons.Default.SkipNext,
                                    desc = "Next Episode",
                                    enabled = state.currentEpisodeNumber < state.totalEpisodes,
                                    size = 34.dp,
                                    onClick = {
                                        if (state.currentEpisodeNumber < state.totalEpisodes) {
                                            playerViewModel.selectEpisode(state.currentEpisodeNumber + 1)
                                        }
                                    }
                                )
                                Text(
                                    text = "${formatDuration(currentSec.toLong())} / ${formatDuration(totalSec.toLong())}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (!isTv) {
                                PlayerIconBtn(
                                    icon = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    desc = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                                    size = 36.dp,
                                    onClick = { isFullscreen = !isFullscreen }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Root Layout: Fullscreen on TV / Landscape OR Scrollable Watch Page on Phone Portrait ──
    if (isFullscreen) {
        val tvPadH by animateDpAsState(if (isTv && ambientLightEnabled) 18.dp else 0.dp, label = "tvAmbH")
        val tvPadV by animateDpAsState(if (isTv && ambientLightEnabled) 12.dp else 0.dp, label = "tvAmbV")

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isTv && ambientLightEnabled) SevenAnimeBackground else Color.Black)
        ) {
            if (ambientLightEnabled) {
                AmbientLightGlowLayer(
                    palette = ambientPalette,
                    alphaScale = if (isTv) 0.56f else 0.34f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = tvPadH, vertical = tvPadV)
                    .then(
                        if (isTv && ambientLightEnabled) {
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, ambientPalette.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        } else {
                            Modifier
                        }
                    )
            ) {
                videoStage(Modifier.fillMaxSize())
            }

            // 10-Foot TV Fullscreen Episode Drawer (slide-in right glass panel)
            AnimatedVisibility(
                visible = isTv && showTvEpisodesDrawer,
                enter = fadeIn() + slideInHorizontally { it / 2 },
                exit = fadeOut() + slideOutHorizontally { it / 2 },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                TvFullscreenEpisodesDrawer(
                    totalEpisodes = totalEpisodes,
                    currentEpisodeNumber = state.currentEpisodeNumber,
                    episodeMap = remember(state.anime?.episodes) {
                        state.anime?.episodes.orEmpty().associateBy { it.number }
                    },
                    fallbackThumb = state.anime?.banner ?: state.anime?.cover ?: state.anime?.poster,
                    selectedEpPage = selectedEpPage,
                    episodesPerPage = episodesPerPage,
                    onSelectPage = { selectedEpPage = it },
                    onSelectEpisode = { epNum ->
                        showTvEpisodesDrawer = false
                        playerViewModel.selectEpisode(epNum)
                    },
                    onDismiss = { showTvEpisodesDrawer = false }
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SevenAnimeBackground)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (ambientLightEnabled) {
                        AmbientLightGlowLayer(
                            palette = ambientPalette,
                            alphaScale = 0.42f,
                            modifier = Modifier
                                .matchParentSize()
                                .padding(bottom = 0.dp)
                        )
                    }
                    videoStage(
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (ambientLightEnabled) 10.dp else 0.dp,
                                vertical = if (ambientLightEnabled) 6.dp else 0.dp
                            )
                            .aspectRatio(16f / 9f)
                            .clip(if (ambientLightEnabled) RoundedCornerShape(14.dp) else androidx.compose.ui.graphics.RectangleShape)
                    )
                }
            }

            // Server Switcher & Sub/Dub + Multi-Language Selector (matching E:\7ANIME_NEW WatchPage)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Server Selector Bar inside Liquid Glass card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(shape = RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Streaming Servers",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SevenAnimeTextSecondary
                            )
                            val activeBadge = when (state.server) {
                                "server3" -> "Server 3 (Backup)"
                                "server2" -> "Server 2 · ${(state.selectedLangCode ?: "hin").uppercase()}"
                                else -> "Streaming via Server 1"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF102030))
                                    .border(1.dp, Color(0xC738BDF8), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF38BDF8))
                                    )
                                    Text(
                                        text = activeBadge,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PlaybackResolver.SERVERS) { srv ->
                                FilterChipPill(
                                    label = "${srv.label} · ${srv.subtitle}",
                                    selected = state.server == srv.id,
                                    onClick = {
                                        fallbackIndex = 0
                                        playerViewModel.selectServer(srv.id, (positionMs / 1000L).toInt())
                                    }
                                )
                            }
                        }

                        // Audio Mode + Glass Dropdown Quick Controls (Subtitles / Speed / Ambient)
                        if (state.server == "server2") {
                            val langs = directSource?.languages.orEmpty().ifEmpty {
                                listOf(
                                    com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto("hin", "Hindi"),
                                    com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto("eng", "English"),
                                    com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto("jpn", "Japanese")
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(langs) { lang ->
                                    FilterChipPill(
                                        label = lang.label,
                                        selected = (state.selectedLangCode ?: "hin").equals(lang.code, true),
                                        onClick = {
                                            fallbackIndex = 0
                                            playerViewModel.selectServer2Language(
                                                lang.code,
                                                (positionMs / 1000L).toInt()
                                            )
                                        }
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("sub" to "SUB (Japanese)", "dub" to "DUB (English)").forEach { (mode, label) ->
                                    FilterChipPill(
                                        label = label,
                                        selected = state.language == mode,
                                        onClick = {
                                            fallbackIndex = 0
                                            playerViewModel.selectAudioMode(mode, (positionMs / 1000L).toInt())
                                        }
                                    )
                                }
                            }
                        }

                        // Compact Portrait Glass Dropdowns: Subtitles + Speed + Ambient toggle
                        LazyRow(
                            modifier = Modifier.sevenAnimeGlassContainer(spacing = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                val subMenuOptions = remember(subtitleTrackOptions.toList()) {
                                    listOf(SevenAnimeGlassDropdownOption(-1, "Off")) +
                                        subtitleTrackOptions.mapIndexed { idx, tr ->
                                            SevenAnimeGlassDropdownOption(idx, tr.label)
                                        }
                                }
                                val selectedSubIdx = subtitleTrackOptions.indexOfFirst { it.selected }
                                Box {
                                    SevenAnimeGlassDropdownTrigger(
                                        prefix = "Subs",
                                        label = if (selectedSubIdx >= 0) subtitleTrackOptions[selectedSubIdx].label else "Off",
                                        isExpanded = openPlayerDropdown == "portrait_subs",
                                        isSelectedHighlight = selectedSubIdx >= 0,
                                        height = 33.dp,
                                        onClick = {
                                            openPlayerDropdown = if (openPlayerDropdown == "portrait_subs") null else "portrait_subs"
                                        },
                                    )
                                    SevenAnimeGlassDropdownMenu(
                                        expanded = openPlayerDropdown == "portrait_subs",
                                        onDismissRequest = { openPlayerDropdown = null },
                                        options = subMenuOptions,
                                        selectedValue = selectedSubIdx,
                                        onSelect = { opt ->
                                            if (opt.value < 0) {
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                    .build()
                                            } else {
                                                val tr = subtitleTrackOptions.getOrNull(opt.value) ?: return@SevenAnimeGlassDropdownMenu
                                                val group = exoPlayer.currentTracks.groups.getOrNull(tr.groupIndex) ?: return@SevenAnimeGlassDropdownMenu
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tr.trackIndex))
                                                    .build()
                                            }
                                        },
                                        yOffsetDp = 38.dp,
                                    )
                                }
                            }
                            item {
                                Box {
                                    SevenAnimeGlassDropdownTrigger(
                                        prefix = "Speed",
                                        label = "${playbackSpeed}x",
                                        isExpanded = openPlayerDropdown == "portrait_speed",
                                        isSelectedHighlight = playbackSpeed != 1.0f,
                                        height = 33.dp,
                                        onClick = {
                                            openPlayerDropdown = if (openPlayerDropdown == "portrait_speed") null else "portrait_speed"
                                        },
                                    )
                                    SevenAnimeGlassDropdownMenu(
                                        expanded = openPlayerDropdown == "portrait_speed",
                                        onDismissRequest = { openPlayerDropdown = null },
                                        options = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).map { spd ->
                                            SevenAnimeGlassDropdownOption(spd, "${spd}x")
                                        },
                                        selectedValue = playbackSpeed,
                                        onSelect = { opt ->
                                            playbackSpeed = opt.value
                                            exoPlayer.playbackParameters = PlaybackParameters(opt.value)
                                        },
                                        minWidth = 132.dp,
                                        yOffsetDp = 38.dp,
                                    )
                                }
                            }
                            item {
                                FilterChipPill(
                                    label = if (ambientLightEnabled) "Ambient: On" else "Ambient: Off",
                                    selected = ambientLightEnabled,
                                    onClick = {
                                        SessionStore.setAmbientLightEnabled(!ambientLightEnabled)
                                    },
                                )
                            }
                        }
                    }

                    // Title & Episode Summary below server bar (matching E:\7ANIME_NEW watch-ep-summary)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(shape = RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = state.anime?.title ?: "Loading...",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = SevenAnimeTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatConciseEpisodeLabel(state.currentEpisodeNumber, state.currentEpisodeTitle),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = SevenAnimePrimaryLight
                        )
                    }
                }
            }

            // Episodes Section with List (default on mobile) / Grid Toggle
            item {
                var isEpisodeGrid by remember(isTv) { mutableStateOf(isTv) }
                val episodeMap = remember(state.anime?.episodes) {
                    state.anime?.episodes.orEmpty().associateBy { it.number }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Episodes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SevenAnimeTextPrimary
                        )

                        // List / Grid Toggle Pill (unified crisp frosted icons, active purple highlight)
                        Row(
                            modifier = Modifier
                                .sevenAnimeGlass(
                                    shape = CircleShape,
                                    variant = SevenAnimeGlassVariant.CHIP,
                                    borderWidth = 0.9.dp,
                                )
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .tvFocusableClickable(
                                        shape = CircleShape,
                                        onClick = { isEpisodeGrid = false }
                                    )
                                    .then(
                                        if (!isEpisodeGrid) {
                                            Modifier.sevenAnimeGlass(
                                                shape = CircleShape,
                                                variant = SevenAnimeGlassVariant.ACCENT,
                                                isSelected = true,
                                                borderWidth = 0.9.dp,
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    contentDescription = "List view",
                                    tint = if (!isEpisodeGrid) Color.White else SevenAnimeTextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .tvFocusableClickable(
                                        shape = CircleShape,
                                        onClick = { isEpisodeGrid = true }
                                    )
                                    .then(
                                        if (isEpisodeGrid) {
                                            Modifier.sevenAnimeGlass(
                                                shape = CircleShape,
                                                variant = SevenAnimeGlassVariant.ACCENT,
                                                isSelected = true,
                                                borderWidth = 0.9.dp,
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = "Grid view",
                                    tint = if (isEpisodeGrid) Color.White else SevenAnimeTextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    val pageStart = selectedEpPage * episodesPerPage + 1
                    val pageEnd = ((selectedEpPage + 1) * episodesPerPage).coerceAtMost(totalEpisodes)
                    val totalPages = (totalEpisodes + episodesPerPage - 1) / episodesPerPage

                    if (totalPages > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(totalPages) { idx ->
                                val s = idx * episodesPerPage + 1
                                val e = ((idx + 1) * episodesPerPage).coerceAtMost(totalEpisodes)
                                FilterChipPill(
                                    label = "$s–$e",
                                    selected = idx == selectedEpPage,
                                    onClick = { selectedEpPage = idx }
                                )
                            }
                        }
                    }

                    if (isEpisodeGrid) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (pageStart..pageEnd).forEach { epNum ->
                                val isCurrent = epNum == state.currentEpisodeNumber
                                Box(
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(38.dp)
                                        .tvFocusableClickable(
                                            shape = RoundedCornerShape(10.dp),
                                            onClick = { playerViewModel.selectEpisode(epNum) }
                                        )
                                        .liquidGlassSurface(
                                            shape = RoundedCornerShape(10.dp),
                                            accentSelected = isCurrent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$epNum",
                                        color = if (isCurrent) Color.White else SevenAnimeTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (pageStart..pageEnd).forEach { epNum ->
                                val epObj = episodeMap[epNum]
                                val isCurrent = epNum == state.currentEpisodeNumber
                                PlayerEpisodeListRow(
                                    epNum = epNum,
                                    episode = epObj,
                                    fallbackThumb = state.anime?.banner ?: state.anime?.poster,
                                    isCurrent = isCurrent,
                                    onClick = { playerViewModel.selectEpisode(epNum) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerEpisodeListRow(
    epNum: Int,
    episode: AnimeEpisode?,
    fallbackThumb: String?,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val thumb = episode?.thumbnail?.takeIf { it.isNotBlank() } ?: fallbackThumb
    val epTitle = episode?.title?.takeIf { it.isNotBlank() && !it.equals("Episode $epNum", ignoreCase = true) }
    val headerLabel = if (epTitle != null) "EP $epNum · $epTitle" else "Episode $epNum"

    val (canonLabel, canonColor) = when {
        episode?.isFiller == true || episode?.canonType.equals("filler", ignoreCase = true) ->
            "FILLER" to SevenAnimeFiller
        episode?.isMixed == true || episode?.canonType.equals("mixed", ignoreCase = true) ->
            "MIXED" to SevenAnimeWarning
        else -> "CANON" to SevenAnimeSuccess
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.02f,
                onClick = onClick
            )
            .liquidGlassSurface(
                shape = RoundedCornerShape(14.dp),
                accentSelected = isCurrent
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SevenAnimeSurfaceVariant)
                .border(0.75.dp, SevenAnimeGlassBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!thumb.isNullOrBlank()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = headerLabel,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = "$epNum",
                    color = SevenAnimePrimaryLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Playing",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headerLabel,
                color = if (isCurrent) Color.White else SevenAnimeTextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(canonColor.copy(alpha = 0.16f))
                        .border(0.75.dp, canonColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = canonLabel,
                        color = canonColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                episode?.durationMinutes?.takeIf { it > 0 }?.let { mins ->
                    Text(
                        text = "${mins}m",
                        color = SevenAnimeTextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SevenAnimePrimary.copy(alpha = 0.28f))
                            .border(0.75.dp, SevenAnimePrimaryLight, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PLAYING",
                            color = SevenAnimePrimaryLight,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerIconBtn(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    onClick: () -> Unit
) {
    SevenAnimeGlassIconButton(
        icon = icon,
        contentDescription = desc,
        enabled = enabled,
        size = size,
        iconSize = size * 0.52f,
        onClick = onClick,
    )
}

@Composable
private fun PlayerSettingsDialog(
    playbackSpeed: Float,
    ambientLight: Boolean,
    autoSkip: Boolean,
    autoNext: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleAmbientLight: (Boolean) -> Unit,
    onToggleAutoSkip: (Boolean) -> Unit,
    onToggleAutoNext: (Boolean) -> Unit,
    onOpenTracks: () -> Unit,
    onDismiss: () -> Unit
) {
    var speedMenuExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .sevenAnimeGlass(
                        shape = RoundedCornerShape(20.dp),
                        variant = SevenAnimeGlassVariant.REGULAR,
                        useBackdropRefraction = false,
                    ),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Player Settings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SevenAnimeTextPrimary
                    )

                    // Ambient Light Mode Toggle (Persisted in Jetpack DataStore)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(12.dp),
                                onClick = { onToggleAmbientLight(!ambientLight) }
                            )
                            .background(SevenAnimeSurfaceVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ambient Light Mode", color = SevenAnimeTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Dynamic glow sampled from video frames", color = SevenAnimeTextSecondary, fontSize = 11.5.sp)
                        }
                        SevenAnimeGlassSwitch(
                            checked = ambientLight,
                            onCheckedChange = onToggleAmbientLight,
                            useBackdropRefraction = false,
                        )
                    }

                    // Auto-Skip Intro & Outro Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(12.dp),
                                onClick = { onToggleAutoSkip(!autoSkip) }
                            )
                            .background(SevenAnimeSurfaceVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Skip Intro & Outro", color = SevenAnimeTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Skip OP/ED windows automatically", color = SevenAnimeTextSecondary, fontSize = 11.5.sp)
                        }
                        SevenAnimeGlassSwitch(
                            checked = autoSkip,
                            onCheckedChange = onToggleAutoSkip,
                            useBackdropRefraction = false,
                        )
                    }

                    // Autoplay Next Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(12.dp),
                                onClick = { onToggleAutoNext(!autoNext) }
                            )
                            .background(SevenAnimeSurfaceVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Autoplay Next Episode", color = SevenAnimeTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        SevenAnimeGlassSwitch(
                            checked = autoNext,
                            onCheckedChange = onToggleAutoNext,
                            useBackdropRefraction = false,
                        )
                    }

                    // Speed Liquid Glass Dropdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Playback Speed", color = SevenAnimeTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Box {
                            SevenAnimeGlassDropdownTrigger(
                                label = "${playbackSpeed}x",
                                isExpanded = speedMenuExpanded,
                                isSelectedHighlight = playbackSpeed != 1.0f,
                                onClick = { speedMenuExpanded = !speedMenuExpanded },
                            )
                            SevenAnimeGlassDropdownMenu(
                                expanded = speedMenuExpanded,
                                onDismissRequest = { speedMenuExpanded = false },
                                options = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).map { spd ->
                                    SevenAnimeGlassDropdownOption(spd, "${spd}x")
                                },
                                selectedValue = playbackSpeed,
                                onSelect = { onSelectSpeed(it.value) },
                                minWidth = 132.dp,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChipPill(
                            label = "Audio & Subtitles",
                            selected = false,
                            onClick = onOpenTracks
                        )
                        FilterChipPill(
                            label = "Close",
                            selected = true,
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerTracksDialog(
    audioTracks: List<ExoTrackOption>,
    subtitleTracks: List<ExoTrackOption>,
    serverLanguages: List<com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto>,
    selectedServerLang: String?,
    currentServer: String,
    currentAudioMode: String,
    onSelectExoTrack: (ExoTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSwitchAudioMode: (String) -> Unit,
    onSelectServer2Lang: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .sevenAnimeGlass(
                        shape = RoundedCornerShape(20.dp),
                        variant = SevenAnimeGlassVariant.REGULAR,
                        useBackdropRefraction = false,
                    ),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
            ) {
            LazyColumn(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Audio & Subtitles",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SevenAnimeTextPrimary
                    )
                }

                item {
                    Text("Stream Audio", color = SevenAnimeTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (currentServer == "server2" && serverLanguages.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(serverLanguages) { lang ->
                                FilterChipPill(
                                    label = lang.label,
                                    selected = (selectedServerLang ?: "hin").equals(lang.code, true),
                                    onClick = { onSelectServer2Lang(lang.code) }
                                )
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChipPill(
                                label = "SUB",
                                selected = currentAudioMode == "sub",
                                onClick = { onSwitchAudioMode("sub") }
                            )
                            FilterChipPill(
                                label = "DUB",
                                selected = currentAudioMode == "dub",
                                onClick = { onSwitchAudioMode("dub") }
                            )
                        }
                    }
                }

                if (audioTracks.isNotEmpty()) {
                    item {
                        Text("Embedded Audio Tracks", color = SevenAnimeTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    items(audioTracks) { track ->
                        FilterChipPill(
                            label = track.label,
                            selected = track.selected,
                            onClick = {
                                onSelectExoTrack(track)
                                onDismiss()
                            }
                        )
                    }
                }

                item {
                    Text("Subtitles", color = SevenAnimeTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    FilterChipPill(
                        label = "Off",
                        selected = subtitleTracks.none { it.selected },
                        onClick = {
                            onDisableSubtitles()
                            onDismiss()
                        }
                    )
                }

                items(subtitleTracks) { track ->
                    FilterChipPill(
                        label = track.label,
                        selected = track.selected,
                        onClick = {
                            onSelectExoTrack(track)
                            onDismiss()
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    FilterChipPill(label = "Done", selected = true, onClick = onDismiss)
                }
            }
        }
        }
    }
}

internal fun formatConciseEpisodeLabel(episodeNumber: Int, rawTitle: String?): String {
    val ep = episodeNumber.coerceAtLeast(1)
    val cleaned = rawTitle?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
    val genericRegex = Regex("^(?:episode|ep\\.?)\\s*\\d+\\s*[:.\\-–—]?$", RegexOption.IGNORE_CASE)
    val unavailableRegex = Regex("^(?:tba|tbd|unknown|untitled|n/a)$", RegexOption.IGNORE_CASE)
    if (cleaned.isBlank() || unavailableRegex.matches(cleaned) || genericRegex.matches(cleaned)) {
        return "Episode $ep"
    }
    val prefixedRegex = Regex("^(?:(?:episode|ep\\.?)\\s*)?$ep(?:$|\\s|[.:\\-–—·])", RegexOption.IGNORE_CASE)
    return if (prefixedRegex.containsMatchIn(cleaned)) cleaned else "$ep $cleaned"
}

private fun formatDuration(totalSec: Long): String {
    val safe = totalSec.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}

@Composable
private fun AmbientLightGlowLayer(
    palette: AmbientPaletteColors,
    alphaScale: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val leftRadius = (w * 0.72f).coerceAtLeast(h)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to palette.secondary.copy(alpha = alphaScale * 0.95f),
                    0.48f to palette.secondary.copy(alpha = alphaScale * 0.40f),
                    1.0f to Color.Transparent,
                ),
                center = Offset(w * 0.18f, h * 0.42f),
                radius = leftRadius,
            ),
            radius = leftRadius,
            center = Offset(w * 0.18f, h * 0.42f),
        )

        val centerRadius = (w * 0.78f).coerceAtLeast(h * 1.15f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to palette.primary.copy(alpha = alphaScale),
                    0.50f to palette.primary.copy(alpha = alphaScale * 0.38f),
                    1.0f to Color.Transparent,
                ),
                center = Offset(w * 0.50f, h * 0.52f),
                radius = centerRadius,
            ),
            radius = centerRadius,
            center = Offset(w * 0.50f, h * 0.52f),
        )

        val rightRadius = (w * 0.72f).coerceAtLeast(h)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to palette.tertiary.copy(alpha = alphaScale * 0.95f),
                    0.48f to palette.tertiary.copy(alpha = alphaScale * 0.38f),
                    1.0f to Color.Transparent,
                ),
                center = Offset(w * 0.82f, h * 0.46f),
                radius = rightRadius,
            ),
            radius = rightRadius,
            center = Offset(w * 0.82f, h * 0.46f),
        )
    }
}

@Composable
private fun TvFullscreenEpisodesDrawer(
    totalEpisodes: Int,
    currentEpisodeNumber: Int,
    episodeMap: Map<Int, AnimeEpisode>,
    fallbackThumb: String?,
    selectedEpPage: Int,
    episodesPerPage: Int,
    onSelectPage: (Int) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val pageStart = selectedEpPage * episodesPerPage + 1
    val pageEnd = ((selectedEpPage + 1) * episodesPerPage).coerceAtMost(totalEpisodes)
    val totalPages = (totalEpisodes + episodesPerPage - 1) / episodesPerPage
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { closeFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .width(340.dp)
            .fillMaxHeight()
            .padding(vertical = 24.dp, horizontal = 20.dp)
            .sevenAnimeGlass(
                shape = RoundedCornerShape(22.dp),
                variant = SevenAnimeGlassVariant.REGULAR,
                tintColor = Color(0xD8111320),
                useBackdropRefraction = false,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Episodes ($totalEpisodes)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SevenAnimeTextPrimary,
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .focusRequester(closeFocusRequester)
                    .tvFocusableClickable(shape = CircleShape, onClick = onDismiss)
                    .liquidGlassSurface(shape = CircleShape, useBackdropRefraction = false),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Episodes",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        if (totalPages > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(totalPages) { idx ->
                    val s = idx * episodesPerPage + 1
                    val e = ((idx + 1) * episodesPerPage).coerceAtMost(totalEpisodes)
                    FilterChipPill(
                        label = "$s–$e",
                        selected = idx == selectedEpPage,
                        onClick = { onSelectPage(idx) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items((pageStart..pageEnd).toList()) { epNum ->
                val epObj = episodeMap[epNum]
                PlayerEpisodeListRow(
                    epNum = epNum,
                    episode = epObj,
                    fallbackThumb = fallbackThumb,
                    isCurrent = epNum == currentEpisodeNumber,
                    onClick = { onSelectEpisode(epNum) },
                )
            }
        }
    }
}
