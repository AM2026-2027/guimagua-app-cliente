package pt.guimagua.cliente.data.firestore

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.Pool

/** Documento de `pools`. */
@IgnoreExtraProperties
data class PoolDto(
    @get:PropertyName("client_id") @set:PropertyName("client_id") var clientId: String = "",
    @get:PropertyName("name") @set:PropertyName("name") var name: String = "",
    @get:PropertyName("local_address") @set:PropertyName("local_address") var localAddress: String = "",
    @get:PropertyName("treatment_type") @set:PropertyName("treatment_type") var treatmentType: String = "",
    @get:PropertyName("is_active") @set:PropertyName("is_active") var isActive: Boolean = true,
) {
    fun toDomain(id: String) = Pool(
        id = id,
        clientId = clientId,
        name = name,
        localAddress = localAddress,
        treatmentType = treatmentType,
        isActive = isActive,
    )
}
