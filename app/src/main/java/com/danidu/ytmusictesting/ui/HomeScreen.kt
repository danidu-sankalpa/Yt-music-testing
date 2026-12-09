package com.danidu.ytmusictesting

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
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
                    Text(
                        "YT MUSIC TESTING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink.Muted,
                    )
                    Spacer(Modifier.height(4.dp))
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
                    HeroCard(
                        song = heroSongs.first(),
                        label = if (vm.recent.isNotEmpty()) "CONTINUE LISTENING" else "PICKED FOR YOU",
                        onClick = { vm.playSongs(heroSongs, 0) },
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
private fun HeroCard(song: Song, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .aspectRatio(1.5f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
    ) {
        Art(song.thumbnailUrl, Modifier.fillMaxSize(), RoundedCornerShape(28.dp))
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE050605)))),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 20.dp, end = 84.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Ink.Cream.copy(alpha = 0.7f))
            Spacer(Modifier.height(6.dp))
            Text(
                song.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Ink.Cream,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = Ink.Gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .size(52.dp)
                .border(1.dp, Ink.Cream, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Ink.Cream)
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
                            .clip(RoundedCornerShape(18.dp))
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
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Art(song.thumbnailUrl, Modifier.size(150.dp), RoundedCornerShape(18.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            song.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = if (active) Ink.Sage else Ink.Cream,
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
