package pt.guimagua.cliente.data.firestore

/** Nomes das coleções do Firestore (docs/modelo-dados.md do backoffice). */
object FirestoreCollections {
    const val USERS = "users"
    const val CLIENTS = "clients"
    const val SETTINGS = "settings"

    /** Contadores sequenciais partilhados com o backoffice (`last_client_number`). */
    const val COUNTERS_DOC = "counters"
}
