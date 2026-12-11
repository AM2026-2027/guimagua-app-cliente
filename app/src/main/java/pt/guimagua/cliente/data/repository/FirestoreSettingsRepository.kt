package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.firestore.AlertThresholdsDto
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSettingsRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SettingsRepository {

    // Os limiares mudam raramente: lidos uma vez por sessão (quotas gratuitas, D-14).
    @Volatile
    private var cached: AlertThresholds? = null

    override suspend fun alertThresholds(): Result<AlertThresholds> = safeCall {
        cached ?: (
            firestore.collection(FirestoreCollections.SETTINGS)
                .document(FirestoreCollections.ALERT_THRESHOLDS)
                .get()
                .await()
                .toObject(AlertThresholdsDto::class.java)
                ?.toDomain()
                ?: AlertThresholds.DEFAULT
            ).also { cached = it }
    }
}
