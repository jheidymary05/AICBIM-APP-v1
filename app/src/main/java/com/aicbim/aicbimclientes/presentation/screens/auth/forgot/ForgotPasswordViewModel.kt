package com.aicbim.aicbimclientes.presentation.screens.auth.forgot

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aicbim.aicbimclientes.di.AppContainer
import com.aicbim.aicbimclientes.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = false) }
    }

    fun onSendClick() {
        val state = _uiState.value
        val emailValid = state.email.isNotBlank() &&
            Patterns.EMAIL_ADDRESS.matcher(state.email).matches()

        if (!emailValid) {
            _uiState.update { it.copy(emailError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val success = authRepository.sendPasswordReset(state.email.trim())
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isSent = success,
                    errorMessage = if (!success) "No se pudo enviar el correo. Intenta de nuevo." else null
                )
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ForgotPasswordViewModel(AppContainer.authRepository) as T
            }
        }
    }
}

data class ForgotPasswordUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val isSent: Boolean = false,
    val emailError: Boolean = false,
    val errorMessage: String? = null
)
