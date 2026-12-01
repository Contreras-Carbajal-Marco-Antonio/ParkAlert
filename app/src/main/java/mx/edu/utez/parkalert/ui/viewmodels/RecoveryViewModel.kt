package mx.edu.utez.parkalert.ui.viewmodels

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.repository.AuthRepository

data class RecoveryUiState(
    val step: Int = 1,               // 1: correo, 2: código de 4 dígitos, 3: nueva contraseña
    val email: String = "",
    val code: String = "",
    val sentMessage: String? = null, // "Enviamos un código de 4 dígitos a ..."
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val completed: Boolean = false
)

/** Flujo de "¿Olvidaste tu contraseña?" en 3 pasos. */
class RecoveryViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RecoveryUiState())
    val uiState: StateFlow<RecoveryUiState> = _uiState.asStateFlow()

    /** Paso 1: el servidor genera el código y lo envía por correo (SMTP). */
    fun sendCode(email: String) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return _uiState.update { it.copy(errorMessage = "Ingresa un correo válido") }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.requestRecoveryCode(email)
                .onSuccess { message ->
                    _uiState.update {
                        it.copy(isLoading = false, step = 2, email = email.trim(), sentMessage = message)
                    }
                }
                .onFailure { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } }
        }
    }

    /** "Reenviar código" desde el paso 2. */
    fun resendCode() = sendCode(_uiState.value.email)

    fun verifyCode(code: String) {
        if (code.trim().length != 4) {
            return _uiState.update { it.copy(errorMessage = "El código debe tener 4 dígitos") }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.verifyRecoveryCode(_uiState.value.email, code)
                .onSuccess { _uiState.update { it.copy(isLoading = false, step = 3, code = code.trim()) } }
                .onFailure { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } }
        }
    }

    fun resetPassword(newPassword: String, confirmPassword: String) {
        when {
            newPassword.length < 4 ->
                return _uiState.update { it.copy(errorMessage = "La contraseña debe tener mínimo 4 caracteres") }
            newPassword != confirmPassword ->
                return _uiState.update { it.copy(errorMessage = "Las contraseñas no coinciden") }
        }
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.resetPassword(state.email, state.code, newPassword)
                .onSuccess { _uiState.update { it.copy(isLoading = false, completed = true) } }
                .onFailure { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun restart() {
        _uiState.value = RecoveryUiState()
    }
}
