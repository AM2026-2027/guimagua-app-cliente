package pt.guimagua.cliente.domain.telemetry

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.AuthError
import pt.guimagua.cliente.domain.auth.FakeAuthRepository
import pt.guimagua.cliente.domain.auth.FakeClientRepository
import pt.guimagua.cliente.domain.auth.client
import pt.guimagua.cliente.domain.auth.failure
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.SettingsRepository
import pt.guimagua.cliente.domain.repository.VisitRepository
import java.time.Instant

class LoadPoolsUseCaseTest {

    private val pool = Pool("p1", "c-1", "Piscina Exterior", "Rua das Flores, 10", isActive = true)

    private class FakePools(val result: Result<List<Pool>>) : PoolRepository {
        var askedFor: String? = null
        override suspend fun activePools(clientId: String): Result<List<Pool>> {
            askedFor = clientId
            return result
        }
    }

    private class FakeSettings(val result: Result<AlertThresholds>) : SettingsRepository {
        override suspend fun alertThresholds() = result
    }

    private class FakeVisits(val result: Result<List<Visit>>) : VisitRepository {
        override suspend fun upcomingVisits(clientId: String, from: Instant) = result
    }

    private fun load(
        auth: FakeAuthRepository = FakeAuthRepository(),
        clients: FakeClientRepository = FakeClientRepository(byUserId = Result.success(client())),
        pools: FakePools = FakePools(Result.success(listOf(pool))),
        settings: Result<AlertThresholds> = Result.success(AlertThresholds.DEFAULT),
        visits: Result<List<Visit>> = Result.success(emptyList()),
    ) = runBlocking { LoadPoolsUseCase(auth, clients, pools, FakeSettings(settings), FakeVisits(visits))() }

    @Test
    fun `loads the pools of the linked client record`() {
        val pools = FakePools(Result.success(listOf(pool)))
        val result = load(pools = pools)
        assertTrue(result is LoadPoolsResult.Loaded)
        assertEquals("c-1", pools.askedFor)
        assertEquals(listOf(pool), (result as LoadPoolsResult.Loaded).overview.pools)
    }

    @Test
    fun `thresholds and visits failures do not block the screen`() {
        val result = load(settings = failure(AuthError.PERMISSION_DENIED), visits = failure(AuthError.UNKNOWN))
        val overview = (result as LoadPoolsResult.Loaded).overview
        assertEquals(AlertThresholds.DEFAULT, overview.thresholds)
        assertNull(overview.visits)
    }

    @Test
    fun `pool read errors are reported`() {
        val result = load(pools = FakePools(failure(AuthError.PERMISSION_DENIED)))
        assertEquals(LoadPoolsResult.Failed(AccessFailure.PERMISSION_DENIED), result)
    }

    @Test
    fun `without session or record the client goes back to the login`() {
        assertEquals(LoadPoolsResult.SignedOut, load(auth = FakeAuthRepository(signedIn = false)))
        assertEquals(LoadPoolsResult.SignedOut, load(clients = FakeClientRepository()))
    }
}
