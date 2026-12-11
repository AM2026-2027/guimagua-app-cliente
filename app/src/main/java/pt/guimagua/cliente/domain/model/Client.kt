package pt.guimagua.cliente.domain.model

/** Cliente proprietário das piscinas (`clients`). Ligado à conta da app por `user_id`. */
data class Client(
    val id: String,
    val userId: String?,
    val name: String,
    val email: String,
    val phone: String,
    /** Morada de faturação. */
    val address: String,
    val nif: String?,
    val isActive: Boolean,
)
