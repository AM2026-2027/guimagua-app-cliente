package pt.guimagua.cliente.domain.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.TelemetrySource
import java.time.Instant

class WaterQualityRulesTest {

    private val now = Instant.parse("2026-12-11T10:00:00Z")
    private val thresholds = AlertThresholds.DEFAULT

    private fun telemetry(
        ph: Double? = 7.4,
        chlorine: Double? = 1.8,
        temperature: Double? = 27.0,
        minutesAgo: Long? = 5,
    ) = PoolTelemetry(
        poolId = "p1",
        phLevel = ph,
        chlorinePpm = chlorine,
        temperatureC = temperature,
        salinityGl = null,
        source = TelemetrySource.SIMULATOR,
        updatedAt = minutesAgo?.let { now.minusSeconds(it * 60) },
    )

    @Test
    fun goodWhenEverythingIsInsideThresholds() {
        val result = WaterQualityRules.evaluate(telemetry(), thresholds, now)
        assertEquals(WaterQuality.GOOD, result.quality)
        assertEquals(ParameterStatus.IDEAL, result.ph)
        assertEquals(5L, result.minutesSinceUpdate)
        assertFalse(result.needsAttention)
    }

    @Test
    fun outOfRangeWhenPhOrChlorineFail() {
        assertEquals(WaterQuality.OUT_OF_RANGE, WaterQualityRules.evaluate(telemetry(ph = 7.9), thresholds, now).quality)
        val lowChlorine = WaterQualityRules.evaluate(telemetry(chlorine = 0.6), thresholds, now)
        assertEquals(WaterQuality.OUT_OF_RANGE, lowChlorine.quality)
        assertEquals(ParameterStatus.LOW, lowChlorine.chlorine)
        assertTrue(lowChlorine.needsAttention)
    }

    @Test
    fun warningWhenOnlyTemperatureFails() {
        val result = WaterQualityRules.evaluate(telemetry(temperature = 33.0), thresholds, now)
        assertEquals(WaterQuality.WARNING, result.quality)
        assertEquals(ParameterStatus.HIGH, result.temperature)
    }

    @Test
    fun limitsAreInclusive() {
        val result = WaterQualityRules.evaluate(telemetry(ph = 7.6, chlorine = 1.0), thresholds, now)
        assertEquals(WaterQuality.GOOD, result.quality)
    }

    @Test
    fun staleAfterThirtyMinutesEvenWithBadValues() {
        assertEquals(WaterQuality.GOOD, WaterQualityRules.evaluate(telemetry(minutesAgo = 30), thresholds, now).quality)
        assertEquals(WaterQuality.STALE, WaterQualityRules.evaluate(telemetry(minutesAgo = 31), thresholds, now).quality)
        assertEquals(WaterQuality.STALE, WaterQualityRules.evaluate(telemetry(ph = 9.0, minutesAgo = 90), thresholds, now).quality)
    }

    @Test
    fun staleWithoutUpdateTime() {
        val result = WaterQualityRules.evaluate(telemetry(minutesAgo = null), thresholds, now)
        assertEquals(WaterQuality.STALE, result.quality)
        assertNull(result.minutesSinceUpdate)
    }

    @Test
    fun noDataWithoutTelemetryOrMainValues() {
        assertEquals(WaterQuality.NO_DATA, WaterQualityRules.evaluate(null, thresholds, now).quality)
        assertEquals(
            WaterQuality.NO_DATA,
            WaterQualityRules.evaluate(telemetry(ph = null, chlorine = null), thresholds, now).quality,
        )
    }

    @Test
    fun futureUpdateTimeCountsAsZeroMinutes() {
        assertEquals(0L, WaterQualityRules.minutesSince(now.plusSeconds(120), now))
    }
}
