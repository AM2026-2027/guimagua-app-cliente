package pt.guimagua.cliente.data.firestore

import com.google.firebase.Timestamp
import pt.guimagua.cliente.domain.model.WaterSample

/** Um valor que não seja número (ou infinito) conta como em falta, para um documento estragado não fechar o ecrã. */
internal fun Any?.asFiniteDouble(): Double? = (this as? Number)?.toDouble()?.takeIf { it.isFinite() }

/** Lê um envio a partir de um mapa do Firestore (o documento ou uma entrada de `recent`). */
internal fun Map<*, *>.toWaterSample(): WaterSample = WaterSample(
    phLevel = this["ph_level"].asFiniteDouble(),
    chlorinePpm = this["chlorine_ppm"].asFiniteDouble(),
    temperatureC = this["temperature_c"].asFiniteDouble(),
    salinityGl = this["salinity_gl"].asFiniteDouble(),
)

/**
 * Lista `recent` (D-22): entradas que não sejam mapas ou sem nenhum valor são ignoradas, e nunca
 * entram mais de 10, mesmo que o documento traga mais.
 */
internal fun parseRecent(raw: Any?): List<WaterSample> =
    (raw as? List<*>).orEmpty()
        .mapNotNull { entry -> (entry as? Map<*, *>)?.toWaterSample() }
        .filter { sample -> listOf(sample.phLevel, sample.chlorinePpm, sample.temperatureC, sample.salinityGl).any { it != null } }
        .take(RECENT_LIMIT)

internal fun Any?.asInstantOrNull() = (this as? Timestamp)?.toInstant()

internal const val RECENT_LIMIT = 10
