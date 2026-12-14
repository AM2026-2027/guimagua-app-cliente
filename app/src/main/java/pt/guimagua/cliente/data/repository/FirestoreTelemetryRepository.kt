package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import pt.guimagua.cliente.data.auth.AuthErrorMapper
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.asInstantOrNull
import pt.guimagua.cliente.data.firestore.parseRecent
import pt.guimagua.cliente.data.firestore.toWaterSample
import pt.guimagua.cliente.domain.model.PoolTelemetry
import pt.guimagua.cliente.domain.repository.TelemetryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Telemetria da piscina (`pool_telemetry/{poolId}`, D-22): um documento por piscina, substituído a cada envio.
 * Só leitura; cada envio conta uma leitura enquanto o ecrã estiver aberto.
 */
@Singleton
class FirestoreTelemetryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : TelemetryRepository {

    override fun observe(poolId: String): Flow<PoolTelemetry?> = callbackFlow {
        val registration = firestore.collection(FirestoreCollections.POOL_TELEMETRY).document(poolId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(AuthErrorMapper.toAuthException(error))
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                trySend(if (snapshot.exists()) snapshot.toTelemetry() else null)
            }
        awaitClose { registration.remove() }
    }

    private fun DocumentSnapshot.toTelemetry(): PoolTelemetry = PoolTelemetry(
        poolId = id,
        current = (data ?: emptyMap<String, Any>()).toWaterSample(),
        source = getString("source").orEmpty(),
        updatedAt = get("updated_at").asInstantOrNull(),
        recent = parseRecent(get("recent")),
    )
}
