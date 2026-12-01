package mx.edu.utez.parkalert.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import mx.edu.utez.parkalert.navigation.AppRoutes
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald500
import mx.edu.utez.parkalert.ui.theme.Emerald600

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val activeColor: Color,
    val activeBackground: Color,
    val showBadge: Boolean = false,
    /** Rutas adicionales que marcan este item como seleccionado. */
    val alsoSelectedOn: List<String> = emptyList()
)

fun clientNavItems(hasActiveReservation: Boolean) = listOf(
    BottomNavItem(
        AppRoutes.ClientMap.route, "Explorar", Icons.Default.LocationOn, Blue600, Blue50,
        alsoSelectedOn = listOf(AppRoutes.ParkingDetail.route)
    ),
    BottomNavItem(AppRoutes.ShareStreet.route, "Liberar Calle", Icons.Default.AddCircle, Emerald600, Emerald50),
    BottomNavItem(
        AppRoutes.Reservations.route, "Mi Reserva", Icons.Default.DirectionsCar, Blue600, Blue50,
        showBadge = hasActiveReservation
    )
)

/** Ruta especial del botón "Salir" del anfitrión (no es una pantalla). */
const val LOGOUT_ITEM_ROUTE = "logout"

fun adminNavItems() = listOf(
    BottomNavItem(AppRoutes.AdminDashboard.route, "Mis Espacios", Icons.Default.Dashboard, Emerald600, Emerald50),
    BottomNavItem(AppRoutes.ParkingForm.route, "Publicar", Icons.Default.AddBox, Blue600, Blue50),
    BottomNavItem(LOGOUT_ITEM_ROUTE, "Salir", Icons.AutoMirrored.Filled.Logout, Blue600, Blue50)
)

/** Barra de navegación inferior, distinta para Cliente y Anfitrión. */
@Composable
fun BottomNavBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onItemClick: (BottomNavItem) -> Unit
) {
    NavigationBar(containerColor = Color.White) {
        items.forEach { item ->
            val selected = currentRoute == item.route || currentRoute in item.alsoSelectedOn
            NavigationBarItem(
                selected = selected,
                onClick = { onItemClick(item) },
                icon = {
                    BadgedBox(badge = { if (item.showBadge) Badge(containerColor = Emerald500) }) {
                        Icon(item.icon, contentDescription = item.label)
                    }
                },
                label = { Text(item.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = item.activeColor,
                    selectedTextColor = item.activeColor,
                    indicatorColor = item.activeBackground
                )
            )
        }
    }
}
