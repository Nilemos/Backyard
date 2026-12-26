package com.example.backyard.data.recommendation.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI

@Singleton
class AudioPcmDecoder @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun decodeMono16k(
        uri: Uri,
        maxDurationMs: Long = DEFAULT_MAX_DURATION_MS,
    ): FloatArray? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index)
                    .getString(MediaFormat.KEY_MIME)
                    ?.startsWith("audio/") == true
            } ?: return@withContext null

            extractor.selectTrack(trackIndex)
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return@withContext null

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val resampler = StreamingMonoResampler()
            resampler.configure(
                sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                pcmEncoding = inputFormat.pcmEncodingOrDefault(),
            )

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone && isActive) {
                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        if (inputBuffer == null) {
                            codec.queueInputBuffer(
                                inputIndex,
                                0,
                                0,
                                0L,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputDone = true
                        } else {
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            val sampleTimeUs = extractor.sampleTime
                            val reachedDurationLimit = maxDurationMs > 0L &&
                                sampleTimeUs >= maxDurationMs * 1_000L

                            if (sampleSize < 0 || reachedDurationLimit) {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    sampleSize,
                                    sampleTimeUs.coerceAtLeast(0L),
                                    0,
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                when (val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outputFormat = codec.outputFormat
                        resampler.configure(
                            sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                            channelCount = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                            pcmEncoding = outputFormat.pcmEncodingOrDefault(),
                        )
                    }

                    MediaCodec.INFO_TRY_AGAIN_LATER -> Unit

                    else -> if (outputIndex >= 0) {
                        if (bufferInfo.size > 0) {
                            val outputBuffer = codec.getOutputBuffer(outputIndex)
                            if (outputBuffer != null) {
                                outputBuffer.position(bufferInfo.offset)
                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                resampler.consume(outputBuffer)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            resampler.finish().takeIf { samples -> samples.isNotEmpty() }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.e(LOG_TAG, "Failed to decode audio: $uri", error)
            null
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {
            }
            try {
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun MediaFormat.pcmEncodingOrDefault(): Int =
        if (containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AudioFormat.ENCODING_PCM_16BIT
        }

    private class StreamingMonoResampler {

        private var channelCount: Int = 1
        private var pcmEncoding: Int = AudioFormat.ENCODING_PCM_16BIT
        private var step: Double = 1.0
        private var alpha: Float = 1f

        private var filterInitialized: Boolean = false
        private var filteredSample: Float = 0f
        private var previousSample: Float = 0f
        private var hasPreviousSample: Boolean = false
        private var sourceSampleIndex: Long = 0L
        private var nextOutputPosition: Double = 0.0

        private val output = FloatList(initialCapacity = TARGET_SAMPLE_RATE * 4)

        fun configure(
            sampleRate: Int,
            channelCount: Int,
            pcmEncoding: Int,
        ) {
            require(sampleRate > 0) { "Invalid sample rate: $sampleRate" }
            require(channelCount > 0) { "Invalid channel count: $channelCount" }
            require(
                pcmEncoding == AudioFormat.ENCODING_PCM_16BIT ||
                    pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT,
            ) { "Unsupported PCM encoding: $pcmEncoding" }

            this.channelCount = channelCount
            this.pcmEncoding = pcmEncoding
            this.step = sampleRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()

            val dt = 1.0 / sampleRate.toDouble()
            val rc = 1.0 / (2.0 * PI * LOW_PASS_CUTOFF_HZ)
            alpha = (dt / (rc + dt)).toFloat()
            filterInitialized = false
        }

        fun consume(buffer: ByteBuffer) {
            buffer.order(ByteOrder.LITTLE_ENDIAN)
            when (pcmEncoding) {
                AudioFormat.ENCODING_PCM_FLOAT -> {
                    val floatBuffer = buffer.asFloatBuffer()
                    while (floatBuffer.remaining() >= channelCount) {
                        var sum = 0f
                        repeat(channelCount) { sum += floatBuffer.get() }
                        processSample(sum / channelCount)
                    }
                }

                else -> {
                    val shortBuffer = buffer.asShortBuffer()
                    while (shortBuffer.remaining() >= channelCount) {
                        var sum = 0
                        repeat(channelCount) { sum += shortBuffer.get() }
                        processSample(sum / (channelCount * Short.MAX_VALUE.toFloat()))
                    }
                }
            }
        }

        fun finish(): FloatArray = output.toArray()

        private fun processSample(sample: Float) {
            if (!filterInitialized) {
                filteredSample = sample
                filterInitialized = true
            } else {
                filteredSample += alpha * (sample - filteredSample)
            }

            if (!hasPreviousSample) {
                previousSample = filteredSample
                hasPreviousSample = true
                return
            }

            sourceSampleIndex++
            while (nextOutputPosition <= sourceSampleIndex) {
                val fraction = (nextOutputPosition - (sourceSampleIndex - 1))
                    .toFloat()
                    .coerceIn(0f, 1f)
                output.add(previousSample + (filteredSample - previousSample) * fraction)
                nextOutputPosition += step
            }
            previousSample = filteredSample
        }
    }

    private class FloatList(initialCapacity: Int) {

        private var values = FloatArray(initialCapacity)
        private var size = 0

        fun add(value: Float) {
            if (size == values.size) {
                values = values.copyOf(values.size * 2)
            }
            values[size++] = value
        }

        fun toArray(): FloatArray = values.copyOf(size)
    }

    private companion object {
        const val LOG_TAG = "AudioPcmDecoder"
        const val TARGET_SAMPLE_RATE = 16_000
        const val LOW_PASS_CUTOFF_HZ = 7_000.0
        const val CODEC_TIMEOUT_US = 10_000L
        const val DEFAULT_MAX_DURATION_MS = 20_000L
    }
}
