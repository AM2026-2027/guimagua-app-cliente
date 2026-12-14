package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.asFiniteDouble
import pt.guimagua.cliente.domain.model.AlertThresholds
import pt.guimagua.cliente.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Limiares de alerta: 1 leitura por sessão. */
@Singleton
class FirestoreSettingsRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SettingsRepository {

    override suspend fun alertThresholds(): Result<AlertThresholds> = runCatchingFirebase {
        val snapshot = firestore.collection(FirestoreCollections.SETTINGS)
            .document(FirestoreCollections.ALERT_THRESHOLDS_DOC).get().await()
        AlertThresholds.from(
            phMin = snapshot.get("ph_min").asFiniteDouble(),
            phMax = snapshot.get("ph_max").asFiniteDouble(),
            chlorineMinPpm = snapshot.get("chlorine_min_ppm").asFiniteDouble(),
            chlorineMaxPpm = snapshot.get("chlorine_max_ppm").asFiniteDouble(),
            temperatureMinC = snapshot.get("temperature_min_c").asFiniteDouble(),
            temperatureMaxC = snapshot.get("temperature_max_c").asFiniteDouble(),
        )
    }
}
