package io.github.jvrs0.botw

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class SaveInfo(val version: String, val console: String, val modded: Boolean, val order: ByteOrder)

// Tabel dan aturan disalin dari js/zelda-botw.js
object SaveFile {
    private val VERSIONS = listOf("v1.0", "v1.1", "v1.2", "v1.3", "v1.3.1", "Kiosk", "v1.3.3", "v1.3.4",
        "v1.4", "v1.5", "v1.5*", "v1.6", "v1.6*", "v1.6**", "v1.6***", "v1.8/v1.9")
    private val SIZES = intArrayOf(896976, 897160, 897112, 907824, 907824, 916576, 1020648, 1020648,
        1027208, 1027208, 1027248, 1027216, 1027216, 1027216, 1027216, 1027248)
    private val HEADERS = intArrayOf(0x24e2, 0x24ee, 0x2588, 0x29c0, 0x2a46, 0x2f8e, 0x3ef8, 0x3ef9,
        0x471a, 0x471b, 0x471b, 0x471e, 0x0f423d, 0x0f423e, 0x0f423f, 0x4730)

    fun detect(data: ByteArray): SaveInfo? {
        if (data.size !in 896976..1500000) return null
        // Wii U big-endian dulu, lalu Switch little-endian
        for ((console, order) in listOf("Wii U" to ByteOrder.BIG_ENDIAN, "Switch" to ByteOrder.LITTLE_ENDIAN)) {
            val buf = ByteBuffer.wrap(data).order(order)
            if (buf.getInt(4) != -1) continue
            val header = buf.getInt(0)
            val i = HEADERS.indices.firstOrNull { HEADERS[it] == header } ?: continue
            // ukuran berbeda dari bawaan = save yang dimodifikasi
            val exact = HEADERS.indices.firstOrNull { HEADERS[it] == header && SIZES[it] == data.size }
            return SaveInfo(VERSIONS[exact ?: i], console, exact == null, order)
        }
        return null
    }
}
