package com.aicbim.aicbimclientes.presentation.screens.quotes

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aicbim.aicbimclientes.data.mapper.ClientPortalMappers
import com.aicbim.aicbimclientes.domain.model.Publicacion
import com.aicbim.aicbimclientes.domain.model.PublicacionArchivo
import com.aicbim.aicbimclientes.domain.model.SolicitudServicio
import com.aicbim.aicbimclientes.presentation.components.AicBrandGradient
import com.aicbim.aicbimclientes.presentation.components.AicScreenHeader
import com.aicbim.aicbimclientes.presentation.components.aicFieldColors
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicCriticalBg
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicSuccess
import com.aicbim.aicbimclientes.ui.theme.AicSuccessBg
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicSurfaceSubtle
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTealSoft
import com.aicbim.aicbimclientes.ui.theme.AicTextLight
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted
import com.aicbim.aicbimclientes.ui.theme.AicWarning
import com.aicbim.aicbimclientes.ui.theme.AicWarningBg
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.foundation.layout.WindowInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotesScreen(
    initialPublicacionId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: QuotesViewModel = viewModel(factory = QuotesViewModel.Factory)
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRequestDialog by remember { mutableStateOf(false) }
    var selectedPublicacion by remember { mutableStateOf<Publicacion?>(null) }
    var pendingDownload by remember { mutableStateOf<PublicacionArchivo?>(null) }

    val downloadPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingDownload?.let { archivo ->
            if (granted) viewModel.descargar(archivo)
        }
        pendingDownload = null
    }

    fun requestDownload(archivo: PublicacionArchivo) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingDownload = archivo
            downloadPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.descargar(archivo)
        }
    }

    LaunchedEffect(Unit) { viewModel.load() }

    LaunchedEffect(initialPublicacionId, state.isLoading, state.publicaciones) {
        if (initialPublicacionId.isNullOrBlank() || state.isLoading) return@LaunchedEffect
        val publicacion = state.publicaciones.firstOrNull { it.id == initialPublicacionId }
        if (publicacion == null) viewModel.notifyDeepLinkMissing() else selectedPublicacion = publicacion
        onDeepLinkConsumed()
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeError()
        }
    }

    LaunchedEffect(state.successMessage) {
        state.successMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            if (it.startsWith("Cotización")) selectedPublicacion = null
            viewModel.consumeSuccess()
        }
    }

    LaunchedEffect(state.download) {
        state.download?.let {
            startDownload(context, it.url, it.nombre)
            viewModel.consumeDownload()
        }
    }

    Scaffold(
        containerColor = AicNavy,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showRequestDialog = true },
                containerColor = AicNavy,
                contentColor = Color.White,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("+", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nueva Cotización", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(AicBrandGradient))
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AicScreenHeader(title = "Mis Cotizaciones", subtitle = "Solicitudes de servicio")

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(AicBackground)
                ) {
                    when {
                        state.isLoading -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AicTealDeep, strokeWidth = 2.5.dp)
                        }
                        state.publicaciones.isEmpty() && state.solicitudes.isEmpty() -> Box(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier.size(68.dp).background(AicTealSoft, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.List,
                                        contentDescription = null,
                                        tint = AicTealDeep,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Aún no hay cotizaciones", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AicNavy)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Toca \"Nueva Cotización\" para solicitar un servicio.",
                                    fontSize = 12.5.sp,
                                    color = AicTextMuted,
                                    textAlign = TextAlign.Center
                                )
                                if (state.pendingCount > 0) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        "${state.pendingCount} solicitud(es) pendiente(s) de sincronización",
                                        fontSize = 11.sp,
                                        color = AicWarning
                                    )
                                }
                            }
                        }
                        else -> LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            if (state.publicaciones.isNotEmpty()) {
                                item {
                                    SectionTitle("Cotizaciones publicadas")
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                items(items = state.publicaciones, key = { it.id }) { publicacion ->
                                    PublicacionCard(publicacion) { selectedPublicacion = publicacion }
                                }
                            }
                            if (state.solicitudes.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SectionTitle("Solicitudes enviadas")
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                items(items = state.solicitudes, key = { it.id }) { solicitud ->
                                    SolicitudCard(solicitud)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPublicacion?.let { publicacion ->
        PublicacionDetailSheet(
            publicacion = state.publicaciones.firstOrNull { it.id == publicacion.id } ?: publicacion,
            isResponding = state.isResponding,
            onDismiss = { selectedPublicacion = null },
            onResponder = { acepta, motivo -> viewModel.responder(publicacion, acepta, motivo) },
            onDescargar = ::requestDownload
        )
    }

    if (showRequestDialog) {
        NuevaSolicitudSheet(
            isSending = state.isSending,
            onDismiss = { showRequestDialog = false },
            onEnviar = { titulo, descripcion, tipo, unidad, cantidad, ubicacion, fecha ->
                viewModel.crearSolicitud(titulo, descripcion, tipo, unidad, cantidad, ubicacion, fecha)
                showRequestDialog = false
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
}

@Composable
private fun StatusChip(text: String, background: Color, foreground: Color) {
    Surface(color = background, shape = RoundedCornerShape(14.dp)) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = foreground,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

private fun estadoSolicitud(estado: String): Pair<String, Color> = when (estado.uppercase()) {
    "PENDIENTE_PRECIO" -> "En revisión" to AicWarning
    "COTIZADA" -> "Cotizada" to AicTealDeep
    "APROBADA" -> "Aprobada" to AicTealDeep
    "PUBLICADA" -> "Publicada" to AicTealDeep
    "ACEPTADA" -> "Aceptada" to AicSuccess
    "RECHAZADA" -> "Rechazada" to AicCritical
    else -> estado.replace("_", " ") to AicTextMuted
}

private fun chipColors(color: Color): Pair<Color, Color> = when (color) {
    AicWarning -> AicWarningBg to AicWarning
    AicTealDeep -> AicTealSoft to AicTealDeep
    AicSuccess -> AicSuccessBg to AicSuccess
    AicCritical -> AicCriticalBg to AicCritical
    else -> AicSurfaceSubtle to AicTextMuted
}

private fun money(value: Double?): String {
    if (value == null) return "—"
    val format = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-PE"))
    format.maximumFractionDigits = 2
    format.minimumFractionDigits = 2
    return "S/ ${format.format(value)}"
}

private fun shortDate(value: String?): String = when {
    value.isNullOrBlank() -> "Reciente"
    value.length >= 10 -> value.take(10)
    else -> value
}

@Composable
private fun PublicacionCard(publicacion: Publicacion, onClick: () -> Unit) {
    val (label, color) = when {
        publicacion.estaAnulada -> "Anulada" to AicCritical
        publicacion.clienteEstado.equals("ACEPTADA", true) -> "Aceptada" to AicSuccess
        publicacion.clienteEstado.equals("RECHAZADA", true) -> "Rechazada" to AicCritical
        !publicacion.clienteRespondidoEn.isNullOrBlank() -> "Respondida" to AicTealDeep
        else -> "Publicada" to AicTealDeep
    }
    val (bg, fg) = chipColors(color)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AicSurface),
        elevation = CardDefaults.cardElevation(2.dp),
        border = BorderStroke(1.dp, AicBorder),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("COT-${publicacion.id.take(8).uppercase()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AicTextLight)
                StatusChip(label, bg, fg)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                publicacion.titulo ?: "Cotización de servicio",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AicNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Publicada el ${shortDate(publicacion.publicadoEn)}",
                fontSize = 12.5.sp,
                color = AicTealDeep,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total: ${money(publicacion.cotizacion.total)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AicNavy)
                Text("${publicacion.archivos.size} archivo(s)", fontSize = 11.5.sp, color = AicTextMuted)
            }
        }
    }
}

@Composable
private fun SolicitudCard(solicitud: SolicitudServicio) {
    val (label, color) = estadoSolicitud(solicitud.estado)
    val (bg, fg) = chipColors(color)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AicSurface),
        elevation = CardDefaults.cardElevation(2.dp),
        border = BorderStroke(1.dp, AicBorder),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("REQ-${solicitud.id.take(8).uppercase()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AicTextLight)
                StatusChip(label, bg, fg)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(solicitud.titulo, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AicNavy)
            Text(solicitud.tipo ?: "Servicio BIM", fontSize = 12.5.sp, color = AicTealDeep, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Registrada el ${shortDate(solicitud.creadoEn)}", fontSize = 11.5.sp, color = AicTextMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicacionDetailSheet(
    publicacion: Publicacion,
    isResponding: Boolean,
    onDismiss: () -> Unit,
    onResponder: (Boolean, String) -> Unit,
    onDescargar: (PublicacionArchivo) -> Unit
) {
    var motivo by remember(publicacion.id) { mutableStateOf("") }
    val responded = !publicacion.clienteRespondidoEn.isNullOrBlank() || !publicacion.clienteEstado.isNullOrBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AicSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = AicBackground, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        "COT-${publicacion.id.take(8).uppercase()}",
                        color = AicNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                val (label, color) = when {
                    publicacion.estaAnulada -> "Anulada" to AicCritical
                    responded -> publicacion.respuestaCliente to AicTealDeep
                    else -> "Publicada" to AicTealDeep
                }
                val (bg, fg) = chipColors(color)
                StatusChip(label, bg, fg)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                publicacion.titulo ?: "Cotización de servicio",
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                color = AicNavy,
                lineHeight = 24.sp
            )
            Text(
                "Publicada el ${shortDate(publicacion.publicadoEn)}",
                fontSize = 12.5.sp,
                color = AicTealDeep,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = AicSurfaceSubtle,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    DetailRow("Precio unitario", money(publicacion.cotizacion.precioUnitario))
                    DetailRow("Subtotal", money(publicacion.cotizacion.subtotal))
                    DetailRow("IGV", money(publicacion.cotizacion.igv))
                    HorizontalDivider(color = AicBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    DetailRow("Total", money(publicacion.cotizacion.total), highlight = true)
                }
            }

            if (!publicacion.cotizacion.vigencia.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Vigencia: ${publicacion.cotizacion.vigencia}", fontSize = 11.5.sp, color = AicTextMuted)
            }

            if (!publicacion.cotizacion.mensaje.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Mensaje comercial", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                Text(publicacion.cotizacion.mensaje.orEmpty(), fontSize = 12.sp, color = AicTextMuted)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Archivos adjuntos", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(6.dp))

            if (publicacion.estaAnulada) {
                Text(
                    "Los archivos dejaron de estar disponibles porque la publicación fue anulada.",
                    fontSize = 11.5.sp,
                    color = AicCritical
                )
            } else if (publicacion.archivos.isEmpty()) {
                Text("Esta publicación no tiene archivos adjuntos.", fontSize = 11.5.sp, color = AicTextLight)
            } else {
                publicacion.archivos.forEach { archivo ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AicBorder),
                        color = AicSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onDescargar(archivo) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, tint = AicTealDeep, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                archivo.nombre,
                                fontSize = 12.sp,
                                color = AicNavy,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Descargar", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = AicTealDeep)
                        }
                    }
                }
            }

            if (!publicacion.estaAnulada && !responded) {
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = AicBackground, thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text("¿Aceptas la cotización?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                Text("Si la rechazas, indica el motivo para que ingeniería pueda revisarla.", fontSize = 10.5.sp, color = AicTextLight)

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    placeholder = { Text("Motivo (opcional al aceptar)", fontSize = 11.5.sp, color = AicTextLight) },
                    maxLines = 2,
                    shape = RoundedCornerShape(8.dp),
                    colors = aicFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onResponder(true, motivo) },
                        enabled = !isResponding,
                        colors = ButtonDefaults.buttonColors(containerColor = AicTealDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Text("Aceptar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                    Button(
                        onClick = { onResponder(false, motivo) },
                        enabled = !isResponding,
                        colors = ButtonDefaults.buttonColors(containerColor = AicCriticalBg, contentColor = AicCritical),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Text("Rechazar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else if (responded) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Respuesta registrada: ${publicacion.respuestaCliente}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AicTealDeep
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cerrar Detalle", color = AicTextLight, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 11.5.sp, color = AicTextMuted)
        Text(
            value,
            fontSize = 12.5.sp,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) AicTealDeep else AicNavy
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuevaSolicitudSheet(
    isSending: Boolean,
    onDismiss: () -> Unit,
    onEnviar: (String, String, String, String, Double, String, String) -> Unit
) {
    var projectName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Edificación") }
    val selectedDisciplines = remember { mutableStateListOf("Arquitectura") }
    var selectedLod by remember { mutableStateOf("LOD 300 (Diseño)") }
    var estimatedArea by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var desiredDate by remember { mutableStateOf("") }

    val buildingTypes = listOf("Edificación", "Hospitalario", "Industrial", "Infraestructura")
    val disciplinesList = listOf("Arquitectura", "Estructuras", "MEP", "HVAC", "Coordinación")
    val lodLevels = listOf("LOD 200", "LOD 300", "LOD 350", "LOD 400")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AicSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(7.dp).background(AicTealDeep, CircleShape))
                Spacer(modifier = Modifier.width(6.dp))
                Text("NUEVO REQUERIMIENTO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AicTealDeep, letterSpacing = 0.6.sp)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text("Solicitud de Servicio BIM", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = AicNavy)

            Spacer(modifier = Modifier.height(16.dp))

            Text("Nombre de la Obra", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                placeholder = { Text("Ej. Torre Empresarial Sky", color = AicTextLight, fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = aicFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text("Tipología", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(5.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                buildingTypes.forEach { type ->
                    val isSelected = selectedType == type
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) AicTealSoft else AicSurface,
                        border = BorderStroke(1.dp, if (isSelected) AicTealDeep else AicBorder),
                        modifier = Modifier.weight(1f).clickable { selectedType = type }
                    ) {
                        Text(
                            type,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) AicTealDeep else AicTextMuted,
                            modifier = Modifier.padding(vertical = 7.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Disciplinas", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(5.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                disciplinesList.forEach { disc ->
                    val isChecked = selectedDisciplines.contains(disc)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isChecked) AicTealSoft else AicSurface,
                        border = BorderStroke(1.dp, if (isChecked) AicTealDeep else AicBorder),
                        modifier = Modifier.weight(1f).clickable {
                            if (isChecked && selectedDisciplines.size > 1) selectedDisciplines.remove(disc)
                            else selectedDisciplines.add(disc)
                        }
                    ) {
                        Text(
                            disc,
                            fontSize = 10.5.sp,
                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isChecked) AicTealDeep else AicTextMuted,
                            modifier = Modifier.padding(vertical = 7.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Nivel LOD", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(5.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                lodLevels.forEach { lod ->
                    val isSelected = selectedLod == lod
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) AicNavy else AicSurface,
                        border = BorderStroke(1.dp, if (isSelected) AicNavy else AicBorder),
                        modifier = Modifier.weight(1f).clickable { selectedLod = lod }
                    ) {
                        Text(
                            lod,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) Color.White else AicTextMuted,
                            modifier = Modifier.padding(vertical = 6.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Área Estimada (Opcional)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = estimatedArea,
                onValueChange = { estimatedArea = it },
                placeholder = { Text("Ej. 4,500 m²", color = AicTextLight, fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = aicFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Ubicación", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                placeholder = { Text("Ciudad / Distrito / Obra", color = AicTextLight, fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = aicFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Fecha deseada", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = desiredDate,
                onValueChange = { desiredDate = it },
                placeholder = { Text("AAAA-MM-DD", color = AicTextLight, fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = aicFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (projectName.isNotBlank()) {
                        val area = ClientPortalMappers.parseCantidad(estimatedArea)
                        val descripcion = buildString {
                            append("Tipología: ").append(selectedType)
                            append(" | Disciplinas: ").append(selectedDisciplines.joinToString(" + "))
                            append(" | LOD: ").append(selectedLod)
                            if (estimatedArea.isNotBlank()) append(" | Área estimada: ").append(estimatedArea)
                        }
                        onEnviar(
                            projectName.trim(),
                            descripcion,
                            "BIM",
                            if (estimatedArea.isNotBlank()) "m2" else "glb",
                            if (estimatedArea.isNotBlank()) area.coerceAtLeast(1.0) else 1.0,
                            location,
                            desiredDate
                        )
                    }
                },
                enabled = !isSending,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AicNavy)
            ) {
                if (isSending) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Enviar Solicitud Técnica", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

private fun startDownload(context: Context, url: String, fileName: String) {
    try {
        val safeName = fileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_").take(80)
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setTitle("Descargando $safeName")
            setDescription("Archivo publicado por AIC BIM")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "AICBIM_$safeName")
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        Toast.makeText(context, "Descarga iniciada", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Log.e("AIC_BIM", "Error descargando archivo publicado", e)
        Toast.makeText(context, "No se pudo iniciar la descarga", Toast.LENGTH_SHORT).show()
    }
}
