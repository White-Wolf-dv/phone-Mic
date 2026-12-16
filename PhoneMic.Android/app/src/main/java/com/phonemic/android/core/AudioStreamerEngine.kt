package com.phonemic.android.core

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Process
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

/**
 * موتور نهایی ضبط و ارسال صدای فوق‌کم‌تاخیر (Zero-GC، فریم‌های دقیق ۱۰ میلی‌ثانیه‌ای)
 */
class AudioStreamerEngine {

    @Volatile
    private var isRunning = false
    private var workerThread: Thread? = null

    fun start(
        mode: ConnectionMode,
        sampleRate: Int,
        micSource: MicSourceMode,
        manualIp: String,
        udpPort: Int,
        usbPort: Int,
        onConnected: (transport: String, hostName: String) -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        isRunning = true

        workerThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            runStreamLoop(mode, sampleRate, micSource, manualIp, udpPort, usbPort, onConnected, onError)
        }, "PhoneMic-AudioThread").apply {
            start()
        }
    }

    @SuppressLint("MissingPermission")
    private fun runStreamLoop(
        mode: ConnectionMode,
        sampleRate: Int,
        micSource: MicSourceMode,
        manualIp: String,
        udpPort: Int,
        usbPort: Int,
        onConnected: (String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        var tcpSocket: Socket? = null
        var tcpOut: OutputStream? = null
        var udpSocket: DatagramSocket? = null
        var udpTargetAddr: InetAddress? = null
        var useTcp = false
        var aiSuppressor: AiNoiseSuppressor? = null

        try {
            when (mode) {
                ConnectionMode.USB -> {
                    tcpSocket = connectUsbWithRetry(usbPort)
                    if (tcpSocket == null) {
                        onError("اتصال USB برقرار نشد. مطمئن شوید برنامه ویندوز باز، کابل وصل و USB Debugging فعال است (Port: $usbPort).")
                        return
                    }
                    tcpOut = tcpSocket.getOutputStream()
                    useTcp = true
                    onConnected("USB Cable", "127.0.0.1:$usbPort")
                }

                ConnectionMode.WIFI -> {
                    val targetIp = manualIp.trim()
                    if (targetIp.isEmpty()) {
                        onError("لطفاً آدرس IP کامپیوتر ویندوز را وارد کنید.")
                        return
                    }
                    if (udpPort !in 1..65535) {
                        onError("شماره پورت UDP نامعتبر است (باید بین 1 تا 65535 باشد).")
                        return
                    }

                    udpTargetAddr = InetAddress.getByName(targetIp)
                    udpSocket = DatagramSocket().apply {
                        sendBufferSize = 32 * 1024
                        trafficClass = 0xB8 // DSCP EF (اولویت ترافیک صوتی در روتر)
                    }
                    onConnected("Wi-Fi UDP", "$targetIp:$udpPort")
                }
            }

            if (sampleRate == AiNoiseSuppressor.REQUIRED_SAMPLE_RATE) {
                aiSuppressor = AiNoiseSuppressor()
            }

            val samplesPerFrame = sampleRate / 100
            val pcmFrameBytes = samplesPerFrame * 2
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val recordBufferSize = maxOf(minBuf, pcmFrameBytes * 3)

            val audioRecord = createBestAudioRecord(micSource, sampleRate, recordBufferSize)
            if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                onError("میکروفن گوشی آماده نشد. دسترسی میکروفن را بررسی کنید.")
                return
            }

            val attachedEffects = if (micSource == MicSourceMode.UNPROCESSED) {
                disableHardwareAudioEffects(audioRecord.audioSessionId)
            } else {
                emptyList()
            }

            val tcpPrefixSize = if (useTcp) 2 else 0
            val pcmOffset = tcpPrefixSize + Protocol.HEADER_SIZE
            val packetLength = Protocol.HEADER_SIZE + pcmFrameBytes
            val sendBuffer = ByteArray(tcpPrefixSize + packetLength)
            val udpPacket = if (!useTcp && udpTargetAddr != null) {
                DatagramPacket(sendBuffer, packetLength, udpTargetAddr, udpPort)
            } else null

            var sequence = 1
            var smoothedLevel = 0f
            var smoothedVad = 0f
            val startTimeMs = System.currentTimeMillis()
            var lastUiUpdateMs = 0L
            val bitrateKbps = (sampleRate * 16) / 1000

            audioRecord.startRecording()

            try {
                while (isRunning) {
                    val read = readExactFrame(audioRecord, sendBuffer, pcmOffset, pcmFrameBytes)
                    if (read <= 0) continue

                    val currentState = StreamStateHolder.state.value
                    val isPaused = currentState.isPaused
                    val gain = currentState.micGain
                    var aiActiveThisFrame = false
                    var frameVad = 0f

                    if (!isPaused) {
                        if (currentState.aiNoiseCancelEnabled &&
                            aiSuppressor != null &&
                            aiSuppressor.isAvailable &&
                            read == AiNoiseSuppressor.FRAME_BYTES
                        ) {
                            frameVad = aiSuppressor.processPcm16InPlace(
                                buffer = sendBuffer,
                                offset = pcmOffset,
                                length = read,
                                strength = currentState.aiNoiseStrength,
                                gain = gain
                            )
                            aiActiveThisFrame = true
                        } else if (aiSuppressor != null) {
                            aiSuppressor.applyGainOnlyInPlace(sendBuffer, pcmOffset, read, gain)
                        } else if (abs(gain - 1.0f) >= 0.01f) {
                            applySimpleGain(sendBuffer, pcmOffset, read, gain)
                        }
                    }

                    val currentPacketLen = Protocol.HEADER_SIZE + read

                    if (useTcp) {
                        Protocol.writeTcpLengthPrefix(sendBuffer, currentPacketLen)
                    }

                    Protocol.writeHeader(
                        target = sendBuffer,
                        offset = tcpPrefixSize,
                        sequence = sequence++,
                        sampleRate = sampleRate,
                        channels = 1,
                        isPaused = isPaused
                    )

                    if (useTcp) {
                        tcpOut?.write(sendBuffer, 0, 2 + currentPacketLen)
                    } else if (udpPacket != null && udpSocket != null) {
                        udpPacket.length = currentPacketLen
                        udpSocket.send(udpPacket)
                    }

                    val now = System.currentTimeMillis()
                    if (now - lastUiUpdateMs >= 33) {
                        lastUiUpdateMs = now
                        val peak = if (isPaused) 0f else computePeak(sendBuffer, pcmOffset, read)
                        val target = (peak * 1.25f).coerceIn(0f, 1f)
                        smoothedLevel = if (target > smoothedLevel) {
                            smoothedLevel + (target - smoothedLevel) * 0.5f
                        } else {
                            smoothedLevel + (target - smoothedLevel) * 0.2f
                        }

                        smoothedVad = if (aiActiveThisFrame) {
                            smoothedVad + (frameVad - smoothedVad) * 0.35f
                        } else {
                            0f
                        }

                        StreamStateHolder.update {
                            it.copy(
                                micLevel = smoothedLevel,
                                aiEngineActive = aiActiveThisFrame,
                                aiSpeechProbability = smoothedVad,
                                packetsSent = sequence.toLong(),
                                bitrateKbps = bitrateKbps,
                                elapsedSeconds = (now - startTimeMs) / 1000L
                            )
                        }
                    }
                }
            } finally {
                attachedEffects.forEach { release -> try { release() } catch (_: Exception) {} }
                try {
                    audioRecord.stop()
                    audioRecord.release()
                } catch (_: Exception) {}
            }
        } catch (ex: Exception) {
            if (isRunning) {
                onError("اتصال قطع شد: ${ex.localizedMessage ?: "خطای شبکه"}")
            }
        } finally {
            isRunning = false
            aiSuppressor?.close()
            try { tcpSocket?.close() } catch (_: Exception) {}
            try { udpSocket?.close() } catch (_: Exception) {}
        }
    }

    private fun readExactFrame(audioRecord: AudioRecord, buffer: ByteArray, offset: Int, targetBytes: Int): Int {
        var totalRead = 0
        while (totalRead < targetBytes && isRunning) {
            val r = audioRecord.read(
                buffer,
                offset + totalRead,
                targetBytes - totalRead,
                AudioRecord.READ_BLOCKING
            )
            if (r <= 0) return r
            totalRead += r
        }
        return totalRead
    }

    private fun connectUsbWithRetry(usbPort: Int): Socket? {
        repeat(3) { attempt ->
            if (!isRunning) return null
            try {
                return Socket().apply {
                    tcpNoDelay = true
                    sendBufferSize = 32 * 1024
                    connect(InetSocketAddress("127.0.0.1", usbPort), 700)
                }
            } catch (_: Exception) {
                if (attempt < 2) {
                    try { Thread.sleep(250) } catch (_: InterruptedException) {}
                }
            }
        }
        return null
    }

    private fun disableHardwareAudioEffects(sessionId: Int): List<() -> Unit> {
        val releasers = mutableListOf<() -> Unit>()
        try {
            if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(sessionId)?.let { ns ->
                    ns.enabled = false
                    releasers += { ns.release() }
                }
            }
        } catch (_: Exception) {}
        try {
            if (AutomaticGainControl.isAvailable()) {
                AutomaticGainControl.create(sessionId)?.let { agc ->
                    agc.enabled = false
                    releasers += { agc.release() }
                }
            }
        } catch (_: Exception) {}
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(sessionId)?.let { aec ->
                    aec.enabled = false
                    releasers += { aec.release() }
                }
            }
        } catch (_: Exception) {}
        return releasers
    }

    @SuppressLint("MissingPermission")
    private fun createBestAudioRecord(sourceMode: MicSourceMode, sampleRate: Int, bufferSize: Int): AudioRecord? {
        val sources = when (sourceMode) {
            MicSourceMode.UNPROCESSED -> listOf(
                MediaRecorder.AudioSource.UNPROCESSED,
                MediaRecorder.AudioSource.MIC
            )
            MicSourceMode.VOICE_COMM -> listOf(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.MIC
            )
            MicSourceMode.DEFAULT_MIC -> listOf(MediaRecorder.AudioSource.MIC)
        }

        for (src in sources) {
            try {
                val ar = AudioRecord.Builder()
                    .setAudioSource(src)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .build()

                if (ar.state == AudioRecord.STATE_INITIALIZED) {
                    return ar
                } else {
                    ar.release()
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun applySimpleGain(buffer: ByteArray, offset: Int, length: Int, gain: Float) {
        var i = offset
        val end = offset + length - 1
        while (i < end) {
            val lo = buffer[i].toInt() and 0xFF
            val hi = buffer[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val boosted = (sample * gain).toInt().coerceIn(-32768, 32767)
            buffer[i] = (boosted and 0xFF).toByte()
            buffer[i + 1] = ((boosted shr 8) and 0xFF).toByte()
            i += 2
        }
    }

    private fun computePeak(buffer: ByteArray, offset: Int, length: Int): Float {
        var maxVal = 0
        var i = offset
        val end = offset + length - 1
        while (i < end) {
            val lo = buffer[i].toInt() and 0xFF
            val hi = buffer[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val a = abs(sample)
            if (a > maxVal) maxVal = a
            i += 2
        }
        return maxVal / 32768f
    }

    fun stop() {
        isRunning = false
        try {
            workerThread?.join(500)
        } catch (_: Exception) {}
        workerThread = null
    }
}
