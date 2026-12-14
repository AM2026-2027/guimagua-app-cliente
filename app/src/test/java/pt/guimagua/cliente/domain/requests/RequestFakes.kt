package pt.guimagua.cliente.domain.requests

import pt.guimagua.cliente.domain.repository.CameraFile
import pt.guimagua.cliente.domain.repository.PhotoStorage
import pt.guimagua.cliente.domain.repository.TicketRepository
import java.time.Instant

fun ticket(
    id: String = "t-1",
    type: RequestType? = RequestType.BREAKDOWN,
    status: TicketStatus? = TicketStatus.PENDING,
    quoteStatus: QuoteStatus? = QuoteStatus.AWAITING_DIAGNOSIS,
    rawQuoteStatus: String? = quoteStatus?.firestoreValue,
    priority: TicketPriority? = TicketPriority.NORMAL,
    description: String = "",
    anomalies: List<Anomaly> = emptyList(),
    createdAt: Instant? = Instant.parse("2026-12-01T10:00:00Z"),
    appointmentId: String? = null,
) = ClientTicket(
    id = id,
    poolId = "p-1",
    type = type,
    status = status,
    quoteStatus = quoteStatus,
    rawQuoteStatus = rawQuoteStatus,
    priority = priority,
    description = description,
    anomalies = anomalies,
    photoPaths = emptyList(),
    createdAt = createdAt,
    responseMessage = null,
    appointmentId = appointmentId,
)

fun anomaly(
    description: String = "Bomba faz barulho",
    equipment: Equipment? = Equipment.FILTRATION_PUMP,
    priority: TicketPriority = TicketPriority.NORMAL,
    role: ReporterRole = ReporterRole.TECHNICIAN,
) = Anomaly(
    equipment = equipment,
    description = description,
    priority = priority,
    reportedBy = "tech-1",
    reporterRole = role,
    appointmentId = "a-1",
    photoPaths = emptyList(),
    reportedAt = Instant.parse("2026-12-01T10:00:00Z"),
)

class FakeTicketRepository(
    var open: Result<List<ClientTicket>> = Result.success(emptyList()),
    var saveResult: Result<Unit> = Result.success(Unit),
) : TicketRepository {
    val saved = mutableListOf<TicketWrite>()
    var openLookups = 0
    private var nextId = 0

    override suspend fun openBreakdowns(clientId: String, poolId: String): Result<List<ClientTicket>> {
        openLookups++
        return open
    }

    override fun newTicketId(): String = "new-${++nextId}"

    override suspend fun save(write: TicketWrite): Result<Unit> {
        saved += write
        return saveResult
    }

    override suspend fun page(clientId: String, after: Instant?, limit: Int): Result<TicketPage> =
        Result.success(TicketPage(emptyList(), null))
}

class FakePhotoStorage(private val failing: Set<String> = emptySet()) : PhotoStorage {
    val uploaded = mutableListOf<Pair<String, String>>()
    val discarded = mutableListOf<String>()

    override fun newCameraFile(): Result<CameraFile> = Result.success(CameraFile("/cache/cam.jpg", "content://cam"))

    override suspend fun importPicked(contentUri: String): Result<String> = Result.success("/cache/picked.jpg")

    override suspend fun upload(localPath: String, storagePath: String): Result<Unit> {
        if (localPath in failing) return Result.failure(IllegalStateException("sem rede"))
        uploaded += localPath to storagePath
        return Result.success(Unit)
    }

    override fun discard(localPath: String) {
        discarded += localPath
    }
}
