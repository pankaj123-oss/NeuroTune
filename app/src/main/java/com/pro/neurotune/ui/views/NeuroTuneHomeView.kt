package com.pro.neurotune.ui.views

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.pro.neurotune.R
import com.pro.neurotune.data.local.entity.PlaylistEntity
import com.pro.neurotune.domain.Model.PlayerState
import com.pro.neurotune.domain.Model.Song
import com.pro.neurotune.ui.views.song_screen.DraggablePlayerSheet
import com.pro.neurotune.ui.views.song_screen.PlayerSheetDimens
import com.pro.neurotune.ui.views.song_screen.RoundedVinylShape
import com.pro.neurotune.ui.views.song_screen.SongScreenContent
import com.pro.neurotune.ui.views.state_screens.NoDataScreen
import com.pro.neurotune.ui.views.state_screens.NoNetworkScreen
import com.pro.neurotune.utils.state.ErrorType
import com.pro.neurotune.utils.state.UiState

private const val FAVORITES_PLAYLIST_ID = Long.MIN_VALUE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeuroTuneHomeView(
    viewModel: NeuroTuneViewModel,
    onSongClick: (Song) -> Unit,
    onPlaylistSongClick: (List<Song>, Song) -> Unit,
    onAudioPermissionResolved: () -> Unit,
    onNavigateToSongScreen: () -> Unit = {},
    onPlayPauseToggle: () -> Unit = {},
    onEvent: (SongEvent) -> Unit = {},
    onOpenEqualizer: () -> Unit = {}
) {
    val context = LocalContext.current
    val librarySongs by viewModel.songs.collectAsState()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val musicUiState by viewModel.musicControllerUiState.collectAsState()
    val screenState by viewModel.uiState.collectAsState()
    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSongForDetails by remember { mutableStateOf<Song?>(null) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }
    var songForNewPlaylist by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }

    val handleSongClick: (Song) -> Unit = { song ->
        onSongClick(song)
        isPlayerExpanded = true
    }

    val handlePlaylistSongClick: (List<Song>, Song) -> Unit = { songs, song ->
        onPlaylistSongClick(songs, song)
        isPlayerExpanded = true
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        permissionDenied = !isGranted
        if (isGranted) {
            viewModel.loadSongs()
            onAudioPermissionResolved()
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.loadSongs()
            onAudioPermissionResolved()
        } else {
            permissionLauncher.launch(audioPermission)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (!isSearchActive) {
                            Image(
                                painter = painterResource(id = R.drawable.top_bar_icon),
                                contentDescription = "NeuroTune app icon",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            )
                        }
                    },
                    title = {
                        if (isSearchActive) {
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search songs or artists...", color = Color.Gray) },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = Color(0xFF2F80ED),
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF2F80ED))
                                },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        if (searchQuery.isNotEmpty()) {
                                            searchQuery = ""
                                        } else {
                                            isSearchActive = false
                                        }
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Close Search", tint = Color.White)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = "NeuroTune",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFF2F80ED), Color(0xFF56CCF2))
                                    )
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        if (!isSearchActive) {
                            IconButton(onClick = { isSearchActive = true }) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF2F80ED)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (musicUiState.currentSong != null) {
                        Spacer(modifier = Modifier.height(PlayerSheetDimens.MiniPlayerHeight))
                    }

                    BottomNavBar(
                        selectedItem = if (selectedTab == HomeTab.PLAYLISTS) 1 else 0,
                        onItemSelected = { index ->
                            selectedPlaylistId = null
                            viewModel.selectTab(
                                if (index == 1) HomeTab.PLAYLISTS else HomeTab.ALL
                            )
                        }
                    )
                }
            },
            containerColor = Color(0xFF121429)
        ) { padding ->

            if (permissionDenied) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Allow audio access to browse and play music on this device.",
                            color = Color.White,
                            modifier = Modifier.padding(24.dp)
                        )
                        Button(onClick = { permissionLauncher.launch(audioPermission) }) {
                            Text("Try again")
                        }
                    }
                }
            } else when (val state = screenState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF2F80ED))
                    }
                }

                is UiState.Success -> {
                    val songs = state.data
                    val filteredSongs = remember(songs, searchQuery) {
                        if (searchQuery.isBlank()) {
                            songs
                        } else {
                            songs.filter { song ->
                                song.title.contains(searchQuery, ignoreCase = true) ||
                                        song.artist.contains(searchQuery, ignoreCase = true)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        val displaySongs = remember(filteredSongs, selectedTab) {
                            when (selectedTab) {
                                HomeTab.ALL -> filteredSongs
                                HomeTab.PLAYLISTS -> emptyList()
                            }
                        }

                        if (selectedTab == HomeTab.PLAYLISTS) {
                            if (selectedPlaylistId == FAVORITES_PLAYLIST_ID) {
                                FavoritesPlaylistDetailView(
                                    allSongs = librarySongs,
                                    favoriteSongIds = favoriteSongIds,
                                    viewModel = viewModel,
                                    onBack = { selectedPlaylistId = null },
                                    onSongClick = handlePlaylistSongClick
                                )
                            } else {
                                playlists.firstOrNull { it.playlistId == selectedPlaylistId }?.let { playlist ->
                                    PlaylistDetailView(
                                        playlist = playlist,
                                        allSongs = librarySongs,
                                        viewModel = viewModel,
                                        onBack = { selectedPlaylistId = null },
                                        onSongClick = handlePlaylistSongClick
                                    )
                                } ?: PlaylistsView(
                                    playlists = playlists,
                                    favoriteCount = favoriteSongIds.size,
                                    onCreatePlaylist = { songForNewPlaylist = null; showCreatePlaylistDialog = true },
                                    onDeletePlaylist = { viewModel.deletePlaylist(it.playlistId) },
                                    onFavoritesClick = { selectedPlaylistId = FAVORITES_PLAYLIST_ID },
                                    onPlaylistClick = { selectedPlaylistId = it.playlistId }
                                )
                            }
                        } else if (displaySongs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No songs found for \"$searchQuery\"" else "No songs available",
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        } else {
                            ColumnSongList(
                                songs = displaySongs,
                                onSongClick = handleSongClick,
                                onSongDetails = { selectedSongForDetails = it },
                                isFavorite = { viewModel.isFavorite(it.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onAddToPlaylist = { selectedSongForPlaylist = it },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                is UiState.Error -> when (state.type) {
                    ErrorType.NO_NETWORK -> NoNetworkScreen(
                        message = state.message,
                        onRetry = viewModel::loadSongs
                    )

                    ErrorType.NO_DATA -> NoDataScreen(
                        message = state.message,
                        onRetry = {
                            viewModel.loadSongs()
                        }
                    )

                    else -> NoDataScreen(
                        message = state.message,
                        onRetry = viewModel::loadSongs
                    )
                }
            }
        }

        val currentPlayingSong = musicUiState.currentSong
        if (currentPlayingSong != null) {
            DraggablePlayerSheet(
                expanded = isPlayerExpanded,
                onExpandedChange = { isPlayerExpanded = it },
                collapsedContent = {
                    FloatingMiniPlayer(
                        song = currentPlayingSong,
                        isPlaying = musicUiState.playerState == PlayerState.PLAYING,
                        currentPosition = musicUiState.currentPosition,
                        totalDuration = musicUiState.totalDuration,
                        onPlayPauseClick = onPlayPauseToggle,
                        onClick = { isPlayerExpanded = true }
                    )
                },
                expandedContent = { progress ->
                    SongScreenContent(
                        song = currentPlayingSong,
                        isPlaying = musicUiState.playerState == PlayerState.PLAYING,
                        isShuffleEnabled = musicUiState.isShuffleEnabled,
                        isRepeatOneEnabled = musicUiState.isRepeatOneEnabled,
                        isFavorite = viewModel.isFavorite(currentPlayingSong.id),
                        onToggleFavorite = { viewModel.toggleFavorite(currentPlayingSong) },
                        onOpenEqualizer = onOpenEqualizer,
                        current = musicUiState.currentPosition,
                        total = musicUiState.totalDuration,
                        onPlayPause = onPlayPauseToggle,
                        onPrev = { onEvent(SongEvent.SkipToPreviousSong) },
                        onNext = { onEvent(SongEvent.SkipToNextSong) },
                        onToggleShuffle = { onEvent(SongEvent.ToggleShuffle) },
                        onToggleRepeat = { onEvent(SongEvent.ToggleRepeat) },
                        onSeek = { pos -> onEvent(SongEvent.SeekSongToPosition(pos.toLong())) },
                        onBack = { isPlayerExpanded = false },
                        progress = progress
                    )
                }
            )
        }
    }

    if (selectedSongForDetails != null) {
        val song = selectedSongForDetails!!
        AlertDialog(
            onDismissRequest = { selectedSongForDetails = null },
            containerColor = Color(0xFF2B2D3A),
            title = {
                Text("Song Details", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Title: ${song.title}", color = Color.White)
                    Text("Artist: ${song.artist}", color = Color.White.copy(alpha = 0.8f))
                    Text(
                        "File: ${song.data}",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodySmall,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedSongForDetails = null }) {
                    Text("Close", color = Color(0xFF2F80ED))
                }
            }
        )
    }

    if (selectedSongForPlaylist != null) {
        val song = selectedSongForPlaylist!!
        AlertDialog(
            onDismissRequest = { selectedSongForPlaylist = null },
            containerColor = Color(0xFF2B2D3A),
            title = {
                Text("Add to Playlist", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select a playlist for \"${song.title}\":", color = Color.White.copy(alpha = 0.8f))
                    if (playlists.isEmpty()) {
                        Text("No playlists found. Create one below!", color = Color.Gray)
                    } else {
                        playlists.forEach { playlist ->
                            TextButton(
                                onClick = {
                                    viewModel.addSongToPlaylist(playlist.playlistId, song.id)
                                    selectedSongForPlaylist = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(playlist.name, color = Color.White, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    songForNewPlaylist = selectedSongForPlaylist
                    selectedSongForPlaylist = null
                    showCreatePlaylistDialog = true
                }) {
                    Text("+ New Playlist", color = Color(0xFF2F80ED))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedSongForPlaylist = null }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    if (showCreatePlaylistDialog) {
        var playlistName by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = Color(0xFF2B2D3A),
            title = {
                Text("Create Playlist", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Playlist Name", color = Color.Gray) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color(0xFF2F80ED)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            viewModel.createPlaylist(playlistName, songForNewPlaylist?.id)
                            songForNewPlaylist = null
                            showCreatePlaylistDialog = false
                        }
                    }
                ) {
                    Text("Create", color = Color(0xFF2F80ED))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
fun PlaylistsView(
    playlists: List<PlaylistEntity>,
    favoriteCount: Int,
    onCreatePlaylist: () -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onFavoritesClick: () -> Unit,
    onPlaylistClick: (PlaylistEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Playlists",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Button(
                onClick = onCreatePlaylist,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2F80ED))
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("New Playlist", color = Color.White)
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "favorites") {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onFavoritesClick),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2D3A)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFE57373))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Favorite Songs", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("$favoriteCount songs", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                    }
                }
            }

            items(playlists, key = { it.playlistId }) { playlist ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onPlaylistClick(playlist) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2D3A)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(playlist.name, color = Color.White, fontWeight = FontWeight.Medium)
                        IconButton(onClick = { onDeletePlaylist(playlist) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Playlist", tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesPlaylistDetailView(
    allSongs: List<Song>,
    favoriteSongIds: Set<Long>,
    viewModel: NeuroTuneViewModel,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Song) -> Unit
) {
    val favoriteSongs = remember(allSongs, favoriteSongIds) {
        allSongs.filter { favoriteSongIds.contains(it.id) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Close, contentDescription = "Back", tint = Color.White)
            }
            Text("Favorite Songs", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
        }

        if (favoriteSongs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No favorite songs added yet", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(favoriteSongs, key = { it.id }) { song ->
                    SongListItem(
                        song = song,
                        isFavorite = true,
                        onToggleFavorite = { viewModel.toggleFavorite(song) },
                        modifier = Modifier.clickable { onSongClick(favoriteSongs, song) }
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailView(
    playlist: PlaylistEntity,
    allSongs: List<Song>,
    viewModel: NeuroTuneViewModel,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Song) -> Unit
) {
    val songIdsFlow = remember(playlist.playlistId) { viewModel.playlistSongIds(playlist.playlistId) }
    val songIds by songIdsFlow.collectAsState(initial = emptyList())
    val playlistSongs = remember(allSongs, songIds) {
        val set = songIds.toSet()
        allSongs.filter { set.contains(it.id) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = "Back", tint = Color.White)
                }
                Text(playlist.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        if (playlistSongs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No songs in this playlist", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(playlistSongs, key = { it.id }) { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSongClick(playlistSongs, song) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.title, color = Color.White, fontWeight = FontWeight.Medium)
                            Text(song.artist, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                        IconButton(onClick = { viewModel.removeSongFromPlaylist(playlist.playlistId, song.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColumnSongList(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    onSongDetails: (Song) -> Unit,
    isFavorite: (Song) -> Boolean,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier) {
        items(songs, key = { it.id }) { song ->
            SongListItem(
                song = song,
                isFavorite = isFavorite(song),
                onToggleFavorite = { onToggleFavorite(song) },
                onSongDetails = { onSongDetails(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                modifier = Modifier.clickable { onSongClick(song) }
            )
        }
    }
}

@Composable
fun SongListItem(
    song: Song,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSongDetails: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = song.albumArtUri,
            contentDescription = "Album Art",
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.vinyl_background),
            error = painterResource(id = R.drawable.vinyl_background),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF23253B))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) Color.Red else Color.White.copy(alpha = 0.6f)
            )
        }

        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White.copy(alpha = 0.6f))
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(Color(0xFF2B2D3A))
            ) {
                if (onSongDetails != null) {
                    DropdownMenuItem(
                        text = { Text("Details", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showMenu = false
                            onSongDetails()
                        }
                    )
                }
                if (onAddToPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("Add to Playlist", color = Color.White) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showMenu = false
                            onAddToPlaylist()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    selectedItem: Int,
    onItemSelected: (Int) -> Unit
) {
    val items = listOf("Home", "Playlists")
    val icons = listOf(
        Icons.Default.Home,
        Icons.AutoMirrored.Filled.PlaylistAdd
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f))
        )

        NavigationBar(
            containerColor = Color(0xFF181A30),
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            items.forEachIndexed { index, label ->
                val isSelected = selectedItem == index
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onItemSelected(index) },
                    icon = {
                        Icon(
                            imageVector = icons[index],
                            contentDescription = label,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            letterSpacing = 0.3.sp
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF56CCF2),
                        selectedTextColor = Color(0xFF56CCF2),
                        indicatorColor = Color(0xFF2F80ED).copy(alpha = 0.25f),
                        unselectedIconColor = Color.White.copy(alpha = 0.45f),
                        unselectedTextColor = Color.White.copy(alpha = 0.45f)
                    ),
                    alwaysShowLabel = true
                )
            }
        }
    }
}

@Composable
fun FloatingMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    currentPosition: Long,
    totalDuration: Long,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val miniRotation = remember { Animatable(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            miniRotation.animateTo(
                targetValue = miniRotation.value + 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            miniRotation.stop()
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF23253B)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedVinylShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vinyl_background),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(miniRotation.value)
                    )
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = R.drawable.vinyl_background),
                        error = painterResource(id = R.drawable.vinyl_background),
                        modifier = Modifier
                            .fillMaxSize(0.55f)
                            .align(Alignment.Center)
                            .clip(RoundedVinylShape)
                            .rotate(miniRotation.value)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isPlaying) R.drawable.baseline_pause_24 else R.drawable.baseline_play_arrow_24
                        ),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            val progress = if (totalDuration > 0L) {
                (currentPosition.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
            } else 0f

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = Color(0xFF2F80ED),
                trackColor = Color.White.copy(alpha = 0.15f)
            )
        }
    }
}
