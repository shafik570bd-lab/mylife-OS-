package com.mylifeos.app.ai

import com.mylifeos.app.data.preferences.PreferencesValidation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

/**
 * HTTPS client connecting Android to the existing Express Gemini proxy (`/api/health` and `/api/ai/assist`).
 *
 * Security & privacy:
 * - Accepts strictly `https://` backend URLs (no cleartext traffic).
 * - Never embeds or accepts Gemini API keys on device.
 * - Never logs prompts, responses, or authorization headers.
 * - Enforces request timeouts and at most 1 retry for transient I/O or 5xx responses.
 */
class OnlineGeminiClient(
    private val baseUrlProvider: () -> String,
    private val bearerTokenProvider: () -> String? = { null },
    private val connectTimeoutMs: Int = 8_000,
    private val readTimeoutMs: Int = 25_000
) : AiAssistantProvider {

    suspend fun checkHealth(): BackendHealthStatus = withContext(Dispatchers.IO) {
        val normalized = PreferencesValidation.normalizeHttpsBackendUrl(baseUrlProvider())
        if (normalized.isNullOrBlank()) {
            return@withContext BackendHealthStatus(
                reachable = false,
                aiConfigured = false,
                detail = "No HTTPS backend URL configured."
            )
        }
        val conn = runCatching {
            (URL("$normalized/api/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = connectTimeoutMs
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }
        }.getOrElse { err ->
            return@withContext BackendHealthStatus(
                reachable = false,
                aiConfigured = false,
                detail = "Invalid backend URL or connection error: ${err.message ?: "unreachable"}"
            )
        }

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext BackendHealthStatus(
                    reachable = false,
                    aiConfigured = false,
                    detail = "Backend health check returned HTTP $code."
                )
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val ok = json.optBoolean("ok", false)
            val aiConfigured = json.optBoolean("aiConfigured", false)
            val authRequired = json.optBoolean("authRequired", false)
            val model = json.optString("model", "").ifBlank { null }
            BackendHealthStatus(
                reachable = ok,
                aiConfigured = aiConfigured,
                authRequired = authRequired,
                model = model,
                detail = when {
                    !ok -> "Backend responded unexpectedly."
                    !aiConfigured -> "Backend is reachable, but Gemini API key is not configured on the server."
                    else -> "Connected to HTTPS AI backend."
                }
            )
        } catch (err: Exception) {
            BackendHealthStatus(
                reachable = false,
                aiConfigured = false,
                detail = "Could not reach backend: ${err.message ?: "network error"}"
            )
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun proposeAction(
        prompt: String,
        languageCode: String,
        context: CompactLifeContext?,
        history: List<AiHistoryTurn>
    ): Result<AiActionProposal> = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Prompt cannot be blank."))
        }
        val normalized = PreferencesValidation.normalizeHttpsBackendUrl(baseUrlProvider())
        if (normalized.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalStateException("No HTTPS backend URL configured.")
            )
        }

        val requestBody = JSONObject().apply {
            put("prompt", cleanPrompt.take(1000))
            put("language", if (languageCode in setOf("en", "bn", "ar")) languageCode else "en")
            if (context != null) {
                put("context", buildContextJson(context))
            }
            if (history.isNotEmpty()) {
                put("history", JSONArray().apply {
                    history.takeLast(4).forEach { turn ->
                        put(
                            JSONObject()
                                .put("role", if (turn.role == "assistant") "assistant" else "user")
                                .put("text", turn.text.take(260))
                        )
                    }
                })
            }
        }.toString()

        var lastError: Exception? = null
        for (attempt in 0..1) {
            val outcome = executePost("$normalized/api/ai/assist", requestBody)
            if (outcome.isSuccess) {
                return@withContext outcome
            }
            val ex = outcome.exceptionOrNull() as? Exception
            lastError = ex
            // Retry fast transient I/O or 5xx errors once; avoid double-waiting on slow timeouts (504 / SocketTimeoutException).
            val retryable = (ex is IOException && ex !is SocketTimeoutException) ||
                (ex is HttpBackendException && ex.statusCode >= 500 && ex.statusCode != 504)
            if (!retryable || attempt == 1) break
            delay(500L)
        }
        Result.failure(lastError ?: IOException("Unable to reach AI backend."))
    }

    private fun executePost(endpointUrl: String, requestBody: String): Result<AiActionProposal> {
        val conn = try {
            (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                bearerTokenProvider()?.trim()?.takeIf { it.isNotEmpty() }?.let { token ->
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
        } catch (err: Exception) {
            return Result.failure(err)
        }

        return try {
            conn.outputStream.use { out ->
                out.write(requestBody.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val message = runCatching { JSONObject(bodyText).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Backend request failed (HTTP $code)."
                return Result.failure(HttpBackendException(code, message))
            }

            AiActionValidator.parseBackendResponseJson(bodyText)
        } catch (err: Exception) {
            Result.failure(err)
        } finally {
            conn.disconnect()
        }
    }

    private fun buildContextJson(ctx: CompactLifeContext): JSONObject = JSONObject().apply {
        put("todayIso", ctx.todayIso)
        put("currency", ctx.currency)
        put("openTasksCount", ctx.openTasksCount)
        put("completedTasksToday", ctx.completedTasksToday)
        put("studyMinutesToday", ctx.studyMinutesToday)
        put("mealsToday", ctx.mealsToday)
        put("waterMlToday", ctx.waterMlToday)
        put("prayersCheckedToday", ctx.prayersCheckedToday)
        put("monthIncome", ctx.monthIncome)
        put("monthExpense", ctx.monthExpense)
        if (ctx.recentSleepMinutes != null) {
            put("recentSleepMinutes", ctx.recentSleepMinutes)
        }
        if (ctx.upcomingTaskTitles.isNotEmpty()) {
            put("upcomingTaskTitles", JSONArray().apply {
                ctx.upcomingTaskTitles.take(6).forEach { put(it.take(80)) }
            })
        }
    }
}

class HttpBackendException(val statusCode: Int, message: String) : Exception(message)
