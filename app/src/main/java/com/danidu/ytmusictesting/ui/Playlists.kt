package com.danidu.ytmusictesting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun NewPlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Surface,
        title = { Text("New playlist", color = Ink.Cream) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Playlist name", color = Ink.Muted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ink.Mint,
                    unfocusedBorderColor = Ink.Hairline,
                    cursorColor = Ink.Mint,
                    focusedTextColor = Ink.Cream,
                    unfocusedTextColor = Ink.Cream,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name); onDismiss() }, enabled = name.isNotBlank()) {
                Text("Create", color = Ink.Mint)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Ink.Muted) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerSheet(song: Song, vm: PlayerViewModel, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }

    fun done() {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }

    if (creating) {
        NewPlaylistDialog(
            onCreate = { vm.createPlaylist(it, song); done() },
            onDismiss = { creating = false },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Ink.Surface,
        contentColor = Ink.Cream,
    ) {
        Text(
            "Add to playlist",
            style = MaterialTheme.typography.titleLarge,
            color = Ink.Cream,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        MenuItem(Icons.Rounded.Add, "New playlist") { creating = true }
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            items(vm.playlists) { pl ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.addToPlaylist(pl.id, song); done() }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pl.name, style = MaterialTheme.typography.bodyLarge, color = Ink.Cream)
                        Text("${pl.songs.size} songs", style = MaterialTheme.typography.bodySmall, color = Ink.Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
