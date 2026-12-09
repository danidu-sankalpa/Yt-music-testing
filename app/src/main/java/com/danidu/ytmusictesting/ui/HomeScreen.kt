package com.danidu.ytmusictesting

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalTime

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
fun HomeScreen(vm: PlayerViewModel, onMenu: (Song) -> Unit, bottomPad: Dp) {
    val accent by animateColorAsState(vm.accent, tween(800), label = "homeAccent")

    Box(Modifier.fillMaxSize()) {
        // the whole page is tinted by the colour of what is playing
        Box(
            Modifier
                .fillMaxWidth()
                .height(460.dp)
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.6f), Color.Transparent))),
        )

        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Image(
                        painterResource(R.drawable.megha_wordmark),
                        contentDescription = "Megha",
                        modifier = Modifier
                            .height(30.dp)
                            .aspectRatio(3.316f),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Ink.Cream,
                    )
                }
            }

            val firstShelf = vm.shelves.firstOrNull { it.songs.isNotEmpty() }
            val heroSongs = if (vm.recent.isNotEmpty()) vm.recent else firstShelf?.songs.orEmpty()
            if (heroSongs.isNotEmpty()) {
                item {
                    TopPicks(
                        songs = heroSongs.take(8),
                        title = if (vm.recent.isNotEmpty()) "Continue listening" else "Top picks",
                        onPlay = { index -> vm.playSongs(heroSongs.take(8), index) },
                    )
                }
            }

            if (vm.recent.isNotEmpty()) {
                item {
                    ShelfRow(
                        title = "Recently played",
                        subtitle = null,
                        songs = vm.recent,
                        loading = false,
                        vm = vm,
                        onMenu = onMenu,
                    )
                }
            }

            vm.shelves.forEach { shelf ->
                // hide a shelf that finished loading but found nothing
                if (shelf.loading || shelf.songs.isNotEmpty()) {
                    item {
                        ShelfRow(shelf.title, shelf.subtitle, shelf.songs, shelf.loading, vm, onMenu)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPicks(songs: List<Song>, title: String, onPlay: (Int) -> Unit) {
    val pagerState = rememberPagerState { songs.size }
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = Ink.Cream,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(12.dp))
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 36.dp),
            pageSpacing = 12.dp,
        ) { page ->
            val song = songs[page]
            Box(
                Modifier
                    .graphicsLayer {
                        val offset = abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            .coerceIn(0f, 1f)
                        val s = lerp(1f, 0.9f, offset)
                        scaleX = s
                        scaleY = s
                        alpha = lerp(1f, 0.55f, offset)
                    }
                    .fillMaxWidth()
                    .aspectRatio(0.88f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onPlay(page) },
            ) {
                Art(song.thumbnailUrl, Modifier.fillMaxSize(), RoundedCornerShape(24.dp))
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE050605)))),
                )
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp, bottom = 18.dp, end = 82.dp),
                ) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink.Cream,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink.Cream.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 18.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Ink.Mint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Ink.Black)
                }
            }
        }
    }
}

@Composable
private fun ShelfRow(
    title: String,
    subtitle: String?,
    songs: List<Song>,
    loading: Boolean,
    vm: PlayerViewModel,
    onMenu: (Song) -> Unit,
) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = Ink.Cream,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Ink.Muted,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        Spacer(Modifier.height(12.dp))

        if (loading) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(3) {
                    Box(
                        Modifier
                            .size(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pulse(),
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(songs) { index, song ->
                    SongCard(
                        song = song,
                        active = song.id == vm.currentId,
                        onClick = { vm.playSongs(songs, index) },
                        onLongClick = { onMenu(song) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongCard(song: Song, active: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(
        Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Art(song.thumbnailUrl, Modifier.size(150.dp), RoundedCornerShape(12.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            song.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = if (active) Ink.Mint else Ink.Cream,
        )
        Text(
            song.artist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = Ink.Muted,
        )
    }
}
