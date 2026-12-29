package com.example.data.telegram

import com.example.data.model.DiscoveredChat
import com.example.data.model.TelegramBotInfo
import com.example.data.model.TelegramResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class TelegramApiClient(
    private val okHttpClient: OkHttpClient = defaultClient()
) {
    companion object {
        private const val TELEGRAM_HOST = "api.telegram.org"
        private const val MAX_MESSAGE_LENGTH = 4096
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val BOT_TOKEN_REGEX = Regex("""^\d{5,15}:[A-Za-z0-9_-]{20,}$""")
        private val CHAT_ID_REGEX = Regex("""^(-?\d{1,20}|@[A-Za-z0-9_]{5,32})$""")

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        fun isValidBotToken(token: String): Boolean = BOT_TOKEN_REGEX.matches(token.trim())

        fun isValidChatId(chatId: String): Boolean = CHAT_ID_REGEX.matches(chatId.trim())

        fun sanitizeError(raw: String?, tokenToRedact: String): String {
            var message = raw?.takeIf { it.isNotBlank() } ?: "Unexpected network error."
            val cleanToken = tokenToRedact.trim()
            if (cleanToken.isNotEmpty()) {
                message = message.replace(cleanToken, "[REDACTED]")
            }
            // Extra defense-in-depth: redact any token-like substring in URL paths
            message = message.replace(Regex("""bot\d+:[A-Za-z0-9_-]+"""), "bot[REDACTED]")
            return message.take(240)
        }
    }

    private fun buildEndpointUrl(token: String, method: String): HttpUrl =
        HttpUrl.Builder()
            .scheme("https")
            .host(TELEGRAM_HOST)
            .addPathSegment("bot$token")
            .addPathSegment(method)
            .build()

    suspend fun verifyBot(rawToken: String): TelegramResult<TelegramBotInfo> =
        withContext(Dispatchers.IO) {
            val token = rawToken.trim()
            if (!isValidBotToken(token)) {
                return@withContext TelegramResult.Error(
                    "Invalid bot token format. Paste the full token from @BotFather (e.g. 123456:ABC...)."
                )
            }
            val request = Request.Builder()
                .url(buildEndpointUrl(token, "getMe"))
                .get()
                .build()
            executeRequest(request, token) { json ->
                val result = json.optJSONObject("result")
                    ?: return@executeRequest TelegramResult.Error("Malformed response from Telegram.")
                TelegramResult.Success(
                    TelegramBotInfo(
                        id = result.optLong("id"),
                        firstName = result.optString("first_name", "Telegram Bot"),
                        username = result.optString("username", "")
                    )
                )
            }
        }

    suspend fun discoverGroupChats(rawToken: String): TelegramResult<List<DiscoveredChat>> =
        withContext(Dispatchers.IO) {
            val token = rawToken.trim()
            if (!isValidBotToken(token)) {
                return@withContext TelegramResult.Error("Enter a valid bot token first.")
            }
            val url = buildEndpointUrl(token, "getUpdates").newBuilder()
                .addQueryParameter("limit", "100")
                .addQueryParameter(
                    "allowed_updates",
                    JSONArray(listOf("message", "my_chat_member", "channel_post")).toString()
                )
                .build()
            val request = Request.Builder().url(url).get().build()
            executeRequest(request, token) { json ->
                val updates = json.optJSONArray("result") ?: JSONArray()
                val seen = LinkedHashMap<String, DiscoveredChat>()
                for (i in updates.length() - 1 downTo 0) {
                    val update = updates.optJSONObject(i) ?: continue
                    val chat = update.optJSONObject("message")?.optJSONObject("chat")
                        ?: update.optJSONObject("my_chat_member")?.optJSONObject("chat")
                        ?: update.optJSONObject("channel_post")?.optJSONObject("chat")
                        ?: continue
                    val type = chat.optString("type", "")
                    if (type == "group" || type == "supergroup" || type == "channel" || type == "private") {
                        val id = chat.optLong("id").toString()
                        val title = chat.optString("title").ifBlank {
                            listOfNotNull(
                                chat.optString("first_name").takeIf { it.isNotBlank() },
                                chat.optString("last_name").takeIf { it.isNotBlank() }
                            ).joinToString(" ").ifBlank { "Chat $id" }
                        }
                        if (!seen.containsKey(id)) {
                            seen[id] = DiscoveredChat(chatId = id, title = title, type = type)
                        }
                    }
                }
                val sorted = seen.values.sortedBy {
                    when (it.type) {
                        "supergroup" -> 0
                        "group" -> 1
                        "channel" -> 2
                        else -> 3
                    }
                }
                TelegramResult.Success(sorted)
            }
        }

    suspend fun sendMessage(
        rawToken: String,
        rawChatId: String,
        rawThreadId: String,
        text: String
    ): TelegramResult<Long?> = withContext(Dispatchers.IO) {
        val token = rawToken.trim()
        val chatId = rawChatId.trim()
        val threadId = rawThreadId.trim().toLongOrNull()

        if (!isValidBotToken(token)) {
            return@withContext TelegramResult.Error("Invalid bot token format.")
        }
        if (!isValidChatId(chatId)) {
            return@withContext TelegramResult.Error(
                "Invalid group Chat ID. Use a numeric ID like -1001234567890 or @username."
            )
        }

        val safeText = if (text.length > MAX_MESSAGE_LENGTH) {
            text.take(MAX_MESSAGE_LENGTH - 15) + "\n…[truncated]"
        } else {
            text
        }

        val payload = JSONObject().apply {
            val numericChatId = chatId.toLongOrNull()
            if (numericChatId != null) {
                put("chat_id", numericChatId)
            } else {
                put("chat_id", chatId)
            }
            put("text", safeText)
            if (threadId != null && threadId > 0) {
                put("message_thread_id", threadId)
            }
            put("link_preview_options", JSONObject().put("is_disabled", true))
        }

        val request = Request.Builder()
            .url(buildEndpointUrl(token, "sendMessage"))
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        executeRequest(request, token) { json ->
            val resultObj = json.optJSONObject("result")
            val messageId = if (resultObj != null && resultObj.has("message_id")) {
                resultObj.optLong("message_id")
            } else {
                null
            }
            TelegramResult.Success(messageId)
        }
    }

    private fun <T> executeRequest(
        request: Request,
        token: String,
        onOk: (JSONObject) -> TelegramResult<T>
    ): TelegramResult<T> {
        return try {
            okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = try {
                    if (rawBody.isNotBlank()) JSONObject(rawBody) else JSONObject()
                } catch (_: Exception) {
                    JSONObject()
                }
                if (response.isSuccessful && json.optBoolean("ok", false)) {
                    onOk(json)
                } else {
                    val desc = json.optString("description")
                        .ifBlank { "HTTP ${response.code} ${response.message}" }
                    TelegramResult.Error(
                        message = sanitizeError(desc, token),
                        httpCode = response.code
                    )
                }
            }
        } catch (e: IOException) {
            TelegramResult.Error(
                message = sanitizeError("Network error: ${e.message ?: "unable to reach Telegram"}", token)
            )
        } catch (e: Exception) {
            TelegramResult.Error(
                message = sanitizeError(e.message, token)
            )
        }
    }
}
