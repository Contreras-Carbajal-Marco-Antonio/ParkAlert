package mx.edu.utez.parkalert.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import mx.edu.utez.parkalert.data.local.AppDatabase
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.local.UserRole
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.remote.ApiService
import mx.edu.utez.parkalert.data.remote.dto.LoginRequest
import mx.edu.utez.parkalert.data.remote.dto.RecoveryCodeRequest
import mx.edu.utez.parkalert.data.remote.dto.RegisterRequest
import mx.edu.utez.parkalert.data.remote.dto.ResetPasswordRequest
import mx.edu.utez.parkalert.data.remote.dto.UpdateProfileRequest
import mx.edu.utez.parkalert.data.remote.dto.UserDto
import mx.edu.utez.parkalert.data.remote.dto.VerifyCodeRequest
import mx.edu.utez.parkalert.workers.WorkScheduler

class AuthRepository(
    private val apiService: ApiService,
    private val preferencesRepository: UserPreferencesRepository,
    private val database: AppDatabase,
    private val workScheduler: WorkScheduler
) {
    val session: Flow<UserSession> = preferencesRepository.session

    suspend fun login(email: String, password: String): Result<UserSession> =
        safeApiCall { apiService.login(LoginRequest(email.trim().lowercase(), password)) }
            .map { startSession(it) }

    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        carModel: String,
        carPlate: String,
        businessName: String
    ): Result<UserSession> {
        val isClient = role == UserRole.CLIENTE
        val request = RegisterRequest(
            name = name.trim(),
            email = email.trim().lowercase(),
            phone = phone.trim(),
            password = password,
            role = role,
            carModel = if (isClient) carModel.trim() else null,
            carPlate = if (isClient) carPlate.trim().uppercase() else null,
            businessName = if (isClient) null else businessName.trim()
        )
        return safeApiCall { apiService.register(request) }.map { startSession(it) }
    }

    /** Paso 1 de recuperación: el servidor envía el código por correo. Devuelve el mensaje de confirmación. */
    suspend fun requestRecoveryCode(email: String): Result<String> =
        safeApiCall { apiService.requestRecoveryCode(RecoveryCodeRequest(email.trim().lowercase())) }
            .map { it.message ?: "Te enviamos un código a tu correo" }

    suspend fun verifyRecoveryCode(email: String, code: String): Result<Unit> =
        safeApiCall { apiService.verifyRecoveryCode(VerifyCodeRequest(email.trim().lowercase(), code.trim())) }
            .map { }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> =
        safeApiCall {
            apiService.resetPassword(ResetPasswordRequest(email.trim().lowercase(), code.trim(), newPassword))
        }.map { }

    /** PUT /usuarios/{id}/perfil (nombre, teléfono y vehículo o nombre del negocio). */
    suspend fun updateProfile(
        userId: Long,
        name: String,
        phone: String,
        carModel: String,
        carPlate: String,
        businessName: String
    ): Result<Unit> {
        val request = UpdateProfileRequest(
            name = name.trim(),
            phone = phone.trim(),
            carModel = carModel.trim().ifEmpty { null },
            carPlate = carPlate.trim().uppercase().ifEmpty { null },
            businessName = businessName.trim().ifEmpty { null }
        )
        return safeApiCall { apiService.updateProfile(userId, request) }.map { user ->
            preferencesRepository.updateProfile(
                name = user.name.orEmpty(),
                phone = user.phone.orEmpty(),
                carModel = user.carModel.orEmpty(),
                carPlate = user.carPlate.orEmpty(),
                businessName = user.businessName.orEmpty()
            )
        }
    }

    suspend fun logout() {
        workScheduler.cancelAll()
        preferencesRepository.clear()
        withContext(Dispatchers.IO) { database.clearAllTables() }
    }

    private suspend fun startSession(user: UserDto): UserSession {
        val session = user.toSession()
        preferencesRepository.saveSession(session)
        workScheduler.scheduleFor(session)
        return session
    }
}
