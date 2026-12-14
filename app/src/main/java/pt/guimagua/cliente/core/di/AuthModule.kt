package pt.guimagua.cliente.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.guimagua.cliente.data.auth.FirebaseAuthRepository
import pt.guimagua.cliente.data.repository.FirestoreClientRepository
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import javax.inject.Singleton

/** Liga a conta e as fichas do domínio às implementações Firebase. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindClientRepository(impl: FirestoreClientRepository): ClientRepository
}
