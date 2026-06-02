package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaleidoscopeScreen(viewModel: MainViewModel) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    val fLow by viewModel.freqLow.collectAsState()
    val fMid by viewModel.freqMid.collectAsState()
    val fHigh by viewModel.freqHigh.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()

    val segments by viewModel.kaleidoSegments.collectAsState()
    val rotationSpeed by viewModel.kaleidoRotationSpeed.collectAsState()
    val scale by viewModel.kaleidoScale.collectAsState()
    val selectedPalette by viewModel.kaleidoPalette.collectAsState()

    var angleOffset by remember { mutableStateOf(0f) }

    // Incremental rotation based on playback state
    LaunchedEffect(isPlaying, rotationSpeed) {
        if (isPlaying) {
            while (isActive) {
                withFrameMillis {
                    angleOffset += 0.35f * rotationSpeed
                }
            }
        }
    }

    // Capture palette colors
    val paletteColors = remember(selectedPalette) {
        when (selectedPalette) {
            MainViewModel.KaleidoPalette.NeonWave -> listOf(NeonPurple, NeonCyan, NeonPink)
            MainViewModel.KaleidoPalette.CosmicSlumber -> listOf(Color(0xFF3F51B5), Color(0xFF9C27B0), Color(0xFFE91E63))
            MainViewModel.KaleidoPalette.PrimalForest -> listOf(Color(0xFF00C853), Color(0xFF00E5FF), Color(0xFFB2FF59))
            MainViewModel.KaleidoPalette.GoldenAurora -> listOf(Color(0xFFFFD700), Color(0xFFFF9100), Color(0xFFD50000))
            MainViewModel.KaleidoPalette.CyberpunkGrid -> listOf(Color(0xFFFF6D00), Color(0xFFFF007F), Color(0xFFEEFF41))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 48.dp)
                    ) {
                        Text(
                            text = "KALEIDOSCOPIO INMERSIVO",
                            color = NowPlayingLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentSong?.title ?: "Biblioteca Local",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(MainViewModel.Screen.Home) },
                        modifier = Modifier.testTag("kaleido_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = DarkBg
    ) { padValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padValues)
        ) {
            // Full screen Canvas background with subtle grid overlay
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("kaleidoscope_canvas")
                    .drawBehind {
                        // Drawing premium abstract visual starry backdrop
                        drawRect(Color(0xFF060608))
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxRadius = (size.width.coerceAtMost(size.height) / 2f) * scale

                val angleSegment = 360f / segments.toFloat()

                // Render symmetrical segments
                for (i in 0 until segments) {
                    val angle = i * angleSegment

                    // Wedge A
                    withTransform({
                        rotate(angle + angleOffset, Offset(cx, cy))
                    }) {
                        drawWedgeContent(this, cx, cy, maxRadius, fLow, fMid, fHigh, paletteColors)
                    }

                    // Wedge B (mirrored counterpart produces authentic kaleidoscope star layout)
                    withTransform({
                        rotate(angle + angleOffset, Offset(cx, cy))
                        scale(-1f, 1f, Offset(cx, cy))
                    }) {
                        drawWedgeContent(this, cx, cy, maxRadius, fLow, fMid, fHigh, paletteColors)
                    }
                }

                // Aesthetic central core ring reflecting the music volume pulse
                val coreRadius = 25.dp.toPx() + (fLow * 30.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(paletteColors[2].copy(alpha = 0.8f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = coreRadius * 1.5f
                    ),
                    center = Offset(cx, cy),
                    radius = coreRadius * 1.5f
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    center = Offset(cx, cy),
                    radius = coreRadius * 0.4f
                )
            }

            // Beautiful overlay parameters panels
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Formatting metadata indicator
                currentSong?.let { song ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, paletteColors[1].copy(alpha = 0.3f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = paletteColors[1],
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${song.title} (${song.format} ${song.bitDepth}-bit/${(song.sampleRate / 1000)}kHz)",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Control panel toggles for live visual tweaks
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(0.5.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Palette Picker chips Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Paleta", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MainViewModel.KaleidoPalette.entries.forEach { pal ->
                                    val isSel = pal == selectedPalette
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (pal) {
                                                    MainViewModel.KaleidoPalette.NeonWave -> NeonPurple
                                                    MainViewModel.KaleidoPalette.CosmicSlumber -> Color(0xFF9C27B0)
                                                    MainViewModel.KaleidoPalette.PrimalForest -> Color(0xFF00C853)
                                                    MainViewModel.KaleidoPalette.GoldenAurora -> Color(0xFFFF9100)
                                                    MainViewModel.KaleidoPalette.CyberpunkGrid -> Color(0xFFFF007F)
                                                }
                                            )
                                            .border(
                                                width = if (isSel) 2.dp else 0.dp,
                                                color = Color.White,
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.changeKaleidoPalette(pal) }
                                    )
                                }
                            }
                        }

                        // Simetria segments slider (4 to 16)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sometría (Espejos)", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(130.dp))
                            Slider(
                                value = segments.toFloat(),
                                onValueChange = { viewModel.updateKaleidoSegments(it.toInt()) },
                                valueRange = 4f..16f,
                                steps = 11,
                                modifier = Modifier.weight(1f).testTag("symmetry_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = paletteColors[0],
                                    activeTrackColor = paletteColors[0].copy(alpha = 0.5f)
                                )
                            )
                            Text("$segments", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.End)
                        }

                        // Speed slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Velocidad Giro", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(130.dp))
                            Slider(
                                value = rotationSpeed,
                                onValueChange = { viewModel.updateKaleidoSpeed(it) },
                                valueRange = 0.1f..2.5f,
                                modifier = Modifier.weight(1f).testTag("speed_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = paletteColors[1],
                                    activeTrackColor = paletteColors[1].copy(alpha = 0.5f)
                                )
                            )
                            Text(String.format("%.1fx", rotationSpeed), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
                        }

                        // Scale slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Escala Zum", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(130.dp))
                            Slider(
                                value = scale,
                                onValueChange = { viewModel.updateKaleidoScale(it) },
                                valueRange = 0.5f..2.2f,
                                modifier = Modifier.weight(1f).testTag("scale_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = paletteColors[2],
                                    activeTrackColor = paletteColors[2].copy(alpha = 0.5f)
                                )
                            )
                            Text(String.format("%.1fx", scale), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
                        }
                    }
                }
            }
        }
    }
}

