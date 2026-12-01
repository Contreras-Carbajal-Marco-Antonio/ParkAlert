package mx.edu.utez.parkalert.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.LocationPickerDialog
import mx.edu.utez.parkalert.ui.components.LocationPreview
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.ScreenHeader
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Slate700
import mx.edu.utez.parkalert.ui.viewmodels.ParkingFormViewModel

private val billingOptions = listOf(
    BillingType.POR_HORA to "Por Hora",
    BillingType.TIEMPO_LIBRE to "Tiempo Libre",
    BillingType.GRATIS to "Gratis"
)

/** Formulario para publicar o editar un estacionamiento; la ubicación se elige con un pin en el mapa. */
@Composable
fun ParkingFormScreen(
    viewModel: ParkingFormViewModel,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
    }
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) {
            viewModel.savedHandled()
            onSaved()
        }
    }

    // Permiso de ubicación para proponer el punto inicial del pin
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.proposeCurrentLocation() }
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!permissionAsked) {
            permissionAsked = true
            locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    var showPicker by rememberSaveable { mutableStateOf(false) }
    if (showPicker) {
        LocationPickerDialog(
            initial = remember { viewModel.pickerStartPoint() },
            onLocateMe = viewModel::currentLocation,
            onConfirm = { point ->
                viewModel.onLocationPicked(point)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            title = if (uiState.isEdit) "Editar Estacionamiento" else "Publicar Estacionamiento",
            subtitle = if (uiState.isEdit) "Actualiza tarifas, capacidad o ubicación" else "Llena los datos y marca la ubicación en el mapa",
            onBack = onNavigateBack
        )

        AppTextField(
            value = uiState.title,
            onValueChange = viewModel::onTitleChange,
            label = "Nombre del estacionamiento / cochera",
            placeholder = "Ej. Cochera Privada Av. Central",
            capitalization = KeyboardCapitalization.Words
        )

        Column {
            Text("Modalidad de cobro", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Slate700)
            Spacer(Modifier.size(6.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                billingOptions.forEachIndexed { index, (type, label) ->
                    val isFree = type == BillingType.GRATIS
                    SegmentedButton(
                        selected = uiState.billingType == type,
                        onClick = { viewModel.onBillingTypeChange(type) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = billingOptions.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = if (isFree) Emerald50 else Blue50,
                            activeContentColor = if (isFree) Emerald600 else Blue600
                        ),
                        icon = {}
                    ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTextField(
                value = uiState.spots,
                onValueChange = viewModel::onSpotsChange,
                label = "Lugares totales",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            AppTextField(
                value = uiState.price,
                onValueChange = viewModel::onPriceChange,
                label = when (uiState.billingType) {
                    BillingType.POR_HORA -> "Precio / Hora ($)"
                    BillingType.TIEMPO_LIBRE -> "Tarifa Única ($)"
                    else -> "Costo ($ MXN)"
                },
                keyboardType = KeyboardType.Decimal,
                readOnly = uiState.billingType == BillingType.GRATIS,
                modifier = Modifier.weight(1f)
            )
        }

        Column {
            Text("Ubicación", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Slate700)
            Spacer(Modifier.size(6.dp))
            LocationPreview(location = uiState.location, onClick = { showPicker = true })
        }

        AppTextField(
            value = uiState.reference,
            onValueChange = viewModel::onReferenceChange,
            label = "Referencia visual / Horario / Seguridad",
            placeholder = "Ej. Portón negro, techado, vigilancia hasta las 10 PM.",
            singleLine = false,
            minLines = 2,
            capitalization = KeyboardCapitalization.Sentences
        )

        PrimaryButton(
            text = if (uiState.isEdit) "Guardar cambios" else "Publicar estacionamiento",
            onClick = viewModel::save,
            containerColor = Emerald600,
            isLoading = uiState.isSaving
        )
    }
}
