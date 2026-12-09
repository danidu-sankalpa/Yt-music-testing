package com.danidu.ytmusictesting

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun SearchScreen(vm: PlayerViewModel, onMenu: (Song) -> Unit, bottomPad: Dp) {
    val focus = LocalFocusManager.current

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Text(
            "Search",
            style = MaterialTheme.typography.headlineLarge,
            color = Ink.Cream,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
        )
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(20.dp),
            placeholder = { Text("Songs on YT Music", color = Ink.Muted) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Ink.Muted) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focus.clearFocus()
                vm.search()
            }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Ink.Sage,
                unfocusedBorderColor = Ink.Hairline,
                focusedContainerColor = Ink.Surface,
                unfocusedContainerColor = Ink.Surface,
                cursorColor = Ink.Sage,
                focusedTextColor = Ink.Cream,
                unfocusedTextColor = Ink.Cream,
            ),
        )

        Box(Modifier.fillMaxSize()) {
            when {
                vm.searching -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center),
                    color = Ink.Sage,
                )

                vm.searchError != null -> Text(
                    vm.searchError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                vm.results.isEmpty() -> Text(
                    "Search for a song to start",
                    color = Ink.Muted,
                    modifier = Modifier.align(Alignment.Center),
                )

                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPad),
                ) {
                    itemsIndexed(vm.results) { index, song ->
                        SongRow(
                            song = song,
                            active = song.id == vm.currentId,
                            onClick = { vm.playSongs(vm.results, index) },
                            onMenu = { onMenu(song) },
                        )
                    }
                }
            }
        }
    }
}
