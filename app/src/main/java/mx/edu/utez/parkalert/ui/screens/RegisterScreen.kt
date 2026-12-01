package mx.edu.utez.parkalert.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.UserRole
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.ScreenHeader
import mx.edu.utez.parkalert.ui.theme.Blue100
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Blue700
import mx.edu.utez.parkalert.ui.theme.Emerald100
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.viewmodels.AuthViewModel

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onRegisterSuccess: (UserSession) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    var role by rememberSaveable { mutableStateOf(UserRole.CLIENTE) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var carModel by rememberSaveable { mutableStateOf("") }
    var carPlate by rememberSaveable { mutableStateOf("") }
    var businessName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val isClient = role == UserRole.CLIENTE

    LaunchedEffect(uiState.loggedInSession) {
        uiState.loggedInSession?.let { session ->
            showMessage("Cuenta creada exitosamente")
            viewModel.consumeLoginSuccess()
            onRegisterSuccess(session)
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            showMessage(it)
            viewModel.clearError()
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader(
            title = "Crear cuenta",
            subtitle = "Regístrate como conductor o anfitrión",
            onBack = onNavigateBack
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = isClient,
                onClick = { role = UserRole.CLIENTE },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(activeContainerColor = Blue50, activeContentColor = Blue600)
            ) { Text("🚗 Cliente / Auto", fontWeight = FontWeight.Bold) }
            SegmentedButton(
                selected = !isClient,
                onClick = { role = UserRole.ADMIN },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(activeContainerColor = Emerald50, activeContentColor = Emerald600)
            ) { Text("🏠 Dueño Cochera", fontWeight = FontWeight.Bold) }
        }

        AppTextField(
            value = name,
            onValueChange = { name = it },
            label = "Nombre completo",
            placeholder = "Ej. Sofía Hernández",
            leadingIcon = Icons.Default.Person,
            capitalization = KeyboardCapitalization.Words
        )
        AppTextField(
            value = email,
            onValueChange = { email = it },
            label = "Correo",
            placeholder = "sofia@mail.com",
            leadingIcon = Icons.Default.Email,
            keyboardType = KeyboardType.Email
        )
        AppTextField(
            value = phone,
            onValueChange = { phone = it },
            label = "Teléfono",
            placeholder = "55-2345-6789",
            leadingIcon = Icons.Default.Phone,
            keyboardType = KeyboardType.Phone
        )

        if (isClient) {
            RoleDataBox(
                title = "DATOS DE TU VEHÍCULO",
                icon = Icons.Default.DirectionsCar,
                background = Blue50,
                border = Blue100,
                titleColor = Blue700
            ) {
                AppTextField(
                    value = carModel,
                    onValueChange = { carModel = it },
                    label = "Auto (Ej. Civic Gris)",
                    capitalization = KeyboardCapitalization.Words
                )
                AppTextField(
                    value = carPlate,
                    onValueChange = { carPlate = it.uppercase() },
                    label = "Placa (ABC-123)",
                    capitalization = KeyboardCapitalization.Characters
                )
            }
        } else {
            RoleDataBox(
                title = "DATOS DE TU ESTACIONAMIENTO",
                icon = Icons.Default.Warehouse,
                background = Emerald50,
                border = Emerald100,
                titleColor = Emerald800
            ) {
                AppTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = "Nombre (Ej. Cochera Privada Norte)",
                    capitalization = KeyboardCapitalization.Words
                )
            }
        }

        AppTextField(
            value = password,
            onValueChange = { password = it },
            label = "Contraseña",
            placeholder = "Mínimo 4 caracteres",
            leadingIcon = Icons.Default.Lock,
            isPassword = true
        )

        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            text = "Registrarme e ingresar",
            onClick = {
                viewModel.register(role, name, email, phone, password, carModel, carPlate, businessName)
            },
            containerColor = if (isClient) Blue600 else Emerald600,
            isLoading = uiState.isLoading
        )
    }
}

@Composable
private fun RoleDataBox(
    title: String,
    icon: ImageVector,
    background: Color,
    border: Color,
    titleColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = background,
        border = BorderStroke(1.dp, border)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = titleColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = titleColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}
