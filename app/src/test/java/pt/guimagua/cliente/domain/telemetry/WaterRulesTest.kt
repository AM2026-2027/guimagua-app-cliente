package pt.guimagua.cliente.domain.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.model.WaterMetric
import pt.guimagua.cliente.domain.model.WaterSample
import java.time.Duration
import java.time.Instant

class WaterRulesTest {

    private val now = Instant.parse("2026-12-14T10:00:00Z")
    private val thresholds = AlertThresholds.DEFAULT

    private fun telemetry(
        ph: Double? = 7.4,
        chlorine: Double? = 1.5,
        temperature: Double? = 26.0,
        salinity: Double? = null,
        ageMinutes: Long? = 3,
        recent: List<WaterSample> = emptyList(),
    ) = PoolTelemetry(
        poolId = "p1",
        current = WaterSample(ph, chlorine, temperature, salinity),
        source = "simulator",
        updatedAt = ageMinutes?.let { now.minus(Duration.ofMinutes(it)) },
        recent = recent,
    )

    @Test
    fun `levels compare the value with the ideal range, limits included`() {
        val range = 7.2..7.6
        assertEquals(MetricLevel.GOOD, WaterRules.level(7.2, range))
        assertEquals(MetricLevel.GOOD, WaterRules.level(7.6, range))
        assertEquals(MetricLevel.LOW, WaterRules.level(7.1, range))
        assertEquals(MetricLevel.HIGH, WaterRules.level(7.7, range))
        assertEquals(MetricLevel.INFO, WaterRules.level(3.0, null))
        assertNull(WaterRules.level(null, range))
    }

    @Test
    fun `telemetry is stale after 30 minutes or without a date`() {
        assertFalse(WaterRules.isStale(now.minus(Duration.ofMinutes(30)), now))
        assertTrue(WaterRules.isStale(now.minus(Duration.ofMinutes(31)), now))
        assertTrue(WaterRules.isStale(null, now))
        // Relógio do telemóvel ligeiramente atrasado: a idade nunca é negativa.
        assertEquals(0L, WaterRules.ageMinutes(now.plusSeconds(90), now))
    }

    @Test
    fun `out of range values become alerts only with fresh data`() {
        val fresh = WaterRules.evaluate(telemetry(ph = 7.9, chlorine = 0.8), thresholds, now)
        assertEquals(listOf(WaterMetric.PH, WaterMetric.CHLORINE), fresh.alerts.map { it.metric })
        assertEquals(MetricLevel.HIGH, fresh.alerts[0].level)
        assertEquals(MetricLevel.LOW, fresh.alerts[1].level)

        val stale = WaterRules.evaluate(telemetry(ph = 7.9, ageMinutes = 45), thresholds, now)
        assertTrue(stale.isStale)
        assertTrue(stale.alerts.isEmpty())
        assertEquals(45L, stale.ageMinutes)
    }

    @Test
    fun `salinity is informative and only shown when the sensor sends it`() {
        val without = WaterRules.evaluate(telemetry(salinity = null), thresholds, now)
        assertEquals(listOf(WaterMetric.PH, WaterMetric.CHLORINE, WaterMetric.TEMPERATURE), without.metrics.map { it.metric })

        val with = WaterRules.evaluate(telemetry(salinity = 9.0), thresholds, now)
        val salinity = with.metrics.single { it.metric == WaterMetric.SALINITY }
        assertEquals(MetricLevel.INFO, salinity.level)
        assertNull(salinity.idealMin)
        assertTrue(with.alerts.isEmpty())
    }

    @Test
    fun `history runs from oldest to newest and skips missing values`() {
        val recent = listOf(
            WaterSample(7.5, null, 26.0, null),
            WaterSample(null, 1.2, 25.0, null),
            WaterSample(7.3, 1.1, 24.0, null),
        )
        val state = WaterRules.evaluate(telemetry(recent = recent), thresholds, now)
        assertEquals(listOf(7.3, 7.5), state.metrics.single { it.metric == WaterMetric.PH }.history)
        assertEquals(listOf(24.0, 25.0, 26.0), state.metrics.single { it.metric == WaterMetric.TEMPERATURE }.history)
    }

    @Test
    fun `next visit is the first scheduled one of the pool from now on`() {
        fun visit(id: String, pool: String, hoursFromNow: Long, status: String = Visit.STATUS_SCHEDULED) =
            Visit(id, pool, now.plus(Duration.ofHours(hoursFromNow)), status, techName = null)
        val visits = listOf(
            visit("past", "p1", -2),
            visit("other-pool", "p2", 1),
            visit("cancelled", "p1", 2, status = "cancelled"),
            visit("later", "p1", 48),
            visit("next", "p1", 24),
        )
        assertEquals("next", WaterRules.nextVisit(visits, "p1", now)?.id)
        assertNull(WaterRules.nextVisit(visits, "p3", now))
    }

    @Test
    fun `missing or invalid thresholds fall back to the backoffice defaults`() {
        val thresholds = AlertThresholds.from(7.0, null, Double.NaN, 2.5, null, null)
        assertEquals(7.0, thresholds.phMin, 0.0)
        assertEquals(AlertThresholds.DEFAULT.phMax, thresholds.phMax, 0.0)
        assertEquals(AlertThresholds.DEFAULT.chlorineMinPpm, thresholds.chlorineMinPpm, 0.0)
        assertEquals(2.5, thresholds.chlorineMaxPpm, 0.0)
        assertEquals(22.0, AlertThresholds.DEFAULT.temperatureMinC, 0.0)
    }
}
