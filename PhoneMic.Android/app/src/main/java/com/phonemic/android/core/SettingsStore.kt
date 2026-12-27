package com.phonemic.android.core

import android.content.Context

object SettingsStore {
    private const val PREFS_NAME = "phonemic_prefs"
    private const val KEY_IP = "target_ip"
    private const val KEY_UDP_PORT = "udp_port"
    private const val KEY_USB_PORT = "usb_port"
    private const val KEY_MODE = "connection_mode"
    private const val KEY_QUALITY = "audio_quality"
    private const val KEY_MIC_SOURCE = "mic_source"
    private const val KEY_AI_ENABLED = "ai_enabled"
    private const val KEY_AI_STRENGTH = "ai_strength"
    private const val KEY_MIC_GAIN = "mic_gain"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_FX_ENABLED = "fx_enabled"

    fun loadIntoState(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ip = prefs.getString(KEY_IP, "192.168.1.100") ?: "192.168.1.100"
        val udpPort = prefs.getString(KEY_UDP_PORT, Protocol.DEFAULT_UDP_PORT.toString())
            ?: Protocol.DEFAULT_UDP_PORT.toString()
        val usbPort = prefs.getString(KEY_USB_PORT, Protocol.DEFAULT_USB_TCP_PORT.toString())
            ?: Protocol.DEFAULT_USB_TCP_PORT.toString()
        val modeName = prefs.getString(KEY_MODE, ConnectionMode.WIFI.name)
        val qualityName = prefs.getString(KEY_QUALITY, AudioQuality.HIGH.name)
        val micName = prefs.getString(KEY_MIC_SOURCE, MicSourceMode.UNPROCESSED.name)
        val aiEnabled = prefs.getBoolean(KEY_AI_ENABLED, true)
        val aiStrength = prefs.getFloat(KEY_AI_STRENGTH, 1.0f)
        val micGain = prefs.getFloat(KEY_MIC_GAIN, 1.0f)
        val keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false)
        val themeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.name)
        val fxEnabled = prefs.getBoolean(KEY_FX_ENABLED, true)

        val mode = ConnectionMode.entries.find { it.name == modeName } ?: ConnectionMode.WIFI
        val quality = AudioQuality.entries.find { it.name == qualityName } ?: AudioQuality.HIGH
        val mic = MicSourceMode.entries.find { it.name == micName } ?: MicSourceMode.UNPROCESSED
        val theme = AppThemeMode.entries.find { it.name == themeName } ?: AppThemeMode.DARK

        StreamStateHolder.update {
            it.copy(
                targetIp = ip,
                udpPortText = udpPort,
                usbPortText = usbPort,
                connectionMode = mode,
                quality = quality,
                micSource = mic,
                aiNoiseCancelEnabled = aiEnabled,
                aiNoiseStrength = aiStrength.coerceIn(0.5f, 1.0f),
                micGain = micGain.coerceIn(0.5f, 2.5f),
                keepScreenOn = keepScreenOn,
                themeMode = theme,
                fxEnabled = fxEnabled
            )
        }
    }

    fun save(context: Context, state: StreamState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_IP, state.targetIp.trim())
            .putString(KEY_UDP_PORT, state.udpPortText.trim())
            .putString(KEY_USB_PORT, state.usbPortText.trim())
            .putString(KEY_MODE, state.connectionMode.name)
            .putString(KEY_QUALITY, state.quality.name)
            .putString(KEY_MIC_SOURCE, state.micSource.name)
            .putBoolean(KEY_AI_ENABLED, state.aiNoiseCancelEnabled)
            .putFloat(KEY_AI_STRENGTH, state.aiNoiseStrength)
            .putFloat(KEY_MIC_GAIN, state.micGain)
            .putBoolean(KEY_KEEP_SCREEN_ON, state.keepScreenOn)
            .putString(KEY_THEME_MODE, state.themeMode.name)
            .putBoolean(KEY_FX_ENABLED, state.fxEnabled)
            .apply()
    }
}
