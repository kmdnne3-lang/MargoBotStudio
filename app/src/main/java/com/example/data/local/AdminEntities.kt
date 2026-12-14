package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminSection

@Entity(tableName = "template_configs")
data class TemplateConfigEntity(
    @PrimaryKey val templateId: String,
    val customTitle: String,
    val customDescription: String,
    val categoryName: String = "UTILITY",
    val iconKey: String,
    val isEnabled: Boolean = true,
    val isArchived: Boolean = false,
    val usageLimit: Int = 0, // 0 = unlimited
    val version: String = "1.0.0",
    val customDefaultsJson: String = "{}",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "managed_users")
data class ManagedUserEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val platform: String,
    val sourceBotIdsCsv: String,
    val activityCount: Int = 1,
    val botsBuiltCount: Int = 0,
    val maxBotsLimit: Int = 10,
    val maxDailyRequests: Int = 500,
    val subscriptionPlan: String = "رایگان", // رایگان, ویژه, VIP
    val subscriptionStartedAt: Long = 0L,
    val subscriptionExpiresAt: Long = 0L,
    val roleLabel: String = "کاربر عادی",
    val isBanned: Boolean = false,
    val joinedAt: Long = System.currentTimeMillis(),
    val lastActiveAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_accounts")
data class AdminAccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val roleName: String,
    val permissionsCsv: String,
    val passwordHash: String,
    val passwordSalt: String,
    val isActive: Boolean = true,
    val failedAttempts: Int = 0,
    val lockedUntil: Long = 0L,
    val lastLoginAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) {
    val role: AdminRole
        get() = AdminRole.fromNameOrDefault(roleName)

    fun allowedSections(): Set<AdminSection> {
        if (role == AdminRole.SUPER_ADMIN) return AdminSection.entries.toSet()
        val parsed = permissionsCsv.split(",")
            .mapNotNull { name -> AdminSection.entries.firstOrNull { it.name == name.trim() } }
            .toMutableSet()
        parsed += AdminSection.LOGOUT
        return if (parsed.size <= 1) role.defaultSections else parsed
    }
}

@Entity(tableName = "admin_sessions")
data class AdminSessionEntity(
    @PrimaryKey val token: String,
    val adminId: String,
    val csrfToken: String,
    val createdAt: Long,
    val expiresAt: Long,
    val isRevoked: Boolean = false
)

@Entity(tableName = "broadcast_messages")
data class BroadcastMessageEntity(
    @PrimaryKey val id: String,
    val targetType: String, // ALL, SELECTED, ADMINS, BOT_OWNERS, NOTICE
    val targetSummary: String,
    val platform: String, // TELEGRAM, RUBIKA, DUAL
    val title: String,
    val body: String,
    val status: String, // SENT, PARTIAL, FAILED
    val sentCount: Int = 0,
    val failedCount: Int = 0,
    val failedTargetsJson: String = "[]",
    val createdByAdmin: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "system_logs")
data class SystemLogEntity(
    @PrimaryKey val id: String,
    val category: String, // SYSTEM, USER, ADMIN, BOT, API, SECURITY, DB, ERROR
    val severity: String, // INFO, WARN, ERROR, CRITICAL
    val botId: String = "",
    val botName: String = "",
    val userId: String = "",
    val source: String = "",
    val message: String,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "system_notifications")
data class SystemNotificationEntity(
    @PrimaryKey val id: String,
    val type: String, // BOT_CREATED, USER_REGISTERED, SYSTEM_ERROR, API_DISCONNECTED, ERROR_SPIKE, BACKUP_DONE, ADMIN_CHANGE, PAYMENT, ORDER, TICKET, SECURITY
    val title: String,
    val message: String,
    val severity: String = "INFO", // INFO, WARN, CRITICAL
    val isRead: Boolean = false,
    val relatedId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_audit_logs")
data class AdminAuditEntity(
    @PrimaryKey val id: String,
    val adminId: String,
    val adminName: String,
    val action: String,
    val target: String,
    val detail: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "system_settings")
data class SystemSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val systemName: String = "ربات ساز مارگو",
    val panelTitle: String = "پنل مدیریت جامع مارگو",
    val logoKey: String = "smart_toy",
    val publicAnnouncement: String = "",
    val welcomeMessage: String = "به استودیو ساخت ربات مارگو خوش آمدید.",
    val systemVersion: String = "3.5.0",
    val language: String = "fa",
    val timezone: String = "Asia/Tehran",
    val allowRegistration: Boolean = true,
    val defaultUserLimit: Int = 1000,
    val defaultBotLimit: Int = 25,
    val defaultRateLimitPerMin: Int = 60,
    val maintenanceMode: Boolean = false,
    val autoBackupEnabled: Boolean = false,
    val lastBackupAt: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "platform_configs")
data class PlatformConfigEntity(
    @PrimaryKey val platformName: String, // TELEGRAM or RUBIKA
    val apiBaseUrl: String,
    val encryptedDefaultToken: String = "",
    val pollingIntervalSec: Int = 3,
    val autoWebhookRepair: Boolean = true,
    val customProxyEnabled: Boolean = false,
    val notes: String = "",
    val lastStatus: String = "بررسی نشده",
    val isConnected: Boolean = false,
    val lastRequestAt: Long = 0L,
    val lastError: String = "",
    val requestCountToday: Int = 0,
    val errorCountToday: Int = 0
)

@Entity(tableName = "external_apis")
data class ExternalApiEntity(
    @PrimaryKey val id: String,
    val name: String,
    val provider: String, // OpenAI, Gemini, CloudflareAI, CoinGecko, Coinbase, Mail, Music, Media, Custom
    val endpointUrl: String,
    val encryptedApiKey: String = "",
    val isEnabled: Boolean = true,
    val rateLimitPerMin: Int = 60,
    val lastLatencyMs: Long = 0L,
    val lastStatus: String = "تست نشده",
    val lastError: String = "",
    val rotatedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_snapshots")
data class BackupSnapshotEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sizeBytes: Long,
    val recordCount: Int,
    val payloadJson: String,
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "metric_snapshots")
data class MetricSnapshotEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val requestsCount: Int = 0,
    val messagesCount: Int = 0,
    val errorsCount: Int = 0,
    val activeUsersCount: Int = 0
)
