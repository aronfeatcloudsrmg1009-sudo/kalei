package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Playlist
import com.example.data.Song
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

@Composable
fun PlaylistsScreen(viewModel: MainViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val playlists by viewModel.allPlaylists.collectAsState()

    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var playlistNameInput by remember { mutableStateOf("") }

    if (currentScreen == MainViewModel.Screen.PlaylistDetail) {
        PlaylistDetailScreen(viewModel)
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(16.dp)
        ) {
            // Header Action with Bold Typography style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MIS COLECCIONES",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "Organiza tus pistas preferidas en listas.",
                        color = SubtitleColor,
                        fontSize = 11.sp
                    )
                }

                Button(
                    onClick = { showAddPlaylistDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("create_playlist_button"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = DarkBg, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nueva", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // Playlist Grid/List
            if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = null,
                            tint = TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No hay listas de reproducción aún",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Presiona 'Nueva' para comenzar.",
                            color = TextSecondary.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(playlists) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(DarkSurface)
                                .border(0.5.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
                                .clickable { viewModel.navigateTo(MainViewModel.Screen.PlaylistDetail, playlist) }
                                .padding(16.dp)
                                .testTag("playlist_item_${playlist.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NeonPurple.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.QueueMusic, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(22.dp))
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column {
                                    Text(
                                        text = playlist.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Colección de música",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.deletePlaylist(playlist.id) },
                                modifier = Modifier.testTag("delete_playlist_btn_${playlist.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color.Red.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // Add Playlist alert sheet
        if (showAddPlaylistDialog) {
            AlertDialog(
                onDismissRequest = { showAddPlaylistDialog = false },
                title = { Text("Nueva Lista", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = playlistNameInput,
                        onValueChange = { playlistNameInput = it },
                        label = { Text("Nombre de la coleción") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("playlist_name_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonPurple,
                            focusedLabelColor = NeonPurple,
                            cursorColor = NeonPurple
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (playlistNameInput.isNotBlank()) {
                                viewModel.createPlaylist(playlistNameInput)
                                playlistNameInput = ""
                                showAddPlaylistDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        modifier = Modifier.testTag("save_playlist_confirm")
                    ) {
                        Text("Crear", color = DarkBg, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPlaylistDialog = false }) {
                        Text("Cancelar", color = TextSecondary)
                    }
                },
                containerColor = DarkSurface,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
fun PlaylistDetailScreen(viewModel: MainViewModel) {
    val playlist by viewModel.selectedPlaylist.collectAsState()
    val songs by viewModel.playlistSongs.collectAsState()
    val allAppSongs by viewModel.allSongs.collectAsState()

    var showAddSongsPicker by remember { mutableStateOf(false) }

    val activePlaylist = playlist ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(16.dp)
    ) {
        // Back Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.navigateTo(MainViewModel.Screen.Playlists) },
                    modifier = Modifier.testTag("playlist_detail_back")
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = activePlaylist.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${songs.size} pistas de audio",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // Play option or Add songs Option
            Row {
                IconButton(
                    onClick = { showAddSongsPicker = true },
                    modifier = Modifier.testTag("add_song_to_playlist")
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = "Añadir Pista", tint = NeonPurple)
                }

                if (songs.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.playerManager.setPlaylist(songs, 0) },
                        modifier = Modifier.testTag("playlist_play_all")
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = "Reproducir todo", tint = NeonCyan, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }

        // List elements
        if (songs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = TextSecondary.copy(alpha = 0.3f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Lista vacía",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Presiona el ícono superior para agregar canciones.",
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showAddSongsPicker = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, NeonPurple)
                    ) {
                        Text("Agregar Pistas", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(songs) { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkSurface)
                            .clickable { viewModel.playerManager.setPlaylist(songs, songs.indexOf(song)) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = song.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.removeSongFromPlaylist(song.id, activePlaylist.id) },
                            modifier = Modifier.testTag("remove_song_cross_ref_${song.id}")
                        ) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Quitar", tint = Color.Red.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Draw slide-over picker dialog showing all scanned songs to add
        if (showAddSongsPicker) {
            AlertDialog(
                onDismissRequest = { showAddSongsPicker = false },
                title = { Text("Elegir pistas", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Box(modifier = Modifier.height(300.dp)) {
                        if (allAppSongs.isEmpty()) {
                            Text("No hay canciones para agregar. Escanea archivos locales o usa las de demostración.", color = TextSecondary, fontSize = 12.sp)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(allAppSongs) { itemSong ->
                                    val isAlreadyIn = songs.any { it.id == itemSong.id }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isAlreadyIn) NeonPurple.copy(alpha = 0.08f) else Color.Transparent)
                                            .clickable(enabled = !isAlreadyIn) {
                                                viewModel.addSongToPlaylist(itemSong.id, activePlaylist.id)
                                            }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(itemSong.title, color = if (isAlreadyIn) NeonPurple else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(itemSong.artist, color = TextSecondary, fontSize = 10.sp)
                                        }

                                        if (isAlreadyIn) {
                                            Icon(Icons.Default.Check, contentDescription = "Agregada", tint = NeonPurple, modifier = Modifier.size(16.dp))
                                        } else {
                                            Icon(Icons.Default.Add, contentDescription = "Añadir", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAddSongsPicker = false }) {
                        Text("Cerrar", color = NeonPurple, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = DarkSurface,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}
