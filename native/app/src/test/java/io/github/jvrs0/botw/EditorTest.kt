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

    @Test fun zipKeepsOtherFiles() {
        val files = linkedMapOf("0/game_data.sav" to byteArrayOf(1), "0/option.sav" to byteArrayOf(2))
        val back = Zip.read(Zip.write(files))
        assertEquals(listOf("0/game_data.sav"), Zip.saves(back))
        assertArrayEquals(byteArrayOf(2), back["0/option.sav"])
    }
}
