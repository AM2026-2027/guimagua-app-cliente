package pt.guimagua.cliente.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.repository.AuthRepository
import pt.guimagua.cliente.ui.auth.SessionDestination
import javax.inject.Inject

data class HomeUiState(
    val name: String? = null,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
)

/** Início provisório: as piscinas e a telemetria entram na fase 2 (RF-CLI01). */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // 1 leitura (ou a cache). Sem nome, o ecrã diz só "Olá".
            val name = authRepository.currentUser().getOrNull()?.name?.substringBefore(' ')?.ifBlank { null }
            _uiState.update { it.copy(name = name) }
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
