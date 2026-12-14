package pt.guimagua.cliente.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.ResolveSessionUseCase
import pt.guimagua.cliente.domain.auth.SessionStep
import pt.guimagua.cliente.domain.auth.toAccessFailure
import pt.guimagua.cliente.domain.auth.toAuthError
import pt.guimagua.cliente.domain.repository.AuthRepository
import javax.inject.Inject

/** "Confirme o seu email": nenhum dado do cliente aparece antes de o email estar confirmado. */
@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val resolveSession: ResolveSessionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyEmailUiState(email = authRepository.currentEmail))
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    fun onCheck() = runBusy {
        when (val step = resolveSession()) {
            SessionStep.VerifyEmail -> _uiState.update { it.copy(isNotYetVerified = true) }
            else -> _uiState.update { it.copy(destination = step.toDestination()) }
        }
    }

    fun onResend() = runBusy {
        authRepository.sendEmailVerification().fold(
            onSuccess = { _uiState.update { it.copy(isResent = true) } },
            onFailure = { error -> _uiState.update { it.copy(failure = error.toAuthError().toAccessFailure()) } },
        )
    }

    fun onSignOut() {
        authRepository.signOut()
        _uiState.update { it.copy(destination = SessionDestination.Login()) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }

    private fun runBusy(block: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, isNotYetVerified = false, isResent = false, failure = null) }
        viewModelScope.launch {
            block()
            _uiState.update { it.copy(isBusy = false) }
        }
    }
}
