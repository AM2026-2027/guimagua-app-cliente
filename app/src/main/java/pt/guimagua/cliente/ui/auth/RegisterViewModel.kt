package pt.guimagua.cliente.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.RegisterResult
import pt.guimagua.cliente.domain.auth.RegisterUseCase
import pt.guimagua.cliente.domain.auth.RegistrationErrors
import pt.guimagua.cliente.domain.auth.RegistrationForm
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val register: RegisterUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) = edit { form, errors -> form.copy(name = value) to errors.copy(name = null) }

    fun onEmailChange(value: String) = edit { form, errors -> form.copy(email = value) to errors.copy(email = null) }

    fun onPhoneChange(value: String) = edit { form, errors -> form.copy(phone = value) to errors.copy(phone = null) }

    fun onPasswordChange(value: String) =
        edit { form, errors -> form.copy(password = value) to errors.copy(password = null, confirmation = null) }

    fun onConfirmationChange(value: String) =
        edit { form, errors -> form.copy(confirmation = value) to errors.copy(confirmation = null) }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, failure = null) }
        viewModelScope.launch {
            val result = register(state.form)
            // Em caso de falha, os dados preenchidos ficam no formulário (RNF-GLB03).
            _uiState.update {
                when (result) {
                    is RegisterResult.InvalidInput -> it.copy(isSubmitting = false, errors = result.errors)
                    is RegisterResult.Denied -> it.copy(isSubmitting = false, failure = result.failure)
                    RegisterResult.Created -> it.copy(
                        isSubmitting = false,
                        form = it.form.copy(password = "", confirmation = ""),
                        destination = SessionDestination.VerifyEmail,
                    )
                }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }

    private inline fun edit(
        change: (RegistrationForm, RegistrationErrors) -> Pair<RegistrationForm, RegistrationErrors>,
    ) {
        _uiState.update {
            val (form, errors) = change(it.form, it.errors)
            it.copy(form = form, errors = errors, failure = null)
        }
    }
}
