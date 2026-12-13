package com.example.data.network

import com.example.domain.model.ApiResult
import com.example.domain.model.BotIdentity
import com.example.domain.model.BotPlatform
import com.example.domain.model.WebhookDiagnostic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class TelegramBotApiClient(
    private val client: OkHttpClient = CloudflareApiClient.defaultOkHttpClient(),
    private val baseUrl: String = "https://api.telegram.org"
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun getMe(botToken: String): ApiResult<BotIdentity> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank()) return@withContext ApiResult.Error("توکن ربات تلگرام وارد نشده است.")
        executeTelegramCall("$baseUrl/bot$token/getMe", null) { root ->
            val result = root.optJSONObject("result") ?: JSONObject()
            val username = result.optString("username")
            BotIdentity(
                platform = BotPlatform.TELEGRAM,
                id = result.optLong("id").toString(),
                title = result.optString("first_name", "Telegram Bot"),
                username = username,
                shareUrl = if (username.isNotBlank()) "https://t.me/$username" else ""
            )
        }
    }

    suspend fun setWebhook(botToken: String, webhookUrl: String): ApiResult<String> =
        withContext(Dispatchers.IO) {
            val token = normalizeToken(botToken)
            val allowedUpdates = org.json.JSONArray()
                .put("message")
                .put("edited_message")
                .put("callback_query")
            val payload = JSONObject()
                .put("url", webhookUrl.trim())
                .put("drop_pending_updates", true)
                .put("allowed_updates", allowedUpdates)
                .toString()
            executeTelegramCall("$baseUrl/bot$token/setWebhook", payload) { root ->
                root.optString("description", "وب‌هوک تلگرام ثبت شد")
            }
        }

    suspend fun deleteWebhook(botToken: String): ApiResult<String> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        val payload = JSONObject().put("drop_pending_updates", true).toString()
        executeTelegramCall("$baseUrl/bot$token/deleteWebhook", payload) { root ->
            root.optString("description", "وب‌هوک تلگرام حذف شد")
        }
    }

    suspend fun getWebhookInfo(botToken: String): ApiResult<WebhookDiagnostic> =
        withContext(Dispatchers.IO) {
            val token = normalizeToken(botToken)
            executeTelegramCall("$baseUrl/bot$token/getWebhookInfo", null) { root ->
                val res = root.optJSONObject("result") ?: JSONObject()
                val url = res.optString("url")
                WebhookDiagnostic(
                    platform = BotPlatform.TELEGRAM,
                    isConfigured = url.isNotBlank(),
                    currentUrl = url,
                    pendingUpdates = res.optInt("pending_update_count", 0),
                    lastError = res.optString("last_error_message"),
                    detailMessage = if (url.isNotBlank()) "متصل و آماده دریافت پیام" else "وب‌هوک تنظیم نشده است"
                )
            }
        }

    suspend fun sendTestMessage(
        botToken: String,
        chatId: String,
        text: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        val payload = JSONObject()
            .put("chat_id", chatId.trim())
            .put("text", text)
            .toString()
        executeTelegramCall("$baseUrl/bot$token/sendMessage", payload) { root ->
            val msgId = root.optJSONObject("result")?.optLong("message_id", 0L) ?: 0L
            "پیام با موفقیت ارسال شد (شناسه پیام: $msgId)"
        }
    }

    suspend fun getFileDownloadUrl(
        botToken: String,
        fileId: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank() || fileId.isBlank()) {
            return@withContext ApiResult.Error("شناسه فایل یا توکن خالی است.")
        }
        val payload = JSONObject().put("file_id", fileId.trim()).toString()
        executeTelegramCall("$baseUrl/bot$token/getFile", payload) { root ->
            val path = root.optJSONObject("result")?.optString("file_path").orEmpty()
            if (path.isNotBlank()) "$baseUrl/file/bot$token/$path" else ""
        }
    }

    internal fun normalizeToken(raw: String): String {
        var cleaned = raw.trim().replace("\n", "").replace("\r", "").replace(" ", "")
        cleaned = cleaned.removePrefix("https://api.telegram.org/")
        if (cleaned.startsWith("bot", ignoreCase = true) && cleaned.contains(":")) {
            cleaned = cleaned.removeRange(0, 3)
        }
        return cleaned
    }

    private fun <T> executeTelegramCall(
        url: String,
        jsonBody: String?,
        mapper: (JSONObject) -> T
    ): ApiResult<T> {
        return try {
            val builder = Request.Builder().url(url)
            if (jsonBody != null) {
                builder.post(jsonBody.toRequestBody(jsonMediaType))
            } else {
                builder.get()
            }
            client.newCall(builder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val ok = json.optBoolean("ok", false)
                if (resp.isSuccessful && ok) {
                    ApiResult.Success(mapper(json))
                } else {
                    val desc = json.optString("description", "خطای تلگرام (HTTP ${resp.code})")
                    ApiResult.Error(desc, json.optInt("error_code", resp.code))
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطای ارتباط با تلگرام: ${e.localizedMessage ?: "نامشخص"}")
        }
    }
}
