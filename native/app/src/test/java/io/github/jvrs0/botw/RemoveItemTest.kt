package io.github.jvrs0.botw

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RemoveItemTest {
    private fun editor(): Editor {
        val data = ByteArray(1027248)
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putInt(0, 0x4730).putInt(4, -1)
        var p = 12
        for ((hash, count) in listOf(ITEMS to 64, 1 to 16, QUANTITY to 4, EQUIPPED to 4, MODIFIERS.getValue("weapons").first to 4)) {
            repeat(count) { buf.putInt(p, hash); p += 8 }
        }
        return Editor(data, SaveFile.detect(data)!!)
    }

    @Test fun shiftsEverythingTogether() {
        val e = editor()
        listOf("A", "B", "C").forEachIndexed { i, id -> e.addItem(id, i + 1L) }
        e.setU32(EQUIPPED, 1, 2)
        val flags = MODIFIERS.getValue("weapons").first
        for (i in 0..2) e.setU32(flags, 10L + i, i)
        e.removeItem(1, "weapons", 1)
        assertEquals(listOf("A", "C"), e.items())
        assertEquals(3L, e.quantity(1))
        assertEquals(1L, e.u32(EQUIPPED, 1))
        assertEquals(0L, e.u32(EQUIPPED, 2))
        assertEquals(12L, e.u32(flags, 1))
    }

    @Test fun removeFromFullList() {
        val e = editor()
        listOf("A", "B", "C", "D").forEach { e.addItem(it, 1) }
        e.removeItem(0, "materials", 0)
        assertEquals(listOf("B", "C", "D"), e.items())
    }
}
