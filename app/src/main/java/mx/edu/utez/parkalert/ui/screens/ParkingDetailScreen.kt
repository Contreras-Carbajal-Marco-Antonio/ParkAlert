package mx.edu.utez.parkalert.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.Tag
import mx.edu.utez.parkalert.ui.components.estimateDriveMinutes
import mx.edu.utez.parkalert.ui.components.formatBilling
import mx.edu.utez.parkalert.ui.components.formatDistance
import mx.edu.utez.parkalert.ui.components.freshnessLabel
import mx.edu.utez.parkalert.ui.theme.Blue100
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Blue700
import mx.edu.utez.parkalert.ui.theme.Emerald100
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald500
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate400
import mx.edu.utez.parkalert.ui.theme.Slate50
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate700
import mx.edu.utez.parkalert.ui.theme.Slate800
import mx.edu.utez.parkalert.ui.theme.Slate900
import mx.edu.utez.parkalert.ui.viewmodels.ParkingDetailViewModel
import java.util.Locale

@Composable
fun ParkingDetailScreen(
    viewModel: ParkingDetailViewModel,
    onNavigateBack: () -> Unit,
    onGoToReservations: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
    }
    LaunchedEffect(uiState.reservationCreated) {
        if (uiState.reservationCreated) {
            viewModel.reservationHandled()
            onGoToReservations()
        }
    }

    val parking = uiState.parking
    if (parking == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (uiState.isLoading) CircularProgressIndicator() else Text("Estacionamiento no disponible")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        DetailHeader(parking, onNavigateBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tarifa y disponibilidad
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoTile(
                    label = "Modalidad / Tarifa",
                    value = formatBilling(parking.billingType, parking.price),
                    background = Slate50,
                    border = Slate200,
                    labelColor = Slate500,
                    valueColor = Slate900,
                    modifier = Modifier.weight(1f)
                )
                InfoTile(
                    label = "Lugares libres",
                    value = "${parking.availableSpots} de ${parking.totalSpots} disponibles",
                    background = Emerald50,
                    border = Emerald100,
                    labelColor = Emerald600,
                    valueColor = Emerald800,
                    modifier = Modifier.weight(1f)
                )
            }

            // Referencia visual y anfitrión
            Surface(shape = RoundedCornerShape(18.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Blue600, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Referencia del lugar", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate700)
                        Spacer(Modifier.weight(1f))
                        Text(parking.freshnessLabel(), fontSize = 11.sp, color = Slate400)
                    }
                    Text(parking.reference, fontSize = 13.sp, color = Slate700)
                    HorizontalDivider(color = Slate200)
                    Row {
                        Text("Publicado por: ", fontSize = 11.sp, color = Slate500)
                        Text(parking.ownerName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate700)
                        Spacer(Modifier.weight(1f))
                        Text(
                            String.format(Locale.US, "GPS: %.4f, %.4f", parking.lat, parking.lng),
                            fontSize = 11.sp,
                            color = Slate500
                        )
                    }
                }
            }

            // Vehículo del cliente que reservará
            Surface(shape = RoundedCornerShape(18.dp), color = Blue50, border = BorderStroke(1.dp, Blue100)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Blue600, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tu auto: ", fontSize = 12.sp, color = Slate500)
                    Text(
                        uiState.session.carModel.ifBlank { "Vehículo registrado" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        uiState.session.carPlate,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Blue700,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Botón de acción principal
        Box(Modifier.padding(20.dp)) {
            when {
                uiState.alreadyReserved -> PrimaryButton(
                    text = "Ya tienes reservado este lugar • Ver ticket",
                    onClick = onGoToReservations,
                    containerColor = Slate900
                )

                parking.isAvailable -> PrimaryButton(
                    text = "¡Reservar lugar / Voy para allá!",
                    onClick = viewModel::reserve,
                    containerColor = Emerald600,
                    isLoading = uiState.isReserving,
                    leadingIcon = { Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )

                else -> PrimaryButton(
                    text = "Sin lugares disponibles por ahora",
                    onClick = {},
                    enabled = false
                )
            }
        }
    }
}

@Composable
private fun DetailHeader(parking: Parking, onNavigateBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(Slate800, Slate900)))
            .statusBarsPadding()
            .padding(16.dp)
            .height(140.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onNavigateBack,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.15f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            val minutes = estimateDriveMinutes(parking.distanceMeters)
            val distanceText = if (parking.distanceMeters != null) {
                "A ${formatDistance(parking.distanceMeters)} • $minutes min en auto"
            } else {
                "Ubicación en mapa"
            }
            Text(
                distanceText,
                color = Emerald500,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Emerald500.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        Column {
            Tag(
                text = if (parking.isStreet) "ESPACIO EN VÍA PÚBLICA" else "ESTACIONAMIENTO PRIVADO",
                background = if (parking.isStreet) Emerald500 else Blue600,
                contentColor = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(parking.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun InfoTile(
    label: String,
    value: String,
    background: Color,
    border: Color,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = background,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = labelColor)
            Spacer(Modifier.height(2.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
        }
    }
}
