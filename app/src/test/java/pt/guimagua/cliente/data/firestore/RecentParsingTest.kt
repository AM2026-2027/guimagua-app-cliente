package pt.guimagua.cliente.data.firestore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentParsingTest {

    @Test
    fun `reads numbers of any type and ignores invalid values`() {
        val sample = mapOf("ph_level" to 7, "chlorine_ppm" to 1.5f, "temperature_c" to "26", "salinity_gl" to Double.NaN).toWaterSample()
        assertEquals(7.0, sample.phLevel!!, 0.0)
        assertEquals(1.5, sample.chlorinePpm!!, 0.0001)
        assertNull(sample.temperatureC)
        assertNull(sample.salinityGl)
    }

    @Test
    fun `recent keeps valid entries, at most 10`() {
        val entry = mapOf("ph_level" to 7.4)
        val raw = listOf("lixo", mapOf("at" to 1), entry) + List(12) { entry }
        val recent = parseRecent(raw)
        assertEquals(10, recent.size)
        assertTrue(recent.all { it.phLevel == 7.4 })
    }

    @Test
    fun `missing or wrong recent field gives an empty list`() {
        assertTrue(parseRecent(null).isEmpty())
        assertTrue(parseRecent("texto").isEmpty())
    }
}
