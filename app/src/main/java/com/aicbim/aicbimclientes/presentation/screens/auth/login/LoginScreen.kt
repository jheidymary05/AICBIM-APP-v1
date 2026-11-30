package com.aicbim.aicbimclientes.presentation.screens.auth.login

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicbim.aicbimclientes.R
import com.aicbim.aicbimclientes.presentation.components.aicFieldColors
import com.aicbim.aicbimclientes.presentation.components.aicTopAccent
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicStatusBarIcons
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTextDark
import com.aicbim.aicbimclientes.ui.theme.AicTextLight
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted

@Composable
fun LoginScreen(
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
    onNavigateToRegister: () -> Unit = {},
    onNavigateToForgotPassword: () -> Unit = {},
    onLoginSuccess: () -> Unit = {}
) {
    AicStatusBarIcons(darkIcons = true)

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) {
            Toast.makeText(context, "¡Bienvenido!", Toast.LENGTH_SHORT).show()
            onLoginSuccess()
            viewModel.consumeAuthenticatedFlag()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    var passwordVisible by remember { mutableStateOf(false) }
    var isLogoPressed by remember { mutableStateOf(false) }

    val breathingScale by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.98f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse)
    )

    val tapScale by animateFloatAsState(
        targetValue = if (isLogoPressed) 0.90f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, AicBackground, AicBorder)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .graphicsLayer {
                        scaleX = breathingScale * tapScale
                        scaleY = breathingScale * tapScale
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isLogoPressed = !isLogoPressed }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.width(300.dp).height(170.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = AicSurface),
                elevation = CardDefaults.cardElevation(6.dp),
                border = BorderStroke(1.dp, AicBorder)
            ) {
                Column(
                    modifier = Modifier
                        .aicTopAccent()
                        .padding(horizontal = 22.dp, vertical = 26.dp)
                ) {
                    Text("Iniciar Sesión", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = AicTextDark)
                    Text("Plataforma de Control", fontSize = 13.sp, color = AicTextMuted, modifier = Modifier.padding(top = 4.dp, bottom = 22.dp))

                    Text("Correo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        placeholder = { Text("ejemplo@aicbim.com", color = AicTextLight) },
                        isError = state.emailError,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = aicFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.emailError) {
                        Text("Email inválido", color = AicCritical, fontSize = 10.5.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Contraseña", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        placeholder = { Text("••••••••", color = AicTextLight) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                                    tint = if (passwordVisible) AicTeal else AicTextLight
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = state.passwordError,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = aicFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.passwordError) {
                        Text("Mínimo 6 caracteres", color = AicCritical, fontSize = 10.5.sp)
                    }

                    TextButton(
                        onClick = onNavigateToForgotPassword,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("¿Olvidaste tu contraseña?", color = AicTealDeep, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = viewModel::onLoginClick,
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AicNavy)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Text("INGRESAR", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            TextButton(onClick = onNavigateToRegister) {
                Text("¿No tienes cuenta? ", color = AicTextMuted)
                Text("Regístrate", color = AicTealDeep, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Preview
@Composable
fun LoginScreenPreview() {
    LoginScreen()
}