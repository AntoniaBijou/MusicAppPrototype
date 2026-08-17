package com.projet.musique.features.music

import com.projet.musique.features.music.model.PlayerState
import com.projet.musique.features.music.model.Song
import kotlinx.coroutines.flow.StateFlow

/**
 * Abstraction KMP du lecteur audio natif.
 *
 * Chaque plateforme fournit son implémentation `actual` :
 *  - Android   → MediaController → MusicPlaybackService (ExoPlayer) — lecture arrière-plan
 *  - JVM/Desktop → javax.sound.sampled.SourceDataLine
 *  - iOS       → AVFoundation.AVPlayer
 *
 * La source de vérité de l'état est le lecteur natif lui-même (pas l'UI).
 * [state] est un flux observable mis à jour par le natif.
 */
expect class NativeAudioPlayer() {
    val state: StateFlow<PlayerState>
    fun connect()
    fun release()
    fun setQueue(songs: List<Song>, startIndex: Int)
    fun play()
    fun pause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
}
