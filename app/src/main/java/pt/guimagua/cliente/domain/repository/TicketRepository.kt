package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.requests.ClientTicket
import pt.guimagua.cliente.domain.requests.TicketPage
import pt.guimagua.cliente.domain.requests.TicketWrite
import java.time.Instant

/** Pedidos do cliente (`tickets`, RF-CLI02). */
interface TicketRepository {
    /** Pedidos de avaria da piscina à espera de diagnóstico (para o agrupamento da D-20). */
    suspend fun openBreakdowns(clientId: String, poolId: String): Result<List<ClientTicket>>

    /** Id novo para um pedido, gerado no dispositivo (os caminhos das fotografias usam-no). */
    fun newTicketId(): String

    /** Grava o pedido. Repetir a mesma escrita não duplica nada (mesmo id e as mesmas avarias). */
    suspend fun save(write: TicketWrite): Result<Unit>

    /** "Os meus pedidos", do mais recente para o mais antigo, [limit] de cada vez. */
    suspend fun page(clientId: String, after: Instant?, limit: Int): Result<TicketPage>
}
