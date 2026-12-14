package pt.guimagua.cliente.domain.model

/** Piscina do cliente (`pools/{id}`). Um cliente pode ter várias (RF-WEB01). */
data class Pool(
    val id: String,
    val clientId: String,
    val name: String?,
    val address: String,
    val isActive: Boolean,
) {
    /** Rótulo do seletor: o nome dado no backoffice ou, sem nome, a morada. */
    val label: String
        get() = name?.takeIf { it.isNotBlank() } ?: address
}
