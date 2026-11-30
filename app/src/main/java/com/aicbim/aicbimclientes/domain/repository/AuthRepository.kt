package com.aicbim.aicbimclientes.domain.repository

import com.aicbim.aicbimclientes.domain.model.LoginResult

interface AuthRepository {
    suspend fun signIn(email: String, password: String): LoginResult
    suspend fun signOut()
    fun isAuthenticated(): Boolean
    suspend fun sendPasswordReset(email: String): Boolean
}