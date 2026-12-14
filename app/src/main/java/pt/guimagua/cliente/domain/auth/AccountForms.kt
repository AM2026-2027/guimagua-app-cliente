package pt.guimagua.cliente.domain.auth

import pt.guimagua.cliente.domain.model.Client

/** Dados do formulário "Criar conta". */
data class RegistrationForm(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmation: String = "",
)

data class RegistrationErrors(
    val name: FieldError? = null,
    val email: FieldError? = null,
    val phone: FieldError? = null,
    val password: FieldError? = null,
    val confirmation: FieldError? = null,
) {
    val isValid: Boolean
        get() = listOf(name, email, phone, password, confirmation).all { it == null }
}

fun RegistrationForm.validate(): RegistrationErrors = RegistrationErrors(
    name = ClientRules.validateName(name),
    email = ClientRules.validateEmail(email),
    phone = ClientRules.validatePhone(phone),
    password = ClientRules.validateNewPassword(password),
    confirmation = ClientRules.validateConfirmation(password, confirmation),
)

/** Conta nova já normalizada, pronta a gravar. */
data class NewAccount(val name: String, val email: String, val phone: String, val password: String)

fun RegistrationForm.toNewAccount(): NewAccount = NewAccount(
    name = name.trim(),
    email = ClientRules.normalizeEmail(email),
    phone = ClientRules.compact(phone),
    password = password,
)

/** Dados do formulário "Os seus dados" (clientes sem ficha no backoffice). */
data class ProfileForm(
    val address: String = "",
    val postalCode: String = "",
    val city: String = "",
    val nif: String = "",
)

data class ProfileErrors(
    val address: FieldError? = null,
    val postalCode: FieldError? = null,
    val nif: FieldError? = null,
) {
    val isValid: Boolean
        get() = address == null && postalCode == null && nif == null
}

fun ProfileForm.validate(): ProfileErrors = ProfileErrors(
    address = ClientRules.validateAddress(address),
    postalCode = ClientRules.validatePostalCode(postalCode),
    nif = ClientRules.validateNif(nif),
)

/** Ficha nova do cliente: nome, email e telefone vêm da conta; o resto do formulário. */
data class NewClient(
    val userId: String,
    val name: String,
    val nameLower: String,
    val email: String,
    val phone: String,
    val address: String,
    val postalCode: String?,
    val city: String?,
    val nif: String?,
)

fun ProfileForm.toNewClient(userId: String, name: String, email: String, phone: String): NewClient = NewClient(
    userId = userId,
    name = name.trim(),
    nameLower = ClientRules.nameLower(name),
    email = ClientRules.normalizeEmail(email),
    phone = ClientRules.compact(phone),
    address = address.trim(),
    postalCode = postalCode.trim().ifEmpty { null },
    city = city.trim().ifEmpty { null },
    nif = ClientRules.compact(nif).ifEmpty { null },
)

/** Dados pessoais e de faturação editados no Perfil (as mesmas regras do registo e do backoffice). */
data class BillingForm(
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val postalCode: String = "",
    val city: String = "",
    val nif: String = "",
)

data class BillingErrors(
    val name: FieldError? = null,
    val phone: FieldError? = null,
    val address: FieldError? = null,
    val postalCode: FieldError? = null,
    val nif: FieldError? = null,
) {
    val isValid: Boolean
        get() = name == null && phone == null && address == null && postalCode == null && nif == null
}

fun BillingForm.validate(): BillingErrors = BillingErrors(
    name = ClientRules.validateName(name),
    phone = ClientRules.validatePhone(phone),
    address = ClientRules.validateAddress(address),
    postalCode = ClientRules.validatePostalCode(postalCode),
    nif = ClientRules.validateNif(nif),
)

fun Client.toBillingForm(): BillingForm = BillingForm(
    name = name,
    phone = phone,
    address = address,
    postalCode = postalCode.orEmpty(),
    city = city.orEmpty(),
    nif = nif.orEmpty(),
)

/** Campos que o cliente pode alterar na sua ficha; `name_lower` acompanha o nome para a pesquisa do backoffice. */
data class ProfileUpdate(
    val name: String,
    val nameLower: String,
    val phone: String,
    val address: String,
    val postalCode: String?,
    val city: String?,
    val nif: String?,
)

fun BillingForm.toProfileUpdate(): ProfileUpdate = ProfileUpdate(
    name = name.trim(),
    nameLower = ClientRules.nameLower(name),
    phone = ClientRules.compact(phone),
    address = address.trim(),
    postalCode = postalCode.trim().ifEmpty { null },
    city = city.trim().ifEmpty { null },
    nif = ClientRules.compact(nif).ifEmpty { null },
)
