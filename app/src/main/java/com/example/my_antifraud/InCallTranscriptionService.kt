package com.example.my_antifraud

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

class InCallTranscriptionService : Service() {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    override fun onCreate() {
        super.onCreate()
        CallSettings.init(applicationContext)
        AlertRepository.init(applicationContext)
        startForeground(NOTIFICATION_ID, buildForegroundNotification())
        CallTextFraudDetector.resetSession()
        startListening()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopListening()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf()
            return
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(fraudRecognitionListener)
        }
        scheduleNextRecognition()
    }

    private fun stopListening() {
        isListening = false
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private fun scheduleNextRecognition() {
        if (!CallSettings.inCallEnabled) {
            stopSelf()
            return
        }
        isListening = true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
        speechRecognizer?.startListening(intent)
    }

    private val fraudRecognitionListener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val chunk = matches?.firstOrNull()?.trim().orEmpty()
            if (chunk.isNotBlank()) {
                processChunk(chunk)
            }
            if (isListening) scheduleNextRecognition()
        }

        override fun onError(error: Int) {
            if (isListening) scheduleNextRecognition()
        }

        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun processChunk(text: String) {
        val appCtx = applicationContext
        CallTextFraudDetector.analyzeChunkAsync(appCtx, text) { result ->
            if (result.isSuspicious) {
                val alert = AlertItem(
                    source = "CALL_LIVE",
                    sender = getString(R.string.unknown_sender),
                    content = text,
                    riskScore = result.fusedRiskScore,
                    reasons = result.reasons
                )
                AlertRepository.addAlert(alert)
                FraudAlertNotifier.showAlert(appCtx, alert)
            }
        }
    }

    private fun buildForegroundNotification(): Notification {
        val channelId = "in_call_transcription"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.in_call_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = getString(R.string.in_call_channel_description) }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.in_call_notification_text))
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 9001

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, InCallTranscriptionService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, InCallTranscriptionService::class.java))
        }
    }
}
