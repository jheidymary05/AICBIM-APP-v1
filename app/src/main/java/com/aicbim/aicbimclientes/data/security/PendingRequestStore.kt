package com.aicbim.aicbimclientes.data.security

import android.content.Context
import androidx.core.content.edit
import com.aicbim.aicbimclientes.domain.model.SolicitudNueva
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class PendingSolicitud(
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

class PendingRequestStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("aicbim_pending", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun all(): List<SolicitudNueva> = runCatching {
        val raw = prefs.getString(KEY, null) ?: return@runCatching emptyList()
        json.decodeFromString<List<PendingSolicitud>>(raw).map {
            SolicitudNueva(
                id = it.id,
                titulo = it.titulo,
                descripcion = it.descripcion,
                tipo = it.tipo,
                unidad = it.unidad,
                cantidad = it.cantidad,
                ubicacion = it.ubicacion,
                fechaDeseada = it.fechaDeseada,
                clienteId = it.clienteId
            )
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun save(request: SolicitudNueva) {
        val updated = all().filterNot { it.id == request.id }.map(::fromDomain) + fromDomain(request)
        prefs.edit(commit = true) { putString(KEY, json.encodeToString(updated.takeLast(50))) }
    }

    @Synchronized
    fun remove(id: String) {
        val updated = all().filterNot { it.id == id }.map(::fromDomain)
        prefs.edit(commit = true) { putString(KEY, json.encodeToString(updated)) }
    }

    private fun fromDomain(request: SolicitudNueva) = PendingSolicitud(
        id = request.id,
        titulo = request.titulo,
        descripcion = request.descripcion,
        tipo = request.tipo,
        unidad = request.unidad,
        cantidad = request.cantidad,
        ubicacion = request.ubicacion,
        fechaDeseada = request.fechaDeseada,
        clienteId = request.clienteId
    )

    private companion object {
        const val KEY = "solicitudes_pendientes"
    }
}
