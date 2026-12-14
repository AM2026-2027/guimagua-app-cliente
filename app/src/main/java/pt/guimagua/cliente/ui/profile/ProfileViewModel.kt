package pt.guimagua.cliente.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.BillingErrors
import pt.guimagua.cliente.domain.auth.BillingForm
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.auth.toBillingForm
import pt.guimagua.cliente.domain.auth.toProfileUpdate
import pt.guimagua.cliente.domain.auth.validate
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import pt.guimagua.cliente.ui.auth.SessionDestination
import javax.inject.Inject

/**
 * Perfil & Definições: dados do cliente, piscinas ativas, edição dos dados pessoais e de faturação e
 * "Terminar sessão". Adaptado do PR #9 da App Cliente (lzxxth) às regras e aos repositórios da conta.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val clientRepository: ClientRepository,
    private val poolRepository: PoolRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, failure = null) }
        viewModelScope.launch {
            val uid = authRepository.currentUserId
            if (uid == null) {
                _uiState.update { it.copy(isLoading = false, destination = SessionDestination.Login()) }
                return@launch
            }
            clientRepository.findByUserId(uid)
                .onSuccess { client ->
                    if (client == null) {
                        authRepository.signOut()
                        _uiState.update { it.copy(isLoading = false, destination = SessionDestination.Login()) }
                        return@onSuccess
                    }
                    // As piscinas são só informação: se falharem, o perfil abre na mesma.
                    val pools = poolRepository.activePools(client.id).getOrDefault(emptyList())
                    _uiState.update { it.copy(isLoading = false, client = client, pools = pools) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, failure = error.toAuthError().toAccessFailure()) }
                }
        }
    }

    fun onEdit() {
        val client = _uiState.value.client ?: return
        _uiState.update {
            it.copy(editForm = client.toBillingForm(), editErrors = BillingErrors(), saveFailure = null)
        }
    }

    fun onEditChange(form: BillingForm) {
        _uiState.update { state ->
            // Ao escrever num campo, o erro desse campo desaparece.
            val previous = state.editForm
            val errors = state.editErrors.copy(
                name = state.editErrors.name.takeIf { previous?.name == form.name },
                phone = state.editErrors.phone.takeIf { previous?.phone == form.phone },
                address = state.editErrors.address.takeIf { previous?.address == form.address },
                postalCode = state.editErrors.postalCode.takeIf { previous?.postalCode == form.postalCode },
                nif = state.editErrors.nif.takeIf { previous?.nif == form.nif },
            )
            state.copy(editForm = form, editErrors = errors, saveFailure = null)
        }
    }

    fun onDismissEdit() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(editForm = null, editErrors = BillingErrors(), saveFailure = null) }
    }

    fun onSave() {
        val state = _uiState.value
        val form = state.editForm ?: return
        val client = state.client ?: return
        if (state.isSaving) return
        val errors = form.validate()
        if (!errors.isValid) {
            _uiState.update { it.copy(editErrors = errors) }
            return
        }
        val update = form.toProfileUpdate()
        _uiState.update { it.copy(isSaving = true, saveFailure = null) }
        viewModelScope.launch {
            clientRepository.updateProfile(client.id, update)
                .onSuccess {
                    val updated = client.copy(
                        name = update.name,
                        phone = update.phone,
                        address = update.address,
                        postalCode = update.postalCode,
                        city = update.city,
                        nif = update.nif,
                    )
                    _uiState.update { it.copy(isSaving = false, client = updated, editForm = null, saved = true) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isSaving = false, saveFailure = error.toAuthError().toAccessFailure())
                    }
                }
        }
    }

    fun onSavedShown() {
        _uiState.update { it.copy(saved = false) }
    }

    fun onSignOut() {
        authRepository.signOut()
        _uiState.update { it.copy(destination = SessionDestination.Login()) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }
}
