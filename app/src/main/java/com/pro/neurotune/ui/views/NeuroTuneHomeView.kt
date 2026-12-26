package com.pro.neurotune.ui.views

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.pro.neurotune.domain.Model.MusicControllerUiState
import com.pro.neurotune.domain.Model.PlayerState
import com.pro.neurotune.domain.Model.Song
import com.pro.neurotune.ui.views.state_screens.NoDataScreen
import com.pro.neurotune.ui.views.state_screens.NoNetworkScreen
import com.pro.neurotune.utils.state.ErrorType
import com.pro.neurotune.utils.state.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeuroTuneHomeView(
    viewModel: NeuroTuneViewModel,
    onSongClick: (Song) -> Unit,
    onPlaylistSongClick: (List<Song>, Song) -> Unit,
    onAudioPermissionResolved: () -> Unit,
    onNavigateToSongScreen: () -> Unit,
    onPlayPauseToggle: () -> Unit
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

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (!isSearchActive) {
                        Icon(
                            painter = painterResource(id = R.drawable.top_bar_icon),
                            contentDescription = "NeuroTune",
                            tint = Color.Unspecified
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
                val currentSong = musicUiState.currentSong
                AnimatedVisibility(
                    visible = currentSong != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    currentSong?.let { song ->
                        FloatingMiniPlayer(
                            song = song,
                            isPlaying = musicUiState.playerState == PlayerState.PLAYING,
                            currentPosition = musicUiState.currentPosition,
                            totalDuration = musicUiState.totalDuration,
                            onPlayPauseClick = onPlayPauseToggle,
                            onClick = onNavigateToSongScreen
                        )
                    }
                }

                BottomNavBar(
                    selectedItem = 0,
                    onItemSelected = { index ->
                        if (index == 1) {
                            onNavigateToSongScreen()
                        }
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
                    // Filter Chips Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedTab == HomeTab.ALL,
                            onClick = { viewModel.selectTab(HomeTab.ALL) },
                            label = { Text("All Songs") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2F80ED),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF2B2D3A),
                                labelColor = Color.White.copy(alpha = 0.7f)
                            )
                        )
                        FilterChip(
                            selected = selectedTab == HomeTab.FAVORITES,
                            onClick = { viewModel.selectTab(HomeTab.FAVORITES) },
                            label = { Text("Favorites (${favoriteSongIds.size})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = if (selectedTab == HomeTab.FAVORITES) Color.White else Color.Red,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2F80ED),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF2B2D3A),
                                labelColor = Color.White.copy(alpha = 0.7f)
                            )
                        )
                        FilterChip(
                            selected = selectedTab == HomeTab.PLAYLISTS,
                            onClick = { viewModel.selectTab(HomeTab.PLAYLISTS) },
                            label = { Text("Playlists (${playlists.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2F80ED),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF2B2D3A),
                                labelColor = Color.White.copy(alpha = 0.7f)
                            )
                        )
                    }

                    val displaySongs = remember(filteredSongs, selectedTab, favoriteSongIds) {
                        when (selectedTab) {
                            HomeTab.ALL -> filteredSongs
                            HomeTab.FAVORITES -> filteredSongs.filter { it.id in favoriteSongIds }
                            HomeTab.PLAYLISTS -> emptyList()
                        }
                    }

                    if (selectedTab == HomeTab.PLAYLISTS) {
                        playlists.firstOrNull { it.playlistId == selectedPlaylistId }?.let { playlist ->
                            PlaylistDetailView(
                                playlist = playlist,
                                allSongs = librarySongs,
                                viewModel = viewModel,
                                onBack = { selectedPlaylistId = null },
                                onSongClick = onPlaylistSongClick
                            )
                        } ?: PlaylistsView(
                            playlists = playlists,
                            onCreatePlaylist = { songForNewPlaylist = null; showCreatePlaylistDialog = true },
                            onDeletePlaylist = { viewModel.deletePlaylist(it.playlistId) },
                            onPlaylistClick = { selectedPlaylistId = it.playlistId }
                        )
                    } else if (displaySongs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "No songs found for \"$searchQuery\""
                                else if (selectedTab == HomeTab.FAVORITES) "No favorite songs yet"
                                else "No songs available",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else {
                        ColumnSongList(
                            songs = displaySongs,
                            onSongClick = onSongClick,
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
    onCreatePlaylist: () -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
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

        if (playlists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No playlists created yet. Click \"New Playlist\" to start!",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(playlists, key = PlaylistEntity::playlistId) { playlist ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onPlaylistClick(playlist) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2D3A)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Custom Playlist",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                            IconButton(onClick = { onDeletePlaylist(playlist) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Playlist",
                                    tint = Color.Red.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistEntity,
    allSongs: List<Song>,
    viewModel: NeuroTuneViewModel,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Song) -> Unit
) {
    val songIds by remember(playlist.playlistId) {
        viewModel.playlistSongIds(playlist.playlistId)
    }.collectAsState(initial = emptyList())
    val songsById = allSongs.associateBy(Song::id)
    val songs = remember(songIds, songsById) { songIds.mapNotNull(songsById::get) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text(playlist.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (songIds.isEmpty()) "This playlist is empty" else "Playlist songs are unavailable on this device",
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(songs, key = Song::id) { song ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSongClick(songs, song) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(song.title, color = Color.White, maxLines = 1)
                            Text(song.artist, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
                        }
                        IconButton(onClick = { viewModel.removeSongFromPlaylist(playlist.playlistId, song.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove from playlist", tint = Color.Red)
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
    LazyColumn(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(songs, key = Song::id) { song ->
            var menuExpanded by remember { mutableStateOf(false) }
            val fav = isFavorite(song)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSongClick(song) },
                color = Color.Transparent
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (fav) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Favorite",
                                        tint = Color.Red,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = Color.White
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(Color(0xFF2B2D3A))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Play", color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        onSongClick(song)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color(0xFF2F80ED)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (fav) "Remove from Favorites" else "Add to Favorites", color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleFavorite(song)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = Color.Red
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add to Playlist", color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        onAddToPlaylist(song)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.PlaylistAdd,
                                            contentDescription = null,
                                            tint = Color(0xFF2F80ED)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Song Details", color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        onSongDetails(song)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            tint = Color(0xFF2F80ED)
                                        )
                                    }
                                )
                            }
                        }
                    }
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
    val items = listOf("Home", "Play")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.PlayArrow
    )

    NavigationBar(
        containerColor = Color(0xFF2B2D3A),
        tonalElevation = 8.dp
    ) {
        items.forEachIndexed { index, label ->
            NavigationBarItem(
                selected = selectedItem == index,
                onClick = { onItemSelected(index) },
                icon = {
                    Box {
                        Icon(
                            imageVector = icons[index],
                            contentDescription = label,
                        )

                        if (index == 1) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color.Red, CircleShape)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-2).dp)
                            )
                        }
                    }
                },
                label = {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                },
                alwaysShowLabel = true
            )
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
                AsyncImage(
                    model = song.albumArtUri,
                    contentDescription = "Album Art",
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(id = R.drawable.vinyl_background),
                    error = painterResource(id = R.drawable.vinyl_background),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF121429))
                )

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
