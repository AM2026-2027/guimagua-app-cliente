package pt.guimagua.cliente.data.firestore

/** Nomes das coleções do Firestore (docs/modelo-dados.md do backoffice). */
object FirestoreCollections {
    const val USERS = "users"
    const val CLIENTS = "clients"
    const val POOLS = "pools"
    const val POOL_TELEMETRY = "pool_telemetry"
    const val APPOINTMENTS = "appointments"
    const val TICKETS = "tickets"
    const val POOL_READINGS = "pool_readings"
    const val SETTINGS = "settings"

    /** Documento único dentro de `settings` (D-11). */
    const val ALERT_THRESHOLDS_DOC = "alert_thresholds"

    /** Contadores sequenciais partilhados com o backoffice (`last_client_number`). */
    const val COUNTERS_DOC = "counters"
}
