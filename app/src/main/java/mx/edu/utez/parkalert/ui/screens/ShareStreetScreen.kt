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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.ScreenHeader
import mx.edu.utez.parkalert.ui.theme.Emerald100
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.theme.Slate700
import mx.edu.utez.parkalert.ui.viewmodels.ShareStreetViewModel
import java.util.Locale

private val leaveOptions = listOf(
    "Libre ahora" to "Salgo en este momento (Libre ahora)",
    "En 3 min" to "En 3 minutos",
    "En 5 min" to "En 5 minutos"
)

/** "Liberar lugar en calle": publica un espacio gratuito usando el GPS. */
@Composable
fun ShareStreetScreen(
    viewModel: ShareStreetViewModel,
    onNavigateBack: () -> Unit,
    onPublished: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    var title by rememberSaveable { mutableStateOf("") }
    var leaveOption by rememberSaveable { mutableStateOf(leaveOptions.first().first) }
    var reference by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
    }
    LaunchedEffect(uiState.published) {
        if (uiState.published) {
            viewModel.publishedHandled()
            onPublished()
        }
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
            title = "Liberar lugar en calle",
            subtitle = "Ayuda a otros conductores en tiempo real",
            onBack = onNavigateBack
        )

        // Confirmación GPS
        Surface(shape = RoundedCornerShape(18.dp), color = Emerald50, border = BorderStroke(1.dp, Emerald100)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Emerald600),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (uiState.isUsingGps) "Ubicación GPS capturada" else "Ubicación aproximada (sin GPS)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Emerald800
                    )
                    Text(
                        uiState.location?.let { String.format(Locale.US, "%.4f, %.4f", it.lat, it.lng) } ?: "Buscando...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Emerald600
                    )
                }
                if (uiState.isLocating) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Emerald600)
                } else {
                    IconButton(onClick = viewModel::locate) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar GPS", tint = Emerald600)
                    }
                }
            }
        }

        AppTextField(
            value = title,
            onValueChange = { title = it },
            label = "Calle o punto de referencia",
            placeholder = "Ej. Av. Hidalgo frente a café",
            capitalization = KeyboardCapitalization.Sentences
        )

        Column {
            Text("¿En cuánto tiempo sales?", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Slate700)
            leaveOptions.forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = leaveOption == value,
                            onClick = { leaveOption = value },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = leaveOption == value,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = Emerald600)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontSize = 14.sp)
                }
            }
        }

        AppTextField(
            value = reference,
            onValueChange = { reference = it },
            label = "Señas de tu auto para ubicarte",
            placeholder = "Ej. Auto ${session.carModel.ifBlank { "sedán" }}, intermitentes encendidas.",
            singleLine = false,
            minLines = 2,
            capitalization = KeyboardCapitalization.Sentences
        )

        PrimaryButton(
            text = "Publicar espacio gratuito en el mapa",
            onClick = { viewModel.publish(title, leaveOption, reference) },
            containerColor = Emerald600,
            isLoading = uiState.isPublishing,
            enabled = uiState.location != null
        )
    }
}
