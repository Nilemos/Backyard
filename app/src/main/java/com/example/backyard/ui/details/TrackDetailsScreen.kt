package com.example.backyard.ui.details

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOneOn
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ShuffleOn
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.backyard.R
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.player.RepeatMode
import com.example.backyard.ui.components.AudioWaveSeekBar
import com.example.backyard.ui.components.TrackArtwork
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackDetailsScreen(
    onBackClick: () -> Unit,
) {
    val viewModel: TrackDetailsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val track = uiState.track
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistIdsWithTrack by viewModel.playlistIdsWithTrack.collectAsStateWithLifecycle()

    var isAddToPlaylistVisible by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val currentOnBackClick by rememberUpdatedState(onBackClick)
    val currentOnNextClick by rememberUpdatedState(viewModel::onNextClick)
    val currentOnPreviousClick by rememberUpdatedState(viewModel::onPreviousClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var totalDragPx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDragPx = 0f },
                    onDragEnd = {
                        if (abs(totalDragPx) >= TRACK_SWITCH_SWIPE_THRESHOLD.toPx()) {
                            if (totalDragPx < 0f) {
                                currentOnNextClick()
                            } else {
                                currentOnPreviousClick()
                            }
                        }
                        totalDragPx = 0f
                    },
                    onDragCancel = { totalDragPx = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        totalDragPx += dragAmount
                        change.consume()
                    },
                )
            }
            .pointerInput(Unit) {
                detectSwipeDown(
                    isEnabled = { scrollState.value == 0 },
                    onSwipeDown = { currentOnBackClick() },
                )
            },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                title = { Text(stringResource(R.string.now_playing)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    if (track != null) {
                        IconButton(onClick = { isAddToPlaylistVisible = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = stringResource(R.string.add_to_playlist),
                            )
                        }
                        IconButton(onClick = viewModel::onToggleFavoriteClick) {
                            Icon(
                                imageVector = if (isFavorite) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (isFavorite) {
                                        R.string.remove_from_favorites
                                    } else {
                                        R.string.add_to_favorites
                                    },
                                ),
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
            if (track == null) {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                TrackDetailsContent(
                    track = track,
                    uiState = uiState,
                    scrollState = scrollState,
                    onPlayPauseClick = viewModel::onPlayPauseClick,
                    onSeekTo = viewModel::onSeekTo,
                    onNextClick = viewModel::onNextClick,
                    onPreviousClick = viewModel::onPreviousClick,
                    onToggleShuffleClick = viewModel::onToggleShuffleClick,
                    onCycleRepeatClick = viewModel::onCycleRepeatClick,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }

    if (isAddToPlaylistVisible) {
        AddToPlaylistDialog(
            playlists = playlists,
            playlistIdsWithTrack = playlistIdsWithTrack,
            onTogglePlaylist = viewModel::onToggleTrackInPlaylist,
            onCreateAndAdd = viewModel::onCreateAndAddToPlaylist,
            onDismiss = { isAddToPlaylistVisible = false },
        )
    }
}

@Composable
private fun TrackDetailsContent(
    track: Track,
    uiState: TrackDetailsUiState,
    scrollState: ScrollState,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onToggleShuffleClick: () -> Unit,
    onCycleRepeatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val durationMs = uiState.durationMs.takeIf { it > 0L } ?: track.durationMs
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TrackArtwork(
            uri = track.albumArtUri,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            cornerRadius = 16.dp,
        )
        Spacer(Modifier.size(24.dp))
        Text(
            text = track.title ?: stringResource(R.string.unknown_title),
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = track.artist ?: stringResource(R.string.unknown_artist),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        track.album?.let { album ->
            Text(
                text = album,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.size(32.dp))
        AudioWaveSeekBar(
            positionMs = uiState.positionMs,
            durationMs = durationMs,
            onSeekTo = onSeekTo,
        )
        Spacer(Modifier.size(16.dp))
        PlaybackModeControls(
            isShuffleEnabled = uiState.isShuffleEnabled,
            repeatMode = uiState.repeatMode,
            onToggleShuffleClick = onToggleShuffleClick,
            onCycleRepeatClick = onCycleRepeatClick,
        )
        Spacer(Modifier.size(8.dp))
        PlaybackControls(
            isPlaying = uiState.isPlaying,
            isBuffering = uiState.isBuffering,
            onPlayPauseClick = onPlayPauseClick,
            onNextClick = onNextClick,
            onPreviousClick = onPreviousClick,
        )
    }
}

@Composable
private fun PlaybackModeControls(
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffleClick: () -> Unit,
    onCycleRepeatClick: () -> Unit,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleShuffleClick) {
            Icon(
                imageVector = if (isShuffleEnabled) {
                    Icons.Filled.ShuffleOn
                } else {
                    Icons.Filled.Shuffle
                },
                contentDescription = stringResource(R.string.shuffle),
                tint = if (isShuffleEnabled) activeColor else inactiveColor,
            )
        }
        IconButton(onClick = onCycleRepeatClick) {
            val icon = when (repeatMode) {
                RepeatMode.OFF -> Icons.Filled.Repeat
                RepeatMode.ALL -> Icons.Filled.RepeatOn
                RepeatMode.ONE -> Icons.Filled.RepeatOneOn
            }
            val description = when (repeatMode) {
                RepeatMode.OFF -> R.string.repeat_off
                RepeatMode.ALL -> R.string.repeat_all
                RepeatMode.ONE -> R.string.repeat_one
            }
            Icon(
                imageVector = icon,
                contentDescription = stringResource(description),
                tint = if (repeatMode == RepeatMode.OFF) inactiveColor else activeColor,
            )
        }
    }
}

@Composable
private fun PlaybackControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onPreviousClick,
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = stringResource(R.string.previous_track),
            )
        }
        Spacer(Modifier.width(24.dp))
        FilledIconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier.size(80.dp),
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.pause else R.string.play,
                    ),
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.width(24.dp))
        IconButton(
            onClick = onNextClick,
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = stringResource(R.string.next_track),
            )
        }
    }
}

private suspend fun PointerInputScope.detectSwipeDown(
    isEnabled: () -> Boolean,
    onSwipeDown: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(
            requireUnconsumed = false,
            pass = PointerEventPass.Initial,
        )
        var totalX = 0f
        var totalY = 0f
        var tracking = true
        var consumingDrag = false

        while (tracking) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) {
                if (consumingDrag && totalY >= SWIPE_DOWN_THRESHOLD.toPx()) {
                    onSwipeDown()
                }
                tracking = false
                continue
            }

            val delta = change.positionChange()
            totalX += delta.x
            totalY += delta.y

            if (!consumingDrag) {
                val touchSlop = viewConfiguration.touchSlop
                if (abs(totalY) > touchSlop && abs(totalY) > abs(totalX)) {
                    if (totalY > 0f && isEnabled()) {
                        consumingDrag = true
                    } else {
                        tracking = false
                    }
                } else if (abs(totalX) > touchSlop) {
                    tracking = false
                }
            }

            if (consumingDrag) {
                change.consume()
            }
        }
    }
}

private val TRACK_SWITCH_SWIPE_THRESHOLD = 56.dp
private val SWIPE_DOWN_THRESHOLD = 64.dp