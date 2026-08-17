package com.projet.musique.features.music

import com.projet.musique.features.music.model.PlayerState
import com.projet.musique.features.music.model.Song
import java.net.URL
import javax.sound.sampled.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lecteur audio Desktop (JVM / Windows).
 * Streaming via javax.sound.sampled.SourceDataLine.
 * Formats natifs : WAV, AIFF, AU. MP3 nécessite mp3spi sur le classpath (déjà ajouté).
 */
actual class NativeAudioPlayer {

    private val _state = MutableStateFlow(PlayerState())
    actual val state: StateFlow<PlayerState> = _state.asStateFlow()

    @Volatile private var stopped = false
    @Volatile private var paused  = false
    private var thread: Thread? = null
    private var line: SourceDataLine? = null

    private var allSongs: List<Song> = emptyList()
    private var currentIndex: Int = 0

    actual fun connect()  { /* no-op JVM — pas de service distant */ }
    actual fun release()  { stopAudio(); _state.value = PlayerState() }

    actual fun setQueue(songs: List<Song>, startIndex: Int) {
        allSongs = songs
        playAtIndex(startIndex)
    }

    actual fun play() {
        paused = false
        line?.start()
        _state.value = _state.value.copy(isPlaying = true)
    }

    actual fun pause() {
        paused = true
        line?.stop()
        _state.value = _state.value.copy(isPlaying = false)
    }

    actual fun next() {
        val nextIdx = currentIndex + 1
        if (nextIdx < allSongs.size) playAtIndex(nextIdx)
        else { stopAudio(); _state.value = PlayerState() }
    }

    actual fun previous() {
        playAtIndex((currentIndex - 1).coerceAtLeast(0))
    }

    actual fun seekTo(positionMs: Long) { /* non implémenté sur SourceDataLine */ }

    // ─── Internes ────────────────────────────────────────────────────────────

    private fun playAtIndex(index: Int) {
        currentIndex = index
        val song = allSongs.getOrNull(index) ?: run { stopAudio(); return }
        _state.value = PlayerState(
            currentSong = song,
            isPlaying   = true,
            currentPositionSeconds = 0,
            queue       = allSongs.drop(index + 1)
        )
        startStreaming(song.audioUrl)
    }

    private fun startStreaming(url: String) {
        stopAudio()
        stopped = false
        paused  = false

        thread = Thread {
            val finishedNaturally = runCatching {
                val rawStream   = AudioSystem.getAudioInputStream(URL(url))
                val baseFormat  = rawStream.format

                val (pcmFormat, audioStream) = when (baseFormat.encoding) {
                    AudioFormat.Encoding.PCM_SIGNED,
                    AudioFormat.Encoding.PCM_UNSIGNED -> baseFormat to rawStream
                    else -> {
                        val target = AudioFormat(
                            AudioFormat.Encoding.PCM_SIGNED,
                            baseFormat.sampleRate, 16, baseFormat.channels,
                            baseFormat.channels * 2, baseFormat.sampleRate, false
                        )
                        target to AudioSystem.getAudioInputStream(target, rawStream)
                    }
                }

                val info       = DataLine.Info(SourceDataLine::class.java, pcmFormat)
                val sourceLine = (AudioSystem.getLine(info) as SourceDataLine)
                    .also { it.open(pcmFormat); it.start() }
                line = sourceLine

                val buffer = ByteArray(4096)
                var n: Int
                while (!stopped) {
                    while (paused && !stopped) Thread.sleep(50)
                    n = audioStream.read(buffer, 0, buffer.size)
                    if (n == -1) break
                    if (!stopped) sourceLine.write(buffer, 0, n)
                }

                sourceLine.drain()
                sourceLine.stop()
                sourceLine.close()
                audioStream.close()
                rawStream.close()
                !stopped  // true = terminé naturellement (fin de piste)
            }.getOrDefault(false)

            // Enchaînement automatique en fin de piste
            if (finishedNaturally) next()
        }.also { it.isDaemon = true; it.start() }
    }

    private fun stopAudio() {
        stopped = true
        paused  = false
        line?.stop()
        line?.close()
        line = null
        thread?.interrupt()
        thread = null
    }
}
