package com.danidu.ytmusictesting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** The "..." menu for any song. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMenuSheet(
    song: Song,
    vm: PlayerViewModel,
    onAddToPlaylist: () -> Unit = {},
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val liked = song.id in vm.likedIds

    fun act(action: () -> Unit) {
        action()
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Ink.Surface,
        contentColor = Ink.Cream,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Art(song.thumbnailUrl, Modifier.size(56.dp), RoundedCornerShape(12.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink.Cream,
                )
                Text(
                    song.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.Muted,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        MenuItem(Icons.AutoMirrored.Rounded.PlaylistPlay, "Play next") { act { vm.playNext(song) } }
        MenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to queue") { act { vm.addToQueue(song) } }
        MenuItem(
            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            if (liked) "Remove from liked songs" else "Add to liked songs",
        ) { act { vm.toggleLike(song) } }
        MenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist") {
            act { onAddToPlaylist() }
        }
        if (onRemoveFromPlaylist != null) {
            MenuItem(Icons.Rounded.Close, "Remove from this playlist") { act { onRemoveFromPlaylist() } }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(vm: PlayerViewModel, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Ink.Surface,
        contentColor = Ink.Cream,
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
            Text("Up next", style = MaterialTheme.typography.titleLarge, color = Ink.Cream)
            Text(
                "${vm.queue.size} songs in the queue",
                style = MaterialTheme.typography.bodyMedium,
                color = Ink.Muted,
            )
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.heightIn(max = 520.dp)) {
            itemsIndexed(vm.queue) { index, song ->
                val current = index == vm.queueIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.skipTo(index) }
                        .padding(start = 24.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Art(song.thumbnailUrl, Modifier.size(46.dp), RoundedCornerShape(10.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            song.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (current) Ink.Mint else Ink.Cream,
                        )
                        Text(
                            song.artist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = Ink.Muted,
                        )
                    }
                    IconButton(onClick = { vm.moveInQueue(index, index - 1) }, enabled = index > 0) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Ink.Muted)
                    }
                    IconButton(
                        onClick = { vm.moveInQueue(index, index + 1) },
                        enabled = index < vm.queue.lastIndex,
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Ink.Muted)
                    }
                    IconButton(onClick = { vm.removeFromQueue(index) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Ink.Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepSheet(vm: PlayerViewModel, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    fun pick(minutes: Int?) {
        vm.setSleepTimer(minutes)
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Ink.Surface,
        contentColor = Ink.Cream,
    ) {
        Text(
            "Sleep timer",
            style = MaterialTheme.typography.titleLarge,
            color = Ink.Cream,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
        Text(
            "Pause the music after",
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.Muted,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(8.dp))
        listOf(15, 30, 45, 60).forEach { minutes ->
            MenuItem(Icons.Rounded.Bedtime, "$minutes minutes") { pick(minutes) }
        }
        if (vm.sleepEndsAt != null) {
            MenuItem(Icons.Rounded.Close, "Turn off the timer") { pick(null) }
        }
        Spacer(Modifier.height(24.dp))
    }
}
