package pt.guimagua.cliente.domain.auth

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountUseCasesTest {

    @Test
    fun `sign in validates the form before calling Firebase`() = runBlocking {
        val auth = FakeAuthRepository(signedIn = false)
        val result = SignInUseCase(auth, ResolveSessionUseCase(auth, FakeClientRepository()))("maria", "")
        assertEquals(SignInResult.InvalidInput(FieldError.EMAIL_INVALID, passwordMissing = true), result)
        assertNull(auth.signedInWith)
    }

    @Test
    fun `sign in uses the normalized email and resolves the session`() = runBlocking {
        val auth = FakeAuthRepository(signedIn = false)
        val clients = FakeClientRepository(byUserId = Result.success(client()))
        val result = SignInUseCase(auth, ResolveSessionUseCase(auth, clients))(" Empresa@Gmail.com ", "piscina2026")
        assertEquals("empresa@gmail.com", auth.signedInWith)
        assertEquals(SignInResult.Done(SessionStep.Ready(client())), result)
    }

    @Test
    fun `wrong password is reported without resolving the session`() = runBlocking {
        val auth = FakeAuthRepository(signedIn = false, signInResult = failure(AuthError.INVALID_CREDENTIALS))
        val result = SignInUseCase(auth, ResolveSessionUseCase(auth, FakeClientRepository()))("empresa@gmail.com", "x")
        assertEquals(SignInResult.Done(SessionStep.Denied(AccessFailure.INVALID_CREDENTIALS)), result)
    }

    @Test
    fun `register sends the normalized account and maps an existing email`() = runBlocking {
        val form = RegistrationForm("Maria Silva", "Empresa@gmail.com", "912 345 678", "piscina2026", "piscina2026")
        val auth = FakeAuthRepository(signedIn = false)
        assertEquals(RegisterResult.Created, RegisterUseCase(auth)(form))
        assertEquals("empresa@gmail.com", auth.registered?.email)

        val taken = FakeAuthRepository(signedIn = false, registerResult = failure(AuthError.EMAIL_IN_USE))
        assertEquals(RegisterResult.Denied(AccessFailure.EMAIL_IN_USE), RegisterUseCase(taken)(form))
    }

    @Test
    fun `complete profile creates the record from the account and enters`() = runBlocking {
        val auth = FakeAuthRepository()
        val clients = FakeClientRepository()
        val result = CompleteProfileUseCase(auth, clients, ResolveSessionUseCase(auth, clients))(
            ProfileForm(address = "Rua das Flores, 10", postalCode = "4800-123"),
        )
        val created = clients.created!!
        assertEquals("uid-1", created.userId)
        assertEquals("Maria Silva", created.name)
        assertEquals("912345678", created.phone)
        assertEquals("4800-123", created.postalCode)
        assertTrue(result is CompleteProfileResult.Done && result.step is SessionStep.Ready)
    }

    @Test
    fun `failed save keeps the client on the form`() = runBlocking {
        val auth = FakeAuthRepository()
        val clients = FakeClientRepository(createResult = failure(AuthError.PERMISSION_DENIED))
        val result = CompleteProfileUseCase(auth, clients, ResolveSessionUseCase(auth, clients))(
            ProfileForm(address = "Rua das Flores, 10"),
        )
        assertEquals(CompleteProfileResult.Failed(AccessFailure.PERMISSION_DENIED), result)
        assertEquals(0, auth.signOutCalls)
    }

    @Test
    fun `password reset needs a valid email`() = runBlocking {
        val auth = FakeAuthRepository(signedIn = false)
        val reset = SendPasswordResetUseCase(auth)
        assertEquals(SendPasswordResetUseCase.Result.InvalidEmail(FieldError.REQUIRED), reset(""))
        assertEquals(SendPasswordResetUseCase.Result.Sent, reset("Empresa@gmail.com"))
        assertEquals("empresa@gmail.com", auth.resetEmail)
    }
}
