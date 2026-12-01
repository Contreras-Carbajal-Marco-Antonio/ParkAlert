package mx.edu.utez.parkalert.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String,
    val role: String,
    @SerializedName("car_model") val carModel: String?,
    @SerializedName("car_plate") val carPlate: String?,
    @SerializedName("business_name") val businessName: String?
)

data class UserDto(
    val id: Long,
    val name: String?,
    val email: String?,
    val phone: String?,
    val role: String?,
    @SerializedName("car_model") val carModel: String?,
    @SerializedName("car_plate") val carPlate: String?,
    @SerializedName("business_name") val businessName: String?
)

data class RecoveryCodeRequest(
    val email: String
)

data class VerifyCodeRequest(
    val email: String,
    val code: String
)

data class ResetPasswordRequest(
    val email: String,
    val code: String,
    @SerializedName("new_password") val newPassword: String
)

data class UpdateProfileRequest(
    val name: String,
    val phone: String,
    @SerializedName("car_model") val carModel: String?,
    @SerializedName("car_plate") val carPlate: String?,
    @SerializedName("business_name") val businessName: String?
)
