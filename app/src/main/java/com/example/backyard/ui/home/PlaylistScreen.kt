package com.example.backyard.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.backyard.R
import com.example.backyard.domain.model.Playlist
import com.example.backyard.ui.components.PlaylistNameDialog
import com.example.backyard.ui.library.PermissionContent
import com.example.backyard.ui.util.formatDuration
import com.example.backyard.ui.util.hasAudioReadPermission
import com.example.backyard.ui.util.requiredAudioPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    onBackClick: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
) {
    val context = LocalContext.current
    val viewModel: PlaylistsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val musicFolderPath by viewModel.musicFolderPath.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(context.hasAudioReadPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(context.requiredAudioPermission())
        }
    }
    LaunchedEffect(hasPermission, musicFolderPath) {
        if (hasPermission) {
            viewModel.loadTracks(musicFolderPath)
        }
    }

    var dialog by remember { mutableStateOf<PlaylistDialog?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.tab_playlists)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { dialog = PlaylistDialog.Create }) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.create_playlist),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            !hasPermission -> PermissionContent(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                onRequestPermission = {
                    permissionLauncher.launch(context.requiredAudioPermission())
                },
            )

            uiState.playlists.isEmpty() -> Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.playlists_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> LazyColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = uiState.playlists,
                    key = { item -> item.playlist.id },
                ) { item ->
                    PlaylistCard(
                        item = item,
                        isTracksLoaded = uiState.isTracksLoaded,
                        onClick = { onPlaylistClick(item.playlist.id) },
                        onRenameClick = { dialog = PlaylistDialog.Rename(item.playlist) },
                        onDeleteClick = { dialog = PlaylistDialog.Delete(item.playlist) },
                    )
                }
            }
        }
    }

    when (val currentDialog = dialog) {
        PlaylistDialog.Create -> PlaylistNameDialog(
            title = stringResource(R.string.create_playlist),
            initialName = "",
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                viewModel.onCreatePlaylist(name)
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        is PlaylistDialog.Rename -> PlaylistNameDialog(
            title = stringResource(R.string.rename_playlist),
            initialName = currentDialog.playlist.name,
            confirmLabel = stringResource(R.string.save),
            onConfirm = { name ->
                viewModel.onRenamePlaylist(currentDialog.playlist.id, name)
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        is PlaylistDialog.Delete -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(text = stringResource(R.string.delete_playlist)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.delete_playlist_confirmation,
                        currentDialog.playlist.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onDeletePlaylist(currentDialog.playlist.id)
                        dialog = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = null }) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )

        null -> Unit
    }
}

@Composable
private fun PlaylistCard(
    item: PlaylistUiItem,
    isTracksLoaded: Boolean,
    onClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuVisible by remember { mutableStateOf(false) }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 4.dp,
                top = 12.dp,
                bottom = 12.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.playlist.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isTracksLoaded) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${pluralStringResource(R.plurals.playlist_tracks_count, item.trackCount, item.trackCount)} · " +
                            formatDuration(item.totalDurationMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = { isMenuVisible = true }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.playlist_options),
                )
            }
            DropdownMenu(
                expanded = isMenuVisible,
                onDismissRequest = { isMenuVisible = false },
            ) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.rename_playlist)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        isMenuVisible = false
                        onRenameClick()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.delete_playlist)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        isMenuVisible = false
                        onDeleteClick()
                    },
                )
            }
        }
    }
}

private sealed interface PlaylistDialog {
    data object Create : PlaylistDialog
    data class Rename(val playlist: Playlist) : PlaylistDialog
    data class Delete(val playlist: Playlist) : PlaylistDialog
}