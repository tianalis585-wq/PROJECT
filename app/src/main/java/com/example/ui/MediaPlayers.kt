package com.example.ui

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.system.AssetPackDownloader
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid

@OptIn(UnstableApi::class)
@Composable
fun VideoBannerSurface(
    videoUrl: String,
    isCurrentPage: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isMuted by remember(videoUrl) { mutableStateOf(true) }
    val resolvedUri by produceState<String?>(initialValue = null, videoUrl) {
        value = AssetPackDownloader.resolveMediaUri(context, videoUrl)
    }

    val mediaUri = resolvedUri ?: return
    val exoPlayer = remember(context, mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mediaUri))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            prepare()
        }
    }

    LaunchedEffect(exoPlayer, isCurrentPage) {
        exoPlayer.playWhenReady = isCurrentPage
        if (!isCurrentPage) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    val currentIsCurrentPage by androidx.compose.runtime.rememberUpdatedState(isCurrentPage)

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (currentIsCurrentPage) exoPlayer.play()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Floating Liquid Glass Video Badge & Mute Control
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassBadge(borderColor = VioletVivid.copy(alpha = 0.6f)) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = CyanElectric,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "VIDEO",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }

            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.58f))
            ) {
                Icon(
                    imageVector = if (isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = if (isMuted) "Bunyikan Video" else "Bisukan Video",
                    tint = if (isMuted) TextSecondary else CyanElectric,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun BackgroundSoundEffect(
    bgmUrl: String,
    bgmEnabled: Boolean,
    isUserMuted: Boolean
) {
    val active = bgmEnabled && bgmUrl.isNotBlank()
    if (!active) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resolvedUri by produceState<String?>(initialValue = null, bgmUrl) {
        value = AssetPackDownloader.resolveMediaUri(context, bgmUrl)
    }

    val mediaUri = resolvedUri ?: return
    val audioPlayer = remember(context, mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mediaUri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }

    val currentShouldPlay by androidx.compose.runtime.rememberUpdatedState(bgmEnabled && !isUserMuted)

    LaunchedEffect(audioPlayer, isUserMuted, bgmEnabled) {
        audioPlayer.volume = if (isUserMuted) 0f else 0.75f
        audioPlayer.playWhenReady = currentShouldPlay
        if (currentShouldPlay) {
            audioPlayer.play()
        } else {
            audioPlayer.pause()
        }
    }

    DisposableEffect(lifecycleOwner, audioPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioPlayer.pause()
                Lifecycle.Event.ON_RESUME -> {
                    if (currentShouldPlay) {
                        audioPlayer.play()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioPlayer.release()
        }
    }
}

@Composable
fun SoundControlChip(
    bgmTitle: String,
    bgmEnabled: Boolean,
    bgmUrl: String,
    isUserMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!bgmEnabled || bgmUrl.isBlank()) return

    val active = !isUserMuted
    val eqAnim = rememberInfiniteTransition(label = "bgm_eq")
    val eqScale by eqAnim.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_scale"
    )
    LiquidGlassBadge(
        borderColor = if (active) CyanElectric.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onToggleMute)
    ) {
        Icon(
            imageVector = if (active) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = if (active) "Matikan Suara Latar" else "Nyalakan Suara Latar",
            tint = if (active) CyanElectric else TextSecondary,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer {
                    if (active) {
                        scaleX = eqScale
                        scaleY = eqScale
                    }
                }
        )
        Text(
            text = bgmTitle.ifBlank { if (active) "BGM ON" else "BGM OFF" },
            style = MaterialTheme.typography.labelSmall,
            color = if (active) TextPrimary else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun IntroVideoSplashOverlay(
    videoUrl: String,
    durationSec: Long,
    betaTag: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isMuted by remember { mutableStateOf(false) }
    var isFadingOut by remember { mutableStateOf(false) }
    var isVideoReady by remember { mutableStateOf(false) }

    val resolvedUri by produceState<String?>(initialValue = null, videoUrl) {
        val resolved = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
            AssetPackDownloader.resolveMediaUri(context, videoUrl)
        }
        value = resolved
        if (resolved.isNullOrBlank()) {
            isFadingOut = true
        }
    }

    val containerAlpha by animateFloatAsState(
        targetValue = if (isFadingOut) 0f else 1f,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        label = "intro_splash_alpha"
    )
    val containerScale by animateFloatAsState(
        targetValue = if (isFadingOut) 1.05f else 1f,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        label = "intro_splash_scale"
    )

    LaunchedEffect(isFadingOut) {
        if (isFadingOut) {
            kotlinx.coroutines.delay(1080L)
            onFinished()
        }
    }

    LaunchedEffect(resolvedUri, durationSec) {
        if (resolvedUri.isNullOrBlank()) return@LaunchedEffect
        val targetMs = durationSec.coerceIn(2L, 15L) * 1000L
        kotlinx.coroutines.delay(targetMs + 700L)
        isFadingOut = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = containerAlpha
                scaleX = containerScale
                scaleY = containerScale
            }
            .background(ObsidianVoid)
    ) {
        val mediaUri = resolvedUri
        if (!mediaUri.isNullOrBlank()) {
            val exoPlayer = remember(context, mediaUri) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(mediaUri))
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = if (isMuted) 0f else 0.85f
                    prepare()
                    playWhenReady = true
                }
            }

            LaunchedEffect(exoPlayer, isMuted) {
                exoPlayer.volume = if (isMuted) 0f else 0.85f
            }

            DisposableEffect(lifecycleOwner, exoPlayer) {
                val playerListener = object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        isVideoReady = true
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            isVideoReady = true
                        } else if (playbackState == Player.STATE_ENDED) {
                            isFadingOut = true
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        isFadingOut = true
                    }
                }
                val lifecycleObserver = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                        Lifecycle.Event.ON_RESUME -> if (!isFadingOut) exoPlayer.play()
                        else -> {}
                    }
                }
                exoPlayer.addListener(playerListener)
                lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
                onDispose {
                    exoPlayer.removeListener(playerListener)
                    lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                    exoPlayer.release()
                }
            }

            val videoFrameAlpha by animateFloatAsState(
                targetValue = if (isVideoReady) 1f else 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                label = "intro_video_ready_alpha"
            )

            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoFrameAlpha }
            )
        }

        if (!isVideoReady && !isFadingOut) {
            CircularProgressIndicator(
                color = CyanElectric,
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .size(34.dp)
                    .align(Alignment.Center)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = if (isMuted) "Nyalakan Suara" else "Bisukan Suara",
                    tint = if (isMuted) TextSecondary else CyanElectric,
                    modifier = Modifier.size(18.dp)
                )
            }

            LiquidGlassBadge(
                borderColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { isFadingOut = true }
            ) {
                Text(
                    text = "Lewati",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassBadge(
                borderColor = CyanElectric.copy(alpha = 0.48f),
                cornerRadius = 18.dp
            ) {
                Text(
                    text = "DilzzXy XIT • ${betaTag.ifBlank { "PATCH" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
            LinearProgressIndicator(
                color = CyanElectric,
                trackColor = Color.White.copy(alpha = 0.15f),
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

