package com.example.data.repository

import android.content.Context
import com.example.data.local.AdminDao
import com.example.data.local.BackupSnapshotEntity
import com.example.data.local.DeployedBotDao
import com.example.data.local.ManagedUserEntity
import com.example.data.local.SystemSettingsEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.security.LogSanitizer
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.GeneratedReport
import com.example.domain.model.ReportType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object AdminReportingAndBackup {
    private fun formatTime(ts: Long): String {
        if (ts <= 0L) return "-"
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(ts))
    }

    suspend fun generateReport(
        type: ReportType,
        adminDao: AdminDao,
        botDao: DeployedBotDao,
        botsListOverride: List<com.example.data.local.DeployedBotEntity>? = null
    ): GeneratedReport {
        val bots = botsListOverride ?: emptyList()
        val users = adminDao.getAllUsers()
        val templates = adminDao.getAllTemplateConfigs()
        val logs = adminDao.getAllLogs()
        val messages = adminDao.getAllMessages()
        val snapshots = adminDao.getAllSnapshots()
        val platforms = adminDao.getAllPlatformConfigs()

        val headers: List<String>
        val rows: List<List<String>>
        val summaryText: String

        when (type) {
            ReportType.DAILY, ReportType.WEEKLY, ReportType.MONTHLY -> {
                val limitDays = when (type) {
                    ReportType.DAILY -> 7
                    ReportType.WEEKLY -> 28
                    else -> 180
                }
                val slice = snapshots.takeLast(limitDays)
                headers = listOf("تاریخ", "درخواست‌ها", "پیام‌ها", "خطاها", "کاربران فعال")
                rows = slice.map {
                    listOf(it.dateKey, it.requestsCount.toString(), it.messagesCount.toString(), it.errorsCount.toString(), it.activeUsersCount.toString())
                }
                val totalReq = slice.sumOf { it.requestsCount }
                val totalMsg = slice.sumOf { it.messagesCount }
                val totalErr = slice.sumOf { it.errorsCount }
                summaryText = "${type.titleFa}: $totalReq درخواست | $totalMsg پیام | $totalErr خطا در ${slice.size} روز ثبت‌شده"
            }

            ReportType.USERS -> {
                headers = listOf("شناسه کاربر", "نام", "پلتفرم", "اشتراک", "تعداد فعالیت", "ربات‌ها", "وضعیت", "تاریخ عضویت")
                rows = users.map { u ->
                    listOf(
                        u.userId,
                        u.displayName,
                        u.platform,
                        u.subscriptionPlan,
                        u.activityCount.toString(),
                        u.botsBuiltCount.toString(),
                        if (u.isBanned) "مسدود" else "فعال",
                        formatTime(u.joinedAt)
                    )
                }
                summaryText = "کل کاربران: ${users.size} | فعال: ${users.count { !it.isBanned }} | مسدود: ${users.count { it.isBanned }}"
            }

            ReportType.BOTS -> {
                headers = listOf("شناسه", "نام ربات", "قالب", "پلتفرم", "ورکر", "وضعیت", "آخرین بروزرسانی")
                rows = bots.map { b ->
                    listOf(
                        b.id,
                        b.displayName,
                        b.templateId,
                        b.platform.labelFa,
                        b.workerName,
                        if (b.isActive) "فعال" else "متوقف",
                        formatTime(b.lastDeployedAt)
                    )
                }
                summaryText = "کل ربات‌ها: ${bots.size} | فعال: ${bots.count { it.isActive }} | غیرفعال: ${bots.count { !it.isActive }}"
            }

            ReportType.TEMPLATES -> {
                headers = listOf("شناسه قالب", "عنوان", "نسخه", "وضعیت", "محدودیت", "تعداد ربات")
                rows = BotTemplateCatalog.allTemplates.map { tpl ->
                    val cfg = templates.firstOrNull { it.templateId == tpl.id }
                    val count = bots.count { it.templateId == tpl.id }
                    listOf(
                        tpl.id,
                        cfg?.customTitle ?: tpl.titleFa,
                        cfg?.version ?: "1.0.0",
                        when {
                            cfg?.isArchived == true -> "آرشیو"
                            cfg?.isEnabled == false -> "غیرفعال"
                            else -> "فعال"
                        },
                        if ((cfg?.usageLimit ?: 0) == 0) "نامحدود" else cfg?.usageLimit.toString(),
                        count.toString()
                    )
                }
                summaryText = "تعداد کل قالب‌ها: ${BotTemplateCatalog.allTemplates.size} | فعال: ${rows.count { it[3] == "فعال" }}"
            }

            ReportType.ERRORS -> {
                val errLogs = logs.filter { it.severity in setOf("ERROR", "CRITICAL", "WARN") }
                headers = listOf("زمان", "دسته", "شدت", "ربات", "منبع", "پیام خطا")
                rows = errLogs.map { l ->
                    listOf(formatTime(l.createdAt), l.category, l.severity, l.botName.ifBlank { "-" }, l.source, l.message)
                }
                summaryText = "تعداد خطاها و هشدارها: ${errLogs.size} | بحرانی: ${errLogs.count { it.severity == "CRITICAL" }}"
            }

            ReportType.MESSAGES -> {
                headers = listOf("زمان", "هدف", "پلتفرم", "عنوان", "ارسال موفق", "ناموفق", "وضعیت")
                rows = messages.map { m ->
                    listOf(formatTime(m.createdAt), m.targetSummary, m.platform, m.title, m.sentCount.toString(), m.failedCount.toString(), m.status)
                }
                summaryText = "کل کمپین‌های پیام: ${messages.size} | مجموع موفق: ${messages.sumOf { it.sentCount }}"
            }

            ReportType.RESOURCES -> {
                headers = listOf("منبع / سرویس", "وضعیت", "تعداد / مقدار", "جزئیات")
                val tgInfo = platforms.firstOrNull { it.platformName == "TELEGRAM" }
                val rbInfo = platforms.firstOrNull { it.platformName == "RUBIKA" }
                rows = listOf(
                    listOf("Cloudflare Workers", if (bots.isNotEmpty()) "متصل" else "آماده", bots.size.toString(), "ورکرهای ثبت‌شده"),
                    listOf("Cloudflare KV", "فعال", bots.count { it.kvNamespaceId.isNotBlank() }.toString(), "فضاهای نام KV"),
                    listOf("Telegram API", tgInfo?.lastStatus ?: "بررسی نشده", (tgInfo?.requestCountToday ?: 0).toString(), "درخواست امروز"),
                    listOf("Rubika API", rbInfo?.lastStatus ?: "بررسی نشده", (rbInfo?.requestCountToday ?: 0).toString(), "درخواست امروز"),
                    listOf("Room Database", "سالم", "${bots.size + users.size + logs.size}", "کل رکوردهای محلی")
                )
                summaryText = "مصرف منابع سیستم برای ${bots.size} ربات و ${users.size} کاربر"
            }
        }

        val csv = buildCsv(headers, rows)
        val json = buildJson(type, summaryText, headers, rows)
        return GeneratedReport(
            type = type,
            generatedAt = System.currentTimeMillis(),
            headers = headers,
            rows = rows,
            summaryText = summaryText,
            csvContent = csv,
            jsonContent = json
        )
    }

    private fun buildCsv(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        // UTF-8 BOM for proper Persian rendering in Excel
        sb.append('\uFEFF')
        sb.append(headers.joinToString(",") { LogSanitizer.csvEscape(it) }).append("\r\n")
        for (row in rows) {
            sb.append(row.joinToString(",") { LogSanitizer.csvEscape(it) }).append("\r\n")
        }
        return sb.toString()
    }

    private fun buildJson(
        type: ReportType,
        summary: String,
        headers: List<String>,
        rows: List<List<String>>
    ): String {
        val root = JSONObject()
            .put("reportType", type.name)
            .put("title", type.titleFa)
            .put("generatedAt", System.currentTimeMillis())
            .put("summary", summary)
        val arr = JSONArray()
        for (row in rows) {
            val obj = JSONObject()
            headers.forEachIndexed { idx, h ->
                obj.put(h, LogSanitizer.sanitizeLogText(row.getOrElse(idx) { "" }))
            }
            arr.put(obj)
        }
        root.put("records", arr)
        return root.toString(2)
    }

    fun writeExportToCacheFile(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
        val file = File(dir, safeName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    suspend fun createBackupSnapshot(
        title: String,
        createdBy: String,
        adminDao: AdminDao,
        bots: List<com.example.data.local.DeployedBotEntity>
    ): BackupSnapshotEntity {
        val settings = adminDao.getSettings() ?: SystemSettingsEntity()
        val templates = adminDao.getAllTemplateConfigs()
        val users = adminDao.getAllUsers()
        val snapshots = adminDao.getAllSnapshots()
        val apis = adminDao.getAllExternalApis()

        val root = JSONObject()
            .put("backupFormat", "MARGO_BACKUP_V1")
            .put("createdAt", System.currentTimeMillis())
            .put("createdBy", createdBy)
            .put(
                "settings",
                JSONObject()
                    .put("systemName", settings.systemName)
                    .put("panelTitle", settings.panelTitle)
                    .put("logoKey", settings.logoKey)
                    .put("publicAnnouncement", settings.publicAnnouncement)
                    .put("welcomeMessage", settings.welcomeMessage)
                    .put("systemVersion", settings.systemVersion)
                    .put("language", settings.language)
                    .put("timezone", settings.timezone)
                    .put("allowRegistration", settings.allowRegistration)
                    .put("defaultUserLimit", settings.defaultUserLimit)
                    .put("defaultBotLimit", settings.defaultBotLimit)
                    .put("defaultRateLimitPerMin", settings.defaultRateLimitPerMin)
                    .put("maintenanceMode", settings.maintenanceMode)
                    .put("autoBackupEnabled", settings.autoBackupEnabled)
            )

        val tplArr = JSONArray()
        templates.forEach { t ->
            tplArr.put(
                JSONObject()
                    .put("templateId", t.templateId)
                    .put("customTitle", t.customTitle)
                    .put("customDescription", t.customDescription)
                    .put("categoryName", t.categoryName)
                    .put("iconKey", t.iconKey)
                    .put("isEnabled", t.isEnabled)
                    .put("isArchived", t.isArchived)
                    .put("usageLimit", t.usageLimit)
                    .put("version", t.version)
                    .put("customDefaultsJson", t.customDefaultsJson)
            )
        }
        root.put("templates", tplArr)

        val usrArr = JSONArray()
        users.forEach { u ->
            usrArr.put(
                JSONObject()
                    .put("userId", u.userId)
                    .put("displayName", u.displayName)
                    .put("platform", u.platform)
                    .put("sourceBotIdsCsv", u.sourceBotIdsCsv)
                    .put("activityCount", u.activityCount)
                    .put("botsBuiltCount", u.botsBuiltCount)
                    .put("maxBotsLimit", u.maxBotsLimit)
                    .put("maxDailyRequests", u.maxDailyRequests)
                    .put("subscriptionPlan", u.subscriptionPlan)
                    .put("subscriptionStartedAt", u.subscriptionStartedAt)
                    .put("subscriptionExpiresAt", u.subscriptionExpiresAt)
                    .put("roleLabel", u.roleLabel)
                    .put("isBanned", u.isBanned)
                    .put("joinedAt", u.joinedAt)
                    .put("lastActiveAt", u.lastActiveAt)
            )
        }
        root.put("users", usrArr)

        // Note: Bots metadata is backed up WITHOUT plaintext tokens in plain backup exports for security
        val botArr = JSONArray()
        bots.forEach { b ->
            botArr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("displayName", b.displayName)
                    .put("workerName", b.workerName)
                    .put("workerUrl", b.workerUrl)
                    .put("platform", b.platformName)
                    .put("templateId", b.templateId)
                    .put("kvNamespaceId", b.kvNamespaceId)
                    .put("isActive", b.isActive)
            )
        }
        root.put("botsMetadata", botArr)

        val apiArr = JSONArray()
        apis.forEach { a ->
            apiArr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("name", a.name)
                    .put("provider", a.provider)
                    .put("endpointUrl", a.endpointUrl)
                    .put("isEnabled", a.isEnabled)
                    .put("rateLimitPerMin", a.rateLimitPerMin)
            )
        }
        root.put("apisMetadata", apiArr)
        root.put("snapshotsCount", snapshots.size)

        val jsonStr = root.toString(2)
        val snapshot = BackupSnapshotEntity(
            id = "bkp_${UUID.randomUUID().toString().take(8)}",
            title = LogSanitizer.sanitizeUserInput(title, 80).ifBlank { "بکاپ ${formatTime(System.currentTimeMillis())}" },
            sizeBytes = jsonStr.toByteArray(Charsets.UTF_8).size.toLong(),
            recordCount = templates.size + users.size + bots.size,
            payloadJson = jsonStr,
            createdBy = createdBy,
            createdAt = System.currentTimeMillis()
        )
        adminDao.upsertBackup(snapshot)
        adminDao.upsertSettings(settings.copy(lastBackupAt = snapshot.createdAt))
        return snapshot
    }

    suspend fun validateAndRestoreBackup(
        payloadJson: String,
        adminDao: AdminDao
    ): Result<String> {
        return runCatching {
            val root = JSONObject(payloadJson)
            if (root.optString("backupFormat") != "MARGO_BACKUP_V1") {
                error("فرمت فایل پشتیبان معتبر نیست (انتظار MARGO_BACKUP_V1).")
            }

            val sObj = root.optJSONObject("settings")
            if (sObj != null) {
                val cur = adminDao.getSettings() ?: SystemSettingsEntity()
                adminDao.upsertSettings(
                    cur.copy(
                        systemName = LogSanitizer.sanitizeUserInput(sObj.optString("systemName", cur.systemName), 60).ifBlank { cur.systemName },
                        panelTitle = LogSanitizer.sanitizeUserInput(sObj.optString("panelTitle", cur.panelTitle), 80).ifBlank { cur.panelTitle },
                        logoKey = sObj.optString("logoKey", cur.logoKey),
                        publicAnnouncement = LogSanitizer.sanitizeUserInput(sObj.optString("publicAnnouncement"), 300),
                        welcomeMessage = LogSanitizer.sanitizeUserInput(sObj.optString("welcomeMessage", cur.welcomeMessage), 300),
                        systemVersion = LogSanitizer.sanitizeUserInput(sObj.optString("systemVersion", cur.systemVersion), 24),
                        language = sObj.optString("language", cur.language),
                        timezone = sObj.optString("timezone", cur.timezone),
                        allowRegistration = sObj.optBoolean("allowRegistration", cur.allowRegistration),
                        defaultUserLimit = sObj.optInt("defaultUserLimit", cur.defaultUserLimit),
                        defaultBotLimit = sObj.optInt("defaultBotLimit", cur.defaultBotLimit),
                        defaultRateLimitPerMin = sObj.optInt("defaultRateLimitPerMin", cur.defaultRateLimitPerMin),
                        maintenanceMode = sObj.optBoolean("maintenanceMode", cur.maintenanceMode),
                        autoBackupEnabled = sObj.optBoolean("autoBackupEnabled", cur.autoBackupEnabled),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }

            var restoredTemplates = 0
            val tplArr = root.optJSONArray("templates") ?: JSONArray()
            for (i in 0 until tplArr.length()) {
                val t = tplArr.optJSONObject(i) ?: continue
                val id = t.optString("templateId")
                if (id.isBlank()) continue
                adminDao.upsertTemplateConfig(
                    TemplateConfigEntity(
                        templateId = id,
                        customTitle = LogSanitizer.sanitizeUserInput(t.optString("customTitle", id), 120),
                        customDescription = LogSanitizer.sanitizeUserInput(t.optString("customDescription"), 500),
                        categoryName = t.optString("categoryName", "UTILITY"),
                        iconKey = t.optString("iconKey", id),
                        isEnabled = t.optBoolean("isEnabled", true),
                        isArchived = t.optBoolean("isArchived", false),
                        usageLimit = t.optInt("usageLimit", 0),
                        version = t.optString("version", "1.0.0"),
                        customDefaultsJson = t.optString("customDefaultsJson", "{}"),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                restoredTemplates++
            }

            var restoredUsers = 0
            val usrArr = root.optJSONArray("users") ?: JSONArray()
            for (i in 0 until usrArr.length()) {
                val u = usrArr.optJSONObject(i) ?: continue
                val uid = u.optString("userId")
                if (uid.isBlank()) continue
                adminDao.upsertUser(
                    ManagedUserEntity(
                        userId = uid,
                        displayName = LogSanitizer.sanitizeUserInput(u.optString("displayName", uid), 80),
                        platform = u.optString("platform", "RUBIKA"),
                        sourceBotIdsCsv = u.optString("sourceBotIdsCsv"),
                        activityCount = u.optInt("activityCount", 1),
                        botsBuiltCount = u.optInt("botsBuiltCount", 0),
                        maxBotsLimit = u.optInt("maxBotsLimit", 10),
                        maxDailyRequests = u.optInt("maxDailyRequests", 500),
                        subscriptionPlan = u.optString("subscriptionPlan", "رایگان"),
                        subscriptionStartedAt = u.optLong("subscriptionStartedAt", 0L),
                        subscriptionExpiresAt = u.optLong("subscriptionExpiresAt", 0L),
                        roleLabel = u.optString("roleLabel", "کاربر عادی"),
                        isBanned = u.optBoolean("isBanned", false),
                        joinedAt = u.optLong("joinedAt", System.currentTimeMillis()),
                        lastActiveAt = u.optLong("lastActiveAt", System.currentTimeMillis())
                    )
                )
                restoredUsers++
            }

            "بازیابی انجام شد ($restoredTemplates قالب و $restoredUsers کاربر)."
        }
    }
}
