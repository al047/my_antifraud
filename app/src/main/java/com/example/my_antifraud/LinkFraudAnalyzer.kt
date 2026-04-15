package com.example.my_antifraud

import java.net.URI
import java.util.Locale

data class LinkCheckResult(
    val hasLinks: Boolean,
    val isSuspicious: Boolean,
    val riskScore: Int,
    val reasons: List<String>
)

object LinkFraudAnalyzer {
    private val urlRegex = Regex(
        pattern = """(?i)\b((?:https?://|www\.)[^\s<>()]+|(?:[a-z0-9-]+\.)+[a-z]{2,}(?:/[^\s<>()]*)?)"""
    )

    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "ow.ly", "cutt.ly", "rb.gy"
    )

    private val suspiciousTlds = setOf(
        "top", "xyz", "click", "fit", "work", "gq", "tk", "ml", "cf", "ga"
    )

    private val suspiciousTokens = listOf(
        "secure", "verify", "verification", "login", "signin", "account", "bank",
        "wallet", "payment", "support", "confirm", "update", "blocked", "bonus", "gift"
    )

    fun analyze(text: String): LinkCheckResult {
        val rawLinks = urlRegex.findAll(text)
            .map { it.value.trim().trimEnd('.', ',', ';', ':', ')', ']', '}', '!', '?') }
            .filter { it.isNotBlank() }
            .toList()

        if (rawLinks.isEmpty()) {
            return LinkCheckResult(
                hasLinks = false,
                isSuspicious = false,
                riskScore = 0,
                reasons = emptyList()
            )
        }

        var bestRisk = 0
        val reasons = mutableListOf<String>()

        for (raw in rawLinks) {
            val score = scoreLink(raw)
            if (score.score > bestRisk) bestRisk = score.score
            if (score.score >= SUSPICIOUS_LINK_THRESHOLD) {
                reasons += "Suspicious link: ${score.hostForDisplay} (${score.signals.joinToString()})"
            }
        }

        return LinkCheckResult(
            hasLinks = true,
            isSuspicious = bestRisk >= SUSPICIOUS_LINK_THRESHOLD,
            riskScore = bestRisk.coerceIn(0, 100),
            reasons = reasons.distinct()
        )
    }

    private fun scoreLink(rawUrl: String): LinkScore {
        val normalized = normalizeForParsing(rawUrl)
        val uri = runCatching { URI(normalized) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.US)?.trim('.').orEmpty()
        val pathQuery = buildString {
            append(uri?.rawPath.orEmpty())
            append("?")
            append(uri?.rawQuery.orEmpty())
        }.lowercase(Locale.US)

        var score = 0
        val signals = mutableListOf<String>()

        val hostNoWww = host.removePrefix("www.")
        val tld = hostNoWww.substringAfterLast('.', missingDelimiterValue = "")

        if (hostNoWww in shortenerDomains) {
            score += 35
            signals += "shortened-domain"
        }
        if (isIpv4(hostNoWww)) {
            score += 35
            signals += "ip-address-host"
        }
        if ("xn--" in hostNoWww) {
            score += 30
            signals += "punycode-domain"
        }
        if (hostNoWww.count { it == '.' } >= 3) {
            score += 15
            signals += "many-subdomains"
        }
        if (tld in suspiciousTlds) {
            score += 20
            signals += "high-risk-tld"
        }
        if (normalized.startsWith("http://", ignoreCase = true)) {
            score += 10
            signals += "http-no-tls"
        }
        if ("@" in rawUrl) {
            score += 20
            signals += "contains-at-sign"
        }
        if (rawUrl.length > 120) {
            score += 10
            signals += "very-long-url"
        }

        val tokenHits = suspiciousTokens.count { token ->
            hostNoWww.contains(token) || pathQuery.contains(token)
        }
        if (tokenHits >= 2) {
            score += 20
            signals += "phishing-keywords"
        } else if (tokenHits == 1) {
            score += 10
            signals += "sensitive-keyword"
        }

        return LinkScore(
            score = score.coerceIn(0, 100),
            hostForDisplay = hostNoWww.ifBlank { rawUrl },
            signals = if (signals.isEmpty()) listOf("no-critical-signal") else signals
        )
    }

    private fun normalizeForParsing(rawUrl: String): String {
        return if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
    }

    private fun isIpv4(host: String): Boolean {
        val parts = host.split(".")
        if (parts.size != 4) return false
        return parts.all { part ->
            part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }

    private data class LinkScore(
        val score: Int,
        val hostForDisplay: String,
        val signals: List<String>
    )

    private const val SUSPICIOUS_LINK_THRESHOLD = 45
}
