package com.danidu.ytmusictesting

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

@Composable
fun AppShell(vm: PlayerViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(NavTab.Home) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var menuPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pickerSong by remember { mutableStateOf<Song?>(null) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val expansion = remember { Animatable(0f) }
    val expanded by remember { derivedStateOf { expansion.value > 0.5f } }

    BackHandler(enabled = sub != null) { sub = null }
    // registered last, so it wins: closing the player comes before leaving a page
    BackHandler(enabled = expanded) {
        scope.launch {
            expansion.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hasSong = vm.currentId != null
    val bottomPad by animateDpAsState(
        targetValue = if (hasSong) navBottom + 156.dp else navBottom + 88.dp,
        label = "contentPad",
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Ink.Black),
    ) {
        AnimatedContent(
            targetState = tab to sub,
            transitionSpec = {
                val opening = targetState.second != null && initialState.second == null
                val closing = targetState.second == null && initialState.second != null
                when {
                    opening -> (slideInHorizontally(tween(320)) { it } + fadeIn(tween(220))) togetherWith
                        (fadeOut(tween(220)) + scaleOut(tween(320), targetScale = 0.94f))
                    closing -> (fadeIn(tween(220)) + scaleIn(tween(320), initialScale = 0.94f)) togetherWith
                        (slideOutHorizontally(tween(320)) { it } + fadeOut(tween(220)))
                    else -> (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f)) togetherWith
                        fadeOut(tween(160))
                }
            },
            label = "screen",
        ) { (currentTab, currentSub) ->
            when {
                currentSub == "liked" -> SongListScreen(
                    title = "Liked songs",
                    subtitle = "${vm.likedSongs.size} songs",
                    songs = vm.likedSongs,
                    vm = vm,
                    onBack = { sub = null },
                    onMenu = { menuSong = it },
                    bottomPad = bottomPad,
                )

                currentSub == "history" -> SongListScreen(
                    title = "History",
                    subtitle = "${vm.history.size} plays",
                    songs = vm.history,
                    vm = vm,
                    onBack = { sub = null },
                    onMenu = { menuSong = it },
                    bottomPad = bottomPad,
                )

                currentSub?.startsWith("pl:") == true -> {
                    val id = currentSub.removePrefix("pl:").toLongOrNull()
                    val pl = vm.playlists.firstOrNull { it.id == id }
                    SongListScreen(
                        title = pl?.name ?: "Playlist",
                        subtitle = "${pl?.songs?.size ?: 0} songs",
                        songs = pl?.songs.orEmpty(),
                        vm = vm,
                        onBack = { sub = null },
                        onMenu = { menuSong = it; menuPlaylistId = id },
                        bottomPad = bottomPad,
                        onDelete = {
                            if (id != null) vm.deletePlaylist(id)
                            sub = null
                        },
                    )
                }

                currentTab == NavTab.Home -> HomeScreen(vm, onMenu = { menuSong = it }, bottomPad = bottomPad)

                currentTab == NavTab.Library -> LibraryScreen(
                    vm = vm,
                    onOpen = { sub = it },
                    onMenu = { menuSong = it },
                    bottomPad = bottomPad,
                )

                else -> SearchScreen(vm, onMenu = { menuSong = it }, bottomPad = bottomPad)
            }
        }

        Dock(
            selected = tab,
            onSelect = {
                tab = it
                sub = null
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 12.dp)
                .graphicsLayer {
                    translationY = expansion.value * 220.dp.toPx()
                    alpha = (1f - expansion.value).coerceIn(0f, 1f)
                },
        )

        AnimatedVisibility(
            visible = hasSong,
            enter = fadeIn(tween(300)) + slideInVertically(tween(350)) { it / 3 },
            exit = fadeOut(tween(200)),
        ) {
            PlayerSheet(
                vm = vm,
                expansion = expansion,
                miniBottomMargin = navBottom + 80.dp,
                onQueue = { showQueue = true },
                onSleep = { showSleep = true },
                onMenu = { menuSong = it },
            )
        }

        menuSong?.let { song ->
            val plId = menuPlaylistId
            SongMenuSheet(
                song = song,
                vm = vm,
                onAddToPlaylist = { pickerSong = song },
                onRemoveFromPlaylist = if (plId != null) ({ vm.removeFromPlaylist(plId, song) }) else null,
            ) {
                menuSong = null
                menuPlaylistId = null
            }
        }
        pickerSong?.let { song -> PlaylistPickerSheet(song, vm) { pickerSong = null } }
        if (showQueue) QueueSheet(vm) { showQueue = false }
        if (showSleep) SleepSheet(vm) { showSleep = false }
    }
}
