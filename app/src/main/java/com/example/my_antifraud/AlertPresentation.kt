package com.example.my_antifraud

import android.content.Context

fun Context.alertSourceLabel(source: String): String {
    return when (source) {
        "SMS" -> getString(R.string.source_sms)
        "CALL" -> getString(R.string.source_call)
        "CALL_LIVE" -> getString(R.string.source_call_live)
        "SELF_TEST" -> getString(R.string.source_self_test)
        "telegram" -> "Telegram"
        "whatsapp" -> "WhatsApp"
        "viber" -> "Viber"
        "orca" -> "Messenger"
        "android" -> "Instagram"
        else -> source
    }
}

fun Context.formatAlertReasons(reasons: List<String>): String {
    return reasons.distinct().joinToString(separator = ", ") { reason ->
        when {
            reason == "hidden-number" -> getString(R.string.reason_hidden_number)
            reason == "not-in-contacts" -> getString(R.string.reason_not_in_contacts)
            reason == "voip-prefix" -> getString(R.string.reason_voip_prefix)
            reason == "suspicious-prefix" -> getString(R.string.reason_suspicious_prefix)
            reason == "unknown-country-code" -> getString(R.string.reason_unknown_country)
            reason.startsWith("rapid-repeated-calls") -> getString(R.string.reason_rapid_repeated_calls)
            reason.startsWith("repeated-calls") -> getString(R.string.reason_repeated_calls)
            reason.startsWith("frequent-unknown-caller") -> getString(R.string.reason_frequent_unknown_caller)
            reason.startsWith("ML p(scam)=") -> getString(R.string.reason_ml_detected)
            reason.startsWith("Suspicious link:") -> getString(R.string.reason_suspicious_link)
            reason == "local-ml-error" -> getString(R.string.reason_local_ml_unavailable)
            reason == "cloud-disabled" -> getString(R.string.reason_cloud_disabled)
            reason == "cloud-api-disabled" -> getString(R.string.reason_cloud_disabled)
            reason == "no-risk-signals" -> getString(R.string.reason_no_risk_signals)
            else -> reason
        }
    }
}
