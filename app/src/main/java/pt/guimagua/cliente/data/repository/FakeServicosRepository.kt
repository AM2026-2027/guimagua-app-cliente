package pt.guimagua.cliente.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import pt.guimagua.cliente.data.model.Appointment
import pt.guimagua.cliente.data.model.AppointmentStatus
import pt.guimagua.cliente.data.model.HistoryPage
import pt.guimagua.cliente.data.model.Pool
import pt.guimagua.cliente.data.model.Service
import pt.guimagua.cliente.data.model.ServiceType
import java.util.Calendar
import java.util.TimeZone

class FakeServicosRepository : ServicosRepository {

    private val fixedTimestamp: Long by lazy {
        // Timestamp fixo para garantir estabilidade nos testes (ex: hoje às 10:30 em Europe/Lisbon)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Lisbon")).apply {
            set(2024, Calendar.MAY, 10, 10, 30, 0)
        }
        cal.timeInMillis
    }

    private val _activeAppointment = MutableStateFlow<Appointment?>(
        Appointment(
            id = "OS-2024-118",
            poolId = "pool-principal",
            techId = "tech-01",
            serviceId = "serv-01",
            date = fixedTimestamp,
            checkinTimestamp = fixedTimestamp - 1800_000,
            status = AppointmentStatus.IN_PROGRESS,
            checklistResults = mapOf(
                "Análise laboratorial fotométrica no local" to true,
                "Calibração da sonda redox e injeção de pH-" to false,
                "Retrolavagem e enxaguamento do filtro" to false,
                "Verificação do pré-filtro da bomba de circulação" to false
            ),
            notes = "Manutenção Preventiva Quinzena + Calibração de Sonda pH",
            anomalyReported = false,
            photoPaths = emptyList(),
            reportPdfPath = "appointments/OS-2024-118/report.pdf"
        )
    )

    private val services = mapOf(
        "serv-01" to Service(
            id = "serv-01",
            name = "Manutenção Quinzenal & Calibração de Sonda",
            type = ServiceType.MAINTENANCE,
            checklistTemplate = listOf(
                "Análise laboratorial fotométrica no local",
                "Calibração da sonda redox e injeção de pH-",
                "Retrolavagem e enxaguamento do filtro",
                "Verificação do pré-filtro da bomba de circulação"
            ),
            defaultDurationMin = 90
        )
    )

    private val pools = mapOf(
        "pool-principal" to Pool(
            id = "pool-principal",
            localAddress = "Quinta da Penha",
            treatmentType = "Eletrólise de Sal"
        )
    )

    override fun streamActiveAppointment(poolId: String): Flow<Appointment?> {
        return _activeAppointment.asStateFlow()
    }

    override suspend fun loadHistoryPage(poolId: String, pageSize: Int, cursor: Long?): HistoryPage {
        val allHistory = listOf(
            Appointment(
                id = "OS-2024-110",
                poolId = poolId,
                techId = "tech-01",
                serviceId = "serv-01",
                date = 1715334400000L, // 10 Mai 2024
                checkinTimestamp = 1715330400000L,
                status = AppointmentStatus.COMPLETED,
                checklistResults = emptyMap(),
                notes = "Manutenção Quinzenal",
                anomalyReported = false,
                photoPaths = emptyList(),
                reportPdfPath = "appointments/OS-2024-110/report.pdf"
            ),
            Appointment(
                id = "OS-2024-095",
                poolId = poolId,
                techId = "tech-02",
                serviceId = "serv-02",
                date = 1713955200000L, // 24 Abr 2024
                checkinTimestamp = 1713951600000L,
                status = AppointmentStatus.COMPLETED,
                checklistResults = emptyMap(),
                notes = "Tratamento de Choque e Areia Vidrada",
                anomalyReported = false,
                photoPaths = emptyList(),
                reportPdfPath = "appointments/OS-2024-095/report.pdf"
            ),
            Appointment(
                id = "OS-2024-080",
                poolId = poolId,
                techId = "tech-01",
                serviceId = "serv-03",
                date = 1710460800000L, // 15 Mar 2024
                checkinTimestamp = 1710457200000L,
                status = AppointmentStatus.COMPLETED,
                checklistResults = emptyMap(),
                notes = "Substituição Célula de Sal",
                anomalyReported = false,
                photoPaths = emptyList(),
                reportPdfPath = "appointments/OS-2024-080/report.pdf"
            )
        )
        return HistoryPage(items = allHistory, nextCursor = null)
    }

    override suspend fun getService(serviceId: String): Service? {
        return services[serviceId]
    }

    override suspend fun getPool(poolId: String): Pool? {
        return pools[poolId]
    }
}
