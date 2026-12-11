package pt.guimagua.cliente.domain.client

import org.junit.Assert.assertEquals
import org.junit.Test

class ClientNamesTest {

    @Test
    fun firstAndLastNameInitials() {
        assertEquals("MA", ClientNames.initials("Manuel Joaquim Antunes"))
    }

    @Test
    fun ignoresTitles() {
        assertEquals("MA", ClientNames.initials("Dr. Manuel Antunes"))
    }

    @Test
    fun singleName() {
        assertEquals("R", ClientNames.initials("rita"))
    }

    @Test
    fun emptyOrBlank() {
        assertEquals("", ClientNames.initials("   "))
    }

    @Test
    fun keepsAccents() {
        assertEquals("ÁÉ", ClientNames.initials("álvaro  émerson"))
    }
}
