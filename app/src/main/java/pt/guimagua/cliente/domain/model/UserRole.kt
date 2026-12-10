package pt.guimagua.cliente.domain.model

/**
 * Perfil da conta (`users/{uid}.role`, D-07, D-18). Só entram na App Cliente as contas `client`;
 * as restantes usam o backoffice ou a App Guimágua.
 */
enum class UserRole(val firestoreValue: String) {
    ADMIN("admin"),
    CLIENT("client"),
    TECHNICIAN("technician"),
    COMMERCIAL("commercial"),
    ;

    companion object {
        /** Valores desconhecidos não rebentam a app: devolvem `null`. */
        fun fromFirestore(value: String?): UserRole? = entries.firstOrNull { it.firestoreValue == value }
    }
}
