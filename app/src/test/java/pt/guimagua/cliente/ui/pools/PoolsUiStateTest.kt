package pt.guimagua.cliente.ui.pools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.Visit
import java.time.Duration
import java.time.Instant

class PoolsUiStateTest {

    private val now = Instant.parse("2026-12-14T10:00:00Z")
    private val pools = listOf(
        Pool("p1", "c1", null, "Rua das Flores, 10", isActive = true),
        Pool("p2", "c1", "Piscina Interior", "Rua das Flores, 10", isActive = true),
    )

    @Test
    fun `next visit follows the selected pool`() {
        val visits = listOf(
            Visit("v1", "p1", now.plus(Duration.ofDays(1)), Visit.STATUS_SCHEDULED, "Tiago R."),
            Visit("v2", "p2", now.plus(Duration.ofDays(2)), Visit.STATUS_SCHEDULED, null),
        )
        val state = PoolsUiState(pools = pools, selectedPoolId = "p2", visits = visits)
        assertEquals("v2", state.nextVisit(now)?.id)
        assertEquals("v1", state.copy(selectedPoolId = "p1").nextVisit(now)?.id)
        assertNull(state.copy(visits = null).nextVisit(now))
    }

    @Test
    fun `pool label falls back to the address`() {
        assertEquals("Rua das Flores, 10", PoolsUiState(pools = pools, selectedPoolId = "p1").selectedPool?.label)
        assertEquals("Piscina Interior", pools[1].label)
    }

    @Test
    fun `without telemetry there is no water state`() {
        assertNull(PoolsUiState(pools = pools, selectedPoolId = "p1").waterState(now))
    }
}
