package com.projet.musique.features.music

import com.projet.musique.features.music.model.PlayerState
import com.projet.musique.features.music.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFoundation.AVAudioSession
import platform.AVFoundation.AVAudioSessionCategoryPlayback
import platform.AVFoundation.AVAudioSessionInterruptionNotification
import platform.AVFoundation.AVAudioSessionInterruptionTypeBegan
import platform.AVFoundation.AVAudioSessionInterruptionTypeKey
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

actual class NativeAudioPlayer {

    private val _state = MutableStateFlow(PlayerState())
    actual val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var player: AVPlayer? = null
    private var allSongs: List<Song> = emptyList()
    private var currentIndex: Int = 0
    private val observers = mutableListOf<Any>()

    // ─── Cycle de vie ─────────────────────────────────────────────────────────

    actual fun connect() {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, error = null)
        session.setActive(true, error = null)
        registerRemoteCommands()
        registerInterruptionObserver()
    }

    actual fun release() {
        observers.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) }
        observers.clear()
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        center.playCommand.removeTarget(null)
        center.pauseCommand.removeTarget(null)
        center.nextTrackCommand.removeTarget(null)
        center.previousTrackCommand.removeTarget(null)
        center.changePlaybackPositionCommand.removeTarget(null)
        player?.pause()
        player = null
        _state.value = PlayerState()
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
        AVAudioSession.sharedInstance().setActive(false, error = null)
    }

    // ─── File d'attente ────────────────────────────────────────────────────────

    actual fun setQueue(songs: List<Song>, startIndex: Int) {
        allSongs = songs
        playAtIndex(startIndex)
    }

    // ─── Contrôles ────────────────────────────────────────────────────────────

    actual fun play() {
        player?.play()
        _state.value = _state.value.copy(isPlaying = true)
        syncNowPlayingInfo()
    }

    actual fun pause() {
        player?.pause()
        _state.value = _state.value.copy(isPlaying = false)
        syncNowPlayingInfo()
    }

    actual fun next() {
        val nextIdx = currentIndex + 1
        if (nextIdx < allSongs.size) {
            playAtIndex(nextIdx)
        } else {
            player?.pause()
            player = null
            _state.value = PlayerState()
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
        }
    }

    actual fun previous() {
        playAtIndex((currentIndex - 1).coerceAtLeast(0))
    }

    actual fun seekTo(positionMs: Long) {
        val seconds = positionMs / 1000.0
        player?.seekToTime(CMTimeMakeWithSeconds(seconds, 1000))
        _state.value = _state.value.copy(currentPositionSeconds = seconds.toInt())
        syncNowPlayingInfo(elapsedSeconds = seconds)
    }

    // ─── Interne ──────────────────────────────────────────────────────────────

    private fun playAtIndex(index: Int) {
        currentIndex = index
        val song = allSongs.getOrNull(index) ?: return
        val nsUrl = NSURL.URLWithString(song.audioUrl) ?: return
        val item = AVPlayerItem.playerItemWithURL(nsUrl)

        val endObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = null
        ) { _ -> next() }
        observers.add(endObserver)

        player = AVPlayer.playerWithPlayerItem(item)
        player?.play()
        _state.value = PlayerState(
            currentSong = song,
            isPlaying = true,
            currentPositionSeconds = 0,
            queue = allSongs.drop(index + 1)
        )
        syncNowPlayingInfo(elapsedSeconds = 0.0)
    }

    private fun registerRemoteCommands() {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        center.playCommand.addTargetWithHandler { _ ->
            play()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.pauseCommand.addTargetWithHandler { _ ->
            pause()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.nextTrackCommand.addTargetWithHandler { _ ->
            next()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.previousTrackCommand.addTargetWithHandler { _ ->
            previous()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.changePlaybackPositionCommand.addTargetWithHandler { event ->
            val e = event as? MPChangePlaybackPositionCommandEvent
                ?: return@addTargetWithHandler MPRemoteCommandHandlerStatusCommandFailed
            seekTo((e.positionTime * 1000).toLong())
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private fun registerInterruptionObserver() {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVAudioSessionInterruptionNotification,
            `object` = null,
            queue = null
        ) { notification ->
            val typeValue = notification?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber
            if (typeValue?.unsignedLongValue == AVAudioSessionInterruptionTypeBegan) pause()
        }
        observers.add(observer)
    }

    @Suppress("UNCHECKED_CAST")
    private fun syncNowPlayingInfo(elapsedSeconds: Double = _state.value.currentPositionSeconds.toDouble()) {
        val song = _state.value.currentSong ?: run {
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
            return
        }
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = mutableMapOf<Any?, Any>(
            MPMediaItemPropertyTitle to song.title,
            MPMediaItemPropertyArtist to song.artist,
            MPMediaItemPropertyAlbumTitle to song.album,
            MPMediaItemPropertyPlaybackDuration to song.durationSeconds.toDouble(),
            MPNowPlayingInfoPropertyElapsedPlaybackTime to elapsedSeconds,
            MPNowPlayingInfoPropertyPlaybackRate to if (_state.value.isPlaying) 1.0 else 0.0
        )
    }
}
