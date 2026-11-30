package com.aicbim.aicbimclientes.presentation.screens.quotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aicbim.aicbimclientes.di.AppContainer
import com.aicbim.aicbimclientes.domain.model.NotificacionCliente
import com.aicbim.aicbimclientes.domain.model.PortalErrors
import com.aicbim.aicbimclientes.domain.model.PortalResult
import com.aicbim.aicbimclientes.domain.model.Publicacion
import com.aicbim.aicbimclientes.domain.model.PublicacionArchivo
import com.aicbim.aicbimclientes.domain.model.SolicitudNueva
import com.aicbim.aicbimclientes.domain.model.SolicitudServicio
import com.aicbim.aicbimclientes.domain.repository.ClientPortalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class QuoteDownload(val url: String, val nombre: String)

data class QuotesUiState(
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isResponding: Boolean = false,
    val solicitudes: List<SolicitudServicio> = emptyList(),
    val publicaciones: List<Publicacion> = emptyList(),
    val notificaciones: List<NotificacionCliente> = emptyList(),
    val pendingCount: Int = 0,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val download: QuoteDownload? = null
)

class QuotesViewModel(
    private val repository: ClientPortalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuotesUiState())
    val uiState: StateFlow<QuotesUiState> = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            repository.retryPending()
            val solicitudes = when (val result = repository.getSolicitudes()) {
                is PortalResult.Success -> result.value
                is PortalResult.Error -> emptyList()
            }
            val publicaciones = when (val result = repository.getPublicaciones()) {
                is PortalResult.Success -> result.value
                is PortalResult.Error -> emptyList()
            }
            val notificaciones = when (val result = repository.getNotificaciones()) {
                is PortalResult.Success -> result.value
                is PortalResult.Error -> emptyList()
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        solicitudes = solicitudes,
                        publicaciones = publicaciones,
                        notificaciones = notificaciones,
                        pendingCount = repository.pendingRequests().size
                    )
                }
            }
        }
    }

    fun crearSolicitud(
        titulo: String,
        descripcion: String,
        tipo: String,
        unidad: String,
        cantidad: Double,
        ubicacion: String,
        fechaDeseada: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSending = true) }
            val request = SolicitudNueva(
                id = UUID.randomUUID().toString(),
                titulo = titulo.trim(),
                descripcion = descripcion.trim(),
                tipo = tipo,
                unidad = unidad,
                cantidad = cantidad,
                ubicacion = ubicacion.trim(),
                fechaDeseada = fechaDeseada.trim()
            )
            when (val result = repository.createSolicitud(request)) {
                is PortalResult.Success -> {
                    load()
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                isSending = false,
                                successMessage = "Solicitud enviada. La hora del envío quedó registrada.",
                                errorMessage = null
                            )
                        }
                    }
                }
                is PortalResult.Error -> withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = if (result.code == PortalErrors.RED) "Solicitud guardada para reenviar cuando vuelva la conexión." else result.message
                        )
                    }
                }
            }
        }
    }

    fun responder(publicacion: Publicacion, acepta: Boolean, motivo: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isResponding = true) }
            when (val result = repository.responder(publicacion, acepta, motivo)) {
                is PortalResult.Success -> {
                    load()
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                isResponding = false,
                                successMessage = if (acepta) "Cotización aceptada." else "Cotización rechazada.",
                                errorMessage = null
                            )
                        }
                    }
                }
                is PortalResult.Error -> withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isResponding = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun descargar(archivo: PublicacionArchivo) {
        viewModelScope.launch(Dispatchers.IO) {
            when (val result = repository.signedUrl(archivo.bucket ?: "entregables", archivo.rutaStorage)) {
                is PortalResult.Success -> withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(download = QuoteDownload(result.value, archivo.nombre)) }
                }
                is PortalResult.Error -> withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
            }
        }
    }

    fun marcarNotificacionLeida(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markNotificacionLeida(id)
            load()
        }
    }

    fun notifyDeepLinkMissing() = _uiState.update {
        it.copy(errorMessage = "No se encontró la cotización del enlace.")
    }

    fun consumeDownload() = _uiState.update { it.copy(download = null) }

    fun consumeError() = _uiState.update { it.copy(errorMessage = null) }

    fun consumeSuccess() = _uiState.update { it.copy(successMessage = null) }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return QuotesViewModel(AppContainer.clientPortalRepository) as T
            }
        }
    }
}
