package pt.guimagua.cliente.domain.model

/** Conta da app (`users/{uid}`). Só entram contas `client` ativas. */
data class ClientUser(
    val id: String,
    val email: String,
    val name: String,
    val phone: String,
    val role: UserRole?,
    val isActive: Boolean,
)
