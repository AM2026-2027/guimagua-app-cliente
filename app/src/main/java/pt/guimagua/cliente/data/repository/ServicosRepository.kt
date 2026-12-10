package pt.guimagua.cliente.data.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.cliente.data.model.Appointment
import pt.guimagua.cliente.data.model.HistoryPage
import pt.guimagua.cliente.data.model.Pool
import pt.guimagua.cliente.data.model.Service

interface ServicosRepository {
    fun streamActiveAppointment(poolId: String): Flow<Appointment?>
    suspend fun loadHistoryPage(poolId: String, pageSize: Int, cursor: Long?): HistoryPage
    suspend fun getService(serviceId: String): Service?
    suspend fun getPool(poolId: String): Pool?
}
