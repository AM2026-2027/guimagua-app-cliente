package pt.guimagua.cliente.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.ClientUser
import pt.guimagua.cliente.domain.model.UserRole

/** Documento `users/{uid}`. Os nomes do Firestore estão em `snake_case`; no Kotlin em `camelCase`. */
@IgnoreExtraProperties
data class UserDto(
    @DocumentId var id: String = "",
    var email: String = "",
    var name: String = "",
    var role: String? = null,
    var phone: String = "",
    // Sem o campo, a conta é tratada como inativa: é o valor mais seguro para o acesso.
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = false,
) {
    fun toDomain(): ClientUser = ClientUser(
        id = id,
        email = email,
        name = name,
        phone = phone,
        role = UserRole.fromFirestore(role),
        isActive = isActive,
    )
}
