package com.example.backyard.data.recommendation.ml

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YamNetModel @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val mutex = Mutex()

    private val interpreter: Interpreter by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        createInterpreter()
    }

    private val inputBuffer: ByteBuffer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ByteBuffer.allocateDirect(
            AudioWindowProcessor.WINDOW_SAMPLES * Float.SIZE_BYTES,
        ).order(ByteOrder.nativeOrder())
    }

    private val outputSpecs: List<OutputSpec> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        createOutputSpecs(interpreter)
    }

    private val embeddingOutput: OutputSpec by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        outputSpecs.firstOrNull { spec -> spec.elementCount == EMBEDDING_SIZE }
            ?: error("YAMNet model has no $EMBEDDING_SIZE-dimensional embedding output")
    }

    suspend fun extractEmbedding(samples: FloatArray): FloatArray? = mutex.withLock {
        withContext(Dispatchers.Default) {
            val model = interpreter
            val embeddingSpec = embeddingOutput

            inputBuffer.clear()
            val floatView = inputBuffer.asFloatBuffer()
            val copyCount = minOf(samples.size, AudioWindowProcessor.WINDOW_SAMPLES)
            floatView.put(samples, 0, copyCount)
            repeat(AudioWindowProcessor.WINDOW_SAMPLES - copyCount) {
                floatView.put(0f)
            }
            inputBuffer.rewind()

            val outputs = mapOf<Int, Any>(
                embeddingSpec.index to embeddingSpec.buffer,
            )
            embeddingSpec.buffer.clear()
            model.runForMultipleInputsOutputs(arrayOf(inputBuffer), outputs)

            embeddingSpec.buffer.rewind()
            val embeddingView = embeddingSpec.buffer.asFloatBuffer()
            FloatArray(EMBEDDING_SIZE) { index -> embeddingView.get(index) }
        }
    }

    private fun createInterpreter(): Interpreter {
        val modelBytes = context.assets.open(MODEL_ASSET).use { stream ->
            stream.readBytes()
        }
        val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size)
            .order(ByteOrder.nativeOrder())
            .put(modelBytes)
            .apply { rewind() }

        val options = Interpreter.Options()
            .setNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
        return Interpreter(modelBuffer, options).also { interpreter ->
            ensureInputSize(interpreter)
            validateInputTensor(interpreter)
            validateOutputTensors(interpreter)
        }
    }

    private fun ensureInputSize(interpreter: Interpreter) {
        val elementCount = interpreter.getInputTensor(0).shape()
            .fold(1) { acc, dim -> acc * dim }
        if (elementCount != AudioWindowProcessor.WINDOW_SAMPLES) {
            interpreter.resizeInput(0, intArrayOf(AudioWindowProcessor.WINDOW_SAMPLES))
            interpreter.allocateTensors()
        }
    }

    private fun validateInputTensor(interpreter: Interpreter) {
        val inputTensor = interpreter.getInputTensor(0)
        require(inputTensor.dataType() == DataType.FLOAT32) {
            "YAMNet input must be FLOAT32, got ${inputTensor.dataType()}"
        }
        val elementCount = inputTensor.shape().fold(1) { acc, dim -> acc * dim }
        require(elementCount == AudioWindowProcessor.WINDOW_SAMPLES) {
            "YAMNet input must have ${AudioWindowProcessor.WINDOW_SAMPLES} samples, got $elementCount"
        }
    }

    private fun validateOutputTensors(interpreter: Interpreter) {
        val hasEmbeddingOutput = (0 until interpreter.outputTensorCount).any { index ->
            val tensor = interpreter.getOutputTensor(index)
            val elementCount = tensor.shape().fold(1) { acc, dim -> acc * dim }
            tensor.dataType() == DataType.FLOAT32 && elementCount == EMBEDDING_SIZE
        }
        require(hasEmbeddingOutput) {
            "YAMNet model has no FLOAT32 $EMBEDDING_SIZE-dimensional embedding output"
        }
    }

    private fun createOutputSpecs(interpreter: Interpreter): List<OutputSpec> =
        (0 until interpreter.outputTensorCount)
            .mapNotNull { index ->
                val tensor = interpreter.getOutputTensor(index)
                require(tensor.dataType() == DataType.FLOAT32) {
                    "YAMNet output $index must be FLOAT32, got ${tensor.dataType()}"
                }
                val elementCount = tensor.shape().fold(1) { acc, dim -> acc * dim }
                if (elementCount != EMBEDDING_SIZE && elementCount != SCORES_SIZE) {
                    return@mapNotNull null
                }
                OutputSpec(
                    index = index,
                    elementCount = elementCount,
                    buffer = ByteBuffer.allocateDirect(elementCount * Float.SIZE_BYTES)
                        .order(ByteOrder.nativeOrder()),
                )
            }

    private data class OutputSpec(
        val index: Int,
        val elementCount: Int,
        val buffer: ByteBuffer,
    )

    private companion object {
        const val LOG_TAG = "YamNetModel"
        const val MODEL_ASSET = "yamnet.tflite"
        const val EMBEDDING_SIZE = 1024
        const val SCORES_SIZE = 521
    }
}
