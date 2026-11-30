package com.aicbim.aicbimclientes.data.repository

import android.util.Log
import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.data.mapper.ClientPortalMappers
import com.aicbim.aicbimclientes.data.security.PendingRequestStore
import com.aicbim.aicbimclientes.data.security.SecurityLogger
import com.aicbim.aicbimclientes.domain.model.ClienteCuenta
import com.aicbim.aicbimclientes.domain.model.NotificacionCliente
import com.aicbim.aicbimclientes.domain.model.Project
import com.aicbim.aicbimclientes.domain.model.PortalErrors
import com.aicbim.aicbimclientes.domain.model.PortalResult
import com.aicbim.aicbimclientes.domain.model.Publicacion
import com.aicbim.aicbimclientes.domain.model.SolicitudNueva
import com.aicbim.aicbimclientes.domain.model.SolicitudServicio
import com.aicbim.aicbimclientes.domain.repository.ClientPortalRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.request.SelectRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

private val portalJson = Json { ignoreUnknownKeys = true }

class ClientPortalRepositoryImpl(
    private val pendingStore: PendingRequestStore,
    private val securityLogger: SecurityLogger
) : ClientPortalRepository {

    private val supabase get() = SupabaseClient.client

    override suspend fun currentClient(): PortalResult<ClienteCuenta> {
        val uid = currentUid()
            ?: return PortalResult.Error(PortalErrors.SIN_SESION, "Tu sesión expiró. Vuelve a iniciar sesión.")
        return runCatching {
            val rows = supabase.postgrest["clients"].select {
                filter { eq("auth_user_id", uid) }
                limit(1)
            }
            val cliente = ClientPortalMappers.jsonObjects(rows.data)
                .firstNotNullOfOrNull(ClientPortalMappers::cliente)
            if (cliente != null) PortalResult.Success(cliente) else PortalResult.Error(
                PortalErrors.SIN_CLIENTE,
                "Tu cuenta aún no está vinculada como cliente."
            )
        }.getOrElse { failure(it) }
    }

    override suspend fun ensureClient(nombre: String, tipo: String, email: String?): PortalResult<ClienteCuenta> {
        when (val existing = currentClient()) {
            is PortalResult.Success -> return existing
            is PortalResult.Error -> if (existing.code == PortalErrors.SIN_SESION) return existing
        }

        val uid = currentUid()
            ?: return PortalResult.Error(PortalErrors.SIN_SESION, "Tu sesión expiró. Vuelve a iniciar sesión.")

        val canonical = buildJsonObject {
            put("auth_user_id", uid)
            put("nombre", nombre)
            put("tipo_cliente", tipo)
            email?.let { put("email", it) }
        }
        val legacy = buildJsonObject {
            put("auth_user_id", uid)
            put("razon_social", nombre)
            put("client_type", tipo)
            email?.let { put("correo", it) }
        }

        val attempts: List<suspend () -> Unit> = listOf(
            { supabase.postgrest["clients"].upsert(canonical) { onConflict = "auth_user_id"; select(Columns.ALL) } },
            { supabase.postgrest["clients"].upsert(legacy) { onConflict = "auth_user_id"; select(Columns.ALL) } },
            { supabase.postgrest["clients"].insert(canonical) { select(Columns.ALL) } },
            { supabase.postgrest["clients"].insert(legacy) { select(Columns.ALL) } }
        )

        for (attempt in attempts) {
            if (runCatching { attempt() }.isFailure) continue
            return when (val confirmed = currentClient()) {
                is PortalResult.Success -> confirmed
                is PortalResult.Error -> PortalResult.Error(
                    PortalErrors.RED,
                    "Tu cuenta se guardó pero no pudimos confirmarla. Intenta de nuevo en unos segundos."
                )
            }
        }

        return PortalResult.Error(
            PortalErrors.SIN_CLIENTE,
            "No pudimos vincular tu cuenta. Contacta con soporte de AIC BIM."
        )
    }

    override suspend fun createSolicitud(request: SolicitudNueva): PortalResult<String> =
        sendInternal(request, queueOnFailure = true)

    override suspend fun retryPending(): Int {
        var sent = 0
        val resolvedClientId = currentClientId()
        for (request in pendingStore.all()) {
            if (sendInternal(request.copy(clienteId = request.clienteId ?: resolvedClientId), queueOnFailure = false) is PortalResult.Success) {
                sent++
            }
        }
        return sent
    }

    override suspend fun getSolicitudes(): PortalResult<List<SolicitudServicio>> {
        val clienteId = currentClientId()
            ?: return PortalResult.Error(PortalErrors.SIN_CLIENTE, "Tu cuenta no está vinculada como cliente.")
        return runCatching {
            selectRowsForClient("solicitudes_servicio", clienteId, "creado_en")
                .mapNotNull(ClientPortalMappers::solicitud)
        }.fold(
            onSuccess = { PortalResult.Success(it) },
            onFailure = { failure(it) }
        )
    }

    override suspend fun getPublicaciones(): PortalResult<List<Publicacion>> {
        val clienteId = currentClientId()
            ?: return PortalResult.Error(PortalErrors.SIN_CLIENTE, "Tu cuenta no está vinculada como cliente.")
        return runCatching {
            selectRowsForClient("publicaciones", clienteId, "publicado_en")
                .mapNotNull(ClientPortalMappers::publicacion)
        }.fold(
            onSuccess = { PortalResult.Success(it) },
            onFailure = { failure(it) }
        )
    }

    override suspend fun responder(
        publicacion: Publicacion,
        acepta: Boolean,
        motivo: String
    ): PortalResult<Unit> {
        val clienteId = currentClientId()
            ?: return PortalResult.Error(PortalErrors.SIN_CLIENTE, "Tu cuenta no está vinculada como cliente.")
        val solicitudId = publicacion.solicitudId ?: return PortalResult.Error(
            PortalErrors.NO_PUBLICADA,
            "No pudimos identificar la solicitud de esta cotización."
        )
        if (publicacion.estaAnulada) {
            return PortalResult.Error(PortalErrors.NO_PUBLICADA, "Esta cotización fue anulada.")
        }
        if (!publicacion.clienteRespondidoEn.isNullOrBlank() || !publicacion.clienteEstado.isNullOrBlank()) {
            return PortalResult.Error(PortalErrors.YA_RESPONDIDA, "Ya respondiste esta cotización.")
        }

        val params = buildJsonObject {
            put("p_solicitud_id", solicitudId)
            put("p_acepta", acepta)
            put("p_cliente_id", clienteId)
            put("p_motivo", motivo.trim())
        }

        return runCatching {
            supabase.postgrest.rpc("cliente_responder_solicitud", params)
            audit(if (acepta) "COTIZACION_ACEPTADA" else "COTIZACION_RECHAZADA", publicacion.id)
            Unit
        }.fold(
            onSuccess = { PortalResult.Success(it) },
            onFailure = {
                Log.e("AIC_BIM_PORTAL", "Error al responder cotización", it)
                failure(it)
            }
        )
    }

    override suspend fun getNotificaciones(): PortalResult<List<NotificacionCliente>> {
        val uid = currentUid()
            ?: return PortalResult.Error(PortalErrors.SIN_SESION, "Tu sesión expiró. Vuelve a iniciar sesión.")
        return runCatching {
            val clienteId = currentClientId()
            val rows = when {
                clienteId.isNullOrBlank() -> selectRows("notificaciones", "user_id", uid, "creado_en")
                else -> runCatching {
                    selectRowsOr(
                        table = "notificaciones",
                        filters = listOf("user_id" to uid, "cliente_id" to clienteId),
                        orderColumn = "creado_en"
                    )
                }.getOrElse {
                    runCatching {
                        selectRows("notificaciones", "user_id", uid, "creado_en")
                    }.getOrElse {
                        selectRows("notificaciones", "cliente_id", clienteId, "creado_en")
                    }
                }
            }
            rows.mapNotNull(ClientPortalMappers::notificacion)
        }.fold(
            onSuccess = { PortalResult.Success(it) },
            onFailure = { failure(it) }
        )
    }

    override suspend fun markNotificacionLeida(id: String) {
        val uid = currentUid() ?: return
        val clienteId = currentClientId()
        val timestamp = Instant.now().toString()
        val owners = buildList {
            add("user_id" to uid)
            clienteId?.let { add("cliente_id" to it) }
        }
        for (column in listOf("leida_en", "read_at")) {
            for (owner in owners) {
                val updated = runCatching {
                    val response = supabase.postgrest["notificaciones"].update({ set(column, timestamp) }) {
                        filter {
                            eq("id", id)
                            eq(owner.first, owner.second)
                        }
                        select(Columns.ALL)
                    }
                    ClientPortalMappers.jsonObjects(response.data).isNotEmpty()
                }.getOrDefault(false)
                if (updated) return
            }
        }
    }

    override suspend fun signedUrl(bucket: String, path: String): PortalResult<String> {
        val token = currentSessionToken()
            ?: return PortalResult.Error(PortalErrors.SIN_SESION, "Tu sesión expiró. Vuelve a iniciar sesión.")
        val encodedPath = path.trimStart('/').split('/').joinToString("/") { it.encodeURLPathPart() }
        val url = "${supabase.supabaseHttpUrl}/storage/v1/object/sign/${bucket.encodeURLPathPart()}/$encodedPath"

        return runCatching {
            val response = supabase.httpClient.postJson(url, buildJsonObject { put("expiresIn", 3600) }) {
                header("Authorization", "Bearer $token")
            }
            if (!response.status.isSuccess()) {
                throw IllegalStateException("No se pudo generar el enlace del archivo (${response.status.value}).")
            }
            val body = portalJson.parseToJsonElement(response.bodyAsText())
            val signed = body as? JsonObject
            fun stringOf(key: String) = (signed?.get(key) as? kotlinx.serialization.json.JsonPrimitive)?.content
            val link = stringOf("signedURL") ?: stringOf("signedUrl")
                ?: throw IllegalStateException("El servidor no devolvió un enlace válido.")
            val fullUrl = if (link.startsWith("http")) link else "${supabase.supabaseHttpUrl}$link"
            audit("ARCHIVO_DESCARGADO", path)
            fullUrl
        }.fold(
            onSuccess = { PortalResult.Success(it) },
            onFailure = { failure(it) }
        )
    }

    override suspend fun getProjects(): PortalResult<List<Project>> {
        val uid = currentUid()
            ?: return PortalResult.Error(PortalErrors.SIN_SESION, "Tu sesión expiró. Vuelve a iniciar sesión.")
        return runCatching {
            val rows = runCatching {
                currentClientId()?.let { selectRows("projects", "cliente_id", it, "delivery_date") }
            }.getOrNull().orEmpty().ifEmpty {
                selectRows("projects", "user_id", uid, "delivery_date")
            }
            rows.mapNotNull(ClientPortalMappers::proyecto)
        }.fold(
            onSuccess = { PortalResult.Success(it) },
            onFailure = { failure(it) }
        )
    }

    override fun audit(action: String, reference: String) {
        securityLogger.logClientEvent(action, reference)
    }

    override fun pendingRequests(): List<SolicitudNueva> = pendingStore.all()

    private suspend fun sendInternal(
        request: SolicitudNueva,
        queueOnFailure: Boolean
    ): PortalResult<String> {
        val clienteId = request.clienteId ?: currentClientId()
        if (clienteId.isNullOrBlank()) {
            return PortalResult.Error(PortalErrors.SIN_CLIENTE, "Tu cuenta no está vinculada como cliente.")
        }

        when (val alreadySent = exists(request.id)) {
            true -> {
                pendingStore.remove(request.id)
                audit("SOLICITUD_YA_REGISTRADA", request.id)
                return PortalResult.Success(request.id)
            }
            null -> {
                if (queueOnFailure) pendingStore.save(request.copy(clienteId = clienteId))
                return PortalResult.Error(PortalErrors.RED, "No pudimos verificar la solicitud. La guardamos para reintentar.")
            }
            false -> Unit
        }

        val params = buildJsonObject {
            put("p_titulo", request.titulo.trim())
            put("p_descripcion", request.descripcion.trim())
            put("p_tipo", request.tipo)
            put("p_unidad", request.unidad)
            put("p_cantidad", request.cantidad)
            put("p_ubicacion", request.ubicacion.trim())
            put("p_fecha_deseada", request.fechaDeseada)
            put("p_cliente_id", clienteId)
            put("p_solicitud_id", request.id)
        }

        val result = runCatching { supabase.postgrest.rpc("cliente_solicitar_servicio", params) }

        return result.fold(
            onSuccess = { response ->
                val createdId = ClientPortalMappers.jsonObjects(response.data)
                    .firstNotNullOfOrNull { it["id"]?.toString()?.trim('"') }
                    ?: request.id
                pendingStore.remove(request.id)
                audit("SOLICITUD_CREADA", createdId)
                PortalResult.Success(createdId)
            },
            onFailure = { error ->
                Log.e("AIC_BIM_PORTAL", "Error al crear solicitud", error)
                if (queueOnFailure) pendingStore.save(request.copy(clienteId = clienteId))
                failure(error)
            }
        )
    }

    private suspend fun exists(id: String): Boolean? = runCatching {
        val data = supabase.postgrest["solicitudes_servicio"].select {
            filter { eq("id", id) }
            limit(1)
        }.data
        (portalJson.parseToJsonElement(data) as? JsonArray)?.isNotEmpty()
    }.getOrNull()

    private suspend fun currentClientId(): String? =
        (currentClient() as? PortalResult.Success)?.value?.id

    private suspend fun selectRows(
        table: String,
        column: String,
        value: String,
        orderColumn: String?
    ): List<JsonObject> {
        if (value.isBlank()) return emptyList()
        fun selectRequest(order: Boolean): SelectRequestBuilder.() -> Unit = {
            filter { eq(column, value) }
            if (order && orderColumn != null) order(orderColumn, Order.DESCENDING)
            limit(100)
        }
        return runCatching {
            ClientPortalMappers.jsonObjects(supabase.postgrest[table].select(request = selectRequest(true)).data)
        }.getOrElse {
            ClientPortalMappers.jsonObjects(supabase.postgrest[table].select(request = selectRequest(false)).data)
        }
    }

    private suspend fun selectRowsOr(
        table: String,
        filters: List<Pair<String, String>>,
        orderColumn: String?
    ): List<JsonObject> {
        if (filters.any { it.second.isBlank() }) return emptyList()
        fun selectRequest(order: Boolean): SelectRequestBuilder.() -> Unit = {
            filter {
                or {
                    filters.forEach { (column, value) -> eq(column, value) }
                }
            }
            if (order && orderColumn != null) order(orderColumn, Order.DESCENDING)
            limit(100)
        }
        return runCatching {
            ClientPortalMappers.jsonObjects(supabase.postgrest[table].select(request = selectRequest(true)).data)
        }.getOrElse {
            ClientPortalMappers.jsonObjects(supabase.postgrest[table].select(request = selectRequest(false)).data)
        }
    }

    private suspend fun selectRowsForClient(
        table: String,
        value: String,
        orderColumn: String?
    ): List<JsonObject> = runCatching {
        selectRows(table, "cliente_id", value, orderColumn)
    }.getOrElse {
        selectRows(table, "client_id", value, orderColumn)
    }

    private suspend fun currentUid(): String? {
        supabase.auth.awaitInitialization()
        return supabase.auth.currentUserOrNull()?.id
    }

    private suspend fun currentSessionToken(): String? {
        supabase.auth.awaitInitialization()
        return supabase.auth.currentSessionOrNull()?.accessToken
    }

    private fun errorCode(error: Throwable): String = when {
        error is RestException && error.statusCode in setOf(401, 403) -> PortalErrors.SIN_SESION
        error.message?.contains("JWT", ignoreCase = true) == true -> PortalErrors.SIN_SESION
        else -> PortalErrors.RED
    }

    private fun failure(error: Throwable): PortalResult<Nothing> =
        PortalResult.Error(errorCode(error), PortalErrors.friendly(error))
}
