package com.example.data.repository

import com.example.data.local.AdminAccountEntity
import com.example.data.local.AdminDao
import com.example.data.local.AdminSessionEntity
import com.example.data.local.DeployedBotDao
import com.example.data.security.LogSanitizer
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.AdminMutationContext
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminSection
import com.example.domain.model.ApiResult
import org.json.JSONArray
import org.json.JSONObject

data class AuthenticatedAdmin(
    val admin: AdminAccountEntity,
    val session: AdminSessionEntity
)

class AdminGuard(private val adminDao: AdminDao) {

    suspend fun authorize(
        ctx: AdminMutationContext?,
        requiredSection: AdminSection,
        isMutation: Boolean
    ): ApiResult<AuthenticatedAdmin> {
        if (ctx == null || ctx.sessionToken.isBlank()) {
            return ApiResult.Error("نشست مدیریتی معتبر نیست. لطفاً دوباره وارد پنل شوید.", 401)
        }
        val session = adminDao.getSession(ctx.sessionToken)
            ?: return ApiResult.Error("نشست یافت نشد یا منقضی شده است.", 401)

        if (session.isRevoked || System.currentTimeMillis() > session.expiresAt) {
            return ApiResult.Error("نشست منقضی شده است. لطفاً مجدداً وارد شوید.", 401)
        }

        if (isMutation && (ctx.csrfToken.isBlank() || ctx.csrfToken != session.csrfToken)) {
            return ApiResult.Error("توکن امنیتی CSRF نامعتبر است.", 403)
        }

        val admin = adminDao.getAdminById(session.adminId)
            ?: return ApiResult.Error("حساب مدیر یافت نشد.", 401)

        if (!admin.isActive) {
            return ApiResult.Error("حساب کاربری این مدیر غیرفعال شده است.", 403)
        }

        if (isMutation && admin.role.isReadOnly()) {
            return ApiResult.Error("حساب با نقش «فقط خواندنی» مجاز به تغییر اطلاعات نیست.", 403)
        }

        val allowed = admin.allowedSections()
        if (requiredSection != AdminSection.LOGOUT && !allowed.contains(requiredSection)) {
            return ApiResult.Error("عدم دسترسی به بخش «${requiredSection.titleFa}» برای نقش ${admin.role.labelFa}.", 403)
        }

        return ApiResult.Success(AuthenticatedAdmin(admin, session))
    }
}

/**
 * Structured server-style REST router implementing /api/admin/... endpoints
 * with mandatory Session Auth, CSRF check on mutations, RBAC permission verification,
 * sanitized logging, and standard JSON responses.
 */
