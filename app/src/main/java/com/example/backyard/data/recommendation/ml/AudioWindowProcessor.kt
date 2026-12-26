package com.example.backyard.data.recommendation.ml

object AudioWindowProcessor {

    const val SAMPLE_RATE = 16_000
    const val WINDOW_SAMPLES = 15_600
    const val MAX_WINDOWS_PER_TRACK = 6

    private const val HOP_SAMPLES = 7_680

    fun createWindows(pcm: FloatArray): List<FloatArray> {
        if (pcm.isEmpty()) return emptyList()
        if (pcm.size <= WINDOW_SAMPLES) {
            return listOf(
                FloatArray(WINDOW_SAMPLES).also { target ->
                    pcm.copyInto(target)
                },
            )
        }

        val maxStart = pcm.size - WINDOW_SAMPLES
        val availableWindows = maxStart / HOP_SAMPLES + 1
        val windowCount = minOf(MAX_WINDOWS_PER_TRACK, availableWindows).coerceAtLeast(1)

        return List(windowCount) { index ->
            val start = if (windowCount == 1) {
                maxStart / 2
            } else {
                (maxStart.toLong() * index / (windowCount - 1)).toInt()
            }
            pcm.copyOfRange(start, start + WINDOW_SAMPLES)
        }
    }
}
