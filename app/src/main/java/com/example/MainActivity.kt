package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KaleidoscopeScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.SelectionPillBg
import com.example.ui.theme.SelectionText
import com.example.ui.theme.SubtitleColor
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup mandatory full blood edge-to-edge system drawing
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Hide bottom nav bar specifically during full screen Kaleidoscope visualizer
                        if (currentScreen != MainViewModel.Screen.Kaleidoscope) {
                            NavigationBar(
                                containerColor = DarkSurface,
                                modifier = Modifier
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .navigationBarsPadding()
                                    .testTag("app_bottom_nav_bar")
                            ) {
                                NavigationBarItem(
                                    selected = currentScreen == MainViewModel.Screen.Home,
                                    onClick = { viewModel.navigateTo(MainViewModel.Screen.Home) },
                                    label = { Text("Música", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.MusicNote, contentDescription = "Pistas") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SelectionText,
                                        selectedTextColor = SelectionText,
                                        indicatorColor = SelectionPillBg,
                                        unselectedIconColor = SubtitleColor.copy(alpha = 0.6f),
                                        unselectedTextColor = SubtitleColor.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.testTag("nav_item_music")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == MainViewModel.Screen.Playlists || currentScreen == MainViewModel.Screen.PlaylistDetail,
                                    onClick = { viewModel.navigateTo(MainViewModel.Screen.Playlists) },
                                    label = { Text("Colecciones", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.QueueMusic, contentDescription = "Colecciones") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SelectionText,
                                        selectedTextColor = SelectionText,
                                        indicatorColor = SelectionPillBg,
                                        unselectedIconColor = SubtitleColor.copy(alpha = 0.6f),
                                        unselectedTextColor = SubtitleColor.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.testTag("nav_item_playlists")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == MainViewModel.Screen.Equalizer,
                                    onClick = { viewModel.navigateTo(MainViewModel.Screen.Equalizer) },
                                    label = { Text("Efectos EQ", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Equalizer, contentDescription = "Ecualizador") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SelectionText,
                                        selectedTextColor = SelectionText,
                                        indicatorColor = SelectionPillBg,
                                        unselectedIconColor = SubtitleColor.copy(alpha = 0.6f),
                                        unselectedTextColor = SubtitleColor.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.testTag("nav_item_equalizer")
                                )
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0) // Exclude default insets to keep layouts edge-to-edge
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentScreen) {
                            MainViewModel.Screen.Home -> HomeScreen(viewModel)
                            MainViewModel.Screen.Playlists, MainViewModel.Screen.PlaylistDetail -> PlaylistsScreen(viewModel)
                            MainViewModel.Screen.Equalizer -> EqualizerScreen(viewModel)
                            MainViewModel.Screen.Kaleidoscope -> KaleidoscopeScreen(viewModel)
                        }
                    }
                }
            }
        }
    }
}
