package pt.guimagua.cliente.domain.telemetry

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.SettingsRepository
import pt.guimagua.cliente.domain.repository.VisitRepository
import java.time.Instant
import javax.inject.Inject

/** O que o ecrã "A minha piscina" precisa ao abrir (a telemetria chega depois, em tempo real). */
data class PoolsOverview(
    val clientName: String,
    val pools: List<Pool>,
    val thresholds: AlertThresholds,
    /** `null` quando a leitura das visitas falhou (ex.: falta o índice); o resto do ecrã funciona. */
    val visits: List<Visit>?,
)

sealed interface LoadPoolsResult {
    data class Loaded(val overview: PoolsOverview) : LoadPoolsResult
    data class Failed(val failure: AccessFailure) : LoadPoolsResult
    data object SignedOut : LoadPoolsResult
}

/**
 * Lê a ficha do cliente, as piscinas ativas, os limiares e as próximas visitas.
 * Os limiares e as visitas não impedem o ecrã de abrir: sem limiares usam-se os valores por omissão.
 */
class LoadPoolsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val clientRepository: ClientRepository,
    private val poolRepository: PoolRepository,
    private val settingsRepository: SettingsRepository,
    private val visitRepository: VisitRepository,
) {
    suspend operator fun invoke(now: Instant = Instant.now()): LoadPoolsResult {
        val uid = authRepository.currentUserId ?: return LoadPoolsResult.SignedOut
        val client = clientRepository.findByUserId(uid).getOrElse { return failed(it) }
            ?: return LoadPoolsResult.SignedOut
        val pools = poolRepository.activePools(client.id).getOrElse { return failed(it) }
        val thresholds = settingsRepository.alertThresholds().getOrDefault(AlertThresholds.DEFAULT)
        val visits = visitRepository.upcomingVisits(client.id, now).getOrNull()
        return LoadPoolsResult.Loaded(PoolsOverview(client.name, pools, thresholds, visits))
    }

    private fun failed(error: Throwable) = LoadPoolsResult.Failed(error.toAuthError().toAccessFailure())
}
