package io.github.jvrs0.botw

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

class PrepareTest {
    private val manny = PREPARATIONS.first()
    private fun crc(name: String) = CRC32().apply { update(name.toByteArray()) }.value.toInt()
    private fun flag(e: Editor, name: String) = e.u32(crc("${manny.prefix}_$name"))

    private fun editor(slots: Int): Editor {
        val data = ByteArray(1027248)
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putInt(0, 0x4730).putInt(4, -1)
        var p = 12
        val flags = (manny.flags + "Finish").map { crc("${manny.prefix}_$it") to 1 }
        for ((hash, count) in listOf(ITEMS to slots * 16, 1 to 16, QUANTITY to slots) + flags) {
            repeat(count) { buf.putInt(p, hash); p += 8 }
        }
        return Editor(data, SaveFile.detect(data)!!)
    }

    @Test fun turnsOnFlagsAndAddsItemOnce() {
        val e = editor(4)
        assertTrue(e.prepare(manny))
        assertTrue(e.prepare(manny))
        assertEquals(listOf("Animal_Insect_H"), e.items())
        assertEquals(10L, e.quantity(0))
        manny.flags.forEach { assertEquals(1L, flag(e, it)) }
        assertEquals(0L, flag(e, "Finish"))
    }

    @Test fun keepsLargerQuantity() {
        val e = editor(4)
        e.addItem("Animal_Insect_H", 25)
        assertTrue(e.prepare(manny))
        assertEquals(25L, e.quantity(0))
    }

    @Test fun fullInventoryChangesNothing() {
        val e = editor(420)
        repeat(420) { e.addItem("Item_Ore_I", 1) }
        val before = e.snapshot()
        assertFalse(e.prepare(manny))
        assertArrayEquals(before, e.data)
    }
}
