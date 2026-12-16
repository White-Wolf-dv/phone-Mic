package com.phonemic.android.core

/**
 * پروتکل باینری Zero-Allocation دقیقاً هم‌خوان با نسخه ویندوز (PhoneMic.Windows)
 */
object Protocol {
    const val MAGIC_LO: Byte = 0x4D // 'M'
    const val MAGIC_HI: Byte = 0x50 // 'P'
    const val HEADER_SIZE = 12

    const val DEFAULT_UDP_PORT = 5555
    const val DEFAULT_USB_TCP_PORT = 5556

    fun writeHeader(
        target: ByteArray,
        offset: Int,
        sequence: Int,
        sampleRate: Int,
        channels: Byte,
        isPaused: Boolean
    ) {
        target[offset] = MAGIC_LO
        target[offset + 1] = MAGIC_HI

        target[offset + 2] = (sequence and 0xFF).toByte()
        target[offset + 3] = ((sequence ushr 8) and 0xFF).toByte()
        target[offset + 4] = ((sequence ushr 16) and 0xFF).toByte()
        target[offset + 5] = ((sequence ushr 24) and 0xFF).toByte()

        target[offset + 6] = (sampleRate and 0xFF).toByte()
        target[offset + 7] = ((sampleRate ushr 8) and 0xFF).toByte()
        target[offset + 8] = ((sampleRate ushr 16) and 0xFF).toByte()
        target[offset + 9] = ((sampleRate ushr 24) and 0xFF).toByte()

        target[offset + 10] = channels
        target[offset + 11] = if (isPaused) 0x01.toByte() else 0x00.toByte()
    }

    fun writeTcpLengthPrefix(target: ByteArray, packetLength: Int) {
        target[0] = (packetLength and 0xFF).toByte()
        target[1] = ((packetLength ushr 8) and 0xFF).toByte()
    }
}
