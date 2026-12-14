package pt.guimagua.cliente.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.guimagua.cliente.data.repository.FirestorePoolRepository
import pt.guimagua.cliente.data.repository.FirestoreSettingsRepository
import pt.guimagua.cliente.data.repository.FirestoreTelemetryRepository
import pt.guimagua.cliente.data.repository.FirestoreVisitRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.SettingsRepository
import pt.guimagua.cliente.domain.repository.TelemetryRepository
import pt.guimagua.cliente.domain.repository.VisitRepository
import javax.inject.Singleton

/** Liga os repositórios das piscinas, da telemetria, dos limiares e das visitas às implementações Firestore. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPoolRepository(impl: FirestorePoolRepository): PoolRepository

    @Binds
    @Singleton
    abstract fun bindTelemetryRepository(impl: FirestoreTelemetryRepository): TelemetryRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: FirestoreSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindVisitRepository(impl: FirestoreVisitRepository): VisitRepository
}
