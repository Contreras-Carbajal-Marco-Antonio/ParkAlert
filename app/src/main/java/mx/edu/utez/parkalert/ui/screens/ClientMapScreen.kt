package mx.edu.utez.parkalert.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.ui.components.BillingTag
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.MovementDetector
import mx.edu.utez.parkalert.ui.components.ParkingCard
import mx.edu.utez.parkalert.ui.components.ParkingMapView
import mx.edu.utez.parkalert.ui.components.formatDistance
import mx.edu.utez.parkalert.ui.components.freshnessLabel
import mx.edu.utez.parkalert.ui.theme.Amber50
import mx.edu.utez.parkalert.ui.theme.Amber700
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.theme.Slate100
import mx.edu.utez.parkalert.ui.theme.Slate400
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate900
import mx.edu.utez.parkalert.ui.viewmodels.ClientMapViewModel
import mx.edu.utez.parkalert.ui.viewmodels.ParkingFilter
import mx.edu.utez.parkalert.ui.viewmodels.ViewMode

/** Pantalla "Explorar" del cliente: mapa o lista de lugares disponibles. */
@Composable
fun ClientMapScreen(
    viewModel: ClientMapViewModel,
    onParkingClick: (Long) -> Unit,
    onShareStreet: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    // Permisos de GPS y notificaciones: al responder (aceptar o no) se cargan los lugares
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refresh()
        viewModel.startLocationUpdates()
    }

    // Se pide el permiso solo la primera vez; al regresar a la pantalla solo se actualiza
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!permissionAsked) {
            permissionAsked = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    // Para avisar cuando haya lugares libres cerca
                    Manifest.permission.POST_NOTIFICATIONS
                )
            )
        } else {
            viewModel.refresh()
        }
    }
    // Ubicación en tiempo real solo mientras la pantalla está visible (ahorra batería)
    LifecycleStartEffect(viewModel) {
        viewModel.startLocationUpdates()
        onStopOrDispose { viewModel.stopLocationUpdates() }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            showMessage(it)
            viewModel.errorShown()
        }
    }

    // Sensor ACELERÓMETRO: detecta cuando el conductor empieza a caminar
    MovementDetector { viewModel.onMovementDetected() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate100)
    ) {
        // Encabezado: buscador, cambio Mapa/Lista y filtros
        Column(
            modifier = Modifier
                .background(Color.White)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = uiState.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = { Text("Buscar calle, facultad o cochera...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        unfocusedContainerColor = Slate100,
                        focusedContainerColor = Slate100
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = viewModel::toggleViewMode,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    val isMap = uiState.viewMode == ViewMode.MAP
                    Icon(
                        if (isMap) Icons.AutoMirrored.Filled.List else Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isMap) "Lista" else "Mapa", fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterOption("Todos (${uiState.availableCount})", uiState.filter == ParkingFilter.ALL, Blue600) {
                    viewModel.setFilter(ParkingFilter.ALL)
                }
                FilterOption("Calle Gratis", uiState.filter == ParkingFilter.GRATIS, Emerald600) {
                    viewModel.setFilter(ParkingFilter.GRATIS)
                }
                FilterOption("Cocheras", uiState.filter == ParkingFilter.PRIVADO, Blue600) {
                    viewModel.setFilter(ParkingFilter.PRIVADO)
                }
                // Simulación manual del acelerómetro (útil en el emulador)
                FilterChip(
                    selected = false,
                    onClick = viewModel::onMovementDetected,
                    label = { Text("Sensor Mov.", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Amber50,
                        labelColor = Amber700,
                        iconColor = Amber700
                    ),
                    border = BorderStroke(1.dp, Amber700.copy(alpha = 0.3f))
                )
            }
        }

        if (uiState.isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Blue600)
        }

        // Alerta inteligente disparada por el acelerómetro
        AnimatedVisibility(visible = uiState.movementDetected) {
            MovementBanner(
                onPublish = {
                    viewModel.dismissMovement()
                    onShareStreet()
                },
                onDismiss = viewModel::dismissMovement
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.viewMode == ViewMode.MAP) {
                ParkingMapView(
                    parkings = uiState.parkings,
                    userLocation = uiState.location,
                    selectedId = uiState.selected?.id,
                    focusedId = uiState.focusedId,
                    recenterRequest = uiState.recenterRequest,
                    onParkingClick = viewModel::select,
                    modifier = Modifier.fillMaxSize()
                )
                GpsBadge(
                    usingGps = uiState.isUsingGps,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
                SmallFloatingActionButton(
                    onClick = viewModel::refresh,
                    containerColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Centrar en mi ubicación y actualizar", tint = Blue600)
                }

                val selected = uiState.selected
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    if (selected != null) {
                        SelectedParkingCard(selected, onDetails = { onParkingClick(selected.id) })
                    } else if (!uiState.isRefreshing) {
                        EmptyCard("No hay espacios disponibles con ese filtro.")
                    }
                }
            } else {
                if (uiState.parkings.isEmpty() && !uiState.isRefreshing) {
                    Box(Modifier.padding(14.dp)) { EmptyCard("No hay espacios disponibles con ese filtro.") }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.parkings, key = { it.id }) { parking ->
                            ParkingCard(parking = parking, onClick = { onParkingClick(parking.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterOption(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color,
            selectedLabelColor = Color.White,
            containerColor = Slate100,
            labelColor = Slate500
        ),
        border = null
    )
}

@Composable
private fun MovementBanner(onPublish: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Blue600, Emerald600)))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("¡Movimiento detectado!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("¿Vas a desocupar tu cajón?", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
        }
        Button(
            onClick = onPublish,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Blue600),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp)
        ) { Text("Publicar", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
        }
    }
}

@Composable
private fun GpsBadge(usingGps: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (usingGps) Emerald600 else Amber700)
        )
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(12.dp), tint = Slate500)
        Spacer(Modifier.width(4.dp))
        Text(
            if (usingGps) "GPS Activo" else "Ubicación aproximada",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Slate900
        )
    }
}

/** Tarjeta inferior con el lugar seleccionado (o el más cercano). */
@Composable
private fun SelectedParkingCard(parking: Parking, onDetails: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    BillingTag(parking)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        parking.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "A ${formatDistance(parking.distanceMeters)} • ${parking.freshnessLabel()}",
                        fontSize = 11.sp,
                        color = Slate400
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Emerald50)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("${parking.availableSpots}/${parking.totalSpots}", fontWeight = FontWeight.ExtraBold, color = Emerald800)
                    Text("libres", fontSize = 10.sp, color = Emerald800)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDetails,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Slate900)
            ) {
                Text("Ver detalles y reservar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            fontSize = 12.sp,
            color = Slate500
        )
    }
}
