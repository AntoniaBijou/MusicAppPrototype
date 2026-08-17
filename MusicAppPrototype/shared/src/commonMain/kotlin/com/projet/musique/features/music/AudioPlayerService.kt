package com.projet.musique.features.music

import com.projet.musique.features.music.model.PlayerState
import com.projet.musique.features.music.model.Song
import kotlinx.coroutines.flow.StateFlow

/**
 * Façade commonMain exposée à l'UI.
 * La source de vérité de l'état est désormais [NativeAudioPlayer.state],
 * alimenté côté Android par ExoPlayer via MediaController.
 */
class AudioPlayerService {

    val catalogue: List<Song> = listOf(
        Song("1",  "Electronic Groove",  "SoundHelix", "Demo Album 1", 340,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"),
        Song("2",  "Soft Piano",         "SoundHelix", "Demo Album 1", 298,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"),
        Song("3",  "Ambient Journey",    "SoundHelix", "Demo Album 2", 371,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3"),
        Song("4",  "Upbeat Synth",       "SoundHelix", "Demo Album 2", 317,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3"),
        Song("5",  "Cinematic Theme",    "SoundHelix", "Demo Album 3", 352,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3"),
        Song("6",  "Deep Bass",          "SoundHelix", "Demo Album 3", 289,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3"),
        Song("7",  "Lounge Beats",       "SoundHelix", "Demo Album 4", 408,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3"),
        Song("8",  "Rock Instrumental",  "SoundHelix", "Demo Album 4", 263,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3"),
        Song("9",  "Jazz Fusion",        "SoundHelix", "Demo Album 5", 334,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3"),
        Song("10", "Orchestral Rise",    "SoundHelix", "Demo Album 5", 276,
             audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3")
    )

    private val nativePlayer = NativeAudioPlayer()

    // L'UI observe ce flux directement ; il est alimenté par ExoPlayer sur Android
    val state: StateFlow<PlayerState> = nativePlayer.state

    // ─── Cycle de vie ────────────────────────────────────────────────────────

    fun connect() = nativePlayer.connect()
    fun dispose() = nativePlayer.release()

    // ─── Commandes ───────────────────────────────────────────────────────────

    fun playSong(song: Song) {
        val index = catalogue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        nativePlayer.setQueue(catalogue, index)
    }

    fun togglePlayPause() {
        if (nativePlayer.state.value.isPlaying) nativePlayer.pause()
        else nativePlayer.play()
    }

    fun playNext()     = nativePlayer.next()
    fun playPrevious() = nativePlayer.previous()
}
