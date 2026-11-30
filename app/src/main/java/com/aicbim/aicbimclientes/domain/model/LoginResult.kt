package com.aicbim.aicbimclientes.domain.model

sealed class LoginResult {
    data class Success(val user: SecureUser) : LoginResult()
    sealed class Error : LoginResult() {
        data object InvalidCredentials : Error()
        data object NetworkError : Error()
        data object TooManyAttempts : Error()
        data object Unknown : Error()
    }
}