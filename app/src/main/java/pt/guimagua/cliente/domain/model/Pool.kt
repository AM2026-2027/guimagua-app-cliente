package pt.guimagua.cliente.domain.model

/** Piscina de um cliente (`pools`). Um cliente pode ter várias. */
data class Pool(
    val id: String,
    val clientId: String,
    /** Rótulo para o seletor de piscinas (ex.: "Piscina Exterior"); pode vir vazio. */
    val name: String,
    val localAddress: String,
    /** Ex.: cloro, sal. */
    val treatmentType: String,
    val isActive: Boolean,
)
