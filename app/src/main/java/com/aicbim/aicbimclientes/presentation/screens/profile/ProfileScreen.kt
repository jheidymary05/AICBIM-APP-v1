package com.aicbim.aicbimclientes.presentation.screens.profile

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.data.mapper.ClientPortalMappers
import com.aicbim.aicbimclientes.di.AppContainer
import com.aicbim.aicbimclientes.domain.model.NotificacionCliente
import com.aicbim.aicbimclientes.domain.model.PortalResult
import com.aicbim.aicbimclientes.presentation.components.AicBrandGradient
import com.aicbim.aicbimclientes.presentation.components.AicScreenHeader
import com.aicbim.aicbimclientes.presentation.components.aicFieldColors
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicBorderStrong
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTextLight
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onOpenPublicacion: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun readMeta(): Map<String, String> {
        val meta = SupabaseClient.client.auth.currentUserOrNull()?.userMetadata
        fun field(key: String) = meta?.get(key)?.toString()?.replace("\"", "")?.trim()
            ?.takeIf { it.isNotBlank() && it != "null" } ?: ""
        return mapOf(
            "client_type" to (field("client_type").ifBlank { "empresa" }),
            "full_name" to field("full_name"),
            "company" to field("company"),
            "document_number" to field("document_number"),
            "phone" to field("phone")
        )
    }

    var meta by remember { mutableStateOf(readMeta()) }
    val email = SupabaseClient.client.auth.currentUserOrNull()?.email ?: ""
    val isEmpresa = meta["client_type"] == "empresa"

    var isEditing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var notificaciones by remember { mutableStateOf<List<NotificacionCliente>>(emptyList()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            when (val result = AppContainer.clientPortalRepository.getNotificaciones()) {
                is PortalResult.Success -> withContext(Dispatchers.Main) { notificaciones = result.value }
                else -> Unit
            }
        }
    }

    fun markRead(id: String) {
        scope.launch(Dispatchers.IO) {
            AppContainer.clientPortalRepository.markNotificacionLeida(id)
            withContext(Dispatchers.Main) {
                notificaciones = notificaciones.map {
                    if (it.id == id) it.copy(leidaEn = it.leidaEn ?: Instant.now().toString()) else it
                }
            }
        }
    }

    var fullNameEdit by remember(isEditing) { mutableStateOf(meta["full_name"] ?: "") }
    var companyEdit by remember(isEditing) { mutableStateOf(meta["company"] ?: "") }
    var documentEdit by remember(isEditing) { mutableStateOf(meta["document_number"] ?: "") }
    var phoneEdit by remember(isEditing) { mutableStateOf(meta["phone"] ?: "") }

    val displayName = if (isEmpresa && meta["company"]!!.isNotBlank()) meta["company"]!! else meta["full_name"]!!.ifBlank { "Cliente AIC BIM" }

    fun saveProfile() {
        val docLabel = if (isEmpresa) "RUC" else "DNI"
        val docLen = if (isEmpresa) 11 else 8
        if (fullNameEdit.isBlank()) {
            Toast.makeText(context, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show()
            return
        }
        if (isEmpresa && companyEdit.isBlank()) {
            Toast.makeText(context, "Ingresa el nombre de la empresa", Toast.LENGTH_SHORT).show()
            return
        }
        if (documentEdit.isNotBlank() && (documentEdit.length != docLen || !documentEdit.all { it.isDigit() })) {
            Toast.makeText(context, "El $docLabel debe tener $docLen dígitos numéricos", Toast.LENGTH_SHORT).show()
            return
        }

        isSaving = true
        scope.launch(Dispatchers.IO) {
            try {
                SupabaseClient.client.auth.updateUser {
                    data = buildJsonObject {
                        put("client_type", meta["client_type"])
                        put("full_name", fullNameEdit.trim())
                        if (isEmpresa) put("company", companyEdit.trim())
                        put("document_number", documentEdit.trim())
                        put("phone", phoneEdit.trim())
                    }
                }
                withContext(Dispatchers.Main) {
                    meta = readMeta()
                    isEditing = false
                    isSaving = false
                    Toast.makeText(context, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isSaving = false
                    Toast.makeText(context, "No se pudo actualizar el perfil", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(AicBrandGradient))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AicScreenHeader(title = "Mi Perfil", subtitle = "Cuenta del cliente")

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(AicBackground)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AicSurface),
                    elevation = CardDefaults.cardElevation(2.dp),
                    border = BorderStroke(1.dp, AicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(48.dp).background(AicNavy, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(displayName.take(1).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AicNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(email, fontSize = 12.sp, color = AicTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (!isEditing) {
                                IconButton(onClick = { isEditing = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar perfil", tint = AicTeal)
                                }
                            }
                        }

                        if (isEditing) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Text(if (isEmpresa) "Nombre del representante" else "Nombre completo", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                            OutlinedTextField(
                                value = fullNameEdit,
                                onValueChange = { fullNameEdit = it },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = aicFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (isEmpresa) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Empresa", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                                OutlinedTextField(
                                    value = companyEdit,
                                    onValueChange = { companyEdit = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = aicFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(if (isEmpresa) "RUC" else "DNI", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                            OutlinedTextField(
                                value = documentEdit,
                                onValueChange = { if (it.length <= 11) documentEdit = it.filter { c -> c.isDigit() } },
                                placeholder = { Text(if (isEmpresa) "11 dígitos" else "8 dígitos") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = aicFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Teléfono", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                            OutlinedTextField(
                                value = phoneEdit,
                                onValueChange = { phoneEdit = it },
                                placeholder = { Text("+51 9XX XXX XXX") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = aicFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { isEditing = false },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Cancelar")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = { saveProfile() },
                                    enabled = !isSaving,
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AicNavy)
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Guardar", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        } else if (meta["document_number"]!!.isNotBlank() || meta["phone"]!!.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            if (meta["document_number"]!!.isNotBlank()) {
                                Text("${if (isEmpresa) "RUC" else "DNI"}: ${meta["document_number"]}", fontSize = 12.sp, color = AicTextMuted)
                            }
                            if (meta["phone"]!!.isNotBlank()) {
                                Text("Tel: ${meta["phone"]}", fontSize = 12.sp, color = AicTextMuted)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text("Notificaciones", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AicSurface),
                    elevation = CardDefaults.cardElevation(2.dp),
                    border = BorderStroke(1.dp, AicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (notificaciones.isEmpty()) {
                            Text("No tienes notificaciones nuevas.", fontSize = 12.sp, color = AicTextMuted)
                        } else {
                            notificaciones.take(5).forEach { notificacion ->
                                val publicationId = ClientPortalMappers.publicationId(notificacion.deepLink)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            markRead(notificacion.id)
                                            publicationId?.let(onOpenPublicacion)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(if (notificacion.leida) AicBorderStrong else AicTeal, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(notificacion.titulo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                                        Text(
                                            notificacion.mensaje ?: notificacion.evento ?: "",
                                            fontSize = 11.sp,
                                            color = AicTextMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(color = AicBackground, thickness = 1.dp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            try {
                                AppContainer.authRepository.signOut()
                            } finally {
                                onLogout()
                            }
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AicCritical),
                    border = BorderStroke(1.dp, AicCritical.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cerrar Sesión", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}