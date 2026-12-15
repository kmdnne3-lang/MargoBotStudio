package com.example.data.repository

import com.example.data.local.CloudflareCredentials
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotDao
import com.example.data.local.DeployedBotEntity
import com.example.data.network.CloudflareApiClient
import com.example.data.network.RubikaBotApiClient
import com.example.data.network.TelegramBotApiClient
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.ApiResult
import com.example.domain.model.BotIdentity
import com.example.domain.model.BotPlatform
import com.example.domain.model.CloudflareAccount
import com.example.domain.model.CloudflareKvPair
import com.example.domain.model.CloudflareWorkerSummary
import com.example.domain.model.DeploymentStepResult
import com.example.domain.model.WebhookDiagnostic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.UUID

data class DeployBotRequest(
    val existingId: String? = null,
    val displayName: String,
    val workerName: String,
    val platform: BotPlatform,
    val templateId: String,
    val telegramToken: String,
    val rubikaToken: String,
    val adminChatId: String,
    val aiApiKey: String,
    val extraConfig: Map<String, String>,
    val customWorkerScript: String? = null
)

data class DeployBotOutcome(
    val bot: DeployedBotEntity?,
    val steps: List<DeploymentStepResult>,
    val success: Boolean,
    val summaryMessage: String
)

class BotRepository(
    private val credentialsStore: CredentialsStore,
    private val botDao: DeployedBotDao,
    val cloudflareApi: CloudflareApiClient = CloudflareApiClient(),
    val telegramApi: TelegramBotApiClient = TelegramBotApiClient(),
    val rubikaApi: RubikaBotApiClient = RubikaBotApiClient()
) {
    val credentialsFlow: Flow<CloudflareCredentials> = credentialsStore.credentialsFlow
    val deployedBotsFlow: Flow<List<DeployedBotEntity>> = botDao.observeAll()

    suspend fun verifyAndConnectCloudflare(
        apiToken: String,
        manualAccountId: String = "",
        manualSubdomain: String = ""
    ): ApiResult<CloudflareCredentials> {
        val cleanToken = apiToken.trim()
        when (val verifyRes = cloudflareApi.verifyToken(cleanToken)) {
            is ApiResult.Error -> return verifyRes
            is ApiResult.Success -> Unit
        }

        var accountId = manualAccountId.trim()
        var accountName = "Cloudflare Account"
        if (accountId.isBlank()) {
            when (val accRes = cloudflareApi.listAccounts(cleanToken)) {
                is ApiResult.Error -> return ApiResult.Error(
                    "توکن معتبر است اما دریافت لیست اکانت‌ها خطا داد: ${accRes.message}. می‌توانید شناسه اکانت (Account ID) را دستی وارد کنید."
                )
                is ApiResult.Success -> {
                    val first = accRes.data.firstOrNull()
                        ?: return ApiResult.Error("هیچ اکانت کلادفلری برای این توکن پیدا نشد.")
                    accountId = first.id
                    accountName = first.name
                }
            }
        }

        var subdomain = manualSubdomain.trim()
        if (subdomain.isBlank()) {
            when (val subRes = cloudflareApi.getWorkersSubdomain(cleanToken, accountId)) {
                is ApiResult.Success -> subdomain = subRes.data
                is ApiResult.Error -> {
                    // Subdomain may not exist yet; can be created on demand
                }
            }
        }

        val creds = CloudflareCredentials(
            apiToken = cleanToken,
            accountId = accountId,
            accountName = accountName,
            workersSubdomain = subdomain,
            isVerified = true,
            darkTheme = credentialsFlow.first().darkTheme
        )
        credentialsStore.saveCloudflareConfig(
            apiToken = creds.apiToken,
            accountId = creds.accountId,
            accountName = creds.accountName,
            workersSubdomain = creds.workersSubdomain,
            isVerified = true
        )
        return ApiResult.Success(creds)
    }

    suspend fun fetchAccounts(apiToken: String): ApiResult<List<CloudflareAccount>> =
        cloudflareApi.listAccounts(apiToken)

    suspend fun ensureSubdomain(
        apiToken: String,
        accountId: String,
        preferredSubdomain: String
    ): ApiResult<String> {
        val existing = cloudflareApi.getWorkersSubdomain(apiToken, accountId)
        if (existing is ApiResult.Success && existing.data.isNotBlank()) {
            return existing
        }
        val clean = sanitizeSubdomain(preferredSubdomain)
        return cloudflareApi.createWorkersSubdomain(apiToken, accountId, clean)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        credentialsStore.setDarkTheme(enabled)
    }

    suspend fun clearCloudflareCredentials() {
        credentialsStore.clearCredentials()
    }

    suspend fun validateBotToken(platform: BotPlatform, token: String): ApiResult<BotIdentity> {
        return when (platform) {
            BotPlatform.TELEGRAM -> telegramApi.getMe(token)
            BotPlatform.RUBIKA -> rubikaApi.getMe(token)
            BotPlatform.DUAL -> ApiResult.Error("برای تست تکی، پلتفرم تلگرام یا روبیکا را انتخاب کنید.")
        }
    }

    suspend fun deployBot(request: DeployBotRequest): DeployBotOutcome {
        val steps = mutableListOf<DeploymentStepResult>()
        val creds = credentialsFlow.first()
        if (creds.apiToken.isBlank() || creds.accountId.isBlank()) {
            return DeployBotOutcome(
                bot = null,
                steps = listOf(DeploymentStepResult("بررسی اتصال کلادفلر", false, "ابتدا توکن کلادفلر و شناسه اکانت را در تنظیمات ذخیره کنید.")),
                success = false,
                summaryMessage = "اطلاعات اتصال کلادفلر کامل نیست."
            )
        }

        val needsTg = request.platform == BotPlatform.TELEGRAM || request.platform == BotPlatform.DUAL
        val needsRubika = request.platform == BotPlatform.RUBIKA || request.platform == BotPlatform.DUAL

        var tgIdentity: BotIdentity? = null
        if (needsTg) {
            when (val res = telegramApi.getMe(request.telegramToken)) {
                is ApiResult.Error -> {
                    steps += DeploymentStepResult("تأیید توکن تلگرام (getMe)", false, res.message)
                    return DeployBotOutcome(null, steps, false, "خطا در توکن تلگرام: ${res.message}")
                }
                is ApiResult.Success -> {
                    tgIdentity = res.data
                    steps += DeploymentStepResult("تأیید توکن تلگرام", true, "@${res.data.username.ifBlank { res.data.title }}")
                }
            }
        }

        var rubikaIdentity: BotIdentity? = null
        if (needsRubika) {
            when (val res = rubikaApi.getMe(request.rubikaToken)) {
                is ApiResult.Error -> {
                    steps += DeploymentStepResult("تأیید توکن روبیکا (getMe)", false, res.message)
                    return DeployBotOutcome(null, steps, false, "خطا در توکن روبیکا: ${res.message}")
                }
                is ApiResult.Success -> {
                    rubikaIdentity = res.data
                    steps += DeploymentStepResult("تأیید توکن روبیکا", true, "${res.data.title} (${res.data.username})")
                }
            }
        }

        val workerName = sanitizeWorkerName(request.workerName)
        var subdomain = creds.workersSubdomain
        if (subdomain.isBlank()) {
            when (val subRes = ensureSubdomain(creds.apiToken, creds.accountId, "margo-${creds.accountId.take(6)}")) {
                is ApiResult.Error -> {
                    steps += DeploymentStepResult("یافتن زیردامنه workers.dev", false, subRes.message)
                    return DeployBotOutcome(null, steps, false, "زیردامنه workers.dev یافت نشد: ${subRes.message}")
                }
                is ApiResult.Success -> {
                    subdomain = subRes.data
                    credentialsStore.saveCloudflareConfig(
                        creds.apiToken,
                        creds.accountId,
                        creds.accountName,
                        subdomain,
                        creds.isVerified
                    )
                }
            }
        }
        steps += DeploymentStepResult("زیردامنه workers.dev", true, "$workerName.$subdomain.workers.dev")

        val kvTitle = "margo_kv_$workerName"
        val kvNamespaceId = when (val kvRes = cloudflareApi.createOrReuseKvNamespace(creds.apiToken, creds.accountId, kvTitle)) {
            is ApiResult.Success -> {
                steps += DeploymentStepResult("آماده‌سازی دیتابیس KV کلادفلر", true, "KV ID: ${kvRes.data.id.take(10)}...")
                kvRes.data.id
            }
            is ApiResult.Error -> {
                steps += DeploymentStepResult("هشدار دیتابیس KV", false, "${kvRes.message} (استقرار بدون KV ادامه می‌یابد)")
                null
            }
        }

        val template = BotTemplateCatalog.findById(request.templateId)
        val workerScript = request.customWorkerScript?.takeIf { it.isNotBlank() }
            ?: BotTemplateCatalog.generateWorkerScript(request.templateId, request.displayName)

        val extraJson = JSONObject().apply {
            request.extraConfig.forEach { (k, v) -> put(k, v) }
        }.toString()

        val plainVars = mapOf(
            "BOT_PLATFORM" to request.platform.name,
            "BOT_TEMPLATE" to request.templateId,
            "ADMIN_CHAT_ID" to request.adminChatId.trim(),
            "EXTRA_CONFIG" to extraJson
        )
        val secretVars = buildMap {
            if (request.telegramToken.isNotBlank()) put("TG_TOKEN", request.telegramToken.trim())
            if (request.rubikaToken.isNotBlank()) put("RUBIKA_TOKEN", rubikaApi.normalizeToken(request.rubikaToken))
            if (request.aiApiKey.isNotBlank()) put("AI_API_KEY", request.aiApiKey.trim())
        }

        val useCfAiBinding = template.usesAiBinding &&
            (request.extraConfig["AI_PROVIDER"]?.lowercase() ?: "cf") == "cf"

        var uploadRes = cloudflareApi.uploadModuleWorker(
            apiToken = creds.apiToken,
            accountId = creds.accountId,
            scriptName = workerName,
            workerJsCode = workerScript,
            kvNamespaceId = kvNamespaceId,
            plainVars = plainVars,
            secretVars = secretVars,
            includeAiBinding = useCfAiBinding
        )

        if (uploadRes is ApiResult.Error && useCfAiBinding) {
            // Fallback without AI binding if token lacks Workers AI permission
            uploadRes = cloudflareApi.uploadModuleWorker(
                apiToken = creds.apiToken,
                accountId = creds.accountId,
                scriptName = workerName,
                workerJsCode = workerScript,
                kvNamespaceId = kvNamespaceId,
                plainVars = plainVars,
                secretVars = secretVars,
                includeAiBinding = false
            )
            if (uploadRes is ApiResult.Success) {
                steps += DeploymentStepResult("آپلود ورکر بدون بایندینگ Workers AI", true, "برای Workers AI مجوز اضافه کنید یا کلید Gemini/OpenAI بدهید.")
            }
        }

        when (uploadRes) {
            is ApiResult.Error -> {
                steps += DeploymentStepResult("آپلود کد به کلادفلر ورکرز", false, uploadRes.message)
                return DeployBotOutcome(null, steps, false, "خطا در آپلود به کلادفلر: ${uploadRes.message}")
            }
            is ApiResult.Success -> {
                steps += DeploymentStepResult("آپلود کد به کلادفلر ورکرز", true, "اسکریپت $workerName با موفقیت مستقر شد")
            }
        }

        when (val enableRes = cloudflareApi.enableWorkerSubdomain(creds.apiToken, creds.accountId, workerName, true)) {
            is ApiResult.Error -> {
                steps += DeploymentStepResult("فعال‌سازی آدرس عمومی ورکر", false, enableRes.message)
                return DeployBotOutcome(null, steps, false, "خطا در فعال‌سازی workers.dev: ${enableRes.message}")
            }
            is ApiResult.Success -> {
                steps += DeploymentStepResult("فعال‌سازی آدرس عمومی ورکر", true, "آدرس HTTPS آماده شد")
            }
        }

        val workerUrl = "https://$workerName.$subdomain.workers.dev"
        val statusParts = mutableListOf<String>()
        var allWebhooksOk = true

        if (needsTg) {
            when (val tgHook = telegramApi.setWebhook(request.telegramToken, "$workerUrl/telegram")) {
                is ApiResult.Success -> {
                    steps += DeploymentStepResult("ثبت وب‌هوک تلگرام", true, tgHook.data)
                    statusParts += "TG ✓"
                }
                is ApiResult.Error -> {
                    allWebhooksOk = false
                    steps += DeploymentStepResult("ثبت وب‌هوک تلگرام", false, tgHook.message)
                    statusParts += "TG ✗"
                }
            }
        }

        if (needsRubika) {
            when (val rubHook = rubikaApi.registerAllEndpoints(request.rubikaToken, workerUrl)) {
                is ApiResult.Success -> {
                    steps += DeploymentStepResult("ثبت اندپوینت‌های روبیکا (v3)", true, rubHook.data.detailMessage)
                    statusParts += "Rubika ✓"
                }
                is ApiResult.Error -> {
                    allWebhooksOk = false
                    steps += DeploymentStepResult("ثبت اندپوینت‌های روبیکا (v3)", false, rubHook.message)
                    statusParts += "Rubika ✗"
                }
            }
        }

        val entity = DeployedBotEntity(
            id = request.existingId ?: UUID.randomUUID().toString(),
            displayName = request.displayName.trim().ifBlank { template.titleFa },
            workerName = workerName,
            workerUrl = workerUrl,
            platformName = request.platform.name,
            templateId = request.templateId,
            telegramToken = request.telegramToken.trim(),
            telegramUsername = tgIdentity?.username ?: "",
            rubikaToken = rubikaApi.normalizeToken(request.rubikaToken),
            rubikaUsername = rubikaIdentity?.username ?: "",
            kvNamespaceId = kvNamespaceId ?: "",
            adminChatId = request.adminChatId.trim(),
            aiApiKey = request.aiApiKey.trim(),
            extraConfigJson = extraJson,
            workerScript = workerScript,
            webhookStatusMessage = statusParts.joinToString(" | "),
            lastDeployedAt = System.currentTimeMillis(),
            isActive = allWebhooksOk
        )
        botDao.upsert(entity)

        return DeployBotOutcome(
            bot = entity,
            steps = steps,
            success = allWebhooksOk,
            summaryMessage = if (allWebhooksOk) {
                "ربات با موفقیت روی کلادفلر مستقر و متصل شد!"
            } else {
                "ورکر آپلود شد اما ثبت وب‌هوک با خطا مواجه شد. جزئیات را ببینید."
            }
        )
    }

    suspend fun syncRemoteWorkers(): ApiResult<List<CloudflareWorkerSummary>> {
        val creds = credentialsFlow.first()
        if (creds.apiToken.isBlank() || creds.accountId.isBlank()) {
            return ApiResult.Error("توکن کلادفلر تنظیم نشده است.")
        }
        val res = cloudflareApi.listWorkers(creds.apiToken, creds.accountId)
        if (res is ApiResult.Success) {
            res.data.forEach { remote ->
                val existing = botDao.getByWorkerName(remote.id)
                if (existing == null && creds.workersSubdomain.isNotBlank()) {
                    botDao.upsert(
                        DeployedBotEntity(
                            id = "cf_${remote.id}",
                            displayName = remote.id,
                            workerName = remote.id,
                            workerUrl = "https://${remote.id}.${creds.workersSubdomain}.workers.dev",
                            platformName = BotPlatform.DUAL.name,
                            templateId = "custom_worker",
                            telegramToken = "",
                            telegramUsername = "",
                            rubikaToken = "",
                            rubikaUsername = "",
                            kvNamespaceId = "",
                            adminChatId = "",
                            aiApiKey = "",
                            extraConfigJson = "{}",
                            workerScript = "",
                            webhookStatusMessage = "همگام‌سازی‌شده از کلادفلر",
                            lastDeployedAt = System.currentTimeMillis(),
                            isActive = true
                        )
                    )
                }
            }
        }
        return res
    }

    suspend fun repairBotWebhooks(bot: DeployedBotEntity): ApiResult<String> {
        val msgs = mutableListOf<String>()
        var hasError = false
        if (bot.telegramToken.isNotBlank()) {
            when (val tg = telegramApi.setWebhook(bot.telegramToken, "${bot.workerUrl}/telegram")) {
                is ApiResult.Success -> msgs += "تلگرام: ${tg.data}"
                is ApiResult.Error -> {
                    hasError = true
                    msgs += "خطای تلگرام: ${tg.message}"
                }
            }
        }
        if (bot.rubikaToken.isNotBlank()) {
            when (val rb = rubikaApi.registerAllEndpoints(bot.rubikaToken, bot.workerUrl)) {
                is ApiResult.Success -> msgs += "روبیکا: ${rb.data.detailMessage}"
                is ApiResult.Error -> {
                    hasError = true
                    msgs += "خطای روبیکا: ${rb.message}"
                }
            }
        }
        if (msgs.isEmpty()) return ApiResult.Error("هیچ توکن تلگرام یا روبیکایی برای این ربات ثبت نشده است.")
        val combined = msgs.joinToString("\n")
        botDao.upsert(
            bot.copy(
                webhookStatusMessage = if (hasError) "نیاز به بررسی" else "متصل ✓",
                isActive = !hasError
            )
        )
        return if (hasError) ApiResult.Error(combined) else ApiResult.Success(combined)
    }

    suspend fun runDiagnostics(bot: DeployedBotEntity): List<WebhookDiagnostic> {
        val list = mutableListOf<WebhookDiagnostic>()
        if (bot.telegramToken.isNotBlank()) {
            when (val info = telegramApi.getWebhookInfo(bot.telegramToken)) {
                is ApiResult.Success -> list += info.data
                is ApiResult.Error -> list += WebhookDiagnostic(
                    platform = BotPlatform.TELEGRAM,
                    isConfigured = false,
                    currentUrl = "",
                    lastError = info.message
                )
            }
        }
        if (bot.rubikaToken.isNotBlank()) {
            when (val me = rubikaApi.getMe(bot.rubikaToken)) {
                is ApiResult.Success -> list += WebhookDiagnostic(
                    platform = BotPlatform.RUBIKA,
                    isConfigured = true,
                    currentUrl = bot.workerUrl,
                    detailMessage = "ربات فعال: ${me.data.title} (@${me.data.username})"
                )
                is ApiResult.Error -> list += WebhookDiagnostic(
                    platform = BotPlatform.RUBIKA,
                    isConfigured = false,
                    currentUrl = bot.workerUrl,
                    lastError = me.message
                )
            }
        }
        return list
    }

    suspend fun updateBotScriptAndRedeploy(bot: DeployedBotEntity, newScript: String): DeployBotOutcome {
        val extraMap = mutableMapOf<String, String>()
        runCatching {
            val obj = JSONObject(bot.extraConfigJson)
            obj.keys().forEach { k -> extraMap[k] = obj.optString(k) }
        }
        return deployBot(
            DeployBotRequest(
                existingId = bot.id,
                displayName = bot.displayName,
                workerName = bot.workerName,
                platform = bot.platform,
                templateId = bot.templateId,
                telegramToken = bot.telegramToken,
                rubikaToken = bot.rubikaToken,
                adminChatId = bot.adminChatId,
                aiApiKey = bot.aiApiKey,
                extraConfig = extraMap,
                customWorkerScript = newScript
            )
        )
    }

    suspend fun deleteBot(bot: DeployedBotEntity, deleteFromCloudflare: Boolean): ApiResult<Unit> {
        val creds = credentialsFlow.first()
        if (bot.telegramToken.isNotBlank()) {
            telegramApi.deleteWebhook(bot.telegramToken)
        }
        if (deleteFromCloudflare && creds.apiToken.isNotBlank() && creds.accountId.isNotBlank()) {
            val res = cloudflareApi.deleteWorker(creds.apiToken, creds.accountId, bot.workerName)
            if (res is ApiResult.Error) return res
        }
        botDao.deleteById(bot.id)
        return ApiResult.Success(Unit)
    }

    suspend fun listKvKeys(namespaceId: String): ApiResult<List<String>> {
        val creds = credentialsFlow.first()
        if (creds.apiToken.isBlank() || creds.accountId.isBlank()) return ApiResult.Error("کلادفلر متصل نیست.")
        if (namespaceId.isBlank()) return ApiResult.Error("شناسه KV برای این ورکر ثبت نشده است.")
        return cloudflareApi.listKvKeys(creds.apiToken, creds.accountId, namespaceId)
    }

    suspend fun readKvValue(namespaceId: String, key: String): ApiResult<CloudflareKvPair> {
        val creds = credentialsFlow.first()
        return cloudflareApi.readKvValue(creds.apiToken, creds.accountId, namespaceId, key)
    }

    suspend fun writeKvValue(namespaceId: String, key: String, value: String): ApiResult<Unit> {
        val creds = credentialsFlow.first()
        return cloudflareApi.writeKvValue(creds.apiToken, creds.accountId, namespaceId, key, value)
    }

    suspend fun deleteKvKey(namespaceId: String, key: String): ApiResult<Unit> {
        val creds = credentialsFlow.first()
        return cloudflareApi.deleteKvKey(creds.apiToken, creds.accountId, namespaceId, key)
    }

    companion object {
        fun sanitizeWorkerName(raw: String): String {
            val cleaned = raw.trim().lowercase()
                .replace(Regex("[^a-z0-9-]"), "-")
                .replace(Regex("-+"), "-")
                .trim('-')
            return when {
                cleaned.isBlank() -> "margo-bot-${System.currentTimeMillis().toString().takeLast(5)}"
                cleaned.first().isDigit() -> "bot-$cleaned"
                else -> cleaned.take(54)
            }
        }

        fun sanitizeSubdomain(raw: String): String {
            val cleaned = raw.trim().lowercase()
                .replace(Regex("[^a-z0-9-]"), "-")
                .replace(Regex("-+"), "-")
                .trim('-')
            return if (cleaned.length < 3) "margo-studio" else cleaned.take(40)
        }
    }
}
