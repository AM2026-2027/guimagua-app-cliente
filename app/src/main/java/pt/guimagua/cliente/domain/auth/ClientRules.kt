package pt.guimagua.cliente.domain.auth

import java.text.Normalizer

/** Erros dos campos dos formulários da conta. */
enum class FieldError {
    REQUIRED,
    NAME_LENGTH,
    EMAIL_INVALID,
    PHONE_INVALID,
    POSTAL_CODE_INVALID,
    NIF_INVALID,
    PASSWORD_TOO_SHORT,
    PASSWORD_MISSING_LETTER,
    PASSWORD_MISSING_DIGIT,
    PASSWORD_MISMATCH,
}

/**
 * Regras dos dados do cliente, iguais às do backoffice (dicionário de dados, secção 1. Clientes,
 * `clientValidation.js`), para a ficha criada na app ser aceite pelos mesmos critérios.
 */
object ClientRules {
    const val NAME_MIN = 3
    const val NAME_MAX = 100
    const val PASSWORD_MIN = 8

    private val EMAIL_REGEX = Regex("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")
    // +351 opcional, seguido de 9 dígitos de telemóvel (91/92/93/96) ou fixo (2x). Valida-se sem espaços.
    private val PHONE_REGEX = Regex("^(?:\\+351)?(?:9[1236]\\d{7}|2\\d{8})$")
    private val NIF_REGEX = Regex("^\\d{9}$")
    private val POSTAL_CODE_REGEX = Regex("^\\d{4}-\\d{3}$")
    private val WHITESPACE = Regex("\\s+")
    private val COMBINING_MARKS = Regex("\\p{Mn}+")

    /** O backoffice guarda o email em minúsculas; a conta usa o mesmo formato para a ligação à ficha. */
    /**
     * Iniciais para o avatar: primeira letra do primeiro e do último nome, ignorando títulos abreviados
     * ("Dr. Manuel Antunes" dá "MA"). Vem do PR #9 da App Cliente.
     */
    fun initials(name: String): String {
        val words = name.trim()
            .split(WHITESPACE)
            .filter { it.isNotEmpty() && !it.endsWith(".") && it.first().isLetter() }
        return when (words.size) {
            0 -> ""
            1 -> words.first().take(1).uppercase()
            else -> (words.first().take(1) + words.last().take(1)).uppercase()
        }
    }

    fun normalizeEmail(value: String): String = value.trim().lowercase()

    /** Remove espaços (telefone, NIF). */
    fun compact(value: String): String = value.replace(WHITESPACE, "")

    /** Formato de `clients.name_lower`: minúsculas e sem acentos ("João" → "joao"). */
    fun nameLower(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD).replace(COMBINING_MARKS, "").lowercase().trim()

    fun validateName(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        value.trim().length !in NAME_MIN..NAME_MAX -> FieldError.NAME_LENGTH
        else -> null
    }

    fun validateEmail(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        !EMAIL_REGEX.matches(value.trim()) -> FieldError.EMAIL_INVALID
        else -> null
    }

    fun validatePhone(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        !PHONE_REGEX.matches(compact(value)) -> FieldError.PHONE_INVALID
        else -> null
    }

    fun validateAddress(value: String): FieldError? = if (value.isBlank()) FieldError.REQUIRED else null

    /** Opcional; quando preenchido, no formato 0000-000. */
    fun validatePostalCode(value: String): FieldError? =
        if (value.isNotBlank() && !POSTAL_CODE_REGEX.matches(value.trim())) FieldError.POSTAL_CODE_INVALID else null

    /** Opcional; quando preenchido, exatamente 9 dígitos. */
    fun validateNif(value: String): FieldError? =
        if (value.isNotBlank() && !NIF_REGEX.matches(compact(value))) FieldError.NIF_INVALID else null

    /** As mesmas regras da App Guimágua (D-16). O Firebase só exige 6 caracteres. */
    fun validateNewPassword(password: String): FieldError? = when {
        password.length < PASSWORD_MIN -> FieldError.PASSWORD_TOO_SHORT
        password.none { it.isLetter() } -> FieldError.PASSWORD_MISSING_LETTER
        password.none { it.isDigit() } -> FieldError.PASSWORD_MISSING_DIGIT
        else -> null
    }

    fun validateConfirmation(password: String, confirmation: String): FieldError? =
        if (password != confirmation) FieldError.PASSWORD_MISMATCH else null
}
