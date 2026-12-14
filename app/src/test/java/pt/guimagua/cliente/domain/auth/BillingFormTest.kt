package pt.guimagua.cliente.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingFormTest {

    private val valid = BillingForm(
        name = "  Maria Silva ",
        phone = "912 345 678",
        address = " Rua das Flores, 10 ",
        postalCode = "4800-000",
        city = " ",
        nif = "",
    )

    @Test
    fun `uses the same rules as registration and the backoffice`() {
        assertTrue(valid.validate().isValid)
        val errors = BillingForm(name = "Al", phone = "123", address = " ", postalCode = "4800", nif = "123").validate()
        assertFalse(errors.isValid)
        assertEquals(FieldError.NAME_LENGTH, errors.name)
        assertEquals(FieldError.PHONE_INVALID, errors.phone)
        assertEquals(FieldError.REQUIRED, errors.address)
        assertEquals(FieldError.POSTAL_CODE_INVALID, errors.postalCode)
        assertEquals(FieldError.NIF_INVALID, errors.nif)
    }

    @Test
    fun `update trims, compacts and keeps name_lower in sync for the backoffice search`() {
        val update = valid.copy(name = " Mário Simões ").toProfileUpdate()
        assertEquals("Mário Simões", update.name)
        assertEquals("mario simoes", update.nameLower)
        assertEquals("912345678", update.phone)
        assertEquals("Rua das Flores, 10", update.address)
        assertEquals("4800-000", update.postalCode)
        assertNull(update.city)
        assertNull(update.nif)
    }

    @Test
    fun `form starts from the client record`() {
        val form = client().copy(phone = "912345678", address = "Rua A", city = "Braga").toBillingForm()
        assertEquals("Maria Silva", form.name)
        assertEquals("Braga", form.city)
        assertEquals("", form.postalCode)
    }

    @Test
    fun `initials skip abbreviated titles`() {
        assertEquals("MA", ClientRules.initials("Dr. Manuel Antunes"))
        assertEquals("MS", ClientRules.initials("Maria da Silva"))
        assertEquals("M", ClientRules.initials("Maria"))
        assertEquals("", ClientRules.initials("  "))
    }
}
