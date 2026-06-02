package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EqPreset
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

@Composable
fun EqualizerScreen(viewModel: MainViewModel) {
    val b0 by viewModel.band0Val.collectAsState()
    val b1 by viewModel.band1Val.collectAsState()
    val b2 by viewModel.band2Val.collectAsState()
    val b3 by viewModel.band3Val.collectAsState()
    val b4 by viewModel.band4Val.collectAsState()

    val presets by viewModel.allEqPresets.collectAsState()
    val activePresetId by viewModel.activePresetId.collectAsState()

    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    val bands = listOf(
        BandInfo("60 Hz", b0) { viewModel.adjustEqBand(0, it) },
        BandInfo("230 Hz", b1) { viewModel.adjustEqBand(1, it) },
        BandInfo("910 Hz", b2) { viewModel.adjustEqBand(2, it) },
        BandInfo("4 kHz", b3) { viewModel.adjustEqBand(3, it) },
        BandInfo("14 kHz", b4) { viewModel.adjustEqBand(4, it) }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(16.dp)
    ) {
        // Equalizer title header with Bold Typography styles
        Text(
            text = "ECUALIZADOR DIGITAL PRO",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            text = "Modula la firma acústica de tus pistas en formato FLAC y WAV de alta fidelidad con precisión milimétrica.",
            color = SubtitleColor,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // The Rack/Equalizer Sliders
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 24.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                bands.forEachIndexed { idx, band ->
                    val glowColor = when (idx) {
                        0 -> NeonPurple
                        1 -> NeonCyan
                        2 -> NeonPink
                        3 -> NeonPurple
                        else -> NeonCyan
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Slider value (dB)
                        Text(
                            text = if (band.value > 0) "+${band.value} dB" else "${band.value} dB",
                            color = glowColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Vertical Slider Box container
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            // Vertical Track Background line
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                            )

                            // Actual custom vertical seek slider
                            Slider(
                                value = band.value.toFloat(),
                                onValueChange = { band.onValueChange(it.toInt()) },
                                valueRange = -15f..15f,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .testTag("eq_slider_$idx"),
                                colors = SliderDefaults.colors(
                                    thumbColor = glowColor,
                                    activeTrackColor = Color.Transparent,
                                    inactiveTrackColor = Color.Transparent
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Band Label description
                        Text(
                            text = band.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Preset selector rack panel
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Preajustes Disponibles",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            
            // Save Preset Button
            IconButton(
                onClick = { showSaveDialog = true },
                modifier = Modifier.testTag("save_preset_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = "Guardar", tint = NeonPurple)
            }
        }

        // Display list of presets inside a beautiful clean Grid layout!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(presets) { preset ->
                    val isActive = preset.id == activePresetId
                    
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isActive) NeonPurple.copy(alpha = 0.12f) else DarkSurface)
                            .border(
                                width = 1.dp,
                                color = if (isActive) NeonPurple else Color.White.copy(alpha = 0.05f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.selectEqPreset(preset) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = preset.name,
                            color = if (isActive) NeonPurple else Color.White,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        
                        // Delete option only if it is a custom added preset
                        if (preset.isCustom) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar",
                                tint = Color.Red.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { viewModel.deletePreset(preset.id) }
                                    .testTag("delete_preset_${preset.id}")
                            )
                        }
                    }
                }
            }
        }

        // Save Custom Preset dialog popup
        if (showSaveDialog) {
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                title = { Text("Guardar Ecualización", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Ingresa un nombre descriptivo para guardar el balance de frecuencias actual:", color = TextSecondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = newPresetName,
                            onValueChange = { newPresetName = it },
                            label = { Text("Nombre del Preajuste") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("preset_name_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonPurple,
                                focusedLabelColor = NeonPurple,
                                cursorColor = NeonPurple
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newPresetName.isNotBlank()) {
                                viewModel.saveCustomPreset(newPresetName)
                                newPresetName = ""
                                showSaveDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        modifier = Modifier.testTag("save_preset_confirm")
                    ) {
                        Text("Guardar", color = DarkBg, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveDialog = false }) {
                        Text("Cancelar", color = TextSecondary)
                    }
                },
                containerColor = DarkSurface,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

private data class BandInfo(
    val label: String,
    val value: Int,
    val onValueChange: (Int) -> Unit
)
