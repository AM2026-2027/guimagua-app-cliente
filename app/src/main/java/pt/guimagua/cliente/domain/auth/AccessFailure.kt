package pt.guimagua.cliente.domain.auth

/** Motivo por que a pessoa não entrou (ou saiu) da app. A UI mostra a mensagem PT-PT de cada um. */
enum class AccessFailure {
    INVALID_CREDENTIALS,
    /** Já existe uma conta com este email. */
    EMAIL_IN_USE,
    INVALID_EMAIL,
    /** Conta desativada no Firebase Auth. */
    ACCOUNT_DISABLED,
    NETWORK,
    TOO_MANY_ATTEMPTS,
    WEAK_PASSWORD,
    /** As regras do Firestore recusaram a leitura ou a escrita. */
    PERMISSION_DENIED,
    /** Não existe `users/{uid}` para a conta. */
    PROFILE_NOT_FOUND,
    /** Conta da equipa (admin, técnico ou comercial): usa o backoffice ou a App Guimágua. */
    NOT_A_CLIENT,
    /** Conta ou ficha de cliente desativada no backoffice. */
    INACTIVE,
    /** A ficha com este email já está ligada a outra conta. */
    EMAIL_LINKED_ELSEWHERE,
    UNKNOWN,
}

fun AuthError.toAccessFailure(): AccessFailure = when (this) {
    AuthError.INVALID_CREDENTIALS -> AccessFailure.INVALID_CREDENTIALS
    AuthError.EMAIL_IN_USE -> AccessFailure.EMAIL_IN_USE
    AuthError.INVALID_EMAIL -> AccessFailure.INVALID_EMAIL
    AuthError.ACCOUNT_DISABLED -> AccessFailure.ACCOUNT_DISABLED
    AuthError.NETWORK -> AccessFailure.NETWORK
    AuthError.TOO_MANY_ATTEMPTS -> AccessFailure.TOO_MANY_ATTEMPTS
    AuthError.WEAK_PASSWORD -> AccessFailure.WEAK_PASSWORD
    AuthError.PERMISSION_DENIED -> AccessFailure.PERMISSION_DENIED
    AuthError.UNKNOWN -> AccessFailure.UNKNOWN
}
