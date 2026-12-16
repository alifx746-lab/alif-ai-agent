package com.heyboys.agent

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "heyboys_agent"
private const val FOREGROUND_ID = 41

class VoiceService : Service(), RecognitionListener {
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(FOREGROUND_ID, serviceNotification())
        listening = true
        startRecognition()
        return START_STICKY
    }

    private fun startRecognition() {
        if (!listening) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            showResultNotification(this, "Speech recognition is unavailable on this device.", 42)
            stopSelf()
            return
        }
        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this).also {
                    it.setRecognitionListener(this)
                }
            }
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Store(this@VoiceService).language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            recognizer?.startListening(request)
        } catch (e: Exception) {
            showResultNotification(this, "Could not start voice recognition: ${e.message}", 42)
            stopSelf()
        }
    }

    override fun onResults(results: Bundle?) {
        val command = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        if (command.isBlank()) {
            retryRecognition()
            return
        }
        scope.launch {
            val response = Agent.handle(this@VoiceService, command)
            showResultNotification(this@VoiceService, response, 42)
            delay(700)
            startRecognition()
        }
    }

    override fun onError(error: Int) {
        if (!listening) return
        scope.launch {
            delay(1200)
            startRecognition()
        }
    }

    private fun retryRecognition() {
        scope.launch {
            delay(700)
            startRecognition()
        }
    }

    override fun onDestroy() {
        listening = false
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() = Unit
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onPartialResults(partialResults: Bundle?) = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "HeyBoys voice assistant", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun serviceNotification(): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle("HeyBoys is listening")
            .setContentText("Voice assistant is active. Tap Stop in the app to end.")
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOngoing(true)
            .build()
}

fun showResultNotification(context: android.content.Context, message: String, id: Int) {
    val manager = context.getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "HeyBoys voice assistant", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }
    val notification = if (Build.VERSION.SDK_INT >= 26) {
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle("HeyBoys")
            .setContentText(message.take(180))
            .setAutoCancel(true)
            .build()
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle("HeyBoys")
            .setContentText(message.take(180))
            .setAutoCancel(true)
            .build()
    }
    manager.notify(id, notification)
}
