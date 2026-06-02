package com.example.player

import android.content.Context

object PlayerControllerHolder {
    @Volatile
    private var instance: AudioPlayerManager? = null

    fun get(context: Context): AudioPlayerManager {
        return instance ?: synchronized(this) {
            val i = instance ?: AudioPlayerManager(context.applicationContext)
            instance = i
            i
        }
    }
}
