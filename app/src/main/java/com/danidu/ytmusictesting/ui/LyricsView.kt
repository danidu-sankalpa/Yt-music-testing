package com.danidu.ytmusictesting

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Lyrics that follow the song: the current line is bright, the rest are dim. */
@Composable
fun LyricsView(vm: PlayerViewModel, modifier: Modifier = Modifier) {
    val lyrics = vm.lyrics
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            vm.lyricsLoading -> CircularProgressIndicator(color = Ink.Sage)

            lyrics == null || lyrics.lines.isEmpty() -> Text(
                "No lyrics found for this song",
                color = Ink.Muted,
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
            listState.animateScrollToItem(activeIndex, -with(density) { 90.dp.roundToPx() })
        }
    }

    LazyColumn(
        modifier,
        state = listState,
        contentPadding = PaddingValues(vertical = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val color by animateColorAsState(
                targetValue = when {
                    !lyrics.synced -> Ink.Cream.copy(alpha = 0.85f)
                    index == activeIndex -> Ink.Cream
                    else -> Ink.Cream.copy(alpha = 0.32f)
                },
                animationSpec = tween(300),
                label = "lyricColor",
            )
            Text(
                text = line.text.ifBlank { "♪" },
                color = color,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = lyrics.synced,
                    ) { vm.seekTo(line.timeMs) },
            )
        }
    }
}
