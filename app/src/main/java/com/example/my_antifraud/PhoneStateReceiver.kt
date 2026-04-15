package com.example.my_antifraud

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

class PhoneStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val appContext = context.applicationContext
        CallSettings.init(appContext)

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        when (state) {
            TelephonyManager.EXTRA_STATE_OFFHOOK -> maybeStartInCallAnalysis(appContext)
            TelephonyManager.EXTRA_STATE_IDLE -> {
                appContext.stopService(Intent(appContext, InCallTranscriptionService::class.java))
            }
        }
    }

    private fun maybeStartInCallAnalysis(context: Context) {
        if (!CallSettings.inCallEnabled) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, InCallTranscriptionService::class.java)
        ContextCompat.startForegroundService(context, intent)
    }
}
