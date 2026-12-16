package com.echoesofchoice.app.ai

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

data class AuthSession(
  val accessToken: String,
  val refreshToken: String,
  val email: String,
  val userId: String,
)

sealed class AuthResult {
  data class Success(val session: AuthSession) : AuthResult()
  data class Message(val text: String) : AuthResult() // e.g., email confirmation needed
  data class Error(val message: String) : AuthResult()
}

class SupabaseAuthManager(context: Context) {
  private val prefs = context.getSharedPreferences("echoes_auth", Context.MODE_PRIVATE)
  private val refreshMutex = Mutex()
  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(25, TimeUnit.SECONDS)
    .retryOnConnectionFailure(true)
    .build()

  fun getSavedSession(): AuthSession? {
    val access = prefs.getString("access_token", null) ?: return null
    val refresh = prefs.getString("refresh_token", null) ?: return null
    val email = prefs.getString("email", "") ?: ""
    val userId = prefs.getString("user_id", "") ?: ""
    if (access.isBlank()) return null
    return AuthSession(access, refresh, email, userId)
  }

  private fun saveSession(session: AuthSession) {
    prefs.edit()
      .putString("access_token", session.accessToken)
      .putString("refresh_token", session.refreshToken)
      .putString("email", session.email)
      .putString("user_id", session.userId)
      .apply()
  }

  fun signOut() {
    prefs.edit().clear().apply()
  }

  suspend fun refreshSession(): AuthResult = withContext(Dispatchers.IO) {
    val initialToken = getSavedSession()?.accessToken
    refreshMutex.withLock {
      val current = getSavedSession() ?: return@withLock AuthResult.Error("No saved session.")
      // If another coroutine already refreshed the token while we waited, reuse it.
      if (!initialToken.isNullOrBlank() && current.accessToken != initialToken) {
        return@withLock AuthResult.Success(current)
      }
      if (current.refreshToken.isBlank()) {
        return@withLock AuthResult.Error("Session expired — please sign in again.")
      }
      val body = JSONObject().apply {
        put("refresh_token", current.refreshToken)
      }.toString()

      val req = Request.Builder()
        .url("${SupabaseConfig.SUPABASE_URL}/auth/v1/token?grant_type=refresh_token")
        .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
        .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

      executeAuthRequest(req, fallbackEmail = current.email)
    }
  }

  fun googleOAuthUrl(): String {
    val redirect = Uri.encode("com.echoesofchoice.app://login-callback")
    return "${SupabaseConfig.SUPABASE_URL}/auth/v1/authorize?provider=google&redirect_to=$redirect"
  }

  suspend fun completeOAuthCallback(uri: Uri): AuthResult = withContext(Dispatchers.IO) {
    val params = mutableMapOf<String, String>()
    listOfNotNull(uri.fragment, uri.query).forEach { raw ->
      raw.split("&").forEach { pair ->
        val idx = pair.indexOf('=')
        if (idx > 0) {
          val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
          val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
          params[k] = v
        }
      }
    }

    val err = params["error_description"] ?: params["error"]
    if (!err.isNullOrBlank()) {
      return@withContext AuthResult.Error(err)
    }

    val accessToken = params["access_token"].orEmpty()
    val refreshToken = params["refresh_token"].orEmpty()
    if (accessToken.isBlank()) {
      return@withContext AuthResult.Error("Google sign-in did not return a session.")
    }

    return@withContext try {
      val req = Request.Builder()
        .url("${SupabaseConfig.SUPABASE_URL}/auth/v1/user")
        .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
        .addHeader("Authorization", "Bearer $accessToken")
        .get()
        .build()

      client.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        val json = runCatching { JSONObject(raw) }.getOrNull()
        if (!resp.isSuccessful || json == null) {
          return@withContext AuthResult.Error("Could not load Google account (${resp.code}).")
        }
        val userId = json.optString("id", "")
        val email = json.optString("email", "")
        val session = AuthSession(accessToken, refreshToken, email, userId)
        saveSession(session)
        AuthResult.Success(session)
      }
    } catch (_: IOException) {
      AuthResult.Error("You're offline — Reconnect to finish Google sign-in.")
    }
  }

  suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
    val body = JSONObject().apply {
      put("email", email.trim())
      put("password", password)
    }.toString()

    val req = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/auth/v1/token?grant_type=password")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()

    executeAuthRequest(req, fallbackEmail = email.trim())
  }

  suspend fun signUp(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
    val body = JSONObject().apply {
      put("email", email.trim())
      put("password", password)
    }.toString()

    val req = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/auth/v1/signup")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()

    executeAuthRequest(req, fallbackEmail = email.trim(), isSignUp = true)
  }

  suspend fun sendPasswordReset(email: String): AuthResult = withContext(Dispatchers.IO) {
    val cleanEmail = email.trim()
    val body = JSONObject().apply {
      put("email", cleanEmail)
      put("redirect_to", "com.echoesofchoice.app://login-callback")
    }.toString()

    val req = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/auth/v1/recover")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()

    try {
      client.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        val json = runCatching { JSONObject(raw) }.getOrNull()
        if (!resp.isSuccessful) {
          val msg = json?.optString("error_description")
            ?.takeIf { it.isNotBlank() }
            ?: json?.optString("msg")?.takeIf { it.isNotBlank() }
            ?: "Could not send reset email (${resp.code})."
          return@withContext AuthResult.Error(msg)
        }
        AuthResult.Message("Reset link sent to $cleanEmail. Check your inbox or spam folder.")
      }
    } catch (e: IOException) {
      val msg = if (e is SocketTimeoutException) {
        "Request timed out — please try again."
      } else {
        "You're offline — Reconnect to send a reset email."
      }
      AuthResult.Error(msg)
    }
  }

  private fun executeAuthRequest(
    request: Request,
    fallbackEmail: String,
    isSignUp: Boolean = false,
  ): AuthResult {
    return try {
      client.newCall(request).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        val json = runCatching { JSONObject(raw) }.getOrNull()
        if (!resp.isSuccessful) {
          val rawMsg = json?.optString("error_description")
            ?.takeIf { it.isNotBlank() }
            ?: json?.optString("msg")?.takeIf { it.isNotBlank() }
            ?: "Authentication failed (${resp.code})."
          val msg = if (rawMsg.contains("Invalid login credentials", ignoreCase = true)) {
            "Wrong email or password. New here or used Google before? Tap Create Account or Continue with Google."
          } else {
            rawMsg
          }
          return AuthResult.Error(msg)
        }

        val accessToken = json?.optString("access_token", "").orEmpty()
        val refreshToken = json?.optString("refresh_token", "").orEmpty()
        val userObj = json?.optJSONObject("user")
        val userId = userObj?.optString("id", "").orEmpty()
        val email = userObj?.optString("email", fallbackEmail).orEmpty()

        if (accessToken.isBlank()) {
          if (isSignUp) {
            return AuthResult.Message("Account created. Check your email to confirm, then sign in.")
          }
          return AuthResult.Error("No session returned.")
        }

        val session = AuthSession(accessToken, refreshToken, email, userId)
        saveSession(session)
        AuthResult.Success(session)
      }
    } catch (e: IOException) {
      val msg = if (e is SocketTimeoutException) {
        "Sign-in timed out — please try again."
      } else {
        "You're offline — Reconnect to sign in."
      }
      AuthResult.Error(msg)
    }
  }
}
