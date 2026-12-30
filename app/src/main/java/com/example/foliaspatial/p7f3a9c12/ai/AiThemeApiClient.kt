package com.example.foliaspatial.p7f3a9c12.ai

import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.AiProviderProtocol
import com.example.foliaspatial.p7f3a9c12.model.AiThemeSettings
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Multi-protocol HTTP client for AI Theme generation supporting:
 * - OpenAI-compatible (`/v1/chat/completions`, including DeepSeek, Qwen, SiliconFlow, Ollama, relays)
 * - Google Gemini native (`generateContent`)
 * - Anthropic Claude native (`/v1/messages`)
 */
class AiThemeApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build(),
) {

    suspend fun generateDualTheme(
        settings: AiThemeSettings,
        track: TrackItem,
        lyrics: List<LyricLine>,
        isPureMusic: Boolean,
    ): Result<AiDualTheme> = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("请先在「设置 → AI 主题」填入 API Key"))
        }
        val effectivePure = isPureMusic || lyrics.isEmpty()
        val snippet = AiThemeProtocol.buildLyricSnippet(track, lyrics, effectivePure)
        val sourcePrompt = AiThemeProtocol.buildThemeSourcePrompt(snippet, effectivePure, track.title)
        val model = settings.model.trim().ifBlank { settings.protocol.defaultModel }
        val providerLabel = when (settings.protocol) {
            AiProviderProtocol.GEMINI -> "Google Gemini"
            AiProviderProtocol.ANTHROPIC -> "Anthropic Claude"
            AiProviderProtocol.OPENAI_COMPATIBLE -> "OpenAI 兼容"
        }

        val rawTextResult = runCatching {
            when (settings.protocol) {
                AiProviderProtocol.OPENAI_COMPATIBLE ->
                    callOpenAiCompatible(settings.apiUrl, apiKey, model, AiThemeProtocol.THEME_GENERATION_PROMPT_PREFIX, sourcePrompt, jsonMode = true, maxTokens = 2600)
                AiProviderProtocol.GEMINI ->
                    callGemini(settings.apiUrl, apiKey, model, AiThemeProtocol.THEME_GENERATION_PROMPT_PREFIX, sourcePrompt, jsonMode = true, maxTokens = 2600)
                AiProviderProtocol.ANTHROPIC ->
                    callAnthropic(settings.apiUrl, apiKey, model, AiThemeProtocol.THEME_GENERATION_PROMPT_PREFIX, sourcePrompt, maxTokens = 2600)
            }
        }

        val rawText = rawTextResult.getOrElse { err ->
            val msg = redactSecret(err.message ?: "请求失败", apiKey).take(260)
            return@withContext Result.failure(IllegalStateException(msg, err))
        }

        AiThemeProtocol.parseAndSanitizeDualTheme(rawText, defaultProvider = providerLabel)
    }

    suspend fun testConnection(settings: AiThemeSettings): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("请先输入 API Key"))
        }
        val model = settings.model.trim().ifBlank { settings.protocol.defaultModel }
        val startedMs = System.currentTimeMillis()
        runCatching {
            when (settings.protocol) {
                AiProviderProtocol.OPENAI_COMPATIBLE ->
                    callOpenAiCompatible(settings.apiUrl, apiKey, model, null, "Reply with OK", jsonMode = false, maxTokens = 32)
                AiProviderProtocol.GEMINI ->
                    callGemini(settings.apiUrl, apiKey, model, null, "Reply with OK", jsonMode = false, maxTokens = 32)
                AiProviderProtocol.ANTHROPIC ->
                    callAnthropic(settings.apiUrl, apiKey, model, null, "Reply with OK", maxTokens = 32)
            }
            val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
            "连接成功 · $model (${elapsedMs}ms)"
        }.recoverCatching { err ->
            throw IllegalStateException(redactSecret(err.message ?: "连接失败", apiKey).take(240), err)
        }
    }

    private fun callOpenAiCompatible(
        rawUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String?,
        userPrompt: String,
        jsonMode: Boolean,
        maxTokens: Int,
    ): String {
        val url = normalizeOpenAiChatUrl(rawUrl)
        val firstAttempt = executeOpenAiRequest(url, apiKey, model, systemPrompt, userPrompt, jsonMode, maxTokens)
        if (firstAttempt.isSuccess) return firstAttempt.getOrThrow()

        val err = firstAttempt.exceptionOrNull()
        val msg = err?.message.orEmpty()
        if (jsonMode && shouldRetryWithoutResponseFormat(msg)) {
            return executeOpenAiRequest(url, apiKey, model, systemPrompt, userPrompt, jsonMode = false, maxTokens = maxTokens)
                .getOrThrow()
        }
        throw err ?: IllegalStateException("OpenAI 兼容接口请求失败")
    }

    private fun executeOpenAiRequest(
        url: String,
        apiKey: String,
        model: String,
        systemPrompt: String?,
        userPrompt: String,
        jsonMode: Boolean,
        maxTokens: Int,
    ): Result<String> = runCatching {
        val messages = JSONArray().apply {
            if (!systemPrompt.isNullOrBlank()) {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }
        val bodyJson = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("max_tokens", maxTokens)
        if (systemPrompt != null) {
            bodyJson.put("temperature", 0.7)
        }
        if (jsonMode) {
            bodyJson.put("response_format", JSONObject().put("type", "json_object"))
        }

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = extractErrorDetail(rawBody).ifBlank { resp.message }
                throw IllegalStateException("HTTP ${resp.code}: ${redactSecret(detail, apiKey)}")
            }
            val data = JSONObject(rawBody)
            val choice = data.optJSONArray("choices")?.optJSONObject(0)
                ?: throw IllegalStateException("模型未返回 choices 内容")
            val message = choice.optJSONObject("message")
            val refusal = message?.optString("refusal", "")?.trim().orEmpty()
            if (refusal.isNotEmpty()) {
                throw IllegalStateException("模型拒绝请求：$refusal")
            }
            val text = extractOpenAiMessageText(message)
            if (text.isBlank()) {
                val reasoningTokens = data.optJSONObject("usage")
                    ?.optJSONObject("completion_tokens_details")
                    ?.optInt("reasoning_tokens", 0) ?: 0
                val hasReasoning = reasoningTokens > 0 || !message?.optString("reasoning_content", "").isNullOrBlank()
                if (hasReasoning) {
                    throw IllegalStateException("模型「$model」将输出预算全部用于思考（$reasoningTokens tokens），建议切换非推理对话模型")
                }
                throw IllegalStateException("模型「$model」返回了空内容（finish_reason: ${choice.optString("finish_reason", "unknown")}）")
            }
            text
        }
    }

    private fun callGemini(
        rawUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String?,
        userPrompt: String,
        jsonMode: Boolean,
        maxTokens: Int,
    ): String {
        val url = normalizeGeminiGenerateUrl(rawUrl, model)
        val genConfig = JSONObject().put("maxOutputTokens", maxTokens)
        if (jsonMode) {
            genConfig.put("responseMimeType", "application/json")
        }
        val bodyJson = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))))
            .put("generationConfig", genConfig)
        if (!systemPrompt.isNullOrBlank()) {
            bodyJson.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
            )
        }

        val req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = extractErrorDetail(rawBody).ifBlank { resp.message }
                throw IllegalStateException("Gemini HTTP ${resp.code}: ${redactSecret(detail, apiKey)}")
            }
            val data = JSONObject(rawBody)
            val parts = data.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val text = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                    if (text.isNotEmpty()) sb.append(text)
                }
            }
            val out = sb.toString()
            if (out.isBlank()) {
                throw IllegalStateException("Gemini 未返回有效文本内容")
            }
            return out
        }
    }

    private fun callAnthropic(
        rawUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String?,
        userPrompt: String,
        maxTokens: Int,
    ): String {
        val url = normalizeAnthropicMessagesUrl(rawUrl)
        val bodyJson = JSONObject()
            .put("model", model)
            .put("max_tokens", maxTokens)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt)))
        if (!systemPrompt.isNullOrBlank()) {
            bodyJson.put("system", systemPrompt)
        }

        val req = Request.Builder()
            .url(url)
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = extractErrorDetail(rawBody).ifBlank { resp.message }
                throw IllegalStateException("Anthropic HTTP ${resp.code}: ${redactSecret(detail, apiKey)}")
            }
            val data = JSONObject(rawBody)
            val stopReason = data.optString("stop_reason", "")
            if (stopReason == "refusal") {
                throw IllegalStateException("Anthropic 模型拒绝了本次请求")
            }
            val blocks = data.optJSONArray("content")
            val sb = StringBuilder()
            if (blocks != null) {
                for (i in 0 until blocks.length()) {
                    val block = blocks.optJSONObject(i) ?: continue
                    if (block.optString("type") == "text") {
                        sb.append(block.optString("text", ""))
                    }
                }
            }
            val out = sb.toString()
            if (out.isBlank()) {
                throw IllegalStateException("Anthropic 未返回有效文本内容")
            }
            return out
        }
    }

    private fun extractOpenAiMessageText(message: JSONObject?): String {
        if (message == null) return ""
        val raw = message.opt("content")
        return when (raw) {
            is String -> raw
            is JSONArray -> buildString {
                for (i in 0 until raw.length()) {
                    val part = raw.optJSONObject(i) ?: continue
                    if (part.optString("type") == "text") {
                        append(part.optString("text", ""))
                    }
                }
            }
            else -> ""
        }
    }

    private fun extractErrorDetail(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val obj = JSONObject(trimmed)
            val err = obj.opt("error")
            when (err) {
                is String -> err
                is JSONObject -> {
                    val type = err.optString("type", "").trim()
                    val msg = err.optString("message", "").trim()
                    if (type.isNotEmpty() && msg.isNotEmpty()) "$type: $msg" else msg.ifBlank { type }
                }
                else -> obj.optString("message", trimmed)
            }
        }.getOrDefault(trimmed).take(220)
    }

    private fun shouldRetryWithoutResponseFormat(errorMsg: String): Boolean {
        val lower = errorMsg.lowercase()
        val isBadRequest = lower.contains("400") || lower.contains("422")
        return isBadRequest && (lower.contains("response_format") || lower.contains("json_object"))
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val GEMINI_MODEL_REGEX = Regex("^[\\w.-]{1,256}$")
        const val DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1"
        const val DEFAULT_GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        const val DEFAULT_ANTHROPIC_BASE_URL = "https://api.anthropic.com/v1"

        fun normalizeOpenAiChatUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return "$DEFAULT_OPENAI_BASE_URL/chat/completions"
            val normalized = runCatching {
                val uri = URI(trimmed)
                val scheme = uri.scheme ?: return@runCatching trimmed.trimEnd('/')
                val authority = uri.rawAuthority ?: return@runCatching trimmed.trimEnd('/')
                val rawPath = (uri.rawPath ?: "").replace(Regex("/+$"), "")
                val nextPath = when {
                    rawPath.isEmpty() -> "/v1/chat/completions"
                    rawPath.endsWith("/chat/completions") -> rawPath
                    Regex(".*/v\\d+$").matches(rawPath) -> "$rawPath/chat/completions"
                    else -> rawPath
                }
                val queryPart = uri.rawQuery?.let { "?$it" }.orEmpty()
                "$scheme://$authority$nextPath$queryPart"
            }.getOrDefault(trimmed.trimEnd('/'))
            return normalized
        }

        fun normalizeAnthropicMessagesUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim().ifEmpty { DEFAULT_ANTHROPIC_BASE_URL }
            return runCatching {
                val uri = URI(trimmed)
                val scheme = uri.scheme ?: return@runCatching trimmed.trimEnd('/')
                val authority = uri.rawAuthority ?: return@runCatching trimmed.trimEnd('/')
                var path = (uri.rawPath ?: "").replace(Regex("/+$"), "")
                path = path.replace(Regex("/(?:messages|chat/completions|models)$"), "")
                if (path.isEmpty()) path = "/v1"
                "$scheme://$authority$path/messages"
            }.getOrDefault(trimmed.trimEnd('/') + "/messages")
        }

        fun normalizeGeminiGenerateUrl(rawUrl: String, model: String): String {
            val cleanModel = model.trim().removePrefix("models/").ifBlank { AiProviderProtocol.GEMINI.defaultModel }
            require(GEMINI_MODEL_REGEX.matches(cleanModel)) { "Gemini 模型名格式无效：$cleanModel" }
            val base = rawUrl.trim().ifEmpty { DEFAULT_GEMINI_BASE_URL }.trimEnd('/')
            return "$base/models/$cleanModel:generateContent"
        }

        fun redactSecret(text: String, secret: String): String {
            val trimmedSecret = secret.trim()
            if (trimmedSecret.length < 4) return text
            return text.replace(trimmedSecret, "***")
        }
    }
}
