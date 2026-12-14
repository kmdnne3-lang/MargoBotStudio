package com.example.data.repository

import com.example.data.local.AdminAuditEntity
import com.example.data.local.AdminDao
import com.example.data.local.DeployedBotEntity
import com.example.data.local.SystemLogEntity
import com.example.data.local.SystemNotificationEntity
import com.example.data.local.TemplateBackupEntity
import com.example.data.local.TemplateChangeHistoryEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.local.TemplateModuleRecordEntity
import com.example.data.security.LogSanitizer
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.AdminMutationContext
import com.example.domain.model.AdminSection
import com.example.domain.model.ApiResult
import com.example.domain.model.GeneratedReport
import com.example.domain.model.GroupGuardState
import com.example.domain.model.LiveRateSnapshot
import com.example.domain.model.MediaRequestItem
import com.example.domain.model.MusicSearchItem
import com.example.domain.model.QuizLeaderboardEntry
import com.example.domain.model.ReferralRecord
import com.example.domain.model.ReportType
import com.example.domain.model.TemplateRegistry
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.domain.model.TimeSeriesPoint
import com.example.domain.model.WorldWarAlliance
import com.example.domain.model.WorldWarPlayer
import kotlinx.coroutines.Dispatchers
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

class TemplateWorkspaceRepository(
    private val adminDao: AdminDao,
    private val botRepository: BotRepository,
    private val guard: AdminGuard
) {
    private val probeHttp = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun loadWorkspace(
        templateId: String,
        allBots: List<DeployedBotEntity>,
        selectedBotId: String? = null
    ): TemplateWorkspaceSnapshot {
        val spec = TemplateRegistry.specFor(templateId)
        val tpl = BotTemplateCatalog.findById(templateId)
        val config = adminDao.getTemplateConfig(templateId) ?: TemplateConfigEntity(
            templateId = tpl.id,
            customTitle = tpl.titleFa,
            customDescription = tpl.descriptionFa,
            categoryName = tpl.category.name,
            iconKey = tpl.id
        ).also { adminDao.upsertTemplateConfig(it) }

        val tplBots = allBots.filter { it.templateId == templateId }
        val activeSelectedBotId = selectedBotId?.takeIf { id -> tplBots.any { it.id == id } }
        val scopedBots = if (activeSelectedBotId != null) tplBots.filter { it.id == activeSelectedBotId } else tplBots

        val users = adminDao.getAllUsers().filter { u ->
            val ids = u.sourceBotIdsCsv.split(",").toSet()
            tplBots.any { it.id in ids }
        }
        val logs = adminDao.getAllLogs().filter { l ->
            tplBots.any { it.id == l.botId } || l.source.contains(templateId, ignoreCase = true)
        }
        val messages = adminDao.getAllMessages().filter { m ->
            m.title.contains(tpl.titleFa) || m.targetSummary.contains(templateId)
        }
        val records = adminDao.getTemplateRecords(templateId)
        val changeHistory = adminDao.getTemplateChangeHistory(templateId)
        val backups = adminDao.getTemplateBackups(templateId)
        val snapshots = adminDao.getAllSnapshots().takeLast(14).map {
            TimeSeriesPoint(it.dateKey.takeLast(5), it.requestsCount, it.messagesCount, it.errorsCount)
        }.ifEmpty {
            listOf(TimeSeriesPoint(SimpleDateFormat("MM-dd", Locale.US).format(Date()), tplBots.size, messages.sumOf { it.sentCount }, logs.count { it.severity == "ERROR" }))
        }

        val kvKeyCounts = linkedMapOf<String, Int>()
        val storeProducts = mutableListOf<com.example.domain.model.BotStoreProduct>()
        val storeOrders = mutableListOf<com.example.domain.model.BotStoreOrder>()
        val aiPlans = mutableListOf<com.example.domain.model.BotAiPlan>()
        val aiOrders = mutableListOf<com.example.domain.model.BotAiOrder>()
        val aiUsers = mutableListOf<com.example.domain.model.BotAiUserSummary>()
        val tickets = mutableListOf<com.example.domain.model.BotSupportTicket>()
        val autoRules = linkedMapOf<String, String>()
        val broadcastUsers = mutableListOf<com.example.domain.model.BotBroadcastUser>()
        val uploadedFiles = mutableListOf<com.example.domain.model.BotUploadedFile>()
        val worldWarPlayers = mutableListOf<WorldWarPlayer>()
        val worldWarAlliances = mutableListOf<WorldWarAlliance>()
        val referrals = mutableListOf<ReferralRecord>()
        val quizScores = mutableListOf<QuizLeaderboardEntry>()
        var anonQueueSize = 0
        var anonActivePairs = 0
        var anonProfilesCount = 0
        val groupStates = mutableListOf<GroupGuardState>()
        var groupWarningsCount = 0
        var tempMailActiveBoxes = 0
        val mediaRequests = mutableListOf<MediaRequestItem>()
        val musicResults = mutableListOf<MusicSearchItem>()
        val liveRates = mutableListOf<LiveRateSnapshot>()

        for (b in scopedBots.take(5)) {
            if (b.kvNamespaceId.isBlank()) continue
            val keys = (botRepository.listKvKeys(b.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
            kvKeyCounts[b.id] = keys.size

            // Always read bc_users if present
            (botRepository.loadBroadcastUsers(b.kvNamespaceId) as? ApiResult.Success)?.data?.let {
                broadcastUsers += it
            }

            when (templateId) {
                "force_join_referral" -> {
                    for (k in keys.filter { it.startsWith("refs_") }.take(30)) {
                        val raw = (botRepository.readKvValue(b.kvNamespaceId, k) as? ApiResult.Success)?.data?.value ?: continue
                        val count = raw.trim().toIntOrNull() ?: 0
                        val uid = k.removePrefix("refs_")
                        referrals += ReferralRecord(uid, count, count * 10, if (count > 25) "نیازمند بررسی" else "عادی", b.id)
                    }
                }
                "world_war" -> {
                    val worldRaw = (botRepository.readKvValue(b.kvNamespaceId, "ww_world") as? ApiResult.Success)?.data?.value
                    if (!worldRaw.isNullOrBlank()) {
                        runCatching {
                            val arr = JSONArray(worldRaw)
                            for (i in 0 until arr.length()) {
                                val o = arr.optJSONObject(i) ?: continue
                                worldWarPlayers += WorldWarPlayer(
                                    userId = o.optString("userId"),
                                    name = o.optString("name", "فرمانده"),
                                    country = o.optString("country", "نامشخص"),
                                    flag = o.optString("flag", "🏳️"),
                                    coins = o.optLong("coins", 0L),
                                    oil = o.optLong("oil", 0L),
                                    steel = o.optLong("steel", 0L),
                                    soldiers = o.optInt("soldiers", 0),
                                    tanks = o.optInt("tanks", 0),
                                    jets = o.optInt("jets", 0),
                                    airDefense = o.optInt("airDefense", 0),
                                    missiles = o.optInt("missiles", 0),
                                    power = o.optLong("power", 0L),
                                    wins = o.optInt("wins", 0),
                                    losses = o.optInt("losses", 0),
                                    alliance = o.optString("alliance", ""),
                                    botId = b.id
                                )
                            }
                        }
                    }
                    val allRaw = (botRepository.readKvValue(b.kvNamespaceId, "ww_alliances") as? ApiResult.Success)?.data?.value
                    if (!allRaw.isNullOrBlank()) {
                        runCatching {
                            val obj = JSONObject(allRaw)
                            obj.keys().forEach { k ->
                                val aObj = obj.optJSONObject(k) ?: JSONObject()
                                val mems = aObj.optJSONArray("members")?.length() ?: 1
                                worldWarAlliances += WorldWarAlliance(
                                    name = k,
                                    leaderId = aObj.optString("leaderId"),
                                    memberCount = mems,
                                    totalPower = worldWarPlayers.filter { it.alliance == k }.sumOf { it.power },
                                    botId = b.id
                                )
                            }
                        }
                    }
                }
                "media_info" -> {
                    for (k in keys.filter { it.startsWith("media_res_") }.take(20)) {
                        val raw = (botRepository.readKvValue(b.kvNamespaceId, k) as? ApiResult.Success)?.data?.value ?: continue
                        runCatching {
                            val o = JSONObject(raw)
                            mediaRequests += MediaRequestItem(
                                userId = k.removePrefix("media_res_"),
                                url = o.optString("url"),
                                title = o.optString("title", "رسانه"),
                                videoUrl = o.optString("videoUrl"),
                                audioUrl = o.optString("audioUrl"),
                                botId = b.id
                            )
                        }
                    }
                }
                "channel_broadcaster" -> {
                    (botRepository.loadAutoRules(b.kvNamespaceId) as? ApiResult.Success)?.data?.let {
                        autoRules.putAll(it)
                    }
                }
                "entertainment_quiz" -> {
                    val boardRaw = (botRepository.readKvValue(b.kvNamespaceId, "quiz_board") as? ApiResult.Success)?.data?.value
                    if (!boardRaw.isNullOrBlank()) {
                        runCatching {
                            val obj = JSONObject(boardRaw)
                            obj.keys().forEach { uid ->
                                quizScores += QuizLeaderboardEntry(uid, obj.optInt(uid, 0), b.id)
                            }
                        }
                    }
                }
                "file_uploader" -> {
                    (botRepository.loadUploadedFiles(b.kvNamespaceId) as? ApiResult.Success)?.data?.let {
                        uploadedFiles += it
                    }
                }
                "temp_mail" -> {
                    tempMailActiveBoxes += keys.count { it.startsWith("mail_") }
                }
                "music_finder" -> {
                    for (k in keys.filter { it.startsWith("music_res_") }.take(15)) {
                        val raw = (botRepository.readKvValue(b.kvNamespaceId, k) as? ApiResult.Success)?.data?.value ?: continue
                        runCatching {
                            val arr = JSONArray(raw)
                            for (i in 0 until arr.length()) {
                                val o = arr.optJSONObject(i) ?: continue
                                musicResults += MusicSearchItem(
                                    userId = k.removePrefix("music_res_"),
                                    title = o.optString("title"),
                                    artist = o.optString("artist"),
                                    album = o.optString("album"),
                                    source = o.optString("source", "Deezer/iTunes"),
                                    previewUrl = o.optString("preview"),
                                    botId = b.id
                                )
                            }
                        }
                    }
                }
                "ai_assistant" -> {
                    (botRepository.loadAiPlans(b.kvNamespaceId) as? ApiResult.Success)?.data?.let { aiPlans += it }
                    (botRepository.loadAiOrders(b.kvNamespaceId) as? ApiResult.Success)?.data?.let { aiOrders += it }
                    (botRepository.loadAiUsers(b.kvNamespaceId) as? ApiResult.Success)?.data?.let { aiUsers += it }
                }
                "anon_chat" -> {
                    val qRaw = (botRepository.readKvValue(b.kvNamespaceId, "anon_queue") as? ApiResult.Success)?.data?.value
                    if (!qRaw.isNullOrBlank()) {
                        runCatching { anonQueueSize += JSONArray(qRaw).length() }
                    }
                    anonActivePairs += keys.count { it.startsWith("pair_") } / 2
                    anonProfilesCount += keys.count { it.startsWith("prof_") }
                }
                "group_guard" -> {
                    for (k in keys.filter { it.startsWith("settings_") }.take(25)) {
                        val raw = (botRepository.readKvValue(b.kvNamespaceId, k) as? ApiResult.Success)?.data?.value ?: continue
                        runCatching {
                            val o = JSONObject(raw)
                            groupStates += GroupGuardState(
                                chatId = k.removePrefix("settings_"),
                                botId = b.id,
                                botName = b.displayName,
                                lockLink = o.optBoolean("lockLink", true),
                                lockFlood = o.optBoolean("lockFlood", true),
                                deletedCount = o.optInt("deletedCount", 0)
                            )
                        }
                    }
                    groupWarningsCount += keys.count { it.startsWith("warn_") }
                }
                "store_panel" -> {
                    (botRepository.loadStoreProducts(b.kvNamespaceId) as? ApiResult.Success)?.data?.let { storeProducts += it }
                    (botRepository.loadStoreOrders(b.kvNamespaceId) as? ApiResult.Success)?.data?.let { storeOrders += it }
                }
                "support_ticket" -> {
                    (botRepository.loadSupportTickets(b.kvNamespaceId) as? ApiResult.Success)?.data?.let { tickets += it }
                }
            }
        }

        if (templateId == "currency_crypto") {
            val usdFallback = scopedBots.firstOrNull()?.extraConfigJson?.let {
                runCatching { JSONObject(it).optString("TOMAN_USD_FALLBACK", "70000").toLongOrNull() }.getOrNull()
            } ?: 70000L
            liveRates += fetchLiveMarketRates(usdFallback)
        }

        return TemplateWorkspaceSnapshot(
            spec = spec,
            config = config,
            selectedBotId = activeSelectedBotId,
            bots = tplBots,
            users = users,
            logs = logs,
            messages = messages,
            moduleRecords = records,
            changeHistory = changeHistory,
            backups = backups,
            seriesPoints = snapshots,
            kvKeyCounts = kvKeyCounts,
            storeProducts = storeProducts,
            storeOrders = storeOrders,
            aiPlans = aiPlans.distinctBy { it.id },
            aiOrders = aiOrders,
            aiUsers = aiUsers,
            tickets = tickets,
            autoRules = autoRules,
            broadcastUsers = broadcastUsers.distinctBy { "${it.platform}_${it.chatId}" },
            uploadedFiles = uploadedFiles,
            worldWarPlayers = worldWarPlayers.sortedByDescending { it.power },
            worldWarAlliances = worldWarAlliances,
            referrals = referrals.sortedByDescending { it.referralCount },
            quizScores = quizScores.sortedByDescending { it.score },
            anonQueueSize = anonQueueSize,
            anonActivePairs = anonActivePairs,
            anonProfilesCount = anonProfilesCount,
            groupGuardStates = groupStates,
            groupWarningsCount = groupWarningsCount,
            tempMailActiveBoxes = tempMailActiveBoxes,
            mediaRequests = mediaRequests,
            musicResults = musicResults,
            liveRates = liveRates,
            lastSyncedAt = System.currentTimeMillis()
        )
    }

    private suspend fun fetchLiveMarketRates(usdToman: Long): List<LiveRateSnapshot> = withContext(Dispatchers.IO) {
        val results = mutableListOf<LiveRateSnapshot>()
        results += LiveRateSnapshot("USD", 1.0, usdToman, "نرخ مرجع")
        runCatching {
            val req = Request.Builder().url("https://api.coinbase.com/v2/prices/BTC-USD/spot").get().build()
            probeHttp.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val amt = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data")?.optString("amount")?.toDoubleOrNull()
                    if (amt != null) results += LiveRateSnapshot("BTC", amt, (amt * usdToman).toLong(), "Coinbase")
                }
            }
        }
        runCatching {
            val req = Request.Builder().url("https://api.coinbase.com/v2/prices/ETH-USD/spot").get().build()
            probeHttp.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val amt = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data")?.optString("amount")?.toDoubleOrNull()
                    if (amt != null) results += LiveRateSnapshot("ETH", amt, (amt * usdToman).toLong(), "Coinbase")
                }
            }
        }
        results
    }

    suspend fun saveModuleRecord(
        ctx: AdminMutationContext,
        templateId: String,
        botId: String,
        existingId: String?,
        recordType: String,
        title: String,
        subtitle: String,
        payloadJson: String,
        isEnabled: Boolean = true
    ): ApiResult<TemplateModuleRecordEntity> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val spec = TemplateRegistry.specFor(templateId)
        val cleanTitle = LogSanitizer.sanitizeUserInput(title, 120)
        if (cleanTitle.isBlank()) return ApiResult.Error("عنوان رکورد نمی‌تواند خالی باشد.")
        val cleanSub = LogSanitizer.sanitizeUserInput(subtitle, 300)
        val existing = existingId?.let { adminDao.getTemplateRecordById(it) }
        val now = System.currentTimeMillis()
        val entity = TemplateModuleRecordEntity(
            id = existing?.id ?: "tr_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            namespacePrefix = spec.namespacePrefix,
            botId = botId,
            recordType = recordType,
            title = cleanTitle,
            subtitle = cleanSub,
            payloadJson = payloadJson,
            isEnabled = isEnabled,
            sortOrder = existing?.sortOrder ?: 0,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        adminDao.upsertTemplateRecord(entity)
        recordTemplateChange(
            templateId = templateId,
            botId = botId,
            adminId = auth.admin.id,
            adminName = auth.admin.displayName,
            fieldName = "$recordType:$cleanTitle",
            oldValue = existing?.let { "${it.title} (${it.subtitle})" } ?: "-",
            newValue = "$cleanTitle ($cleanSub)"
        )
        return ApiResult.Success(entity)
    }

    suspend fun deleteModuleRecord(
        ctx: AdminMutationContext,
        templateId: String,
        recordId: String
    ): ApiResult<Unit> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val cur = adminDao.getTemplateRecordById(recordId) ?: return ApiResult.Error("رکورد یافت نشد.", 404)
        adminDao.deleteTemplateRecord(recordId)
        recordTemplateChange(templateId, cur.botId, auth.admin.id, auth.admin.displayName, "DELETE_${cur.recordType}", cur.title, "حذف شد")
        return ApiResult.Success(Unit)
    }

    suspend fun applyExtraConfigToTemplateBots(
        ctx: AdminMutationContext,
        templateId: String,
        targetBotId: String?,
        allBots: List<DeployedBotEntity>,
        updates: Map<String, String>
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val targets = allBots.filter { it.templateId == templateId && (targetBotId == null || it.id == targetBotId) }
        val curCfg = adminDao.getTemplateConfig(templateId)
        if (curCfg != null) {
            val defaultsObj = runCatching { JSONObject(curCfg.customDefaultsJson) }.getOrDefault(JSONObject())
            updates.forEach { (k, v) -> defaultsObj.put(k, v) }
            val nextJson = defaultsObj.toString()
            adminDao.upsertTemplateConfig(curCfg.copy(customDefaultsJson = nextJson, updatedAt = System.currentTimeMillis()))
            recordTemplateChange(templateId, targetBotId.orEmpty(), auth.admin.id, auth.admin.displayName, "TEMPLATE_DEFAULTS", curCfg.customDefaultsJson.take(120), nextJson.take(120))
        }
        var applied = 0
        for (bot in targets) {
            val out = botRepository.updateBotExtraConfigAndRedeploy(bot, updates)
            if (out.success || out.bot != null) applied++
        }
        adminDao.insertNotification(
            SystemNotificationEntity(
                id = "ntf_${UUID.randomUUID().toString().take(8)}",
                type = "ADMIN_CHANGE",
                title = "تغییر تنظیمات قالب $templateId",
                message = "تنظیمات روی قالب و $applied ربات فعال اعمال شد.",
                severity = "INFO",
                relatedId = templateId
            )
        )
        return ApiResult.Success("تنظیمات قالب ذخیره و روی $applied ربات اعمال شد.")
    }

    suspend fun adjustWorldWarPlayerInKv(
        ctx: AdminMutationContext,
        bot: DeployedBotEntity,
        userId: String,
        coinsDelta: Long,
        oilDelta: Long,
        steelDelta: Long,
        banPlayer: Boolean
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        if (bot.kvNamespaceId.isBlank()) return ApiResult.Error("دیتابیس KV متصل نیست.")
        val rawRes = botRepository.readKvValue(bot.kvNamespaceId, "ww_world")
        if (rawRes is ApiResult.Error) return rawRes
        val arr = JSONArray((rawRes as ApiResult.Success).data.value)
        var updatedObj: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("userId") == userId) {
                o.put("coins", (o.optLong("coins") + coinsDelta).coerceAtLeast(0L))
                o.put("oil", (o.optLong("oil") + oilDelta).coerceAtLeast(0L))
                o.put("steel", (o.optLong("steel") + steelDelta).coerceAtLeast(0L))
                o.put("banned", banPlayer)
                updatedObj = o
                break
            }
        }
        if (updatedObj == null) return ApiResult.Error("بازیکن یافت نشد.")
        botRepository.writeKvValue(bot.kvNamespaceId, "ww_world", arr.toString())
        botRepository.writeKvValue(bot.kvNamespaceId, "ww_p_$userId", updatedObj.toString())
        recordTemplateChange("world_war", bot.id, auth.admin.id, auth.admin.displayName, "WW_PLAYER_$userId", "تنظیم منابع/وضعیت", "coinsΔ=$coinsDelta oilΔ=$oilDelta ban=$banPlayer")
        return ApiResult.Success("وضعیت فرمانده $userId در KV بروزرسانی شد.")
    }

    suspend fun adjustQuizScoreInKv(
        ctx: AdminMutationContext,
        bot: DeployedBotEntity,
        userId: String,
        scoreDelta: Int,
        reason: String
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        if (bot.kvNamespaceId.isBlank()) return ApiResult.Error("دیتابیس KV متصل نیست.")
        val curObj = when (val r = botRepository.readKvValue(bot.kvNamespaceId, "quiz_board")) {
            is ApiResult.Success -> runCatching { JSONObject(r.data.value) }.getOrNull() ?: JSONObject()
            is ApiResult.Error -> JSONObject()
        }
        val oldVal = curObj.optInt(userId, 0)
        val nextVal = (oldVal + scoreDelta).coerceAtLeast(0)
        curObj.put(userId, nextVal)
        botRepository.writeKvValue(bot.kvNamespaceId, "quiz_board", curObj.toString())
        recordTemplateChange("entertainment_quiz", bot.id, auth.admin.id, auth.admin.displayName, "QUIZ_SCORE_$userId", "$oldVal", "$nextVal ($reason)")
        return ApiResult.Success("امتیاز کاربر $userId از $oldVal به $nextVal تغییر یافت.")
    }

    suspend fun adjustReferralPointsInKv(
        ctx: AdminMutationContext,
        bot: DeployedBotEntity,
        referrerId: String,
        refsDelta: Int,
        reason: String
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        if (bot.kvNamespaceId.isBlank()) return ApiResult.Error("دیتابیس KV متصل نیست.")
        val key = "refs_$referrerId"
        val oldVal = (botRepository.readKvValue(bot.kvNamespaceId, key) as? ApiResult.Success)?.data?.value?.trim()?.toIntOrNull() ?: 0
        val nextVal = (oldVal + refsDelta).coerceAtLeast(0)
        botRepository.writeKvValue(bot.kvNamespaceId, key, nextVal.toString())
        recordTemplateChange("force_join_referral", bot.id, auth.admin.id, auth.admin.displayName, key, "$oldVal", "$nextVal ($reason)")
        return ApiResult.Success("تعداد زیرمجموعه $referrerId از $oldVal به $nextVal تغییر یافت.")
    }

    suspend fun clearKvKeySafely(
        ctx: AdminMutationContext,
        templateId: String,
        bot: DeployedBotEntity,
        kvKey: String
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        if (bot.kvNamespaceId.isBlank()) return ApiResult.Error("دیتابیس KV متصل نیست.")
        return when (val r = botRepository.deleteKvKey(bot.kvNamespaceId, kvKey)) {
            is ApiResult.Success -> {
                recordTemplateChange(templateId, bot.id, auth.admin.id, auth.admin.displayName, "KV_DELETE_$kvKey", "موجود", "پاک‌سازی شد")
                ApiResult.Success("کلید $kvKey پاک‌سازی شد.")
            }
            is ApiResult.Error -> r
        }
    }

    suspend fun createTemplateBackup(
        ctx: AdminMutationContext,
        templateId: String,
        versionLabel: String
    ): ApiResult<TemplateBackupEntity> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val spec = TemplateRegistry.specFor(templateId)
        val cfg = adminDao.getTemplateConfig(templateId)
        val recs = adminDao.getTemplateRecords(templateId)
        val root = JSONObject()
            .put("backupFormat", "MARGO_TPL_BACKUP_V1")
            .put("templateId", templateId)
            .put("namespacePrefix", spec.namespacePrefix)
            .put("createdAt", System.currentTimeMillis())
            .put("createdBy", auth.admin.displayName)
        if (cfg != null) {
            root.put(
                "config",
                JSONObject()
                    .put("customTitle", cfg.customTitle)
                    .put("customDescription", cfg.customDescription)
                    .put("version", cfg.version)
                    .put("usageLimit", cfg.usageLimit)
                    .put("isEnabled", cfg.isEnabled)
                    .put("isArchived", cfg.isArchived)
                    .put("customDefaultsJson", cfg.customDefaultsJson)
            )
        }
        val arr = JSONArray()
        recs.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("botId", r.botId)
                    .put("recordType", r.recordType)
                    .put("title", r.title)
                    .put("subtitle", r.subtitle)
                    .put("payloadJson", r.payloadJson)
                    .put("isEnabled", r.isEnabled)
            )
        }
        root.put("records", arr)
        val backup = TemplateBackupEntity(
            id = "tbkp_${UUID.randomUUID().toString().take(8)}",
            templateId = templateId,
            namespacePrefix = spec.namespacePrefix,
            versionLabel = LogSanitizer.sanitizeUserInput(versionLabel, 40).ifBlank { "v${cfg?.version ?: "1.0.0"}" },
            recordCount = recs.size,
            payloadJson = root.toString(2),
            createdBy = auth.admin.displayName
        )
        adminDao.upsertTemplateBackup(backup)
        recordTemplateChange(templateId, "", auth.admin.id, auth.admin.displayName, "BACKUP_CREATE", "-", backup.versionLabel)
        return ApiResult.Success(backup)
    }

    suspend fun restoreTemplateBackup(
        ctx: AdminMutationContext,
        templateId: String,
        backupId: String
    ): ApiResult<String> {
        val auth = when (val a = guard.authorize(ctx, AdminSection.TEMPLATES, true)) {
            is ApiResult.Error -> return a
            is ApiResult.Success -> a.data
        }
        val bkp = adminDao.getTemplateBackupById(backupId) ?: return ApiResult.Error("نسخه پشتیبان یافت نشد.", 404)
        val root = JSONObject(bkp.payloadJson)
        if (root.optString("backupFormat") != "MARGO_TPL_BACKUP_V1" || root.optString("templateId") != templateId) {
            return ApiResult.Error("ساختار بکاپ برای این قالب معتبر نیست.", 400)
        }
        root.optJSONObject("config")?.let { cObj ->
            val cur = adminDao.getTemplateConfig(templateId)
            if (cur != null) {
                adminDao.upsertTemplateConfig(
                    cur.copy(
                        customTitle = cObj.optString("customTitle", cur.customTitle),
                        customDescription = cObj.optString("customDescription", cur.customDescription),
                        version = cObj.optString("version", cur.version),
                        usageLimit = cObj.optInt("usageLimit", cur.usageLimit),
                        isEnabled = cObj.optBoolean("isEnabled", cur.isEnabled),
                        isArchived = cObj.optBoolean("isArchived", cur.isArchived),
                        customDefaultsJson = cObj.optString("customDefaultsJson", cur.customDefaultsJson),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        val arr = root.optJSONArray("records") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            adminDao.upsertTemplateRecord(
                TemplateModuleRecordEntity(
                    id = o.optString("id"),
                    templateId = templateId,
                    namespacePrefix = bkp.namespacePrefix,
                    botId = o.optString("botId"),
                    recordType = o.optString("recordType"),
                    title = o.optString("title"),
                    subtitle = o.optString("subtitle"),
                    payloadJson = o.optString("payloadJson", "{}"),
                    isEnabled = o.optBoolean("isEnabled", true)
                )
            )
        }
        recordTemplateChange(templateId, "", auth.admin.id, auth.admin.displayName, "BACKUP_RESTORE", "-", bkp.versionLabel)
        return ApiResult.Success("نسخه ${bkp.versionLabel} بازیابی شد (${arr.length()} رکورد).")
    }

    suspend fun generateTemplateReport(
        templateId: String,
        type: ReportType,
        snapshot: TemplateWorkspaceSnapshot
    ): GeneratedReport {
        val headers: List<String>
        val rows: List<List<String>>
        val summary: String
        when (type) {
            ReportType.USERS -> {
                headers = listOf("شناسه", "نام", "پلتفرم", "فعالیت", "اشتراک", "وضعیت")
                rows = snapshot.users.map { listOf(it.userId, it.displayName, it.platform, it.activityCount.toString(), it.subscriptionPlan, if (it.isBanned) "مسدود" else "فعال") }
                summary = "کاربران قالب ${snapshot.spec.managerTitleFa}: ${snapshot.users.size}"
            }
            ReportType.ERRORS -> {
                val errs = snapshot.logs.filter { it.severity in setOf("ERROR", "CRITICAL", "WARN") }
                headers = listOf("ربات", "شدت", "منبع", "پیام")
                rows = errs.map { listOf(it.botName, it.severity, it.source, it.message) }
                summary = "خطاهای ثبت‌شده برای این قالب: ${errs.size}"
            }
            ReportType.BOTS -> {
                headers = listOf("نام ربات", "ورکر", "پلتفرم", "وضعیت", "تعداد کلید KV")
                rows = snapshot.bots.map { b -> listOf(b.displayName, b.workerName, b.platform.labelFa, if (b.isActive) "فعال" else "متوقف", (snapshot.kvKeyCounts[b.id] ?: 0).toString()) }
                summary = "ربات‌های قالب ${snapshot.spec.managerTitleEn}: ${snapshot.bots.size}"
            }
            else -> {
                headers = listOf("نام فیلد / ماژول", "وضعیت / مقدار", "جزئیات")
                rows = listOf(
                    listOf("عنوان پنل", snapshot.spec.managerTitleEn, snapshot.spec.namespacePrefix),
                    listOf("تعداد ربات‌ها", snapshot.bots.size.toString(), "فعال: ${snapshot.bots.count { it.isActive }}"),
                    listOf("کاربران قالب", snapshot.users.size.toString(), "مسدود: ${snapshot.users.count { it.isBanned }}"),
                    listOf("رکوردهای اختصاصی", snapshot.moduleRecords.size.toString(), "تغییرات ثبت‌شده: ${snapshot.changeHistory.size}"),
                    listOf("خطاها", snapshot.logs.count { it.severity == "ERROR" }.toString(), "کل لاگ‌ها: ${snapshot.logs.size}")
                )
                summary = "${type.titleFa} برای ${snapshot.spec.managerTitleFa}"
            }
        }
        val csv = "\uFEFF" + headers.joinToString(",") { LogSanitizer.csvEscape(it) } + "\r\n" +
            rows.joinToString("\r\n") { row -> row.joinToString(",") { LogSanitizer.csvEscape(it) } }
        val jsonArr = JSONArray()
        rows.forEach { r ->
            val obj = JSONObject()
            headers.forEachIndexed { idx, h -> obj.put(h, r.getOrElse(idx) { "" }) }
            jsonArr.put(obj)
        }
        val json = JSONObject()
            .put("templateId", templateId)
            .put("namespace", snapshot.spec.namespacePrefix)
            .put("reportType", type.name)
            .put("summary", summary)
            .put("records", jsonArr)
            .toString(2)
        return GeneratedReport(type, System.currentTimeMillis(), headers, rows, summary, csv, json)
    }

    suspend fun probeUrlHealth(url: String): ApiResult<Pair<Int, Long>> = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (!clean.startsWith("http")) return@withContext ApiResult.Error("آدرس باید با http/https شروع شود")
        val t0 = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder().url(clean).get().build()
            probeHttp.newCall(req).execute().use { resp ->
                val ms = System.currentTimeMillis() - t0
                if (resp.isSuccessful) ApiResult.Success(resp.code to ms)
                else ApiResult.Error("HTTP ${resp.code}", resp.code)
            }
        }.getOrElse { ApiResult.Error(it.localizedMessage ?: "خطای شبکه") }
    }

    private suspend fun recordTemplateChange(
        templateId: String,
        botId: String,
        adminId: String,
        adminName: String,
        fieldName: String,
        oldValue: String,
        newValue: String
    ) {
        adminDao.insertTemplateChange(
            TemplateChangeHistoryEntity(
                id = "tchg_${UUID.randomUUID().toString().take(8)}",
                templateId = templateId,
                botId = botId,
                adminId = adminId,
                adminName = adminName,
                fieldName = fieldName,
                oldValue = LogSanitizer.sanitizeLogText(oldValue).take(200),
                newValue = LogSanitizer.sanitizeLogText(newValue).take(200)
            )
        )
        adminDao.insertAudit(
            AdminAuditEntity(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                adminId = adminId,
                adminName = adminName,
                action = "TPL_$fieldName",
                target = templateId,
                detail = "${oldValue.take(60)} -> ${newValue.take(60)}"
            )
        )
        adminDao.insertLog(
            SystemLogEntity(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                category = "ADMIN",
                severity = "INFO",
                botId = botId,
                botName = templateId,
                userId = adminId,
                source = "template_workspace",
                message = "تغییر در $templateId: $fieldName",
                detail = "${LogSanitizer.sanitizeLogText(oldValue)} -> ${LogSanitizer.sanitizeLogText(newValue)}"
            )
        )
    }
}
