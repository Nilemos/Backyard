package com.example.backyard.data.recommendation

import android.util.Log
import androidx.core.net.toUri
import com.example.backyard.data.recommendation.audio.AudioPcmDecoder
import com.example.backyard.data.recommendation.feedback.LegacyFavoritesMigrator
import com.example.backyard.data.recommendation.local.EmbeddingCodec
import com.example.backyard.data.recommendation.local.RecommendationDao
import com.example.backyard.data.recommendation.local.TrackEmbeddingEntity
import com.example.backyard.data.recommendation.ml.AudioWindowProcessor
import com.example.backyard.data.recommendation.ml.YamNetModel
import com.example.backyard.data.recommendation.ranking.RecommendationRanker
import com.example.backyard.domain.model.RecommendationIndexStatus
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.repository.RecommendationRepository
import com.example.backyard.domain.repository.TrackRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecommendationRepositoryImpl @Inject constructor(
    private val trackRepository: TrackRepository,
    private val dao: RecommendationDao,
    private val legacyFavoritesMigrator: LegacyFavoritesMigrator,
    private val audioPcmDecoder: AudioPcmDecoder,
    private val yamNetModel: YamNetModel,
    private val ranker: RecommendationRanker,
) : RecommendationRepository {

    private val indexMutex = Mutex()
    private val _indexStatus = MutableStateFlow(RecommendationIndexStatus())
    override val indexStatus: StateFlow<RecommendationIndexStatus> = _indexStatus.asStateFlow()

    override suspend fun getRecommendations(
        limit: Int,
        excludeTrackId: Long?,
    ): List<Track> = withContext(Dispatchers.IO) {
        legacyFavoritesMigrator.ensureMigrated()

        val tracks = trackRepository.getTracks()
        if (tracks.isEmpty()) return@withContext emptyList()

        ensureEmbeddingsIndexed(tracks)

        val embeddings = dao.getEmbeddings(MODEL_VERSION)
            .mapNotNull { entity ->
                val vector = EmbeddingCodec.decode(entity.embedding)
                if (vector.size == EMBEDDING_SIZE) entity.trackId to vector else null
            }
            .toMap()
        if (embeddings.isEmpty()) return@withContext emptyList()

        val feedback = dao.getAllFeedback().associateBy { entity -> entity.trackId }
        val likedEmbeddings = feedback.values
            .asSequence()
            .filter { entity -> entity.isLiked }
            .mapNotNull { entity -> embeddings[entity.trackId] }
            .toList()
        val skippedEmbeddings = buildList {
            feedback.values.forEach { entity ->
                if (entity.skipCount <= 0) return@forEach
                val embedding = embeddings[entity.trackId] ?: return@forEach
                repeat(entity.skipCount.coerceAtMost(MAX_SKIP_WEIGHT)) {
                    add(embedding)
                }
            }
        }

        val excludedIds = feedback.values
            .asSequence()
            .filter { entity -> entity.isLiked || entity.skipCount > 0 }
            .map { entity -> entity.trackId }
            .toMutableSet()
        if (excludeTrackId != null) {
            excludedIds += excludeTrackId
        }

        val candidates = tracks.filter { track ->
            track.id in embeddings && track.id !in excludedIds
        }
        val seedEmbedding = excludeTrackId?.let { trackId -> embeddings[trackId] }

        ranker.rank(
            candidates = candidates,
            embeddings = embeddings,
            likedEmbeddings = likedEmbeddings,
            skippedEmbeddings = skippedEmbeddings,
            seedEmbedding = seedEmbedding,
            limit = limit,
        )
    }

    override suspend fun recordSkip(trackId: Long) {
        legacyFavoritesMigrator.ensureMigrated()
        dao.recordSkip(trackId = trackId, updatedAt = System.currentTimeMillis())
    }

    private suspend fun ensureEmbeddingsIndexed(tracks: List<Track>) {
        indexMutex.withLock {
            val indexedIds = dao.getIndexedTrackIds(MODEL_VERSION).toSet()
            val missingTracks = tracks.filter { track -> track.id !in indexedIds }
            if (missingTracks.isEmpty()) {
                _indexStatus.value = RecommendationIndexStatus()
                return@withLock
            }

            var processed = 0
            val total = missingTracks.size
            _indexStatus.value = RecommendationIndexStatus(
                isIndexing = true,
                processed = 0,
                total = total,
            )

            try {
                for (track in missingTracks) {
                    currentCoroutineContext().ensureActive()
                    val embedding = try {
                        extractEmbedding(track)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        Log.e(LOG_TAG, "Failed to extract embedding for track ${track.id}", error)
                        null
                    }

                    dao.upsertEmbedding(
                        TrackEmbeddingEntity(
                            trackId = track.id,
                            embedding = embedding?.let(EmbeddingCodec::encode) ?: ByteArray(0),
                            modelVersion = MODEL_VERSION,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                    processed++
                    _indexStatus.value = RecommendationIndexStatus(
                        isIndexing = true,
                        processed = processed,
                        total = total,
                    )
                    yield()
                }
            } finally {
                _indexStatus.value = RecommendationIndexStatus(
                    isIndexing = false,
                    processed = processed,
                    total = total,
                )
            }
        }
    }

    private suspend fun extractEmbedding(track: Track): FloatArray? {
        val pcm = audioPcmDecoder.decodeMono16k(
            uri = track.uri.toUri(),
            maxDurationMs = ANALYSIS_DURATION_MS,
        ) ?: return null

        val windows = AudioWindowProcessor.createWindows(pcm)
        if (windows.isEmpty()) return null

        val sum = FloatArray(EMBEDDING_SIZE)
        var validWindows = 0
        for (window in windows) {
            currentCoroutineContext().ensureActive()
            val embedding = yamNetModel.extractEmbedding(window) ?: continue
            if (embedding.size != EMBEDDING_SIZE) continue
            for (index in 0 until EMBEDDING_SIZE) {
                sum[index] += embedding[index]
            }
            validWindows++
        }
        if (validWindows == 0) return null

        val average = FloatArray(EMBEDDING_SIZE) { index ->
            sum[index] / validWindows
        }
        return EmbeddingCodec.normalize(average)
    }

    private companion object {
        const val LOG_TAG = "Recommendations"
        const val MODEL_VERSION = 1
        const val EMBEDDING_SIZE = 1024
        const val ANALYSIS_DURATION_MS = 20_000L
        const val MAX_SKIP_WEIGHT = 3
    }
}
