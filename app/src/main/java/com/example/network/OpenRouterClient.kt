package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

@Serializable
private data class ChatMessage(val role: String, val content: String)

@Serializable
private data class OpenRouterRequest(
    val model: String,
    val messages: List<ChatMessage>
)

@Serializable
private data class OpenRouterChoiceMessage(val content: String? = null)

@Serializable
private data class OpenRouterChoice(val message: OpenRouterChoiceMessage? = null)

@Serializable
private data class OpenRouterResponse(val choices: List<OpenRouterChoice> = emptyList())

object OpenRouterClient {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun complete(apiKey: String, model: String, prompt: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://openrouter.ai/api/v1/chat/completions")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
                val payload = json.encodeToString(
                    OpenRouterRequest(
                        model = model,
                        messages = listOf(ChatMessage(role = "user", content = prompt))
                    )
                )
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("API Error $code")
                }
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                val parsed = json.decodeFromString<OpenRouterResponse>(body)
                parsed.choices.firstOrNull()?.message?.content?.takeIf { it.isNotBlank() }
                    ?: "پاسخی دریافت نشد."
            }
        }
}
