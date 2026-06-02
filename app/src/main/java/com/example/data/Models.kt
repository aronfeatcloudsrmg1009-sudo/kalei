package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long, // in ms
    val path: String, // file path, or "synth://name"
    val format: String, // "FLAC", "WAV", "MP3"
    val isHiRes: Boolean,
    val sampleRate: Int, // e.g. 192000 for 192kHz
    val bitDepth: Int, // e.g. 24, 16
    val bitRate: Int // kbps
) {
    val isBuiltIn: Boolean
        get() = path.startsWith("synth://")
}

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_song_cross_ref",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = Playlist::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Song::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("playlistId"),
        Index("songId")
    ]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long
)

@Entity(tableName = "eq_presets")
data class EqPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val band0: Int, // Gain in millibels (e.g., -1500 to 1500)
    val band1: Int,
    val band2: Int,
    val band3: Int,
    val band4: Int,
    val isCustom: Boolean = true
)
