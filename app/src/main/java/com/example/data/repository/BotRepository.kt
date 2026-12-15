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
import com.example.domain.model.BotAiOrder
import com.example.domain.model.BotAiPlan
import com.example.domain.model.BotAiUserSummary
import com.example.domain.model.BotBroadcastUser
import com.example.domain.model.BotCoinOrder
import com.example.domain.model.BotCoinPackage
import com.example.domain.model.BotCoinReceipt
import com.example.domain.model.BotIdentity
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotStoreOrder
import com.example.domain.model.BotStoreProduct
import com.example.domain.model.BotSupportTicket
import com.example.domain.model.BotUploadedFile
import com.example.domain.model.CloudflareAccount
import com.example.domain.model.CloudflareKvPair
import com.example.domain.model.CloudflareWorkerSummary
import com.example.domain.model.DeploymentStepResult
import com.example.domain.model.WebhookDiagnostic
import com.example.domain.model.WorkerLogEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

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

data class RubikaBridgePollResult(
    val nextOffsetId: String,
    val receivedCount: Int,
    val repliedCount: Int,
    val lastError: String = ""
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
    private val outboxDrainCounters = ConcurrentHashMap<String, Int>()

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

    suspend fun setAutoRubikaBridge(enabled: Boolean) {
        credentialsStore.setAutoRubikaBridge(enabled)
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

        val normalizedTgToken = telegramApi.normalizeToken(request.telegramToken)
        val normalizedRubikaToken = rubikaApi.normalizeToken(request.rubikaToken)

        var tgIdentity: BotIdentity? = null
        if (needsTg) {
            if (normalizedTgToken.isBlank()) {
                steps += DeploymentStepResult("تأیید توکن تلگرام (getMe)", false, "توکن ربات تلگرام خالی است.")
                return DeployBotOutcome(null, steps, false, "خطا در توکن تلگرام: توکن وارد نشده است.")
            }
            when (val res = telegramApi.getMe(normalizedTgToken)) {
                is ApiResult.Error -> {
                    if (res.code > 0) {
                        steps += DeploymentStepResult("تأیید توکن تلگرام (getMe)", false, res.message)
                        return DeployBotOutcome(null, steps, false, "خطا در توکن تلگرام: ${res.message}")
                    } else {
                        steps += DeploymentStepResult(
                            "تأیید توکن تلگرام (عبور از فیلترینگ)",
                            true,
                            "دسترسی مستقیم گوشی به تلگرام برقرار نشد؛ ثبت وب‌هوک از طریق کلادفلر ادامه می‌یابد."
                        )
                    }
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
        val rawScriptOrDefault = request.customWorkerScript?.takeIf { it.isNotBlank() }
            ?: BotTemplateCatalog.generateWorkerScript(request.templateId, request.displayName)
        val workerScript = BotTemplateCatalog.ensureValidWorkerModuleScript(
            rawScript = rawScriptOrDefault,
            botName = request.displayName.ifBlank { template.titleFa },
            templateId = request.templateId
        )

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
            if (normalizedTgToken.isNotBlank()) put("TG_TOKEN", normalizedTgToken)
            if (normalizedRubikaToken.isNotBlank()) put("RUBIKA_TOKEN", normalizedRubikaToken)
            if (request.aiApiKey.isNotBlank()) put("AI_API_KEY", request.aiApiKey.trim())
        }

        val aiPref = request.extraConfig["AI_PROVIDER"]?.lowercase() ?: "auto"
        val useCfAiBinding = template.usesAiBinding && (aiPref == "cf" || aiPref == "auto" || aiPref.isBlank())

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
        waitForWorkerEdgeReady(workerUrl)
        val statusParts = mutableListOf<String>()
        var allWebhooksOk = true

        if (needsTg) {
            when (val tgHook = setTelegramWebhookWithFallback(workerUrl, normalizedTgToken)) {
                is ApiResult.Success -> {
                    if (tgIdentity == null) {
                        val proxyMe = cloudflareApi.callWorkerTelegramAdmin(workerUrl, normalizedTgToken, "getMe")
                        if (proxyMe is ApiResult.Success) {
                            val r = proxyMe.data.optJSONObject("result")
                            if (r != null) {
                                tgIdentity = BotIdentity(
                                    platform = BotPlatform.TELEGRAM,
                                    id = r.optLong("id").toString(),
                                    title = r.optString("first_name", "Telegram Bot"),
                                    username = r.optString("username")
                                )
                            }
                        }
                    }
                    val info = getTelegramWebhookInfoWithFallback(workerUrl, normalizedTgToken)
                    val hookVerified = info is ApiResult.Success && info.data.isConfigured
                    val hookErr = (info as? ApiResult.Success)?.data?.lastError.orEmpty()
                    val detail = when {
                        hookErr.isNotBlank() -> "${tgHook.data} | هشدار تلگرام: $hookErr"
                        hookVerified -> "${tgHook.data} (تأیید شده روی سرور تلگرام)"
                        else -> tgHook.data
                    }
                    steps += DeploymentStepResult("ثبت وب‌هوک تلگرام", true, detail)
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
            when (val cronRes = cloudflareApi.setWorkerCronSchedules(creds.apiToken, creds.accountId, workerName, listOf("*/15 * * * *"))) {
                is ApiResult.Success -> {
                    steps += DeploymentStepResult("کرون‌پولینگ خودکار روبیکا", true, "دریافت دوره‌ای روبیکا هر ۱۵ دقیقه (بهینه‌سازی مصرف KV)")
                }
                is ApiResult.Error -> {
                    steps += DeploymentStepResult("کرون‌پولینگ روبیکا (اختیاری)", true, "تنظیم کرون خودکار انجام نشد؛ از وب‌هوک یا پل زنده داخل اپ استفاده کنید")
                }
            }
            when (val rubHook = rubikaApi.registerAllEndpoints(normalizedRubikaToken, workerUrl)) {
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
            when (val edgeProbe = cloudflareApi.testWorkerRubikaEdge(workerUrl)) {
                is ApiResult.Success -> {
                    val reachable = edgeProbe.data.optBoolean("rubikaReachable", false)
                    val detail = edgeProbe.data.optString("detail")
                    if (reachable) {
                        steps += DeploymentStepResult(
                            "تست ارتباط سرور کلادفلر با روبیکا",
                            true,
                            "سرور کلادفلر به botapi.rubika.ir متصل شد ✓"
                        )
                    } else if (creds.autoRubikaBridge) {
                        val cleared = rubikaApi.clearWebhookEndpoints(normalizedRubikaToken, workerUrl)
                        if (cleared is ApiResult.Success) {
                            allWebhooksOk = true
                            steps += DeploymentStepResult(
                                "فعال‌سازی خودکار پل زنده روبیکا",
                                true,
                                "سرور کلادفلر به روبیکا دسترسی مستقیم نداشت؛ تمام وب‌هوک‌ها (پیام و دکمه‌های اینلاین) برای پل زنده پاک‌سازی شد ✓"
                            )
                        } else {
                            steps += DeploymentStepResult(
                                "هشدار شبکه کلادفلر به روبیکا",
                                false,
                                "سرور کلادفلر نتوانست به روبیکا وصل شود ($detail). پل زنده اپلیکیشن پیام‌ها را پردازش می‌کند."
                            )
                        }
                    } else {
                        steps += DeploymentStepResult(
                            "هشدار شبکه کلادفلر به روبیکا",
                            false,
                            "سرور کلادفلر نتوانست به روبیکا وصل شود ($detail). برای پاسخ‌دهی فوری، در صفحه مدیریت «حالت پل زنده روبیکا» را روشن کنید."
                        )
                    }
                }
                is ApiResult.Error -> {
                    if (creds.autoRubikaBridge) {
                        rubikaApi.clearWebhookEndpoints(normalizedRubikaToken, workerUrl)
                    }
                    steps += DeploymentStepResult(
                        "بررسی دسترسی کلادفلر به روبیکا",
                        creds.autoRubikaBridge,
                        if (creds.autoRubikaBridge) {
                            "پل زنده خودکار برای دریافت پیام‌ها و دکمه‌های روبیکا فعال شد ✓"
                        } else {
                            "تست ارتباط لبه کلادفلر ناموفق بود؛ در صورت عدم پاسخ ربات در روبیکا، از «پل زنده روبیکا» استفاده کنید."
                        }
                    )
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
            telegramToken = normalizedTgToken,
            telegramUsername = tgIdentity?.username ?: "",
            rubikaToken = normalizedRubikaToken,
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
        val creds = credentialsFlow.first()
        val msgs = mutableListOf<String>()
        var hasError = false
        if (bot.telegramToken.isNotBlank()) {
            when (val tg = setTelegramWebhookWithFallback(bot.workerUrl, bot.telegramToken)) {
                is ApiResult.Success -> msgs += "تلگرام: ${tg.data}"
                is ApiResult.Error -> {
                    hasError = true
                    msgs += "خطای تلگرام: ${tg.message}"
                }
            }
        }
        if (bot.rubikaToken.isNotBlank()) {
            val edgeProbe = cloudflareApi.testWorkerRubikaEdge(bot.workerUrl)
            val edgeReachable = edgeProbe is ApiResult.Success && edgeProbe.data.optBoolean("rubikaReachable", false)
            if (!edgeReachable && creds.autoRubikaBridge) {
                when (val clr = rubikaApi.clearWebhookEndpoints(bot.rubikaToken, bot.workerUrl)) {
                    is ApiResult.Success -> msgs += "روبیکا (حالت پل زنده خودکار): ${clr.data}"
                    is ApiResult.Error -> {
                        hasError = true
                        msgs += "خطای تنظیم پل زنده روبیکا: ${clr.message}"
                    }
                }
            } else {
                when (val rb = rubikaApi.registerAllEndpoints(bot.rubikaToken, bot.workerUrl)) {
                    is ApiResult.Success -> msgs += "روبیکا: ${rb.data.detailMessage}"
                    is ApiResult.Error -> {
                        hasError = true
                        msgs += "خطای روبیکا: ${rb.message}"
                    }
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

        // Check live Cloudflare Worker status & secret bindings
        when (val health = cloudflareApi.pingWorkerHealth(bot.workerUrl)) {
            is ApiResult.Success -> {
                val json = runCatching { JSONObject(health.data) }.getOrNull()
                if (json != null) {
                    val hasTg = json.optBoolean("hasTgToken", false)
                    val hasRub = json.optBoolean("hasRubikaToken", false)
                    val kv = json.optBoolean("kvConnected", false)
                    val statusSummary = buildString {
                        append("ورکر آنلاین ✓ | ")
                        append("KV: ${if (kv) "✓" else "✗"}")
                        if (bot.telegramToken.isNotBlank()) append(" | TG_TOKEN: ${if (hasTg) "✓" else "✗"}")
                        if (bot.rubikaToken.isNotBlank()) append(" | RUBIKA_TOKEN: ${if (hasRub) "✓" else "✗"}")
                    }
                    list += WebhookDiagnostic(
                        platform = bot.platform,
                        isConfigured = kv && (bot.telegramToken.isBlank() || hasTg) && (bot.rubikaToken.isBlank() || hasRub),
                        currentUrl = bot.workerUrl,
                        detailMessage = statusSummary,
                        lastError = if ((bot.telegramToken.isNotBlank() && !hasTg) || (bot.rubikaToken.isNotBlank() && !hasRub)) {
                            "سکرت توکن در ورکر یافت نشد — دکمه «بروزرسانی هسته ورکر» را بزنید."
                        } else ""
                    )
                }
            }
            is ApiResult.Error -> {
                list += WebhookDiagnostic(
                    platform = bot.platform,
                    isConfigured = false,
                    currentUrl = bot.workerUrl,
                    lastError = "ورکر در دسترس نیست: ${health.message}"
                )
            }
        }

        if (bot.telegramToken.isNotBlank()) {
            when (val info = getTelegramWebhookInfoWithFallback(bot.workerUrl, bot.telegramToken)) {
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
            val edgeRes = cloudflareApi.testWorkerRubikaEdge(bot.workerUrl)
            val edgeReachable = edgeRes is ApiResult.Success && edgeRes.data.optBoolean("rubikaReachable", false)
            val edgeDetail = when (edgeRes) {
                is ApiResult.Success -> edgeRes.data.optString("detail")
                is ApiResult.Error -> edgeRes.message
            }
            when (val me = rubikaApi.getMe(bot.rubikaToken)) {
                is ApiResult.Success -> list += WebhookDiagnostic(
                    platform = BotPlatform.RUBIKA,
                    isConfigured = edgeReachable,
                    currentUrl = bot.workerUrl,
                    detailMessage = buildString {
                        append("ربات فعال: ${me.data.title} (@${me.data.username})")
                        append(if (edgeReachable) " | ارتباط کلادفلر ↔ روبیکا ✓" else " | کلادفلر ↔ روبیکا مسدود است")
                    },
                    lastError = if (edgeReachable) "" else "سرور کلادفلر مستقیماً به botapi.rubika.ir دسترسی ندارد یا فیلتر است ($edgeDetail). برای پاسخ‌دهی قطعی روی دکمه «حالت پل زنده روبیکا» بزنید."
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

    suspend fun fetchWorkerLogs(workerUrl: String): ApiResult<String> =
        cloudflareApi.fetchWorkerLogs(workerUrl)

    suspend fun triggerWorkerRubikaPoll(workerUrl: String): ApiResult<String> =
        cloudflareApi.triggerWorkerRubikaPoll(workerUrl)

    suspend fun sendTelegramMessageWithFallback(
        workerUrl: String,
        botToken: String,
        chatId: String,
        text: String
    ): ApiResult<String> {
        val direct = telegramApi.sendTestMessage(botToken, chatId, text)
        if (direct is ApiResult.Success || direct is ApiResult.Error && direct.code > 0 || workerUrl.isBlank()) {
            return direct
        }
        val payload = JSONObject().put("chat_id", chatId.trim()).put("text", text)
        return when (val proxied = cloudflareApi.callWorkerTelegramAdmin(workerUrl, telegramApi.normalizeToken(botToken), "sendMessage", payload)) {
            is ApiResult.Success -> {
                val msgId = proxied.data.optJSONObject("result")?.optLong("message_id", 0L) ?: 0L
                ApiResult.Success("پیام از طریق پروکسی کلادفلر ارسال شد (شناسه پیام: $msgId)")
            }
            is ApiResult.Error -> proxied
        }
    }

    suspend fun switchRubikaToPollingMode(bot: DeployedBotEntity): ApiResult<String> {
        if (bot.rubikaToken.isBlank()) {
            return ApiResult.Error("توکن ربات روبیکا ثبت نشده است.")
        }
        val res = rubikaApi.clearWebhookEndpoints(bot.rubikaToken, bot.workerUrl)
        if (res is ApiResult.Success) {
            botDao.upsert(
                bot.copy(
                    webhookStatusMessage = "حالت پل زنده / getUpdates فعال ✓",
                    isActive = true
                )
            )
        }
        return res
    }

    private suspend fun executeRubikaPendingActions(
        botToken: String,
        pending: JSONArray?
    ): Pair<Int, String> {
        if (pending == null || pending.length() == 0) return 0 to ""
        var replied = 0
        var lastErr = ""
        for (i in 0 until pending.length()) {
            val action = pending.optJSONObject(i) ?: continue
            val method = action.optString("method")
            val payload = action.optJSONObject("payload") ?: JSONObject()
            if (method.isBlank()) continue
            var execRes = rubikaApi.executeRawMethod(botToken, method, payload)
            // First fallback: strip chat_keypad while preserving inline_keypad so message buttons remain intact
            if (execRes is ApiResult.Error && method == "sendMessage" && payload.has("chat_keypad")) {
                val inlineOnlyPayload = JSONObject(payload.toString()).apply {
                    remove("chat_keypad")
                    remove("chat_keypad_type")
                }
                execRes = rubikaApi.executeRawMethod(botToken, method, inlineOnlyPayload)
            }
            // Second fallback: try chat_keypad only without inline_keypad
            if (execRes is ApiResult.Error && method == "sendMessage" && payload.has("inline_keypad") && payload.has("chat_keypad")) {
                val chatOnlyPayload = JSONObject(payload.toString()).apply {
                    remove("inline_keypad")
                }
                execRes = rubikaApi.executeRawMethod(botToken, method, chatOnlyPayload)
            }
            // Final fallback: plain text message
            if (execRes is ApiResult.Error && method == "sendMessage" && (payload.has("inline_keypad") || payload.has("chat_keypad"))) {
                val plainPayload = JSONObject(payload.toString()).apply {
                    remove("inline_keypad")
                    remove("chat_keypad")
                    remove("chat_keypad_type")
                }
                execRes = rubikaApi.executeRawMethod(botToken, method, plainPayload)
            }
            when (execRes) {
                is ApiResult.Success -> replied++
                is ApiResult.Error -> lastErr = execRes.message
            }
        }
        return replied to lastErr
    }

    suspend fun pollRubikaAndForwardToWorker(
        bot: DeployedBotEntity,
        offsetId: String?
    ): ApiResult<RubikaBridgePollResult> {
        if (bot.rubikaToken.isBlank()) {
            return ApiResult.Error("توکن ربات روبیکا ثبت نشده است.")
        }
        return when (val res = rubikaApi.getUpdates(bot.rubikaToken, offsetId, limit = 25)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                var replied = 0
                var lastErr = ""
                if (res.data.updatesJson.isNotEmpty()) {
                    val fwd = cloudflareApi.sendBridgeUpdatesBatch(bot.workerUrl, res.data.updatesJson)
                    if (fwd is ApiResult.Success) {
                        val fwdJson = runCatching { JSONObject(fwd.data) }.getOrNull()
                        val handled = fwdJson?.optBoolean("handled", false) == true
                        val pending = fwdJson?.optJSONArray("pendingActions")
                        if (pending != null && pending.length() > 0) {
                            val (rCount, errMsg) = executeRubikaPendingActions(bot.rubikaToken, pending)
                            replied += rCount
                            if (errMsg.isNotBlank()) lastErr = errMsg
                        } else if (handled) {
                            replied += res.data.updatesJson.size
                        } else {
                            val errFromWorker = fwdJson?.optString("error").orEmpty()
                            if (errFromWorker.isNotBlank()) lastErr = errFromWorker
                        }
                    } else if (fwd is ApiResult.Error) {
                        lastErr = fwd.message
                    }
                }
                val cycle = (outboxDrainCounters[bot.id] ?: 0) + 1
                outboxDrainCounters[bot.id] = cycle
                if (res.data.updatesJson.isEmpty() && cycle % 3 == 0 && bot.workerUrl.isNotBlank()) {
                    val outboxRes = cloudflareApi.fetchBridgeOutbox(bot.workerUrl)
                    if (outboxRes is ApiResult.Success) {
                        val outJson = runCatching { JSONObject(outboxRes.data) }.getOrNull()
                        val queued = outJson?.optJSONArray("pendingActions")
                        if (queued != null && queued.length() > 0) {
                            val (rCount, errMsg) = executeRubikaPendingActions(bot.rubikaToken, queued)
                            replied += rCount
                            if (errMsg.isNotBlank()) lastErr = errMsg
                        }
                    }
                }
                ApiResult.Success(
                    RubikaBridgePollResult(
                        nextOffsetId = res.data.nextOffsetId,
                        receivedCount = res.data.updatesJson.size,
                        repliedCount = replied,
                        lastError = lastErr
                    )
                )
            }
        }
    }

    suspend fun autoUpgradeOutdatedBotsIfNeeded(): Int {
        val creds = credentialsFlow.first()
        if (!creds.isVerified || creds.apiToken.isBlank() || creds.accountId.isBlank()) return 0
        val bots = deployedBotsFlow.first()
        val probeScript = BotTemplateCatalog.generateWorkerScript("custom_worker", "probe")
        val currentMarker = Regex("MARGO_RT_VER=\\d+").find(probeScript)?.value ?: "MARGO_RT_VER=6"
        val outdated = bots.filter {
            it.isActive &&
                it.templateId != "custom_worker" &&
                it.workerName.isNotBlank() &&
                !it.workerScript.contains(currentMarker)
        }.take(10)
        if (outdated.isEmpty()) return 0

        var upgraded = 0
        for (bot in outdated) {
            val freshScript = BotTemplateCatalog.generateWorkerScript(bot.templateId, bot.displayName)
            val extraMap = mutableMapOf<String, String>()
            runCatching {
                val obj = JSONObject(bot.extraConfigJson)
                obj.keys().forEach { k -> extraMap[k] = obj.optString(k) }
            }
            val plainVars = mapOf(
                "BOT_PLATFORM" to bot.platform.name,
                "BOT_TEMPLATE" to bot.templateId,
                "ADMIN_CHAT_ID" to bot.adminChatId.trim(),
                "EXTRA_CONFIG" to JSONObject().apply { extraMap.forEach { (k, v) -> put(k, v) } }.toString()
            )
            val secretVars = buildMap {
                if (bot.telegramToken.isNotBlank()) put("TG_TOKEN", telegramApi.normalizeToken(bot.telegramToken))
                if (bot.rubikaToken.isNotBlank()) put("RUBIKA_TOKEN", rubikaApi.normalizeToken(bot.rubikaToken))
                if (bot.aiApiKey.isNotBlank()) put("AI_API_KEY", bot.aiApiKey.trim())
            }
            val template = BotTemplateCatalog.findById(bot.templateId)
            val aiPref = extraMap["AI_PROVIDER"]?.lowercase() ?: "auto"
            val useCfAiBinding = template.usesAiBinding && (aiPref == "cf" || aiPref == "auto" || aiPref.isBlank())
            val kvId = bot.kvNamespaceId.takeIf { it.isNotBlank() }

            var uploadRes = cloudflareApi.uploadModuleWorker(
                apiToken = creds.apiToken,
                accountId = creds.accountId,
                scriptName = bot.workerName,
                workerJsCode = freshScript,
                kvNamespaceId = kvId,
                plainVars = plainVars,
                secretVars = secretVars,
                includeAiBinding = useCfAiBinding
            )
            if (uploadRes is ApiResult.Error && useCfAiBinding) {
                uploadRes = cloudflareApi.uploadModuleWorker(
                    apiToken = creds.apiToken,
                    accountId = creds.accountId,
                    scriptName = bot.workerName,
                    workerJsCode = freshScript,
                    kvNamespaceId = kvId,
                    plainVars = plainVars,
                    secretVars = secretVars,
                    includeAiBinding = false
                )
            }
            if (uploadRes is ApiResult.Success) {
                if (bot.rubikaToken.isNotBlank()) {
                    cloudflareApi.setWorkerCronSchedules(
                        creds.apiToken,
                        creds.accountId,
                        bot.workerName,
                        listOf("*/15 * * * *")
                    )
                }
                botDao.upsert(
                    bot.copy(
                        workerScript = freshScript,
                        lastDeployedAt = System.currentTimeMillis()
                    )
                )
                upgraded++
            }
        }
        return upgraded
    }

    private suspend fun waitForWorkerEdgeReady(workerUrl: String) {
        repeat(4) { attempt ->
            if (cloudflareApi.pingWorkerHealth(workerUrl) is ApiResult.Success) return
            if (attempt < 3) delay(1200L)
        }
    }

    private suspend fun setTelegramWebhookWithFallback(workerUrl: String, botToken: String): ApiResult<String> {
        val webhookUrl = "${workerUrl.trimEnd('/')}/telegram"
        val direct = telegramApi.setWebhook(botToken, webhookUrl)
        if (direct is ApiResult.Success || (direct is ApiResult.Error && direct.code > 0)) {
            return direct
        }
        val payload = JSONObject()
            .put("url", webhookUrl)
            .put("drop_pending_updates", true)
            .put("allowed_updates", JSONArray(listOf("message", "edited_message", "callback_query")))
        return when (val proxied = cloudflareApi.callWorkerTelegramAdmin(workerUrl, telegramApi.normalizeToken(botToken), "setWebhook", payload)) {
            is ApiResult.Success -> ApiResult.Success(
                proxied.data.optString("description", "وب‌هوک تلگرام از طریق کلادفلر ثبت شد")
            )
            is ApiResult.Error -> proxied
        }
    }

    private suspend fun getTelegramWebhookInfoWithFallback(workerUrl: String, botToken: String): ApiResult<WebhookDiagnostic> {
        val direct = telegramApi.getWebhookInfo(botToken)
        if (direct is ApiResult.Success || (direct is ApiResult.Error && direct.code > 0) || workerUrl.isBlank()) {
            return direct
        }
        return when (val proxied = cloudflareApi.callWorkerTelegramAdmin(workerUrl, telegramApi.normalizeToken(botToken), "getWebhookInfo")) {
            is ApiResult.Success -> {
                val res = proxied.data.optJSONObject("result") ?: JSONObject()
                val url = res.optString("url")
                ApiResult.Success(
                    WebhookDiagnostic(
                        platform = BotPlatform.TELEGRAM,
                        isConfigured = url.isNotBlank(),
                        currentUrl = url,
                        pendingUpdates = res.optInt("pending_update_count", 0),
                        lastError = res.optString("last_error_message"),
                        detailMessage = if (url.isNotBlank()) "متصل و آماده دریافت پیام (بررسی‌شده از کلادفلر)" else "وب‌هوک تنظیم نشده است"
                    )
                )
            }
            is ApiResult.Error -> proxied
        }
    }

    suspend fun updateBotConfigAndRedeploy(
        bot: DeployedBotEntity,
        displayName: String,
        platform: BotPlatform,
        telegramToken: String,
        rubikaToken: String,
        adminChatId: String,
        aiApiKey: String,
        extraConfig: Map<String, String>,
        regenerateTemplateScript: Boolean = true
    ): DeployBotOutcome {
        val scriptToUse = if (regenerateTemplateScript && bot.templateId != "custom_worker") {
            null
        } else {
            bot.workerScript.ifBlank { null }
        }
        return deployBot(
            DeployBotRequest(
                existingId = bot.id,
                displayName = displayName,
                workerName = bot.workerName,
                platform = platform,
                templateId = bot.templateId,
                telegramToken = telegramToken,
                rubikaToken = rubikaToken,
                adminChatId = adminChatId,
                aiApiKey = aiApiKey,
                extraConfig = extraConfig,
                customWorkerScript = scriptToUse
            )
        )
    }

    suspend fun setWorkerActiveState(bot: DeployedBotEntity, enabled: Boolean): ApiResult<DeployedBotEntity> {
        val creds = credentialsFlow.first()
        if (creds.apiToken.isBlank() || creds.accountId.isBlank()) {
            return ApiResult.Error("اتصال کلادفلر تنظیم نشده است.")
        }
        return when (val res = cloudflareApi.enableWorkerSubdomain(creds.apiToken, creds.accountId, bot.workerName, enabled)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val updated = bot.copy(
                    isActive = enabled,
                    webhookStatusMessage = if (enabled) "ورکر فعال شد ✓" else "ورکر موقتاً متوقف شد ⏸"
                )
                botDao.upsert(updated)
                ApiResult.Success(updated)
            }
        }
    }

    suspend fun fetchStructuredWorkerLogs(workerUrl: String): ApiResult<List<WorkerLogEntry>> {
        return when (val res = cloudflareApi.fetchWorkerLogs(workerUrl)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val list = runCatching {
                    val root = JSONObject(res.data)
                    val arr = root.optJSONArray("logs") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                WorkerLogEntry(
                                    at = obj.optString("at"),
                                    level = obj.optString("level", "info"),
                                    source = obj.optString("source", "worker"),
                                    detail = obj.optString("detail")
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun sendBotMessage(
        bot: DeployedBotEntity,
        platform: BotPlatform,
        chatId: String,
        text: String
    ): ApiResult<String> {
        val cleanChat = chatId.trim()
        if (cleanChat.isBlank()) return ApiResult.Error("شناسه چت مقصد وارد نشده است.")
        if (text.isBlank()) return ApiResult.Error("متن پیام خالی است.")
        return when (platform) {
            BotPlatform.RUBIKA -> {
                if (bot.rubikaToken.isBlank()) ApiResult.Error("توکن روبیکا ثبت نشده است.")
                else rubikaApi.sendTestMessage(bot.rubikaToken, cleanChat, text)
            }
            BotPlatform.TELEGRAM -> {
                if (bot.telegramToken.isBlank()) ApiResult.Error("توکن تلگرام ثبت نشده است.")
                else sendTelegramMessageWithFallback(bot.workerUrl, bot.telegramToken, cleanChat, text)
            }
            BotPlatform.DUAL -> {
                if (bot.rubikaToken.isNotBlank() && !cleanChat.all { it.isDigit() || it == '-' }) {
                    rubikaApi.sendTestMessage(bot.rubikaToken, cleanChat, text)
                } else if (bot.telegramToken.isNotBlank()) {
                    sendTelegramMessageWithFallback(bot.workerUrl, bot.telegramToken, cleanChat, text)
                } else {
                    rubikaApi.sendTestMessage(bot.rubikaToken, cleanChat, text)
                }
            }
        }
    }

    suspend fun broadcastToTargets(
        bot: DeployedBotEntity,
        targets: List<BotBroadcastUser>,
        messageText: String
    ): ApiResult<Pair<Int, Int>> {
        if (targets.isEmpty()) return ApiResult.Error("هیچ کاربری برای ارسال همگانی ثبت نشده است.")
        if (messageText.isBlank()) return ApiResult.Error("متن پیام همگانی خالی است.")
        var sent = 0
        var failed = 0
        for (target in targets.distinctBy { "${it.platform}_${it.chatId}" }) {
            val platform = when (target.platform.lowercase()) {
                "rubika" -> BotPlatform.RUBIKA
                "telegram" -> BotPlatform.TELEGRAM
                else -> bot.platform
            }
            when (sendBotMessage(bot, platform, target.chatId, messageText)) {
                is ApiResult.Success -> sent++
                is ApiResult.Error -> failed++
            }
        }
        return ApiResult.Success(sent to failed)
    }

    suspend fun ensureKvNamespaceForBot(bot: DeployedBotEntity): ApiResult<String> {
        if (bot.kvNamespaceId.isNotBlank()) return ApiResult.Success(bot.kvNamespaceId)
        val creds = credentialsFlow.first()
        if (creds.apiToken.isBlank() || creds.accountId.isBlank()) {
            return ApiResult.Error("کلادفلر متصل نیست.")
        }
        val title = "margo_kv_${bot.workerName}"
        return when (val res = cloudflareApi.createOrReuseKvNamespace(creds.apiToken, creds.accountId, title)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                botDao.upsert(bot.copy(kvNamespaceId = res.data.id))
                ApiResult.Success(res.data.id)
            }
        }
    }

    suspend fun loadStoreProducts(namespaceId: String): ApiResult<List<BotStoreProduct>> {
        return when (val res = readKvValue(namespaceId, "store_products")) {
            is ApiResult.Error -> {
                if (res.code == 404) ApiResult.Success(emptyList()) else res
            }
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                BotStoreProduct(
                                    id = o.optString("id"),
                                    name = o.optString("name"),
                                    price = o.optString("price"),
                                    desc = o.optString("desc")
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun saveStoreProducts(namespaceId: String, products: List<BotStoreProduct>): ApiResult<Unit> {
        val arr = JSONArray()
        products.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("price", p.price)
                    .put("desc", p.desc)
            )
        }
        return writeKvValue(namespaceId, "store_products", arr.toString())
    }

    suspend fun loadStoreOrders(namespaceId: String): ApiResult<List<BotStoreOrder>> {
        return when (val res = readKvValue(namespaceId, "store_orders")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val itemsArr = o.optJSONArray("items") ?: JSONArray()
                            val summary = buildList {
                                for (j in 0 until itemsArr.length()) {
                                    add(itemsArr.optJSONObject(j)?.optString("name").orEmpty())
                                }
                            }.filter { it.isNotBlank() }.joinToString("، ")
                            add(
                                BotStoreOrder(
                                    id = o.optString("id"),
                                    userId = o.optString("userId"),
                                    chatId = o.optString("chatId"),
                                    platform = o.optString("platform"),
                                    total = o.opt("total")?.toString().orEmpty(),
                                    status = o.optString("status", "در انتظار بررسی"),
                                    createdAt = o.optString("createdAt"),
                                    itemsSummary = summary,
                                    receiptText = o.optString("receiptText"),
                                    receiptFileId = o.optString("receiptFileId"),
                                    receiptPlatform = o.optString("receiptPlatform", o.optString("platform"))
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun updateStoreOrderStatus(
        bot: DeployedBotEntity,
        orderId: String,
        newStatus: String
    ): ApiResult<String> {
        if (bot.kvNamespaceId.isBlank()) return ApiResult.Error("دیتابیس KV متصل نیست.")
        val rawRes = readKvValue(bot.kvNamespaceId, "store_orders")
        if (rawRes is ApiResult.Error) return rawRes
        val rawStr = (rawRes as ApiResult.Success).data.value
        var targetChat = ""
        var targetPlatform = ""
        val arr = JSONArray(rawStr)
        var found = false
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == orderId) {
                o.put("status", newStatus)
                targetChat = o.optString("chatId")
                targetPlatform = o.optString("platform")
                found = true
                break
            }
        }
        if (!found) return ApiResult.Error("سفارش $orderId یافت نشد.")
        val saveRes = writeKvValue(bot.kvNamespaceId, "store_orders", arr.toString())
        if (saveRes is ApiResult.Error) return saveRes

        var notified = false
        if (targetChat.isNotBlank()) {
            val plat = if (targetPlatform.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM
            notified = sendBotMessage(
                bot,
                plat,
                targetChat,
                "🔔 وضعیت سفارش $orderId بروزرسانی شد: $newStatus"
            ) is ApiResult.Success
        }
        return ApiResult.Success(
            if (notified) "وضعیت سفارش تغییر کرد و پیام به مشتری ارسال شد."
            else "وضعیت سفارش در دیتابیس بروزرسانی شد."
        )
    }

    suspend fun loadSupportTickets(namespaceId: String): ApiResult<List<BotSupportTicket>> {
        return when (val res = readKvValue(namespaceId, "tickets_list")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                BotSupportTicket(
                                    id = o.optString("id"),
                                    userId = o.optString("userId"),
                                    chatId = o.optString("chatId"),
                                    platform = o.optString("platform"),
                                    message = o.optString("message"),
                                    status = o.optString("status", "باز"),
                                    createdAt = o.optString("createdAt")
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun replySupportTicket(
        bot: DeployedBotEntity,
        ticketId: String,
        replyText: String
    ): ApiResult<String> {
        if (bot.kvNamespaceId.isBlank()) return ApiResult.Error("دیتابیس KV متصل نیست.")
        if (replyText.isBlank()) return ApiResult.Error("متن پاسخ تیکت خالی است.")
        val rawRes = readKvValue(bot.kvNamespaceId, "tickets_list")
        if (rawRes is ApiResult.Error) return rawRes
        val arr = JSONArray((rawRes as ApiResult.Success).data.value)
        var targetChat = ""
        var targetPlatform = ""
        var found = false
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == ticketId) {
                o.put("status", "پاسخ داده شد")
                targetChat = o.optString("chatId")
                targetPlatform = o.optString("platform")
                found = true
                break
            }
        }
        if (!found) return ApiResult.Error("تیکت #$ticketId یافت نشد.")
        if (targetChat.isNotBlank()) {
            val plat = if (targetPlatform.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM
            val sendRes = sendBotMessage(
                bot,
                plat,
                targetChat,
                "📩 پاسخ پشتیبانی برای تیکت #$ticketId:\n\n$replyText"
            )
            if (sendRes is ApiResult.Error) return sendRes
        }
        val saveRes = writeKvValue(bot.kvNamespaceId, "tickets_list", arr.toString())
        if (saveRes is ApiResult.Error) return saveRes
        return ApiResult.Success("پاسخ تیکت #$ticketId با موفقیت برای کاربر ارسال و ثبت شد.")
    }

    suspend fun loadAutoRules(namespaceId: String): ApiResult<Map<String, String>> {
        return when (val res = readKvValue(namespaceId, "auto_rules")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyMap()) else res
            is ApiResult.Success -> {
                val map = linkedMapOf<String, String>()
                runCatching {
                    val obj = JSONObject(res.data.value)
                    obj.keys().forEach { k -> map[k] = obj.optString(k) }
                }
                ApiResult.Success(map)
            }
        }
    }

    suspend fun saveAutoRules(namespaceId: String, rules: Map<String, String>): ApiResult<Unit> {
        val obj = JSONObject()
        rules.forEach { (k, v) -> obj.put(k, v) }
        return writeKvValue(namespaceId, "auto_rules", obj.toString())
    }

    suspend fun loadBroadcastUsers(namespaceId: String): ApiResult<List<BotBroadcastUser>> {
        return when (val res = readKvValue(namespaceId, "bc_users")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val cid = o.optString("chatId")
                            if (cid.isNotBlank()) {
                                add(BotBroadcastUser(cid, o.optString("platform")))
                            }
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun loadAiPlans(namespaceId: String): ApiResult<List<BotAiPlan>> {
        return when (val res = readKvValue(namespaceId, "ai_plans")) {
            is ApiResult.Error -> {
                if (res.code == 404) {
                    ApiResult.Success(
                        listOf(
                            BotAiPlan("vip_50", "بسته ۵۰ پیام هوشمند", "49000", 50, 30, false),
                            BotAiPlan("vip_200", "بسته ۲۰۰ پیام حرفه‌ای", "129000", 200, 30, false),
                            BotAiPlan("vip_unlim", "اشتراک VIP نامحدود ماهانه", "249000", 99999, 30, true)
                        )
                    )
                } else res
            }
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                BotAiPlan(
                                    id = o.optString("id"),
                                    name = o.optString("name"),
                                    price = o.opt("price")?.toString().orEmpty(),
                                    credits = o.optInt("credits", 50),
                                    days = o.optInt("days", 30),
                                    unlimited = o.optBoolean("unlimited", false)
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun saveAiPlans(namespaceId: String, plans: List<BotAiPlan>): ApiResult<Unit> {
        val arr = JSONArray()
        plans.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("price", p.price)
                    .put("credits", p.credits)
                    .put("days", p.days)
                    .put("unlimited", p.unlimited)
            )
        }
        return writeKvValue(namespaceId, "ai_plans", arr.toString())
    }

    suspend fun loadAiOrders(namespaceId: String): ApiResult<List<BotAiOrder>> {
        return when (val res = readKvValue(namespaceId, "ai_orders")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                BotAiOrder(
                                    id = o.optString("id"),
                                    userId = o.optString("userId"),
                                    chatId = o.optString("chatId"),
                                    platform = o.optString("platform"),
                                    planId = o.optString("planId"),
                                    planName = o.optString("planName"),
                                    price = o.opt("price")?.toString().orEmpty(),
                                    credits = o.optInt("credits", 50),
                                    days = o.optInt("days", 30),
                                    unlimited = o.optBoolean("unlimited", false),
                                    receiptText = o.optString("receiptText"),
                                    receiptFileId = o.optString("receiptFileId"),
                                    receiptPlatform = o.optString("receiptPlatform", o.optString("platform")),
                                    status = o.optString("status", "در انتظار تایید"),
                                    createdAt = o.optString("createdAt")
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun loadAiUsers(namespaceId: String): ApiResult<List<BotAiUserSummary>> {
        return when (val res = readKvValue(namespaceId, "ai_users_list")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                BotAiUserSummary(
                                    userId = o.optString("userId"),
                                    chatId = o.optString("chatId"),
                                    platform = o.optString("platform"),
                                    credits = o.optInt("credits", 0),
                                    isVip = o.optBoolean("isVip", false),
                                    vipUntil = o.optLong("vipUntil", 0L),
                                    unlimited = o.optBoolean("unlimited", false),
                                    usedCount = o.optInt("usedCount", 0)
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun approveOrRejectAiOrder(
        bot: DeployedBotEntity,
        orderId: String,
        approve: Boolean
    ): ApiResult<String> {
        val nsRes = ensureKvNamespaceForBot(bot)
        if (nsRes is ApiResult.Error) return nsRes
        val nsId = (nsRes as ApiResult.Success).data
        val rawRes = readKvValue(nsId, "ai_orders")
        if (rawRes is ApiResult.Error) return rawRes
        val arr = JSONArray((rawRes as ApiResult.Success).data.value)
        var targetObj: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == orderId) {
                targetObj = o
                break
            }
        }
        val ord = targetObj ?: return ApiResult.Error("سفارش اشتراک $orderId یافت نشد.")
        val userId = ord.optString("userId")
        val chatId = ord.optString("chatId")
        val platformStr = ord.optString("platform")
        val planName = ord.optString("planName")

        if (approve) {
            val addCredits = ord.optInt("credits", 50)
            val days = ord.optInt("days", 30)
            val unlimited = ord.optBoolean("unlimited", false)
            grantManualAiCredits(bot, userId, chatId, platformStr, addCredits, days, unlimited)
            ord.put("status", "تایید شد")
        } else {
            ord.put("status", "رد شد")
        }
        val saveOrd = writeKvValue(nsId, "ai_orders", arr.toString())
        if (saveOrd is ApiResult.Error) return saveOrd

        if (chatId.isNotBlank()) {
            val plat = if (platformStr.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM
            val msg = if (approve) {
                "🎉 پرداخت شما تایید شد و اشتراک «$planName» روی حساب هوش مصنوعی شما فعال گردید!"
            } else {
                "❌ رسید ارسالی برای سفارش $orderId تایید نشد. در صورت نیاز دوباره ارسال کنید."
            }
            sendBotMessage(bot, plat, chatId, msg)
        }
        return ApiResult.Success(
            if (approve) "اشتراک $orderId تایید و اعتبار کاربر شارژ شد." else "سفارش $orderId رد شد و به کاربر اطلاع داده شد."
        )
    }

    suspend fun grantManualAiCredits(
        bot: DeployedBotEntity,
        userId: String,
        chatId: String = userId,
        platformStr: String = bot.platformName.lowercase(),
        addCredits: Int,
        vipDays: Int,
        unlimited: Boolean
    ): ApiResult<String> {
        val nsRes = ensureKvNamespaceForBot(bot)
        if (nsRes is ApiResult.Error) return nsRes
        val nsId = (nsRes as ApiResult.Success).data
        val userKey = "ai_user_$userId"
        val curObj = when (val r = readKvValue(nsId, userKey)) {
            is ApiResult.Success -> runCatching { JSONObject(r.data.value) }.getOrNull() ?: JSONObject()
            is ApiResult.Error -> JSONObject()
        }
        val now = System.currentTimeMillis()
        val nextCredits = (curObj.optInt("credits", 0) + addCredits).coerceAtLeast(0)
        val baseUntil = maxOf(now, curObj.optLong("vipUntil", 0L))
        val nextUntil = if (vipDays > 0) baseUntil + vipDays * 86400000L else curObj.optLong("vipUntil", 0L)
        val nextObj = JSONObject()
            .put("userId", userId)
            .put("chatId", curObj.optString("chatId", chatId).ifBlank { chatId })
            .put("platform", curObj.optString("platform", platformStr).ifBlank { platformStr })
            .put("credits", nextCredits)
            .put("isVip", curObj.optBoolean("isVip", false) || vipDays > 0 || unlimited)
            .put("vipUntil", nextUntil)
            .put("unlimited", curObj.optBoolean("unlimited", false) || unlimited)
            .put("usedCount", curObj.optInt("usedCount", 0))
            .put("updatedAt", java.time.Instant.now().toString())
        val saveUser = writeKvValue(nsId, userKey, nextObj.toString())
        if (saveUser is ApiResult.Error) return saveUser

        val listArr = when (val dr = readKvValue(nsId, "ai_users_list")) {
            is ApiResult.Success -> runCatching { JSONArray(dr.data.value) }.getOrNull() ?: JSONArray()
            is ApiResult.Error -> JSONArray()
        }
        val nextList = JSONArray().apply {
            put(nextObj)
            for (i in 0 until listArr.length()) {
                val item = listArr.optJSONObject(i) ?: continue
                if (item.optString("userId") != userId) put(item)
            }
        }
        writeKvValue(nsId, "ai_users_list", nextList.toString())
        return ApiResult.Success("اعتبار کاربر $userId به $nextCredits پیام بروزرسانی شد.")
    }

    // ================= Coin Economy (anon chat) =================

    /** Authoritative coin balance derived from the ledger with UNIQUE txId dedupe (mirrors the Worker runtime). */
    private fun coinLedgerBalance(arr: JSONArray, userId: String): Int {
        val seen = mutableSetOf<String>()
        var bal = 0L
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            if (t.optString("status", "applied") == "reversed") continue
            val txId = t.optString("txId")
            if (txId.isBlank() || !seen.add(txId)) continue
            if (t.optString("userId") != userId) continue
            bal += t.optLong("coins", 0L)
        }
        return bal.coerceAtLeast(0L).toInt()
    }

    suspend fun loadCoinPackages(namespaceId: String): ApiResult<List<BotCoinPackage>> {
        return when (val res = readKvValue(namespaceId, "coin_packages")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val p = arr.optJSONObject(i) ?: continue
                            add(
                                BotCoinPackage(
                                    id = p.optString("id"),
                                    name = p.optString("name"),
                                    coins = p.optInt("coins", 0),
                                    price = p.optLong("price", 0L),
                                    discount = p.optInt("discount", 0),
                                    desc = p.optString("desc"),
                                    active = p.optBoolean("active", true),
                                    sort = p.optInt("sort", 1)
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun saveCoinPackages(namespaceId: String, packages: List<BotCoinPackage>): ApiResult<Unit> {
        val arr = JSONArray()
        packages.forEachIndexed { index, p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("coins", p.coins)
                    .put("price", p.price)
                    .put("discount", p.discount)
                    .put("desc", p.desc)
                    .put("active", p.active)
                    .put("sort", if (p.sort > 0) p.sort else index + 1)
            )
        }
        return writeKvValue(namespaceId, "coin_packages", arr.toString())
    }

    suspend fun loadCoinOrders(namespaceId: String): ApiResult<List<BotCoinOrder>> {
        return when (val res = readKvValue(namespaceId, "coin_orders")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val receipts = buildList {
                                val rArr = o.optJSONArray("receipts")
                                if (rArr != null) {
                                    for (j in 0 until rArr.length()) {
                                        val r = rArr.optJSONObject(j) ?: continue
                                        add(
                                            BotCoinReceipt(
                                                n = r.optInt("n", j + 1),
                                                fileId = r.optString("fileId"),
                                                fileType = r.optString("fileType", "photo"),
                                                text = r.optString("text"),
                                                userId = r.optString("userId"),
                                                platform = r.optString("platform", o.optString("platform")),
                                                at = r.optString("at")
                                            )
                                        )
                                    }
                                }
                            }
                            val history = buildList {
                                val hArr = o.optJSONArray("statusHistory")
                                if (hArr != null) {
                                    for (j in 0 until hArr.length()) {
                                        val h = hArr.optJSONObject(j) ?: continue
                                        add(
                                            h.optString("at") + " — " + h.optString("status") +
                                                (if (h.optString("note").isNotBlank()) " (" + h.optString("note") + ")" else "")
                                        )
                                    }
                                }
                            }
                            add(
                                BotCoinOrder(
                                    id = o.optString("id"),
                                    userId = o.optString("userId"),
                                    chatId = o.optString("chatId"),
                                    platform = o.optString("platform"),
                                    packageId = o.optString("packageId"),
                                    pkgName = o.optString("pkgName"),
                                    coins = o.optInt("coins", 0),
                                    price = o.optLong("price", 0L),
                                    discountPercent = o.optInt("discountPercent", 0),
                                    payAmount = o.optLong("payAmount", 0L),
                                    status = o.optString("status", "PENDING"),
                                    createdAt = o.optString("createdAt"),
                                    charged = o.optBoolean("charged", false),
                                    txId = o.optString("txId"),
                                    adminBy = o.optString("adminBy"),
                                    rejectReason = o.optString("rejectReason"),
                                    receipts = receipts,
                                    statusHistory = history
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    /** Approve (charge wallet once via ledger UNIQUE txId) or reject (with reason) a coin purchase order from the admin panel. */
    suspend fun approveOrRejectCoinOrder(
        bot: DeployedBotEntity,
        orderId: String,
        approve: Boolean,
        rejectReason: String = ""
    ): ApiResult<String> {
        val nsRes = ensureKvNamespaceForBot(bot)
        if (nsRes is ApiResult.Error) return nsRes
        val nsId = (nsRes as ApiResult.Success).data
        val rawRes = readKvValue(nsId, "coin_orders")
        if (rawRes is ApiResult.Error) return rawRes
        val arr = JSONArray((rawRes as ApiResult.Success).data.value)
        var targetIdx = -1
        var targetObj: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == orderId) {
                targetIdx = i
                targetObj = o
                break
            }
        }
        val ord = targetObj ?: return ApiResult.Error("سفارش سکه $orderId یافت نشد.")
        val userId = ord.optString("userId")
        val chatId = ord.optString("chatId", userId)
        val platformStr = ord.optString("platform")
        val pkgName = ord.optString("pkgName")
        val coins = ord.optInt("coins", 0)
        val payAmount = ord.optLong("payAmount", 0L)
        val history = ord.optJSONArray("statusHistory") ?: JSONArray()
        val now = java.time.Instant.now().toString()

        if (!approve) {
            if (ord.optBoolean("charged", false)) {
                return ApiResult.Error("سفارش $orderId قبلاً شارژ و تکمیل شده است و قابل رد کردن نیست.")
            }
            ord.put("status", "REJECTED")
            ord.put("rejectReason", rejectReason.ifBlank { "رسید ارسالی تایید نشد" })
            history.put(
                JSONObject()
                    .put("at", now)
                    .put("status", "REJECTED")
                    .put("by", "panel")
                    .put("note", ord.optString("rejectReason"))
            )
            ord.put("statusHistory", history)
            val saveRes = writeKvValue(nsId, "coin_orders", arr.toString())
            if (saveRes is ApiResult.Error) return saveRes
            if (chatId.isNotBlank()) {
                sendBotMessage(
                    bot,
                    if (platformStr.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM,
                    chatId,
                    "❌ رسید پرداخت سفارش $orderId تایید نشد.\nدلیل: " + ord.optString("rejectReason") +
                        "\n\nدر صورت تمایل می‌توانید تصویر رسید جدید را برای همین سفارش ارسال کنید."
                )
            }
            return ApiResult.Success("سفارش $orderId رد شد و به کاربر اطلاع داده شد.")
        }

        // Approve path — one-time charge enforced via ledger UNIQUE txId
        if (ord.optBoolean("charged", false)) {
            return ApiResult.Error("سفارش $orderId قبلاً شارژ شده است (شارژ مجدد انجام نشد).")
        }
        val txRes = readKvValue(nsId, "coin_txs")
        if (txRes is ApiResult.Error) return txRes
        val txArr = JSONArray((txRes as ApiResult.Success).data.value)
        val txId = "TX-$orderId"
        for (i in 0 until txArr.length()) {
            val t = txArr.optJSONObject(i) ?: continue
            if (t.optString("txId") == txId) {
                return ApiResult.Error("تراکنش $txId قبلاً در دفتر ثبت شده است؛ شارژ مجدد انجام نشد.")
            }
        }
        val newBalance = coinLedgerBalance(txArr, userId) + coins
        txArr.put(
            JSONObject()
                .put("txId", txId)
                .put("type", "PURCHASE")
                .put("userId", userId)
                .put("coins", coins)
                .put("amount", payAmount)
                .put("orderId", orderId)
                .put("note", "خرید «$pkgName» از پنل مدیریت")
                .put("at", now)
                .put("by", "panel")
                .put("status", "applied")
        )
        val saveTx = writeKvValue(nsId, "coin_txs", txArr.toString())
        if (saveTx is ApiResult.Error) return saveTx
        writeKvValue(
            nsId,
            "coin_wallet_$userId",
            JSONObject()
                .put("balance", newBalance)
                .put("lastTxId", txId)
                .put("updatedAt", now)
                .toString()
        )
        ord.put("charged", true)
        ord.put("status", "COMPLETED")
        ord.put("txId", txId)
        ord.put("adminBy", "panel")
        ord.put("adminAt", now)
        history.put(
            JSONObject()
                .put("at", now)
                .put("status", "COMPLETED")
                .put("by", "panel")
                .put("note", "پرداخت تایید و کیف پول شارژ شد")
        )
        ord.put("statusHistory", history)
        val saveOrd = writeKvValue(nsId, "coin_orders", arr.toString())
        if (saveOrd is ApiResult.Error) return saveOrd

        if (chatId.isNotBlank()) {
            sendBotMessage(
                bot,
                if (platformStr.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM,
                chatId,
                "پرداخت شما با موفقیت تأیید شد.\n\nبسته خریداری‌شده: $pkgName" +
                    "\n\nسکه دریافتی: ${coins.toPersianDigits()} سکه" +
                    "\n\nموجودی فعلی: ${newBalance.toPersianDigits()} سکه" +
                    "\n\nسفارش شما با موفقیت تکمیل شد."
            )
        }
        return ApiResult.Success("سفارش $orderId تایید و $coins سکه به کیف پول کاربر اضافه شد (موجودی: $newBalance).")
    }

    /** Ask the user to send a new receipt for an open order (order stays the same, no new order). */
    suspend fun requestCoinReceiptRetry(bot: DeployedBotEntity, orderId: String): ApiResult<String> {
        val nsRes = ensureKvNamespaceForBot(bot)
        if (nsRes is ApiResult.Error) return nsRes
        val nsId = (nsRes as ApiResult.Success).data
        val rawRes = readKvValue(nsId, "coin_orders")
        if (rawRes is ApiResult.Error) return rawRes
        val arr = JSONArray((rawRes as ApiResult.Success).data.value)
        var targetObj: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == orderId) {
                targetObj = o
                break
            }
        }
        val ord = targetObj ?: return ApiResult.Error("سفارش سکه $orderId یافت نشد.")
        if (ord.optBoolean("charged", false)) {
            return ApiResult.Error("سفارش $orderId تکمیل شده و نیازی به رسید جدید ندارد.")
        }
        val now = java.time.Instant.now().toString()
        ord.put("status", "AWAITING_RECEIPT")
        val history = ord.optJSONArray("statusHistory") ?: JSONArray()
        history.put(
            JSONObject()
                .put("at", now)
                .put("status", "AWAITING_RECEIPT")
                .put("by", "panel")
                .put("note", "درخواست ارسال رسید جدید توسط مدیر")
        )
        ord.put("statusHistory", history)
        val saveRes = writeKvValue(nsId, "coin_orders", arr.toString())
        if (saveRes is ApiResult.Error) return saveRes
        val chatId = ord.optString("chatId", ord.optString("userId"))
        val platformStr = ord.optString("platform")
        if (chatId.isNotBlank()) {
            sendBotMessage(
                bot,
                if (platformStr.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM,
                chatId,
                "🧾 مدیریت از شما درخواست ارسال رسید جدید برای سفارش $orderId کرده است.\nلطفاً تصویر رسید پرداخت را در ربات ارسال کنید تا سفارش شما بررسی شود."
            )
        }
        return ApiResult.Success("برای سفارش $orderId درخواست رسید جدید ثبت و به کاربر اطلاع داده شد.")
    }

    /** Send a direct message to the buyer of a coin order from the admin panel (delivery status is logged on the order). */
    suspend fun sendCoinOrderUserMessage(bot: DeployedBotEntity, orderId: String, messageText: String): ApiResult<String> {
        if (messageText.isBlank()) return ApiResult.Error("متن پیام خالی است.")
        val nsRes = ensureKvNamespaceForBot(bot)
        if (nsRes is ApiResult.Error) return nsRes
        val nsId = (nsRes as ApiResult.Success).data
        val rawRes = readKvValue(nsId, "coin_orders")
        if (rawRes is ApiResult.Error) return rawRes
        val arr = JSONArray((rawRes as ApiResult.Success).data.value)
        var targetObj: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == orderId) {
                targetObj = o
                break
            }
        }
        val ord = targetObj ?: return ApiResult.Error("سفارش سکه $orderId یافت نشد.")
        val chatId = ord.optString("chatId", ord.optString("userId"))
        val platformStr = ord.optString("platform")
        if (chatId.isBlank()) return ApiResult.Error("شناسه چت کاربر روی سفارش ثبت نشده است.")
        val sendRes = sendBotMessage(
            bot,
            if (platformStr.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM,
            chatId,
            "📨 پیام مدیریت:\n\n$messageText"
        )
        val delivered = sendRes is ApiResult.Success
        val msgs = ord.optJSONArray("userMsgs") ?: JSONArray()
        msgs.put(
            JSONObject()
                .put("at", java.time.Instant.now().toString())
                .put("by", "panel")
                .put("text", messageText.take(200))
                .put("delivered", delivered)
        )
        ord.put("userMsgs", msgs)
        writeKvValue(nsId, "coin_orders", arr.toString())
        return if (delivered) {
            ApiResult.Success("پیام برای کاربر سفارش $orderId ارسال شد.")
        } else {
            ApiResult.Error("ارسال پیام ناموفق بود: " + (sendRes as ApiResult.Error).message)
        }
    }

    private fun Int.toPersianDigits(): String = toString().map { ch ->
        if (ch in '0'..'9') ('۰' + (ch - '0')) else ch
    }.joinToString("")

    suspend fun loadUploadedFiles(namespaceId: String): ApiResult<List<BotUploadedFile>> {
        return when (val res = readKvValue(namespaceId, "uploaded_files_list")) {
            is ApiResult.Error -> if (res.code == 404) ApiResult.Success(emptyList()) else res
            is ApiResult.Success -> {
                val list = runCatching {
                    val arr = JSONArray(res.data.value)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                BotUploadedFile(
                                    code = o.optString("code"),
                                    fileId = o.optString("fileId"),
                                    fileType = o.optString("fileType", "document"),
                                    name = o.optString("name"),
                                    platform = o.optString("platform"),
                                    downloads = o.optInt("downloads", 0),
                                    uploadedAt = o.optLong("uploadedAt", 0L)
                                )
                            )
                        }
                    }
                }.getOrDefault(emptyList())
                ApiResult.Success(list)
            }
        }
    }

    suspend fun deleteUploadedFile(namespaceId: String, code: String): ApiResult<Unit> {
        deleteKvKey(namespaceId, "file_$code")
        val cur = (loadUploadedFiles(namespaceId) as? ApiResult.Success)?.data ?: emptyList()
        val arr = JSONArray()
        cur.filterNot { it.code == code }.forEach { f ->
            arr.put(
                JSONObject()
                    .put("code", f.code)
                    .put("fileId", f.fileId)
                    .put("fileType", f.fileType)
                    .put("name", f.name)
                    .put("platform", f.platform)
                    .put("downloads", f.downloads)
                    .put("uploadedAt", f.uploadedAt)
            )
        }
        return writeKvValue(namespaceId, "uploaded_files_list", arr.toString())
    }

    suspend fun resolveMediaFileUrl(
        bot: DeployedBotEntity,
        platform: String,
        fileId: String
    ): ApiResult<String> {
        if (fileId.isBlank()) return ApiResult.Error("فایل ضمیمه‌ای برای این رسید ثبت نشده است.")
        if (platform.equals("rubika", true)) {
            return rubikaApi.getFileDownloadUrl(bot.rubikaToken, fileId)
        }
        val direct = telegramApi.getFileDownloadUrl(bot.telegramToken, fileId)
        if (direct is ApiResult.Success) return direct
        if (bot.workerUrl.isNotBlank() && bot.telegramToken.isNotBlank()) {
            val cleanTok = telegramApi.normalizeToken(bot.telegramToken)
            val proxied = cloudflareApi.callWorkerTelegramAdmin(
                bot.workerUrl,
                cleanTok,
                "getFile",
                JSONObject().put("file_id", fileId)
            )
            if (proxied is ApiResult.Success) {
                val path = proxied.data.optJSONObject("result")?.optString("file_path").orEmpty()
                if (path.isNotBlank()) {
                    return ApiResult.Success("https://api.telegram.org/file/bot$cleanTok/$path")
                }
            }
        }
        return direct
    }

    suspend fun testCustomRateApiUrl(url: String): ApiResult<String> {
        val clean = url.trim()
        if (!clean.startsWith("http")) return ApiResult.Error("آدرس API باید با http یا https شروع شود.")
        return cloudflareApi.pingWorkerHealth(clean)
    }

    suspend fun clearWorkerLogs(workerUrl: String): ApiResult<String> =
        cloudflareApi.pingWorkerHealth("${workerUrl.trim().trimEnd('/')}/logs?clear=1")

    suspend fun updateBotExtraConfigAndRedeploy(
        bot: DeployedBotEntity,
        updates: Map<String, String>
    ): DeployBotOutcome {
        val extraMap = linkedMapOf<String, String>()
        runCatching {
            val obj = JSONObject(bot.extraConfigJson)
            obj.keys().forEach { k -> extraMap[k] = obj.optString(k) }
        }
        updates.forEach { (k, v) -> extraMap[k] = v }
        return updateBotConfigAndRedeploy(
            bot = bot,
            displayName = bot.displayName,
            platform = bot.platform,
            telegramToken = bot.telegramToken,
            rubikaToken = bot.rubikaToken,
            adminChatId = bot.adminChatId,
            aiApiKey = bot.aiApiKey,
            extraConfig = extraMap,
            regenerateTemplateScript = bot.templateId != "custom_worker"
        )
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
