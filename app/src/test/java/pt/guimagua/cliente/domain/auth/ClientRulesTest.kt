package pt.guimagua.cliente.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientRulesTest {

    @Test
    fun `name must have between 3 and 100 characters`() {
        assertEquals(FieldError.REQUIRED, ClientRules.validateName("  "))
        assertEquals(FieldError.NAME_LENGTH, ClientRules.validateName("Al"))
        assertEquals(FieldError.NAME_LENGTH, ClientRules.validateName("a".repeat(101)))
        assertNull(ClientRules.validateName(" Ana "))
    }

    @Test
    fun `email follows the backoffice rule`() {
        assertEquals(FieldError.REQUIRED, ClientRules.validateEmail(""))
        assertEquals(FieldError.EMAIL_INVALID, ClientRules.validateEmail("maria@exemplo"))
        assertNull(ClientRules.validateEmail(" empresa@gmail.com "))
        assertEquals("empresa@gmail.com", ClientRules.normalizeEmail("  Empresa@Gmail.COM "))
    }

    @Test
    fun `phone accepts mobile and landline with optional country code and spaces`() {
        assertNull(ClientRules.validatePhone("912 345 678"))
        assertNull(ClientRules.validatePhone("+351 253 123 456"))
        assertEquals(FieldError.PHONE_INVALID, ClientRules.validatePhone("942345678"))
        assertEquals(FieldError.PHONE_INVALID, ClientRules.validatePhone("91234567"))
        assertEquals(FieldError.REQUIRED, ClientRules.validatePhone(""))
    }

    @Test
    fun `optional fields are only checked when filled`() {
        assertNull(ClientRules.validatePostalCode(""))
        assertNull(ClientRules.validatePostalCode("4800-123"))
        assertEquals(FieldError.POSTAL_CODE_INVALID, ClientRules.validatePostalCode("4800123"))
        assertNull(ClientRules.validateNif(""))
        assertNull(ClientRules.validateNif("123 456 789"))
        assertEquals(FieldError.NIF_INVALID, ClientRules.validateNif("12345678"))
    }

    @Test
    fun `password needs 8 characters with a letter and a digit`() {
        assertEquals(FieldError.PASSWORD_TOO_SHORT, ClientRules.validateNewPassword("abc1"))
        assertEquals(FieldError.PASSWORD_MISSING_LETTER, ClientRules.validateNewPassword("12345678"))
        assertEquals(FieldError.PASSWORD_MISSING_DIGIT, ClientRules.validateNewPassword("abcdefgh"))
        assertNull(ClientRules.validateNewPassword("piscina2026"))
        assertEquals(FieldError.PASSWORD_MISMATCH, ClientRules.validateConfirmation("piscina2026", "piscina2027"))
    }

    @Test
    fun `name_lower drops accents and case like the backoffice`() {
        assertEquals("joao conceicao", ClientRules.nameLower(" João Conceição "))
    }

    @Test
    fun `registration form is validated and normalized`() {
        val invalid = RegistrationForm(name = "Al", email = "x", phone = "1", password = "abc", confirmation = "abd")
        val errors = invalid.validate()
        assertFalse(errors.isValid)
        assertEquals(FieldError.NAME_LENGTH, errors.name)
        assertEquals(FieldError.EMAIL_INVALID, errors.email)
        assertEquals(FieldError.PHONE_INVALID, errors.phone)
        assertEquals(FieldError.PASSWORD_TOO_SHORT, errors.password)
        assertEquals(FieldError.PASSWORD_MISMATCH, errors.confirmation)

        val valid = RegistrationForm(" Maria Silva ", "Empresa@Gmail.com", "912 345 678", "piscina2026", "piscina2026")
        assertTrue(valid.validate().isValid)
        assertEquals(NewAccount("Maria Silva", "empresa@gmail.com", "912345678", "piscina2026"), valid.toNewAccount())
    }

    @Test
    fun `profile form becomes a new client with empty optionals as null`() {
        assertEquals(FieldError.REQUIRED, ProfileForm().validate().address)
        val client = ProfileForm(address = " Rua das Flores, 10 ", nif = "").toNewClient(
            userId = "uid-1",
            name = "Maria Conceição",
            email = "Empresa@gmail.com",
            phone = "912 345 678",
        )
        assertEquals("Rua das Flores, 10", client.address)
        assertEquals("maria conceicao", client.nameLower)
        assertEquals("empresa@gmail.com", client.email)
        assertEquals("912345678", client.phone)
        assertNull(client.postalCode)
        assertNull(client.city)
        assertNull(client.nif)
    }
}
