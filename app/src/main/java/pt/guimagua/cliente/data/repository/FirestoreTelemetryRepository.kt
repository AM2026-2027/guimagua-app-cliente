package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.PoolTelemetryDto
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.repository.TelemetryRepository
import javax.inject.Inject

class FirestoreTelemetryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : TelemetryRepository {

    override fun observe(poolId: String): Flow<PoolTelemetry?> = callbackFlow {
        // Um único documento por piscina, substituído a cada envio (D-22): uma leitura por atualização.
        val registration = firestore.collection(FirestoreCollections.POOL_TELEMETRY)
            .document(poolId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val telemetry = snapshot
                    ?.takeIf { it.exists() }
                    ?.toObject(PoolTelemetryDto::class.java)
                    ?.toDomain(snapshot.id)
                trySend(telemetry)
            }
        // Remove o listener quando o ecrã deixa de observar (ex.: o cliente muda de piscina).
        awaitClose { registration.remove() }
    }
}
