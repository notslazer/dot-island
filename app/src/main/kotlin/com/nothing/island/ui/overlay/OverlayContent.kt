package com.nothing.island.ui.overlay

import android.graphics.Bitmap
import android.media.session.MediaController
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nothing.island.service.MediaState
import com.nothing.island.ui.theme.LocalNothingTypography
import com.nothing.island.ui.theme.NothingBlack
import com.nothing.island.ui.theme.NothingBorder
import com.nothing.island.ui.theme.NothingNeutral
import com.nothing.island.ui.theme.NothingRed
import com.nothing.island.ui.theme.NothingSurfaceContainer
import com.nothing.island.ui.theme.NothingSurfaceContainerHigh
import com.nothing.island.ui.theme.NothingSurfaceContainerHighest
import com.nothing.island.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun OverlayContent(
    mediaState: MediaState,
    controller: MediaController?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    cutoutPaddingPx: Int,
    modifier: Modifier = Modifier,
) {
    // 120Hz-tuned spring physics for smooth, snappy island morphing
    val containerCorner by animateDpAsState(
        targetValue = if (isExpanded) 28.dp else 999.dp,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 450f,
        ),
        label = "islandCorner",
    )

    val containerWidth by animateDpAsState(
        targetValue = if (isExpanded) 358.dp else 156.dp,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = 420f,
        ),
        label = "islandWidth",
    )

    Surface(
        modifier = modifier.width(containerWidth),
        shape = RoundedCornerShape(containerCorner),
        color = NothingBlack,
        border = BorderStroke(1.dp, NothingBorder),
        shadowElevation = 0.dp,
    ) {
        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = {
                (fadeIn(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                ) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                )) togetherWith (fadeOut(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                ) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = spring(stiffness = 500f),
                ))
            },
            label = "islandStateTransition",
        ) { expanded ->
            if (expanded) {
                ExpandedMusicIsland(
                    mediaState = mediaState,
                    controller = controller,
                    onCollapse = onToggleExpand,
                )
            } else {
                CompactMusicPill(
                    mediaState = mediaState,
                    controller = controller,
                    cutoutPaddingPx = cutoutPaddingPx,
                    onExpand = onToggleExpand,
                )
            }
        }
    }
}

@Composable
fun CompactMusicPill(
    mediaState: MediaState,
    controller: MediaController?,
    cutoutPaddingPx: Int,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val cutoutGapDp = with(density) { cutoutPaddingPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Center: Punch-hole camera cutout zone (Nothing Phone 3a Pro)
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(NothingBlack),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(NothingSurfaceContainerHigh),
            )
        }

        // Split pill into two full-height clickable halves so taps extend below the status bar strip
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Entire Left Half: Album art + left side of camera cutout -> tap to expand
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { onExpand() },
                        )
                    }
                    .padding(start = 10.dp, end = 10.dp + cutoutGapDp / 2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                AlbumArtThumbnail(
                    bitmap = mediaState.albumArtBitmap,
                    uri = mediaState.albumArtUri,
                    size = 24.dp,
                    cornerRadius = 6.dp,
                )
            }

            // Entire Right Half: Right side of camera cutout + 5x5 visualizer -> single tap play/pause, double tap next
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(controller, mediaState.isPlaying) {
                        detectTapGestures(
                            onTap = {
                                controller?.transportControls?.let { controls ->
                                    if (mediaState.isPlaying) controls.pause() else controls.play()
                                }
                            },
                            onDoubleTap = {
                                controller?.transportControls?.skipToNext()
                            },
                        )
                    }
                    .padding(start = 10.dp + cutoutGapDp / 2, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                DotMatrixVisualizer(
                    isPlaying = mediaState.isPlaying,
                    dotSize = 2.5.dp,
                    dotSpacing = 2.dp,
                )
            }
        }
    }
}

