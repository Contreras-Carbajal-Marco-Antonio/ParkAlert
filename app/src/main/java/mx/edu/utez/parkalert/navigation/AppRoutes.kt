package mx.edu.utez.parkalert.navigation

sealed class AppRoutes(val route: String) {
    // Autenticación
    data object Login : AppRoutes("login")
    data object Register : AppRoutes("register")
    data object ForgotPassword : AppRoutes("forgot_password")

    // Cliente / Conductor
    data object ClientMap : AppRoutes("client_map")
    data object ParkingDetail : AppRoutes("parking_detail/{parkingId}") {
        const val ARG_ID = "parkingId"
        fun create(parkingId: Long) = "parking_detail/$parkingId"
    }
    data object Reservations : AppRoutes("client_reservations")

    // Ambos roles
    data object Profile : AppRoutes("profile")

    // Anfitrión / Administrador
    data object AdminDashboard : AppRoutes("admin_dashboard")
    data object ParkingForm : AppRoutes("parking_form?parkingId={parkingId}") {
        const val ARG_ID = "parkingId"
        fun create(parkingId: Long? = null) =
            if (parkingId == null) "parking_form" else "parking_form?parkingId=$parkingId"
    }
}
