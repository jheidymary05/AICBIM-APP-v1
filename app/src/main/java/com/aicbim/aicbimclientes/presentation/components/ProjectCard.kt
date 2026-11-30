package com.aicbim.aicbimclientes.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicNavySoft
import com.aicbim.aicbimclientes.ui.theme.AicSuccess
import com.aicbim.aicbimclientes.ui.theme.AicSuccessBg
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicSurfaceSubtle
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTealSoft
import com.aicbim.aicbimclientes.ui.theme.AicTextDark
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted
import com.aicbim.aicbimclientes.ui.theme.AicWarning
import com.aicbim.aicbimclientes.ui.theme.AicWarningBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class DeliveryDeadlineStatus {
    NORMAL,
    PROXIMO,
    EN_VALIDACION
}

private fun checkDeliveryDeadline(dateString: String?, status: String?): DeliveryDeadlineStatus {
    if (status.isNullOrBlank() || dateString.isNullOrBlank()) {
        return DeliveryDeadlineStatus.NORMAL
    }

    if (status.equals("Aprobado", ignoreCase = true) || status.equals("Completado", ignoreCase = true)) {
        return DeliveryDeadlineStatus.NORMAL
    }

    val formats = listOf(
        SimpleDateFormat("dd MMM yyyy", Locale("es", "ES")),
        SimpleDateFormat("yyyy-MM-dd", Locale.US),
        SimpleDateFormat("dd/MM/yyyy", Locale.US)
    )

    var parsedDate: Date? = null
    for (sdf in formats) {
        try {
            parsedDate = sdf.parse(dateString.trim())
            if (parsedDate != null) break
        } catch (_: Exception) { }
    }

    val deadline = parsedDate ?: return DeliveryDeadlineStatus.NORMAL
    val now = Date()
    val diffDays = TimeUnit.MILLISECONDS.toDays(deadline.time - now.time)

    return when {
        deadline.before(now) -> DeliveryDeadlineStatus.EN_VALIDACION
        diffDays in 0..5 -> DeliveryDeadlineStatus.PROXIMO
        else -> DeliveryDeadlineStatus.NORMAL
    }
}

@Composable
fun ProjectCard(
    projectCode: String,
    title: String,
    discipline: String,
    status: String,
    progress: Float,
    deliveryDate: String,
    clientName: String,
    lod: String = "LOD 350",
    activeClashes: Int = 3,
    softwareTag: String = "Revit",
    coordinatorInitials: String = "AR",
    onClick: () -> Unit = {}
) {
    val maxLength = 100
    val safeProjectCode = projectCode.take(20).trim()
    val safeTitle = title.take(maxLength).trim()
    val safeDiscipline = discipline.take(maxLength).trim()
    val safeClientName = clientName.take(maxLength).trim()

    val (statusBg, statusColor) = when (status.lowercase().trim()) {
        "aprobado", "completado" -> AicSuccessBg to AicSuccess
        "en revisión" -> AicWarningBg to AicWarning
        else -> AicTealSoft to AicTealDeep
    }

    val deadlineStatus = checkDeliveryDeadline(deliveryDate, status)
    val safeProgress = progress.coerceIn(0f, 1f)

    Card(
        onClick = onClick, // Se ejecuta siempre de forma fluida sin bloqueos de estado muerto
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AicSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, AicBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(AicBrandGradient)
                    )
            )

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AicNavy,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = safeProjectCode,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = AicBackground,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = softwareTag.take(20),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = AicTextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = status.take(30),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = safeTitle,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AicTextDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = safeDiscipline,
                    fontSize = 12.5.sp,
                    color = AicTealDeep,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = AicSurfaceSubtle,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AicBackground),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Estándar", fontSize = 10.sp, color = AicTextMuted)
                            Text(lod.take(20), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AicNavy)
                        }
                        Box(modifier = Modifier.height(22.dp).width(1.dp).background(AicBorder))
                        Column {
                            Text("Interferencias", fontSize = 10.sp, color = AicTextMuted)
                            Text(
                                text = if (activeClashes == 0) "0 activas" else "$activeClashes detectadas",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeClashes > 0) AicCritical else AicSuccess
                            )
                        }
                        Box(modifier = Modifier.height(22.dp).width(1.dp).background(AicBorder))
                        Column {
                            Text("Hito Entrega", fontSize = 10.sp, color = AicTextMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                when (deadlineStatus) {
                                    DeliveryDeadlineStatus.PROXIMO -> {
                                        Surface(
                                            color = AicWarningBg,
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.padding(end = 4.dp)
                                        ) {
                                            Text(
                                                text = "Por entregar",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AicWarning,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    DeliveryDeadlineStatus.EN_VALIDACION -> {
                                        Surface(
                                            color = AicNavySoft,
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.padding(end = 4.dp)
                                        ) {
                                            Text(
                                                text = "En validación",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AicNavy,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    DeliveryDeadlineStatus.NORMAL -> Unit
                                }
                                Text(deliveryDate.take(30), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AicTextDark)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Avance de modelado", fontSize = 11.5.sp, color = AicTextMuted)
                    Text(
                        text = "${(safeProgress * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AicNavy
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { safeProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AicTeal,
                    trackColor = AicBorder
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = AicBackground, thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = AicBackground,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("🏢", fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(7.dp))
                        Column {
                            Text("Cliente Contratante", fontSize = 9.5.sp, color = AicTextMuted)
                            Text(
                                text = safeClientName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AicTextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = AicSurfaceSubtle,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, AicBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(AicTeal)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Coord: ${coordinatorInitials.take(5)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AicNavy
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProjectCardPreview() {
    Column(modifier = Modifier.padding(16.dp)) {
        ProjectCard(
            projectCode = "BIM-EST-042",
            title = "Hospital Regional de Alta Complejidad",
            discipline = "Estructuras & Coordinación BIM",
            status = "En progreso",
            progress = 0.65f,
            deliveryDate = "24 Oct 2026",
            clientName = "Arquitectura & Soluciones",
            lod = "LOD 350",
            activeClashes = 3,
            softwareTag = "Revit",
            coordinatorInitials = "JQ"
        )
    }
}