// Draw the mathematical geometric wedge content in local coordinates.
// Since the coordinates are rotated, drawing basic shapes produces stunning high fidelity symmetry.
private fun drawWedgeContent(
    scope: DrawScope,
    cx: Float,
    cy: Float,
    maxRadius: Float,
    fLow: Float,
    fMid: Float,
    fHigh: Float,
    colors: List<Color>
) {
    with(scope) {
        // Base wedge length reacting to bass power
        val pulseLength = maxRadius * (0.35f + fLow * 0.6f)

        // Draw crystal outer edge nodes (High tones sparkly stars)
        val outerX = cx + pulseLength
        
        // Dynamic radial brush representing gradient shifts
        val wedgeBrush = Brush.linearGradient(
            colors = listOf(colors[0].copy(alpha = 0.45f), colors[1].copy(alpha = 0.15f), Color.Transparent),
            start = Offset(cx, cy),
            end = Offset(outerX, cy)
        )

        // Draw central geometry wedge poly
        drawRect(
            brush = wedgeBrush,
            topLeft = Offset(cx, cy - 2.dp.toPx() - (fMid * 5.dp.toPx())),
            size = androidx.compose.ui.geometry.Size(pulseLength, 4.dp.toPx() + (fMid * 10.dp.toPx()))
        )

        // Concentric geometric ring fragments (floating arcs) reacting to mid frequencies
        val ringRadius1 = maxRadius * 0.3f + (fMid * maxRadius * 0.15f)
        drawCircle(
            color = colors[1].copy(alpha = 0.12f),
            center = Offset(cx + ringRadius1, cy),
            radius = 12.dp.toPx() + (fHigh * 15.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )

        val ringRadius2 = maxRadius * 0.6f + (fLow * maxRadius * 0.2f)
        drawCircle(
            color = colors[2].copy(alpha = 0.08f),
            center = Offset(cx + ringRadius2, cy),
            radius = 24.dp.toPx() + (fMid * 20.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )

        // Tiny sparkly diamonds floating (high frequencies)
        val particleDistance = maxRadius * 0.85f + (sin(fHigh * Math.PI).toFloat() * 10.dp.toPx())
        drawCircle(
            color = Color.White.copy(alpha = 0.4f + fHigh * 0.6f),
            center = Offset(cx + particleDistance, cy),
            radius = 3.dp.toPx() + (fHigh * 4.dp.toPx())
        )

        // Draw decorative thin laser beam outwards
        drawLine(
            color = colors[1].copy(alpha = 0.35f + fHigh * 0.4f),
            start = Offset(cx + 10.dp.toPx(), cy),
            end = Offset(cx + maxRadius * 0.95f, cy),
            strokeWidth = 1.dp.toPx()
        )
    }
}
