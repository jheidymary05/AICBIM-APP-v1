package com.aicbim.aicbimclientes.presentation.screens.auth.login

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.data.security.SecurityLogger
import com.aicbim.aicbimclientes.di.AppContainer
import com.aicbim.aicbimclientes.domain.model.LoginResult
import com.aicbim.aicbimclientes.domain.repository.AuthRepository
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val securityLogger: SecurityLogger
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var loginAttempts = 0
    private val maxAttempts = 5
    private var lastAttemptTime = 0L
    private var lockedUntil = 0L

    fun onEmailChange(email: String) {
        val sanitized = email.filter { it.isLetterOrDigit() || it in "@._-%+" }.take(254)
        _uiState.update {
            it.copy(
                email = sanitized,
                emailError = false,
                errorMessage = null
            )
        }
    }

    fun onPasswordChange(password: String) {
        _uiState.update {
            it.copy(
                password = password,
                passwordError = false,
                errorMessage = null
            )
        }
    }

    fun onLoginClick() {
        val state = _uiState.value
        val now = System.currentTimeMillis()

        if (now < lockedUntil) {
            _uiState.update { it.copy(errorMessage = "Demasiados intentos. Espere 5 minutos.") }
            securityLogger.logSecurityEvent("LOGIN_RATE_LIMITED")
            return
        }
        if (lockedUntil > 0L) {
            lockedUntil = 0L
            loginAttempts = 0
        }
        if (now - lastAttemptTime < 1000) return
        lastAttemptTime = now

        val emailValid = state.email.isNotBlank() &&
            Patterns.EMAIL_ADDRESS.matcher(state.email).matches()
        val passwordValid = state.password.length >= 6

        if (!emailValid || !passwordValid) {
            _uiState.update {
                it.copy(
                    emailError = !emailValid,
                    passwordError = !passwordValid
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            when (val result = authRepository.signIn(state.email, state.password)) {
                is LoginResult.Success -> {
                    loginAttempts = 0
                    lockedUntil = 0L
                    _uiState.update { it.copy(isAuthenticated = true, isLoading = false) }
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val metadata = SupabaseClient.client.auth.currentUserOrNull()?.userMetadata
                            fun field(key: String) = metadata?.get(key)?.toString()?.trim('"')?.trim()
                                ?.takeIf { it.isNotBlank() && it != "null" }
                            AppContainer.clientPortalRepository.ensureClient(
                                nombre = field("company") ?: field("full_name") ?: state.email.substringBefore("@"),
                                tipo = field("client_type") ?: "empresa",
                                email = state.email.trim()
                            )
                        }
                    }
                }
                is LoginResult.Error -> {
                    loginAttempts++
                    if (loginAttempts >= maxAttempts) {
                        lockedUntil = now + 300_000L
                        securityLogger.logSecurityEvent("LOGIN_LOCKED")
                    }
                    val message = when (result) {
                        is LoginResult.Error.InvalidCredentials -> "Credenciales inválidas"
                        is LoginResult.Error.NetworkError -> "Error de conexión"
                        is LoginResult.Error.TooManyAttempts -> "Demasiados intentos. Espere 5 minutos."
                        else -> "Error de autenticación"
                    }
                    _uiState.update { it.copy(isLoading = false, errorMessage = message) }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeAuthenticatedFlag() {
        _uiState.update { it.copy(isAuthenticated = false, password = "") }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LoginViewModel(AppContainer.authRepository, AppContainer.securityLogger) as T
            }
        }
    }
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val emailError: Boolean = false,
    val passwordError: Boolean = false,
    val errorMessage: String? = null
)
