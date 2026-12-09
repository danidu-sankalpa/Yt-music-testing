package com.danidu.ytmusictesting

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/** Big bold lyrics that follow the song. The current line is sharp, the rest are dim and blurred. */
@Composable
fun LyricsView(vm: PlayerViewModel, modifier: Modifier = Modifier) {
    val lyrics = vm.lyrics
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            vm.lyricsLoading -> CircularProgressIndicator(color = Ink.Cream)

            lyrics == null || lyrics.lines.isEmpty() -> Text(
                "No lyrics found for this song",
                color = Ink.Cream.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )

            else -> LyricLines(vm, lyrics, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun LyricLines(vm: PlayerViewModel, lyrics: Lyrics, modifier: Modifier) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    val activeIndex by remember(lyrics) {
        derivedStateOf {
            if (lyrics.synced) {
                val position = vm.positionMs + 250
                lyrics.lines.indexOfLast { it.timeMs <= position }
            } else {
                -1
            }
        }
    }

    LaunchedEffect(lyrics) { listState.scrollToItem(0) }
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem(activeIndex, -with(density) { 70.dp.roundToPx() })
        }
    }

    LazyColumn(
        modifier,
        state = listState,
        contentPadding = PaddingValues(top = 24.dp, bottom = 240.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val synced = lyrics.synced
            val isActive = index == activeIndex
            val distance = if (synced && activeIndex >= 0) abs(index - activeIndex) else 0

            val textAlpha by animateFloatAsState(
                targetValue = when {
                    !synced -> 0.9f
                    isActive -> 1f
                    else -> 0.4f
                },
                animationSpec = tween(350),
                label = "lyricAlpha",
            )
            val textScale by animateFloatAsState(
                targetValue = if (!synced || isActive) 1f else 0.92f,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "lyricScale",
            )
            val blurRadius by animateDpAsState(
                targetValue = (distance.coerceAtMost(4) * 1.5f).dp,
                animationSpec = tween(350),
                label = "lyricBlur",
            )

            Text(
                text = line.text.ifBlank { "♪" },
                color = Ink.Cream,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    lineHeight = 37.sp,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .blur(radius = blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .graphicsLayer {
                        alpha = textAlpha
                        scaleX = textScale
                        scaleY = textScale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = synced,
                    ) { vm.seekTo(line.timeMs) },
            )
        }
    }
}
