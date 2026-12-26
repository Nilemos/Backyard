package com.example.backyard.data.recommendation.local

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

object EmbeddingCodec {

    fun encode(values: FloatArray): ByteArray {
        val buffer = ByteBuffer.allocate(values.size * Float.SIZE_BYTES)
            .order(ByteOrder.LITTLE_ENDIAN)
        values.forEach(buffer::putFloat)
        return buffer.array()
    }

    fun decode(bytes: ByteArray): FloatArray {
        if (bytes.isEmpty() || bytes.size % Float.SIZE_BYTES != 0) return FloatArray(0)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(bytes.size / Float.SIZE_BYTES) { buffer.float }
    }

    fun normalize(values: FloatArray): FloatArray {
        var sumSquares = 0.0
        for (value in values) {
            val doubleValue = value.toDouble()
            sumSquares += doubleValue * doubleValue
        }
        val norm = sqrt(sumSquares)
        if (norm <= 1e-8) return FloatArray(values.size)
        val invNorm = (1.0 / norm).toFloat()
        return FloatArray(values.size) { index -> values[index] * invNorm }
    }

    fun cosineSimilarity(first: FloatArray, second: FloatArray): Float {
        if (first.isEmpty() || second.isEmpty() || first.size != second.size) return 0f
        var dot = 0.0
        var firstNorm = 0.0
        var secondNorm = 0.0
        for (index in first.indices) {
            val firstValue = first[index].toDouble()
            val secondValue = second[index].toDouble()
            dot += firstValue * secondValue
            firstNorm += firstValue * firstValue
            secondNorm += secondValue * secondValue
        }
        val denominator = sqrt(firstNorm) * sqrt(secondNorm)
        if (denominator <= 1e-12) return 0f
        return (dot / denominator).toFloat().coerceIn(-1f, 1f)
    }
}
