package mx.edu.utez.parkalert.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.local.entity.Reservation
import mx.edu.utez.parkalert.ui.components.BillingTag
import mx.edu.utez.parkalert.ui.components.DeleteConfirmDialog
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue700
import mx.edu.utez.parkalert.ui.theme.Emerald100
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald500
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.theme.Rose50
import mx.edu.utez.parkalert.ui.theme.Rose600
import mx.edu.utez.parkalert.ui.theme.Rose800
import mx.edu.utez.parkalert.ui.theme.Slate100
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate400
import mx.edu.utez.parkalert.ui.theme.Slate50
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate800
import mx.edu.utez.parkalert.ui.theme.Slate900
import mx.edu.utez.parkalert.ui.viewmodels.AdminDashboardViewModel

/** Panel del Anfitrión: administra sus estacionamientos y los clientes en camino. */
@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    onCreateParking: () -> Unit,
    onEditParking: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    // Permiso para avisar de nuevas reservas (Android 13+)
    var notificationAsked by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (!notificationAsked) {
            notificationAsked = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
    }

    uiState.pendingDelete?.let { parking ->
        DeleteConfirmDialog(
            parkingTitle = parking.title,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .statusBarsPadding()
    ) {
        if (uiState.isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Emerald600)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Encabezado del administrador
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Slate900)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("PANEL DE ANFITRIÓN", color = Emerald500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                uiState.session.businessName.ifBlank { uiState.session.name },
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(onClick = viewModel::refresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color.White)
                        }
                        Button(
                            onClick = onCreateParking,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate900),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Nuevo", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Slate800)
                    Row {
                        Text("Publicaciones: ", color = Slate400, fontSize = 12.sp)
                        Text("${uiState.parkings.size}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("Clientes activos: ", color = Slate400, fontSize = 12.sp)
                        Text("${uiState.reservations.size}", color = Emerald500, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            SectionTitle("MIS ESTACIONAMIENTOS PUBLICADOS")
            if (uiState.parkings.isEmpty()) {
                WhiteCard {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Aún no has publicado ningún estacionamiento.", fontSize = 12.sp, color = Slate500)
                        Spacer(Modifier.size(10.dp))
                        Button(
                            onClick = onCreateParking,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Publicar mi primer espacio", fontWeight = FontWeight.Bold) }
                    }
                }
            } else {
                uiState.parkings.forEach { parking ->
                    AdminParkingCard(
                        parking = parking,
                        isBusy = uiState.busyParkingId == parking.id,
                        onEdit = { onEditParking(parking.id) },
                        onDelete = { viewModel.requestDelete(parking) },
                        onToggle = { viewModel.toggleStatus(parking) },
                        onAdjust = { delta -> viewModel.adjustSpots(parking, delta) }
                    )
                }
            }

            SectionTitle("CLIENTES Y RESERVAS (${uiState.reservations.size})")
            if (uiState.reservations.isEmpty()) {
                WhiteCard {
                    Text(
                        "Ningún conductor ha reservado tus lugares aún.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        fontSize = 12.sp,
                        color = Slate400,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                uiState.reservations.forEach { reservation ->
                    ClientReservationRow(
                        reservation = reservation,
                        isBusy = uiState.busyReservationId == reservation.id,
                        onRelease = { viewModel.releaseClient(reservation) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Slate500,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun WhiteCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) { content() }
}

@Composable
private fun AdminParkingCard(
    parking: Parking,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
    onAdjust: (Int) -> Unit
) {
    WhiteCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Título y botones Editar / Eliminar
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    BillingTag(parking)
                    Text(parking.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                    Text(parking.reference, fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalIconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar publicación", modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalIconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Rose50, contentColor = Rose600)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar publicación", modifier = Modifier.size(16.dp))
                }
            }

            // Interruptor LIBRE / OCUPADO
            val open = parking.isOpen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (open) Emerald50 else Rose50)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (open) Emerald500 else Rose600)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (open) "DISPONIBLE EN MAPA" else "OCUPADO / CERRADO",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (open) Emerald800 else Rose800,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onToggle,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (open) Emerald600 else Rose600),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(if (open) "Marcar Ocupado" else "Abrir Lugar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Control rápido de lugares libres [-] X / Y [+]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Slate50)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lugares libres:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate500, modifier = Modifier.weight(1f))
                OutlinedIconButton(
                    onClick = { onAdjust(-1) },
                    enabled = !isBusy && parking.availableSpots > 0,
                    modifier = Modifier.size(34.dp)
                ) { Icon(Icons.Default.Remove, contentDescription = "Quitar lugar") }
                Box(Modifier.widthIn(min = 64.dp), contentAlignment = Alignment.Center) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${parking.availableSpots}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text(" / ${parking.totalSpots}", fontSize = 12.sp, color = Slate400)
                        }
                    }
                }
                OutlinedIconButton(
                    onClick = { onAdjust(1) },
                    enabled = !isBusy && parking.availableSpots < parking.totalSpots,
                    modifier = Modifier.size(34.dp)
                ) { Icon(Icons.Default.Add, contentDescription = "Agregar lugar") }
            }
        }
    }
}

@Composable
private fun ClientReservationRow(reservation: Reservation, isBusy: Boolean, onRelease: () -> Unit) {
    WhiteCard {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(reservation.carModel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        reservation.carPlate,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Slate100)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    "${reservation.clientName} • ${reservation.parkingTitle}",
                    fontSize = 11.sp,
                    color = Slate500
                )
                Text(
                    if (reservation.status == "ESTACIONADO") "Estacionado" else "En camino",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (reservation.status == "ESTACIONADO") Blue700 else Emerald600,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (reservation.status == "ESTACIONADO") Blue50 else Emerald100)
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                )
            }
            Button(
                onClick = onRelease,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue50, contentColor = Blue700),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Dar salida (+1)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
