package com.example.data.network

import com.example.domain.model.ApiResult
import com.example.domain.model.BotIdentity
import com.example.domain.model.BotPlatform
import com.example.domain.model.RubikaUpdatesPage
import com.example.domain.model.WebhookDiagnostic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Official Rubika Bot API v3 Client
 * Base URL: https://botapi.rubika.ir/v3/{token}/{method}
 * All requests MUST be HTTP POST with Content-Type: application/json and valid JSON body.
 */
class RubikaBotApiClient(
    private val client: OkHttpClient = CloudflareApiClient.fastBridgeOkHttpClient(),
    private val baseUrl: String = "https://botapi.rubika.ir/v3"
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun getMe(botToken: String): ApiResult<BotIdentity> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank()) return@withContext ApiResult.Error("توکن ربات روبیکا خالی است.")
        executeRubikaCall("$baseUrl/$token/getMe", JSONObject()) { root ->
            val bot = root.optJSONObject("data")?.optJSONObject("bot") ?: JSONObject()
            val username = bot.optString("username")
            BotIdentity(
                platform = BotPlatform.RUBIKA,
                id = bot.optString("bot_id"),
                title = bot.optString("bot_title", "Rubika Bot"),
                username = username,
                shareUrl = bot.optString("share_url", if (username.isNotBlank()) "https://rubika.ir/$username" else "")
            )
        }
    }

    /**
     * Registers Rubika webhook endpoints using official v3 method `updateBotEndpoints`.
     * Registers ReceiveUpdate & ReceiveInlineMessage (required), plus ReceiveQuery & GetSelectionItem (best-effort).
     */
    suspend fun registerAllEndpoints(
        botToken: String,
        workerBaseUrl: String
    ): ApiResult<WebhookDiagnostic> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank()) return@withContext ApiResult.Error("توکن ربات روبیکا خالی است.")
        val cleanBase = workerBaseUrl.trim().trimEnd('/')

        val updateRes = updateBotEndpoint(token, "$cleanBase/receiveUpdate", "ReceiveUpdate")
        if (updateRes is ApiResult.Error) {
            return@withContext ApiResult.Error(
                "خطا در ثبت ReceiveUpdate روبیکا: ${updateRes.message}",
                updateRes.code
            )
        }

        val inlineRes = updateBotEndpoint(token, "$cleanBase/receiveInlineMessage", "ReceiveInlineMessage")
        if (inlineRes is ApiResult.Error) {
            return@withContext ApiResult.Error(
                "ReceiveUpdate ثبت شد اما خطا در ReceiveInlineMessage: ${inlineRes.message}",
                inlineRes.code
            )
        }

        // Optional endpoint types supported by Rubika Bot API v3
        val queryRes = updateBotEndpoint(token, "$cleanBase/receiveQuery", "ReceiveQuery")
        val selectionRes = updateBotEndpoint(token, "$cleanBase/getSelectionItem", "GetSelectionItem")

        val extraDetails = buildList {
            add("ReceiveUpdate ✓")
            add("ReceiveInlineMessage ✓")
            if (queryRes is ApiResult.Success) add("ReceiveQuery ✓")
            if (selectionRes is ApiResult.Success) add("GetSelectionItem ✓")
        }.joinToString(" | ")

        ApiResult.Success(
            WebhookDiagnostic(
                platform = BotPlatform.RUBIKA,
                isConfigured = true,
                currentUrl = cleanBase,
                detailMessage = extraDetails
            )
        )
    }

    /**
     * Clears ALL Rubika webhook endpoints so Rubika routes both regular messages
     * and inline_keypad callbacks to `getUpdates` for Live Bridge polling.
     */
    suspend fun clearWebhookEndpoints(
        botToken: String,
        @Suppress("UNUSED_PARAMETER") workerBaseUrl: String = ""
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank()) return@withContext ApiResult.Error("توکن ربات روبیکا خالی است.")
        val r1 = updateBotEndpoint(token, "", "ReceiveUpdate")
        val r2 = updateBotEndpoint(token, "", "ReceiveInlineMessage")
        updateBotEndpoint(token, "", "ReceiveQuery")
        updateBotEndpoint(token, "", "GetSelectionItem")
        when {
            r1 is ApiResult.Success && r2 is ApiResult.Success ->
                ApiResult.Success("تمام وب‌هوک‌های روبیکا (پیام و دکمه‌های اینلاین) برای پل زنده پاک‌سازی شد.")
            r1 is ApiResult.Success || r2 is ApiResult.Success ->
                ApiResult.Success("حالت پل زنده (getUpdates) فعال شد.")
            r1 is ApiResult.Error -> r1
            r2 is ApiResult.Error -> r2
            else -> ApiResult.Success("درخواست پاک‌سازی وب‌هوک ارسال شد.")
        }
    }

    suspend fun updateBotEndpoint(
        botToken: String,
        url: String,
        type: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        val payload = JSONObject()
            .put("url", url.trim())
            .put("type", type)
        executeRubikaCall("$baseUrl/$token/updateBotEndpoints", payload) { root ->
            root.optString("status", "OK")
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
        executeRubikaCall("$baseUrl/$token/sendMessage", payload) { root ->
            val msgId = root.optJSONObject("data")?.optString("message_id").orEmpty()
            if (msgId.isNotBlank()) "پیام روبیکا ارسال شد (ID: $msgId)" else "پیام روبیکا با موفقیت ارسال شد"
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
        val payload = JSONObject().put("file_id", fileId.trim())
        executeRubikaCall("$baseUrl/$token/getFile", payload) { root ->
            val data = root.optJSONObject("data") ?: root
            data.optString("download_url")
                .ifBlank { root.optString("download_url") }
        }
    }

    suspend fun getUpdates(
        botToken: String,
        offsetId: String? = null,
        limit: Int = 20
    ): ApiResult<RubikaUpdatesPage> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank()) return@withContext ApiResult.Error("توکن ربات روبیکا خالی است.")
        val payload = JSONObject().put("limit", limit)
        if (!offsetId.isNullOrBlank()) {
            payload.put("offset_id", offsetId)
        }
        executeRubikaCall("$baseUrl/$token/getUpdates", payload) { root ->
            val data = root.optJSONObject("data") ?: root
            val arr = data.optJSONArray("updates") ?: root.optJSONArray("updates") ?: org.json.JSONArray()
            val nextOffset = data.optString("next_offset_id").ifBlank { root.optString("next_offset_id") }
            val items = buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getJSONObject(i).toString())
                }
            }
            RubikaUpdatesPage(
                updatesJson = items,
                nextOffsetId = nextOffset
            )
        }
    }

    suspend fun executeRawMethod(
        botToken: String,
        method: String,
        payload: JSONObject
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val token = normalizeToken(botToken)
        if (token.isBlank()) return@withContext ApiResult.Error("توکن ربات روبیکا خالی است.")
        executeRubikaCall("$baseUrl/$token/${method.trim()}", payload) { root ->
            root.optString("status", "OK")
        }
    }

    internal fun normalizeToken(raw: String): String {
        return raw.trim()
            .replace("\n", "")
            .replace("\r", "")
            .replace(" ", "")
            .removePrefix("Bearer ")
            .trim()
    }

    private fun <T> executeRubikaCall(
        url: String,
        bodyJson: JSONObject,
        mapper: (JSONObject) -> T
    ): ApiResult<T> {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Mozilla/5.0 (compatible; MargoBotStudio/3.0)")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) {
                    return ApiResult.Error("پاسخ خالی از سرور روبیکا (HTTP ${resp.code})", resp.code)
                }
                val json = JSONObject(raw)
                val status = json.optString("status")
                val ok = status.equals("OK", ignoreCase = true)
                if (resp.isSuccessful && ok) {
                    ApiResult.Success(mapper(json))
                } else {
                    val detail = json.optString("status_det").ifBlank {
                        json.optString("message").ifBlank { status }
                    }
                    val friendly = translateRubikaError(status, detail, resp.code)
                    ApiResult.Error(friendly, resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطای ارتباط با سرور روبیکا: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    private fun translateRubikaError(status: String, detail: String, httpCode: Int): String {
        return when {
            status.contains("INVALID_AUTH", ignoreCase = true) ||
                status.contains("NOT_REGISTERED", ignoreCase = true) ||
                detail.contains("token", ignoreCase = true) ->
                "توکن ربات روبیکا نامعتبر است یا در @BotFather روبیکا ثبت نشده است ($status)."
            status.contains("INVALID_INPUT", ignoreCase = true) ->
                "ورودی ارسالی به API روبیکا معتبر نیست: $detail ($status)"
            else ->
                "خطای روبیکا [$status / HTTP $httpCode]: ${detail.ifBlank { "درخواست ناموفق بود" }}"
        }
    }
}
