package com.aicbim.aicbimclientes.data.mapper

import com.aicbim.aicbimclientes.domain.model.ClienteCuenta
import com.aicbim.aicbimclientes.domain.model.CotizacionDetalle
import com.aicbim.aicbimclientes.domain.model.NotificacionCliente
import com.aicbim.aicbimclientes.domain.model.Project
import com.aicbim.aicbimclientes.domain.model.Publicacion
import com.aicbim.aicbimclientes.domain.model.PublicacionArchivo
import com.aicbim.aicbimclientes.domain.model.SolicitudServicio
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val portalJson = Json { ignoreUnknownKeys = true }

private fun JsonObject.text(vararg keys: String): String? {
    for (key in keys) {
        val element = this[key] ?: continue
        if (element !is JsonPrimitive) continue
        val value = element.content
        if (value.isNotBlank() && value != "null") return value
    }
    return null
}

private fun JsonObject.number(vararg keys: String): Double? =
    text(*keys)?.replace(",", ".")?.toDoubleOrNull()

private fun JsonObject.longNumber(vararg keys: String): Long? =
    number(*keys)?.toLong()

private fun JsonObject.bool(vararg keys: String): Boolean =
    keys.firstNotNullOfOrNull { key ->
        (this[key] as? JsonPrimitive)?.content?.toBooleanStrictOrNull()
    } ?: false

private fun JsonObject.objectValue(vararg keys: String): JsonObject? {
    for (key in keys) {
        when (val element = this[key] ?: continue) {
            is JsonObject -> return element
            is JsonPrimitive -> {
                val parsed = runCatching { portalJson.parseToJsonElement(element.content) }.getOrNull()
                if (parsed is JsonObject) return parsed
            }
            else -> Unit
        }
    }
    return null
}

private fun JsonObject.arrayValue(vararg keys: String): List<JsonObject>? {
    for (key in keys) {
        when (val element = this[key] ?: continue) {
            is JsonArray -> return element.filterIsInstance<JsonObject>()
            is JsonPrimitive -> {
                val parsed = runCatching { portalJson.parseToJsonElement(element.content) }.getOrNull()
                if (parsed is JsonArray) return parsed.filterIsInstance<JsonObject>()
            }
            else -> Unit
        }
    }
    return null
}

private fun JsonElement.asObject(): JsonObject? = when (this) {
    is JsonObject -> this
    is JsonPrimitive -> runCatching { portalJson.parseToJsonElement(content) }.getOrNull() as? JsonObject
    else -> null
}

object ClientPortalMappers {

    fun cliente(row: JsonObject): ClienteCuenta? {
        val id = row.text("id", "cliente_id") ?: return null
        return ClienteCuenta(
            id = id,
            authUserId = row.text("auth_user_id", "user_id", "auth_uid"),
            nombre = row.text("nombre", "razon_social", "nombre_comercial", "full_name", "name") ?: "Cliente AIC BIM",
            tipo = row.text("tipo", "tipo_cliente", "client_type"),
            email = row.text("email", "correo", "correo_electronico")
        )
    }

    fun solicitud(row: JsonObject): SolicitudServicio? {
        val id = row.text("id") ?: return null
        return SolicitudServicio(
            id = id,
            titulo = row.text("titulo", "title") ?: "Solicitud de servicio",
            descripcion = row.text("descripcion", "description"),
            tipo = row.text("tipo", "tipo_servicio", "service_type"),
            unidad = row.text("unidad", "unit"),
            cantidad = row.number("cantidad", "quantity"),
            ubicacion = row.text("ubicacion", "location"),
            fechaDeseada = row.text("fecha_deseada", "fecha_requerida", "desired_date"),
            estado = row.text("estado", "status") ?: "PENDIENTE_PRECIO",
            precioUnitario = row.number("precio_unitario", "unit_price"),
            subtotal = row.number("subtotal"),
            igv = row.number("igv"),
            total = row.number("total"),
            clienteId = row.text("cliente_id", "client_id"),
            contratoId = row.text("contrato_id", "contract_id"),
            creadoEn = row.text("creado_en", "created_at"),
            actualizadoEn = row.text("actualizado_en", "updated_at")
        )
    }

