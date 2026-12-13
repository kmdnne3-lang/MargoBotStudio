package com.example.data.network

import com.example.domain.model.ApiResult
import com.example.domain.model.CloudflareAccount
import com.example.domain.model.CloudflareKvNamespace
import com.example.domain.model.CloudflareKvPair
import com.example.domain.model.CloudflareWorkerSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class CloudflareApiClient(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val baseUrl: String = "https://api.cloudflare.com/client/v4"
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val jsModuleMediaType = "application/javascript+module".toMediaType()

    suspend fun verifyToken(apiToken: String): ApiResult<String> = withContext(Dispatchers.IO) {
        val cleanToken = apiToken.trim()
        if (cleanToken.isEmpty()) return@withContext ApiResult.Error("توکن کلادفلر خالی است.")
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/user/tokens/verify")
                .header("Authorization", "Bearer $cleanToken")
                .get()
                .build()
        ) { root ->
            val result = root.optJSONObject("result")
            val status = result?.optString("status").orEmpty()
            if (status.isNotBlank()) status else "active"
        }
    }

    suspend fun listAccounts(apiToken: String): ApiResult<List<CloudflareAccount>> = withContext(Dispatchers.IO) {
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts?per_page=50")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .get()
                .build()
        ) { root ->
            val arr = root.optJSONArray("result") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CloudflareAccount(
                            id = obj.optString("id"),
                            name = obj.optString("name", "Cloudflare Account")
                        )
                    )
                }
            }
        }
    }

    suspend fun getWorkersSubdomain(apiToken: String, accountId: String): ApiResult<String> = withContext(Dispatchers.IO) {
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/subdomain")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .get()
                .build()
        ) { root ->
            root.optJSONObject("result")?.optString("subdomain").orEmpty()
        }
    }

    suspend fun createWorkersSubdomain(
        apiToken: String,
        accountId: String,
        subdomain: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("subdomain", subdomain.trim().lowercase()).toString()
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/subdomain")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .put(body.toRequestBody(jsonMediaType))
                .build()
        ) { root ->
            root.optJSONObject("result")?.optString("subdomain").orEmpty()
        }
    }

    suspend fun listWorkers(apiToken: String, accountId: String): ApiResult<List<CloudflareWorkerSummary>> =
        withContext(Dispatchers.IO) {
            executeJsonRequest(
                Request.Builder()
                    .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts")
                    .header("Authorization", "Bearer ${apiToken.trim()}")
                    .get()
                    .build()
            ) { root ->
                val arr = root.optJSONArray("result") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            CloudflareWorkerSummary(
                                id = obj.optString("id"),
                                createdOn = obj.optString("created_on"),
                                modifiedOn = obj.optString("modified_on")
                            )
                        )
                    }
                }
            }
        }

    suspend fun getWorkerScriptContent(
        apiToken: String,
        accountId: String,
        scriptName: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts/${scriptName.trim()}")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(raw)
                } else {
                    ApiResult.Error(parseCfError(raw, resp.code), resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در دریافت کد ورکر: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun listKvNamespaces(
        apiToken: String,
        accountId: String
    ): ApiResult<List<CloudflareKvNamespace>> = withContext(Dispatchers.IO) {
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/storage/kv/namespaces?per_page=100")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .get()
                .build()
        ) { root ->
            val arr = root.optJSONArray("result") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CloudflareKvNamespace(
                            id = obj.optString("id"),
                            title = obj.optString("title")
                        )
                    )
                }
            }
        }
    }

    suspend fun createOrReuseKvNamespace(
        apiToken: String,
        accountId: String,
        title: String
    ): ApiResult<CloudflareKvNamespace> = withContext(Dispatchers.IO) {
        when (val existing = listKvNamespaces(apiToken, accountId)) {
            is ApiResult.Success -> {
                val found = existing.data.firstOrNull { it.title == title }
                if (found != null) return@withContext ApiResult.Success(found)
            }
            is ApiResult.Error -> {
                // Proceed to attempt creation
            }
        }
        val body = JSONObject().put("title", title).toString()
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/storage/kv/namespaces")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .post(body.toRequestBody(jsonMediaType))
                .build()
        ) { root ->
            val obj = root.optJSONObject("result") ?: JSONObject()
            CloudflareKvNamespace(
                id = obj.optString("id"),
                title = obj.optString("title", title)
            )
        }
    }

    suspend fun uploadModuleWorker(
        apiToken: String,
        accountId: String,
        scriptName: String,
        workerJsCode: String,
        kvNamespaceId: String?,
        plainVars: Map<String, String>,
        secretVars: Map<String, String>,
        includeAiBinding: Boolean
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val bindings = JSONArray()
        if (!kvNamespaceId.isNullOrBlank()) {
            bindings.put(
                JSONObject()
                    .put("type", "kv_namespace")
                    .put("name", "BOT_KV")
                    .put("namespace_id", kvNamespaceId)
            )
        }
        plainVars.forEach { (k, v) ->
            bindings.put(
                JSONObject()
                    .put("type", "plain_text")
                    .put("name", k)
                    .put("text", v)
            )
        }
        if (includeAiBinding) {
            bindings.put(
                JSONObject()
                    .put("type", "ai")
                    .put("name", "AI")
            )
        }

        val metadata = JSONObject()
            .put("main_module", "worker.js")
            .put("compatibility_date", "2024-11-01")
            .put("bindings", bindings)
            .toString()

        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "metadata",
                null,
                metadata.toRequestBody(jsonMediaType)
            )
            .addFormDataPart(
                "worker.js",
                "worker.js",
                workerJsCode.toRequestBody(jsModuleMediaType)
            )
            .build()

        val uploadResult = executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts/${scriptName.trim()}")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .put(multipartBody)
                .build()
        ) { Unit }

        if (uploadResult is ApiResult.Error) {
            return@withContext uploadResult
        }

        // Set each secret explicitly via Cloudflare's official /secrets endpoint
        for ((key, value) in secretVars) {
            if (value.isNotBlank()) {
                val secRes = putWorkerSecret(apiToken, accountId, scriptName, key, value)
                if (secRes is ApiResult.Error) {
                    return@withContext ApiResult.Error(
                        "ورکر آپلود شد اما ثبت سکرت $key خطا داد: ${secRes.message}",
                        secRes.code
                    )
                }
            }
        }
        ApiResult.Success(Unit)
    }

    suspend fun putWorkerSecret(
        apiToken: String,
        accountId: String,
        scriptName: String,
        secretName: String,
        secretValue: String
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("name", secretName)
            .put("text", secretValue)
            .put("type", "secret_text")
            .toString()
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts/${scriptName.trim()}/secrets")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .put(body.toRequestBody(jsonMediaType))
                .build()
        ) { Unit }
    }

    suspend fun setWorkerCronSchedules(
        apiToken: String,
        accountId: String,
        scriptName: String,
        crons: List<String>
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        crons.forEach { c -> arr.put(JSONObject().put("cron", c)) }
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts/${scriptName.trim()}/schedules")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .put(arr.toString().toRequestBody(jsonMediaType))
                .build()
        ) { Unit }
    }

    suspend fun enableWorkerSubdomain(
        apiToken: String,
        accountId: String,
        scriptName: String,
        enabled: Boolean = true
    ): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("enabled", enabled)
            .toString()
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts/${scriptName.trim()}/subdomain")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .post(body.toRequestBody(jsonMediaType))
                .build()
        ) { root ->
            root.optJSONObject("result")?.optBoolean("enabled", enabled) ?: enabled
        }
    }

    suspend fun deleteWorker(
        apiToken: String,
        accountId: String,
        scriptName: String
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/workers/scripts/${scriptName.trim()}?force=true")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .delete()
                .build()
        ) { Unit }
    }

    suspend fun listKvKeys(
        apiToken: String,
        accountId: String,
        namespaceId: String
    ): ApiResult<List<String>> = withContext(Dispatchers.IO) {
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/storage/kv/namespaces/${namespaceId.trim()}/keys?limit=100")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .get()
                .build()
        ) { root ->
            val arr = root.optJSONArray("result") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getJSONObject(i).optString("name"))
                }
            }
        }
    }

    suspend fun readKvValue(
        apiToken: String,
        accountId: String,
        namespaceId: String,
        key: String
    ): ApiResult<CloudflareKvPair> = withContext(Dispatchers.IO) {
        try {
            val encodedKey = URLEncoder.encode(key, "UTF-8").replace("+", "%20")
            val req = Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/storage/kv/namespaces/${namespaceId.trim()}/values/$encodedKey")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(CloudflareKvPair(key, raw))
                } else {
                    ApiResult.Error(parseCfError(raw, resp.code), resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در خواندن کلید KV: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun writeKvValue(
        apiToken: String,
        accountId: String,
        namespaceId: String,
        key: String,
        value: String
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val encodedKey = URLEncoder.encode(key, "UTF-8").replace("+", "%20")
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/storage/kv/namespaces/${namespaceId.trim()}/values/$encodedKey")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .put(value.toRequestBody("text/plain; charset=utf-8".toMediaType()))
                .build()
        ) { Unit }
    }

    suspend fun deleteKvKey(
        apiToken: String,
        accountId: String,
        namespaceId: String,
        key: String
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val encodedKey = URLEncoder.encode(key, "UTF-8").replace("+", "%20")
        executeJsonRequest(
            Request.Builder()
                .url("$baseUrl/accounts/${accountId.trim()}/storage/kv/namespaces/${namespaceId.trim()}/values/$encodedKey")
                .header("Authorization", "Bearer ${apiToken.trim()}")
                .delete()
                .build()
        ) { Unit }
    }

    suspend fun pingWorkerHealth(workerUrl: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val url = workerUrl.trim().toHttpUrl()
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("پاسخ HTTP ${resp.code}: $body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در اتصال به ورکر: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun fetchWorkerLogs(workerUrl: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trim().trimEnd('/')
            val url = "$base/logs".toHttpUrl()
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("پاسخ HTTP ${resp.code}: $body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در دریافت لاگ ورکر: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun triggerWorkerRubikaPoll(workerUrl: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trim().trimEnd('/')
            val url = "$base/poll-rubika".toHttpUrl()
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("پاسخ HTTP ${resp.code}: $body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در فراخوانی پولینگ ورکر: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun testWorkerRubikaEdge(workerUrl: String): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trim().trimEnd('/')
            val url = "$base/test-rubika".toHttpUrl()
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && body.isNotBlank()) {
                    ApiResult.Success(JSONObject(body))
                } else {
                    ApiResult.Error("پاسخ HTTP ${resp.code}: $body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در تست ارتباط ورکر با روبیکا: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun sendWebhookSimulation(
        workerUrl: String,
        pathSuffix: String,
        jsonPayload: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trimEnd('/')
            val suffix = if (pathSuffix.startsWith("/")) pathSuffix else "/$pathSuffix"
            val req = Request.Builder()
                .url("$base$suffix")
                .post(jsonPayload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success("HTTP ${resp.code} OK\n$body")
                } else {
                    ApiResult.Error("HTTP ${resp.code}\n$body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در تست وب‌هوک: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun sendBridgeUpdateRaw(
        workerUrl: String,
        jsonPayload: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trimEnd('/')
            val req = Request.Builder()
                .url("$base/receiveUpdate?bridge=1")
                .header("X-Margo-Bridge", "1")
                .post(jsonPayload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("HTTP ${resp.code}\n$body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در پل ارتباطی ورکر: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun sendBridgeUpdatesBatch(
        workerUrl: String,
        updatesJson: List<String>
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        if (updatesJson.isEmpty()) return@withContext ApiResult.Success("{\"status\":\"OK\",\"handled\":false,\"pendingActions\":[]}")
        try {
            val arr = JSONArray()
            for (raw in updatesJson) {
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                if (obj != null) arr.put(obj)
            }
            val payload = JSONObject().put("updates", arr).toString()
            val base = workerUrl.trimEnd('/')
            val req = Request.Builder()
                .url("$base/receiveUpdate?bridge=1")
                .header("X-Margo-Bridge", "1")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("HTTP ${resp.code}\n$body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در ارسال دسته‌ای پل زنده: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun fetchBridgeOutbox(workerUrl: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trim().trimEnd('/')
            if (base.isBlank()) return@withContext ApiResult.Error("آدرس ورکر خالی است")
            val req = Request.Builder()
                .url("$base/bridge-outbox")
                .header("X-Margo-Bridge", "1")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("HTTP ${resp.code}: $body", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطا در بررسی صف خروجی پل زنده: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun callWorkerTelegramAdmin(
        workerUrl: String,
        tgToken: String,
        method: String,
        payload: JSONObject = JSONObject()
    ): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val base = workerUrl.trimEnd('/')
            val wrapper = JSONObject()
                .put("auth", tgToken)
                .put("method", method)
                .put("payload", payload)
                .toString()
            val req = Request.Builder()
                .url("$base/tg-admin")
                .post(wrapper.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw.ifBlank { "{}" })
                if (resp.isSuccessful && json.optBoolean("ok", false)) {
                    ApiResult.Success(json)
                } else {
                    val desc = json.optString("description", "خطای پروکسی تلگرام (HTTP ${resp.code})")
                    ApiResult.Error(desc, json.optInt("error_code", resp.code))
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطای ارتباط با پروکسی ورکر تلگرام: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    private fun <T> executeJsonRequest(
        request: Request,
        mapper: (JSONObject) -> T
    ): ApiResult<T> {
        return try {
            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) {
                    return if (resp.isSuccessful) {
                        ApiResult.Success(mapper(JSONObject()))
                    } else {
                        ApiResult.Error("پاسخ خالی از سرور کلادفلر (HTTP ${resp.code})", resp.code)
                    }
                }
                val json = JSONObject(raw)
                val success = json.optBoolean("success", resp.isSuccessful)
                if (resp.isSuccessful && success) {
                    ApiResult.Success(mapper(json))
                } else {
                    ApiResult.Error(parseCfError(raw, resp.code), resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("خطای شبکه کلادفلر: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    private fun parseCfError(raw: String, code: Int): String {
        return try {
            val obj = JSONObject(raw)
            val errors = obj.optJSONArray("errors")
            if (errors != null && errors.length() > 0) {
                val msgs = buildList {
                    for (i in 0 until errors.length()) {
                        val e = errors.getJSONObject(i)
                        val errCode = e.optInt("code", 0)
                        val msg = e.optString("message", "Unknown error")
                        add(if (errCode > 0) "[$errCode] $msg" else msg)
                    }
                }
                msgs.joinToString(" | ")
            } else {
                "خطای کلادفلر (HTTP $code): ${raw.take(200)}"
            }
        } catch (_: Exception) {
            "خطای کلادفلر (HTTP $code): ${raw.take(200)}"
        }
    }

    companion object {
        private val sharedPool = ConnectionPool(12, 5, TimeUnit.MINUTES)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionPool(sharedPool)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        fun fastBridgeOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionPool(sharedPool)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
