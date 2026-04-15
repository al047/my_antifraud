package com.example.my_antifraud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreCallFraudEngineTest {

    private fun makeFeatures(
        phoneNumber: String = "+79001234567",
        isHiddenNumber: Boolean = false,
        isInContacts: Boolean = false,
        recentCallCount: Int = 0,
        repeatInShortWindowCount: Int = 0,
        countryCode: String = "RU",
        isVoipPrefix: Boolean = false,
        suspiciousPrefix: Boolean = false
    ) = PreCallFeatures(
        phoneNumber = phoneNumber,
        isHiddenNumber = isHiddenNumber,
        isInContacts = isInContacts,
        recentCallCount = recentCallCount,
        repeatInShortWindowCount = repeatInShortWindowCount,
        countryCode = countryCode,
        isVoipPrefix = isVoipPrefix,
        suspiciousPrefix = suspiciousPrefix
    )

    private fun score(features: PreCallFeatures): FraudCheckResult {
        val method = PreCallFraudEngine::class.java.getDeclaredMethod("score", PreCallFeatures::class.java)
        method.isAccessible = true
        return method.invoke(PreCallFraudEngine, features) as FraudCheckResult
    }

    @Test
    fun `known contact with no risk signals is safe`() {
        val result = score(makeFeatures(isInContacts = true))
        assertFalse(result.isSuspicious)
        assertTrue(result.riskScore < CallSettings.WARN_THRESHOLD)
    }

    @Test
    fun `hidden number triggers warn threshold`() {
        val result = score(makeFeatures(isHiddenNumber = true))
        assertTrue(result.isSuspicious)
        assertTrue(result.reasons.contains("hidden-number"))
    }

    @Test
    fun `voip prefix without contact increases risk`() {
        val result = score(makeFeatures(isVoipPrefix = true))
        assertTrue(result.riskScore >= 30)
        assertTrue(result.reasons.contains("voip-prefix"))
    }

    @Test
    fun `rapid repeated calls reach block threshold`() {
        val result = score(makeFeatures(repeatInShortWindowCount = 3))
        assertTrue(result.riskScore >= CallSettings.BLOCK_THRESHOLD)
        assertTrue(result.reasons.any { it.startsWith("rapid-repeated-calls") })
    }

    @Test
    fun `suspicious prefix increases risk`() {
        val result = score(makeFeatures(suspiciousPrefix = true))
        assertTrue(result.riskScore >= 20)
        assertTrue(result.reasons.contains("suspicious-prefix"))
    }

    @Test
    fun `combined signals accumulate risk correctly`() {
        val result = score(
            makeFeatures(
                isHiddenNumber = false,
                isInContacts = false,
                isVoipPrefix = true,
                suspiciousPrefix = true,
                repeatInShortWindowCount = 2
            )
        )
        assertTrue(result.riskScore >= CallSettings.WARN_THRESHOLD)
    }

    @Test
    fun `risk score never exceeds 100`() {
        val result = score(
            makeFeatures(
                isHiddenNumber = true,
                isVoipPrefix = true,
                suspiciousPrefix = true,
                repeatInShortWindowCount = 5,
                recentCallCount = 10
            )
        )
        assertTrue(result.riskScore <= 100)
    }

    @Test
    fun `unknown country code adds risk for non-hidden number`() {
        val result = score(makeFeatures(countryCode = "UNKNOWN", isHiddenNumber = false))
        assertTrue(result.reasons.contains("unknown-country-code"))
    }
}
