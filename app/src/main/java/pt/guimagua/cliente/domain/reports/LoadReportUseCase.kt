package pt.guimagua.cliente.domain.reports

import pt.guimagua.cliente.domain.repository.ReportRepository
import javax.inject.Inject

/**
 * Monta o relatório de uma intervenção: leituras, preços (do orçamento aceite ou da visita) e fotografias.
 * Se as leituras ou o orçamento falharem, o relatório não abre (para não mostrar valores errados); uma
 * fotografia que não descarrega fica só contada como em falta.
 */
class LoadReportUseCase @Inject constructor(
    private val reportRepository: ReportRepository,
) {
    suspend operator fun invoke(visit: CompletedVisit): Result<VisitReport> {
        val readings = reportRepository.readings(visit.poolId, visit.id).getOrElse { return Result.failure(it) }
        val quote = visit.ticketId?.let { ticketId ->
            reportRepository.ticketQuote(ticketId).getOrElse { return Result.failure(it) }
        }
        val photos = ReportRules.photoPaths(visit).map { (path, kind) ->
            reportRepository.photo(path).getOrNull()?.let { ReportPhoto(path, kind, it) }
        }
        return Result.success(
            VisitReport(
                visit = visit,
                readings = readings.sortedBy { it.timestamp },
                prices = ReportRules.prices(visit, quote),
                photos = photos.filterNotNull(),
                missingPhotos = photos.count { it == null },
            ),
        )
    }
}
