package pt.guimagua.cliente.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.guimagua.cliente.domain.model.UserRole

class SessionRulesTest {

    @Test
    fun `only active client accounts can use the app`() {
        assertEquals(AccessFailure.PROFILE_NOT_FOUND, accountFailure(null))
        assertEquals(AccessFailure.NOT_A_CLIENT, accountFailure(clientUser(role = UserRole.TECHNICIAN)))
        assertEquals(AccessFailure.NOT_A_CLIENT, accountFailure(clientUser(role = null)))
        // O perfil é verificado antes do estado.
        assertEquals(AccessFailure.NOT_A_CLIENT, accountFailure(clientUser(role = UserRole.ADMIN, isActive = false)))
        assertEquals(AccessFailure.INACTIVE, accountFailure(clientUser(isActive = false)))
        assertNull(accountFailure(clientUser()))
    }

    @Test
    fun `client decision covers linked, backoffice, missing and conflicting records`() {
        val linked = client(userId = "uid-1")
        assertEquals(ClientDecision.Use(linked), decideClient("uid-1", linked, null))

        val backoffice = client(userId = null)
        assertEquals(ClientDecision.Link(backoffice), decideClient("uid-1", null, backoffice))

        assertEquals(ClientDecision.Create, decideClient("uid-1", null, null))
        assertEquals(ClientDecision.Conflict, decideClient("uid-1", null, client(userId = "other")))
    }
}
