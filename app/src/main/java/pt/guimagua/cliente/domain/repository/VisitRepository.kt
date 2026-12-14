package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.Visit
import java.time.Instant

/** Visitas do cliente a partir de uma data, ordenadas por data. */
interface VisitRepository {
    suspend fun upcomingVisits(clientId: String, from: Instant): Result<List<Visit>>
}
