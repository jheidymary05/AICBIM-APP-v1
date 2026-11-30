package com.aicbim.aicbimclientes.domain.model

sealed class ValidationResult {
    data object Success : ValidationResult()
    data class Failure(val errors: List<ValidationError>) : ValidationResult()
}

enum class ValidationError {
    EmptyEmail, InvalidEmailFormat, EmptyPassword, PasswordTooShort
}