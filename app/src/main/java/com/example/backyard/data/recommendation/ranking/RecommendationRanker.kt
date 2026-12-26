package com.example.backyard.data.recommendation.ranking

import com.example.backyard.data.recommendation.local.EmbeddingCodec
import com.example.backyard.domain.model.Track
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecommendationRanker @Inject constructor() {

    fun rank(
        candidates: List<Track>,
        embeddings: Map<Long, FloatArray>,
        likedEmbeddings: List<FloatArray>,
        skippedEmbeddings: List<FloatArray>,
        seedEmbedding: FloatArray?,
        limit: Int,
    ): List<Track> {
        if (candidates.isEmpty() || limit <= 0) return emptyList()

        val positiveCentroid = when {
            likedEmbeddings.isNotEmpty() -> averageEmbedding(likedEmbeddings)
            seedEmbedding != null -> EmbeddingCodec.normalize(seedEmbedding)
            else -> null
        }
        val negativeCentroid = skippedEmbeddings
            .takeIf { it.isNotEmpty() }
            ?.let(::averageEmbedding)

        if (positiveCentroid == null && negativeCentroid == null) {
            return candidates.take(limit)
        }

        return candidates
            .mapNotNull { track ->
                val embedding = embeddings[track.id] ?: return@mapNotNull null
                val positiveSimilarity = positiveCentroid?.let { centroid ->
                    EmbeddingCodec.cosineSimilarity(embedding, centroid)
                } ?: 0f
                val negativeSimilarity = negativeCentroid?.let { centroid ->
                    EmbeddingCodec.cosineSimilarity(embedding, centroid)
                } ?: 0f
                track to (positiveSimilarity - SKIP_PENALTY * negativeSimilarity)
            }
            .sortedWith(
                compareByDescending<Pair<Track, Float>> { item -> item.second }
                    .thenBy { item -> item.first.title?.lowercase().orEmpty() }
                    .thenBy { item -> item.first.id },
            )
            .take(limit)
            .map { item -> item.first }
    }

    private fun averageEmbedding(vectors: List<FloatArray>): FloatArray? {
        val dimension = vectors.firstOrNull()?.size ?: return null
        if (dimension == 0) return null
        val result = FloatArray(dimension)
        var count = 0
        for (vector in vectors) {
            if (vector.size != dimension) continue
            for (index in 0 until dimension) {
                result[index] += vector[index]
            }
            count++
        }
        if (count == 0) return null
        val invCount = 1f / count
        for (index in 0 until dimension) {
            result[index] *= invCount
        }
        return EmbeddingCodec.normalize(result)
    }

    private companion object {
        const val SKIP_PENALTY = 0.35f
    }
}
