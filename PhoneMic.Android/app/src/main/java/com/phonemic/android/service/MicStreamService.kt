package com.phonemic.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.phonemic.android.MainActivity
import com.phonemic.android.core.AudioStreamerEngine
import com.phonemic.android.core.StreamStateHolder

class MicStreamService : Service() {

    private val engine = AudioStreamerEngine()
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var lastNotificationStatus: String = "Connecting..."

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startStreaming()
            ACTION_STOP -> stopStreaming()
            ACTION_TOGGLE_PAUSE -> togglePause()
        }
        return START_NOT_STICKY
    }

    private fun togglePause() {
        val s = StreamStateHolder.state.value
        if (!s.isStreaming) return
        val nextPaused = !s.isPaused
        StreamStateHolder.update {
            it.copy(
                isPaused = nextPaused,
                statusSubtitle = if (nextPaused) "Microphone is muted/paused." else "Streaming to ${it.connectedHostName}"
            )
        }
        val text = if (nextPaused) "Paused • Tap Resume to unmute" else lastNotificationStatus
        updateNotification(text, nextPaused)
    }

    private fun startStreaming() {
        createNotificationChannel()
        val notification = buildNotification("Starting stream...", isPaused = false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        acquireLocks()

        val current = StreamStateHolder.state.value
        StreamStateHolder.update {
            it.copy(
                isStreaming = true,
                isConnected = false,
                isPaused = false,
                errorMessage = null,
                statusTitle = "Connecting...",
                statusSubtitle = "Connecting via ${current.connectionMode.shortLabel}..."
            )
        }

        engine.start(
            mode = current.connectionMode,
            sampleRate = current.quality.sampleRate,
            micSource = current.micSource,
            manualIp = current.targetIp,
            udpPort = current.parsedUdpPort,
            usbPort = current.parsedUsbPort,
            onConnected = { transport, hostAddr ->
                StreamStateHolder.update {
                    it.copy(
                        isStreaming = true,
                        isConnected = true,
                        activeTransport = transport,
                        connectedHostName = hostAddr,
                        statusTitle = "Connected",
                        statusSubtitle = "Streaming to $hostAddr ($transport)",
                        errorMessage = null
                    )
                }
                val aiTag = if (current.aiNoiseCancelEnabled && current.quality.sampleRate == 48000) " • AI Denoise" else ""
                lastNotificationStatus = "Live: $hostAddr (${current.quality.shortLabel}$aiTag)"
                updateNotification(lastNotificationStatus, isPaused = false)
            },
            onError = { err ->
                releaseLocks()
                StreamStateHolder.update {
                    it.copy(
                        isStreaming = false,
                        isConnected = false,
                        isPaused = false,
                        aiEngineActive = false,
                        aiSpeechProbability = 0f,
                        micLevel = 0f,
                        activeTransport = "Standby",
                        statusTitle = "Connection Error",
                        statusSubtitle = err,
                        errorMessage = err
                    )
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        )
    }

    private fun stopStreaming() {
        engine.stop()
        releaseLocks()
        StreamStateHolder.update {
            it.copy(
                isStreaming = false,
                isConnected = false,
                isPaused = false,
                aiEngineActive = false,
                aiSpeechProbability = 0f,
                micLevel = 0f,
                activeTransport = "Standby",
                statusTitle = "Ready",
                statusSubtitle = "Enter PC IP & Port, then tap Start."
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        engine.stop()
        releaseLocks()
        super.onDestroy()
    }

    private fun acquireLocks() {
        if (wakeLock == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PhoneMic::AudioStreamLock")
        }
        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire(6 * 60 * 60 * 1000L)
        }

        try {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(lockMode, "PhoneMic::WifiLowLatencyLock")
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        } catch (_: Exception) {}
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Phone Mic Live Stream",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps your phone microphone active in the background."
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(contentText: String, isPaused: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingOpen = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, MicStreamService::class.java).apply { action = ACTION_TOGGLE_PAUSE }
        val pendingPause = PendingIntent.getService(
            this, 1, pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, MicStreamService::class.java).apply { action = ACTION_STOP }
        val pendingStop = PendingIntent.getService(
            this, 2, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(if (isPaused) "Phone Mic (Muted)" else "Phone Mic Active")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(pendingOpen)
            .addAction(
                if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (isPaused) "Resume" else "Mute",
                pendingPause
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", pendingStop)
            .build()
    }

    private fun updateNotification(text: String, isPaused: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(text, isPaused))
    }

    companion object {
        const val ACTION_START = "com.phonemic.android.START"
        const val ACTION_STOP = "com.phonemic.android.STOP"
        const val ACTION_TOGGLE_PAUSE = "com.phonemic.android.TOGGLE_PAUSE"
        private const val CHANNEL_ID = "phonemic_stream_channel"
        private const val NOTIFICATION_ID = 1001
    }
}
