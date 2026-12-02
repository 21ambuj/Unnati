package com.shrishtiias.studentmanager.domain.repository

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firestore: FirebaseFirestore
) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("is_dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()
    
    fun setDarkMode(isDark: Boolean) {
        prefs.edit().putBoolean("is_dark_mode", isDark).apply()
        _isDarkMode.value = isDark
    }

    private val _isBiometricEnabled = MutableStateFlow(prefs.getBoolean("is_biometric_enabled", false))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    fun setBiometricEnabled(isEnabled: Boolean) {
        prefs.edit().putBoolean("is_biometric_enabled", isEnabled).apply()
        _isBiometricEnabled.value = isEnabled
    }

    private val _geminiApiKey = MutableStateFlow(prefs.getString("gemini_api_key", "").orEmpty())
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    init {
        try {
            firestore.collection("app_config").document("ai")
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null && snapshot.exists()) {
                        val remoteKey = snapshot.getString("geminiApiKey").orEmpty()
                        if (remoteKey.isNotBlank() && remoteKey != _geminiApiKey.value) {
                            prefs.edit().putString("gemini_api_key", remoteKey).apply()
                            _geminiApiKey.value = remoteKey
                        }
                    }
                }
        } catch (e: Exception) {
            // Ignore offline errors
        }
    }

    fun setGeminiApiKey(key: String) {
        val cleanKey = key.trim()
        prefs.edit().putString("gemini_api_key", cleanKey).apply()
        _geminiApiKey.value = cleanKey
        try {
            firestore.collection("app_config").document("ai")
                .set(
                    mapOf(
                        "geminiApiKey" to cleanKey,
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
        } catch (e: Exception) {
            // Best effort remote sync
        }
    }

    suspend fun testGeminiKey(key: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = key.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(Exception("API Key cannot be blank"))
        }
        val models = listOf("gemini-2.0-flash", "gemini-2.5-flash", "gemini-1.5-flash")
        var lastError: String = "Unable to connect"
        for (model in models) {
            try {
                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$cleanKey"
                val conn = URL(endpoint).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 7000
                conn.readTimeout = 9000
                conn.doOutput = true

                val jsonBody = JSONObject().apply {
                    val parts = JSONArray().apply {
                        put(JSONObject().apply { put("text", "Say hello in one word") })
                    }
                    val contents = JSONArray().apply {
                        put(JSONObject().apply { put("parts", parts) })
                    }
                    put("contents", contents)
                }

                OutputStreamWriter(conn.outputStream).use { it.write(jsonBody.toString()) }

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    return@withContext Result.success("Connected to UNNATI AI ($model)!")
                } else {
                    val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                    lastError = "HTTP ${conn.responseCode}: $err"
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Network error"
            }
        }
        Result.failure(Exception(lastError))
    }
}
