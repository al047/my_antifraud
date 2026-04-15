package com.example.my_antifraud

data class FraudCheckResult(
    val isSuspicious: Boolean,
    val riskScore: Int,
    val reasons: List<String>
)

data class AlertItem(
    val source: String,
    val sender: String,
    val content: String,
    val riskScore: Int,
    val reasons: List<String>,
    val timestampMs: Long = System.currentTimeMillis(),
    val isTest: Boolean = false
)
