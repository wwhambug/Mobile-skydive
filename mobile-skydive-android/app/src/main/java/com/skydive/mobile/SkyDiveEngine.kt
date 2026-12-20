package com.skydive.mobile

import android.content.Context
import android.os.SystemClock
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import java.io.File

data class GenerationMetrics(
    val tokensPerSecond: Float = 0f,
    val approxTokens: Int = 0,
    val elapsedMs: Long = 0L
)

/**
 * On-device inference wrapper around MediaPipe's LlmInference + LlmInferenceSession.
 * Targets ultra-lightweight .task models (e.g., Gemma 3 270M IT INT4) for 50+ tok/s mobile speed.
 */
class SkyDiveEngine(private val context: Context) {

    private var llmInference: LlmInference? = null
    private var session: LlmInferenceSession? = null

    val isLoaded: Boolean
        get() = llmInference != null && session != null

    fun loadModel(
        modelPath: String,
        useGpu: Boolean = true,
        maxTokens: Int = 1024
    ) {
        close()
        require(File(modelPath).exists()) { "Model file not found: $modelPath" }

        val backend = if (useGpu) {
            LlmInference.Backend.GPU
        } else {
            LlmInference.Backend.CPU
        }

        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(maxTokens)
            .setPreferredBackend(backend)
            .build()

        llmInference = LlmInference.createFromOptions(context, options)
        createSession()
    }

    private fun createSession() {
        val engine = llmInference ?: return
        val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
            .setTemperature(0.7f)
            .setTopK(40)
            .build()
        session = LlmInferenceSession.createFromOptions(engine, sessionOptions)
    }

    fun resetSession() {
        session?.close()
        session = null
        createSession()
    }

    fun generateStream(
        prompt: String,
        onPartial: (chunk: String, metrics: GenerationMetrics) -> Unit,
        onComplete: (metrics: GenerationMetrics) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val activeSession = session
        if (activeSession == null) {
            onError(IllegalStateException("Load a .task model first."))
            return
        }

        val startMs = SystemClock.elapsedRealtime()
        var chunkCount = 0

        try {
            activeSession.addQueryChunk(prompt)
            activeSession.generateResponseAsync { partialResult, done ->
                val elapsed = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                if (partialResult.isNotEmpty()) {
                    chunkCount += 1
                }
                val tps = (chunkCount * 1000f) / elapsed.toFloat()
                val metrics = GenerationMetrics(
                    tokensPerSecond = tps,
                    approxTokens = chunkCount,
                    elapsedMs = elapsed
                )
                onPartial(partialResult, metrics)
                if (done) {
                    onComplete(metrics)
                }
            }
        } catch (t: Throwable) {
            onError(t)
        }
    }

    fun close() {
        session?.close()
        session = null
        llmInference?.close()
        llmInference = null
    }
}
