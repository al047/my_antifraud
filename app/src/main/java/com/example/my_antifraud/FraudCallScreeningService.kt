package com.example.my_antifraud

import android.telecom.Call
import android.telecom.CallScreeningService

class FraudCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val appCtx = applicationContext
        CallSettings.init(appCtx)
        AlertRepository.init(appCtx)

        if (!CallSettings.preAnswerEnabled) {
            respondAllowCall(callDetails)
            return
        }

        val rawNumber = callDetails.handle?.schemeSpecificPart

        val result = PreCallFraudEngine.analyze(appCtx, rawNumber)

        if (result.isSuspicious) {
            val alert = AlertItem(
                source = "CALL",
                sender = rawNumber ?: getString(R.string.unknown_sender),
                content = getString(R.string.incoming_call_content),
                riskScore = result.riskScore,
                reasons = result.reasons
            )
            AlertRepository.addAlert(alert)
            FraudAlertNotifier.showAlert(appCtx, alert)
        }

        val shouldBlock = CallSettings.autoBlockEnabled &&
                result.riskScore >= CallSettings.BLOCK_THRESHOLD

        val response = CallResponse.Builder()
            .setRejectCall(shouldBlock)
            .setDisallowCall(shouldBlock)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()

        respondToCall(callDetails, response)
    }

    private fun respondAllowCall(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setRejectCall(false)
                .setDisallowCall(false)
                .build()
        )
    }
}
