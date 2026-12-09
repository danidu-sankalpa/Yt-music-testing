package com.danidu.ytmusictesting

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.media3.common.Player
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val MiniHeight = 60.dp
private val MiniSideMargin = 12.dp
private val MiniArt = 44.dp
private val MiniArtLeft = 8.dp
private val SideMargin = 28.dp
private val GrabberHeight = 40.dp
private val ThumbArt = 56.dp

/**
 * One surface that is both the mini player and the full Now Playing screen.
 * `expansion` goes 0 (mini pill) to 1 (full screen). The artwork is a single image that
 * travels between the mini player, the big cover and the small header used with lyrics.
 */
@Composable
fun PlayerSheet(
    vm: PlayerViewModel,
    expansion: Animatable<Float, AnimationVector1D>,
    miniBottomMargin: Dp,
    onQueue: () -> Unit,
    onSleep: () -> Unit,
    onMenu: (Song) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var showLyrics by remember { mutableStateOf(false) }
    val lyricsProgress = animateFloatAsState(
        targetValue = if (showLyrics) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
        label = "lyricsProgress",
    )
    val artScale by animateFloatAsState(
        targetValue = if (vm.playing) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "artScale",
    )

    val showMini by remember { derivedStateOf { expansion.value < 0.3f } }
    val showFull by remember { derivedStateOf { expansion.value > 0.02f } }
    val statusTopPx = WindowInsets.statusBars.getTop(density)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        val bigArt = minOf(maxWidth - SideMargin * 2, fullHeight * 0.36f)

        val miniPx = with(density) { MiniHeight.toPx() }
        val marginPx = with(density) { MiniSideMargin.toPx() }
        val bottomPx = with(density) { miniBottomMargin.toPx() }
        val cornerPx = with(density) { 30.dp.toPx() }
        val miniArtPx = with(density) { MiniArt.toPx() }
        val miniArtLeftPx = with(density) { MiniArtLeft.toPx() }
        val miniArtTopPx = with(density) { ((MiniHeight - MiniArt) / 2).toPx() }
        val bigArtPx = with(density) { bigArt.toPx() }
        val thumbPx = with(density) { ThumbArt.toPx() }
        val sidePx = with(density) { SideMargin.toPx() }
        val artTopPx = statusTopPx + with(density) { GrabberHeight.toPx() }
        val travelPx = (with(density) { fullHeight.toPx() } - miniPx - bottomPx).coerceAtLeast(1f)

        val settle: (Float) -> Unit = { target ->
            scope.launch {
                expansion.animateTo(
                    target,
                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                )
            }
        }

        val dragState = rememberDraggableState { delta ->
            scope.launch {
                expansion.snapTo((expansion.value - delta / travelPx).coerceIn(0f, 1f))
            }
        }

        Box(
            Modifier
                .layout { measurable, constraints ->
                    val p = expansion.value
                    val w = lerp(constraints.maxWidth - 2 * marginPx, constraints.maxWidth.toFloat(), p).roundToInt()
                    val h = lerp(miniPx, constraints.maxHeight.toFloat(), p).roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val x = (constraints.maxWidth - w) / 2
                        val y = constraints.maxHeight - h - lerp(bottomPx, 0f, p).roundToInt()
                        placeable.place(x, y)
                    }
                }
                .graphicsLayer {
                    // the spring overshoots past 1, and a negative corner radius crashes Compose
                    shape = RoundedCornerShape(lerp(cornerPx, 0f, expansion.value.coerceIn(0f, 1f)))
                    clip = true
                }
                .background(Ink.SurfaceHigh)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        val target = when {
                            velocity < -600f -> 1f
                            velocity > 600f -> 0f
                            expansion.value > 0.5f -> 1f
                            else -> 0f
                        }
                        settle(target)
                    },
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = showMini,
                    onClick = { settle(1f) },
                ),
        ) {
            if (showFull) {
                AuroraBackground(vm, expansion, Modifier.fillMaxSize())
                Box(
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .height(fullHeight)
                        .graphicsLayer {
                            alpha = ((expansion.value - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        },
                ) {
                    FullPlayer(
                        vm = vm,
                        showLyrics = showLyrics,
                        artSize = bigArt,
                        onToggleLyrics = { showLyrics = !showLyrics },
                        onCollapse = { settle(0f) },
                        onQueue = onQueue,
                        onSleep = onSleep,
                        onMenu = onMenu,
                    )
                }
            }
            if (showMini) {
                MiniRow(
                    vm = vm,
                    modifier = Modifier.graphicsLayer {
                        alpha = (1f - expansion.value * 3.3f).coerceIn(0f, 1f)
                    },
                )
            }

            // the shared artwork, drawn last so it travels above everything else
            Art(
                vm.currentArtwork,
                Modifier
                    .layout { measurable, constraints ->
                        val p = expansion.value.coerceIn(0f, 1f)
                        val lp = lyricsProgress.value.coerceIn(0f, 1f)
                        val expandedSize = lerp(bigArtPx, thumbPx, lp)
                        val size = lerp(miniArtPx, expandedSize, p).roundToInt()
                        val placeable = measurable.measure(Constraints.fixed(size, size))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            val expandedX = lerp((constraints.maxWidth - bigArtPx) / 2f, sidePx, lp)
                            val x = lerp(miniArtLeftPx, expandedX, p)
                            val y = lerp(miniArtTopPx, artTopPx, p)
                            placeable.place(x.roundToInt(), y.roundToInt())
                        }
                    }
                    .graphicsLayer {
                        val p = expansion.value.coerceIn(0f, 1f)
                        val lp = lyricsProgress.value.coerceIn(0f, 1f)
                        val s = lerp(1f, artScale, p * (1f - lp))
                        scaleX = s
                        scaleY = s
                        shadowElevation = p * 28.dp.toPx()
                        shape = RoundedCornerShape(14.dp)
                        clip = true
                    },
                RoundedCornerShape(14.dp),
            )
        }
    }
}

