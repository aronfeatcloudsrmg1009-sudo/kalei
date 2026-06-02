package com.example.player

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.util.Log
import com.example.data.EqPreset
import com.example.data.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.math.sin

class AudioPlayerManager(private val context: Context) {

    private val tag = "AudioPlayerManager"
    private val coroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Tracks overall playback states
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0f) // 0.0 to 1.0
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _playbackMs = MutableStateFlow(0L)
    val playbackMs: StateFlow<Long> = _playbackMs.asStateFlow()

    // Visualizer real-time values (for kaleidoscope visualizer)
    private val _currentAmplitude = MutableStateFlow(0f)
    val currentAmplitude: StateFlow<Float> = _currentAmplitude.asStateFlow()

    private val _freqLow = MutableStateFlow(0f)
    val freqLow: StateFlow<Float> = _freqLow.asStateFlow()

    private val _freqMid = MutableStateFlow(0f)
    val freqMid: StateFlow<Float> = _freqMid.asStateFlow()

    private val _freqHigh = MutableStateFlow(0f)
    val freqHigh: StateFlow<Float> = _freqHigh.asStateFlow()

    // Sleep Timer (temporizador)
    private val _sleepTimerMinutesLeft = MutableStateFlow<Int?>(null)
    val sleepTimerMinutesLeft: StateFlow<Int?> = _sleepTimerMinutesLeft.asStateFlow()

    private var sleepTimerJob: Job? = null

    // Real-world playback
    private var mediaPlayer: MediaPlayer? = null
    private var systemEqualizer: Equalizer? = null

    // Procedural/Synthetic playback variables
    private var synthAudioTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private var synthPlaytimeMs = 0L

    // Current playlist
    private var currentPlaylistSongs: List<Song> = emptyList()
    private var currentPlaylistIndex: Int = -1

    // Global EQ gains in millibels (for Soft Synth EQ and Sys EQ)
    // 5 bands representation
    private val eqBains = IntArray(5) { 0 }

    init {
        // Start a job to track play progress of regular files
        coroutineScope.launch {
            while (isActive) {
                delay(100)
                updatePlaybackProgress()
            }
        }
    }

    fun setPlaylist(songs: List<Song>, startIndex: Int) {
        currentPlaylistSongs = songs
        if (startIndex in songs.indices) {
            currentPlaylistIndex = startIndex
            playSong(songs[startIndex])
        }
    }

    fun playSong(song: Song) {
        stopCurrentPlayback()
        _currentSong.value = song
        _isPlaying.value = true
        _progress.value = 0f
        _playbackMs.value = 0L
        synthPlaytimeMs = 0L

        if (song.isBuiltIn) {
            startSynthesizerTrack(song)
        } else {
            startFileTrack(song)
        }

        // Notify widget of changes
        updateWidgets()
    }

    fun togglePlayPause() {
        val song = _currentSong.value ?: return
        if (_isPlaying.value) {
            pause()
        } else {
            resume()
        }
    }

    fun pause() {
        _isPlaying.value = false
        if (_currentSong.value?.isBuiltIn == true) {
            // Pause synthesis simply suspends its loop
        } else {
            try {
                mediaPlayer?.pause()
            } catch (e: Exception) {
                Log.e(tag, "Error pausing MediaPlayer", e)
            }
        }
        updateWidgets()
    }

    fun resume() {
        val song = _currentSong.value ?: return
        _isPlaying.value = true
        if (song.isBuiltIn) {
            // Synthesizer loop restarts automatically when isPlaying is true
        } else {
            try {
                mediaPlayer?.start()
            } catch (e: Exception) {
                Log.e(tag, "Error resuming MediaPlayer", e)
            }
        }
        updateWidgets()
    }

    fun next() {
        if (currentPlaylistSongs.isNotEmpty() && currentPlaylistIndex != -1) {
            val nextIndex = (currentPlaylistIndex + 1) % currentPlaylistSongs.size
            currentPlaylistIndex = nextIndex
            playSong(currentPlaylistSongs[nextIndex])
        }
    }

    fun previous() {
        if (currentPlaylistSongs.isNotEmpty() && currentPlaylistIndex != -1) {
            var prevIndex = currentPlaylistIndex - 1
            if (prevIndex < 0) {
                prevIndex = currentPlaylistSongs.size - 1
            }
            currentPlaylistIndex = prevIndex
            playSong(currentPlaylistSongs[prevIndex])
        }
    }

    fun seekTo(progressFraction: Float) {
        val song = _currentSong.value ?: return
        val targetMs = (song.duration * progressFraction).toLong()
        if (song.isBuiltIn) {
            synthPlaytimeMs = targetMs
            _playbackMs.value = targetMs
            _progress.value = progressFraction
        } else {
            try {
                mediaPlayer?.seekTo(targetMs.toInt())
            } catch (e: Exception) {
                Log.e(tag, "Seek failed", e)
            }
        }
    }

    // Set Sleep Timer
    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _sleepTimerMinutesLeft.value = null
            return
        }

        _sleepTimerMinutesLeft.value = minutes
        sleepTimerJob = coroutineScope.launch {
            var timeLeft = minutes
            while (timeLeft > 0) {
                delay(60000) // 1 minute
                timeLeft--
                _sleepTimerMinutesLeft.value = timeLeft
            }
            // Once timer hits 0, turn off music
            pause()
            _sleepTimerMinutesLeft.value = null
        }
    }

    // Apply Equalizer Preset
    fun applyEqualizerPreset(preset: EqPreset) {
        eqBains[0] = preset.band0
        eqBains[1] = preset.band1
        eqBains[2] = preset.band2
        eqBains[3] = preset.band3
        eqBains[4] = preset.band4

        applyBandsToSystemEqualizer()
    }

    fun setEqualizerBandValue(band: Int, valueMillibels: Int) {
        if (band in eqBains.indices) {
            eqBains[band] = valueMillibels
            applyBandsToSystemEqualizer()
        }
    }

    fun getBandValue(band: Int): Int {
        return if (band in eqBains.indices) eqBains[band] else 0
    }

    private fun applyBandsToSystemEqualizer() {
        try {
            systemEqualizer?.let { eq ->
                for (i in 0 until 5.coerceAtMost(eq.numberOfBands.toInt())) {
                    // Convert gain to appropriate value
                    val limitRange = eq.getBandLevelRange()
                    val targetLevel = eqBains[i].coerceIn(limitRange[0].toInt(), limitRange[1].toInt()).toShort()
                    eq.setBandLevel(i.toShort(), targetLevel)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error applying hardware EQ settings", e)
        }
    }

    private fun updatePlaybackProgress() {
        val song = _currentSong.value ?: return
        if (!_isPlaying.value) return

        if (!song.isBuiltIn) {
            mediaPlayer?.let { player ->
                try {
                    val currentPos = player.currentPosition.toLong()
                    _playbackMs.value = currentPos
                    _progress.value = currentPos.toFloat() / song.duration.toFloat()

                    // Extract temporary randomized/playback wave properties for visualizer decoration
                    // matching progress changes
                    val amplitude = 0.2f + (sin(currentPos.toDouble() / 150.0).toFloat() * 0.15f) + (sin(currentPos.toDouble() / 500.0).toFloat() * 0.1f)
                    _currentAmplitude.value = amplitude.coerceIn(0f, 1f)
                    
                    // Modulate filters from music position
                    _freqLow.value = (0.3f + sin(currentPos.toDouble() / 1000.0).toFloat() * 0.2f + eqBains[0] / 3000f).coerceIn(0.05f, 1f)
                    _freqMid.value = (0.5f + sin(currentPos.toDouble() / 400.0).toFloat() * 0.15f + eqBains[2] / 3000f).coerceIn(0.05f, 1f)
                    _freqHigh.value = (0.4f + sin(currentPos.toDouble() / 150.0).toFloat() * 0.25f + eqBains[4] / 3000f).coerceIn(0.05f, 1f)

                } catch (e: Exception) {
                    // Ignore errors during progress polling
                }
            }
        }
    }

    private fun startFileTrack(song: Song) {
        try {
            mediaPlayer = MediaPlayer().apply {
                val file = File(song.path)
                if (file.exists()) {
                    setDataSource(context, Uri.fromFile(file))
                } else {
                    // Safety check if user specified native/raw or URI strings directly in database
                    setDataSource(song.path)
                }
                prepare()
                start()

                // Setup system Equalizer for this audio session
                try {
                    systemEqualizer = Equalizer(0, audioSessionId).apply {
                        enabled = true
                    }
                    applyBandsToSystemEqualizer()
                } catch (e: Exception) {
                    Log.e(tag, "Failed to initialize System Equalizer FX", e)
                }

                setOnCompletionListener {
                    next()
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "MediaPlayer initialization failed", e)
            // Show custom alert or play elegant procedural synth instead as failure fallback!
            _currentSong.value = song.copy(title = "${song.title} [Synth Fallback]")
            startSynthesizerTrack(song)
        }
    }

    private fun startSynthesizerTrack(song: Song) {
        val sampleRate = song.sampleRate.coerceIn(44100, 192000)
        val isDoubleFormat = song.bitDepth == 32
        
        // Define AudioTrack setup
        val format = if (isDoubleFormat) AudioFormat.ENCODING_PCM_16BIT else AudioFormat.ENCODING_PCM_16BIT
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            format
        ) * 2

        try {
            synthAudioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                format,
                bufferSize,
                AudioTrack.MODE_STREAM
            ).apply {
                // Link custom system equalizer
                try {
                    systemEqualizer = Equalizer(0, audioSessionId).apply {
                        enabled = true
                    }
                    applyBandsToSystemEqualizer()
                } catch (e: Exception) {
                    Log.e(tag, "System Equalizer setup on AudioTrack failed", e)
                }
                play()
            }
        } catch (e: Exception) {
            Log.e(tag, "AudioTrack init failed", e)
            return
        }

        // Sequential sound synthesizer job
        synthJob = CoroutineScope(Dispatchers.Default).launch {
            val sampleCount = 4096
            val buffer = ShortArray(sampleCount * 2) // Stereo

            var phase = 0.0
            var subPhase = 0.0
            var melodyPhase = 0.0
            var echoPhase = 0.0

            val sampleDurationMs = (sampleCount.toDouble() / sampleRate.toDouble()) * 1000.0

            while (isActive) {
                if (!_isPlaying.value) {
                    delay(10)
                    continue
                }

                // Check song completion
                if (synthPlaytimeMs >= song.duration) {
                    withContext(Dispatchers.Main) {
                        next()
                    }
                    break
                }

                val currentProgressFraction = synthPlaytimeMs.toFloat() / song.duration.toFloat()
                _progress.value = currentProgressFraction
                _playbackMs.value = synthPlaytimeMs

                // Core Procedural Synthesizer Algorithmic parameters depending on synth track path name:
                // We generate waves like: sine, triangle, modulated pulse wave, sub-bass
                val path = song.path
                
                // Track time tracker inside composition
                val beatTime = (synthPlaytimeMs / 1000.0) // overall seconds
                val bpm = if (path.contains("pulse")) 128.0 else if (path.contains("kaleido")) 140.0 else 72.0
                val beatDuration = 60.0 / bpm
                val currentBeat = beatTime / beatDuration
                
                // Real-world dynamic software equalizer simulation coefficients based on user EQ slides
                val lowGain = 1.0 + (eqBains[0] / 1500.0) // -15db -> 0.0, 0db -> 1.0, 15db -> 2.0
                val midGain = 1.0 + (eqBains[2] / 1500.0)
                val highGain = 1.0 + (eqBains[4] / 1500.0)

                // Define amplitude states for the Kaleidoscope view (dancing spectrum)
                var lowIntensity = 0f
                var midIntensity = 0f
                var highIntensity = 0f

                for (i in 0 until sampleCount) {
                    val t = beatTime + (i.toDouble() / sampleRate.toDouble())

                    var leftSample = 0.0
                    var rightSample = 0.0

                    when {
                        path.contains("celestial") -> {
                            // "Celestial Resonant Orbit" - Slow evolving polyphonic drone pads & filter sweeps
                            // Root chords: Cmaj7 (C2, G2, C3, E3, B3) -> Fmaj7 (F2, C3, F3, A3, E4)
                            val bar = (currentBeat / 4.0).toInt()
                            val isF = bar % 2 == 1
                            val f0 = if (isF) 174.61 / 4.0 else 261.63 / 4.0 // C1 vs F1 bass drone
                            val f1 = f0 * 1.5 // G or C fifth
                            val f2 = f0 * 2.0 // Octave
                            val f3 = if (isF) f0 * 2.5 else f0 * 3.0 // Third or fifth
                            val f4 = if (isF) f0 * 3.3 else f0 * 3.75 // Seventh or major third

                            // Sub bass (low band)
                            val baseWave = sin(2.0 * Math.PI * f0 * t) * 0.3 * lowGain
                            leftSample += baseWave
                            rightSample += baseWave
                            lowIntensity += Math.abs(baseWave).toFloat()

                            // Mid voices (chords)
                            val voice1 = sin(2.0 * Math.PI * f1 * t + 0.1 * sin(5.0 * t)) * 0.15
                            val voice2 = sin(2.0 * Math.PI * f2 * t + 0.2 * sin(3.0 * t)) * 0.12
                            val midWaves = (voice1 + voice2) * midGain
                            leftSample += midWaves * 0.8
                            rightSample += midWaves * 1.2
                            midIntensity += Math.abs(midWaves).toFloat()

                            // Bright high bells (high band) with filter sweep LFO
                            val sweepLfo = 0.4 + 0.3 * sin(2.0 * Math.PI * 0.05 * t)
                            val bellTrigger = t % 3.0
                            val bellEnv = Math.exp(-bellTrigger * 2.0)
                            if (bellTrigger < 1.5) {
                                val bellFreq = if (isF) 880.0 else 1046.5
                                val chime = sin(2.0 * Math.PI * bellFreq * t) * bellEnv * 0.25 * sweepLfo * highGain
                                leftSample += chime * 1.3
                                rightSample += chime * 0.7
                                highIntensity += Math.abs(chime).toFloat()
                            }
                        }

                        path.contains("pulse") -> {
                            // "Pulse Wave Ride" - High-res techno beat & synthetic sub-harmonics
                            // Sharp rhythmic kick drum synthesizer + stereo pulse-width modulated bassline
                            val step = (currentBeat * 4.0).toInt() % 16
                            val isKick = step % 4 == 0
                            val isHihat = step % 4 == 2 || (step % 2 == 1 && (step % 4 != 3))

                            // Kick synthesis
                            val kickTrigger = (t * 4.0 / beatDuration) % 1.0
                            val kickEnv = Math.exp(-kickTrigger * 20.0)
                            val kickFreq = 120.0 * Math.exp(-kickTrigger * 40.0)
                            val kickSound = sin(2.0 * Math.PI * kickFreq * kickTrigger) * kickEnv * 0.4 * lowGain
                            if (isKick) {
                                leftSample += kickSound
                                rightSample += kickSound
                                lowIntensity += Math.abs(kickSound).toFloat()
                            }

                            // Acid bassline arpeggio (Pulse shape with LFO PWM)
                            val bassNotes = doubleArrayOf(55.0, 55.0, 65.4, 55.0, 73.4, 55.0, 82.4, 55.0)
                            val activeNote = bassNotes[(step / 2) % bassNotes.size]
                            val bassTrigger = (t * 2.0 / beatDuration) % 1.0
                            val bassEnv = Math.exp(-bassTrigger * 5.0)
                            val lfoPwm = sin(2.0 * Math.PI * 0.1 * t)
                            // Synthesize pulse wave: +1 if sin > threshold else -1
                            val rawBass = sin(2.0 * Math.PI * activeNote * t)
                            val pulseBass = (if (rawBass > lfoPwm) 0.08 else -0.08) * bassEnv * midGain
                            leftSample += pulseBass * 1.1
                            rightSample += pulseBass * 0.9
                            midIntensity += Math.abs(pulseBass).toFloat()

                            // Hat high-frequency noise
                            val hatTrigger = (t * 4.0 / beatDuration) % 1.0
                            val hatEnv = Math.exp(-hatTrigger * 45.0)
                            val noise = (Math.random() * 2.0 - 1.0) * hatEnv * 0.07 * highGain
                            if (isHihat) {
                                leftSample += noise * 0.6
                                rightSample += noise * 1.4
                                highIntensity += Math.abs(noise).toFloat()
                            }
                        }

                        path.contains("kaleido") -> {
                            // "Kaleidoscope Symphony" - Fast geometrical arpeggios that visually explode!
                            // Sharp high-reverb melodic notes dancing back and forth in panning
                            val noteIdx = (currentBeat * 6.0).toInt() % 8
                            val scale = doubleArrayOf(261.63, 293.66, 311.13, 349.23, 392.00, 415.30, 466.16, 523.25) // Cm Natural scale
                            // Selected fast note sequence
                            val arpSeq = intArrayOf(0, 4, 3, 7, 5, 2, 6, 1)
                            val baseFreq = scale[arpSeq[noteIdx]]

                            val noteTrigger = (t * 6.0 / beatDuration) % 1.0
                            val env = Math.exp(-noteTrigger * 6.0)

                            // Spatial pan LFO
                            val pan = 0.5 + 0.45 * sin(2.0 * Math.PI * 0.5 * t)

                            // Synthesis: Combine fundamental triangle & square harmony
                            val triWave = Math.asin(sin(2.0 * Math.PI * baseFreq * t)) / (Math.PI / 2.0)
                            val sqHarmonic = if (sin(2.0 * Math.PI * baseFreq * 2.0 * t) > 0) 0.02 else -0.02
                            val melVoice = (triWave * 0.2 + sqHarmonic) * env * midGain

                            leftSample += melVoice * (1.0 - pan)
                            rightSample += melVoice * pan
                            midIntensity += Math.abs(melVoice).toFloat()

                            // Deep drone base (bass)
                            val subDrone = sin(2.0 * Math.PI * 65.41 * t) * 0.18 * lowGain
                            leftSample += subDrone
                            rightSample += subDrone
                            lowIntensity += Math.abs(subDrone).toFloat()

                            // High sparkles (high)
                            val sparkle = sin(2.0 * Math.PI * baseFreq * 4.0 * t) * env * 0.05 * highGain * (1.0 - pan)
                            leftSample += sparkle
                            rightSample += sparkle
                            highIntensity += Math.abs(sparkle).toFloat()
                        }

                        else -> {
                            // "Minimalist Echo Bells" - Clear resonance metallic bells with long reverberance
                            // FM bell synthesis
                            val chordTime = currentBeat / 8.0
                            val chords = arrayOf(
                                doubleArrayOf(220.0, 330.0, 523.25), // Am
                                doubleArrayOf(196.0, 293.66, 440.0), // G
                                doubleArrayOf(174.61, 261.63, 349.23), // F
                                doubleArrayOf(164.81, 246.94, 392.00)  // Em
                            )
                            val currentChord = chords[(chordTime.toInt()) % chords.size]

                            // Bell hit every 2 beats in turn
                            val step = currentBeat.toInt() % 4
                            val bellTrigger = (beatTime % (beatDuration * 2.0))
                            val bellEnv = Math.exp(-bellTrigger * 1.5)

                            // Play chord notes FM Synthesis: carrier + modulator
                            var chordOut = 0.0
                            for (v in currentChord.indices) {
                                val freq = currentChord[v]
                                val mod = sin(2.0 * Math.PI * (freq * 3.5) * t) * 1.8 * bellEnv
                                val carrier = sin(2.0 * Math.PI * freq * t + mod) * bellEnv * 0.12
                                chordOut += carrier
                            }

                            val sound = chordOut * midGain
                            leftSample += sound * 0.8
                            rightSample += sound * 1.2
                            midIntensity += Math.abs(sound).toFloat()

                            // Rich spatial stereo echo delay line simulation
                            val delayedTime = t - 0.25
                            val echoTrigger = (delayedTime % (beatDuration * 2.0))
                            val echoEnv = Math.exp(-echoTrigger * 1.2)
                            var echoOut = 0.0
                            for (v in currentChord.indices) {
                                val freq = currentChord[v]
                                val mod = sin(2.0 * Math.PI * (freq * 3.5) * delayedTime) * 1.8 * echoEnv
                                val carrier = sin(2.0 * Math.PI * freq * delayedTime + mod) * echoEnv * 0.06
                                echoOut += carrier
                            }
                            val echo = echoOut * highGain
                            leftSample += echo * 1.2
                            rightSample += echo * 0.8
                            highIntensity += Math.abs(echo).toFloat()

                            // Low drone (bass)
                            val subLow = sin(2.0 * Math.PI * (currentChord[0] / 2.0) * t) * 0.15 * lowGain
                            leftSample += subLow
                            rightSample += subLow
                            lowIntensity += Math.abs(subLow).toFloat()
                        }
                    }

                    // Clip signal to protect ears & avoid 16-bit integer overflow distortion
                    val leftValue = (leftSample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                    val rightValue = (rightSample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

                    buffer[i * 2] = leftValue
                    buffer[i * 2 + 1] = rightValue
                }

                // Push real synthesized short buffer to our streaming AudioTrack!
                synthAudioTrack?.write(buffer, 0, buffer.size)
                synthPlaytimeMs += sampleDurationMs.toLong()

                // Normalize intensities to update the flows for our dynamic visualizer!
                val avgSampleCount = sampleCount.toFloat()
                _currentAmplitude.value = ((lowIntensity + midIntensity + highIntensity) / (avgSampleCount * 3f)).coerceIn(0f, 1f)
                _freqLow.value = (lowIntensity / avgSampleCount).coerceIn(0.01f, 1f)
                _freqMid.value = (midIntensity / avgSampleCount).coerceIn(0.01f, 1f)
                _freqHigh.value = (highIntensity / avgSampleCount).coerceIn(0.01f, 1f)
            }
        }
    }

    private fun stopCurrentPlayback() {
        // Stop file playback
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
            mediaPlayer = null
            systemEqualizer?.release()
            systemEqualizer = null
        } catch (e: Exception) {
            Log.e(tag, "Error releasing MediaPlayer", e)
        }

        // Stop keyboard synthesizer loop and release track
        _isPlaying.value = false
        synthJob?.cancel()
        synthJob = null
        try {
            synthAudioTrack?.let { track ->
                track.stop()
                track.release()
            }
            synthAudioTrack = null
        } catch (e: Exception) {
            Log.e(tag, "Error releasing synth AudioTrack", e)
        }
    }

    // Trigger update on widget
    private fun updateWidgets() {
        try {
            val intent = android.content.Intent("com.example.action.UPDATE_WIDGET")
            context.sendBroadcast(intent)
        } catch (e: Exception) {
            Log.e(tag, "Error broadcasting widget update", e)
        }
    }

    // Release whole player resource
    fun release() {
        stopCurrentPlayback()
        sleepTimerJob?.cancel()
        coroutineScope.cancel()
    }
}
