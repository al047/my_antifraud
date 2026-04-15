package com.example.my_antifraud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CallTextFraudDetectorTest {

    @Before
    fun setUp() {
        CallTextFraudDetector.resetSession()
    }

    private fun fuse(local: Int, cloud: Int): Int {
        return CallTextFraudDetector.fuseForTest(local, cloud)
    }

    @Test
    fun `fuse returns average of local and cloud`() {
        assertEquals(50, fuse(50, 50))
        assertEquals(60, fuse(70, 50))
        assertEquals(35, fuse(20, 50))
    }

    @Test
    fun `fuse result is clamped to 0-100`() {
        assertTrue(fuse(100, 100) <= 100)
        assertTrue(fuse(0, 0) >= 0)
    }

    @Test
    fun `reset clears session peak`() {
        CallTextFraudDetector.resetSession()
        val sessionPeakField = CallTextFraudDetector::class.java.getDeclaredField("sessionPeakRisk")
        sessionPeakField.isAccessible = true
        assertEquals(0, sessionPeakField.get(CallTextFraudDetector) as Int)
    }

    @Test
    fun `no-op cloud returns empty reasons and zero risk`() {
        val result = NoOpCloudFraudScoringClient.score("тест")
        assertEquals(0, result.riskScore)
        assertTrue(result.reasons.isEmpty())
    }
}
