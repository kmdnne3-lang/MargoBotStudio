package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DeployedBotEntity::class,
        TemplateConfigEntity::class,
        ManagedUserEntity::class,
        AdminAccountEntity::class,
        AdminSessionEntity::class,
        BroadcastMessageEntity::class,
        SystemLogEntity::class,
        SystemNotificationEntity::class,
        AdminAuditEntity::class,
        SystemSettingsEntity::class,
        PlatformConfigEntity::class,
        ExternalApiEntity::class,
        BackupSnapshotEntity::class,
        MetricSnapshotEntity::class,
        TemplateModuleRecordEntity::class,
        TemplateChangeHistoryEntity::class,
        TemplateBackupEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MargoDatabase : RoomDatabase() {
    abstract fun deployedBotDao(): DeployedBotDao
    abstract fun adminDao(): AdminDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS template_configs (
                        templateId TEXT NOT NULL PRIMARY KEY,
                        customTitle TEXT NOT NULL,
                        customDescription TEXT NOT NULL,
                        categoryName TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        isArchived INTEGER NOT NULL,
                        usageLimit INTEGER NOT NULL,
                        version TEXT NOT NULL,
                        customDefaultsJson TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS managed_users (
                        userId TEXT NOT NULL PRIMARY KEY,
                        displayName TEXT NOT NULL,
                        platform TEXT NOT NULL,
                        sourceBotIdsCsv TEXT NOT NULL,
                        activityCount INTEGER NOT NULL,
                        botsBuiltCount INTEGER NOT NULL,
                        maxBotsLimit INTEGER NOT NULL,
                        maxDailyRequests INTEGER NOT NULL,
                        subscriptionPlan TEXT NOT NULL,
                        subscriptionStartedAt INTEGER NOT NULL,
                        subscriptionExpiresAt INTEGER NOT NULL,
                        roleLabel TEXT NOT NULL,
                        isBanned INTEGER NOT NULL,
                        joinedAt INTEGER NOT NULL,
                        lastActiveAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS admin_accounts (
                        id TEXT NOT NULL PRIMARY KEY,
                        username TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        roleName TEXT NOT NULL,
                        permissionsCsv TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        failedAttempts INTEGER NOT NULL,
                        lockedUntil INTEGER NOT NULL,
                        lastLoginAt INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS admin_sessions (
                        token TEXT NOT NULL PRIMARY KEY,
                        adminId TEXT NOT NULL,
                        csrfToken TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        expiresAt INTEGER NOT NULL,
                        isRevoked INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS broadcast_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        targetType TEXT NOT NULL,
                        targetSummary TEXT NOT NULL,
                        platform TEXT NOT NULL,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        status TEXT NOT NULL,
                        sentCount INTEGER NOT NULL,
                        failedCount INTEGER NOT NULL,
                        failedTargetsJson TEXT NOT NULL,
                        createdByAdmin TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS system_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        category TEXT NOT NULL,
                        severity TEXT NOT NULL,
                        botId TEXT NOT NULL,
                        botName TEXT NOT NULL,
                        userId TEXT NOT NULL,
                        source TEXT NOT NULL,
                        message TEXT NOT NULL,
                        detail TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS system_notifications (
                        id TEXT NOT NULL PRIMARY KEY,
                        type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        severity TEXT NOT NULL,
                        isRead INTEGER NOT NULL,
                        relatedId TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS admin_audit_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        adminId TEXT NOT NULL,
                        adminName TEXT NOT NULL,
                        action TEXT NOT NULL,
                        target TEXT NOT NULL,
                        detail TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS system_settings (
                        id INTEGER NOT NULL PRIMARY KEY,
                        systemName TEXT NOT NULL,
                        panelTitle TEXT NOT NULL,
                        logoKey TEXT NOT NULL,
                        publicAnnouncement TEXT NOT NULL,
                        welcomeMessage TEXT NOT NULL,
                        systemVersion TEXT NOT NULL,
                        language TEXT NOT NULL,
                        timezone TEXT NOT NULL,
                        allowRegistration INTEGER NOT NULL,
                        defaultUserLimit INTEGER NOT NULL,
                        defaultBotLimit INTEGER NOT NULL,
                        defaultRateLimitPerMin INTEGER NOT NULL,
                        maintenanceMode INTEGER NOT NULL,
                        autoBackupEnabled INTEGER NOT NULL,
                        lastBackupAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS platform_configs (
                        platformName TEXT NOT NULL PRIMARY KEY,
                        apiBaseUrl TEXT NOT NULL,
                        encryptedDefaultToken TEXT NOT NULL,
                        pollingIntervalSec INTEGER NOT NULL,
                        autoWebhookRepair INTEGER NOT NULL,
                        customProxyEnabled INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        lastStatus TEXT NOT NULL,
                        isConnected INTEGER NOT NULL,
                        lastRequestAt INTEGER NOT NULL,
                        lastError TEXT NOT NULL,
                        requestCountToday INTEGER NOT NULL,
                        errorCountToday INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS external_apis (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        provider TEXT NOT NULL,
                        endpointUrl TEXT NOT NULL,
                        encryptedApiKey TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        rateLimitPerMin INTEGER NOT NULL,
                        lastLatencyMs INTEGER NOT NULL,
                        lastStatus TEXT NOT NULL,
                        lastError TEXT NOT NULL,
                        rotatedAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS backup_snapshots (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        sizeBytes INTEGER NOT NULL,
                        recordCount INTEGER NOT NULL,
                        payloadJson TEXT NOT NULL,
                        createdBy TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS metric_snapshots (
                        dateKey TEXT NOT NULL PRIMARY KEY,
                        requestsCount INTEGER NOT NULL,
                        messagesCount INTEGER NOT NULL,
                        errorsCount INTEGER NOT NULL,
                        activeUsersCount INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS template_module_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        templateId TEXT NOT NULL,
                        namespacePrefix TEXT NOT NULL,
                        botId TEXT NOT NULL,
                        recordType TEXT NOT NULL,
                        title TEXT NOT NULL,
                        subtitle TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS template_change_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        templateId TEXT NOT NULL,
                        botId TEXT NOT NULL,
                        adminId TEXT NOT NULL,
                        adminName TEXT NOT NULL,
                        fieldName TEXT NOT NULL,
                        oldValue TEXT NOT NULL,
                        newValue TEXT NOT NULL,
                        changedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS template_backups (
                        id TEXT NOT NULL PRIMARY KEY,
                        templateId TEXT NOT NULL,
                        namespacePrefix TEXT NOT NULL,
                        versionLabel TEXT NOT NULL,
                        recordCount INTEGER NOT NULL,
                        payloadJson TEXT NOT NULL,
                        createdBy TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        @Volatile
        private var instance: MargoDatabase? = null

        fun getInstance(context: Context): MargoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MargoDatabase::class.java,
                    "margo_bot_studio.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
