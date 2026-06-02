package com.example.data

import android.content.Context
import android.provider.MediaStore
import android.util.Log

class SongScanner(private val context: Context, private val songDao: SongDao) {

    private val tag = "SongScanner"

    suspend fun scanLocalSongs(): Int {
        var scannedCount = 0
        val contentResolver = context.contentResolver
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        
        // Define projection fields
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA
        )

        // Query only music
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        try {
            val cursor = contentResolver.query(uri, projection, selection, null, null)
            cursor?.use { cur ->
                val idCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (cur.moveToNext()) {
                    val title = cur.getString(titleCol) ?: "Desconocido"
                    val artist = cur.getString(artistCol) ?: "Artista Desconocido"
                    val album = cur.getString(albumCol) ?: "Álbum Desconocido"
                    val duration = cur.getLong(durationCol)
                    val path = cur.getString(dataCol) ?: continue

                    // Deduce formatting parameters from file name
                    val lowerPath = path.lowercase()
                    val (format, isHiRes, sampleRate, bitDepth, bitRate) = when {
                        lowerPath.endsWith(".flac") -> {
                            val isHighDepth = lowerPath.contains("24bit") || true
                            val sr = if (lowerPath.contains("96")) 96000 else if (lowerPath.contains("192")) 192000 else 48000
                            val depth = if (lowerPath.contains("24")) 24 else 16
                            // High Fidelity lossless FLAC
                            NativeAudioSpec("FLAC", true, sr, depth, 2400)
                        }
                        lowerPath.endsWith(".wav") -> {
                            NativeAudioSpec("WAV", true, 96000, 24, 4608)
                        }
                        lowerPath.endsWith(".dsf") || lowerPath.endsWith(".dff") -> {
                            NativeAudioSpec("DSD", true, 2822400, 1, 5644)
                        }
                        lowerPath.endsWith(".m4a") || lowerPath.endsWith(".alac") -> {
                            NativeAudioSpec("ALAC", true, 44100, 16, 900)
                        }
                        else -> {
                            NativeAudioSpec("MP3", false, 44100, 16, 320)
                        }
                    }

                    // Check if song already exists in database with this path to avoid duplicates
                    val existingSongs = songDao.getAllSongs()
                    val match = existingSongs.firstOrNull { it.path == path }

                    if (match == null) {
                        val newSong = Song(
                            title = title,
                            artist = artist,
                            album = album,
                            duration = if (duration > 0) duration else 120000L,
                            path = path,
                            format = format,
                            isHiRes = isHiRes,
                            sampleRate = sampleRate,
                            bitDepth = bitDepth,
                            bitRate = bitRate
                        )
                        songDao.insertSong(newSong)
                        scannedCount++
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed scanning media files", e)
        }

        return scannedCount
    }

    private data class NativeAudioSpec(
        val format: String,
        val isHiRes: Boolean,
        val sampleRate: Int,
        val bitDepth: Int,
        val bitRate: Int
    )
}
