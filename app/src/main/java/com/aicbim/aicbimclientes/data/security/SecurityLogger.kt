package com.aicbim.aicbimclientes.data.security

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.aicbim.aicbimclientes.BuildConfig
import java.time.Instant

class SecurityLogger(context: Context) {
    private val tag = "SecurityAudit"
    private val prefs = context.applicationContext.getSharedPreferences("aicbim_audit", Context.MODE_PRIVATE)

    fun logAuthEvent(event: String, userId: String) {
        val sanitized = userId.take(3) + "***"
        persist("[$event] User: $sanitized")
        if (BuildConfig.DEBUG) Log.i(tag, "[$event] User: $sanitized")
    }

    fun logSecurityEvent(event: String) {
        persist("[SECURITY] $event")
        if (BuildConfig.DEBUG) Log.w(tag, "[SECURITY] $event")
    }

    fun logClientEvent(event: String, reference: String) {
        val safeReference = reference.take(8)
        persist("[CLIENT] $event ref=$safeReference")
        if (BuildConfig.DEBUG) Log.i(tag, "[CLIENT] $event ref=$safeReference")
    }

    fun events(): List<String> = runCatching {
        prefs.getString(KEY, null)?.lineSequence()?.toList() ?: emptyList()
    }.getOrDefault(emptyList())

    private fun persist(entry: String) {
        runCatching {
            val updated = (events() + "${Instant.now()} $entry").takeLast(100)
            prefs.edit(commit = true) { putString(KEY, updated.joinToString("\n")) }
        }
    }

    private companion object {
        const val KEY = "eventos"
    }
}
