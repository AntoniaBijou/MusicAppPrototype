package com.projet.musique.features.music.model

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val audioUrl: String,
    val coverUrl: String = ""
)

data class PlayerState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val currentPositionSeconds: Int = 0,
    val queue: List<Song> = emptyList()
)
