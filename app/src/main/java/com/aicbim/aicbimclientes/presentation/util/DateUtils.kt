package com.aicbim.aicbimclientes.presentation.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class ClientDeliveryStatus {
    EN_FECHA,
    ENTREGA_PROXIMA,
    EN_VALIDACION_FINAL
}

fun evaluateDeliveryStatus(dateString: String, projectStatus: String): ClientDeliveryStatus {
    if (projectStatus.equals("Aprobado", ignoreCase = true) ||
        projectStatus.equals("Completado", ignoreCase = true)) {
        return ClientDeliveryStatus.EN_FECHA
    }

    return try {
        val format = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
        val deadline = format.parse(dateString) ?: return ClientDeliveryStatus.EN_FECHA
        val now = Date()
        val diffDays = TimeUnit.MILLISECONDS.toDays(deadline.time - now.time)

        when {
            deadline.before(now) -> ClientDeliveryStatus.EN_VALIDACION_FINAL
            diffDays in 0..5 -> ClientDeliveryStatus.ENTREGA_PROXIMA
            else -> ClientDeliveryStatus.EN_FECHA
        }
    } catch (e: Exception) {
        ClientDeliveryStatus.EN_FECHA
    }
}