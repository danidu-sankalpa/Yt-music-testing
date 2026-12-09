package com.danidu.ytmusictesting

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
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

/**
 * One surface that is both the mini player and the full Now Playing screen.
 * `expansion` goes 0 (mini pill) to 1 (full screen); drag it or tap the mini player.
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
    val accent by animateColorAsState(vm.accent, tween(700), label = "playerAccent")

    val showMini by remember { derivedStateOf { expansion.value < 0.3f } }
    val showFull by remember { derivedStateOf { expansion.value > 0.02f } }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        val miniPx = with(density) { MiniHeight.toPx() }
        val marginPx = with(density) { MiniSideMargin.toPx() }
        val bottomPx = with(density) { miniBottomMargin.toPx() }
        val cornerPx = with(density) { 30.dp.toPx() }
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
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(accent, Ink.Black)),
                        alpha = expansion.value.coerceIn(0f, 1f),
                    )
                }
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
        }
    }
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
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Art(vm.currentArtwork, Modifier.size(44.dp), RoundedCornerShape(12.dp))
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
            IconButton(onClick = vm::togglePlay) {
                Icon(
                    imageVector = if (vm.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (vm.playing) "Pause" else "Play",
                    tint = Ink.Cream,
                )
            }
            IconButton(onClick = vm::next, enabled = vm.hasNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Ink.Cream)
            }
        }
        val fraction = (vm.positionMs.toFloat() / vm.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp)
                .fillMaxWidth(fraction)
                .height(2.dp)
                .background(Ink.Sage),
        )
    }
}

@Composable
private fun FullPlayer(
    vm: PlayerViewModel,
    onCollapse: () -> Unit,
    onQueue: () -> Unit,
    onSleep: () -> Unit,
    onMenu: (Song) -> Unit,
) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    var showLyrics by remember { mutableStateOf(false) }
    val duration = vm.durationMs.coerceAtLeast(1L)
    val progress = scrub ?: (vm.positionMs.toFloat() / duration).coerceIn(0f, 1f)

    val liked = vm.currentId?.let { it in vm.likedIds } ?: false
    val likeScale by animateFloatAsState(
        targetValue = if (liked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 400f),
        label = "likeScale",
    )
    val artScale by animateFloatAsState(
        targetValue = if (vm.playing) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "artScale",
    )

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // top bar
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCollapse) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = Ink.Cream)
            }
            Text(
                "NOW PLAYING",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = Ink.Muted,
            )
            IconButton(onClick = { vm.currentSong?.let(onMenu) }) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = Ink.Cream)
            }
        }

        // artwork and lyrics share this space and cross-fade
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = showLyrics, label = "artOrLyrics") { lyricsOpen ->
                if (lyricsOpen) {
                    LyricsView(vm, Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Art(
                            vm.currentArtwork,
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    scaleX = artScale
                                    scaleY = artScale
                                },
                            RoundedCornerShape(28.dp),
                        )
                    }
                }
            }
        }

        // title + like
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    vm.currentTitle ?: "",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Ink.Cream,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    vm.currentArtist ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Ink.Sage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { vm.currentSong?.let { vm.toggleLike(it) } }) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (liked) Ink.Gold else Ink.Cream,
                    modifier = Modifier.graphicsLayer {
                        scaleX = likeScale
                        scaleY = likeScale
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // seek bar
        Slider(
            value = progress,
            onValueChange = { scrub = it },
            onValueChangeFinished = {
                scrub?.let { vm.seekTo((it * duration).toLong()) }
                scrub = null
            },
            colors = SliderDefaults.colors(
                thumbColor = Ink.Cream,
                activeTrackColor = Ink.Cream,
                inactiveTrackColor = Color(0x33FFFFFF),
            ),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatTime((progress * duration).toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = Ink.Muted,
            )
            vm.audioInfo?.let { info ->
                Text(
                    info,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.Muted,
                    modifier = Modifier
                        .border(1.dp, Ink.Hairline, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            Text(
                formatTime(vm.durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = Ink.Muted,
            )
        }

        Spacer(Modifier.height(12.dp))

        // transport controls
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = vm::toggleShuffle) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (vm.shuffle) Ink.Sage else Ink.Muted,
                )
            }
            IconButton(onClick = vm::previous, enabled = vm.hasPrevious, modifier = Modifier.size(56.dp)) {
                Icon(
                    Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = Ink.Cream,
                    modifier = Modifier.size(34.dp),
                )
            }
            Box(
                Modifier
                    .size(76.dp)
                    .background(Ink.Cream, CircleShape)
                    .clickable(onClick = vm::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                if (vm.buffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = Ink.Black,
                        strokeWidth = 3.dp,
                    )
                } else {
                    Crossfade(targetState = vm.playing, label = "playPause") { isPlaying ->
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Ink.Black,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
            IconButton(onClick = vm::next, enabled = vm.hasNext, modifier = Modifier.size(56.dp)) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Ink.Cream,
                    modifier = Modifier.size(34.dp),
                )
            }
            IconButton(onClick = vm::cycleRepeat) {
                Icon(
                    imageVector = if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (vm.repeatMode == Player.REPEAT_MODE_OFF) Ink.Muted else Ink.Sage,
                )
            }
        }

        vm.playerError?.let { error ->
            Spacer(Modifier.height(8.dp))
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(16.dp))

        // bottom pills
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BottomPill(
                icon = Icons.Rounded.Bedtime,
                label = vm.sleepRemainingMs?.let { formatTime(it) } ?: "Sleep",
                highlighted = vm.sleepEndsAt != null,
                onClick = onSleep,
            )
            BottomPill(
                icon = Icons.Rounded.FormatQuote,
                label = "Lyrics",
                highlighted = showLyrics,
                onClick = { showLyrics = !showLyrics },
            )
            BottomPill(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Up next",
                highlighted = false,
                onClick = onQueue,
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BottomPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .background(Color(0x1AFFFFFF), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (highlighted) Ink.Gold else Ink.Cream,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = if (highlighted) Ink.Gold else Ink.Cream,
            fontWeight = FontWeight.Medium,
        )
    }
}
