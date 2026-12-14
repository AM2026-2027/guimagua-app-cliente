package pt.guimagua.cliente.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import pt.guimagua.cliente.data.media.FirebasePhotoStorage
import pt.guimagua.cliente.data.reports.PdfReportExporter
import pt.guimagua.cliente.data.repository.FirestorePoolRepository
import pt.guimagua.cliente.data.repository.FirestoreReportRepository
import pt.guimagua.cliente.data.repository.FirestoreSettingsRepository
import pt.guimagua.cliente.data.repository.FirestoreTelemetryRepository
import pt.guimagua.cliente.data.repository.FirestoreTicketRepository
import pt.guimagua.cliente.data.repository.FirestoreVisitRepository
import pt.guimagua.cliente.domain.repository.PhotoStorage
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.domain.repository.ReportExporter
import pt.guimagua.cliente.domain.repository.ReportRepository
import pt.guimagua.cliente.domain.repository.SettingsRepository
import pt.guimagua.cliente.domain.repository.TelemetryRepository
import pt.guimagua.cliente.domain.repository.TicketRepository
import pt.guimagua.cliente.domain.repository.VisitRepository

/** Liga os repositórios das piscinas, da telemetria, dos limiares, das visitas, dos pedidos e dos relatórios às implementações Firebase. */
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

    @Binds
    @Singleton
    abstract fun bindTicketRepository(impl: FirestoreTicketRepository): TicketRepository

    @Binds
    @Singleton
    abstract fun bindPhotoStorage(impl: FirebasePhotoStorage): PhotoStorage

    @Binds
    @Singleton
    abstract fun bindReportRepository(impl: FirestoreReportRepository): ReportRepository

    @Binds
    @Singleton
    abstract fun bindReportExporter(impl: PdfReportExporter): ReportExporter
}
