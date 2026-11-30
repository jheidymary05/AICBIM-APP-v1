package com.aicbim.aicbimclientes.presentation.screens.auth.forgot

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aicbim.aicbimclientes.presentation.components.aicFieldColors
import com.aicbim.aicbimclientes.presentation.components.aicTopAccent
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicStatusBarIcons
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTextDark
import com.aicbim.aicbimclientes.ui.theme.AicTextLight
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted

@Composable
fun ForgotPasswordScreen(
    viewModel: ForgotPasswordViewModel = viewModel(factory = ForgotPasswordViewModel.Factory),
    onBackToLogin: () -> Unit = {}
) {
    AicStatusBarIcons(darkIcons = true)

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, AicBackground, AicBorder)))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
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

                    if (state.isSent) {
                        Text("Revisa tu correo", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = AicTextDark)
                        Text(
                            "Te enviamos un enlace a ${state.email} para restablecer tu contraseña.",
                            fontSize = 13.sp,
                            color = AicTextMuted,
                            modifier = Modifier.padding(top = 8.dp, bottom = 22.dp)
                        )
                        Button(
                            onClick = onBackToLogin,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AicNavy)
                        ) {
                            Text("Volver a Iniciar Sesión", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Text("Recuperar Contraseña", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = AicTextDark)
                        Text(
                            "Ingresa tu correo y te enviaremos un enlace para restablecerla.",
                            fontSize = 13.sp,
                            color = AicTextMuted,
                            modifier = Modifier.padding(top = 4.dp, bottom = 22.dp)
                        )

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
                            Text("Ingresa un correo válido", color = AicCritical, fontSize = 10.5.sp)
                        }

                        Spacer(modifier = Modifier.height(26.dp))

                        Button(
                            onClick = viewModel::onSendClick,
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AicNavy)
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Text("ENVIAR ENLACE", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth()) {
                            Text("Volver a Iniciar Sesión", color = AicTealDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}