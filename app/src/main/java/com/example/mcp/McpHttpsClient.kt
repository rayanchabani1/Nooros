package com.example.mcp

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class McpServerProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val endpointUrl: String,
    val bearerToken: String = "",
    val customHeaderName: String = "",
    val customHeaderValue: String = ""
) {
    fun hasAuth(): Boolean = bearerToken.isNotBlank() ||
        (customHeaderName.isNotBlank() && customHeaderValue.isNotBlank())
}

data class McpToolInfo(
    val name: String,
    val description: String,
    val inputSchemaJson: String
)

data class McpResourceInfo(
    val uri: String,
    val name: String,
    val description: String,
    val mimeType: String
)

data class McpLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val method: String,
    val httpCode: Int?,
    val latencyMs: Long,
    val success: Boolean,
    val summary: String
)

data class McpInitializeResult(
    val serverName: String,
    val serverVersion: String,
    val protocolVersion: String,
    val sessionId: String?,
    val logEntry: McpLogEntry
)

data class McpCallResult<T>(
    val data: T?,
    val errorMessage: String? = null,
    val sessionId: String? = null,
    val logEntry: McpLogEntry
)

class McpProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProfiles(): List<McpServerProfile> {
        val raw = prefs.getString(KEY_PROFILES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val name = obj.optString("name").trim()
                    val url = obj.optString("endpointUrl").trim()
                    if (name.isBlank() || url.isBlank()) continue
                    add(
                        McpServerProfile(
                            id = id,
                            name = name,
                            endpointUrl = url,
                            bearerToken = obj.optString("bearerToken"),
                            customHeaderName = obj.optString("customHeaderName"),
                            customHeaderValue = obj.optString("customHeaderValue")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProfiles(profiles: List<McpServerProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            val obj = JSONObject()
                .put("id", profile.id)
                .put("name", profile.name.trim())
                .put("endpointUrl", profile.endpointUrl.trim())
                .put("bearerToken", profile.bearerToken)
                .put("customHeaderName", profile.customHeaderName.trim())
                .put("customHeaderValue", profile.customHeaderValue)
            array.put(obj)
        }
        prefs.edit().putString(KEY_PROFILES, array.toString()).apply()
    }

    fun getLastSelectedId(): String? = prefs.getString(KEY_LAST_SELECTED_ID, null)

    fun setLastSelectedId(id: String?) {
        prefs.edit().apply {
            if (id.isNullOrBlank()) remove(KEY_LAST_SELECTED_ID)
            else putString(KEY_LAST_SELECTED_ID, id)
        }.apply()
    }

    companion object {
        private const val PREFS_NAME = "noor_mcp_profiles"
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_LAST_SELECTED_ID = "last_selected_id"
    }
}

class McpHttpsClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val requestIdCounter = AtomicInteger(1)

    // Strictly disable automatic redirects so HTTPS can never downgrade to HTTP.
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    sealed class UrlValidationResult {
        data class Valid(val normalizedUrl: String) : UrlValidationResult()
        data class Invalid(val reason: String) : UrlValidationResult()
    }

    fun validateHttpsUrl(raw: String): UrlValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return UrlValidationResult.Invalid("أدخل رابط خادم MCP يبدأ بـ https://")
        }
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 }) {
            return UrlValidationResult.Invalid("الرابط يحتوي على مسافات أو أحرف غير صالحة")
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return UrlValidationResult.Invalid("صيغة الرابط غير صالحة")
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https") {
            return UrlValidationResult.Invalid("مرفوض أمنياً: يُسمح بروابط https:// المشفرة فقط")
        }
        val host = uri.host
        if (host.isNullOrBlank()) {
            return UrlValidationResult.Invalid("اسم النطاق (host) مفقود في الرابط")
        }
        return UrlValidationResult.Valid(trimmed)
    }

    fun maskSecrets(text: String, profile: McpServerProfile?): String {
        var sanitized = text
        if (profile != null) {
            if (profile.bearerToken.isNotBlank()) {
                sanitized = sanitized.replace(profile.bearerToken, "***")
            }
            if (profile.customHeaderValue.isNotBlank()) {
                sanitized = sanitized.replace(profile.customHeaderValue, "***")
            }
        }
        return sanitized
            .replace(Regex("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+"), "$1***")
            .replace(Regex("(?i)(token|api[-_]?key|authorization)([:=]\\s*)[^\\s,;\"']+"), "$1$2***")
    }

    suspend fun initialize(profile: McpServerProfile): McpCallResult<McpInitializeResult> {
        val params = JSONObject()
            .put("protocolVersion", PROTOCOL_VERSION)
            .put("capabilities", JSONObject())
            .put(
                "clientInfo",
                JSONObject()
                    .put("name", "NoorOS")
                    .put("version", "0.0.8")
            )
        val raw = sendJsonRpc(
            profile = profile,
            sessionId = null,
            method = "initialize",
            params = params
        )
        if (raw.errorMessage != null || raw.data == null) {
            return McpCallResult(
                data = null,
                errorMessage = raw.errorMessage ?: "فشل التفاوض الأولي مع خادم MCP",
                sessionId = raw.sessionId,
                logEntry = raw.logEntry
            )
        }
        val resultObj = raw.data.optJSONObject("result") ?: JSONObject()
        val serverInfo = resultObj.optJSONObject("serverInfo") ?: JSONObject()
        val initData = McpInitializeResult(
            serverName = serverInfo.optString("name").ifBlank { profile.name },
            serverVersion = serverInfo.optString("version").ifBlank { "غير محدد" },
            protocolVersion = resultObj.optString("protocolVersion").ifBlank { PROTOCOL_VERSION },
            sessionId = raw.sessionId,
            logEntry = raw.logEntry
        )
        return McpCallResult(
            data = initData,
            errorMessage = null,
            sessionId = raw.sessionId,
            logEntry = raw.logEntry
        )
    }

    suspend fun listTools(
        profile: McpServerProfile,
        sessionId: String?
    ): McpCallResult<List<McpToolInfo>> {
        val raw = sendJsonRpc(
            profile = profile,
            sessionId = sessionId,
            method = "tools/list",
            params = JSONObject()
        )
        if (raw.errorMessage != null || raw.data == null) {
            return McpCallResult(
                data = null,
                errorMessage = raw.errorMessage ?: "تعذّر جلب قائمة الأدوات",
                sessionId = raw.sessionId ?: sessionId,
                logEntry = raw.logEntry
            )
        }
        val toolsArray = raw.data.optJSONObject("result")?.optJSONArray("tools") ?: JSONArray()
        val list = buildList {
            for (i in 0 until toolsArray.length()) {
                val obj = toolsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                val schema = obj.optJSONObject("inputSchema")?.toString(2) ?: "{}"
                add(
                    McpToolInfo(
                        name = name,
                        description = obj.optString("description").ifBlank { "بدون وصف" },
                        inputSchemaJson = schema
                    )
                )
            }
        }
        return McpCallResult(
            data = list,
            errorMessage = null,
            sessionId = raw.sessionId ?: sessionId,
            logEntry = raw.logEntry
        )
    }

    suspend fun callTool(
        profile: McpServerProfile,
        sessionId: String?,
        toolName: String,
        argumentsJson: String
    ): McpCallResult<String> {
        val argsObject = try {
            val trimmed = argumentsJson.trim()
            if (trimmed.isEmpty()) JSONObject() else JSONObject(trimmed)
        } catch (e: Exception) {
            val log = McpLogEntry(
                method = "tools/call ($toolName)",
                httpCode = null,
                latencyMs = 0L,
                success = false,
                summary = "JSON غير صالح للمدخلات: ${e.message ?: "خطأ صياغة"}"
            )
            return McpCallResult(
                data = null,
                errorMessage = "صيغة مدخلات JSON غير صالحة للأداة.",
                sessionId = sessionId,
                logEntry = log
            )
        }

        val params = JSONObject()
            .put("name", toolName)
            .put("arguments", argsObject)

        val raw = sendJsonRpc(
            profile = profile,
            sessionId = sessionId,
            method = "tools/call",
            params = params
        )
        if (raw.errorMessage != null || raw.data == null) {
            return McpCallResult(
                data = null,
                errorMessage = raw.errorMessage ?: "تعذّر تشغيل الأداة",
                sessionId = raw.sessionId ?: sessionId,
                logEntry = raw.logEntry
            )
        }
        val resultObj = raw.data.optJSONObject("result") ?: raw.data
        val rendered = extractToolOutput(resultObj)
        return McpCallResult(
            data = rendered,
            errorMessage = null,
            sessionId = raw.sessionId ?: sessionId,
            logEntry = raw.logEntry
        )
    }

    suspend fun listResources(
        profile: McpServerProfile,
        sessionId: String?
    ): McpCallResult<List<McpResourceInfo>> {
        val raw = sendJsonRpc(
            profile = profile,
            sessionId = sessionId,
            method = "resources/list",
            params = JSONObject()
        )
        if (raw.errorMessage != null || raw.data == null) {
            return McpCallResult(
                data = null,
                errorMessage = raw.errorMessage ?: "تعذّر جلب قائمة الموارد",
                sessionId = raw.sessionId ?: sessionId,
                logEntry = raw.logEntry
            )
        }
        val array = raw.data.optJSONObject("result")?.optJSONArray("resources") ?: JSONArray()
        val resources = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val uri = obj.optString("uri").trim()
                if (uri.isBlank()) continue
                add(
                    McpResourceInfo(
                        uri = uri,
                        name = obj.optString("name").ifBlank { uri },
                        description = obj.optString("description").ifBlank { "مورد MCP" },
                        mimeType = obj.optString("mimeType").ifBlank { "text/plain" }
                    )
                )
            }
        }
        return McpCallResult(
            data = resources,
            errorMessage = null,
            sessionId = raw.sessionId ?: sessionId,
            logEntry = raw.logEntry
        )
    }

    suspend fun readResource(
        profile: McpServerProfile,
        sessionId: String?,
        uri: String
    ): McpCallResult<String> {
        val params = JSONObject().put("uri", uri)
        val raw = sendJsonRpc(
            profile = profile,
            sessionId = sessionId,
            method = "resources/read",
            params = params
        )
        if (raw.errorMessage != null || raw.data == null) {
            return McpCallResult(
                data = null,
                errorMessage = raw.errorMessage ?: "تعذّرت قراءة المورد",
                sessionId = raw.sessionId ?: sessionId,
                logEntry = raw.logEntry
            )
        }
        val contents = raw.data.optJSONObject("result")?.optJSONArray("contents")
        val rendered = if (contents != null && contents.length() > 0) {
            buildString {
                for (i in 0 until contents.length()) {
                    val item = contents.optJSONObject(i) ?: continue
                    val text = item.optString("text")
                    val blob = item.optString("blob")
                    if (text.isNotEmpty()) {
                        append(text)
                    } else if (blob.isNotEmpty()) {
                        append("[بيانات ثنائية Base64: ${blob.length} حرف]")
                    } else {
                        append(item.toString(2))
                    }
                    if (i < contents.length() - 1) append("\n\n---\n\n")
                }
            }
        } else {
            raw.data.optJSONObject("result")?.toString(2) ?: raw.data.toString(2)
        }
        return McpCallResult(
            data = rendered,
            errorMessage = null,
            sessionId = raw.sessionId ?: sessionId,
            logEntry = raw.logEntry
        )
    }

    private suspend fun sendJsonRpc(
        profile: McpServerProfile,
        sessionId: String?,
        method: String,
        params: JSONObject
    ): McpCallResult<JSONObject> = withContext(Dispatchers.IO) {
        val validation = validateHttpsUrl(profile.endpointUrl)
        if (validation is UrlValidationResult.Invalid) {
            val log = McpLogEntry(
                method = method,
                httpCode = null,
                latencyMs = 0L,
                success = false,
                summary = validation.reason
            )
            return@withContext McpCallResult(null, validation.reason, sessionId, log)
        }

        val targetUrl = (validation as UrlValidationResult.Valid).normalizedUrl
        val rpcId = requestIdCounter.getAndIncrement()
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", rpcId)
            .put("method", method)
            .put("params", params)
            .toString()

        val reqBuilder = Request.Builder()
            .url(targetUrl)
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json, text/event-stream")
            .header("Content-Type", "application/json")

        if (!sessionId.isNullOrBlank()) {
            reqBuilder.header("Mcp-Session-Id", sessionId)
        }
        if (profile.bearerToken.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${profile.bearerToken.trim()}")
        }
        val headerName = profile.customHeaderName.trim()
        val headerValue = profile.customHeaderValue
        if (headerName.isNotEmpty() && headerValue.isNotEmpty() &&
            !headerName.contains('\n') && !headerName.contains('\r') &&
            !headerValue.contains('\n') && !headerValue.contains('\r')
        ) {
            reqBuilder.header(headerName, headerValue)
        }

        val startMs = System.currentTimeMillis()
        try {
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val latency = System.currentTimeMillis() - startMs
                val code = response.code
                val newSessionId = response.header("Mcp-Session-Id")
                    ?: response.header("mcp-session-id")
                    ?: sessionId

                // Explicitly reject redirects, especially HTTPS -> HTTP downgrades.
                if (code in 300..399) {
                    val loc = response.header("Location").orEmpty()
                    val msg = if (loc.startsWith("http://", ignoreCase = true)) {
                        "تم رفض إعادة التوجيه لأنها تخفض الاتصال من HTTPS إلى HTTP"
                    } else {
                        "الخادم أعاد توجيهاً (HTTP $code). أدخل الرابط النهائي المباشر بـ https://"
                    }
                    val log = McpLogEntry(method = method, httpCode = code, latencyMs = latency, success = false, summary = msg)
                    return@withContext McpCallResult(null, msg, newSessionId, log)
                }

                val bodyBytes = readLimitedBytes(response.body?.byteStream(), MAX_RESPONSE_BYTES)
                val bodyText = bodyBytes.toString(Charsets.UTF_8)

                if (!response.isSuccessful) {
                    val masked = maskSecrets(bodyText.take(280), profile)
                    val msg = "خطأ HTTP $code${if (masked.isNotBlank()) ": $masked" else ""}"
                    val log = McpLogEntry(method = method, httpCode = code, latencyMs = latency, success = false, summary = msg)
                    return@withContext McpCallResult(null, msg, newSessionId, log)
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val jsonPayload = parseJsonOrSse(bodyText, contentType, rpcId)
                if (jsonPayload == null) {
                    val msg = "تعذّر تفسير استجابة JSON-RPC/SSE من الخادم"
                    val log = McpLogEntry(method = method, httpCode = code, latencyMs = latency, success = false, summary = msg)
                    return@withContext McpCallResult(null, msg, newSessionId, log)
                }

                val rpcError = jsonPayload.optJSONObject("error")
                if (rpcError != null) {
                    val errText = maskSecrets(
                        "${rpcError.optInt("code")} — ${rpcError.optString("message", "خطأ RPC")}",
                        profile
                    )
                    val log = McpLogEntry(method = method, httpCode = code, latencyMs = latency, success = false, summary = errText)
                    return@withContext McpCallResult(null, errText, newSessionId, log)
                }

                val log = McpLogEntry(
                    method = method,
                    httpCode = code,
                    latencyMs = latency,
                    success = true,
                    summary = "نجح (${latency}ms • ${bodyBytes.size} بايت)"
                )
                return@withContext McpCallResult(jsonPayload, null, newSessionId, log)
            }
        } catch (e: IOException) {
            val latency = System.currentTimeMillis() - startMs
            val msg = maskSecrets("فشل اتصال HTTPS: ${e.message ?: "خطأ شبكة أو شهادة TLS"}", profile)
            val log = McpLogEntry(method = method, httpCode = null, latencyMs = latency, success = false, summary = msg)
            return@withContext McpCallResult(null, msg, sessionId, log)
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startMs
            val msg = maskSecrets("خطأ غير متوقع: ${e.message ?: e.javaClass.simpleName}", profile)
            val log = McpLogEntry(method = method, httpCode = null, latencyMs = latency, success = false, summary = msg)
            return@withContext McpCallResult(null, msg, sessionId, log)
        }
    }

    private fun readLimitedBytes(stream: java.io.InputStream?, maxBytes: Int): ByteArray {
        if (stream == null) return ByteArray(0)
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun parseJsonOrSse(bodyText: String, contentType: String, expectedId: Int): JSONObject? {
        val trimmed = bodyText.trim()
        if (trimmed.isEmpty()) return null
        val looksSse = contentType.contains("text/event-stream") || trimmed.startsWith("data:") || trimmed.startsWith("event:")
        if (!looksSse) {
            return try {
                JSONObject(trimmed)
            } catch (_: Exception) {
                null
            }
        }
        var lastValid: JSONObject? = null
        val currentData = StringBuilder()
        fun flushEvent() {
            val chunk = currentData.toString().trim()
            currentData.setLength(0)
            if (chunk.isEmpty() || chunk == "[DONE]") return
            try {
                val obj = JSONObject(chunk)
                lastValid = obj
                if (obj.optInt("id", -1) == expectedId) {
                    return
                }
            } catch (_: Exception) {
                // Skip non-JSON SSE control events.
            }
        }
        trimmed.lineSequence().forEach { line ->
            when {
                line.startsWith("data:") -> {
                    if (currentData.isNotEmpty()) currentData.append('\n')
                    currentData.append(line.removePrefix("data:").trim())
                }
                line.isBlank() -> flushEvent()
            }
        }
        flushEvent()
        return lastValid
    }

    private fun extractToolOutput(resultObj: JSONObject): String {
        val contentArr = resultObj.optJSONArray("content")
        val textOutput = if (contentArr != null && contentArr.length() > 0) {
            buildString {
                for (i in 0 until contentArr.length()) {
                    val item = contentArr.optJSONObject(i) ?: continue
                    val type = item.optString("type")
                    when {
                        type == "text" -> append(item.optString("text"))
                        item.has("text") -> append(item.optString("text"))
                        else -> append(item.toString(2))
                    }
                    if (i < contentArr.length() - 1) append("\n")
                }
            }
        } else {
            resultObj.toString(2)
        }
        return if (resultObj.optBoolean("isError", false)) {
            "[تحذير من الأداة]\n$textOutput"
        } else {
            textOutput
        }
    }

    companion object {
        private const val PROTOCOL_VERSION = "2024-11-05"
        private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    }
}
