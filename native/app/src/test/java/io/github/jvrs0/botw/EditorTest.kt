package io.github.jvrs0.botw

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EditorTest {
    @Test fun onlyTargetChanges() {
        val data = ByteArray(1027248)
        ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putInt(0, 0x4730).putInt(4, -1).putInt(12, RUPEES).putInt(16, 5)
        val before = data.clone()
        val e = Editor(data, SaveFile.detect(data)!!)
        assertEquals(5L, e.u32(RUPEES))
        e.setU32(RUPEES, 999)
        assertEquals(999L, e.u32(RUPEES))
        assertEquals(listOf(16, 17), data.indices.filter { data[it] != before[it] })
    }

    @Test fun pinsAreAddedAndCleared() {
        val data = ByteArray(1027248)
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putInt(0, 0x4730).putInt(4, -1)
        var p = 12
        fun record(hash: Int, value: Int) { buf.putInt(p, hash).putInt(p + 4, value); p += 8 }
        repeat(2) { record(PIN_TYPES, -1) }
        repeat(6) { record(PIN_POSITIONS, (if (it % 3 == 0) -100000f else 0f).toRawBits()) }
        repeat(3) { record(POSITION, 0) }
        record(111, 0)
        val e = Editor(data, SaveFile.detect(data)!!)
        val before = data.clone()
        assertEquals(1, e.addPins(listOf(Place(111, floatArrayOf(1f, 2f, 3f))), 34, 100))
        assertEquals(1, e.pinCount())
        assertEquals(3f, e.float(PIN_POSITIONS, 2), 0f)
        e.clearPins()
        assertArrayEquals(before, data)
    }

    @Test fun zipKeepsOtherFiles() {
        val files = linkedMapOf("0/game_data.sav" to byteArrayOf(1), "0/option.sav" to byteArrayOf(2))
        val back = Zip.read(Zip.write(files))
        assertEquals(listOf("0/game_data.sav"), Zip.saves(back))
        assertArrayEquals(byteArrayOf(2), back["0/option.sav"])
    }
}
