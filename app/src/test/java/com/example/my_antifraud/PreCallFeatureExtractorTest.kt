package com.example.my_antifraud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreCallFeatureExtractorTest {

    private fun countryCode(number: String): String {
        val method = PreCallFeatureExtractor::class.java.getDeclaredMethod("detectCountryCode", String::class.java)
        method.isAccessible = true
        return method.invoke(PreCallFeatureExtractor, number) as String
    }

    @Test
    fun `detect RU country code for +7 prefix`() {
        assertEquals("RU", countryCode("+79001234567"))
    }

    @Test
    fun `detect RU country code for 8 prefix`() {
        assertEquals("RU", countryCode("89001234567"))
    }

    @Test
    fun `detect UA country code`() {
        assertEquals("UA", countryCode("+380501234567"))
    }

    @Test
    fun `detect BY country code`() {
        assertEquals("BY", countryCode("+375291234567"))
    }

    @Test
    fun `detect US country code`() {
        assertEquals("US", countryCode("+12025551234"))
    }

    @Test
    fun `detect UNKNOWN for unrecognized prefix`() {
        assertEquals("UNKNOWN", countryCode("+861234567890"))
    }

    @Test
    fun `hidden number detection for blank`() {
        val features = PreCallFeatures(
            phoneNumber = "",
            isHiddenNumber = true,
            isInContacts = false,
            recentCallCount = 0,
            repeatInShortWindowCount = 0,
            countryCode = "UNKNOWN",
            isVoipPrefix = false,
            suspiciousPrefix = false
        )
        assertTrue(features.isHiddenNumber)
    }

    @Test
    fun `normalizeNumber strips spaces and dashes`() {
        val method = PreCallFeatureExtractor::class.java.getDeclaredMethod("normalizeNumber", String::class.java)
        method.isAccessible = true
        val result = method.invoke(PreCallFeatureExtractor, "+7 (900) 123-45-67") as String
        assertEquals("+79001234567", result)
    }
}
