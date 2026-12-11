package pt.guimagua.cliente.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.guimagua.cliente.data.repository.FirestoreAppointmentRepository
import pt.guimagua.cliente.data.repository.FirestoreClientRepository
import pt.guimagua.cliente.data.repository.FirestorePoolRepository
import pt.guimagua.cliente.data.repository.FirestoreSettingsRepository
import pt.guimagua.cliente.data.repository.FirestoreTelemetryRepository
import pt.guimagua.cliente.domain.repository.AppointmentRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.SettingsRepository
import pt.guimagua.cliente.domain.repository.TelemetryRepository

/** Liga as interfaces do domain/ às implementações Firestore da data/. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindClientRepository(impl: FirestoreClientRepository): ClientRepository

    @Binds
    abstract fun bindPoolRepository(impl: FirestorePoolRepository): PoolRepository

    @Binds
    abstract fun bindTelemetryRepository(impl: FirestoreTelemetryRepository): TelemetryRepository

    @Binds
    abstract fun bindSettingsRepository(impl: FirestoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindAppointmentRepository(impl: FirestoreAppointmentRepository): AppointmentRepository
}
