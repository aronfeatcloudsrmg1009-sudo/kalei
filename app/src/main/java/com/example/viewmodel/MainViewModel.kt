package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.player.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val songDao = db.songDao()
    private val playlistDao = db.playlistDao()
    private val eqPresetDao = db.eqPresetDao()

    val playerManager = PlayerControllerHolder.get(application)
    private val songScanner = SongScanner(application, songDao)

    // UI exposed player states
    val currentSong: StateFlow<Song?> = playerManager.currentSong
    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying
    val progress: StateFlow<Float> = playerManager.progress
    val playbackMs: StateFlow<Long> = playerManager.playbackMs
    val currentAmplitude: StateFlow<Float> = playerManager.currentAmplitude
    val freqLow: StateFlow<Float> = playerManager.freqLow
    val freqMid: StateFlow<Float> = playerManager.freqMid
    val freqHigh: StateFlow<Float> = playerManager.freqHigh
    val sleepTimerMinutesLeft: StateFlow<Int?> = playerManager.sleepTimerMinutesLeft

    // Database Flows
    val allSongs: StateFlow<List<Song>> = songDao.getAllSongsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlaylists: StateFlow<List<Playlist>> = playlistDao.getAllPlaylistsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allEqPresets: StateFlow<List<EqPreset>> = eqPresetDao.getAllPresetsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen navigation/navigation state (simulation)
    private val _currentScreen = MutableStateFlow(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _selectedPlaylist = MutableStateFlow<Playlist?>(null)
    val selectedPlaylist: StateFlow<Playlist?> = _selectedPlaylist.asStateFlow()

    // Real-time songs inside active playlist or current list being viewed
    val playlistSongs: StateFlow<List<Song>> = _selectedPlaylist
        .flatMapLatest { playlist ->
            if (playlist == null) {
                flowOf(emptyList())
            } else {
                playlistDao.getSongsForPlaylistFlow(playlist.id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Scanning state
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanResultCount = MutableStateFlow<Int?>(null)
    val scanResultCount: StateFlow<Int?> = _scanResultCount.asStateFlow()

    // Active equalizer presets selection
    private val _activePresetId = MutableStateFlow<Long?>(null)
    val activePresetId: StateFlow<Long?> = _activePresetId.asStateFlow()

    // Equalizer sliders band state (real DB sync or virtualized)
    private val _band0Val = MutableStateFlow(0) // dB (-15 to 15)
    val band0Val: StateFlow<Int> = _band0Val.asStateFlow()
    private val _band1Val = MutableStateFlow(0)
    val band1Val: StateFlow<Int> = _band1Val.asStateFlow()
    private val _band2Val = MutableStateFlow(0)
    val band2Val: StateFlow<Int> = _band2Val.asStateFlow()
    private val _band3Val = MutableStateFlow(0)
    val band3Val: StateFlow<Int> = _band3Val.asStateFlow()
    private val _band4Val = MutableStateFlow(0)
    val band4Val: StateFlow<Int> = _band4Val.asStateFlow()

    // Kaleidoscope custom preferences
    private val _kaleidoSegments = MutableStateFlow(8) // 4 to 16
    val kaleidoSegments: StateFlow<Int> = _kaleidoSegments.asStateFlow()

    private val _kaleidoRotationSpeed = MutableStateFlow(1f) // multiplier
    val kaleidoRotationSpeed: StateFlow<Float> = _kaleidoRotationSpeed.asStateFlow()

    private val _kaleidoScale = MutableStateFlow(1f)
    val kaleidoScale: StateFlow<Float> = _kaleidoScale.asStateFlow()

    private val _kaleidoPalette = MutableStateFlow(KaleidoPalette.NeonWave)
    val kaleidoPalette: StateFlow<KaleidoPalette> = _kaleidoPalette.asStateFlow()

    init {
        // Pre-select first template preset EQ once loaded
        viewModelScope.launch {
            allEqPresets.first { it.isNotEmpty() }
            val firstPreset = allEqPresets.value.firstOrNull()
            if (firstPreset != null) {
                selectEqPreset(firstPreset)
            }
        }
    }

    enum class Screen {
        Home, Playlists, PlaylistDetail, Equalizer, Kaleidoscope
    }

    enum class KaleidoPalette {
        NeonWave, CosmicSlumber, PrimalForest, GoldenAurora, CyberpunkGrid
    }

    fun navigateTo(screen: Screen, playlist: Playlist? = null) {
        if (playlist != null) {
            _selectedPlaylist.value = playlist
        }
        _currentScreen.value = screen
    }

    // Playlist CRUD
    fun createPlaylist(name: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                playlistDao.insertPlaylist(Playlist(name = name))
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistDao.deletePlaylist(playlistId)
            if (_selectedPlaylist.value?.id == playlistId) {
                _selectedPlaylist.value = null
                _currentScreen.value = Screen.Playlists
            }
        }
    }

    fun addSongToPlaylist(songId: Long, playlistId: Long) {
        viewModelScope.launch {
            playlistDao.insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId))
        }
    }

    fun removeSongFromPlaylist(songId: Long, playlistId: Long) {
        viewModelScope.launch {
            playlistDao.deletePlaylistSong(playlistId, songId)
        }
    }

    // Storage Scan command triggers
    fun triggerLocalStorageScan() {
        viewModelScope.launch {
            _isScanning.value = true
            _scanResultCount.value = null
            
            val count = withContext(Dispatchers.IO) {
                songScanner.scanLocalSongs()
            }
            
            _scanResultCount.value = count
            _isScanning.value = false
        }
    }

    fun selectEqPreset(preset: EqPreset) {
        _activePresetId.value = preset.id
        _band0Val.value = preset.band0 / 100
        _band1Val.value = preset.band1 / 100
        _band2Val.value = preset.band2 / 100
        _band3Val.value = preset.band3 / 100
        _band4Val.value = preset.band4 / 100

        playerManager.applyEqualizerPreset(preset)
    }

    fun adjustEqBand(bandIndex: Int, dbValue: Int) {
        val millibels = dbValue * 100
        when (bandIndex) {
            0 -> _band0Val.value = dbValue
            1 -> _band1Val.value = dbValue
            2 -> _band2Val.value = dbValue
            3 -> _band3Val.value = dbValue
            4 -> _band4Val.value = dbValue
        }
        playerManager.setEqualizerBandValue(bandIndex, millibels)
        
        // Deselect standard preset because we made a manual change
        _activePresetId.value = null
    }

    fun saveCustomPreset(name: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                val newPreset = EqPreset(
                    name = name,
                    band0 = _band0Val.value * 100,
                    band1 = _band1Val.value * 100,
                    band2 = _band2Val.value * 100,
                    band3 = _band3Val.value * 100,
                    band4 = _band4Val.value * 100,
                    isCustom = true
                )
                val id = eqPresetDao.insertPreset(newPreset)
                _activePresetId.value = id
            }
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            eqPresetDao.deletePreset(id)
            if (_activePresetId.value == id) {
                _activePresetId.value = null
            }
        }
    }

    // Kaleidoscope adjustment interfaces
    fun updateKaleidoSegments(segments: Int) {
        _kaleidoSegments.value = segments.coerceIn(4, 16)
    }

    fun updateKaleidoSpeed(speed: Float) {
        _kaleidoRotationSpeed.value = speed.coerceIn(0.1f, 3.0f)
    }

    fun updateKaleidoScale(scale: Float) {
        _kaleidoScale.value = scale.coerceIn(0.5f, 2.5f)
    }

    fun changeKaleidoPalette(palette: KaleidoPalette) {
        _kaleidoPalette.value = palette
    }

    override fun onCleared() {
        super.onCleared()
        playerManager.release()
    }
}
