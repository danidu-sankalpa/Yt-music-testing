package com.danidu.ytmusictesting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun LibraryScreen(
    vm: PlayerViewModel,
    onOpen: (String) -> Unit,
    onMenu: (Song) -> Unit,
    bottomPad: Dp,
) {
    var creating by remember { mutableStateOf(false) }
    if (creating) NewPlaylistDialog(onCreate = { vm.createPlaylist(it) }, onDismiss = { creating = false })

    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad),
    ) {
        item {
            Text(
                "Library",
                style = MaterialTheme.typography.headlineLarge,
                color = Ink.Cream,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        item {
            LibraryEntry(
                icon = Icons.Rounded.Favorite,
                title = "Liked songs",
                subtitle = "${vm.likedSongs.size} songs",
                tint = Ink.Gold,
                onClick = { onOpen("liked") },
            )
        }
        item {
            LibraryEntry(
                icon = Icons.Rounded.History,
                title = "History",
                subtitle = "${vm.history.size} plays",
                tint = Ink.Mint,
                onClick = { onOpen("history") },
            )
        }

        item {
            LibraryEntry(
                icon = Icons.Rounded.Add,
                title = "New playlist",
                subtitle = "Create your own",
                tint = Ink.Cream,
                onClick = { creating = true },
            )
        }
        items(vm.playlists) { pl ->
            LibraryEntry(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = pl.name,
                subtitle = "${pl.songs.size} songs",
                tint = Ink.Mint,
                onClick = { onOpen("pl:${pl.id}") },
            )
        }

        if (vm.likedSongs.isNotEmpty()) {
            item {
                Text(
                    "Recently liked",
                    style = MaterialTheme.typography.titleLarge,
                    color = Ink.Cream,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
                )
            }
            val preview = vm.likedSongs.take(5)
            itemsIndexed(preview) { index, song ->
                SongRow(
                    song = song,
                    active = song.id == vm.currentId,
                    onClick = { vm.playSongs(vm.likedSongs, index) },
                    onMenu = { onMenu(song) },
                )
            }
        }
    }
}

@Composable
private fun LibraryEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(tint, tint.copy(alpha = 0.35f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Ink.Black)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink.Cream)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Ink.Muted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Ink.Muted)
    }
}

/** A plain list page (Liked songs, History) with Play / Shuffle. */
@Composable
fun SongListScreen(
    title: String,
    subtitle: String,
    songs: List<Song>,
    vm: PlayerViewModel,
    onBack: () -> Unit,
    onMenu: (Song) -> Unit,
    bottomPad: Dp,
    onDelete: (() -> Unit)? = null,
) {
    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomPad),
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Ink.Cream)
                    }
                    Spacer(Modifier.weight(1f))
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = Ink.Muted)
                        }
                    }
                }
                Text(title, style = MaterialTheme.typography.headlineLarge, color = Ink.Cream)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Ink.Muted)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                    ActionPill("Play", Icons.Rounded.PlayArrow, filled = true, modifier = Modifier.weight(1f)) {
                        vm.playSongs(songs, 0)
                    }
                    ActionPill("Shuffle", Icons.Rounded.Shuffle, filled = false, modifier = Modifier.weight(1f)) {
                        vm.playSongs(songs.shuffled(), 0)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        if (songs.isEmpty()) {
            item {
                Text(
                    "Nothing here yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Ink.Muted,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
        itemsIndexed(songs) { index, song ->
            SongRow(
                song = song,
                active = song.id == vm.currentId,
                onClick = { vm.playSongs(songs, index) },
                onMenu = { onMenu(song) },
            )
        }
    }
}
