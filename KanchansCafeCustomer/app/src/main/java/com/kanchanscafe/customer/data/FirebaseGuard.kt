package com.kanchanscafe.customer.data

import android.content.Context
import com.google.firebase.FirebaseApp

object FirebaseGuard {
    fun isFirebaseConfigured(context: Context): Boolean {
        return try {
            val apps = FirebaseApp.getApps(context)
            val app = apps.firstOrNull() ?: FirebaseApp.initializeApp(context)
            val apiKey = app?.options?.apiKey.orEmpty()
            app != null && apiKey.isNotBlank() && !apiKey.contains("Placeholder", ignoreCase = true)
        } catch (_: Throwable) {
            false
        }
    }
}
