package pt.guimagua.cliente.data.repository

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.asInstantOrNull
import pt.guimagua.cliente.domain.model.Visit
import pt.guimagua.cliente.domain.repository.VisitRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Próximas visitas do cliente. Precisa do índice composto `appointments` (`client_id` ↑, `date` ↑). */
@Singleton
class FirestoreVisitRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : VisitRepository {

    // Até 5 leituras. O estado e a piscina filtram-se na app, para a consulta precisar de um só índice.
    override suspend fun upcomingVisits(clientId: String, from: Instant): Result<List<Visit>> = runCatchingFirebase {
        firestore.collection(FirestoreCollections.APPOINTMENTS)
            .whereEqualTo("client_id", clientId)
            .whereGreaterThanOrEqualTo("date", Timestamp(from.epochSecond, from.nano))
            .orderBy("date", Query.Direction.ASCENDING)
            .limit(UPCOMING_LIMIT)
            .get().await()
            .documents
            .mapNotNull { it.toVisit() }
    }.onFailure { error ->
        // Sem o índice, a mensagem do Firestore traz o link para o criar na consola.
        Log.w(TAG, "Não foi possível ler as próximas visitas.", error.cause ?: error)
    }

    private fun DocumentSnapshot.toVisit(): Visit? {
        val date = get("date").asInstantOrNull() ?: return null
        return Visit(
            id = id,
            poolId = getString("pool_id").orEmpty(),
            date = date,
            status = getString("status").orEmpty(),
            techName = getString("tech_name")?.takeIf { it.isNotBlank() },
        )
    }

    private companion object {
        const val TAG = "VisitRepository"
        const val UPCOMING_LIMIT = 5L
    }
}
