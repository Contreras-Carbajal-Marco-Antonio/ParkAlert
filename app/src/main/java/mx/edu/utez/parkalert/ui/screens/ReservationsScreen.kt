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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.entity.Reservation
import mx.edu.utez.parkalert.data.local.entity.ReservationStatus
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.formatBilling
import mx.edu.utez.parkalert.ui.components.formatRelativeTime
import mx.edu.utez.parkalert.ui.theme.Blue100
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Blue700
import mx.edu.utez.parkalert.ui.theme.Emerald100
import mx.edu.utez.parkalert.ui.theme.Emerald500
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.theme.Rose50
import mx.edu.utez.parkalert.ui.theme.Rose600
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate400
import mx.edu.utez.parkalert.ui.theme.Slate50
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate800
import mx.edu.utez.parkalert.ui.theme.Slate900
import mx.edu.utez.parkalert.ui.viewmodels.ReservationsViewModel

/** "Mi Reserva": reservas activas, llegada/salida y datos del vehículo. */
@Composable
fun ReservationsScreen(
    viewModel: ReservationsViewModel,
    onGoToMap: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .statusBarsPadding()
            .imePadding()
    ) {
        if (uiState.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Blue600)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text("Mi Reserva Activa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Gestiona tu llegada o cancela para liberar el cupo",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }

            if (uiState.reservations.isEmpty()) {
                EmptyReservations(onGoToMap)
            } else {
                uiState.reservations.forEach { reservation ->
                    ReservationCard(
                        reservation = reservation,
                        isBusy = uiState.busyReservationId == reservation.id,
                        onArrived = { viewModel.confirmArrival(reservation.id) },
                        onFinish = { viewModel.release(reservation.id, finished = true) },
                        onCancel = { viewModel.release(reservation.id, finished = false) }
                    )
                }
            }

            VehicleCard(
                initialModel = uiState.session.carModel,
                initialPlate = uiState.session.carPlate,
                isSaving = uiState.isSavingVehicle,
                onSave = viewModel::updateVehicle
            )

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose600),
                border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f))
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cerrar sesión (${uiState.session.name})", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmptyReservations(onGoToMap: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Blue50),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.EventBusy, contentDescription = null, tint = Blue600)
            }
            Text("No tienes reservas activas", fontWeight = FontWeight.Bold, color = Slate800)
            Text(
                "Explora el mapa para apartar un espacio en calle o cochera privada.",
                fontSize = 12.sp,
                color = Slate500
            )
            Button(onClick = onGoToMap, shape = RoundedCornerShape(12.dp)) {
                Text("Ir al mapa", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReservationCard(
    reservation: Reservation,
    isBusy: Boolean,
    onArrived: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit
) {
    val parked = reservation.status == ReservationStatus.ESTACIONADO
    val accent = if (parked) Blue600 else Emerald500
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(2.dp, accent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (parked) "● VEHÍCULO ESTACIONADO" else "● EN CAMINO",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (parked) Blue700 else Emerald800,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (parked) Blue100 else Emerald100)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                Text("#${reservation.id}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Slate400)
            }
            Column {
                Text(reservation.parkingTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tarifa: ${formatBilling(reservation.billingType, reservation.price)} • ${formatRelativeTime(reservation.createdAt)}",
                    fontSize = 12.sp,
                    color = Slate500
                )
            }
            if (isBusy) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (parked) {
                        Button(
                            onClick = onFinish,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                        ) { Text("Finalizar y salir", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    } else {
                        Button(
                            onClick = onArrived,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Blue600)
                        ) { Text("Ya llegué al lugar", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                    Button(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose50, contentColor = Rose600)
                    ) { Text("Cancelar reserva", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** Tarjeta para actualizar el vehículo del cliente (UPDATE). */
@Composable
private fun VehicleCard(
    initialModel: String,
    initialPlate: String,
    isSaving: Boolean,
    onSave: (String, String) -> Unit
) {
    // Se reinicia cuando cambian los datos guardados en la sesión
    var model by rememberSaveable(initialModel) { mutableStateOf(initialModel) }
    var plate by rememberSaveable(initialPlate) { mutableStateOf(initialPlate) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Blue600, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("MI VEHÍCULO REGISTRADO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate800)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = "Modelo / Color",
                    capitalization = KeyboardCapitalization.Words,
                    modifier = Modifier.weight(1f)
                )
                AppTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    label = "Placas",
                    capitalization = KeyboardCapitalization.Characters,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(2.dp))
            PrimaryButton(
                text = "Actualizar datos del vehículo",
                onClick = { onSave(model, plate) },
                containerColor = Slate900,
                isLoading = isSaving
            )
        }
    }
}
