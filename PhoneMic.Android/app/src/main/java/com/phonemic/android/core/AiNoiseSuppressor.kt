package com.phonemic.android.core

import cn.enaium.rnnoise.Rnnoise
import cn.enaium.rnnoise.createRnnoise
import kotlin.math.abs
import kotlin.math.tanh

/**
 * پردازشگر هوش مصنوعی حذف نویز مبتنی بر RNNoise (فریم‌های ۴۸۰ نمونه‌ای = ۱۰ میلی‌ثانیه در ۴۸ کیلوهرتز)
 * شامل تقویت ورودی (Mic Gain) و Soft Limiter بدون تخصیص حافظه اضافی (Zero-GC)
 */
class AiNoiseSuppressor : AutoCloseable {

    companion object {
        const val REQUIRED_SAMPLE_RATE = 48000
        const val FRAME_SAMPLES = 480
        const val FRAME_BYTES = FRAME_SAMPLES * 2
    }

    private var rnnoise: Rnnoise? = null
    private val inputFloat = FloatArray(FRAME_SAMPLES)
    private val outputFloat = FloatArray(FRAME_SAMPLES)

    val isAvailable: Boolean
        get() = rnnoise != null

    init {
        rnnoise = try {
            createRnnoise()
        } catch (_: Throwable) {
            null
        }
    }

    fun applyGainOnlyInPlace(buffer: ByteArray, offset: Int, length: Int, gain: Float) {
        if (abs(gain - 1.0f) < 0.01f) return
        var i = offset
        val end = offset + length - 1
        while (i < end) {
            val lo = buffer[i].toInt() and 0xFF
            val hi = buffer[i + 1].toInt()
            val raw = (hi shl 8) or lo
            val boosted = softLimitPcm16(raw * gain)
            buffer[i] = (boosted and 0xFF).toByte()
            buffer[i + 1] = ((boosted shr 8) and 0xFF).toByte()
            i += 2
        }
    }

    fun processPcm16InPlace(
        buffer: ByteArray,
        offset: Int,
        length: Int,
        strength: Float = 1.0f,
        gain: Float = 1.0f
    ): Float {
        val engine = rnnoise ?: return 0f
        if (length != FRAME_BYTES) return 0f

        var byteIdx = offset
        for (i in 0 until FRAME_SAMPLES) {
            val lo = buffer[byteIdx].toInt() and 0xFF
            val hi = buffer[byteIdx + 1].toInt()
            val sample = (hi shl 8) or lo
            inputFloat[i] = (sample * gain).coerceIn(-32768f, 32767f)
            byteIdx += 2
        }

        val speechProb = engine.processFrame(inputFloat, outputFloat).coerceIn(0f, 1f)

        val wet = strength.coerceIn(0f, 1f)
        val dry = 1f - wet

        byteIdx = offset
        for (i in 0 until FRAME_SAMPLES) {
            val mixed = if (wet >= 0.99f) {
                outputFloat[i]
            } else {
                outputFloat[i] * wet + inputFloat[i] * dry
            }
            val finalSample = softLimitPcm16(mixed)
            buffer[byteIdx] = (finalSample and 0xFF).toByte()
            buffer[byteIdx + 1] = ((finalSample shr 8) and 0xFF).toByte()
            byteIdx += 2
        }

        return speechProb
    }

    private fun softLimitPcm16(value: Float): Int {
        val norm = value / 32768f
        val limited = if (abs(norm) > 0.88f) tanh(norm.toDouble()).toFloat() else norm
        return (limited * 32767f).toInt().coerceIn(-32768, 32767)
    }

    override fun close() {
        try {
            rnnoise?.close()
        } catch (_: Throwable) {
        } finally {
            rnnoise = null
        }
    }
}
