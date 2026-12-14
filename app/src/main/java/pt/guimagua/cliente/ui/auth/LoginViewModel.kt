package pt.guimagua.cliente.ui.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.AccessFailure
import pt.guimagua.cliente.domain.auth.SendPasswordResetUseCase
import pt.guimagua.cliente.domain.auth.SignInResult
import pt.guimagua.cliente.domain.auth.SignInUseCase
import pt.guimagua.cliente.ui.navigation.Routes
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val signIn: SignInUseCase,
    private val sendPasswordReset: SendPasswordResetUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(failure = noticeFrom(savedStateHandle.get<String>(Routes.LOGIN_NOTICE_ARG))),
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, failure = null, isResetSent = false) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, isPasswordMissing = false, failure = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, failure = null, isResetSent = false) }
        viewModelScope.launch {
            val result = signIn(state.email, state.password)
            // Em caso de falha, os dados preenchidos ficam no formulário (RNF-GLB03).
            _uiState.update {
                when (result) {
                    is SignInResult.InvalidInput -> it.copy(
                        isSubmitting = false,
                        emailError = result.emailError,
                        isPasswordMissing = result.passwordMissing,
                    )
                    is SignInResult.Done -> when (val destination = result.step.toDestination()) {
                        is SessionDestination.Login -> it.copy(isSubmitting = false, failure = destination.notice)
                        else -> it.copy(isSubmitting = false, password = "", destination = destination)
                    }
                }
            }
        }
    }

    /** Usa o email escrito no formulário. A resposta é a mesma quer a conta exista quer não. */
    fun onForgotPassword() {
        val state = _uiState.value
        if (state.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, failure = null, isResetSent = false) }
        viewModelScope.launch {
            val result = sendPasswordReset(state.email)
            _uiState.update {
                when (result) {
                    is SendPasswordResetUseCase.Result.InvalidEmail -> it.copy(isSubmitting = false, emailError = result.error)
                    is SendPasswordResetUseCase.Result.Failed -> it.copy(isSubmitting = false, failure = result.failure)
                    SendPasswordResetUseCase.Result.Sent -> it.copy(isSubmitting = false, isResetSent = true)
                }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }

    private fun noticeFrom(value: String?): AccessFailure? =
        AccessFailure.entries.firstOrNull { it.name == value }
}
