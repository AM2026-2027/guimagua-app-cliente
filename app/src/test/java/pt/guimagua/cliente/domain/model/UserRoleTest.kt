package pt.guimagua.cliente.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserRoleTest {

    @Test
    fun `maps the Firestore values both ways`() {
        UserRole.entries.forEach { role -> assertEquals(role, UserRole.fromFirestore(role.firestoreValue)) }
        assertEquals("client", UserRole.CLIENT.firestoreValue)
    }

    @Test
    fun `unknown or missing values return null`() {
        assertNull(UserRole.fromFirestore("owner"))
        assertNull(UserRole.fromFirestore("Client"))
        assertNull(UserRole.fromFirestore(null))
    }
}
