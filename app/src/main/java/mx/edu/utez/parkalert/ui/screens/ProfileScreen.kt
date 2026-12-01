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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Rose600
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate50
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate800
import mx.edu.utez.parkalert.ui.theme.Slate900
import mx.edu.utez.parkalert.ui.viewmodels.ProfileViewModel

/** "Perfil": datos personales, vehículo (cliente) o negocio (anfitrión) y cerrar sesión. */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current
    val session = uiState.session

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
    }

    // Se reinician cuando cambian los datos guardados en la sesión
    var name by rememberSaveable(session.name) { mutableStateOf(session.name) }
    var phone by rememberSaveable(session.phone) { mutableStateOf(session.phone) }
    var carModel by rememberSaveable(session.carModel) { mutableStateOf(session.carModel) }
    var carPlate by rememberSaveable(session.carPlate) { mutableStateOf(session.carPlate) }
    var businessName by rememberSaveable(session.businessName) { mutableStateOf(session.businessName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Encabezado con inicial, nombre y correo
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Blue600),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    session.name.trim().firstOrNull()?.uppercase() ?: "?",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Mi Perfil", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(session.email, style = MaterialTheme.typography.bodySmall, color = Slate500)
            }
        }

        ProfileSection(title = "DATOS PERSONALES", icon = { Icon(Icons.Default.Person, null, tint = Blue600, modifier = Modifier.size(18.dp)) }) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Nombre completo",
                capitalization = KeyboardCapitalization.Words
            )
            AppTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Teléfono",
                leadingIcon = Icons.Default.Phone,
                keyboardType = KeyboardType.Phone
            )
        }

        if (session.isAdmin) {
            ProfileSection(title = "MI NEGOCIO", icon = { Icon(Icons.Default.Store, null, tint = Blue600, modifier = Modifier.size(18.dp)) }) {
                AppTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = "Nombre del estacionamiento / negocio",
                    capitalization = KeyboardCapitalization.Words
                )
            }
        } else {
            ProfileSection(title = "MI VEHÍCULO", icon = { Icon(Icons.Default.DirectionsCar, null, tint = Blue600, modifier = Modifier.size(18.dp)) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(
                        value = carModel,
                        onValueChange = { carModel = it },
                        label = "Modelo / Color",
                        capitalization = KeyboardCapitalization.Words,
                        modifier = Modifier.weight(1f)
                    )
                    AppTextField(
                        value = carPlate,
                        onValueChange = { carPlate = it.uppercase() },
                        label = "Placas",
                        capitalization = KeyboardCapitalization.Characters,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        PrimaryButton(
            text = "Guardar cambios",
            onClick = { viewModel.save(name, phone, carModel, carPlate, businessName) },
            containerColor = Slate900,
            isLoading = uiState.isSaving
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
            Text("Cerrar sesión", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileSection(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Blue50),
                    contentAlignment = Alignment.Center
                ) { icon() }
                Spacer(Modifier.width(8.dp))
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate800)
            }
            content()
        }
    }
}