    fun publicacion(row: JsonObject): Publicacion? {
        val id = row.text("id") ?: return null
        val snapshot = row.objectValue("snapshot_json", "snapshot")
        val commercial = snapshot?.objectValue("cotizacion", "data") ?: snapshot
        val files = row.arrayValue("archivos_json", "archivos", "files")
            ?: snapshot?.arrayValue("archivos", "archivos_json", "files")
            ?: commercial?.arrayValue("archivos", "files")
            ?: emptyList()

        return Publicacion(
            id = id,
            solicitudId = row.text("solicitud_id", "request_id") ?: snapshot?.text("solicitud_id"),
            clienteId = row.text("cliente_id", "client_id"),
            titulo = row.text("titulo", "title") ?: snapshot?.text("titulo"),
            mensaje = commercial?.text("mensaje", "mensaje_comercial", "message") ?: row.text("mensaje", "mensaje_comercial"),
            estado = row.text("estado", "publicacion_estado"),
            clienteEstado = row.text("cliente_estado", "cliente_respuesta", "client_status"),
            clienteComentario = row.text("cliente_comentario", "cliente_motivo", "client_comment"),
            clienteRespondidoEn = row.text("cliente_respondido_en", "respondido_en")
                ?: if (row.bool("cliente_respondido", "respondida", "respondido")) "true" else null,
            anuladoEn = row.text("anulado_en", "anulada_en")
                ?: if (row.bool("anulada", "anulado", "is_cancelled")) "true" else null,
            motivoAnulacion = row.text("motivo_anulacion", "motivo_anulada"),
            publicadoEn = row.text("publicado_en", "published_at"),
            creadoEn = row.text("creado_en", "created_at"),
            archivos = files.mapNotNull(::archivo),
            cotizacion = CotizacionDetalle(
                tipo = commercial?.text("tipo", "type") ?: row.text("tipo"),
                precioUnitario = commercial?.number("precio_unitario", "unit_price") ?: row.number("precio_unitario"),
                subtotal = commercial?.number("subtotal") ?: row.number("subtotal"),
                igv = commercial?.number("igv") ?: row.number("igv"),
                total = commercial?.number("total") ?: row.number("total"),
                mensaje = commercial?.text("mensaje", "mensaje_comercial", "message") ?: row.text("mensaje"),
                vigencia = commercial?.text("vigencia", "validez", "valid_until") ?: row.text("vigencia"),
                archivos = files.mapNotNull(::archivo)
            )
        )
    }

    fun notificacion(row: JsonObject): NotificacionCliente? {
        val id = row.text("id", "notificacion_id") ?: return null
        val data = row.objectValue("data", "metadata", "payload")
        return NotificacionCliente(
            id = id,
            evento = row.text("evento", "event", "tipo", "type"),
            titulo = row.text("titulo", "title") ?: "Notificación AIC BIM",
            mensaje = row.text("mensaje", "message", "cuerpo", "descripcion")
                ?: data?.text("mensaje", "message"),
            deepLink = row.text("deep_link", "link", "url", "ruta")
                ?: data?.text("deep_link", "link", "url", "ruta"),
            leidaEn = row.text("leida_en", "read_at", "vista_en")
                ?: if (row.bool("leida", "read", "vista")) "true" else null,
            creadoEn = row.text("creado_en", "created_at")
        )
    }

    fun proyecto(row: JsonObject): Project? {
        val code = row.text("project_code", "codigo", "code")
        val title = row.text("title", "titulo", "nombre") ?: return null
        return Project(
            id = row.longNumber("id"),
            projectCode = code ?: title.take(18),
            title = title,
            discipline = row.text("discipline", "disciplina", "especialidad") ?: "Ingeniería BIM",
            status = row.text("status", "estado") ?: "En progreso",
            progress = (row.number("progress", "avance", "porcentaje") ?: 0.0).toFloat().let {
                if (it > 1f) it / 100f else it
            },
            deliveryDate = row.text("delivery_date", "fecha_entrega", "fecha_deseada") ?: "Por definir",
            userId = row.text("user_id", "auth_user_id", "cliente_id"),
            clientFeedback = row.text("client_feedback", "observacion"),
            feedbackType = row.text("feedback_type", "tipo_observacion"),
            feedbackLocation = row.text("feedback_location", "ubicacion_observacion"),
            feedbackPriority = row.text("feedback_priority", "prioridad"),
            currentVersion = row.text("current_version", "version"),
            contractNumber = row.text("contract_number", "numero_contrato"),
            coordinatorName = row.text("coordinator_name", "coordinador"),
            coordinatorPhone = row.text("coordinator_phone", "telefono_coordinador"),
            viewerUrl = row.text("viewer_url", "visor_url", "modelo_url"),
            reportUrl = row.text("report_url", "pdf_url", "informe_url")
        )
    }

    fun publicationId(deepLink: String?): String? {
        val raw = deepLink?.trim()?.substringBefore("?")?.substringBefore("#") ?: return null
        val id = if ("://" in raw) {
            raw.substringAfter("://").substringAfter('/', "").ifEmpty { return null }
        } else {
            raw.trimStart('/')
        }
        return id.trimEnd('/').substringAfterLast('/').takeIf { it.isNotBlank() }
    }

    fun parseCantidad(texto: String, fallback: Double = 1.0): Double {
        val normalized = texto.trim()
            .replace(Regex(",(?=\\d{3}(?:\\D|$))"), "")
            .replace(',', '.')
        return Regex("-?\\d+(?:\\.\\d+)?")
            .find(normalized)
            ?.value
            ?.toDoubleOrNull()
            ?.takeIf { it > 0.0 }
            ?: fallback
    }

    fun jsonObjects(data: String): List<JsonObject> = runCatching {
        when (val element = portalJson.parseToJsonElement(data)) {
            is JsonArray -> element.filterIsInstance<JsonObject>()
            is JsonObject -> listOf(element)
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    private fun archivo(file: JsonObject): PublicacionArchivo? {
        val path = file.text("ruta_storage", "storage_path", "path", "ruta", "archivo", "file_path")
            ?: return null
        return PublicacionArchivo(
            nombre = file.text("nombre", "nombre_archivo", "file_name", "name", "filename")
                ?: path.substringAfterLast('/'),
            rutaStorage = path.trimStart('/'),
            bucket = file.text("bucket", "bucket_id", "bucket_name") ?: "entregables",
            mime = file.text("mime", "mime_type", "content_type", "tipo"),
            tamano = file.longNumber("tamano", "tamanio", "size", "bytes")
        )
    }
}
