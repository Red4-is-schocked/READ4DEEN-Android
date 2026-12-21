package com.read4deen.app

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Plays a full-surah recitation (Mishary Alafasy) streamed from the AlQuran Cloud CDN. */
object AudioPlayer {
    var isPlaying by mutableStateOf(false)
        private set
    var currentSurah by mutableStateOf<Int?>(null)
        private set

    private var player: MediaPlayer? = null
    private var prepared = false

    fun toggle(surah: Int) {
        val p = player
        if (currentSurah == surah && p != null) {
            if (isPlaying) {
                if (prepared) p.pause()
                isPlaying = false
            } else {
                if (prepared) p.start()
                isPlaying = true
            }
            return
        }
        start(surah)
    }

    private fun start(surah: Int) {
        stop()
        val mp = MediaPlayer()
        player = mp
        prepared = false
        currentSurah = surah
        isPlaying = true
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource("https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/$surah.mp3")
            mp.setOnPreparedListener {
                prepared = true
                if (isPlaying && player === it) it.start()
            }
            mp.setOnCompletionListener { if (player === it) stop() }
            mp.setOnErrorListener { m, _, _ ->
                if (player === m) stop()
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        val p = player
        player = null
        prepared = false
        try { p?.release() } catch (_: Exception) { }
        isPlaying = false
        currentSurah = null
    }
}
