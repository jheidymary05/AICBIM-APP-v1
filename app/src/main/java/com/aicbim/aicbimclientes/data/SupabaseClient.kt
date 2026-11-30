package com.aicbim.aicbimclientes.data

import com.aicbim.aicbimclientes.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClient {
    private val url = BuildConfig.SUPABASE_URL.trim()
    private val key = BuildConfig.SUPABASE_KEY.trim()

    init {
        require(url.isNotBlank()) { "Falta SUPABASE_URL en la configuración de la app." }
        require(key.isNotBlank()) { "Falta SUPABASE_KEY en la configuración de la app." }
    }

    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = url,
        supabaseKey = key
    ) {
        install(Auth)
        install(Postgrest)
    }
}