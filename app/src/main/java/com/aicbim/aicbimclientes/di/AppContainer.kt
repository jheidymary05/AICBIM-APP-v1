package com.aicbim.aicbimclientes.di

import android.content.Context
import com.aicbim.aicbimclientes.data.repository.AuthRepositoryImpl
import com.aicbim.aicbimclientes.data.repository.ClientPortalRepositoryImpl
import com.aicbim.aicbimclientes.data.repository.ProjectRepositoryImpl
import com.aicbim.aicbimclientes.data.security.PendingRequestStore
import com.aicbim.aicbimclientes.data.security.SecurityLogger
import com.aicbim.aicbimclientes.data.security.TokenManager
import com.aicbim.aicbimclientes.domain.repository.AuthRepository
import com.aicbim.aicbimclientes.domain.repository.ClientPortalRepository
import com.aicbim.aicbimclientes.domain.repository.ProjectRepository


object AppContainer {

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun context(): Context {
        require(::appContext.isInitialized) { "AppContainer.init(context) debe llamarse antes de usar el contenedor." }
        return appContext
    }

    val securityLogger: SecurityLogger by lazy { SecurityLogger(context()) }

    val tokenManager: TokenManager by lazy { TokenManager(context()) }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(tokenManager, securityLogger)
    }

    val projectRepository: ProjectRepository by lazy {
        ProjectRepositoryImpl()
    }

    val pendingRequestStore: PendingRequestStore by lazy {
        PendingRequestStore(context())
    }

    val clientPortalRepository: ClientPortalRepository by lazy {
        ClientPortalRepositoryImpl(pendingRequestStore, securityLogger)
    }
}