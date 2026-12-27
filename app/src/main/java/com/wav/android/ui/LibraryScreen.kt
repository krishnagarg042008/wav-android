package com.wav.android.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.wav.android.data.LocalMusicScanner
import com.wav.android.data.Track
import com.wav.android.data.UserPlaylist

private enum class LibrarySubTab { LIKED, PLAYLISTS, DEVICE, RECENT }

@Composable
internal fun LibraryHubScreen(
    likedTracks: List<Track>,
    playlists: List<UserPlaylist>,
    localTracks: List<Track>,
    loadingLocalTracks: Boolean,
    localPermissionGranted: Boolean,
    recentTracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayList: (List<Track>, Int, Boolean) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenPlaylistPicker: (Track) -> Unit,
    onLocalPermissionResult: (Boolean) -> Unit,
    onRescanLocal: () -> Unit,
    bottomPadding: Dp = 100.dp
) {
    var subTab by remember { mutableStateOf(LibrarySubTab.LIKED) }
    var openPlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onLocalPermissionResult(granted)
    }

    val openedPlaylist = playlists.firstOrNull { it.id == openPlaylistId }

    BackHandler(enabled = openedPlaylist != null) {
        openPlaylistId = null
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }

    if (openedPlaylist != null) {
        PlaylistDetailView(
            playlist = openedPlaylist,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { openPlaylistId = null },
            onPlayAll = { onPlayList(openedPlaylist.tracks, 0, false) },
            onShuffle = { onPlayList(openedPlaylist.tracks, 0, true) },
            onTrackClick = { idx -> onPlayList(openedPlaylist.tracks, idx, false) },
            onRemoveTrack = { trackId -> onRemoveFromPlaylist(openedPlaylist.id, trackId) },
            onDeletePlaylist = {
                onDeletePlaylist(openedPlaylist.id)
                openPlaylistId = null
            },
            bottomPadding = bottomPadding
        )
        return
    }

    val likedIds = remember(likedTracks) { likedTracks.mapTo(HashSet()) { it.id } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal Sub-Tab Switcher
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val pills = listOf(
                Triple(LibrarySubTab.LIKED, "Liked", likedTracks.size),
                Triple(LibrarySubTab.PLAYLISTS, "Playlists", playlists.size),
                Triple(LibrarySubTab.DEVICE, "Device", localTracks.size),
                Triple(LibrarySubTab.RECENT, "Recent", recentTracks.size)
            )
            items(pills, key = { it.first }) { (tab, label, count) ->
                val active = subTab == tab
                Box(
                    modifier = Modifier
                        .tactileClick(pressedScale = 0.94f) { subTab = tab }
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (active) Color.White else GlassBorder,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (count > 0) "$label ($count)" else label,
                        color = if (active) Color.Black else Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        when (subTab) {
            LibrarySubTab.LIKED -> {
                if (likedTracks.isEmpty()) {
                    EmptyLibraryState(
                        icon = Icons.Rounded.Favorite,
                        title = "No Liked Songs yet",
                        subtitle = "Tap the heart on any playing track to save it here"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            CollectionActionHeader(
                                onPlayAll = { onPlayList(likedTracks, 0, false) },
                                onShuffle = { onPlayList(likedTracks, 0, true) }
                            )
                        }
                        itemsIndexed(likedTracks, key = { _, t -> "liked_${t.id}" }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                isLiked = true,
                                onToggleLike = { onToggleLike(track) },
                                onAddToPlaylist = { onOpenPlaylistPicker(track) },
                                onClick = { onPlayList(likedTracks, idx, false) }
                            )
                        }
                    }
                }
            }

            LibrarySubTab.PLAYLISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileClick(pressedScale = 0.97f) { showCreateDialog = true }
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.14f),
                                            Color.White.copy(alpha = 0.06f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New Playlist",
                                    tint = Color.Black,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Create New Playlist",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mix YouTube & local FLAC/MP3 tracks together",
                                    color = Color.White.copy(alpha = 0.56f),
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    if (playlists.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 60.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Your playlists will appear here",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClick(pressedScale = 0.97f) { openPlaylistId = pl.id }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val covers = pl.tracks.mapNotNull { it.thumbnailUrl.takeIf { u -> u.isNotBlank() } }.distinct().take(4)
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GlassCard)
                                        .border(1.dp, GlassTopBorder, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        covers.size >= 4 -> {
                                            Column(modifier = Modifier.fillMaxSize()) {
                                                Row(modifier = Modifier.weight(1f)) {
                                                    AsyncImage(model = covers[0], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                                                    AsyncImage(model = covers[1], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                                                }
                                                Row(modifier = Modifier.weight(1f)) {
                                                    AsyncImage(model = covers[2], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                                                    AsyncImage(model = covers[3], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                                                }
                                            }
                                        }
                                        covers.isNotEmpty() -> {
                                            AsyncImage(
                                                model = covers.first(),
                                                contentDescription = pl.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = Icons.Rounded.PlaylistPlay,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.55f),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${pl.tracks.size} ${if (pl.tracks.size == 1) "track" else "tracks"}",
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontSize = 12.sp
                                    )
                                }
                                if (pl.tracks.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .tactileClick(pressedScale = 0.86f) {
                                                onPlayList(pl.tracks, 0, false)
                                            }
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibrarySubTab.DEVICE -> {
                if (!localPermissionGranted) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(horizontal = 28.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                                .padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = EmeraldGlow,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Play Offline FLAC & MP3",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Allow audio access to scan music stored on your phone with native ExoPlayer & hardware EQ.",
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .tactileClick(pressedScale = 0.94f) {
                                        permLauncher.launch(LocalMusicScanner.requiredAudioPermission())
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .padding(horizontal = 22.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Scan Device Music",
                                    color = Color.Black,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (loadingLocalTracks) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                    }
                } else if (localTracks.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Color.White.copy(alpha = 0.28f), modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("No local music files found", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("Put MP3, FLAC, M4A, or WAV files in Music/Downloads", color = Color.White.copy(alpha = 0.52f), fontSize = 12.sp)
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .tactileClick { onRescanLocal() }
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text("Rescan", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    CollectionActionHeader(
                                        onPlayAll = { onPlayList(localTracks, 0, false) },
                                        onShuffle = { onPlayList(localTracks, 0, true) }
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .tactileClick(pressedScale = 0.86f) { onRescanLocal() }
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.09f))
                                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        itemsIndexed(localTracks, key = { _, t -> t.id }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                isLiked = track.id in likedIds,
                                onToggleLike = { onToggleLike(track) },
                                onAddToPlaylist = { onOpenPlaylistPicker(track) },
                                onClick = { onPlayList(localTracks, idx, false) }
                            )
                        }
                    }
                }
            }

            LibrarySubTab.RECENT -> {
                if (recentTracks.isEmpty()) {
                    EmptyLibraryState(
                        icon = Icons.Rounded.MusicNote,
                        title = "Nothing played yet",
                        subtitle = "Recently played songs will show up here"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        itemsIndexed(recentTracks, key = { _, t -> "rec_${t.id}" }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                isLiked = track.id in likedIds,
                                onToggleLike = { onToggleLike(track) },
                                onAddToPlaylist = { onOpenPlaylistPicker(track) },
                                onClick = { onPlayList(recentTracks, idx, false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: UserPlaylist,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onTrackClick: (Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    bottomPadding: Dp = 100.dp
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .tactileClick(pressedScale = 0.86f) { onBack() }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = playlist.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${playlist.tracks.size} tracks",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .tactileClick(pressedScale = 0.86f) { onDeletePlaylist() }
                    .clip(CircleShape)
                    .background(Color(0x33EF4444))
                    .border(1.dp, Color(0x55EF4444), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete Playlist",
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (playlist.tracks.isEmpty()) {
            EmptyLibraryState(
                icon = Icons.Rounded.PlaylistPlay,
                title = "Playlist is empty",
                subtitle = "Tap + on any song in Search or Now Playing to add it"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CollectionActionHeader(
                        onPlayAll = onPlayAll,
                        onShuffle = onShuffle
                    )
                }
                itemsIndexed(playlist.tracks, key = { idx, t -> "${playlist.id}_${idx}_${t.id}" }) { idx, track ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                onClick = { onTrackClick(idx) }
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .tactileClick(pressedScale = 0.85f) { onRemoveTrack(track.id) }
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionActionHeader(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .tactileClick(pressedScale = 0.95f) { onPlayAll() }
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text("Play All", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .tactileClick(pressedScale = 0.95f) { onShuffle() }
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Shuffle", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyLibraryState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.28f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 12.5.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF14141D))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("New Playlist", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Late Night Drive, Gym, Chill...", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onCreate(name) }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                    focusedBorderColor = Color.White.copy(alpha = 0.35f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    cursorColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .tactileClick { onDismiss() }
                        .clip(RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .tactileClick(enabled = name.isNotBlank()) { onCreate(name) }
                        .clip(RoundedCornerShape(50))
                        .background(if (name.isNotBlank()) Color.White else Color.White.copy(alpha = 0.25f))
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text("Create", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun AddToPlaylistDialog(
    track: Track,
    playlists: List<UserPlaylist>,
    onDismiss: () -> Unit,
    onTogglePlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF14141E))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Add to Playlist", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .tactileClick { onDismiss() }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Color.White.copy(alpha = 0.58f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("New playlist name...", color = Color.White.copy(alpha = 0.4f), fontSize = 12.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        focusedBorderColor = Color.White.copy(alpha = 0.35f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        cursorColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .tactileClick(enabled = newName.isNotBlank()) {
                            onCreateAndAdd(newName)
                            newName = ""
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (newName.isNotBlank()) Color.White else Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create and Add",
                        tint = if (newName.isNotBlank()) Color.Black else Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            if (playlists.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 230.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val contains = pl.tracks.any { it.id == track.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileClick(pressedScale = 0.97f) { onTogglePlaylist(pl.id) }
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (contains) EmeraldGlow.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    1.dp,
                                    if (contains) EmeraldGlow.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    color = if (contains) EmeraldGlow else Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.tracks.size} tracks",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                            }
                            if (contains) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Added",
                                    tint = EmeraldGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
