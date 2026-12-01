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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.data.local.UserRole
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald500
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Slate100
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate900
import mx.edu.utez.parkalert.ui.viewmodels.AuthViewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    onLoginSuccess: (UserSession) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    var selectedRole by rememberSaveable { mutableStateOf(UserRole.CLIENTE) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val isClient = selectedRole == UserRole.CLIENTE

    LaunchedEffect(uiState.loggedInSession) {
        uiState.loggedInSession?.let { session ->
            showMessage("¡Bienvenido, ${session.name}!")
            viewModel.consumeLoginSuccess()
            onLoginSuccess(session)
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
            .padding(24.dp)
    ) {
        // Logo y bienvenida
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Blue600, Emerald500))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.LocalParking, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    buildAnnotatedString {
                        append("Park")
                        withStyle(SpanStyle(color = Blue600)) { append("Alert") }
                    },
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate900
                )
                Text(
                    "Estacionamiento inteligente en tiempo real",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        AppTextField(
            value = email,
            onValueChange = { email = it },
            label = "Correo electrónico",
            placeholder = "usuario@correo.com",
            leadingIcon = Icons.Default.Email,
            keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = password,
            onValueChange = { password = it },
            label = "Contraseña",
            leadingIcon = Icons.Default.Lock,
            isPassword = true
        )
        TextButton(onClick = onForgotPassword, modifier = Modifier.align(Alignment.End)) {
            Text("¿Olvidaste tu contraseña?", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            text = "Iniciar sesión como ${if (isClient) "Cliente" else "Administrador"}",
            onClick = { viewModel.login(email, password) },
            containerColor = if (isClient) Blue600 else Emerald600,
            isLoading = uiState.isLoading
        )

        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = Slate100)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("¿Aún no tienes cuenta?", style = MaterialTheme.typography.bodySmall, color = Slate500)
            TextButton(onClick = onNavigateToRegister) {
                Text("Crear cuenta nueva", fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(50))
                .background(Slate100)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Emerald500)
            )
            Spacer(Modifier.width(6.dp))
            Text("Conectado a ParkAlert API", fontSize = 11.sp, color = Slate500)
        }
    }
}

@Composable
private fun RoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    accentBackground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) accentBackground else Color.White),
        border = BorderStroke(2.dp, if (selected) accent else Slate200)
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) accent else Slate100),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) Color.White else Slate500, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Slate900)
            Text(subtitle, fontSize = 11.sp, color = Slate500, lineHeight = 13.sp)
        }
    }
}
