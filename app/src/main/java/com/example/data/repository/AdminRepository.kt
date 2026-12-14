package com.example.data.repository

import com.example.data.local.AdminAccountEntity
import com.example.data.local.AdminAuditEntity
import com.example.data.local.AdminDao
import com.example.data.local.AdminSessionEntity
import com.example.data.local.BackupSnapshotEntity
import com.example.data.local.BroadcastMessageEntity
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotDao
import com.example.data.local.DeployedBotEntity
import com.example.data.local.ExternalApiEntity
import com.example.data.local.ManagedUserEntity
import com.example.data.local.MetricSnapshotEntity
import com.example.data.local.PlatformConfigEntity
import com.example.data.local.SystemLogEntity
import com.example.data.local.SystemNotificationEntity
import com.example.data.local.SystemSettingsEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.security.CryptoManager
import com.example.data.security.LogSanitizer
import com.example.data.security.PasswordHasher
import com.example.data.security.SessionTokenGenerator
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.AdminDashboardStats
import com.example.domain.model.AdminMutationContext
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminSection
import com.example.domain.model.ApiResult
import com.example.domain.model.BotPlatform
import com.example.domain.model.DatabaseHealthReport
import com.example.domain.model.FinancialRecord
import com.example.domain.model.GeneratedReport
import com.example.domain.model.ReportType
import com.example.domain.model.TemplateDedicatedInsights
import com.example.domain.model.TimeRangeFilter
import com.example.domain.model.TimeSeriesPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class AdminRepository(
    private val adminDao: AdminDao,
    private val botDao: DeployedBotDao,
    private val credentialsStore: CredentialsStore,
    private val botRepository: BotRepository
) {
    private val guard = AdminGuard(adminDao)
    val templateWorkspace = TemplateWorkspaceRepository(adminDao, botRepository, guard)
    val apiRouter = AdminApiRouter(adminDao, botDao, guard)
    private val probeHttp = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val templateConfigsFlow: Flow<List<TemplateConfigEntity>> = adminDao.observeTemplateConfigs()
    val usersFlow: Flow<List<ManagedUserEntity>> = adminDao.observeUsers()
    val adminsFlow: Flow<List<AdminAccountEntity>> = adminDao.observeAdmins()
    val sessionsFlow: Flow<List<AdminSessionEntity>> = adminDao.observeActiveSessions()
    val messagesFlow: Flow<List<BroadcastMessageEntity>> = adminDao.observeMessages()
    val logsFlow: Flow<List<SystemLogEntity>> = adminDao.observeLogs()
    val notificationsFlow: Flow<List<SystemNotificationEntity>> = adminDao.observeNotifications()
    val auditsFlow: Flow<List<AdminAuditEntity>> = adminDao.observeAudits()
    val settingsFlow: Flow<SystemSettingsEntity?> = adminDao.observeSettings()
    val platformConfigsFlow: Flow<List<PlatformConfigEntity>> = adminDao.observePlatformConfigs()
    val externalApisFlow: Flow<List<ExternalApiEntity>> = adminDao.observeExternalApis()
    val backupsFlow: Flow<List<BackupSnapshotEntity>> = adminDao.observeBackups()
    val snapshotsFlow: Flow<List<MetricSnapshotEntity>> = adminDao.observeSnapshots()

    suspend fun ensureBootstrapped() {
        val defaultTemplates = BotTemplateCatalog.allTemplates.map { tpl ->
            TemplateConfigEntity(
                templateId = tpl.id,
                customTitle = tpl.titleFa,
                customDescription = tpl.descriptionFa,
                categoryName = tpl.category.name,
                iconKey = tpl.id,
                isEnabled = true,
                isArchived = false,
                usageLimit = 0,
                version = "1.0.0",
                customDefaultsJson = JSONObject().apply {
                    tpl.configFields.forEach { put(it.key, it.defaultValue) }
                }.toString()
            )
        }
        adminDao.insertTemplateConfigsIfMissing(defaultTemplates)

        if (adminDao.getSettings() == null) {
            adminDao.upsertSettings(SystemSettingsEntity())
        }
        if (adminDao.getPlatformConfig("TELEGRAM") == null) {
            adminDao.upsertPlatformConfig(
                PlatformConfigEntity(
                    platformName = "TELEGRAM",
                    apiBaseUrl = "https://api.telegram.org",
                    pollingIntervalSec = 3,
                    autoWebhookRepair = true,
                    notes = "اتصال رسمی Telegram Bot API و پروکسی کلادفلر"
                )
            )
        }
        if (adminDao.getPlatformConfig("RUBIKA") == null) {
            adminDao.upsertPlatformConfig(
                PlatformConfigEntity(
                    platformName = "RUBIKA",
                    apiBaseUrl = "https://botapi.rubika.ir/v3",
                    pollingIntervalSec = 2,
                    autoWebhookRepair = true,
                    notes = "اتصال رسمی Rubika Bot API v3 و پل زنده خودکار"
                )
            )
        }
        if (adminDao.getAllExternalApis().isEmpty()) {
            listOf(
                ExternalApiEntity("api_cf_ai", "Cloudflare Workers AI", "CloudflareAI", "https://api.cloudflare.com/client/v4", "", true, 120),
                ExternalApiEntity("api_gemini", "Google Gemini API", "Gemini", "https://generativelanguage.googleapis.com/v1beta/models", "", true, 60),
                ExternalApiEntity("api_openai", "OpenAI Chat Completions", "OpenAI", "https://api.openai.com/v1/chat/completions", "", true, 60),
                ExternalApiEntity("api_coinbase", "Coinbase Spot Rates", "Coinbase", "https://api.coinbase.com/v2/prices/BTC-USD/spot", "", true, 180),
                ExternalApiEntity("api_fx", "ExchangeRate FX API", "FX", "https://open.er-api.com/v6/latest/USD", "", true, 120),
                ExternalApiEntity("api_mail", "GuerrillaMail Temp Inbox", "Mail", "https://api.guerrillamail.com/ajax.php?f=get_email_address", "", true, 60),
                ExternalApiEntity("api_music", "Deezer Music Search", "Music", "https://api.deezer.com/search?q=pop&limit=1", "", true, 100)
            ).forEach { adminDao.upsertExternalApi(it) }
        }
    }

    // =====================================================================
    // 1. AUTHENTICATION, RBAC & SESSION SECURITY
    // =====================================================================

    suspend fun hasAnyAdmin(): Boolean = adminDao.countAdmins() > 0

    suspend fun setupInitialSuperAdmin(
        username: String,
        displayName: String,
        password: String
    ): ApiResult<AuthenticatedAdmin> {
        if (adminDao.countAdmins() > 0) {
            return ApiResult.Error("مدیر کل قبلاً تعریف شده است. لطفاً با نام کاربری و رمز وارد شوید.", 409)
        }
        val cleanUser = LogSanitizer.sanitizeUserInput(username, 40).lowercase()
        val cleanName = LogSanitizer.sanitizeUserInput(displayName, 60).ifBlank { "مدیر کل سیستم" }
        if (cleanUser.length < 3) return ApiResult.Error("نام کاربری باید حداقل ۳ کاراکتر باشد.")
        if (password.length < 6) return ApiResult.Error("رمز عبور باید حداقل ۶ کاراکتر باشد.")

        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword(password, salt)
        val admin = AdminAccountEntity(
            id = "adm_${UUID.randomUUID().toString().take(8)}",
            username = cleanUser,
            displayName = cleanName,
            roleName = AdminRole.SUPER_ADMIN.name,
            permissionsCsv = AdminSection.entries.joinToString(",") { it.name },
            passwordHash = hash,
            passwordSalt = salt,
            isActive = true,
            lastLoginAt = System.currentTimeMillis()
        )
        adminDao.upsertAdmin(admin)
        val session = createSessionFor(admin.id)
        recordLog("SECURITY", "INFO", "", "", admin.id, "auth_setup", "ایجاد حساب مدیر کل اولیه (${admin.username})")
        recordAudit(admin, "CREATE_SUPER_ADMIN", admin.username, "راه‌اندازی اولیه امنیت پنل")
        return ApiResult.Success(AuthenticatedAdmin(admin, session))
    }

    suspend fun login(username: String, password: String): ApiResult<AuthenticatedAdmin> {
        val cleanUser = LogSanitizer.sanitizeUserInput(username, 40).lowercase()
        val admin = adminDao.getAdminByUsername(cleanUser)
            ?: return ApiResult.Error("نام کاربری یا رمز عبور اشتباه است.", 401)

        val now = System.currentTimeMillis()
        if (admin.lockedUntil > now) {
            val sec = ((admin.lockedUntil - now) / 1000L).coerceAtLeast(1)
            return ApiResult.Error("تعداد تلاش‌های ناموفق زیاد است. لطفاً $sec ثانیه دیگر تلاش کنید.", 429)
        }
        if (!admin.isActive) {
            return ApiResult.Error("حساب کاربری این مدیر غیرفعال است.", 403)
        }

        val ok = PasswordHasher.verifyPassword(password, admin.passwordSalt, admin.passwordHash)
        if (!ok) {
            val nextFails = admin.failedAttempts + 1
            val lockUntil = if (nextFails >= 5) now + 5 * 60_000L else 0L
            adminDao.upsertAdmin(admin.copy(failedAttempts = nextFails, lockedUntil = lockUntil))
            recordLog(
                "SECURITY",
                if (nextFails >= 5) "CRITICAL" else "WARN",
                "",
                "",
                cleanUser,
                "auth_login_failed",
                "تلاش ناموفق ورود برای $cleanUser (شماره $nextFails)"
            )
            if (nextFails >= 5) {
                addNotification("SECURITY", "قفل موقت ورود مدیر", "حساب $cleanUser پس از ۵ خطای پیاپی به مدت ۵ دقیقه قفل شد.", "CRITICAL")
            }
            return ApiResult.Error("نام کاربری یا رمز عبور اشتباه است.", 401)
        }

        val updatedAdmin = admin.copy(failedAttempts = 0, lockedUntil = 0L, lastLoginAt = now)
        adminDao.upsertAdmin(updatedAdmin)
        val session = createSessionFor(updatedAdmin.id)
        recordLog("ADMIN", "INFO", "", "", updatedAdmin.id, "auth_login", "ورود موفق مدیر ${updatedAdmin.username}")
        recordAudit(updatedAdmin, "LOGIN", updatedAdmin.username, "ورود امن به پنل مدیریت")
        return ApiResult.Success(AuthenticatedAdmin(updatedAdmin, session))
    }

    suspend fun restoreValidSession(token: String): ApiResult<AuthenticatedAdmin> {
        val session = adminDao.getSession(token) ?: return ApiResult.Error("نشست یافت نشد")
        if (session.isRevoked || System.currentTimeMillis() > session.expiresAt) {
            return ApiResult.Error("نشست منقضی شده است")
        }
        val admin = adminDao.getAdminById(session.adminId) ?: return ApiResult.Error("مدیر یافت نشد")
        if (!admin.isActive) return ApiResult.Error("مدیر غیرفعال است")
        return ApiResult.Success(AuthenticatedAdmin(admin, session))
    }

    suspend fun logout(token: String) {
        if (token.isNotBlank()) adminDao.revokeSession(token)
    }

    suspend fun logoutAllSessions(ctx: AdminMutationContext): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.SECURITY, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        adminDao.revokeAllSessions()
        recordAudit(auth.admin, "REVOKE_ALL_SESSIONS", "sessions", "خروج از تمام نشست‌های فعال")
        return ApiResult.Success(Unit)
    }

    suspend fun changeOwnPassword(
        ctx: AdminMutationContext,
        currentPassword: String,
        newPassword: String
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.SECURITY, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        if (!PasswordHasher.verifyPassword(currentPassword, auth.admin.passwordSalt, auth.admin.passwordHash)) {
            return ApiResult.Error("رمز عبور فعلی اشتباه است.", 403)
        }
        if (newPassword.length < 6) {
            return ApiResult.Error("رمز عبور جدید باید حداقل ۶ کاراکتر باشد.")
        }
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        adminDao.upsertAdmin(auth.admin.copy(passwordHash = hash, passwordSalt = salt))
        recordLog("SECURITY", "INFO", "", "", auth.admin.id, "password_changed", "تغییر رمز عبور توسط ${auth.admin.username}")
        recordAudit(auth.admin, "CHANGE_PASSWORD", auth.admin.username, "تغییر رمز عبور حساب")
        return ApiResult.Success(Unit)
    }

    suspend fun verifyReauth(ctx: AdminMutationContext, password: String): ApiResult<Boolean> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.SECURITY, false)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val ok = PasswordHasher.verifyPassword(password, auth.admin.passwordSalt, auth.admin.passwordHash)
        return if (ok) ApiResult.Success(true) else ApiResult.Error("تأیید رمز عبور ناموفق بود.", 403)
    }

    private suspend fun createSessionFor(adminId: String): AdminSessionEntity {
        val now = System.currentTimeMillis()
        val session = AdminSessionEntity(
            token = SessionTokenGenerator.generateHexToken(24),
            adminId = adminId,
            csrfToken = SessionTokenGenerator.generateHexToken(16),
            createdAt = now,
            expiresAt = now + 12 * 60 * 60 * 1000L, // 12 hours
            isRevoked = false
        )
        adminDao.upsertSession(session)
        return session
    }

    // =====================================================================
    // 2. LIVE TELEMETRY, WORKERS, KV & CHARTS
    // =====================================================================

    suspend fun syncLiveTelemetry(bots: List<DeployedBotEntity>): ApiResult<AdminDashboardStats> {
        ensureBootstrapped()
        val creds = credentialsStore.credentialsFlow.first()
        var cfOk = false
        var cfMsg = "متصل نیست"
        var kvNamespacesCount = 0

        if (creds.isVerified && creds.apiToken.isNotBlank() && creds.accountId.isNotBlank()) {
            when (val workersRes = botRepository.cloudflareApi.listWorkers(creds.apiToken, creds.accountId)) {
                is ApiResult.Success -> {
                    cfOk = true
                    cfMsg = "متصل (${workersRes.data.size} ورکر)"
                }
                is ApiResult.Error -> {
                    cfMsg = "خطا: ${workersRes.message.take(40)}"
                    recordLog("API", "ERROR", "", "", "", "cf_sync", "خطای اتصال Cloudflare: ${workersRes.message}")
                }
            }
            when (val kvRes = botRepository.cloudflareApi.listKvNamespaces(creds.apiToken, creds.accountId)) {
                is ApiResult.Success -> kvNamespacesCount = kvRes.data.size
                is ApiResult.Error -> Unit
            }
        }

        var todayRequests = 0
        var totalMessages = 0
        var todayErrors = 0
        var tgOkCount = 0
        var rbOkCount = 0

        val now = System.currentTimeMillis()
        val todayKey = dateKeyOf(now)
        val discoveredUserIds = mutableSetOf<String>()

        for (bot in bots.take(15)) {
            // Ping live Worker health + logs if active
            if (bot.workerUrl.isNotBlank() && bot.isActive) {
                val pingRes = botRepository.cloudflareApi.pingWorkerHealth(bot.workerUrl)
                if (pingRes is ApiResult.Success) {
                    todayRequests += 1
                } else if (pingRes is ApiResult.Error) {
                    todayErrors += 1
                    recordLog("BOT", "WARN", bot.id, bot.displayName, "", "worker_ping", "عدم پاسخ ورکر ${bot.workerName}: ${pingRes.message}")
                }

                when (val logRes = botRepository.fetchStructuredWorkerLogs(bot.workerUrl)) {
                    is ApiResult.Success -> {
                        val entries = logRes.data
                        todayRequests += entries.size
                        for (e in entries.take(25)) {
                            val sev = when (e.level.lowercase()) {
                                "error", "err" -> "ERROR"
                                "warn", "warning" -> "WARN"
                                else -> "INFO"
                            }
                            if (sev == "ERROR") todayErrors++
                            if (sev != "INFO") {
                                adminDao.insertLog(
                                    SystemLogEntity(
                                        id = "wlog_${bot.id}_${e.at.hashCode()}_${e.detail.hashCode()}",
                                        category = "BOT",
                                        severity = sev,
                                        botId = bot.id,
                                        botName = bot.displayName,
                                        source = e.source,
                                        message = LogSanitizer.sanitizeLogText(e.detail),
                                        detail = "زمان ورکر: ${e.at}",
                                        createdAt = now
                                    )
                                )
                            }
                        }
                    }
                    is ApiResult.Error -> Unit
                }
            }

            // Aggregate real users & messages from KV if KV namespace is bound
            if (creds.isVerified && bot.kvNamespaceId.isNotBlank()) {
                when (val bcRes = botRepository.loadBroadcastUsers(bot.kvNamespaceId)) {
                    is ApiResult.Success -> {
                        for (u in bcRes.data) {
                            discoveredUserIds += u.chatId
                            upsertDiscoveredUser(u.chatId, u.platform, bot.id, now)
                        }
                    }
                    is ApiResult.Error -> Unit
                }
                if (bot.templateId == "ai_assistant") {
                    when (val aiUsersRes = botRepository.loadAiUsers(bot.kvNamespaceId)) {
                        is ApiResult.Success -> {
                            for (u in aiUsersRes.data) {
                                discoveredUserIds += u.userId
                                totalMessages += u.usedCount
                                upsertDiscoveredUser(
                                    userId = u.userId,
                                    platform = u.platform,
                                    botId = bot.id,
                                    now = now,
                                    extraActivity = u.usedCount,
                                    plan = if (u.isVip) "VIP" else "رایگان",
                                    vipUntil = u.vipUntil
                                )
                            }
                        }
                        is ApiResult.Error -> Unit
                    }
                }
            }

            if (bot.adminChatId.isNotBlank()) {
                bot.adminChatId.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { ownerId ->
                    discoveredUserIds += ownerId
                    val existing = adminDao.getUser(ownerId)
                    val ownedCount = bots.count { b -> b.adminChatId.split(",").map { it.trim() }.contains(ownerId) }
                    if (existing == null) {
                        adminDao.upsertUser(
                            ManagedUserEntity(
                                userId = ownerId,
                                displayName = "مالک $ownerId",
                                platform = bot.platform.labelFa,
                                sourceBotIdsCsv = bot.id,
                                activityCount = 1,
                                botsBuiltCount = ownedCount,
                                roleLabel = "مالک ربات",
                                joinedAt = bot.lastDeployedAt,
                                lastActiveAt = now
                            )
                        )
                    } else {
                        adminDao.upsertUser(existing.copy(botsBuiltCount = ownedCount, lastActiveAt = maxOf(existing.lastActiveAt, now)))
                    }
                }
            }

            if (bot.telegramToken.isNotBlank() && bot.isActive) tgOkCount++
            if (bot.rubikaToken.isNotBlank() && bot.isActive) rbOkCount++
        }

        val sentCampaignMsgs = adminDao.getAllMessages().sumOf { it.sentCount }
        totalMessages += sentCampaignMsgs

        // Update today's real snapshot
        val curSnap = adminDao.getSnapshot(todayKey)
        val allUsers = adminDao.getAllUsers()
        val activeToday = allUsers.count { now - it.lastActiveAt < 24 * 60 * 60 * 1000L }
        adminDao.upsertSnapshot(
            MetricSnapshotEntity(
                dateKey = todayKey,
                requestsCount = maxOf(curSnap?.requestsCount ?: 0, todayRequests),
                messagesCount = maxOf(curSnap?.messagesCount ?: 0, totalMessages),
                errorsCount = maxOf(curSnap?.errorsCount ?: 0, todayErrors),
                activeUsersCount = activeToday
            )
        )

        // Update platform configs with real observation
        adminDao.getPlatformConfig("TELEGRAM")?.let { tgCfg ->
            adminDao.upsertPlatformConfig(
                tgCfg.copy(
                    isConnected = tgOkCount > 0 || cfOk,
                    lastStatus = if (tgOkCount > 0) "متصل ($tgOkCount ربات)" else if (cfOk) "آماده اتصال" else "بدون ربات فعال",
                    lastRequestAt = now,
                    requestCountToday = tgCfg.requestCountToday + tgOkCount
                )
            )
        }
        adminDao.getPlatformConfig("RUBIKA")?.let { rbCfg ->
            adminDao.upsertPlatformConfig(
                rbCfg.copy(
                    isConnected = rbOkCount > 0,
                    lastStatus = if (rbOkCount > 0) "متصل ($rbOkCount ربات)" else "بدون ربات فعال",
                    lastRequestAt = now,
                    requestCountToday = rbCfg.requestCountToday + rbOkCount
                )
            )
        }

        if (todayErrors >= 5) {
            addNotification("ERROR_SPIKE", "افزایش خطاهای سیستم", "$todayErrors خطا در همگام‌سازی اخیر ثبت شد.", "CRITICAL")
        }

        return ApiResult.Success(buildDashboardStats(bots, kvNamespacesCount, cfOk, cfMsg))
    }

    data class RealUserSyncReport(
        val botsScanned: Int,
        val usersImported: Int,
        val details: List<String>
    )

    /**
     * Reads the REAL user registry from each active bot's Cloudflare KV
     * (keys "u_telegram_<id>" / "u_rubika_<id>" written by the worker runtime)
     * and upserts them into the local managed users table. This fixes the
     * users screen showing incomplete/incorrect data: users are now sourced
     * from the actual bot database instead of being guessed from logs.
     * Users are never dropped for missing profile fields — records are merged.
     */
    suspend fun syncRealUsersFromBots(): ApiResult<RealUserSyncReport> = withContext(Dispatchers.IO) {
        val bots = botDao.observeAll().first().filter { it.isActive && it.kvNamespaceId.isNotBlank() }
        var imported = 0
        var scanned = 0
        val details = mutableListOf<String>()
        for (bot in bots) {
            scanned++
            val keysRes = botRepository.listKvKeys(bot.kvNamespaceId)
            val keys = (keysRes as? ApiResult.Success)?.data.orEmpty()
            val userKeys = keys.filter { it.startsWith("u_telegram_") || it.startsWith("u_rubika_") }
            var botImported = 0
            for (key in userKeys.take(300)) {
                val pair = (botRepository.readKvValue(bot.kvNamespaceId, key) as? ApiResult.Success)?.data ?: continue
                val obj = runCatching { JSONObject(pair.value) }.getOrNull() ?: continue
                val userId = obj.optString("id").trim()
                if (userId.isBlank()) continue
                val platform = if (key.startsWith("u_telegram_")) "TELEGRAM" else "RUBIKA"
                val name = obj.optString("name", "").trim()
                val joined = obj.optLong("joinedAt", 0L)
                val lastActive = obj.optLong("lastActive", 0L)
                val msgs = obj.optInt("msgs", 0)
                val banned = obj.optString("status", "active") == "banned"
                upsertRealUser(userId, name, platform, bot.id, msgs, joined, lastActive, banned)
                botImported++
            }
            imported += botImported
            details.add("${bot.displayName}: ${userKeys.size} کاربر واقعی (${botImported} همگام شد)")
        }
        if (scanned == 0) {
            ApiResult.Error("هیچ ربات فعالی با اتصال KV برای همگام‌سازی وجود ندارد.")
        } else {
            ApiResult.Success(RealUserSyncReport(scanned, imported, details))
        }
    }

    private suspend fun upsertRealUser(
        userId: String,
        name: String,
        platform: String,
        botId: String,
        msgs: Int,
        joinedAt: Long,
        lastActiveAt: Long,
        banned: Boolean
    ) {
        val existing = adminDao.getUser(userId)
        if (existing == null) {
            adminDao.upsertUser(
                ManagedUserEntity(
                    userId = userId,
                    displayName = if (name.isNotBlank()) name else "کاربر ${userId.take(10)}",
                    platform = platform.ifBlank { "RUBIKA" },
                    sourceBotIdsCsv = botId,
                    activityCount = msgs.coerceAtLeast(1),
                    joinedAt = if (joinedAt > 0) joinedAt else System.currentTimeMillis(),
                    lastActiveAt = if (lastActiveAt > 0) lastActiveAt else System.currentTimeMillis(),
                    isBanned = banned
                )
            )
        } else {
            val botIds = existing.sourceBotIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet().apply { add(botId) }
            adminDao.upsertUser(
                existing.copy(
                    displayName = if (name.isNotBlank() && !name.startsWith("کاربر ")) name else existing.displayName,
                    platform = platform.ifBlank { existing.platform },
                    sourceBotIdsCsv = botIds.joinToString(","),
                    activityCount = maxOf(existing.activityCount, msgs.coerceAtLeast(1)),
                    joinedAt = if (joinedAt > 0 && existing.joinedAt <= 0) joinedAt else existing.joinedAt,
                    lastActiveAt = maxOf(existing.lastActiveAt, lastActiveAt),
                    isBanned = banned || existing.isBanned
                )
            )
        }
    }

    private suspend fun upsertDiscoveredUser(
        userId: String,
        platform: String,
        botId: String,
        now: Long,
        extraActivity: Int = 1,
        plan: String? = null,
        vipUntil: Long = 0L
    ) {
        if (userId.isBlank()) return
        val existing = adminDao.getUser(userId)
        if (existing == null) {
            adminDao.upsertUser(
                ManagedUserEntity(
                    userId = userId,
                    displayName = "کاربر ${userId.take(10)}",
                    platform = platform.ifBlank { "RUBIKA" },
                    sourceBotIdsCsv = botId,
                    activityCount = extraActivity.coerceAtLeast(1),
                    subscriptionPlan = plan ?: "رایگان",
                    subscriptionExpiresAt = vipUntil,
                    joinedAt = now,
                    lastActiveAt = now
                )
            )
        } else {
            val botIds = existing.sourceBotIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet().apply { add(botId) }
            adminDao.upsertUser(
                existing.copy(
                    sourceBotIdsCsv = botIds.joinToString(","),
                    activityCount = maxOf(existing.activityCount, extraActivity),
                    subscriptionPlan = plan ?: existing.subscriptionPlan,
                    subscriptionExpiresAt = if (vipUntil > 0L) vipUntil else existing.subscriptionExpiresAt,
                    lastActiveAt = now
                )
            )
        }
    }

    suspend fun buildDashboardStats(
        bots: List<DeployedBotEntity>,
        kvCountOverride: Int? = null,
        cfConnectedOverride: Boolean? = null,
        cfStatusOverride: String? = null
    ): AdminDashboardStats {
        val creds = credentialsStore.credentialsFlow.first()
        val users = adminDao.getAllUsers()
        val templates = adminDao.getAllTemplateConfigs()
        val logs = adminDao.getAllLogs()
        val messages = adminDao.getAllMessages()
        val platforms = adminDao.getAllPlatformConfigs()
        val snapshots = adminDao.getAllSnapshots()

        val now = System.currentTimeMillis()
        val todayKey = dateKeyOf(now)
        val todaySnap = snapshots.firstOrNull { it.dateKey == todayKey }
        val activeBots = bots.count { it.isActive }
        val tgBots = bots.count { it.platform == BotPlatform.TELEGRAM || it.platform == BotPlatform.DUAL }
        val rbBots = bots.count { it.platform == BotPlatform.RUBIKA || it.platform == BotPlatform.DUAL }
        val activeUsersToday = users.count { now - it.lastActiveAt < 24 * 60 * 60 * 1000L }
        val todayErrors = logs.count {
            (now - it.createdAt < 24 * 60 * 60 * 1000L) && (it.severity == "ERROR" || it.severity == "CRITICAL")
        }
        val activeTemplates = if (templates.isEmpty()) BotTemplateCatalog.allTemplates.size else templates.count { it.isEnabled && !it.isArchived }
        val kvUsedCount = kvCountOverride ?: bots.count { it.kvNamespaceId.isNotBlank() }

        val tgCfg = platforms.firstOrNull { it.platformName == "TELEGRAM" }
        val rbCfg = platforms.firstOrNull { it.platformName == "RUBIKA" }
        val cfOk = cfConnectedOverride ?: creds.isVerified
        val cfText = cfStatusOverride ?: if (creds.isVerified) "متصل (${creds.accountName})" else "متصل نیست"
        val resPct = ((bots.size * 5 + activeUsersToday * 2).coerceIn(0, 100))

        return AdminDashboardStats(
            totalBots = bots.size,
            activeBots = activeBots,
            inactiveBots = bots.size - activeBots,
            telegramBotsCount = tgBots,
            rubikaBotsCount = rbBots,
            totalUsers = users.size,
            activeUsersToday = activeUsersToday,
            sentMessagesTotal = (todaySnap?.messagesCount ?: 0) + messages.sumOf { it.sentCount },
            todayRequests = todaySnap?.requestsCount ?: bots.size,
            todayErrorsCount = todayErrors,
            activeTemplatesCount = activeTemplates,
            resourceUsageLabel = "$resPct٪ ($kvUsedCount KV)",
            telegramApiHealthy = tgCfg?.isConnected == true || tgBots > 0,
            telegramStatusText = tgCfg?.lastStatus ?: "بررسی نشده",
            rubikaApiHealthy = rbCfg?.isConnected == true || rbBots > 0,
            rubikaStatusText = rbCfg?.lastStatus ?: "بررسی نشده",
            cloudflareWorkersHealthy = cfOk,
            cloudflareStatusText = cfText,
            databaseKvHealthy = true,
            databaseKvStatusText = "Room سالم | $kvUsedCount فضای KV"
        )
    }

    fun buildChartSeries(
        snapshots: List<MetricSnapshotEntity>,
        range: TimeRangeFilter
    ): List<TimeSeriesPoint> {
        val slice = snapshots.takeLast(range.days)
        if (slice.isEmpty()) {
            return listOf(TimeSeriesPoint(dateKeyOf(System.currentTimeMillis()).takeLast(5), 0, 0, 0))
        }
        return slice.map {
            TimeSeriesPoint(
                label = it.dateKey.takeLast(5),
                requests = it.requestsCount,
                messages = it.messagesCount,
                errors = it.errorsCount
            )
        }
    }

    // =====================================================================
    // 3. TEMPLATE MANAGEMENT & PER-TEMPLATE DEDICATED INSIGHTS
    // =====================================================================

    suspend fun saveTemplateConfig(
        ctx: AdminMutationContext,
        config: TemplateConfigEntity
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val clean = config.copy(
            customTitle = LogSanitizer.sanitizeUserInput(config.customTitle, 100).ifBlank { config.templateId },
            customDescription = LogSanitizer.sanitizeUserInput(config.customDescription, 500),
            version = LogSanitizer.sanitizeUserInput(config.version, 24).ifBlank { "1.0.0" },
            usageLimit = config.usageLimit.coerceAtLeast(0),
            updatedAt = System.currentTimeMillis()
        )
        adminDao.upsertTemplateConfig(clean)
        recordAudit(auth.admin, "UPDATE_TEMPLATE", clean.templateId, "بروزرسانی قالب ${clean.customTitle} (v${clean.version})")
        addNotification("ADMIN_CHANGE", "بروزرسانی قالب", "تنظیمات قالب «${clean.customTitle}» ذخیره شد.", "INFO", clean.templateId)
        return ApiResult.Success(Unit)
    }

    suspend fun loadTemplateDedicatedInsights(
        templateId: String,
        bots: List<DeployedBotEntity>
    ): TemplateDedicatedInsights {
        val tplBots = bots.filter { it.templateId == templateId }
        val users = adminDao.getAllUsers().filter { u ->
            val ids = u.sourceBotIdsCsv.split(",").toSet()
            tplBots.any { it.id in ids }
        }
        val errCount = adminDao.getAllLogs().count { l ->
            (l.severity == "ERROR" || l.severity == "CRITICAL") && tplBots.any { it.id == l.botId }
        }

        var orders = 0
        var tickets = 0
        var files = 0
        var rules = 0
        val highlights = mutableListOf<Pair<String, String>>()

        for (b in tplBots.take(5)) {
            if (b.kvNamespaceId.isBlank()) continue
            when (templateId) {
                "store_panel" -> {
                    val prods = (botRepository.loadStoreProducts(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    val ords = (botRepository.loadStoreOrders(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    orders += ords.size
                    highlights += b.displayName to "${prods.size} محصول | ${ords.size} سفارش"
                }
                "ai_assistant" -> {
                    val plans = (botRepository.loadAiPlans(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    val ords = (botRepository.loadAiOrders(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    val aiUsers = (botRepository.loadAiUsers(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    orders += ords.size
                    highlights += b.displayName to "${plans.size} پلن VIP | ${aiUsers.size} کاربر AI | ${ords.size} رسید"
                }
                "support_ticket" -> {
                    val tks = (botRepository.loadSupportTickets(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    tickets += tks.size
                    highlights += b.displayName to "${tks.size} تیکت (باز: ${tks.count { !it.status.contains("بسته") }})"
                }
                "file_uploader" -> {
                    val fls = (botRepository.loadUploadedFiles(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    files += fls.size
                    highlights += b.displayName to "${fls.size} فایل (${fls.sumOf { it.downloads }} دانلود)"
                }
                "channel_broadcaster" -> {
                    val rls = (botRepository.loadAutoRules(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    val u = (botRepository.loadBroadcastUsers(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    rules += rls.size
                    highlights += b.displayName to "${rls.size} قانون پاسخ | ${u.size} کاربر عضو"
                }
                else -> {
                    val keys = (botRepository.listKvKeys(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                    highlights += b.displayName to "${keys.size} کلید در KV"
                }
            }
        }

        return TemplateDedicatedInsights(
            templateId = templateId,
            botsCount = tplBots.size,
            activeBotsCount = tplBots.count { it.isActive },
            usersCount = users.size,
            ordersCount = orders,
            ticketsCount = tickets,
            filesCount = files,
            rulesCount = rules,
            customHighlights = highlights,
            relatedErrorsCount = errCount
        )
    }

    // =====================================================================
    // 4. BOTS, USERS & SUBSCRIPTIONS GOVERNANCE
    // =====================================================================

    suspend fun setBotActiveStateAsAdmin(
        ctx: AdminMutationContext,
        bot: DeployedBotEntity,
        active: Boolean
    ): ApiResult<DeployedBotEntity> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.BOTS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val res = botRepository.setWorkerActiveState(bot, active)
        if (res is ApiResult.Success) {
            recordAudit(auth.admin, if (active) "ACTIVATE_BOT" else "STOP_BOT", bot.workerName, bot.displayName)
            recordLog("BOT", "INFO", bot.id, bot.displayName, auth.admin.id, "bot_state", if (active) "ربات فعال شد" else "ربات متوقف شد")
        }
        return res
    }

    suspend fun restartBotAsAdmin(
        ctx: AdminMutationContext,
        bot: DeployedBotEntity
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.BOTS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val targetScript = if (bot.templateId != "custom_worker") {
            BotTemplateCatalog.generateWorkerScript(bot.templateId, bot.displayName)
        } else {
            bot.workerScript
        }
        val upgrade = botRepository.updateBotScriptAndRedeploy(bot, targetScript)
        if (!upgrade.success && upgrade.bot == null) {
            return ApiResult.Error(upgrade.summaryMessage)
        }
        val repaired = botRepository.repairBotWebhooks(upgrade.bot ?: bot)
        recordAudit(auth.admin, "RESTART_BOT", bot.workerName, "راه‌اندازی مجدد و بروزرسانی هسته")
        recordLog("BOT", "INFO", bot.id, bot.displayName, auth.admin.id, "bot_restart", "ربات راه‌اندازی مجدد شد")
        return when (repaired) {
            is ApiResult.Success -> ApiResult.Success("ربات راه‌اندازی مجدد شد: ${repaired.data}")
            is ApiResult.Error -> ApiResult.Success("ورکر بروزرسانی شد (${repaired.message})")
        }
    }

    suspend fun deleteBotAsAdmin(
        ctx: AdminMutationContext,
        bot: DeployedBotEntity,
        deleteFromCloudflare: Boolean
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.BOTS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val res = botRepository.deleteBot(bot, deleteFromCloudflare)
        if (res is ApiResult.Success) {
            recordAudit(auth.admin, "DELETE_BOT", bot.workerName, "حذف ربات ${bot.displayName} (کلادفلر=$deleteFromCloudflare)")
            recordLog("BOT", "WARN", bot.id, bot.displayName, auth.admin.id, "bot_delete", "ربات حذف شد")
        }
        return res
    }

    suspend fun updateUserGovernance(
        ctx: AdminMutationContext,
        userId: String,
        isBanned: Boolean,
        maxBotsLimit: Int,
        maxDailyRequests: Int,
        roleLabel: String,
        subscriptionPlan: String,
        durationDays: Int
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.USERS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cur = adminDao.getUser(userId) ?: return ApiResult.Error("کاربر یافت نشد.", 404)
        val now = System.currentTimeMillis()
        val exp = if (subscriptionPlan != "رایگان" && durationDays > 0) now + durationDays * 86_400_000L else 0L
        adminDao.upsertUser(
            cur.copy(
                isBanned = isBanned,
                maxBotsLimit = maxBotsLimit.coerceIn(0, 500),
                maxDailyRequests = maxDailyRequests.coerceIn(10, 100_000),
                roleLabel = LogSanitizer.sanitizeUserInput(roleLabel, 40).ifBlank { cur.roleLabel },
                subscriptionPlan = subscriptionPlan,
                subscriptionStartedAt = if (subscriptionPlan != "رایگان") now else 0L,
                subscriptionExpiresAt = exp
            )
        )
        recordAudit(auth.admin, "UPDATE_USER", userId, "مسدود=$isBanned | سقف‌ربات=$maxBotsLimit | پلن=$subscriptionPlan")
        recordLog("USER", if (isBanned) "WARN" else "INFO", "", "", userId, "user_update", "بروزرسانی حساب $userId")
        return ApiResult.Success(Unit)
    }

    // =====================================================================
    // 5. FINANCIAL ORDERS AGGREGATION & MANUAL VERIFICATION
    // =====================================================================

    suspend fun loadFinancialRecords(bots: List<DeployedBotEntity>): List<FinancialRecord> {
        val list = mutableListOf<FinancialRecord>()
        for (bot in bots.filter { it.kvNamespaceId.isNotBlank() }) {
            if (bot.templateId == "store_panel") {
                val ords = (botRepository.loadStoreOrders(bot.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                ords.forEach { o ->
                    list += FinancialRecord(
                        id = o.id,
                        sourceBotId = bot.id,
                        sourceBotName = bot.displayName,
                        sourceKind = "STORE",
                        userId = o.userId,
                        platform = o.platform,
                        title = o.itemsSummary.ifBlank { "سفارش فروشگاه" },
                        amount = o.total,
                        status = o.status,
                        receiptText = o.receiptText,
                        receiptFileId = o.receiptFileId,
                        createdAt = o.createdAt
                    )
                }
            } else if (bot.templateId == "ai_assistant") {
                val ords = (botRepository.loadAiOrders(bot.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
                ords.forEach { o ->
                    list += FinancialRecord(
                        id = o.id,
                        sourceBotId = bot.id,
                        sourceBotName = bot.displayName,
                        sourceKind = "AI_VIP",
                        userId = o.userId,
                        platform = o.platform,
                        title = o.planName,
                        amount = o.price,
                        status = o.status,
                        receiptText = o.receiptText,
                        receiptFileId = o.receiptFileId,
                        createdAt = o.createdAt
                    )
                }
            }
        }
        return list.sortedByDescending { it.createdAt }
    }

    suspend fun reviewFinancialRecord(
        ctx: AdminMutationContext,
        record: FinancialRecord,
        bot: DeployedBotEntity,
        decision: String, // "APPROVE", "REJECT", "REFUND"
        reason: String
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.FINANCIAL, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cleanReason = LogSanitizer.sanitizeUserInput(reason, 200)
        val result: ApiResult<String> = when (record.sourceKind) {
            "AI_VIP" -> botRepository.approveOrRejectAiOrder(bot, record.id, decision == "APPROVE")
            else -> {
                val nextStatus = when (decision) {
                    "APPROVE" -> "تایید و تکمیل شده ✅"
                    "REFUND" -> "بازپرداخت شده ↩️"
                    else -> "رد شده (${cleanReason.ifBlank { "عدم تطابق رسید" }}) ❌"
                }
                botRepository.updateStoreOrderStatus(bot, record.id, nextStatus)
            }
        }
        if (result is ApiResult.Success) {
            recordAudit(auth.admin, "FINANCIAL_$decision", record.id, "مبلغ ${record.amount} | دلیل: $cleanReason")
            addNotification("PAYMENT", "بررسی تراکنش مالی", "سفارش ${record.id} ($decision) توسط ${auth.admin.displayName} ثبت شد.", "INFO", record.id)
        }
        return result
    }

    // =====================================================================
    // 6. MESSAGING ENGINE (SEPARATE TELEGRAM & RUBIKA)
    // =====================================================================

    suspend fun sendAdminBroadcast(
        ctx: AdminMutationContext,
        targetType: String, // ALL, SELECTED, ADMINS, BOT_OWNERS, NOTICE
        selectedUserIds: List<String>,
        platform: BotPlatform,
        title: String,
        body: String,
        bots: List<DeployedBotEntity>
    ): ApiResult<BroadcastMessageEntity> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.MESSAGES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cleanTitle = LogSanitizer.sanitizeUserInput(title, 100)
        val cleanBody = LogSanitizer.sanitizeUserInput(body, 2000)
        if (cleanBody.isBlank()) return ApiResult.Error("متن پیام نمی‌تواند خالی باشد.")

        val fullText = if (cleanTitle.isNotBlank()) "📢 $cleanTitle\n\n$cleanBody" else cleanBody
        val users = adminDao.getAllUsers().filter { !it.isBanned }

        val targetIds: List<String> = when (targetType) {
            "SELECTED" -> selectedUserIds
            "ADMINS" -> bots.flatMap { it.adminChatId.split(",") }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            "BOT_OWNERS" -> bots.flatMap { it.adminChatId.split(",") }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            else -> users.map { it.userId }.ifEmpty {
                bots.flatMap { it.adminChatId.split(",") }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            }
        }

        if (targetIds.isEmpty()) {
            return ApiResult.Error("هیچ کاربر یا گیرنده‌ای برای ارسال پیام یافت نشد.")
        }

        val senderBotTg = bots.firstOrNull { it.telegramToken.isNotBlank() && it.isActive }
        val senderBotRb = bots.firstOrNull { it.rubikaToken.isNotBlank() && it.isActive }

        var sentCount = 0
        val failedTargets = JSONArray()

        for (uid in targetIds.take(100)) {
            val isNumericTg = uid.all { it.isDigit() || it == '-' }
            val sendTg = (platform == BotPlatform.TELEGRAM || (platform == BotPlatform.DUAL && isNumericTg))
            val sendRb = (platform == BotPlatform.RUBIKA || (platform == BotPlatform.DUAL && !isNumericTg))

            var delivered = false
            var lastErr = "ربات فعال برای این پلتفرم یافت نشد"

            if (sendTg && senderBotTg != null) {
                when (val r = botRepository.sendBotMessage(senderBotTg, BotPlatform.TELEGRAM, uid, fullText)) {
                    is ApiResult.Success -> delivered = true
                    is ApiResult.Error -> lastErr = r.message
                }
            } else if (sendRb && senderBotRb != null) {
                when (val r = botRepository.sendBotMessage(senderBotRb, BotPlatform.RUBIKA, uid, fullText)) {
                    is ApiResult.Success -> delivered = true
                    is ApiResult.Error -> lastErr = r.message
                }
            }

            if (delivered) {
                sentCount++
            } else {
                failedTargets.put(JSONObject().put("userId", uid).put("error", lastErr))
            }
        }

        val failedCount = failedTargets.length()
        val status = when {
            sentCount > 0 && failedCount == 0 -> "SENT"
            sentCount > 0 && failedCount > 0 -> "PARTIAL"
            else -> "FAILED"
        }

        val entity = BroadcastMessageEntity(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            targetType = targetType,
            targetSummary = "$targetType (${targetIds.size} گیرنده)",
            platform = platform.labelFa,
            title = cleanTitle.ifBlank { "پیام مدیریتی" },
            body = cleanBody,
            status = status,
            sentCount = sentCount,
            failedCount = failedCount,
            failedTargetsJson = failedTargets.toString(),
            createdByAdmin = auth.admin.username
        )
        adminDao.upsertMessage(entity)
        recordAudit(auth.admin, "SEND_MESSAGE", entity.id, "پلتفرم=${platform.name} | موفق=$sentCount | ناموفق=$failedCount")
        return ApiResult.Success(entity)
    }

    // =====================================================================
    // 7. PLATFORMS & EXTERNAL APIS (ENCRYPTED TOKENS)
    // =====================================================================

    suspend fun probePlatform(
        ctx: AdminMutationContext,
        platformName: String,
        bots: List<DeployedBotEntity>
    ): ApiResult<PlatformConfigEntity> {
        val sec = if (platformName == "TELEGRAM") AdminSection.TELEGRAM else AdminSection.RUBIKA
        val auth = when (val a = guard.authorize(ctx, sec, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cur = adminDao.getPlatformConfig(platformName) ?: PlatformConfigEntity(platformName, "")
        val now = System.currentTimeMillis()
        val sampleBot = if (platformName == "TELEGRAM") {
            bots.firstOrNull { it.telegramToken.isNotBlank() }
        } else {
            bots.firstOrNull { it.rubikaToken.isNotBlank() }
        }
        val token = sampleBot?.let {
            if (platformName == "TELEGRAM") it.telegramToken else it.rubikaToken
        } ?: CryptoManager.decrypt(cur.encryptedDefaultToken)

        val probeRes: ApiResult<String> = if (token.isBlank()) {
            ApiResult.Error("توکن پیش‌فرض یا ربات متصل برای $platformName ثبت نشده است.")
        } else if (platformName == "TELEGRAM") {
            when (val r = botRepository.telegramApi.getMe(token)) {
                is ApiResult.Success -> ApiResult.Success("متصل: @${r.data.username}")
                is ApiResult.Error -> r
            }
        } else {
            when (val r = botRepository.rubikaApi.getMe(token)) {
                is ApiResult.Success -> ApiResult.Success("متصل: ${r.data.title} (@${r.data.username})")
                is ApiResult.Error -> r
            }
        }

        val updated = when (probeRes) {
            is ApiResult.Success -> cur.copy(
                isConnected = true,
                lastStatus = probeRes.data,
                lastRequestAt = now,
                lastError = "",
                requestCountToday = cur.requestCountToday + 1
            )
            is ApiResult.Error -> {
                recordLog("API", "ERROR", "", "", auth.admin.id, "platform_probe_$platformName", probeRes.message)
                cur.copy(
                    isConnected = false,
                    lastStatus = "قطع یا خطا",
                    lastRequestAt = now,
                    lastError = probeRes.message,
                    errorCountToday = cur.errorCountToday + 1
                )
            }
        }
        adminDao.upsertPlatformConfig(updated)
        return ApiResult.Success(updated)
    }

    suspend fun updatePlatformConfig(
        ctx: AdminMutationContext,
        platformName: String,
        apiBaseUrl: String,
        newRawToken: String?,
        pollingIntervalSec: Int,
        autoWebhookRepair: Boolean,
        customProxyEnabled: Boolean,
        notes: String
    ): ApiResult<Unit> {
        val sec = if (platformName == "TELEGRAM") AdminSection.TELEGRAM else AdminSection.RUBIKA
        val auth = when (val a = guard.authorize(ctx, sec, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cur = adminDao.getPlatformConfig(platformName) ?: PlatformConfigEntity(platformName, apiBaseUrl)
        val enc = if (!newRawToken.isNullOrBlank()) CryptoManager.encrypt(newRawToken) else cur.encryptedDefaultToken
        adminDao.upsertPlatformConfig(
            cur.copy(
                apiBaseUrl = LogSanitizer.sanitizeUserInput(apiBaseUrl, 200).ifBlank { cur.apiBaseUrl },
                encryptedDefaultToken = enc,
                pollingIntervalSec = pollingIntervalSec.coerceIn(1, 60),
                autoWebhookRepair = autoWebhookRepair,
                customProxyEnabled = customProxyEnabled,
                notes = LogSanitizer.sanitizeUserInput(notes, 300)
            )
        )
        recordAudit(auth.admin, "UPDATE_PLATFORM_$platformName", platformName, "بروزرسانی تنظیمات پلتفرم")
        return ApiResult.Success(Unit)
    }

    suspend fun saveExternalApi(
        ctx: AdminMutationContext,
        id: String?,
        name: String,
        provider: String,
        endpointUrl: String,
        rawApiKey: String?,
        isEnabled: Boolean,
        rateLimitPerMin: Int
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.APIS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val existing = id?.let { adminDao.getExternalApi(it) }
        val encrypted = when {
            !rawApiKey.isNullOrBlank() -> CryptoManager.encrypt(rawApiKey)
            existing != null -> existing.encryptedApiKey
            else -> ""
        }
        val entity = ExternalApiEntity(
            id = existing?.id ?: "api_${UUID.randomUUID().toString().take(8)}",
            name = LogSanitizer.sanitizeUserInput(name, 80).ifBlank { "API اختصاصی" },
            provider = LogSanitizer.sanitizeUserInput(provider, 40),
            endpointUrl = LogSanitizer.sanitizeUserInput(endpointUrl, 240),
            encryptedApiKey = encrypted,
            isEnabled = isEnabled,
            rateLimitPerMin = rateLimitPerMin.coerceIn(1, 10_000),
            rotatedAt = if (!rawApiKey.isNullOrBlank()) System.currentTimeMillis() else (existing?.rotatedAt ?: System.currentTimeMillis()),
            updatedAt = System.currentTimeMillis()
        )
        adminDao.upsertExternalApi(entity)
        recordAudit(auth.admin, "SAVE_EXTERNAL_API", entity.name, "بروزرسانی سرویس ${entity.provider}")
        return ApiResult.Success(Unit)
    }

    suspend fun testExternalApi(ctx: AdminMutationContext, apiId: String): ApiResult<ExternalApiEntity> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.APIS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val api = adminDao.getExternalApi(apiId) ?: return ApiResult.Error("API یافت نشد.")
        val result = withContext(Dispatchers.IO) {
            val t0 = System.currentTimeMillis()
            runCatching {
                val reqBuilder = Request.Builder().url(api.endpointUrl).get()
                val key = CryptoManager.decrypt(api.encryptedApiKey)
                if (key.isNotBlank() && !api.endpointUrl.contains("generativelanguage")) {
                    reqBuilder.header("Authorization", "Bearer $key")
                }
                probeHttp.newCall(reqBuilder.build()).execute().use { resp ->
                    val ms = System.currentTimeMillis() - t0
                    Triple(resp.isSuccessful || resp.code < 500, resp.code, ms)
                }
            }
        }
        val updated = result.fold(
            onSuccess = { (ok, code, ms) ->
                api.copy(
                    lastLatencyMs = ms,
                    lastStatus = if (ok) "آنلاین (HTTP $code)" else "خطای HTTP $code",
                    lastError = if (ok) "" else "HTTP $code",
                    updatedAt = System.currentTimeMillis()
                )
            },
            onFailure = { err ->
                val msg = LogSanitizer.sanitizeLogText(err.localizedMessage ?: "Timeout")
                recordLog("API", "ERROR", "", "", auth.admin.id, api.name, msg)
                api.copy(
                    lastLatencyMs = 0L,
                    lastStatus = "قطع / خطا",
                    lastError = msg,
                    updatedAt = System.currentTimeMillis()
                )
            }
        )
        adminDao.upsertExternalApi(updated)
        return ApiResult.Success(updated)
    }

    suspend fun deleteExternalApi(ctx: AdminMutationContext, apiId: String): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.APIS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        adminDao.deleteExternalApi(apiId)
        recordAudit(auth.admin, "DELETE_EXTERNAL_API", apiId, "حذف سرویس API")
        return ApiResult.Success(Unit)
    }

    // =====================================================================
    // 8. ADMINS, REPORTS, LOGS, SETTINGS, DATABASE & NOTIFICATIONS
    // =====================================================================

    suspend fun createOrUpdateManager(
        ctx: AdminMutationContext,
        existingId: String?,
        username: String,
        displayName: String,
        role: AdminRole,
        permissions: Set<AdminSection>,
        passwordIfNewOrReset: String?,
        isActive: Boolean
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.ADMINS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cleanUser = LogSanitizer.sanitizeUserInput(username, 40).lowercase()
        val cleanName = LogSanitizer.sanitizeUserInput(displayName, 60)
        if (cleanUser.length < 3) return ApiResult.Error("نام کاربری مدیر باید حداقل ۳ کاراکتر باشد.")

        val existing = existingId?.let { adminDao.getAdminById(it) }
        if (existing == null && adminDao.getAdminByUsername(cleanUser) != null) {
            return ApiResult.Error("این نام کاربری قبلاً ثبت شده است.")
        }
        if (existing == null && (passwordIfNewOrReset.isNullOrBlank() || passwordIfNewOrReset.length < 6)) {
            return ApiResult.Error("برای مدیر جدید رمز عبور حداقل ۶ کاراکتری الزامی است.")
        }

        val (salt, hash) = if (!passwordIfNewOrReset.isNullOrBlank()) {
            val s = PasswordHasher.generateSaltBase64()
            s to PasswordHasher.hashPassword(passwordIfNewOrReset, s)
        } else {
            existing!!.passwordSalt to existing.passwordHash
        }

        val entity = AdminAccountEntity(
            id = existing?.id ?: "adm_${UUID.randomUUID().toString().take(8)}",
            username = cleanUser,
            displayName = cleanName.ifBlank { cleanUser },
            roleName = role.name,
            permissionsCsv = permissions.ifEmpty { role.defaultSections }.joinToString(",") { it.name },
            passwordHash = hash,
            passwordSalt = salt,
            isActive = isActive,
            lastLoginAt = existing?.lastLoginAt ?: 0L,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        adminDao.upsertAdmin(entity)
        recordAudit(auth.admin, "UPSERT_ADMIN", cleanUser, "نقش=${role.labelFa} | فعال=$isActive")
        addNotification("ADMIN_CHANGE", "تغییر حساب مدیر", "حساب مدیر «${entity.displayName}» بروزرسانی شد.", "INFO", entity.id)
        return ApiResult.Success(Unit)
    }

    suspend fun deleteManager(ctx: AdminMutationContext, managerId: String): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.ADMINS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        if (auth.admin.id == managerId) return ApiResult.Error("نمی‌توانید حساب فعال خودتان را حذف کنید.")
        val target = adminDao.getAdminById(managerId) ?: return ApiResult.Error("مدیر یافت نشد.")
        if (target.role == AdminRole.SUPER_ADMIN && adminDao.getAllAdmins().count { it.role == AdminRole.SUPER_ADMIN } <= 1) {
            return ApiResult.Error("حداقل یک مدیر کل باید در سیستم باقی بماند.")
        }
        adminDao.deleteAdmin(managerId)
        recordAudit(auth.admin, "DELETE_ADMIN", target.username, "حذف حساب مدیر")
        return ApiResult.Success(Unit)
    }

    suspend fun generateReport(
        type: ReportType,
        bots: List<DeployedBotEntity>
    ): GeneratedReport = AdminReportingAndBackup.generateReport(type, adminDao, botDao, bots)

    suspend fun purgeOldLogs(ctx: AdminMutationContext, daysToKeep: Int): ApiResult<Int> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.LOGS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val deleted = if (daysToKeep <= 0) {
            val all = adminDao.getAllLogs().size
            adminDao.clearAllLogs()
            all
        } else {
            val cutoff = System.currentTimeMillis() - daysToKeep * 86_400_000L
            adminDao.deleteLogsOlderThan(cutoff)
        }
        recordAudit(auth.admin, "PURGE_LOGS", "system_logs", "پاک‌سازی $deleted لاگ قدیمی")
        return ApiResult.Success(deleted)
    }

    suspend fun updateSystemSettings(
        ctx: AdminMutationContext,
        settings: SystemSettingsEntity
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.SETTINGS, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val clean = settings.copy(
            id = 1,
            systemName = LogSanitizer.sanitizeUserInput(settings.systemName, 60).ifBlank { "ربات ساز مارگو" },
            panelTitle = LogSanitizer.sanitizeUserInput(settings.panelTitle, 80).ifBlank { "پنل مدیریت جامع مارگو" },
            publicAnnouncement = LogSanitizer.sanitizeUserInput(settings.publicAnnouncement, 300),
            welcomeMessage = LogSanitizer.sanitizeUserInput(settings.welcomeMessage, 300),
            systemVersion = LogSanitizer.sanitizeUserInput(settings.systemVersion, 24).ifBlank { "3.5.0" },
            defaultUserLimit = settings.defaultUserLimit.coerceAtLeast(1),
            defaultBotLimit = settings.defaultBotLimit.coerceAtLeast(1),
            defaultRateLimitPerMin = settings.defaultRateLimitPerMin.coerceAtLeast(1),
            updatedAt = System.currentTimeMillis()
        )
        adminDao.upsertSettings(clean)
        recordAudit(auth.admin, "UPDATE_SETTINGS", "system_settings", "حالت تعمیرات=${clean.maintenanceMode} | سقف ربات=${clean.defaultBotLimit}")
        return ApiResult.Success(Unit)
    }

    suspend fun checkDatabaseHealth(bots: List<DeployedBotEntity>): DatabaseHealthReport {
        val creds = credentialsStore.credentialsFlow.first()
        var cfKv = 0
        var cfWorkers = 0
        if (creds.isVerified && creds.apiToken.isNotBlank() && creds.accountId.isNotBlank()) {
            (botRepository.cloudflareApi.listKvNamespaces(creds.apiToken, creds.accountId) as? ApiResult.Success)?.let {
                cfKv = it.data.size
            }
            (botRepository.cloudflareApi.listWorkers(creds.apiToken, creds.accountId) as? ApiResult.Success)?.let {
                cfWorkers = it.data.size
            }
        }
        val users = adminDao.getAllUsers()
        val templates = adminDao.getAllTemplateConfigs()
        val logs = adminDao.getAllLogs()
        val msgs = adminDao.getAllMessages()
        val notifs = adminDao.getAllNotifications()

        val issues = mutableListOf<String>()
        if (templates.size < BotTemplateCatalog.allTemplates.size) {
            issues += "تعداد قالب‌های همگام‌سازی‌شده کمتر از ۱۵ است."
        }
        val missingKv = bots.count { it.isActive && it.kvNamespaceId.isBlank() }
        if (missingKv > 0) {
            issues += "$missingKv ربات فعال بدون شناسه KV شناسایی شد."
        }
        return DatabaseHealthReport(
            roomBotsCount = bots.size,
            roomUsersCount = users.size,
            roomTemplatesCount = templates.size,
            roomLogsCount = logs.size,
            roomMessagesCount = msgs.size,
            roomNotificationsCount = notifs.size,
            cfKvNamespacesCount = cfKv,
            cfWorkersCount = cfWorkers,
            integrityOk = issues.isEmpty(),
            issues = issues,
            checkedAt = System.currentTimeMillis()
        )
    }

    suspend fun createBackup(
        ctx: AdminMutationContext,
        title: String,
        bots: List<DeployedBotEntity>
    ): ApiResult<BackupSnapshotEntity> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.DATABASE, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val snap = AdminReportingAndBackup.createBackupSnapshot(title, auth.admin.username, adminDao, bots)
        recordAudit(auth.admin, "CREATE_BACKUP", snap.id, "حجم ${snap.sizeBytes} بایت")
        addNotification("BACKUP_DONE", "پشتیبان‌گیری تکمیل شد", "نسخه پشتیبان «${snap.title}» با موفقیت ذخیره شد.", "INFO", snap.id)
        return ApiResult.Success(snap)
    }

    suspend fun restoreBackup(ctx: AdminMutationContext, payloadJson: String): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.DATABASE, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val res = AdminReportingAndBackup.validateAndRestoreBackup(payloadJson, adminDao)
        return res.fold(
            onSuccess = { msg ->
                recordAudit(auth.admin, "RESTORE_BACKUP", "database", msg)
                addNotification("BACKUP_DONE", "بازیابی اطلاعات انجام شد", msg, "WARN")
                ApiResult.Success(msg)
            },
            onFailure = { err ->
                ApiResult.Error(err.localizedMessage ?: "فایل پشتیبان نامعتبر است.")
            }
        )
    }

    suspend fun deleteBackup(ctx: AdminMutationContext, backupId: String): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.DATABASE, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        adminDao.deleteBackup(backupId)
        recordAudit(auth.admin, "DELETE_BACKUP", backupId, "حذف نسخه پشتیبان")
        return ApiResult.Success(Unit)
    }

    suspend fun markNotificationRead(id: String) = adminDao.markNotificationRead(id)
    suspend fun markAllNotificationsRead() = adminDao.markAllNotificationsRead()
    suspend fun deleteNotification(id: String) = adminDao.deleteNotification(id)

    suspend fun recordLog(
        category: String,
        severity: String,
        botId: String,
        botName: String,
        userId: String,
        source: String,
        message: String,
        detail: String = ""
    ) {
        adminDao.insertLog(
            SystemLogEntity(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                category = category,
                severity = severity,
                botId = botId,
                botName = botName,
                userId = userId,
                source = source,
                message = LogSanitizer.sanitizeLogText(message),
                detail = LogSanitizer.sanitizeLogText(detail),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun addNotification(
        type: String,
        title: String,
        message: String,
        severity: String,
        relatedId: String = ""
    ) {
        adminDao.insertNotification(
            SystemNotificationEntity(
                id = "ntf_${UUID.randomUUID().toString().take(8)}",
                type = type,
                title = title,
                message = LogSanitizer.sanitizeLogText(message),
                severity = severity,
                relatedId = relatedId
            )
        )
    }

    private suspend fun recordAudit(admin: AdminAccountEntity, action: String, target: String, detail: String) {
        adminDao.insertAudit(
            AdminAuditEntity(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                adminId = admin.id,
                adminName = admin.displayName,
                action = action,
                target = target,
                detail = LogSanitizer.sanitizeLogText(detail)
            )
        )
    }

    private fun dateKeyOf(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts))
}
