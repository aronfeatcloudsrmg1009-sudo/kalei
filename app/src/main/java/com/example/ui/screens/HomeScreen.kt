package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.Song
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val allSongs by viewModel.allSongs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val playbackMs by viewModel.playbackMs.collectAsState()
    val amplitude by viewModel.currentAmplitude.collectAsState()

    val isScanning by viewModel.isScanning.collectAsState()
    val scanResultCount by viewModel.scanResultCount.collectAsState()
    val sleepTimerLeft by viewModel.sleepTimerMinutesLeft.collectAsState()

    var showTimerDialog by remember { mutableStateOf(false) }

    // Setup audio access permissions contracts
    val audioPermissionContract = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.triggerLocalStorageScan()
        } else {
            Toast.makeText(context, "Permiso denegado. Se usarán pistas sintéticas de alta fidelidad.", Toast.LENGTH_LONG).show()
        }
    }

    val requestMediaPermission = {
        val permissionToCheck = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            permissionToCheck
        ) == PackageManager.PERMISSION_GRANTED

        if (alreadyGranted) {
            viewModel.triggerLocalStorageScan()
        } else {
            audioPermissionContract.launch(permissionToCheck)
        }
    }

    // Capture scan updates
    LaunchedEffect(scanResultCount) {
        scanResultCount?.let { count ->
            Toast.makeText(context, "Escaneo Completado. $count nuevas canciones encontradas.", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // Dashboard upper tier (aesthetic greeting & scanner hook)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "KALEIDOSOUND",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Pistas de Audio de Alta Resolución",
                    color = SubtitleColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            // Scanner action pill
            IconButton(
                onClick = { requestMediaPermission() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .testTag("scan_songs_button")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonPurple, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Escanear Carpetas", tint = NeonPurple)
                }
            }
        }

        // Subtitle indicator on local file assets
        AnimatedVisibility(visible = isScanning) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NeonPurple.copy(alpha = 0.1f))
                    .padding(vertical = 8.dp, horizontal = 16.dp)
            ) {
                Text("Buscando formatos FLAC, WAV y MP3 en el dispositivo...", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // List section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            if (allSongs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Cargando base de datos...", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 120.dp, top = 10.dp),
                    modifier = Modifier.fillMaxSize().testTag("song_list")
                ) {
                    itemsIndexed(allSongs) { index, song ->
                        val isCurrent = currentSong?.id == song.id

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrent) NeonPurple.copy(alpha = 0.12f) else DarkSurface)
                                .border(
                                    width = 0.5.dp,
                                    color = if (isCurrent) NeonPurple else Color.White.copy(alpha = 0.03f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.playerManager.setPlaylist(allSongs, index) }
                                .padding(14.dp)
                                .testTag("song_row_${song.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Dynamic Sound wave visualizer icon if active
                                if (isCurrent && isPlaying) {
                                    WaveformEqualizerIcon(color = NeonPurple)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.03f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (song.isBuiltIn) Icons.Default.CloudQueue else Icons.Default.SdCard,
                                            contentDescription = null,
                                            tint = if (isCurrent) NeonPurple else TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        color = if (isCurrent) NeonPurple else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = song.artist,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Lossless fidelity tag
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (song.isHiRes) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(NeonCyan.copy(alpha = 0.15f))
                                            .border(0.5.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "HI-RES",
                                            color = NeonCyan,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = song.format,
                                        color = TextSecondary,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fully retractable Now playing beautiful deck bottom sheet
        AnimatedVisibility(
            visible = currentSong != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            val playingSong = currentSong ?: return@AnimatedVisibility

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        BorderStroke(0.5.dp, Color.White.copy(alpha = 0.05f)),
                        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pull Handle bar
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Minimal sound deck art & metadata row combined
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Hi-Fi Vinyl Look from Bold Typography design
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A1C1E))
                                .border(6.dp, Color(0xFF1A1C1E), CircleShape)
                                .clickable { viewModel.navigateTo(MainViewModel.Screen.Kaleidoscope) }
                                .testTag("album_art_tap_zone"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF2563EB), Color(0xFF34D399))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                // Inner circle with border
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F1113))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        // Text block with Bold Typography styles
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playingSong.title,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = playingSong.artist,
                                color = SubtitleColor,
                                fontWeight = FontWeight.Light,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // HiFi specific properties indicator with Bold design palettes
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${playingSong.bitDepth}-bit / ${(playingSong.sampleRate / 1000)} kHz",
                                color = EmeraldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${playingSong.bitRate} kbps Lossless",
                                color = SubtitleColor.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Tapping reminder text trigger for visual spectrum Mode with unified style
                    Text(
                        text = "✨ Toca el disco para abrir el caleidoscopio visual inmersivo",
                        color = BlueAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .clickable { viewModel.navigateTo(MainViewModel.Screen.Kaleidoscope) }
                    )

                    // Seek controls seekbar with Blue Accent color from Bold Typography design
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatMs(playbackMs), color = TextSecondary, fontSize = 10.sp)
                        Slider(
                            value = progress,
                            onValueChange = { viewModel.playerManager.seekTo(it) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("music_seekbar"),
                            colors = SliderDefaults.colors(
                                thumbColor = BlueAccent,
                                activeTrackColor = BlueAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                            )
                        )
                        Text(formatMs(playingSong.duration), color = TextSecondary, fontSize = 10.sp)
                    }

                    // Bottom main actions trigger deck
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // SLEEP TIMER (temporizador) triggers
                        Box {
                            IconButton(
                                onClick = { showTimerDialog = true },
                                modifier = Modifier.testTag("sleep_timer_button")
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = "Temporizador",
                                        tint = if (sleepTimerLeft != null) NeonPink else Color.White
                                    )
                                    if (sleepTimerLeft != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(NeonPink),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${sleepTimerLeft}", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // Core media buttons with Solid High Contrast Play/Pause according to Bold Typography design
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.playerManager.previous() }) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = Color.White, modifier = Modifier.size(26.dp))
                            }

                            // Round high-accented play-pause button styled to match HTML
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(PastelBlue)
                                    .clickable { viewModel.playerManager.togglePlayPause() }
                                    .testTag("play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = DarkBlueText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            IconButton(onClick = { viewModel.playerManager.next() }) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }

                        // Equalizer shortcut
                        IconButton(
                            onClick = { viewModel.navigateTo(MainViewModel.Screen.Equalizer) },
                            modifier = Modifier.testTag("eq_shortcut_button")
                        ) {
                            Icon(Icons.Default.Equalizer, contentDescription = "Ecualizador", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Timer modal popup selection sheet
    if (showTimerDialog) {
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            title = { Text("Temporizador de Apagado", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Configura un límite de tiempo tras el cual la música se detendrá de forma totalmente automática.", color = TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 15, 30, 45, 60).forEach { mins ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(1.dp, NeonPurple.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.playerManager.setSleepTimer(mins)
                                        showTimerDialog = false
                                        Toast.makeText(context, "Sintonizado: Apagado en $mins minutos.", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${mins}m", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (sleepTimerLeft != null) {
                        Button(
                            onClick = {
                                viewModel.playerManager.setSleepTimer(null)
                                showTimerDialog = false
                                Toast.makeText(context, "Temporizador cancelado.", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.15f)),
                            modifier = Modifier.fillMaxWidth().testTag("cancel_timer_button")
                        ) {
                            Text("Cancelar Temporizador Activo", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) {
                    Text("Cerrar", color = NeonPurple)
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

// Compact helper function to translate elapsed MS to string layouts (MM:SS)
private fun formatMs(ms: Long): String {
    val totalSecs = ms / 1000
    val minutes = totalSecs / 60
    val seconds = totalSecs % 60
    return String.format("%d:%02d", minutes, seconds)
}

// Small aesthetic animated equalizing bars drawing container inside lines
@Composable
private fun WaveformEqualizerIcon(color: Color) {
    val infiniteTransition = rememberInfiniteTransition()
    
    val height1 by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    val height2 by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    val height3 by infiniteTransition.animateFloat(
        initialValue = 0.1f, targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Row(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.15f)),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(3.dp).fillMaxHeight(0.7f * height1).background(color, RoundedCornerShape(1.dp)))
        Box(modifier = Modifier.width(3.dp).fillMaxHeight(0.7f * height3).background(color, RoundedCornerShape(1.dp)))
        Box(modifier = Modifier.width(3.dp).fillMaxHeight(0.7f * height2).background(color, RoundedCornerShape(1.dp)))
    }
}
