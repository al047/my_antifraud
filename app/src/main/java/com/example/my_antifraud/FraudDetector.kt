package com.example.my_antifraud

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

object FraudDetector {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Runs vectorization + TFLite on a background thread; [callback] on main thread.
     */
    fun analyzeAsync(context: Context, text: String, callback: (FraudCheckResult) -> Unit) {
        val app = context.applicationContext
        executor.execute {
            val result = runCatching {
                analyzeWithLinkChecks(app, text)
            }.getOrElse { e ->
                FraudCheckResult(
                    isSuspicious = false,
                    riskScore = 0,
                    reasons = listOf("ML error: ${e.message}")
                )
            }
            mainHandler.post { callback(result) }
        }
    }

    /**
     * Blocks until inference completes. Do not call from the main thread.
     */
    fun analyzeBlocking(context: Context, text: String): FraudCheckResult {
        return runCatching {
            analyzeWithLinkChecks(context.applicationContext, text)
        }.getOrElse { e ->
            FraudCheckResult(
                isSuspicious = false,
                riskScore = 0,
                reasons = listOf("ML error: ${e.message}")
            )
        }
    }

    private fun analyzeWithLinkChecks(context: Context, text: String): FraudCheckResult {
        val mlResult = TfliteFraudEngine.getInstance(context).classify(text)
        val linkResult = LinkFraudAnalyzer.analyze(text)
        if (!linkResult.hasLinks) return mlResult

        val combinedReasons = (mlResult.reasons + linkResult.reasons).distinct()
        val combinedSuspicious = mlResult.isSuspicious || linkResult.isSuspicious
        val combinedRisk = maxOf(mlResult.riskScore, linkResult.riskScore)

        return FraudCheckResult(
            isSuspicious = combinedSuspicious,
            riskScore = combinedRisk,
            reasons = combinedReasons
        )
    }
}
