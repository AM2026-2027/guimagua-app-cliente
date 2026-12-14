package pt.guimagua.cliente.domain.model

/** Ficha do cliente (`clients/{id}`). `userId` é `null` quando foi criada no backoffice e ainda não tem conta. */
data class Client(
    val id: String,
    val userId: String?,
    val name: String,
    val email: String,
    val isActive: Boolean,
    // Dados pessoais e de faturação, mostrados e editados no Perfil.
    val phone: String = "",
    val address: String = "",
    val postalCode: String? = null,
    val city: String? = null,
    val nif: String? = null,
)
