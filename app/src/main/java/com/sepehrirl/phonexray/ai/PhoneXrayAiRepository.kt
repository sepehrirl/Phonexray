package com.sepehrirl.phonexray.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

class PhoneXrayAiRepository(context: Context) {
    private val appContext = context.applicationContext

    companion object {
        const val BASE_URL = "https://phone-xray-ai-staging.sepehr2sodoury.workers.dev"
        const val MAX_MESSAGE_CHARS = 4_000
        const val MAX_HISTORY = MAX_AI_REQUEST_HISTORY_MESSAGES
        const val MAX_CONTEXT_CHARS = MAX_AI_REQUEST_CONTEXT_CHARS
        const val MAX_REQUEST_BODY_BYTES = MAX_AI_REQUEST_BODY_BYTES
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
        val connection = (URL("$BASE_URL/health").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                AiServiceStatus.SERVICE_UNAVAILABLE
            } else {
                val response = readAiResponseBody(connection.inputStream)
                if (JSONObject(response).optString("status") == "ok") {
                    AiServiceStatus.READY
                } else {
                    AiServiceStatus.SERVICE_UNAVAILABLE
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            AiServiceStatus.SERVICE_UNAVAILABLE
        } finally {
            connection.disconnect()
        }
    }

    suspend fun sendMessage(
        messages: List<AiChatMessage>,
        diagnosticsContext: String? = null
    ): AiChatResult = withContext(Dispatchers.IO) {
        require(messages.isNotEmpty()) { "empty_message" }
        require(messages.size <= MAX_HISTORY) { "too_many_messages" }
        require(messages.all {
            it.role in setOf("user", "assistant") &&
                it.content.isNotBlank() &&
                it.content.length <= MAX_MESSAGE_CHARS
        }) { "invalid_message" }
        require(messages.last().role == "user") { "last_message_must_be_user" }
        if (!hasValidatedInternet()) throw AiServiceException("offline")

        val boundedContext = limitAiDiagnosticsContext(diagnosticsContext)
        var selectedMessages = selectAiMessagesWithinBudget(messages, boundedContext)
        if (selectedMessages.isEmpty()) throw AiServiceException("request_too_large")

        var payload: JSONObject
        var payloadJson: String
        while (true) {
            val messageArray = JSONArray()
            selectedMessages.forEach { message ->
                messageArray.put(JSONObject().put("role", message.role).put("content", message.content))
            }
            payload = JSONObject().put("messages", messageArray)
            if (!boundedContext.isNullOrBlank()) payload.put("diagnosticsContext", boundedContext)
            payloadJson = payload.toString()
            if (payloadJson.toByteArray(Charsets.UTF_8).size <= MAX_REQUEST_BODY_BYTES) break
            if (selectedMessages.size <= 1) throw AiServiceException("request_too_large")
            selectedMessages = selectedMessages.drop(1)
        }

        val connection = (URL("$BASE_URL/v1/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 120_000
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PhoneXray-Android")
        }
        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payloadJson) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = readAiResponseBody(stream)
            if (code !in 200..299) {
                val errorCode = runCatching {
                    JSONObject(body).getJSONObject("error").optString("code")
                }.getOrNull()?.takeIf { it.isNotBlank() }
                throw AiServiceException(errorCode ?: "http_$code")
            }

            val response = try {
                JSONObject(body)
            } catch (failure: Exception) {
                throw AiServiceException("invalid_response", failure)
            }
            val reply = response.optString("reply").trim()
            if (reply.isBlank()) throw AiServiceException("empty_model_response")
            AiChatResult(
                reply = reply,
                model = response.optString("model").ifBlank { "Cloudflare Workers AI" }
            )
        } catch (failure: AiServiceException) {
            throw failure
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: SocketTimeoutException) {
            throw AiServiceException("timeout", failure)
        } catch (failure: UnknownHostException) {
            throw AiServiceException("network_error", failure)
        } catch (failure: IOException) {
            throw AiServiceException("network_error", failure)
        } catch (failure: Exception) {
            throw AiServiceException("request_failed", failure)
        } finally {
            connection.disconnect()
        }
    }
}

class AiServiceException(
    val errorCode: String,
    cause: Throwable? = null
) : Exception(errorCode, cause)
