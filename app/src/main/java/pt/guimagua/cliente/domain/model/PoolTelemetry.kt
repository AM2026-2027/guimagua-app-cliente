package pt.guimagua.cliente.domain.model

import java.time.Instant

/**
 * Valores da água em tempo real (`pool_telemetry/{poolId}`, D-22).
 * Só de leitura na app: é escrito pelo simulador e, mais tarde, pelos sensores.
 */
data class PoolTelemetry(
    val poolId: String,
    val phLevel: Double?,
    val chlorinePpm: Double?,
    val temperatureC: Double?,
    /** Só existe nas piscinas de sal. */
    val salinityGl: Double?,
    val source: TelemetrySource,
    /** Hora do último envio. Um valor antigo indica que o simulador (ou o sensor) parou. */
    val updatedAt: Instant?,
)

/** Origem da telemetria (`pool_telemetry.source`). */
enum class TelemetrySource(val firestoreValue: String) {
    SIMULATOR("simulator"),
    SENSOR("sensor"),
    UNKNOWN("");

    companion object {
        /** Valores desconhecidos não rebentam a app. */
        fun fromFirestore(value: String?): TelemetrySource =
            entries.firstOrNull { it != UNKNOWN && it.firestoreValue == value } ?: UNKNOWN
    }
}
