package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.repository.AuthRepository

private data class ProfileStatus(
    val isSaving: Boolean = false,
    val message: String? = null
)

data class ProfileUiState(
    val session: UserSession = UserSession(),
    val isSaving: Boolean = false,
    val message: String? = null
)

/**
 * Pantalla "Perfil" de los dos roles: nombre y teléfono, más el vehículo (cliente)
 * o el nombre del negocio (anfitrión), y cerrar sesión.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val status = MutableStateFlow(ProfileStatus())

    val uiState: StateFlow<ProfileUiState> =
        combine(authRepository.session, status) { session, s ->
            ProfileUiState(session = session, isSaving = s.isSaving, message = s.message)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    /** PUT /usuarios/{id}/perfil */
    fun save(name: String, phone: String, carModel: String, carPlate: String, businessName: String) {
        if (status.value.isSaving) return
        val isAdmin = uiState.value.session.isAdmin
        val error = when {
            name.isBlank() -> "Ingresa tu nombre completo"
            phone.isBlank() -> "Ingresa tu teléfono"
            !isAdmin && (carModel.isBlank() || carPlate.isBlank()) -> "Ingresa el modelo y las placas de tu auto"
            isAdmin && businessName.isBlank() -> "Ingresa el nombre de tu estacionamiento"
            else -> null
        }
        if (error != null) {
            status.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            status.update { it.copy(isSaving = true) }
            val session = authRepository.session.first()
            val result = authRepository.updateProfile(session.userId, name, phone, carModel, carPlate, businessName)
            status.update {
                it.copy(isSaving = false, message = result.exceptionOrNull()?.message ?: "Perfil actualizado")
            }
        }
    }

    fun messageShown() = status.update { it.copy(message = null) }
}
