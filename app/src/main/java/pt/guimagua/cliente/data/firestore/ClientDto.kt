package pt.guimagua.cliente.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.Client

/** Documento `clients/{id}`. Só os campos que a app usa; os restantes são ignorados. */
@IgnoreExtraProperties
data class ClientDto(
    @DocumentId var id: String = "",
    @get:PropertyName("user_id") @set:PropertyName("user_id")
    var userId: String? = null,
    var name: String = "",
    var email: String = "",
    var phone: String? = null,
    var address: String? = null,
    @get:PropertyName("postal_code") @set:PropertyName("postal_code")
    var postalCode: String? = null,
    var city: String? = null,
    var nif: String? = null,
    // Sem o campo, a ficha é tratada como inativa: é o valor mais seguro para o acesso.
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = false,
) {
    fun toDomain(): Client = Client(
        id = id,
        userId = userId,
        name = name,
        email = email,
        isActive = isActive,
        phone = phone.orEmpty(),
        address = address.orEmpty(),
        postalCode = postalCode?.takeIf { it.isNotBlank() },
        city = city?.takeIf { it.isNotBlank() },
        nif = nif?.takeIf { it.isNotBlank() },
    )
}
