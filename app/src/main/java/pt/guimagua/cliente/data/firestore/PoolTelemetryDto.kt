package pt.guimagua.cliente.data.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.model.TelemetrySource

/**
 * Documento de `pool_telemetry/{poolId}` (D-22). O campo `recent` (últimas 10 leituras) não é usado
 * pela app e é ignorado.
 */
@IgnoreExtraProperties
data class PoolTelemetryDto(
    @get:PropertyName("pool_id") @set:PropertyName("pool_id") var poolId: String = "",
    @get:PropertyName("client_id") @set:PropertyName("client_id") var clientId: String = "",
    @get:PropertyName("ph_level") @set:PropertyName("ph_level") var phLevel: Double? = null,
    @get:PropertyName("chlorine_ppm") @set:PropertyName("chlorine_ppm") var chlorinePpm: Double? = null,
    @get:PropertyName("temperature_c") @set:PropertyName("temperature_c") var temperatureC: Double? = null,
    @get:PropertyName("salinity_gl") @set:PropertyName("salinity_gl") var salinityGl: Double? = null,
    @get:PropertyName("source") @set:PropertyName("source") var source: String? = null,
    @get:PropertyName("updated_at") @set:PropertyName("updated_at") var updatedAt: Timestamp? = null,
) {
    fun toDomain(documentId: String) = PoolTelemetry(
        poolId = poolId.ifBlank { documentId },
        phLevel = phLevel,
        chlorinePpm = chlorinePpm,
        temperatureC = temperatureC,
        salinityGl = salinityGl,
        source = TelemetrySource.fromFirestore(source),
        updatedAt = updatedAt?.toInstant(),
    )
}
