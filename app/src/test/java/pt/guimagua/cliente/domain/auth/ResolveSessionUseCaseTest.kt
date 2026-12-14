package pt.guimagua.cliente.domain.auth

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.guimagua.cliente.domain.model.UserRole

class ResolveSessionUseCaseTest {

    private fun resolve(auth: FakeAuthRepository, clients: FakeClientRepository = FakeClientRepository()) =
        runBlocking { ResolveSessionUseCase(auth, clients)() }

    @Test
    fun `without a session the client goes to the login`() {
        assertEquals(SessionStep.SignedOut, resolve(FakeAuthRepository(signedIn = false)))
    }

    @Test
    fun `staff accounts are refused and signed out`() {
        val auth = FakeAuthRepository(user = Result.success(clientUser(role = UserRole.TECHNICIAN)))
        assertEquals(SessionStep.Denied(AccessFailure.NOT_A_CLIENT), resolve(auth))
        assertEquals(1, auth.signOutCalls)
    }

    @Test
    fun `unverified email stops before reading any client record`() {
        val clients = FakeClientRepository(byEmail = Result.success(client(userId = null)))
        val step = resolve(FakeAuthRepository(verified = Result.success(false)), clients)
        assertEquals(SessionStep.VerifyEmail, step)
        assertEquals(0, clients.emailLookups)
        assertNull(clients.linked)
    }

    @Test
    fun `backoffice record with the same email is linked to the account`() {
        val clients = FakeClientRepository(byEmail = Result.success(client(id = "c-9", userId = null)))
        val step = resolve(FakeAuthRepository(), clients)
        assertEquals("c-9" to "uid-1", clients.linked)
        assertEquals(SessionStep.Ready(client(id = "c-9", userId = "uid-1")), step)
    }

    @Test
    fun `linked record skips the email lookup`() {
        val clients = FakeClientRepository(byUserId = Result.success(client()))
        assertEquals(SessionStep.Ready(client()), resolve(FakeAuthRepository(), clients))
        assertEquals(0, clients.emailLookups)
    }

    @Test
    fun `without any record the client fills in their details`() {
        assertEquals(SessionStep.CompleteProfile, resolve(FakeAuthRepository()))
    }

    @Test
    fun `inactive record is linked but the client cannot enter`() {
        val auth = FakeAuthRepository()
        val clients = FakeClientRepository(byEmail = Result.success(client(userId = null, isActive = false)))
        assertEquals(SessionStep.Denied(AccessFailure.INACTIVE), resolve(auth, clients))
        assertEquals("c-1" to "uid-1", clients.linked)
        assertEquals(1, auth.signOutCalls)
    }

    @Test
    fun `record owned by another account is a conflict`() {
        val clients = FakeClientRepository(byEmail = Result.success(client(userId = "other")))
        assertEquals(SessionStep.Denied(AccessFailure.EMAIL_LINKED_ELSEWHERE), resolve(FakeAuthRepository(), clients))
    }

    @Test
    fun `network errors keep the session, other errors end it`() {
        val offline = FakeAuthRepository(user = failure(AuthError.NETWORK))
        assertEquals(SessionStep.Denied(AccessFailure.NETWORK), resolve(offline))
        assertEquals(0, offline.signOutCalls)

        val denied = FakeAuthRepository()
        val clients = FakeClientRepository(byUserId = failure(AuthError.PERMISSION_DENIED))
        assertEquals(SessionStep.Denied(AccessFailure.PERMISSION_DENIED), resolve(denied, clients))
        assertEquals(1, denied.signOutCalls)
    }
}
