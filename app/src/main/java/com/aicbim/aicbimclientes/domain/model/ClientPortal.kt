package com.aicbim.aicbimclientes.domain.model

data class ClienteCuenta(
    val id: String,
    val authUserId: String? = null,
    val nombre: String = "",
    val tipo: String? = null,
    val email: String? = null
)

data class SolicitudServicio(
    val id: String,
    val titulo: String = "",
    val descripcion: String? = null,
    val tipo: String? = null,
    val unidad: String? = null,
    val cantidad: Double? = null,
    val ubicacion: String? = null,
    val fechaDeseada: String? = null,
    val estado: String = "",
    val precioUnitario: Double? = null,
    val subtotal: Double? = null,
    val igv: Double? = null,
    val total: Double? = null,
    val clienteId: String? = null,
    val contratoId: String? = null,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null
)

data class PublicacionArchivo(
    val nombre: String,
    val rutaStorage: String,
    val bucket: String? = null,
    val mime: String? = null,
    val tamano: Long? = null
)

data class CotizacionDetalle(
    val tipo: String? = null,
    val precioUnitario: Double? = null,
    val subtotal: Double? = null,
    val igv: Double? = null,
    val total: Double? = null,
    val mensaje: String? = null,
    val vigencia: String? = null,
    val archivos: List<PublicacionArchivo> = emptyList()
)

data class Publicacion(
    val id: String,
    val solicitudId: String? = null,
    val clienteId: String? = null,
    val titulo: String? = null,
    val mensaje: String? = null,
    val estado: String? = null,
    val clienteEstado: String? = null,
    val clienteComentario: String? = null,
    val clienteRespondidoEn: String? = null,
    val anuladoEn: String? = null,
    val motivoAnulacion: String? = null,
    val publicadoEn: String? = null,
    val creadoEn: String? = null,
    val archivos: List<PublicacionArchivo> = emptyList(),
    val cotizacion: CotizacionDetalle = CotizacionDetalle()
) {
    val estaAnulada: Boolean get() = !anuladoEn.isNullOrBlank()

    val respuestaCliente: String get() = when {
        !clienteEstado.isNullOrBlank() -> clienteEstado.orEmpty()
        !clienteRespondidoEn.isNullOrBlank() -> "RESPONDIDA"
        else -> "PENDIENTE"
    }

    val esTipoCotizacion: Boolean get() = cotizacion.tipo.isNullOrBlank() ||
        cotizacion.tipo.equals("cotizacion", ignoreCase = true)
}

data class NotificacionCliente(
    val id: String,
    val evento: String? = null,
    val titulo: String = "",
    val mensaje: String? = null,
    val deepLink: String? = null,
    val leidaEn: String? = null,
    val creadoEn: String? = null
) {
    val leida: Boolean get() = !leidaEn.isNullOrBlank()
}

data class SolicitudNueva(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val tipo: String,
    val unidad: String,
    val cantidad: Double,
    val ubicacion: String,
    val fechaDeseada: String,
    val clienteId: String? = null
)

sealed interface PortalResult<out T> {
    data class Success<T>(val value: T) : PortalResult<T>
    data class Error(val code: String, val message: String) : PortalResult<Nothing>
}

object PortalErrors {
    const val SIN_CLIENTE = "CLIENTE_NO_VINCULADO"
    const val SIN_SESION = "SESION_EXPIRADA"
    const val RED = "ERROR_DE_CONEXION"
    const val NO_PUBLICADA = "SOLICITUD_NO_PUBLICADA"
    const val YA_RESPONDIDA = "COTIZACION_YA_RESPONDIDA"
    const val DESCONOCIDO = "ERROR_DESCONOCIDO"

    fun friendly(throwable: Throwable): String = when {
        throwable.message?.contains("JWT", ignoreCase = true) == true ->
            "Tu sesión expiró. Vuelve a iniciar sesión."
        throwable.message?.contains("Failed to connect", ignoreCase = true) == true ||
            throwable.message?.contains("timeout", ignoreCase = true) == true ->
            "Sin conexión. Reintentaremos cuando vuelvas a estar en línea."
        else -> throwable.message ?: "No se pudo completar la operación."
    }
}
