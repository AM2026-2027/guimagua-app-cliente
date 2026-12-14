package pt.guimagua.cliente.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.guimagua.cliente.domain.auth.ResolveSessionUseCase
import javax.inject.Inject

/** Decide o primeiro ecrã ao abrir a app. */
@HiltViewModel
class StartViewModel @Inject constructor(
    private val resolveSession: ResolveSessionUseCase,
) : ViewModel() {

    private val _destination = MutableStateFlow<SessionDestination?>(null)
    val destination: StateFlow<SessionDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            _destination.value = resolveSession().toDestination()
        }
    }
}
