package com.aicbim.aicbimclientes.presentation.screens.auth.register

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicbim.aicbimclientes.R
import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.di.AppContainer
import com.aicbim.aicbimclientes.presentation.components.aicFieldColors
import com.aicbim.aicbimclientes.presentation.components.aicTopAccent
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicStatusBarIcons
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTextDark
import com.aicbim.aicbimclientes.ui.theme.AicTextLight
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextAlign
import com.aicbim.aicbimclientes.ui.theme.AicTealSoft

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit = {}
) {
    AicStatusBarIcons(darkIcons = true)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var clientType by remember { mutableStateOf("empresa") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Estados independientes para ver contraseñas
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White, AicBackground, AicBorder)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo AIC BIM",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(200.dp)
                    .height(90.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = AicSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.dp, AicBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aicTopAccent()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = "Crear Cuenta",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = AicTextDark
                    )

                    Text(
                        text = "Regístrate para gestionar proyectos BIM",
                        fontSize = 13.sp,
                        color = AicTextMuted,
                        modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
                    )

                    // Nombre Completo
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = aicFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Correo Corporativo
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim() },
                        label = { Text("Correo corporativo") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = aicFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tipo de cliente
                    Text("Tipo de Cuenta", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("empresa" to "Empresa", "natural" to "Persona Natural").forEach { (value, label) ->
                            val isSelected = clientType == value
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) AicTealSoft else AicSurface,
                                border = BorderStroke(1.dp, if (isSelected) AicTealDeep else AicBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (value == "empresa") 6.dp else 0.dp)
                                    .clickable { clientType = value }
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) AicTealDeep else AicTextMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Empresa (solo si es cuenta empresa)
                    if (clientType == "empresa") {
                        OutlinedTextField(
                            value = company,
                            onValueChange = { company = it },
                            label = { Text("Empresa o Entidad") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = aicFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Contraseña (con icono de visibilidad)
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña") },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    painter = painterResource(
                                        id = if (passwordVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off
                                    ),
                                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Ver contraseña",
                                    tint = if (passwordVisible) AicTeal else AicTextLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = aicFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Confirmar Contraseña (con icono de visibilidad)
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirmar contraseña") },
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    painter = painterResource(
                                        id = if (confirmPasswordVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off
                                    ),
                                    contentDescription = if (confirmPasswordVisible) "Ocultar confirmación" else "Ver confirmación",
                                    tint = if (confirmPasswordVisible) AicTeal else AicTextLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = aicFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Botón de Registro
                    Button(
                        onClick = {
                            when {
                                fullName.isBlank() || email.isBlank() || password.isBlank() -> {
                                    Toast.makeText(context, "Completa todos los campos obligatorios", Toast.LENGTH_SHORT).show()
                                }
                                password.length < 6 -> {
                                    Toast.makeText(context, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
                                }
                                password != confirmPassword -> {
                                    Toast.makeText(context, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                                }
                                 else -> {
                                     isLoading = true
                                     scope.launch(Dispatchers.IO) {
                                         try {
                                            SupabaseClient.client.auth.signUpWith(Email) {
                                                this.email = email
                                                this.password = password
                                                data = buildJsonObject {
                                                    put("full_name", fullName)
                                                    put("client_type", clientType)
                                                    if (clientType == "empresa") put("company", company)
                                                }
                                            }
                                            AppContainer.clientPortalRepository.ensureClient(
                                                nombre = if (clientType == "empresa" && company.isNotBlank()) company.trim() else fullName.trim(),
                                                tipo = clientType,
                                                email = email.trim()
                                            )
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "¡Registro enviado con éxito!", Toast.LENGTH_LONG).show()
                                                onNavigateToLogin()
                                            }
                                        } catch (e: Throwable) {
                                            Log.e("AIC_REGISTER", "Fallo al registrar", e)
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Error: ${e.localizedMessage ?: "No se pudo conectar"}", Toast.LENGTH_LONG).show()
                                            }
                                        } finally {
                                            withContext(Dispatchers.Main) {
                                                isLoading = false
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AicNavy)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "REGISTRARME",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onNavigateToLogin) {
                Text(
                    text = "¿Ya tienes una cuenta? ",
                    color = AicTextMuted,
                    fontSize = 13.5.sp
                )
                Text(
                    text = "Inicia sesión aquí",
                    color = AicTealDeep,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RegisterScreenPreview() {
    RegisterScreen()
}