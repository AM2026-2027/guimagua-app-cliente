package pt.guimagua.cliente.domain.auth

import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.model.ClientUser
import pt.guimagua.cliente.domain.model.UserRole
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository

fun clientUser(
    id: String = "uid-1",
    role: UserRole? = UserRole.CLIENT,
    isActive: Boolean = true,
) = ClientUser(id = id, email = "empresa@gmail.com", name = "Maria Silva", phone = "912345678", role = role, isActive = isActive)

fun client(id: String = "c-1", userId: String? = "uid-1", isActive: Boolean = true) =
    Client(id = id, userId = userId, name = "Maria Silva", email = "empresa@gmail.com", isActive = isActive)

class FakeAuthRepository(
    var signedIn: Boolean = true,
    var user: Result<ClientUser?> = Result.success(clientUser()),
    var verified: Result<Boolean> = Result.success(true),
    var signInResult: Result<Unit> = Result.success(Unit),
    var registerResult: Result<Unit> = Result.success(Unit),
) : AuthRepository {
    var signOutCalls = 0
    var signedInWith: String? = null
    var registered: NewAccount? = null
    var resetEmail: String? = null

    override val isSignedIn: Boolean get() = signedIn
    override val currentUserId: String? get() = if (signedIn) "uid-1" else null
    override val currentEmail: String? get() = "empresa@gmail.com"

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        signedInWith = email
        if (signInResult.isSuccess) signedIn = true
        return signInResult
    }

    override suspend fun register(account: NewAccount): Result<Unit> {
        registered = account
        return registerResult
    }

    override suspend fun sendEmailVerification(): Result<Unit> = Result.success(Unit)

    override suspend fun refreshEmailVerified(): Result<Boolean> = verified

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        resetEmail = email
        return Result.success(Unit)
    }

    override suspend fun currentUser(): Result<ClientUser?> = user

    override fun signOut() {
        signOutCalls++
        signedIn = false
    }
}

class FakeClientRepository(
    var byUserId: Result<Client?> = Result.success(null),
    var byEmail: Result<Client?> = Result.success(null),
    var linkResult: Result<Unit> = Result.success(Unit),
    var createResult: Result<Unit> = Result.success(Unit),
) : ClientRepository {
    var linked: Pair<String, String>? = null
    var created: NewClient? = null
    var emailLookups = 0

    override suspend fun findByUserId(userId: String): Result<Client?> = byUserId

    override suspend fun findByEmail(email: String): Result<Client?> {
        emailLookups++
        return byEmail
    }

    override suspend fun link(clientId: String, userId: String): Result<Unit> {
        linked = clientId to userId
        return linkResult
    }

    override suspend fun create(client: NewClient): Result<Unit> {
        created = client
        if (createResult.isSuccess) byUserId = Result.success(client("new", client.userId))
        return createResult
    }

    var updateResult: Result<Unit> = Result.success(Unit)
    var updated: Pair<String, ProfileUpdate>? = null

    override suspend fun updateProfile(clientId: String, update: ProfileUpdate): Result<Unit> {
        updated = clientId to update
        return updateResult
    }
}

fun failure(error: AuthError): Result<Nothing> = Result.failure(AuthException(error))
