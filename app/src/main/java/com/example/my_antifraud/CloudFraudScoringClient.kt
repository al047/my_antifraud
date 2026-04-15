package com.example.my_antifraud

data class CloudFraudResponse(
    val riskScore: Int,
    val reasons: List<String>
)

interface CloudFraudScoringPort {
    fun score(text: String): CloudFraudResponse
}

object NoOpCloudFraudScoringClient : CloudFraudScoringPort {
    override fun score(text: String): CloudFraudResponse {
        return CloudFraudResponse(
            riskScore = 0,
            reasons = emptyList()
        )
    }
}

object CloudFraudScoringProvider {
    @Volatile
    var client: CloudFraudScoringPort = NoOpCloudFraudScoringClient
}

class RealCloudFraudScoringClient(
    private val endpoint: String
) : CloudFraudScoringPort {
    override fun score(text: String): CloudFraudResponse {
        return CloudFraudResponse(
            riskScore = 0,
            reasons = listOf("cloud-api-disabled")
        )
    }
}
