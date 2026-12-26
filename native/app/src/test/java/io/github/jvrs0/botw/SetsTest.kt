package io.github.jvrs0.botw
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertTrue
import org.junit.Test

class SetsTest {
    @Test fun setsAndChanges() {
    val data = ByteArray(1027248)
    val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putInt(0, 0x4730).putInt(4, -1)
    var p = 12
    fun rec(hash: Int, v: Int = 0) { buf.putInt(p, hash).putInt(p + 4, v); p += 8 }
    rec(RUPEES, 5)
    repeat(20 * 16) { rec(ITEMS) }
    repeat(20) { rec(QUANTITY) }
    val (f, v) = MODIFIERS.getValue("weapons")
    repeat(20) { rec(f) }; repeat(20) { rec(v) }
    val info = SaveFile.detect(data)!!
    val e = Editor(data, info)
    val cat: (String) -> String = { if (it.startsWith("Weapon_")) "weapons" else "materials" }
    e.addItem("Weapon_A", 1000); e.addItem("Apple", 3); e.addItem("Weapon_B", 2000)
    e.setU32(f, 7, 1); e.setU32(v, 9, 1)
    val start = e.snapshot()
    val set = e.captureSet("weapons", cat)
    assertTrue(set == listOf(SetEntry("Weapon_A", 1000), SetEntry("Weapon_B", 2000, 7, 9)))
    assertTrue(changes(start, e, info, false, { it }, { null }).isEmpty())
    val n = e.applySet("weapons", listOf(SetEntry("Weapon_C", 1, 2, 3), SetEntry("Weapon_D", 4), SetEntry("Weapon_E", 5, 6, 8)), cat)
    assertTrue(n == 3)
    assertTrue(e.items() == listOf("Weapon_C", "Apple", "Weapon_D", "Weapon_E"))
    assertTrue(e.u32(f, 0) == 2L && e.u32(v, 0) == 3L && e.u32(f, 1) == 0L && e.u32(f, 2) == 6L && e.u32(v, 2) == 8L)
    e.setU32(RUPEES, 50)
    assertTrue(e.applySet("materials", listOf(SetEntry("Apple", 99), SetEntry("Pear", 2)), cat) == 2)
    assertTrue(changes(start, e, info, false, { it }, { null }).isNotEmpty())
}
}