/** Slow drifting blobs of the artwork's colours, like Apple Music's Now Playing. */
@Composable
private fun AuroraBackground(
    vm: PlayerViewModel,
    expansion: Animatable<Float, AnimationVector1D>,
    modifier: Modifier,
) {
    val c1 by animateColorAsState(vm.accents[0], tween(900), label = "aurora1")
    val c2 by animateColorAsState(vm.accents[1], tween(900), label = "aurora2")
    val c3 by animateColorAsState(vm.accents[2], tween(900), label = "aurora3")
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )

    Box(
        modifier.drawBehind {
            val p = expansion.value.coerceIn(0f, 1f)
            val w = size.width
            val h = size.height
            drawRect(Ink.Black, alpha = p)
            drawRect(
                Brush.radialGradient(
                    colors = listOf(c1, Color.Transparent),
                    center = Offset(w * (0.15f + 0.35f * drift), h * 0.16f),
                    radius = w * 1.2f,
                ),
                alpha = p,
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(c2, Color.Transparent),
                    center = Offset(w * (0.95f - 0.4f * drift), h * (0.45f + 0.1f * drift)),
                    radius = w * 1.1f,
                ),
                alpha = p * 0.85f,
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(c3, Color.Transparent),
                    center = Offset(w * 0.3f, h * (0.95f - 0.15f * drift)),
                    radius = w * 1.2f,
                ),
                alpha = p * 0.7f,
            )
            // keep the lower half dark enough for the controls
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xCC000000)),
                    startY = h * 0.5f,
                    endY = h,
                ),
                alpha = p,
            )
        },
    )
}

@Composable
private fun MiniRow(vm: PlayerViewModel, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(MiniHeight),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = MiniArtLeft, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.size(MiniArt)) // the shared artwork sits here
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    vm.currentTitle ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Ink.Cream,
                )
                Text(
                    vm.currentArtist ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.Muted,
                )
            }
            Box(
                Modifier
                    .size(48.dp)
                    .bounceClick(onClick = vm::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (vm.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (vm.playing) "Pause" else "Play",
                    tint = Ink.Cream,
                    modifier = Modifier.size(30.dp),
                )
            }
            Box(
                Modifier
                    .size(48.dp)
                    .bounceClick(enabled = vm.hasNext, onClick = vm::next),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Ink.Cream.copy(alpha = if (vm.hasNext) 1f else 0.35f),
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        val fraction = (vm.positionMs.toFloat() / vm.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp)
                .fillMaxWidth(fraction)
                .height(2.dp)
                .background(Ink.Mint),
        )
    }
}

