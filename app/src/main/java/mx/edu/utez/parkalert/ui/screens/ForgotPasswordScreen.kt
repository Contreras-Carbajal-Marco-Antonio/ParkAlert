package mx.edu.utez.parkalert.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.utez.parkalert.ui.components.AppTextField
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.PrimaryButton
import mx.edu.utez.parkalert.ui.components.ScreenHeader
import mx.edu.utez.parkalert.ui.theme.Blue50
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Emerald50
import mx.edu.utez.parkalert.ui.theme.Emerald500
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.viewmodels.RecoveryViewModel

/** Recuperar contraseña en 3 pasos: correo -> código de 4 dígitos -> nueva contraseña. */
@Composable
fun ForgotPasswordScreen(
    viewModel: RecoveryViewModel,
    onNavigateBack: () -> Unit,
    onCompleted: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showMessage = LocalMessenger.current

    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            showMessage(it)
            viewModel.clearError()
        }
    }
    LaunchedEffect(uiState.completed) {
        if (uiState.completed) {
            showMessage("Contraseña restablecida. Ya puedes iniciar sesión.")
            viewModel.restart()
            onCompleted()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = "Recuperar acceso",
            subtitle = "Paso ${uiState.step} de 3",
            onBack = onNavigateBack
        )

        // Barra de progreso
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..3).forEach { step ->
                val color = when {
                    uiState.step < step -> Slate200
                    step == 3 -> Emerald500
                    else -> Blue600
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }

        when (uiState.step) {
            1 -> {
                StepIcon(Icons.Default.Key, Blue50, Blue600)
                StepTitle(
                    "Ingresa tu correo registrado",
                    "Te enviaremos un código de verificación de 4 dígitos para restablecer tu contraseña."
                )
                AppTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Correo electrónico",
                    keyboardType = KeyboardType.Email
                )
                PrimaryButton(
                    text = "Enviar código de verificación",
                    onClick = { viewModel.sendCode(email) },
                    isLoading = uiState.isLoading
                )
            }

            2 -> {
                // Aviso: el código llegó por correo (SMTP)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Blue50,
                    border = BorderStroke(1.dp, Blue600.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = Blue600)
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(
                                uiState.sentMessage ?: "Te enviamos un código a ${uiState.email}",
                                color = Blue600,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Revisa tu bandeja de entrada y la carpeta de spam. Vence en 15 minutos.",
                                color = Slate500,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                StepTitle("Verifica tu identidad", "Escribe el código de 4 dígitos enviado a ${uiState.email}")
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isDigit).take(4) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = 12.sp,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryButton(
                    text = "Validar código",
                    onClick = { viewModel.verifyCode(code) },
                    isLoading = uiState.isLoading
                )
                TextButton(
                    onClick = viewModel::resendCode,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("¿No te llegó? Reenviar código", fontWeight = FontWeight.SemiBold)
                }
            }

            else -> {
                StepIcon(Icons.Default.VerifiedUser, Emerald50, Emerald600)
                StepTitle("Crea tu nueva contraseña", "Actualiza tus credenciales de acceso de forma segura.")
                AppTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = "Nueva contraseña",
                    isPassword = true
                )
                AppTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = "Confirmar contraseña",
                    isPassword = true
                )
                PrimaryButton(
                    text = "Guardar nueva contraseña",
                    onClick = { viewModel.resetPassword(newPassword, confirmPassword) },
                    containerColor = Emerald600,
                    isLoading = uiState.isLoading
                )
            }
        }
    }
}

@Composable
private fun StepIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, background: Color, tint: Color) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint)
    }
}

@Composable
private fun StepTitle(title: String, description: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(description, style = MaterialTheme.typography.bodySmall, color = Slate500)
    }
}
