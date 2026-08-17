package com.projet.musique.features.music

import android.content.ComponentName
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.projet.musique.MusicPlaybackService
import com.projet.musique.core.AndroidContextProvider
import com.projet.musique.features.music.model.PlayerState
import com.projet.musique.features.music.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

actual class NativeAudioPlayer {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var allSongs: List<Song> = emptyList()

    private val _state = MutableStateFlow(PlayerState())
    actual val state: StateFlow<PlayerState> = _state.asStateFlow()

    // Listener Media3 → met à jour le StateFlow partagé
    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean)            = refreshState()
        override fun onMediaItemTransition(item: MediaItem?, reason: Int) = refreshState()
        override fun onPlaybackStateChanged(state: Int)                = refreshState()
    }

    actual fun connect() {
        val ctx   = AndroidContextProvider.context
        val token = SessionToken(ctx, ComponentName(ctx, MusicPlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(playerListener)
                refreshState()
            }
        }, MoreExecutors.directExecutor())
    }

    actual fun release() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        _state.value = PlayerState()
    }

    actual fun setQueue(songs: List<Song>, startIndex: Int) {
        allSongs = songs
        controller?.run {
            setMediaItems(songs.map { it.toMediaItem() }, startIndex, /* startPositionMs= */ 0L)
            prepare()
            play()
        }
    }

    actual fun play()     { controller?.play() }
    actual fun pause()    { controller?.pause() }
    actual fun next()     { controller?.seekToNextMediaItem() }
    actual fun previous() { controller?.seekToPreviousMediaItem() }
    actual fun seekTo(positionMs: Long) { controller?.seekTo(positionMs) }

    private fun refreshState() {
        val ctrl  = controller ?: return
        val index = ctrl.currentMediaItemIndex.coerceAtLeast(0)
        _state.value = PlayerState(
            currentSong            = allSongs.getOrNull(index),
            isPlaying              = ctrl.isPlaying,
            currentPositionSeconds = (ctrl.currentPosition / 1000).toInt(),
            queue                  = allSongs.drop(index + 1)
        )
    }
}

private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(audioUrl)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .build()
    )
    .build()
