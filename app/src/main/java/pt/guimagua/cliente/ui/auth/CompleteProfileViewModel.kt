package pt.guimagua.cliente.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.CompleteProfileResult
import pt.guimagua.cliente.domain.auth.CompleteProfileUseCase
import pt.guimagua.cliente.domain.repository.AuthRepository
import javax.inject.Inject

/** "Os seus dados": só para quem não tem ficha criada no backoffice. */
@HiltViewModel
class CompleteProfileViewModel @Inject constructor(
    private val completeProfile: CompleteProfileUseCase,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompleteProfileUiState())
    val uiState: StateFlow<CompleteProfileUiState> = _uiState.asStateFlow()

    fun onAddressChange(value: String) {
        _uiState.update { it.copy(form = it.form.copy(address = value), errors = it.errors.copy(address = null), failure = null) }
    }

    fun onPostalCodeChange(value: String) {
        _uiState.update {
            it.copy(form = it.form.copy(postalCode = value), errors = it.errors.copy(postalCode = null), failure = null)
        }
    }

    fun onCityChange(value: String) {
        _uiState.update { it.copy(form = it.form.copy(city = value), failure = null) }
    }

    fun onNifChange(value: String) {
        _uiState.update { it.copy(form = it.form.copy(nif = value), errors = it.errors.copy(nif = null), failure = null) }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, failure = null) }
        viewModelScope.launch {
            val result = completeProfile(state.form)
            // Em caso de falha, os dados preenchidos ficam no formulário (RNF-GLB03).
            _uiState.update {
                when (result) {
                    is CompleteProfileResult.InvalidInput -> it.copy(isSubmitting = false, errors = result.errors)
                    is CompleteProfileResult.Failed -> it.copy(isSubmitting = false, failure = result.failure)
                    is CompleteProfileResult.Done -> it.copy(isSubmitting = false, destination = result.step.toDestination())
                }
            }
        }
    }

    fun onSignOut() {
        authRepository.signOut()
        _uiState.update { it.copy(destination = SessionDestination.Login()) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }
}
