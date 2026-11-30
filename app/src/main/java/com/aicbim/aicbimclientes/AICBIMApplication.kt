package com.aicbim.aicbimclientes

import android.app.Application
import com.aicbim.aicbimclientes.di.AppContainer

class AICBIMApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
    }
}