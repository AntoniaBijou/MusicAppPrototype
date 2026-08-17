package com.projet.musique.features.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.projet.musique.features.music.model.PlayerState
import com.projet.musique.features.music.model.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicCatalogScreen(
    onDeconnecter: () -> Unit,
    playerService: AudioPlayerService = remember { AudioPlayerService() }
) {
    val state by playerService.state.collectAsState()

    // Connexion au service au montage, libération à la sortie de la composition
    DisposableEffect(playerService) {
        playerService.connect()
        onDispose { playerService.dispose() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Catalogue Musical", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "KMP Prototype",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onDeconnecter) {
                        Text("Déconnecter", color = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        bottomBar = {
            state.currentSong?.let { song ->
                NowPlayingBar(
                    song = song,
                    isPlaying = state.isPlaying,
                    onPrevious = { playerService.playPrevious() },
                    onPlayPause = { playerService.togglePlayPause() },
                    onNext = { playerService.playNext() }
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = paddingValues
        ) {
            // ─── En-tête catalogue ───────────────────────────────────
            item {
                Text(
                    text = "Titres disponibles (${playerService.catalogue.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            // ─── Liste  ──────────────────────────────────
            items(playerService.catalogue, key = { it.id }) { song ->
                SongRow(
                    song = song,
                    isCurrentSong = song.id == state.currentSong?.id,
                    isQueued = false,
                    onClick = { playerService.playSong(song) }
                )
            }

            // ─── File d'attente "Up Next" ────────────────────────────
            if (state.queue.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Text(
                        text = "⏭  À suivre (Up Next) — ${state.queue.size} titres",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                items(state.queue, key = { "q_${it.id}" }) { song ->
                    SongRow(
                        song = song,
                        isCurrentSong = false,
                        isQueued = true,
                        onClick = { playerService.playSong(song) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

// ─── Composant : ligne d'un titre ───────────────────────────────────────────

@Composable
fun SongRow(
    song: Song,
    isCurrentSong: Boolean,
    isQueued: Boolean,
    onClick: () -> Unit
) {
    val containerColor = when {
        isCurrentSong -> MaterialTheme.colorScheme.primaryContainer
        isQueued      -> MaterialTheme.colorScheme.surface
        else          -> MaterialTheme.colorScheme.surface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(containerColor)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pochette (placeholder coloré)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (isCurrentSong) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isCurrentSong) "▶" else "♪",
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentSong) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Infos titre
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrentSong) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.album} · ${formatDuration(song.durationSeconds)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Indicateur "En lecture"
        if (isCurrentSong) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "EN LECTURE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ─── Composant : barre "Now Playing" fixée en bas ───────────────────────────

@Composable
fun NowPlayingBar(
    song: Song,
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pochette mini
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text("▶", color = MaterialTheme.colorScheme.onPrimary)
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Titre & artiste
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bouton Précédent
            FilledTonalIconButton(onClick = onPrevious) {
                Text("⏮", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Bouton Jouer / Pause
            FilledIconButton(onClick = onPlayPause) {
                Text(if (isPlaying) "⏸" else "▶", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Bouton Suivant
            FilledTonalIconButton(onClick = onNext) {
                Text("⏭", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}


private fun formatDuration(seconds: Int): String {
    val min = seconds / 60
    val sec = seconds % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}
