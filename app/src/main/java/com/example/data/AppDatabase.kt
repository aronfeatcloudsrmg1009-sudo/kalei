package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Song::class, Playlist::class, PlaylistSongCrossRef::class, EqPreset::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun eqPresetDao(): EqPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kaleido_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDefaultPresets(database.eqPresetDao())
                    populateDefaultDemoSongs(database.songDao())
                }
            }
        }

        private suspend fun populateDefaultPresets(dao: EqPresetDao) {
            dao.insertPreset(EqPreset(name = "Original / Plana", band0 = 0, band1 = 0, band2 = 0, band3 = 0, band4 = 0, isCustom = false))
            dao.insertPreset(EqPreset(name = "Súper Bajo (Bass)", band0 = 800, band1 = 500, band2 = 200, band3 = 0, band4 = -200, isCustom = false))
            dao.insertPreset(EqPreset(name = "Vocal Nítido", band0 = -300, band1 = 100, band2 = 600, band3 = 800, band4 = 400, isCustom = false))
            dao.insertPreset(EqPreset(name = "Electrónica Inmersiva", band0 = 600, band1 = 300, band2 = -100, band3 = 400, band4 = 700, isCustom = false))
            dao.insertPreset(EqPreset(name = "Clásica Pura", band0 = 400, band1 = 200, band2 = 100, band3 = 300, band4 = 500, isCustom = false))
            dao.insertPreset(EqPreset(name = "Acústico Relajante", band0 = 200, band1 = 400, band2 = 300, band3 = 200, band4 = 100, isCustom = false))
        }

        private suspend fun populateDefaultDemoSongs(dao: SongDao) {
            dao.insertSongs(listOf(
                Song(
                    title = "Celestial Resonant Orbit",
                    artist = "Kaleido Lab",
                    album = "Esferas Cósmicas",
                    duration = 180000,
                    path = "synth://celestial",
                    format = "FLAC",
                    isHiRes = true,
                    sampleRate = 96000,
                    bitDepth = 24,
                    bitRate = 2822
                ),
                Song(
                    title = "Pulse Wave Ride",
                    artist = "Modulator Pro",
                    album = "Subharmonicos V1",
                    duration = 120000,
                    path = "synth://pulse",
                    format = "WAV",
                    isHiRes = true,
                    sampleRate = 192000,
                    bitDepth = 32,
                    bitRate = 12288
                ),
                Song(
                    title = "Kaleidoscope Symphony",
                    artist = "Polymorph Duo",
                    album = "Simas Visuales",
                    duration = 150000,
                    path = "synth://kaleido",
                    format = "FLAC",
                    isHiRes = true,
                    sampleRate = 48000,
                    bitDepth = 24,
                    bitRate = 1411
                ),
                Song(
                    title = "Minimalist Echo Bells",
                    artist = "Aura Bloom",
                    album = "Silencio Cuántico",
                    duration = 240000,
                    path = "synth://bells",
                    format = "FLAC",
                    isHiRes = false,
                    sampleRate = 44100,
                    bitDepth = 16,
                    bitRate = 850
                )
            ))
        }
    }
}
