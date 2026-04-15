package com.example.my_antifraud

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MessengerNotificationListenerService : NotificationListenerService() {

    private val monitoredPackages = setOf(
        "org.telegram.messenger",
        "com.whatsapp",
        "com.viber.voip",
        "com.facebook.orca",
        "com.instagram.android"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val packageName = sbn.packageName ?: return
        if (packageName !in monitoredPackages) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        val combined = "$title $text".trim()
        if (combined.isBlank()) return

        val appCtx = applicationContext
        AlertRepository.init(appCtx)
        val src = packageName.substringAfterLast('.')
        val sender = title.ifBlank { appCtx.getString(R.string.unknown_sender) }
        FraudDetector.analyzeAsync(appCtx, combined) { result ->
            if (!result.isSuspicious) return@analyzeAsync
            val alert = AlertItem(
                source = src,
                sender = sender,
                content = text,
                riskScore = result.riskScore,
                reasons = result.reasons
            )
            AlertRepository.addAlert(alert)
            FraudAlertNotifier.showAlert(appCtx, alert)
        }
    }
}
