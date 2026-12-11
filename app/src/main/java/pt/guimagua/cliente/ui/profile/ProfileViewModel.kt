package pt.guimagua.cliente.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.client.ClientFormField
import pt.guimagua.cliente.domain.client.ClientValidation
import pt.guimagua.cliente.domain.repository.ClientRepository
import pt.guimagua.cliente.domain.repository.PoolRepository
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val clientRepository: ClientRepository,
    private val poolRepository: PoolRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        if (!clientRepository.isSignedIn) {
            _uiState.update { ProfileUiState(isLoading = false, isSignedIn = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isSignedIn = true, hasError = false) }

            val clientResult = clientRepository.currentClient()
            if (clientResult.isFailure) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
                return@launch
            }

            val client = clientResult.getOrNull()
            if (client == null) {
                _uiState.update { it.copy(isLoading = false, client = null, pools = emptyList()) }
                return@launch
            }

            val pools = poolRepository.activePoolsOf(client.id).getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    isLoading = false,
                    client = client,
                    pools = pools,
                    hasError = false,
                )
            }
        }
    }

    fun openEditSheet() {
        val client = _uiState.value.client ?: return
        _uiState.update {
            it.copy(
                isEditing = true,
                editName = client.name,
                editPhone = client.phone,
                editAddress = client.address,
                editNif = client.nif.orEmpty(),
                validationErrors = emptyMap(),
                saveError = false,
                saveSuccess = false,
            )
        }
    }

    fun dismissEditSheet() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isEditing = false, saveError = false) }
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(
                editName = value,
                validationErrors = it.validationErrors - ClientFormField.NAME,
                saveError = false,
            )
        }
    }

    fun onPhoneChange(value: String) {
        _uiState.update {
            it.copy(
                editPhone = value,
                validationErrors = it.validationErrors - ClientFormField.PHONE,
                saveError = false,
            )
        }
    }

    fun onAddressChange(value: String) {
        _uiState.update {
            it.copy(
                editAddress = value,
                validationErrors = it.validationErrors - ClientFormField.ADDRESS,
                saveError = false,
            )
        }
    }

    fun onNifChange(value: String) {
        _uiState.update {
            it.copy(
                editNif = value,
                validationErrors = it.validationErrors - ClientFormField.NIF,
                saveError = false,
            )
        }
    }

    fun saveProfile(onSaved: () -> Unit) {
        val state = _uiState.value
        val client = state.client ?: return
        if (state.isSaving) return

        val errors = ClientValidation.validate(
            name = state.editName,
            phone = state.editPhone,
            address = state.editAddress,
            nif = state.editNif,
        )
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(validationErrors = errors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = false) }

            val cleanName = state.editName.trim()
            val cleanPhone = state.editPhone.trim()
            val cleanAddress = state.editAddress.trim()
            val cleanNif = state.editNif.trim().takeIf { it.isNotEmpty() }

            val result = clientRepository.updateProfile(
                clientId = client.id,
                name = cleanName,
                phone = cleanPhone,
                address = cleanAddress,
                nif = cleanNif,
            )

            if (result.isSuccess) {
                val updatedClient = client.copy(
                    name = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    nif = cleanNif,
                )
                _uiState.update {
                    it.copy(
                        client = updatedClient,
                        isSaving = false,
                        isEditing = false,
                        saveError = false,
                        saveSuccess = true,
                    )
                }
                onSaved()
            } else {
                // RNF-GLB03: em caso de falha, mantém os dados preenchidos no formulário.
                _uiState.update { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    fun clearSaveSuccess() {
        _uiState.update { it.copy(saveSuccess = false) }
    }

    fun signOut(onSignedOut: () -> Unit) {
        clientRepository.signOut()
        _uiState.update { ProfileUiState(isLoading = false, isSignedIn = false) }
        onSignedOut()
    }
}
