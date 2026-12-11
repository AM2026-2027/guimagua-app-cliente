package pt.guimagua.cliente.data.firestore

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.Client

/** Documento de `clients`. */
@IgnoreExtraProperties
data class ClientDto(
    @get:PropertyName("user_id") @set:PropertyName("user_id") var userId: String? = null,
    @get:PropertyName("name") @set:PropertyName("name") var name: String = "",
    @get:PropertyName("email") @set:PropertyName("email") var email: String = "",
    @get:PropertyName("phone") @set:PropertyName("phone") var phone: String = "",
    @get:PropertyName("address") @set:PropertyName("address") var address: String = "",
    @get:PropertyName("nif") @set:PropertyName("nif") var nif: String? = null,
    @get:PropertyName("is_active") @set:PropertyName("is_active") var isActive: Boolean = true,
) {
    fun toDomain(id: String) = Client(
        id = id,
        userId = userId,
        name = name,
        email = email,
        phone = phone,
        address = address,
        nif = nif,
        isActive = isActive,
    )
}
