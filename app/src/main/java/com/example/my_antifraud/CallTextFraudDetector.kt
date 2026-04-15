package com.example.my_antifraud

import android.content.Context
import java.util.concurrent.Executors

data class InCallFraudResult(
    val localRiskScore: Int,
    val cloudRiskScore: Int,
    val fusedRiskScore: Int,
    val isSuspicious: Boolean,
    val reasons: List<String>
)

object CallTextFraudDetector {

    private val executor = Executors.newSingleThreadExecutor()

    private const val LOCAL_WEIGHT = 0.5f
    private const val CLOUD_WEIGHT = 0.5f
    private const val SUSPICIOUS_THRESHOLD = 50

    private const val HYSTERESIS_STEP = 10

    @Volatile
    private var sessionPeakRisk = 0

    fun resetSession() {
        sessionPeakRisk = 0
    }

    fun analyzeChunkAsync(
        context: Context,
        transcriptChunk: String,
        onResult: (InCallFraudResult) -> Unit
    ) {
        executor.execute {
            val result = analyzeChunk(context, transcriptChunk)
            onResult(result)
        }
    }

    private fun analyzeChunk(context: Context, text: String): InCallFraudResult {
        val localResult = runCatching {
            TfliteFraudEngine.getInstance(context).classify(text)
        }.getOrElse {
            FraudCheckResult(isSuspicious = false, riskScore = 0, reasons = listOf("local-ml-error"))
        }

        val cloudResult = CloudFraudScoringProvider.client.score(text)

        val fused = if (cloudResult.riskScore == 0 && cloudResult.reasons.isEmpty()) {
            localResult.riskScore
        } else {
            fuse(localResult.riskScore, cloudResult.riskScore)
        }

        val newPeak = maxOf(sessionPeakRisk, fused)
        val triggersAlert = fused >= SUSPICIOUS_THRESHOLD &&
                fused >= sessionPeakRisk + HYSTERESIS_STEP
        sessionPeakRisk = newPeak

        val allReasons = (localResult.reasons + cloudResult.reasons).distinct()

        return InCallFraudResult(
            localRiskScore = localResult.riskScore,
            cloudRiskScore = cloudResult.riskScore,
            fusedRiskScore = fused,
            isSuspicious = triggersAlert,
            reasons = allReasons
        )
    }

    private fun fuse(local: Int, cloud: Int): Int {
        return ((local * LOCAL_WEIGHT + cloud * CLOUD_WEIGHT)).toInt().coerceIn(0, 100)
    }

    internal fun fuseForTest(local: Int, cloud: Int): Int = fuse(local, cloud)
}