class AdminApiRouter(
    private val adminDao: AdminDao,
    private val botDao: DeployedBotDao,
    private val guard: AdminGuard
) {
    suspend fun dispatch(
        method: String,
        path: String,
        ctx: AdminMutationContext?,
        bodyJson: String = "{}"
    ): Pair<Int, String> {
        val cleanPath = path.trim().substringBefore("?")
        val upperMethod = method.trim().uppercase()
        val isMutation = upperMethod in setOf("POST", "PUT", "PATCH", "DELETE")

        val requiredSection = when {
            cleanPath == "/api/admin/dashboard" -> AdminSection.DASHBOARD
            cleanPath.startsWith("/api/admin/templates") -> AdminSection.TEMPLATES
            cleanPath.startsWith("/api/admin/bots") -> AdminSection.BOTS
            cleanPath.startsWith("/api/admin/users") -> AdminSection.USERS
            cleanPath.startsWith("/api/admin/logs") -> AdminSection.LOGS
            cleanPath.startsWith("/api/admin/reports") -> AdminSection.REPORTS
            cleanPath.startsWith("/api/admin/telegram") -> AdminSection.TELEGRAM
            cleanPath.startsWith("/api/admin/rubika") -> AdminSection.RUBIKA
            cleanPath.startsWith("/api/admin/settings") -> AdminSection.SETTINGS
            cleanPath.startsWith("/api/admin/managers") -> AdminSection.ADMINS
            cleanPath.startsWith("/api/admin/notifications") -> AdminSection.NOTIFICATIONS
            cleanPath.startsWith("/api/admin/backup") -> AdminSection.DATABASE
            cleanPath.startsWith("/api/admin/monitoring") -> AdminSection.MONITORING
            else -> return 404 to errorJson(404, "Endpoint یافت نشد: $cleanPath")
        }

        val auth = when (val authRes = guard.authorize(ctx, requiredSection, isMutation)) {
            is ApiResult.Error -> {
                val code = if (authRes.code > 0) authRes.code else 403
                return code to errorJson(code, authRes.message)
            }
            is ApiResult.Success -> authRes.data
        }

        val reqBody = runCatching { JSONObject(bodyJson.ifBlank { "{}" }) }.getOrNull()
            ?: return 400 to errorJson(400, "ساختار JSON درخواست نامعتبر است.")

        return when {
            cleanPath == "/api/admin/dashboard" && upperMethod == "GET" -> {
                val bots = botDao.getByWorkerName("").let { _ ->
                    // Read current settings & logs summary
                    adminDao.getAllUsers()
                }
                val templates = adminDao.getAllTemplateConfigs()
                val logs = adminDao.getAllLogs()
                val data = JSONObject()
                    .put("templatesCount", templates.size.coerceAtLeast(BotTemplateCatalog.allTemplates.size))
                    .put("usersCount", bots.size)
                    .put("logsCount", logs.size)
                    .put("admin", auth.admin.username)
                200 to okJson(data)
            }

            cleanPath == "/api/admin/templates" && upperMethod == "GET" -> {
                val arr = JSONArray()
                adminDao.getAllTemplateConfigs().forEach { t ->
                    arr.put(
                        JSONObject()
                            .put("id", t.templateId)
                            .put("title", t.customTitle)
                            .put("version", t.version)
                            .put("isEnabled", t.isEnabled)
                            .put("isArchived", t.isArchived)
                            .put("usageLimit", t.usageLimit)
                    )
                }
                200 to okJson(JSONObject().put("templates", arr))
            }

            cleanPath.startsWith("/api/admin/templates/") -> {
                val tail = cleanPath.removePrefix("/api/admin/templates/")
                val parts = tail.split("/")
                val tplId = LogSanitizer.sanitizeUserInput(parts.firstOrNull().orEmpty(), 64)
                val sub = parts.getOrNull(1).orEmpty()
                val existing = adminDao.getTemplateConfig(tplId)
                    ?: return 404 to errorJson(404, "قالب یافت نشد.")
                if (sub == "records") {
                    if (upperMethod == "GET") {
                        val arr = JSONArray()
                        adminDao.getTemplateRecords(tplId).forEach { r ->
                            arr.put(JSONObject().put("id", r.id).put("type", r.recordType).put("title", r.title).put("enabled", r.isEnabled))
                        }
                        return 200 to okJson(JSONObject().put("records", arr))
                    } else {
                        val rec = com.example.data.local.TemplateModuleRecordEntity(
                            id = reqBody.optString("id").ifBlank { "tr_${java.util.UUID.randomUUID().toString().take(8)}" },
                            templateId = tplId,
                            namespacePrefix = com.example.domain.model.TemplateRegistry.specFor(tplId).namespacePrefix,
                            botId = reqBody.optString("botId"),
                            recordType = LogSanitizer.sanitizeUserInput(reqBody.optString("recordType", "ITEM"), 32),
                            title = LogSanitizer.sanitizeUserInput(reqBody.optString("title"), 120),
                            subtitle = LogSanitizer.sanitizeUserInput(reqBody.optString("subtitle"), 240),
                            payloadJson = reqBody.optString("payloadJson", "{}")
                        )
                        adminDao.upsertTemplateRecord(rec)
                        return 200 to okJson(JSONObject().put("saved", rec.id))
                    }
                }
                if (upperMethod == "GET") {
                    200 to okJson(
                        JSONObject()
                            .put("id", existing.templateId)
                            .put("title", existing.customTitle)
                            .put("description", existing.customDescription)
                            .put("version", existing.version)
                            .put("isEnabled", existing.isEnabled)
                            .put("isArchived", existing.isArchived)
                            .put("usageLimit", existing.usageLimit)
                    )
                } else {
                    val updated = existing.copy(
                        customTitle = LogSanitizer.sanitizeUserInput(reqBody.optString("title", existing.customTitle), 120).ifBlank { existing.customTitle },
                        customDescription = LogSanitizer.sanitizeUserInput(reqBody.optString("description", existing.customDescription), 500),
                        isEnabled = reqBody.optBoolean("isEnabled", existing.isEnabled),
                        isArchived = reqBody.optBoolean("isArchived", existing.isArchived),
                        usageLimit = reqBody.optInt("usageLimit", existing.usageLimit).coerceAtLeast(0),
                        version = LogSanitizer.sanitizeUserInput(reqBody.optString("version", existing.version), 24).ifBlank { existing.version },
                        updatedAt = System.currentTimeMillis()
                    )
                    adminDao.upsertTemplateConfig(updated)
                    200 to okJson(JSONObject().put("updated", tplId))
                }
            }

            cleanPath == "/api/admin/users" && upperMethod == "GET" -> {
                val arr = JSONArray()
                adminDao.getAllUsers().forEach { u ->
                    arr.put(
                        JSONObject()
                            .put("userId", u.userId)
                            .put("displayName", u.displayName)
                            .put("platform", u.platform)
                            .put("isBanned", u.isBanned)
                            .put("subscriptionPlan", u.subscriptionPlan)
                            .put("activityCount", u.activityCount)
                    )
                }
                200 to okJson(JSONObject().put("users", arr))
            }

            cleanPath.startsWith("/api/admin/users/") -> {
                val uid = LogSanitizer.sanitizeUserInput(cleanPath.removePrefix("/api/admin/users/"), 80)
                val user = adminDao.getUser(uid) ?: return 404 to errorJson(404, "کاربر یافت نشد.")
                if (upperMethod == "GET") {
                    200 to okJson(JSONObject().put("userId", user.userId).put("isBanned", user.isBanned).put("plan", user.subscriptionPlan))
                } else {
                    val updated = user.copy(
                        isBanned = reqBody.optBoolean("isBanned", user.isBanned),
                        maxBotsLimit = reqBody.optInt("maxBotsLimit", user.maxBotsLimit).coerceIn(0, 500)
                    )
                    adminDao.upsertUser(updated)
                    200 to okJson(JSONObject().put("updated", uid))
                }
            }

            cleanPath == "/api/admin/logs" && upperMethod == "GET" -> {
                val arr = JSONArray()
                adminDao.getAllLogs().take(100).forEach { l ->
                    arr.put(
                        JSONObject()
                            .put("id", l.id)
                            .put("category", l.category)
                            .put("severity", l.severity)
                            .put("message", LogSanitizer.sanitizeLogText(l.message))
                            .put("createdAt", l.createdAt)
                    )
                }
                200 to okJson(JSONObject().put("logs", arr))
            }

            cleanPath == "/api/admin/settings" -> {
                val cur = adminDao.getSettings() ?: return 500 to errorJson(500, "تنظیمات یافت نشد.")
                if (upperMethod == "GET") {
                    200 to okJson(
                        JSONObject()
                            .put("systemName", cur.systemName)
                            .put("panelTitle", cur.panelTitle)
                            .put("maintenanceMode", cur.maintenanceMode)
                            .put("systemVersion", cur.systemVersion)
                    )
                } else {
                    val next = cur.copy(
                        systemName = LogSanitizer.sanitizeUserInput(reqBody.optString("systemName", cur.systemName), 60).ifBlank { cur.systemName },
                        maintenanceMode = reqBody.optBoolean("maintenanceMode", cur.maintenanceMode),
                        updatedAt = System.currentTimeMillis()
                    )
                    adminDao.upsertSettings(next)
                    200 to okJson(JSONObject().put("updated", true))
                }
            }

            cleanPath == "/api/admin/managers" && upperMethod == "GET" -> {
                val arr = JSONArray()
                adminDao.getAllAdmins().forEach { a ->
                    // NEVER expose passwordHash or passwordSalt!
                    arr.put(
                        JSONObject()
                            .put("id", a.id)
                            .put("username", a.username)
                            .put("displayName", a.displayName)
                            .put("role", a.roleName)
                            .put("isActive", a.isActive)
                    )
                }
                200 to okJson(JSONObject().put("managers", arr))
            }

            cleanPath == "/api/admin/notifications" && upperMethod == "GET" -> {
                val arr = JSONArray()
                adminDao.getAllNotifications().take(50).forEach { n ->
                    arr.put(JSONObject().put("id", n.id).put("title", n.title).put("isRead", n.isRead))
                }
                200 to okJson(JSONObject().put("notifications", arr))
            }

            cleanPath == "/api/admin/monitoring" && upperMethod == "GET" -> {
                val platforms = adminDao.getAllPlatformConfigs()
                val arr = JSONArray()
                platforms.forEach { p ->
                    arr.put(JSONObject().put("platform", p.platformName).put("connected", p.isConnected).put("status", p.lastStatus))
                }
                200 to okJson(JSONObject().put("platforms", arr))
            }

            else -> 200 to okJson(JSONObject().put("endpoint", cleanPath).put("role", auth.admin.roleName))
        }
    }

    private fun okJson(data: JSONObject): String = JSONObject()
        .put("ok", true)
        .put("code", 200)
        .put("data", data)
        .toString()

    private fun errorJson(code: Int, message: String): String = JSONObject()
        .put("ok", false)
        .put("code", code)
        .put("error", message)
        .toString()
}
