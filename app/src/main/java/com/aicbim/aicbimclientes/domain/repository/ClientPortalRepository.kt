package com.aicbim.aicbimclientes.domain.repository

import com.aicbim.aicbimclientes.domain.model.ClienteCuenta
import com.aicbim.aicbimclientes.domain.model.NotificacionCliente
import com.aicbim.aicbimclientes.domain.model.Project
import com.aicbim.aicbimclientes.domain.model.PortalResult
import com.aicbim.aicbimclientes.domain.model.Publicacion
import com.aicbim.aicbimclientes.domain.model.SolicitudNueva
import com.aicbim.aicbimclientes.domain.model.SolicitudServicio

interface ClientPortalRepository {
    suspend fun currentClient(): PortalResult<ClienteCuenta>
    suspend fun ensureClient(nombre: String, tipo: String, email: String?): PortalResult<ClienteCuenta>
    suspend fun createSolicitud(request: SolicitudNueva): PortalResult<String>
    suspend fun retryPending(): Int
    suspend fun getSolicitudes(): PortalResult<List<SolicitudServicio>>
    suspend fun getPublicaciones(): PortalResult<List<Publicacion>>
    suspend fun responder(publicacion: Publicacion, acepta: Boolean, motivo: String): PortalResult<Unit>
    suspend fun getNotificaciones(): PortalResult<List<NotificacionCliente>>
    suspend fun markNotificacionLeida(id: String)
    suspend fun signedUrl(bucket: String, path: String): PortalResult<String>
    suspend fun getProjects(): PortalResult<List<Project>>
    fun audit(action: String, reference: String)
    fun pendingRequests(): List<SolicitudNueva>
}
