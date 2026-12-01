package mx.edu.utez.parkalert.data.remote

import mx.edu.utez.parkalert.data.remote.dto.ItemsResponse
import mx.edu.utez.parkalert.data.remote.dto.LoginRequest
import mx.edu.utez.parkalert.data.remote.dto.MessageResponse
import mx.edu.utez.parkalert.data.remote.dto.ParkingDto
import mx.edu.utez.parkalert.data.remote.dto.ParkingRequest
import mx.edu.utez.parkalert.data.remote.dto.ParkingSpotsRequest
import mx.edu.utez.parkalert.data.remote.dto.ParkingStatusRequest
import mx.edu.utez.parkalert.data.remote.dto.RecoveryCodeRequest
import mx.edu.utez.parkalert.data.remote.dto.RegisterRequest
import mx.edu.utez.parkalert.data.remote.dto.ReservationDto
import mx.edu.utez.parkalert.data.remote.dto.ReservationStatusRequest
import mx.edu.utez.parkalert.data.remote.dto.ReserveRequest
import mx.edu.utez.parkalert.data.remote.dto.ResetPasswordRequest
import mx.edu.utez.parkalert.data.remote.dto.UpdateProfileRequest
import mx.edu.utez.parkalert.data.remote.dto.UserDto
import mx.edu.utez.parkalert.data.remote.dto.VerifyCodeRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de la API REST de ParkAlert (servidor Spring Boot).
 * Ver backend/parkalert-api
 */
interface ApiService {

    // ---------- Autenticación ----------
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): UserDto

    @POST("usuarios")
    suspend fun register(@Body request: RegisterRequest): UserDto

    /** El servidor envía el código de 4 dígitos al correo del usuario (SMTP). */
    @POST("auth/recovery-code")
    suspend fun requestRecoveryCode(@Body request: RecoveryCodeRequest): MessageResponse

    @POST("auth/verify-code")
    suspend fun verifyRecoveryCode(@Body request: VerifyCodeRequest): MessageResponse

    @PUT("usuarios/password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): MessageResponse

    /** Perfil: nombre, teléfono y vehículo. */
    @PUT("usuarios/{id}/perfil")
    suspend fun updateProfile(
        @Path("id") userId: Long,
        @Body request: UpdateProfileRequest
    ): UserDto

    // ---------- Estacionamientos ----------
    @GET("estacionamientos")
    suspend fun getNearbyParkings(
        @Query("lat") lat: Double?,
        @Query("lng") lng: Double?
    ): ItemsResponse<ParkingDto>

    @GET("estacionamientos/{id}")
    suspend fun getParking(
        @Path("id") id: Long,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null
    ): ParkingDto

    @POST("estacionamientos")
    suspend fun createParking(@Body request: ParkingRequest): ParkingDto

    @PUT("estacionamientos/{id}")
    suspend fun updateParking(@Path("id") id: Long, @Body request: ParkingRequest): ParkingDto

    @DELETE("estacionamientos/{id}")
    suspend fun deleteParking(@Path("id") id: Long): MessageResponse

    @PUT("estacionamientos/{id}/estado")
    suspend fun setParkingStatus(@Path("id") id: Long, @Body request: ParkingStatusRequest): ParkingDto

    @PUT("estacionamientos/{id}/cupos")
    suspend fun setParkingSpots(@Path("id") id: Long, @Body request: ParkingSpotsRequest): ParkingDto

    @PUT("estacionamientos/{id}/reservar")
    suspend fun reserveParking(@Path("id") id: Long, @Body request: ReserveRequest): ReservationDto

    // ---------- Reservas ----------
    @GET("reservas")
    suspend fun getClientReservations(@Query("client_id") clientId: Long): ItemsResponse<ReservationDto>

    @PUT("reservas/{id}")
    suspend fun updateReservationStatus(
        @Path("id") id: Long,
        @Body request: ReservationStatusRequest
    ): ReservationDto

    @DELETE("reservas/{id}")
    suspend fun deleteReservation(@Path("id") id: Long): MessageResponse

    // ---------- Panel del anfitrión ----------
    @GET("anfitrion/{id}/espacios")
    suspend fun getOwnerParkings(@Path("id") ownerId: Long): ItemsResponse<ParkingDto>

    @GET("anfitrion/{id}/reservas")
    suspend fun getOwnerReservations(@Path("id") ownerId: Long): ItemsResponse<ReservationDto>
}
