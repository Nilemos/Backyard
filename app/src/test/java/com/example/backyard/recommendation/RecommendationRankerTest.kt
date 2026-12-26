package com.example.backyard.recommendation

import com.example.backyard.data.recommendation.local.EmbeddingCodec
import com.example.backyard.data.recommendation.ranking.RecommendationRanker
import com.example.backyard.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationRankerTest {

    private val ranker = RecommendationRanker()

    @Test
    fun `ranks candidates closer to liked centroid first`() {
        val liked = floatArrayOf(1f, 0f, 0f)
        val similar = track(id = 1, title = "Similar")
        val opposite = track(id = 2, title = "Opposite")
        val orthogonal = track(id = 3, title = "Orthogonal")
        val embeddings = mapOf(
            similar.id to floatArrayOf(0.9f, 0.1f, 0f),
            opposite.id to floatArrayOf(-1f, 0f, 0f),
            orthogonal.id to floatArrayOf(0f, 1f, 0f),
        )

        val result = ranker.rank(
            candidates = listOf(opposite, orthogonal, similar),
            embeddings = embeddings,
            likedEmbeddings = listOf(liked),
            skippedEmbeddings = emptyList(),
            seedEmbedding = null,
            limit = 10,
        )

        assertEquals(listOf(similar, orthogonal, opposite), result)
    }

    @Test
    fun `penalizes candidates similar to skipped tracks`() {
        val liked = floatArrayOf(1f, 0f, 0f)
        val skipped = floatArrayOf(0f, 1f, 0f)
        val candidateNearSkip = track(id = 1, title = "Near skip")
        val candidateNearLike = track(id = 2, title = "Near like")
        val embeddings = mapOf(
            candidateNearSkip.id to floatArrayOf(0.7f, 0.7f, 0f),
            candidateNearLike.id to floatArrayOf(0.8f, 0.6f, 0f),
        )

        val result = ranker.rank(
            candidates = listOf(candidateNearSkip, candidateNearLike),
            embeddings = embeddings,
            likedEmbeddings = listOf(liked),
            skippedEmbeddings = listOf(skipped),
            seedEmbedding = null,
            limit = 1,
        )

        assertEquals(listOf(candidateNearLike), result)
    }

    @Test
    fun `uses seed embedding when there are no likes yet`() {
        val seed = floatArrayOf(1f, 0f, 0f)
        val similar = track(id = 1, title = "Similar")
        val different = track(id = 2, title = "Different")
        val embeddings = mapOf(
            similar.id to floatArrayOf(1f, 0.1f, 0f),
            different.id to floatArrayOf(0f, 1f, 0f),
        )

        val result = ranker.rank(
            candidates = listOf(different, similar),
            embeddings = embeddings,
            likedEmbeddings = emptyList(),
            skippedEmbeddings = emptyList(),
            seedEmbedding = seed,
            limit = 2,
        )

        assertEquals(listOf(similar, different), result)
    }

    @Test
    fun `returns fallback candidates when no profile exists`() {
        val first = track(id = 1, title = "First")
        val second = track(id = 2, title = "Second")

        val result = ranker.rank(
            candidates = listOf(first, second),
            embeddings = emptyMap(),
            likedEmbeddings = emptyList(),
            skippedEmbeddings = emptyList(),
            seedEmbedding = null,
            limit = 10,
        )

        assertEquals(listOf(first, second), result)
    }

    @Test
    fun `embedding codec round trips and cosine similarity works`() {
        val first = floatArrayOf(1f, 2f, -3f, 4f)
        val decoded = EmbeddingCodec.decode(EmbeddingCodec.encode(first))
        assertTrue(first.contentEquals(decoded))

        val normalized = EmbeddingCodec.normalize(first)
        assertTrue(EmbeddingCodec.cosineSimilarity(first, normalized) > 0.9999f)
        assertEquals(1.0, EmbeddingCodec.cosineSimilarity(first, first).toDouble(), 0.0001)
        assertEquals(
            -1.0,
            EmbeddingCodec.cosineSimilarity(first, first.map { -it }.toFloatArray()).toDouble(),
            0.0001,
        )
    }

    private fun track(id: Long, title: String): Track = Track(
        id = id,
        title = title,
        artist = "Artist",
        album = "Album",
        albumId = 1L,
        durationMs = 180_000L,
        uri = "content://track/$id",
        albumArtUri = null,
    )
}
