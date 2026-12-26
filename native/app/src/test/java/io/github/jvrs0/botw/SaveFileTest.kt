package io.github.jvrs0.botw

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SaveFileTest {
    private fun fake(size: Int, header: Int, order: ByteOrder) = ByteArray(size).also {
        ByteBuffer.wrap(it).order(order).putInt(0, header).putInt(4, -1)
    }

    @Test fun wiiU() {
        val info = SaveFile.detect(fake(897160, 0x24ee, ByteOrder.BIG_ENDIAN))!!
        assertEquals("v1.1", info.version)
        assertEquals("Wii U", info.console)
        assertFalse(info.modded)
    }

    @Test fun switchSave() {
        val info = SaveFile.detect(fake(1027248, 0x4730, ByteOrder.LITTLE_ENDIAN))!!
        assertEquals("v1.8/v1.9", info.version)
        assertEquals("Switch", info.console)
    }

    @Test fun modded() = assertTrue(SaveFile.detect(fake(1100000, 0x4730, ByteOrder.LITTLE_ENDIAN))!!.modded)

    @Test fun invalid() {
        assertNull(SaveFile.detect(ByteArray(10)))
        assertNull(SaveFile.detect(ByteArray(1027248)))
    }
}