@Composable
fun ExpandedMusicIsland(
    mediaState: MediaState,
    controller: MediaController?,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typo = LocalNothingTypography.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCollapse,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top camera cutout clearance indicator
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(NothingSurfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NothingSurfaceContainerHighest),
                )
            }
        }

        // Track metadata + 5x5 visualizer row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AlbumArtThumbnail(
                bitmap = mediaState.albumArtBitmap,
                uri = mediaState.albumArtUri,
                size = 52.dp,
                cornerRadius = 12.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = mediaState.title.ifBlank { "NO TRACK" },
                    style = typo.headlineSm,
                    color = NothingWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = mediaState.artist.ifBlank { "Unknown Artist" },
                    style = typo.bodyMd,
                    color = NothingNeutral,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            DotMatrixVisualizer(
                isPlaying = mediaState.isPlaying,
                dotSize = 5.dp,
                dotSpacing = 3.5.dp,
                modifier = Modifier
                    .padding(4.dp)
                    .pointerInput(controller, mediaState.isPlaying) {
                        detectTapGestures(
                            onTap = {
                                controller?.transportControls?.let { controls ->
                                    if (mediaState.isPlaying) controls.pause() else controls.play()
                                }
                            },
                            onDoubleTap = {
                                controller?.transportControls?.skipToNext()
                            },
                        )
                    },
            )
        }

        // 28-dot interactive scrubber + timestamps
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val progressRatio = if (mediaState.duration > 0L) {
                (mediaState.position.toFloat() / mediaState.duration.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            DotScrubber(
                progressRatio = progressRatio,
                onSeekRatio = { ratio ->
                    if (mediaState.duration > 0L) {
                        val targetMs = (ratio * mediaState.duration).toLong()
                        controller?.transportControls?.seekTo(targetMs)
                    }
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(mediaState.position),
                    style = typo.labelSm,
                    color = NothingNeutral,
                )
                Text(
                    text = formatDuration(mediaState.duration),
                    style = typo.labelSm,
                    color = NothingNeutral,
                )
            }
        }

        // Transport Controls: Previous, Play/Pause, Next
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { controller?.transportControls?.skipToPrevious() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = NothingWhite,
                    modifier = Modifier.size(28.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(NothingWhite)
                    .clickable {
                        controller?.transportControls?.let { controls ->
                            if (mediaState.isPlaying) controls.pause() else controls.play()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (mediaState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                    tint = NothingBlack,
                    modifier = Modifier.size(30.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { controller?.transportControls?.skipToNext() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Next track",
                    tint = NothingWhite,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun DotMatrixVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    dotSize: Dp = 2.5.dp,
    dotSpacing: Dp = 2.dp,
) {
    val cols = 5
    val rows = 5
    val levels = remember { mutableStateListOf(1, 2, 3, 2, 1) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            for (c in 0 until cols) levels[c] = 1
            return@LaunchedEffect
        }
        while (true) {
            for (c in 0 until cols) {
                levels[c] = Random.nextInt(1, 6)
            }
            delay(160L)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(dotSpacing),
    ) {
        for (r in 0 until rows) {
            val levelFromBottom = rows - r
            Row(horizontalArrangement = Arrangement.spacedBy(dotSpacing)) {
                for (c in 0 until cols) {
                    val colHeight = levels[c]
                    val dotColor = when {
                        levelFromBottom == colHeight && isPlaying && colHeight >= 4 -> NothingRed
                        levelFromBottom <= colHeight -> NothingWhite
                        else -> NothingSurfaceContainerHigh
                    }
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun DotScrubber(
    progressRatio: Float,
    onSeekRatio: (Float) -> Unit,
    totalDots: Int = 28,
) {
    val activeCount = (progressRatio * totalDots).toInt().coerceIn(0, totalDots)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    onSeekRatio((offset.x / width).coerceIn(0f, 1f))
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until totalDots) {
            val dotColor = when {
                i < activeCount - 1 -> NothingWhite
                i == (activeCount - 1).coerceAtLeast(0) && activeCount > 0 -> NothingRed
                else -> NothingSurfaceContainerHighest
            }
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}

@Composable
private fun AlbumArtThumbnail(
    bitmap: Bitmap?,
    uri: String?,
    size: Dp,
    cornerRadius: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(NothingSurfaceContainer)
            .border(1.dp, NothingBorder, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Album art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            !uri.isNullOrBlank() -> {
                AsyncImage(
                    model = uri,
                    contentDescription = "Album art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = NothingNeutral,
                    modifier = Modifier.size(size * 0.5f),
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
