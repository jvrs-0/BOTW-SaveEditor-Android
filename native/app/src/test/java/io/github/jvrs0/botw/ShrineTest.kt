package io.github.jvrs0.botw

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ShrineTest {
    @Test
    fun bulkUnlockSkipsDlcAndQuestShrines() {
        val count = File("src/main/assets/shrines.txt").readLines().filter { it.isNotBlank() }
            .map { it.split(';') }.count { bulkShrine(it[0], it[5] == "1") }
        assertEquals(74, count)
    }
}
