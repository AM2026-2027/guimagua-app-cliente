package pt.guimagua.cliente.domain.client

/** Campos do formulário de edição dos dados pessoais e de faturação do cliente. */
enum class ClientFormField { NAME, PHONE, ADDRESS, NIF }

/** Tipos de erro de validação, traduzidos para PT-PT na camada UI. */
enum class ClientValidationError {
    NAME_LENGTH,
    PHONE_INVALID,
    ADDRESS_REQUIRED,
    NIF_INVALID,
}

/** Regras puras de validação dos dados do cliente (`docs/modelo-dados.md` e dicionário de dados). */
object ClientValidation {

    private const val MIN_NAME_LENGTH = 3
    private const val MAX_NAME_LENGTH = 100
    private val PHONE_REGEX = Regex("^(\\+351)?\\d{9}$")
    private val NIF_REGEX = Regex("^\\d{9}$")

    fun validate(
        name: String,
        phone: String,
        address: String,
        nif: String,
    ): Map<ClientFormField, ClientValidationError> {
        val errors = mutableMapOf<ClientFormField, ClientValidationError>()

        val cleanName = name.trim()
        if (cleanName.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            errors[ClientFormField.NAME] = ClientValidationError.NAME_LENGTH
        }

        // Remove espaços para aceitar formatos como "+351 912 345 678" ou "912 345 678".
        val compactPhone = phone.replace(" ", "").trim()
        if (!PHONE_REGEX.matches(compactPhone)) {
            errors[ClientFormField.PHONE] = ClientValidationError.PHONE_INVALID
        }

        if (address.trim().isEmpty()) {
            errors[ClientFormField.ADDRESS] = ClientValidationError.ADDRESS_REQUIRED
        }

        val cleanNif = nif.trim()
        if (cleanNif.isNotEmpty() && !NIF_REGEX.matches(cleanNif)) {
            errors[ClientFormField.NIF] = ClientValidationError.NIF_INVALID
        }

        return errors
    }
}
