package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    private const val PLACEHOLDER_URL = "https://your-project.supabase.co"
    private const val PLACEHOLDER_KEY = "YOUR_SUPABASE_ANON_KEY"

    val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = rawUrl.startsWith("https://") &&
            rawUrl != PLACEHOLDER_URL &&
            !rawUrl.contains("your-project") &&
            anonKey.isNotBlank() &&
            anonKey != PLACEHOLDER_KEY

    val retrofitBaseUrl: String
        get() = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            "$rawUrl/"
        } else {
            "$PLACEHOLDER_URL/"
        }

    fun publicStorageUrl(bucket: String, objectPath: String): String =
        "$rawUrl/storage/v1/object/public/$bucket/$objectPath"
}
