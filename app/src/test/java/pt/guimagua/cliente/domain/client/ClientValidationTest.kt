package pt.guimagua.cliente.domain.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientValidationTest {

    @Test
    fun validDataPassesWithoutErrors() {
        val errors = ClientValidation.validate(
            name = "Manuel Antunes",
            phone = "+351 912 345 678",
            address = "Rua de Santa Luzia, Guimarães",
            nif = "123456789",
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun emptyNifIsAllowedAndPhoneWithoutPrefixIsValid() {
        val errors = ClientValidation.validate(
            name = "Ana Silva",
            phone = "912345678",
            address = "Guimarães",
            nif = "",
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun rejectsShortNameInvalidPhoneEmptyAddressAndBadNif() {
        val errors = ClientValidation.validate(
            name = "Al",
            phone = "12345",
            address = "   ",
            nif = "1234",
        )
        assertEquals(ClientValidationError.NAME_LENGTH, errors[ClientFormField.NAME])
        assertEquals(ClientValidationError.PHONE_INVALID, errors[ClientFormField.PHONE])
        assertEquals(ClientValidationError.ADDRESS_REQUIRED, errors[ClientFormField.ADDRESS])
        assertEquals(ClientValidationError.NIF_INVALID, errors[ClientFormField.NIF])
    }

    @Test
    fun rejectsNameLongerThanHundredCharacters() {
        val errors = ClientValidation.validate(
            name = "A".repeat(101),
            phone = "912345678",
            address = "Rua Principal, 10",
            nif = "",
        )
        assertEquals(ClientValidationError.NAME_LENGTH, errors[ClientFormField.NAME])
    }
}
