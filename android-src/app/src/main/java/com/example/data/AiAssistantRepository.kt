package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val MNAI_PROXY_ENDPOINT =
    "https://qibroo-ask-ai-mnai-proxy-meowqara-brow-hard8kexe-9731s-projects.vercel.app/api/qibroo-ai"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

class AiAssistantRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun streamReply(
        history: List<AiMessage>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val messages = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put("content", AiSiteLauncher.SYSTEM_INSTRUCTION)
            )
            history
                .filter { !it.isError && it.text.isNotBlank() }
                .takeLast(12)
                .forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", if (msg.isUser) "user" else "assistant")
                            .put("content", msg.text)
                    )
                }
            put(
                JSONObject()
                    .put("role", "user")
                    .put("content", userPrompt)
            )
        }

        val payload = JSONObject()
            .put("messages", messages)
            .toString()

        val request = Request.Builder()
            .url(MNAI_PROXY_ENDPOINT)
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body
                ?: throw IOException("MNAI couldn't respond right now. Please try again.")

            if (!response.isSuccessful) {
                throw IOException("MNAI is temporarily unavailable. Please tap send to retry.")
            }

            val contentType = response.header("Content-Type").orEmpty().lowercase()
            val accumulated = StringBuilder()

            if ("text/event-stream" in contentType) {
                val reader = body.charStream().buffered()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue

                    val delta = extractStreamDelta(data)
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        val snapshot = accumulated.toString()
                        withContext(Dispatchers.Main) {
                            onChunk(snapshot)
                        }
                    }
                }
            } else {
                val raw = body.string().trim()
                if (raw.startsWith("data:")) {
                    raw.lineSequence().forEach { line ->
                        val trimmed = line.trim()
                        if (trimmed.startsWith("data:")) {
                            val data = trimmed.removePrefix("data:").trim()
                            if (data != "[DONE]" && data.isNotEmpty()) {
                                extractStreamDelta(data)?.let { accumulated.append(it) }
                            }
                        }
                    }
                } else {
                    extractMessageContent(raw)?.let { accumulated.append(it) }
                }
                if (accumulated.isNotEmpty()) {
                    val snapshot = accumulated.toString()
                    withContext(Dispatchers.Main) {
                        onChunk(snapshot)
                    }
                }
            }

            accumulated.toString()
        }
    }

    private fun extractStreamDelta(jsonStr: String): String? = try {
        val root = JSONObject(jsonStr)
        val choices = root.optJSONArray("choices") ?: return null
        if (choices.length() == 0) return null
        val first = choices.getJSONObject(0)
        val delta = first.optJSONObject("delta")
        delta?.optString("content")?.takeIf { it.isNotEmpty() }
            ?: first.optJSONObject("message")?.optString("content")?.takeIf { it.isNotEmpty() }
            ?: first.optString("text").takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }

    private fun extractMessageContent(jsonStr: String): String? = try {
        val root = JSONObject(jsonStr)
        val choices = root.optJSONArray("choices")
        if (choices != null && choices.length() > 0) {
            choices.getJSONObject(0)
                .optJSONObject("message")
                ?.optString("content")
                ?.takeIf { it.isNotEmpty() }
        } else {
            root.optString("content").takeIf { it.isNotEmpty() }
                ?: root.optString("reply").takeIf { it.isNotEmpty() }
        }
    } catch (_: Exception) {
        null
    }
}
