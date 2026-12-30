package com.leon.be_nobat.ui.activities.auth

import android.content.Context
import android.content.Intent
import com.leon.be_nobat.data.local.TokenManager
import com.leon.be_nobat.data.remote.BeNobatApiClient
import com.leon.be_nobat.ui.activities.LoginActivity
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Shared logout helper used by both customer and admin surfaces.
 *
 * Calling [logoutAndRestart] clears the local session synchronously before
 * routing directly to [LoginActivity] (skipping the splash screen and
 * avoiding any race condition where [StartActivity] could read a stale token).
 * The server-side `/auth/logout` call is best-effort in the background using
 * the captured token so clearing local storage never drops the auth header.
 */
object LogoutHelper {
    fun logoutAndRestart(context: Context) {
        val koin = org.koin.core.context.GlobalContext.getOrNull()
        val apiClient = koin?.getOrNull<BeNobatApiClient>()
        val tokenManager = koin?.getOrNull<TokenManager>()

        // Capture the token before clearing local storage so the background revocation
        // request still carries Authorization: Bearer <token>.
        val capturedToken = tokenManager?.let { tm ->
            runBlocking(Dispatchers.IO) {
                val token = runCatching { tm.userToken.first() }.getOrNull()
                runCatching { tm.clear() }
                token
            }
        }

        if (apiClient != null && !capturedToken.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    apiClient.client.post("${apiClient.baseUrl}/auth/logout") {
                        header(HttpHeaders.Authorization, "Bearer $capturedToken")
                    }
                }
            }
        }

        val intent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }
}
