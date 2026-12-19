package com.sepehrirl.phonexray.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class PhoneXrayAiRepository(context: Context) {
    private val appContext = context.applicationContext

    companion object {
        const val BASE_URL = "https://phone-xray-ai.sepehr2sodoury.workers.dev"
        const val MAX_MESSAGE_CHARS = 4_000
        const val MAX_HISTORY = 12
    }

    fun hasValidatedInternet(): Boolean {
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun checkStatus(): AiServiceStatus = withContext(Dispatchers.IO) {
        if (!hasValidatedInternet()) return@withContext AiServiceStatus.OFFLINE
        try {
            val connection = (URL("$BASE_URL/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                instanceFollowRedirects = false
            }
            try {
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    if (JSONObject(response).optString("status") == "ok") {
                        AiServiceStatus.READY
                    } else {
                        AiServiceStatus.SERVICE_UNAVAILABLE
                    }
                } else {
                    AiServiceStatus.SERVICE_UNAVAILABLE
                }
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            AiServiceStatus.SERVICE_UNAVAILABLE
        }
    }

    suspend fun sendMessage(
        messages: List<AiChatMessage>,
        diagnosticsContext: String? = null
    ): AiChatResult = withContext(Dispatchers.IO) {
        require(messages.isNotEmpty()) { "empty_message" }
        require(messages.size <= MAX_HISTORY) { "too_many_messages" }
        require(messages.all { it.role in setOf("user", "assistant") && it.content.isNotBlank() && it.content.length <= MAX_MESSAGE_CHARS }) {
            "invalid_message"
        }
        require(messages.last().role == "user") { "last_message_must_be_user" }
        require(diagnosticsContext == null || diagnosticsContext.length <= 3_000) { "diagnostics_context_too_large" }

        val messageArray = JSONArray()
        messages.forEach { message ->
            messageArray.put(JSONObject().put("role", message.role).put("content", message.content))
        }
        val payload = JSONObject().put("messages", messageArray)
        if (!diagnosticsContext.isNullOrBlank()) payload.put("diagnosticsContext", diagnosticsContext)

        val connection = (URL("$BASE_URL/v1/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errorCode = runCatching { JSONObject(body).getJSONObject("error").optString("code") }.getOrNull()
                throw AiServiceException(errorCode ?: "http_$code")
            }
            val response = JSONObject(body)
            val reply = response.optString("reply").trim()
            if (reply.isBlank()) throw AiServiceException("empty_response")
            AiChatResult(reply = reply, model = response.optString("model", "Cloudflare Workers AI"))
        } finally {
            connection.disconnect()
        }
    }
}

class AiServiceException(val errorCode: String) : Exception(errorCode)
