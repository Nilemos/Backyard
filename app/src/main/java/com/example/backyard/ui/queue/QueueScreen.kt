package com.example.backyard.ui.queue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.backyard.R
import com.example.backyard.ui.components.PlaylistNameDialog
import com.example.backyard.ui.components.TrackRow
import com.example.backyard.ui.util.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    onBackClick: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
) {
    val viewModel: QueueViewModel = hiltViewModel()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    var isSaveDialogVisible by remember { mutableStateOf(false) }

    val queue = playerState.queue
    val currentTrackIndex = queue.indexOfFirst { track ->
        track.id == playerState.currentTrack?.id
    }
    val listState = rememberLazyListState()

    LaunchedEffect(currentTrackIndex) {
        if (currentTrackIndex > 0) {
            listState.scrollToItem(currentTrackIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.queue_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { isSaveDialogVisible = true },
                        enabled = queue.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = stringResource(R.string.save_queue_as_playlist),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.queue_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
            ) {
                item {
                    Text(
                        text = "${pluralStringResource(R.plurals.playlist_tracks_count, queue.size, queue.size)} · " +
                            formatDuration(queue.sumOf { track -> track.durationMs }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                itemsIndexed(
                    items = queue,
                    key = { _, track -> track.id },
                ) { _, track ->
                    TrackRow(
                        track = track,
                        isCurrent = track.id == playerState.currentTrack?.id,
                        isFavorite = track.id in favoriteIds,
                        onClick = {
                            viewModel.onTrackClick(track.id)
                        },
                        onFavoriteClick = {
                            viewModel.onToggleFavorite(track.id)
                        },
                    )
                }
            }
        }
    }

    if (isSaveDialogVisible) {
        PlaylistNameDialog(
            title = stringResource(R.string.save_queue_as_playlist),
            initialName = "",
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                viewModel.onSaveAsPlaylist(name)?.let { playlist ->
                    onPlaylistClick(playlist.id)
                }
                isSaveDialogVisible = false
            },
            onDismiss = { isSaveDialogVisible = false },
        )
    }
}