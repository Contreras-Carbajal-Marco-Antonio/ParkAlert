package mx.edu.utez.parkalert.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.ScreenHeader
import mx.edu.utez.parkalert.ui.theme.Blue100
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Blue700
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Slate700
import mx.edu.utez.parkalert.ui.viewmodels.ParkingFormViewModel
import java.util.Locale

private val billingOptions = listOf(
    BillingType.POR_HORA to "Por Hora",
    BillingType.TIEMPO_LIBRE to "Tiempo Libre",
    BillingType.GRATIS to "Gratis"
)

/** Formulario Publicar (CREATE) / Editar (UPDATE) estacionamiento. */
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

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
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
            subtitle = if (uiState.isEdit) "Actualiza tarifas o capacidad (UPDATE)" else "Nuevo registro en el servidor (CREATE)",
            onBack = onNavigateBack
        )

        // Sensor GPS para ubicar la cochera
        Surface(shape = RoundedCornerShape(18.dp), color = Blue50, border = BorderStroke(1.dp, Blue100)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, tint = Blue600, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Coordenadas GPS de cochera", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Blue700)
                    Text(
                        uiState.location?.let { String.format(Locale.US, "%.4f, %.4f", it.lat, it.lng) } ?: "Buscando...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Blue600
                    )
                }
                OutlinedButton(
                    onClick = viewModel::recalibrateGps,
                    enabled = !uiState.isLocating,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    if (uiState.isLocating) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Recalibrar GPS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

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
