package com.example.my_antifraud

import android.content.Context

object PreCallFraudEngine {

    fun analyze(context: Context, rawNumber: String?): FraudCheckResult {
        val features = PreCallFeatureExtractor.extract(context, rawNumber)
        return score(features)
    }

    private fun score(f: PreCallFeatures): FraudCheckResult {
        var risk = 0
        val reasons = mutableListOf<String>()

        if (f.isHiddenNumber) {
            risk += 30
            reasons += "hidden-number"
        }

        if (!f.isInContacts && !f.isHiddenNumber) {
            risk += 15
            reasons += "not-in-contacts"
        }

        if (f.isVoipPrefix) {
            risk += 20
            reasons += "voip-prefix"
        }

        if (f.suspiciousPrefix) {
            risk += 25
            reasons += "suspicious-prefix"
        }

        if (f.repeatInShortWindowCount >= 3) {
            risk += 30
            reasons += "rapid-repeated-calls(${f.repeatInShortWindowCount}x in 30 min)"
        } else if (f.repeatInShortWindowCount >= 2) {
            risk += 15
            reasons += "repeated-calls(${f.repeatInShortWindowCount}x in 30 min)"
        }

        if (f.recentCallCount >= 5 && !f.isInContacts) {
            risk += 10
            reasons += "frequent-unknown-caller(${f.recentCallCount}x this week)"
        }

        if (f.countryCode == "UNKNOWN" && !f.isHiddenNumber) {
            risk += 10
            reasons += "unknown-country-code"
        }

        val clamped = risk.coerceIn(0, 100)
        val isSuspicious = clamped >= CallSettings.WARN_THRESHOLD

        return FraudCheckResult(
            isSuspicious = isSuspicious,
            riskScore = clamped,
            reasons = if (reasons.isEmpty()) listOf("no-risk-signals") else reasons
        )
    }
}
