package pt.guimagua.cliente.domain.requests

import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.repository.PhotoStorage
import pt.guimagua.cliente.domain.repository.TicketRepository
import java.time.Instant
import javax.inject.Inject

/** Fotografia ligada ao pedido: o ficheiro neste dispositivo e o caminho no Storage. */
data class PendingPhoto(val localPath: String, val storagePath: String)

/** Pedido pronto a gravar. Repetir o envio do mesmo pedido preparado não cria um segundo ticket. */
data class PreparedRequest(val form: RequestForm, val write: TicketWrite, val photos: List<PendingPhoto>)

sealed interface SubmitResult {
    /** Pedido gravado. [failedPhotos] são as fotografias que não foram enviadas (podem repetir-se). */
    data class Sent(val ticketId: String, val failedPhotos: List<PendingPhoto>) : SubmitResult
    data class Failed(val failure: AccessFailure) : SubmitResult
}

/**
 * Envio de um pedido (RF-CLI02): procura o pedido de avaria aberto da piscina (D-20), grava o ticket com os
 * caminhos das fotografias e só depois envia as fotografias, porque as regras do Storage confirmam no
 * ticket que o pedido é do cliente.
 */
class SubmitRequestUseCase @Inject constructor(
    private val ticketRepository: TicketRepository,
    private val photoStorage: PhotoStorage,
) {
    /** Prepara o pedido. Nas avarias lê o pedido aberto da piscina (1 leitura, até 3 documentos). */
    suspend fun prepare(
        form: RequestForm,
        clientId: String,
        userId: String,
        now: Instant = Instant.now(),
    ): Result<PreparedRequest> {
        val open = if (form.type == RequestType.BREAKDOWN) {
            val poolId = requireNotNull(form.poolId)
            val tickets = ticketRepository.openBreakdowns(clientId, poolId).getOrElse { return Result.failure(it) }
            RequestRules.openTicket(tickets)
        } else {
            null
        }
        val write = RequestRules.buildWrite(form, clientId, userId, open, ticketRepository.newTicketId(), now)
        val paths = when (write) {
            is TicketWrite.Create -> write.photoPaths
            is TicketWrite.AppendAnomalies -> write.photoPaths
        }
        return Result.success(PreparedRequest(form, write, form.photos.zip(paths) { local, path -> PendingPhoto(local, path) }))
    }

    suspend fun send(prepared: PreparedRequest): SubmitResult {
        ticketRepository.save(prepared.write).onFailure { return failed(it) }
        return SubmitResult.Sent(prepared.write.ticketId, uploadAll(prepared.photos))
    }

    /** Envia as fotografias e devolve as que falharam. As enviadas deixam de ocupar espaço no dispositivo. */
    suspend fun uploadAll(photos: List<PendingPhoto>): List<PendingPhoto> = photos.filter { photo ->
        val sent = photoStorage.upload(photo.localPath, photo.storagePath).isSuccess
        if (sent) photoStorage.discard(photo.localPath)
        !sent
    }

    private fun failed(error: Throwable) = SubmitResult.Failed(error.toAuthError().toAccessFailure())
}
