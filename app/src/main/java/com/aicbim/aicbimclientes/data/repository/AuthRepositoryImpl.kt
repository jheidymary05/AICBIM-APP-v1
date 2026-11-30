package com.aicbim.aicbimclientes.data.repository

import com.aicbim.aicbimclientes.BuildConfig
import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.data.security.SecurityLogger
import com.aicbim.aicbimclientes.data.security.TokenManager
import com.aicbim.aicbimclientes.domain.model.LoginResult
import com.aicbim.aicbimclientes.domain.model.SecureUser
import com.aicbim.aicbimclientes.domain.repository.AuthRepository
import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepositoryImpl(
    private val tokenManager: TokenManager,
    private val securityLogger: SecurityLogger
) : AuthRepository {

    override suspend fun signIn(email: String, password: String): LoginResult {
        return try {
            withContext(Dispatchers.IO) {
                SupabaseClient.client.auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
            }

            val session = SupabaseClient.client.auth.currentSessionOrNull()
            val user = SupabaseClient.client.auth.currentUserOrNull()

            session?.accessToken?.let {
                tokenManager.saveToken(it)
            }

            securityLogger.logAuthEvent("LOGIN_SUCCESS", email)
            LoginResult.Success(SecureUser(
                id = user?.id ?: "",
                email = email
            ))

        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e("AIC_BIM_AUTH", "Error real de login: ${e.message}", e)
            }
            securityLogger.logAuthEvent("LOGIN_ERROR", email)
            when {
                e is RestException && e.statusCode in setOf(401, 403) -> LoginResult.Error.InvalidCredentials
                e.message?.contains("Invalid login credentials", ignoreCase = true) == true -> LoginResult.Error.InvalidCredentials
                e is HttpRequestTimeoutException || e is HttpRequestException -> LoginResult.Error.NetworkError
                else -> LoginResult.Error.Unknown
            }
        }
    }

    override suspend fun signOut() {
        try {
            withContext(Dispatchers.IO) {
                SupabaseClient.client.auth.signOut()
            }
            securityLogger.logAuthEvent("LOGOUT", "user")
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e("AIC_BIM_AUTH", "Error real al cerrar sesión: ${e.message}", e)
            }
        } finally {
            tokenManager.clearToken()
        }
    }

    override fun isAuthenticated(): Boolean = tokenManager.isSessionValid()

    override suspend fun sendPasswordReset(email: String): Boolean {
        return try {
            withContext(Dispatchers.IO) {
                SupabaseClient.client.auth.resetPasswordForEmail(email.trim())
            }
            securityLogger.logAuthEvent("PASSWORD_RESET_REQUESTED", email)
            true
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e("AIC_BIM_AUTH", "Error real al enviar reset: ${e.message}", e)
            }
            false
        }
    }
}