package pt.guimagua.cliente.ui.auth

import androidx.annotation.StringRes
import pt.guimagua.cliente.R
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.FieldError

/** Mensagens PT-PT dos erros do domínio. */
@StringRes
fun AccessFailure.messageRes(): Int = when (this) {
    AccessFailure.INVALID_CREDENTIALS -> R.string.failure_invalid_credentials
    AccessFailure.EMAIL_IN_USE -> R.string.failure_email_in_use
    AccessFailure.INVALID_EMAIL -> R.string.failure_invalid_email
    AccessFailure.ACCOUNT_DISABLED -> R.string.failure_account_disabled
    AccessFailure.NETWORK -> R.string.failure_network
    AccessFailure.TOO_MANY_ATTEMPTS -> R.string.failure_too_many_attempts
    AccessFailure.WEAK_PASSWORD -> R.string.failure_weak_password
    AccessFailure.PERMISSION_DENIED -> R.string.failure_permission_denied
    AccessFailure.PROFILE_NOT_FOUND -> R.string.failure_profile_not_found
    AccessFailure.NOT_A_CLIENT -> R.string.failure_not_a_client
    AccessFailure.INACTIVE -> R.string.failure_inactive
    AccessFailure.EMAIL_LINKED_ELSEWHERE -> R.string.failure_email_linked_elsewhere
    AccessFailure.UNKNOWN -> R.string.failure_unknown
}

@StringRes
fun FieldError.messageRes(): Int = when (this) {
    FieldError.REQUIRED -> R.string.error_required
    FieldError.NAME_LENGTH -> R.string.error_name_length
    FieldError.EMAIL_INVALID -> R.string.error_email_invalid
    FieldError.PHONE_INVALID -> R.string.error_phone_invalid
    FieldError.POSTAL_CODE_INVALID -> R.string.error_postal_code_invalid
    FieldError.NIF_INVALID -> R.string.error_nif_invalid
    FieldError.PASSWORD_TOO_SHORT -> R.string.error_password_too_short
    FieldError.PASSWORD_MISSING_LETTER -> R.string.error_password_missing_letter
    FieldError.PASSWORD_MISSING_DIGIT -> R.string.error_password_missing_digit
    FieldError.PASSWORD_MISMATCH -> R.string.error_password_mismatch
}
