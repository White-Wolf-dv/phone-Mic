package com.phonemic.android.core

enum class ConnectionMode(val label: String, val shortLabel: String) {
    WIFI("Wi-Fi (Manual IP & Port)", "Wi-Fi"),
    USB("USB Cable (ADB)", "USB")
}

enum class AudioQuality(val label: String, val shortLabel: String, val sampleRate: Int) {
    HIGH("High Quality (48 kHz)", "48 kHz", 48000),
    STANDARD("Standard (44.1 kHz)", "44.1 kHz", 44100),
    VOICE("Voice (24 kHz)", "24 kHz", 24000)
}

enum class MicSourceMode(val label: String) {
    UNPROCESSED("Raw / Studio (Unprocessed)"),
    DEFAULT_MIC("Standard Mic"),
    VOICE_COMM("Voice Optimized (AGC/NS)")
}

enum class AppThemeMode(val label: String, val code: String) {
    DARK("Night City", "DARK"),
    LIGHT("Corp Light", "LIGHT")
}

data class StreamState(
    val isStreaming: Boolean = false,
    val isConnected: Boolean = false,
    val isPaused: Boolean = false,
    val activeTransport: String = "Standby",
    val connectedHostName: String = "",
    val targetIp: String = "192.168.1.100",
    val udpPortText: String = Protocol.DEFAULT_UDP_PORT.toString(),
    val usbPortText: String = Protocol.DEFAULT_USB_TCP_PORT.toString(),
    val connectionMode: ConnectionMode = ConnectionMode.WIFI,
    val quality: AudioQuality = AudioQuality.HIGH,
    val micSource: MicSourceMode = MicSourceMode.UNPROCESSED,
    val aiNoiseCancelEnabled: Boolean = true,
    val aiNoiseStrength: Float = 1.0f,
    val micGain: Float = 1.0f,
    val keepScreenOn: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val fxEnabled: Boolean = true,
    val aiEngineActive: Boolean = false,
    val aiSpeechProbability: Float = 0f,
    val micLevel: Float = 0f,
    val packetsSent: Long = 0L,
    val bitrateKbps: Int = 0,
    val elapsedSeconds: Long = 0L,
    val statusTitle: String = "Ready",
    val statusSubtitle: String = "Enter PC IP & Port, then tap Start.",
    val errorMessage: String? = null
) {
    val parsedUdpPort: Int
        get() = udpPortText.trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: Protocol.DEFAULT_UDP_PORT

    val parsedUsbPort: Int
        get() = usbPortText.trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: Protocol.DEFAULT_USB_TCP_PORT
}
