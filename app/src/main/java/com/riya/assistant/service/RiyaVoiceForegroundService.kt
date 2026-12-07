package com.riya.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import com.riya.assistant.MainActivity
import com.riya.assistant.ai.AiEngineRouter
import com.riya.assistant.ai.WakeMatchResult
import com.riya.assistant.core.model.AssistantState
import com.riya.assistant.core.model.RiyaSettings
import com.riya.assistant.core.security.KeystoreCryptoManager
import com.riya.assistant.core.storage.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class RiyaVoiceForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "nexa_background_voice_channel"
        const val NOTIFICATION_ID = 4010
        const val ACTION_STOP = "com.riya.assistant.action.STOP_WAKE"
    }

    private val main = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val router = AiEngineRouter()
    private var recognizer: SpeechRecognizer? = null
    private var wakeSettings = RiyaSettings()
    private var errorStreak = 0

    @Volatile
    private var running = false
    private var paused = false

    private val loopRunnable = Runnable { listenOnce() }
    private val resumeRunnable = Runnable { resumeIfIdle() }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val micGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            stopSelf()
            return
        }
        try {
            startForeground(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {
            stopSelf()
            return
        }
        running = true
        WakeBridge.pauseCallback = { main.post { pauseUntilIdle() } }
        ioScope.launch {
            runCatching {
                wakeSettings = SettingsDataStore(applicationContext, KeystoreCryptoManager()).settingsFlow.first()
            }
            main.post { listenOnce() }
        }
    }

    // ---- Wake-name listening: mic is used only for short on-device checks for the wake name.
    // Nothing is recorded, saved or sent anywhere. The mic is released as soon as the name is heard.

    private fun schedule(delayMs: Long) {
        main.removeCallbacks(loopRunnable)
        main.postDelayed(loopRunnable, delayMs)
    }

    private fun listenOnce() {
        if (!running || paused) return
        if (WakeBridge.busyProvider?.invoke() == true) {
            schedule(2000L)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            schedule(15_000L)
            return
        }
        destroyRecognizer()
        val r = try {
            SpeechRecognizer.createSpeechRecognizer(this)
        } catch (_: Exception) {
            schedule(5000L)
            return
        }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val hit = partial.firstOrNull {
                    router.matchWakePhrase(it, wakeSettings) !is WakeMatchResult.NoWakePhrase
                }
                if (hit != null && !paused) {
                    onWakeHeard(hit)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val hit = heard.firstOrNull {
                    router.matchWakePhrase(it, wakeSettings) !is WakeMatchResult.NoWakePhrase
                }
                if (hit != null) {
                    onWakeHeard(hit)
                } else {
                    errorStreak = 0
                    schedule(150L)
                }
            }

            override fun onError(error: Int) {
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    stopSelf()
                    return
                }
                val delayMs = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        errorStreak = 0
                        250L
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 2000L
                    else -> {
                        errorStreak++
                        (1500L * errorStreak).coerceAtMost(15_000L)
                    }
                }
                schedule(delayMs)
            }
        })
        recognizer = r
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, wakeSettings.languageTag)

            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        runCatching { r.startListening(intent) }.onFailure { schedule(3000L) }
    }

    private fun onWakeHeard(text: String) {
        paused = true
        main.removeCallbacks(loopRunnable)
        destroyRecognizer()
        // Light up the Nexa tile (pop-up) the moment the name is heard.
        runCatching {
            NexaOverlayService.showPopup(
                context = this,
                state = AssistantState.LISTENING,
                headline = "Listening...",
                subText = "Nexa is active"
            )
        }
        // Give the system recognizer a moment to fully release the microphone before the app
        // opens its own listening session; otherwise the app's recognizer fails with BUSY.
        main.postDelayed({
            val h = WakeBridge.handler
            if (h != null) {
                h(text)
            } else {
                runCatching {
                    startActivity(
                        Intent(this, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            .putExtra("nexa_quick_cmd", text)
                            .putExtra("nexa_from_wake", true)
                    )
                }
            }
        }, 450L)
        main.removeCallbacks(resumeRunnable)
        main.postDelayed(resumeRunnable, 8000L)
    }

    private fun pauseUntilIdle() {
        paused = true
        idleChecks = 0
        main.removeCallbacks(loopRunnable)
        destroyRecognizer()
        main.removeCallbacks(resumeRunnable)
        main.postDelayed(resumeRunnable, 2500L)
    }

    private var idleChecks = 0

    private fun resumeIfIdle() {
        if (!running) return
        if (WakeBridge.busyProvider?.invoke() == true) {
            idleChecks = 0
            main.removeCallbacks(resumeRunnable)
            main.postDelayed(resumeRunnable, 2500L)
            return
        }
        // Require the app to stay idle across two checks, so we never grab the mic
        // in the short gap between the app speaking and the app listening.
        if (++idleChecks < 2) {
            main.removeCallbacks(resumeRunnable)
            main.postDelayed(resumeRunnable, 2500L)
            return
        }
        idleChecks = 0
        paused = false
        errorStreak = 0
        listenOnce()
    }

    private fun destroyRecognizer() {
        runCatching {
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacks(loopRunnable)
        main.removeCallbacks(resumeRunnable)
        destroyRecognizer()
        WakeBridge.pauseCallback = null
        ioScope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nexa Wake & Voice Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Nexa ready for hands-free voice commands."
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingOpen = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = Intent(this, RiyaVoiceForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val pendingStop = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Nexa is waiting for its name")
            .setContentText("Listens only for \"Nexa\". Tap Stop to turn the mic off.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(pendingOpen)
            .addAction(0, "Stop", pendingStop)
            .build()
    }
}
