package com.example.my_antifraud

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.Locale
import kotlin.math.exp

class TfliteFraudEngine private constructor(private val context: Context) {

    private val vectorizer = SklearnStyleVectorizer.fromAssets(context.assets)
    private val interpreter: Interpreter?
    private val featureSize: Int
    private val outputSize: Int

    init {
        var inp = 8000
        var out = 1
        var interp: Interpreter? = null
        try {
            val options = Interpreter.Options().setNumThreads(4)
            val buffer = loadModelBuffer(context, MODEL_ASSET)
            interp = Interpreter(buffer, options)
            val inShape = interp.getInputTensor(0).shape()
            val outShape = interp.getOutputTensor(0).shape()
            inp = when {
                inShape.size >= 2 -> inShape[1]
                inShape.isNotEmpty() -> inShape[0]
                else -> inp
            }
            out = when {
                outShape.size >= 1 -> outShape.last()
                else -> out
            }
        } catch (_: Exception) {
            interp = null
        }
        interpreter = interp
        featureSize = inp
        outputSize = out
    }

    fun classify(text: String): FraudCheckResult {
        val intrp = interpreter
        if (intrp == null) {
            return FraudCheckResult(
                isSuspicious = false,
                riskScore = 0,
                reasons = listOf("ML model unavailable")
            )
        }
        val feats = vectorizer.transform(text)
        val inputRow = FloatArray(featureSize)
        val copyLen = minOf(feats.size, featureSize)
        feats.copyInto(inputRow, endIndex = copyLen)
        val input = Array(1) { inputRow }
        val outFloats = FloatArray(outputSize)
        val output = Array(1) { outFloats }
        try {
            intrp.run(input, output)
        } catch (e: Exception) {
            return FraudCheckResult(
                isSuspicious = false,
                riskScore = 0,
                reasons = listOf("Inference failed: ${e.message}")
            )
        }
        val prob = toScamProbability(outFloats)
        val risk = (prob * 100f).toInt().coerceIn(0, 100)
        val suspicious = prob >= THRESHOLD
        val reason = String.format(Locale.US, "ML p(scam)=%.3f", prob)
        return FraudCheckResult(
            isSuspicious = suspicious,
            riskScore = risk,
            reasons = listOf(reason)
        )
    }

    private fun toScamProbability(raw: FloatArray): Float {
        return when (raw.size) {
            1 -> {
                val x = raw[0]
                if (x in 0f..1f) x else sigmoid(x)
            }
            2 -> {
                val a = raw[0]
                val b = raw[1]
                if (a <= 1f && b <= 1f && a >= 0f && b >= 0f && kotlin.math.abs(a + b - 1f) < 0.05f) {
                    b
                } else {
                    softmaxPair(a, b)
                }
            }
            else -> raw.maxOrNull() ?: 0f
        }
    }

    private fun sigmoid(x: Float): Float {
        return (1.0 / (1.0 + exp(-x.toDouble().coerceIn(-40.0, 40.0)))).toFloat()
    }

    private fun softmaxPair(a: Float, b: Float): Float {
        val ea = exp(a.toDouble().coerceIn(-40.0, 40.0))
        val eb = exp(b.toDouble().coerceIn(-40.0, 40.0))
        val s = ea + eb
        if (s <= 0.0) return 0.5f
        return (eb / s).toFloat()
    }

    companion object {
        private const val MODEL_ASSET = "fraud_detection_model.tflite"
        private const val THRESHOLD = 0.5f

        @Volatile
        private var instance: TfliteFraudEngine? = null

        fun getInstance(context: Context): TfliteFraudEngine {
            val app = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: TfliteFraudEngine(app).also { instance = it }
            }
        }
    }
}

private fun loadModelBuffer(context: Context, assetName: String): MappedByteBuffer {
    val fd = context.assets.openFd(assetName)
    FileInputStream(fd.fileDescriptor).use { input ->
        val channel = input.channel
        return channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
    }
}