@Composable
private fun FullPlayer(
    vm: PlayerViewModel,
    showLyrics: Boolean,
    artSize: Dp,
    onToggleLyrics: () -> Unit,
    onCollapse: () -> Unit,
    onQueue: () -> Unit,
    onSleep: () -> Unit,
    onMenu: (Song) -> Unit,
) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    val duration = vm.durationMs.coerceAtLeast(1L)
    val progress = scrub ?: (vm.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val elapsed = (progress * duration).toLong()
    val liked = vm.currentId?.let { it in vm.likedIds } ?: false

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = SideMargin),
    ) {
        // grabber
        Box(
            Modifier
                .fillMaxWidth()
                .height(GrabberHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCollapse,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(width = 42.dp, height = 5.dp)
                    .background(Color(0x66FFFFFF), CircleShape),
            )
        }

        // the artwork floats here (see PlayerSheet); this part holds the text and lyrics
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Crossfade(targetState = showLyrics, label = "middle") { lyricsOpen ->
                if (lyricsOpen) {
                    Column(Modifier.fillMaxSize()) {
                        TitleBlock(vm, liked, startInset = ThumbArt + 14.dp, compact = true, onMenu = onMenu)
                        Spacer(Modifier.height(8.dp))
                        LyricsView(vm, Modifier.weight(1f).fillMaxWidth())
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(artSize + 24.dp))
                        TitleBlock(vm, liked, startInset = 0.dp, compact = false, onMenu = onMenu)
                    }
                }
            }
        }

        SeekBar(
            progress = progress,
            onScrub = { scrub = it },
            onSeek = { vm.seekTo((it * duration).toLong()) },
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatTime(elapsed),
                style = MaterialTheme.typography.bodySmall,
                color = Ink.Cream.copy(alpha = 0.6f),
            )
            vm.audioInfo?.let { info ->
                Text(
                    info,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.Cream.copy(alpha = 0.6f),
                    modifier = Modifier
                        .border(1.dp, Color(0x33FFFFFF), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            Text(
                "-" + formatTime(duration - elapsed),
                style = MaterialTheme.typography.bodySmall,
                color = Ink.Cream.copy(alpha = 0.6f),
            )
        }

        // transport
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(Icons.Rounded.SkipPrevious, "Previous", 46.dp, enabled = vm.hasPrevious, onClick = vm::previous)
            Box(
                Modifier
                    .size(88.dp)
                    .bounceClick(onClick = vm::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                if (vm.buffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(34.dp),
                        color = Ink.Cream,
                        strokeWidth = 3.dp,
                    )
                } else {
                    Crossfade(targetState = vm.playing, label = "playPause") { isPlaying ->
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Ink.Cream,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }
            }
            Glyph(Icons.Rounded.SkipNext, "Next", 46.dp, enabled = vm.hasNext, onClick = vm::next)
        }

        vm.playerError?.let { error ->
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // bottom icons
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomIcon(Icons.Rounded.FormatQuote, "Lyrics", active = showLyrics, onClick = onToggleLyrics)
            BottomIcon(Icons.Rounded.Bedtime, "Sleep timer", active = vm.sleepEndsAt != null, onClick = onSleep)
            BottomIcon(Icons.Rounded.Shuffle, "Shuffle", active = vm.shuffle, onClick = vm::toggleShuffle)
            BottomIcon(
                if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                "Repeat",
                active = vm.repeatMode != Player.REPEAT_MODE_OFF,
                onClick = vm::cycleRepeat,
            )
            BottomIcon(Icons.AutoMirrored.Rounded.QueueMusic, "Up next", active = false, onClick = onQueue)
        }
    }
}

@Composable
private fun TitleBlock(
    vm: PlayerViewModel,
    liked: Boolean,
    startInset: Dp,
    compact: Boolean,
    onMenu: (Song) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.height(ThumbArt) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(startInset))
        Column(Modifier.weight(1f)) {
            Text(
                vm.currentTitle ?: "",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                color = Ink.Cream,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                vm.currentArtist ?: "",
                style = MaterialTheme.typography.bodyLarge,
                color = Ink.Cream.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        val likeScale by animateFloatAsState(
            targetValue = if (liked) 1.18f else 1f,
            animationSpec = spring(dampingRatio = 0.35f, stiffness = 400f),
            label = "likeScale",
        )
        GlassIconButton(
            icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            description = "Like",
            tint = if (liked) Ink.Gold else Ink.Cream,
            modifier = Modifier.graphicsLayer {
                scaleX = likeScale
                scaleY = likeScale
            },
        ) {
            vm.currentSong?.let { vm.toggleLike(it) }
        }
        Spacer(Modifier.width(10.dp))
        GlassIconButton(Icons.Rounded.MoreHoriz, "More") {
            vm.currentSong?.let(onMenu)
        }
    }
}

@Composable
private fun Glyph(icon: ImageVector, description: String, size: Dp, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size + 24.dp)
            .bounceClick(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = Ink.Cream.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(size),
        )
    }
}

@Composable
private fun BottomIcon(icon: ImageVector, description: String, active: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        if (active) Color(0x33FFFFFF) else Color.Transparent,
        label = "bottomIconBg",
    )
    Box(
        Modifier
            .size(48.dp)
            .bounceClick(onClick = onClick)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (active) Ink.Cream else Ink.Cream.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp),
        )
    }
}
