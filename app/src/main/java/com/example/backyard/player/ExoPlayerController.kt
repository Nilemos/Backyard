package com.example.backyard.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.backyard.R
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.player.PlayerState
import com.example.backyard.domain.player.RepeatMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Singleton
class ExoPlayerController @Inject constructor(
    @ApplicationContext context: Context,
) : PlayerController {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var tracksById: Map<Long, Track> = emptyMap()
    private var pendingPlayRequest: PendingPlayRequest? = null

    private val controllerFuture = MediaController.Builder(
        appContext,
        SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java),
        ),
    ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncStateFromPlayer(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            controller?.let(::syncStateFromPlayer)
        }
    }

    init {
        controllerFuture.addListener(
            {
                val mediaController = runCatching { controllerFuture.get() }.getOrNull()
                    ?: return@addListener
                controller = mediaController
                mediaController.addListener(listener)
                syncStateFromPlayer(mediaController)
                pendingPlayRequest?.let { request ->
                    pendingPlayRequest = null
                    playQueueInternal(mediaController, request.tracks, request.startIndex)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
        scope.launch { positionTicker() }
    }

    override fun playQueue(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val mediaController = controller
        if (mediaController == null) {
            pendingPlayRequest = PendingPlayRequest(
                tracks = tracks,
                startIndex = startIndex.coerceIn(tracks.indices),
            )
            return
        }
        playQueueInternal(mediaController, tracks, startIndex)
    }

    override fun playQueueItem(trackId: Long) {
        val mediaController = controller ?: return
        val mediaId = trackId.toString()
        val index = (0 until mediaController.mediaItemCount).firstOrNull { itemIndex ->
            mediaController.getMediaItemAt(itemIndex).mediaId == mediaId
        } ?: return
        mediaController.seekTo(index, 0L)
        mediaController.play()
        syncStateFromPlayer(mediaController)
    }

    override fun togglePlayPause() {
        val mediaController = controller ?: return
        if (mediaController.isPlaying) {
            mediaController.pause()
        } else {
            mediaController.play()
        }
        syncStateFromPlayer(mediaController)
    }

    override fun seekTo(positionMs: Long) {
        val mediaController = controller ?: return
        mediaController.seekTo(positionMs.coerceAtLeast(0L))
        syncStateFromPlayer(mediaController)
    }

    override fun skipToNext() {
        val mediaController = controller ?: return
        if (mediaController.hasNextMediaItem()) {
            mediaController.seekToNextMediaItem()
        }
    }

    override fun skipToPrevious() {
        val mediaController = controller ?: return
        if (mediaController.hasPreviousMediaItem()) {
            mediaController.seekToPreviousMediaItem()
        } else {
            mediaController.seekTo(0L)
        }
    }

    override fun toggleShuffle() {
        val mediaController = controller ?: return
        mediaController.shuffleModeEnabled = !mediaController.shuffleModeEnabled
        syncStateFromPlayer(mediaController)
    }

    override fun cycleRepeatMode() {
        val mediaController = controller ?: return
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        mediaController.repeatMode = next.toPlayerMode()
        syncStateFromPlayer(mediaController)
    }

    private fun playQueueInternal(
        mediaController: MediaController,
        tracks: List<Track>,
        startIndex: Int,
    ) {
        val index = startIndex.coerceIn(tracks.indices)
        val selectedId = tracks[index].id.toString()
        if (mediaController.mediaItemCount == tracks.size &&
            mediaController.currentMediaItem?.mediaId == selectedId
        ) {
            mediaController.play()
            syncStateFromPlayer(mediaController)
            return
        }
        tracksById = tracks.associateBy { track -> track.id }
        val mediaItems = tracks.map { track -> track.toMediaItem() }
        _state.update { it.copy(queue = tracks) }
        mediaController.setMediaItems(mediaItems, index, 0L)
        mediaController.shuffleModeEnabled = _state.value.isShuffleEnabled
        mediaController.repeatMode = _state.value.repeatMode.toPlayerMode()
        mediaController.prepare()
        mediaController.play()
        syncStateFromPlayer(mediaController)
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title ?: appContext.getString(R.string.unknown_title))
            .setArtist(artist ?: appContext.getString(R.string.unknown_artist))
            .setAlbumTitle(album)
        albumArtUri?.toUri()?.let(metadataBuilder::setArtworkUri)
        return MediaItem.Builder()
            .setUri(uri)
            .setMediaId(id.toString())
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private suspend fun positionTicker() {
        val job = coroutineContext[Job] ?: return
        while (job.isActive) {
            val mediaController = controller
            if (mediaController != null && mediaController.isPlaying) {
                val positionMs = mediaController.currentPosition.coerceAtLeast(0L)
                _state.update { it.copy(positionMs = positionMs) }
                delay(POSITION_UPDATE_INTERVAL_MS)
            } else {
                delay(IDLE_UPDATE_INTERVAL_MS)
            }
        }
    }

    private fun syncStateFromPlayer(player: Player) {
        val duration = player.duration
        val currentId = player.currentMediaItem?.mediaId?.toLongOrNull()
        _state.update { currentState ->
            currentState.copy(
                currentTrack = currentId?.let { tracksById[it] } ?: currentState.currentTrack,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = if (duration != C.TIME_UNSET && duration > 0L) {
                    duration
                } else {
                    currentState.durationMs
                },
                isShuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode.toRepeatMode(),
            )
        }
    }

    private fun RepeatMode.toPlayerMode(): Int = when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toRepeatMode(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
    }

    private data class PendingPlayRequest(
        val tracks: List<Track>,
        val startIndex: Int,
    )

    private companion object {
        const val POSITION_UPDATE_INTERVAL_MS = 250L
        const val IDLE_UPDATE_INTERVAL_MS = 500L
    }
}
