package mx.edu.utez.parkalert.ui.viewmodels

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.UserRole
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.repository.AuthRepository

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** Sesión recién iniciada: la pantalla navega al home según el rol y luego la consume. */
    val loggedInSession: UserSession? = null
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    /** null mientras DataStore emite el primer valor. */
    val sessionState: StateFlow<UserSession?> = authRepository.session
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(email: String, password: String) {
        when {
            !isValidEmail(email) -> return showError("Ingresa un correo válido")
            password.isBlank() -> return showError("Ingresa tu contraseña")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.login(email, password)
                .onSuccess { session ->
                    _uiState.update { it.copy(isLoading = false, loggedInSession = session) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
        }
    }

    fun register(
        role: String,
        name: String,
        email: String,
        phone: String,
        password: String,
        carModel: String,
        carPlate: String,
        businessName: String
    ) {
        val isClient = role == UserRole.CLIENTE
        when {
            name.isBlank() -> return showError("Ingresa tu nombre completo")
            !isValidEmail(email) -> return showError("Ingresa un correo válido")
            phone.isBlank() -> return showError("Ingresa tu teléfono")
            isClient && (carModel.isBlank() || carPlate.isBlank()) ->
                return showError("Ingresa el modelo y las placas de tu auto")
            !isClient && businessName.isBlank() -> return showError("Ingresa el nombre de tu estacionamiento")
            password.length < 4 -> return showError("La contraseña debe tener mínimo 4 caracteres")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.register(name, email, phone, password, role, carModel, carPlate, businessName)
                .onSuccess { session ->
                    _uiState.update { it.copy(isLoading = false, loggedInSession = session) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
        }
    }

    fun consumeLoginSuccess() {
        _uiState.update { it.copy(loggedInSession = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun isValidEmail(email: String) = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
}
