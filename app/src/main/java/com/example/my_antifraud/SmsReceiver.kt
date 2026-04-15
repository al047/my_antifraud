package com.example.my_antifraud

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.util.concurrent.atomic.AtomicInteger

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val pendingResult = goAsync()
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: run {
            pendingResult.finish()
            return
        }
        val appContext = context.applicationContext
        AlertRepository.init(appContext)
        val pending = mutableListOf<Pair<String, String>>()
        for (message in messages) {
            val body = message.messageBody ?: continue
            val sender = message.displayOriginatingAddress ?: appContext.getString(R.string.unknown_sender)
            pending += body to sender
        }
        if (pending.isEmpty()) {
            pendingResult.finish()
            return
        }
        val remaining = AtomicInteger(pending.size)
        for ((body, sender) in pending) {
            FraudDetector.analyzeAsync(appContext, body) { result ->
                if (result.isSuspicious) {
                    val alert = AlertItem(
                        source = "SMS",
                        sender = sender,
                        content = body,
                        riskScore = result.riskScore,
                        reasons = result.reasons
                    )
                    AlertRepository.addAlert(alert)
                    FraudAlertNotifier.showAlert(appContext, alert)
                }
                if (remaining.decrementAndGet() == 0) {
                    pendingResult.finish()
                }
            }
        }
    }
}
