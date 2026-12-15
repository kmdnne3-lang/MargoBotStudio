package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AdminDao {
    // --- Template Configs ---
    @Query("SELECT * FROM template_configs")
    fun observeTemplateConfigs(): Flow<List<TemplateConfigEntity>>

    @Query("SELECT * FROM template_configs")
    suspend fun getAllTemplateConfigs(): List<TemplateConfigEntity>

    @Query("SELECT * FROM template_configs WHERE templateId = :templateId LIMIT 1")
    suspend fun getTemplateConfig(templateId: String): TemplateConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateConfig(config: TemplateConfigEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplateConfigsIfMissing(configs: List<TemplateConfigEntity>)

    // --- Managed Users ---
    @Query("SELECT * FROM managed_users ORDER BY lastActiveAt DESC")
    fun observeUsers(): Flow<List<ManagedUserEntity>>

    @Query("SELECT * FROM managed_users ORDER BY lastActiveAt DESC")
    suspend fun getAllUsers(): List<ManagedUserEntity>

    @Query("SELECT * FROM managed_users WHERE userId = :userId LIMIT 1")
    suspend fun getUser(userId: String): ManagedUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: ManagedUserEntity)

    @Query("DELETE FROM managed_users WHERE userId = :userId")
    suspend fun deleteUser(userId: String)

    // --- Admin Accounts & Sessions ---
    @Query("SELECT * FROM admin_accounts ORDER BY createdAt ASC")
    fun observeAdmins(): Flow<List<AdminAccountEntity>>

    @Query("SELECT * FROM admin_accounts ORDER BY createdAt ASC")
    suspend fun getAllAdmins(): List<AdminAccountEntity>

    @Query("SELECT COUNT(*) FROM admin_accounts")
    suspend fun countAdmins(): Int

    @Query("SELECT * FROM admin_accounts WHERE username = :username LIMIT 1")
    suspend fun getAdminByUsername(username: String): AdminAccountEntity?

    @Query("SELECT * FROM admin_accounts WHERE id = :id LIMIT 1")
    suspend fun getAdminById(id: String): AdminAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdmin(admin: AdminAccountEntity)

    @Query("DELETE FROM admin_accounts WHERE id = :id")
    suspend fun deleteAdmin(id: String)

    @Query("SELECT * FROM admin_sessions WHERE isRevoked = 0 ORDER BY createdAt DESC")
    fun observeActiveSessions(): Flow<List<AdminSessionEntity>>

    @Query("SELECT * FROM admin_sessions WHERE token = :token LIMIT 1")
    suspend fun getSession(token: String): AdminSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: AdminSessionEntity)

    @Query("UPDATE admin_sessions SET isRevoked = 1 WHERE token = :token")
    suspend fun revokeSession(token: String)

    @Query("UPDATE admin_sessions SET isRevoked = 1")
    suspend fun revokeAllSessions()

    // --- Messages ---
    @Query("SELECT * FROM broadcast_messages ORDER BY createdAt DESC LIMIT 200")
    fun observeMessages(): Flow<List<BroadcastMessageEntity>>

    @Query("SELECT * FROM broadcast_messages ORDER BY createdAt DESC")
    suspend fun getAllMessages(): List<BroadcastMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: BroadcastMessageEntity)

    // --- System Logs ---
    @Query("SELECT * FROM system_logs ORDER BY createdAt DESC LIMIT 500")
    fun observeLogs(): Flow<List<SystemLogEntity>>

    @Query("SELECT * FROM system_logs ORDER BY createdAt DESC LIMIT 500")
    suspend fun getAllLogs(): List<SystemLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SystemLogEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLogs(logs: List<SystemLogEntity>)

    @Query("DELETE FROM system_logs WHERE createdAt < :cutoffMs")
    suspend fun deleteLogsOlderThan(cutoffMs: Long): Int

    @Query("DELETE FROM system_logs")
    suspend fun clearAllLogs()

    // --- Notifications ---
    @Query("SELECT * FROM system_notifications ORDER BY createdAt DESC LIMIT 150")
    fun observeNotifications(): Flow<List<SystemNotificationEntity>>

    @Query("SELECT * FROM system_notifications ORDER BY createdAt DESC")
    suspend fun getAllNotifications(): List<SystemNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: SystemNotificationEntity)

    @Query("UPDATE system_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("UPDATE system_notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM system_notifications WHERE id = :id")
    suspend fun deleteNotification(id: String)

    // --- Audit Logs ---
    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAt DESC LIMIT 300")
    fun observeAudits(): Flow<List<AdminAuditEntity>>

    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAt DESC")
    suspend fun getAllAudits(): List<AdminAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(audit: AdminAuditEntity)

    // --- System Settings ---
    @Query("SELECT * FROM system_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<SystemSettingsEntity?>

    @Query("SELECT * FROM system_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): SystemSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SystemSettingsEntity)

    // --- Platform Configs ---
    @Query("SELECT * FROM platform_configs ORDER BY platformName ASC")
    fun observePlatformConfigs(): Flow<List<PlatformConfigEntity>>

    @Query("SELECT * FROM platform_configs")
    suspend fun getAllPlatformConfigs(): List<PlatformConfigEntity>

    @Query("SELECT * FROM platform_configs WHERE platformName = :platform LIMIT 1")
    suspend fun getPlatformConfig(platform: String): PlatformConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformConfig(config: PlatformConfigEntity)

    // --- External APIs ---
    @Query("SELECT * FROM external_apis ORDER BY updatedAt DESC")
    fun observeExternalApis(): Flow<List<ExternalApiEntity>>

    @Query("SELECT * FROM external_apis ORDER BY updatedAt DESC")
    suspend fun getAllExternalApis(): List<ExternalApiEntity>

    @Query("SELECT * FROM external_apis WHERE id = :id LIMIT 1")
    suspend fun getExternalApi(id: String): ExternalApiEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExternalApi(api: ExternalApiEntity)

    @Query("DELETE FROM external_apis WHERE id = :id")
    suspend fun deleteExternalApi(id: String)

    // --- Backups ---
    @Query("SELECT * FROM backup_snapshots ORDER BY createdAt DESC")
    fun observeBackups(): Flow<List<BackupSnapshotEntity>>

    @Query("SELECT * FROM backup_snapshots ORDER BY createdAt DESC")
    suspend fun getAllBackups(): List<BackupSnapshotEntity>

    @Query("SELECT * FROM backup_snapshots WHERE id = :id LIMIT 1")
    suspend fun getBackup(id: String): BackupSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBackup(backup: BackupSnapshotEntity)

    @Query("DELETE FROM backup_snapshots WHERE id = :id")
    suspend fun deleteBackup(id: String)

    // --- Metric Snapshots ---
    @Query("SELECT * FROM metric_snapshots ORDER BY dateKey ASC")
    fun observeSnapshots(): Flow<List<MetricSnapshotEntity>>

    @Query("SELECT * FROM metric_snapshots ORDER BY dateKey ASC")
    suspend fun getAllSnapshots(): List<MetricSnapshotEntity>

    @Query("SELECT * FROM metric_snapshots WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getSnapshot(dateKey: String): MetricSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: MetricSnapshotEntity)

    // --- Per-Template Module Records ---
    @Query("SELECT * FROM template_module_records WHERE templateId = :templateId ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeTemplateRecords(templateId: String): Flow<List<TemplateModuleRecordEntity>>

    @Query("SELECT * FROM template_module_records WHERE templateId = :templateId ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getTemplateRecords(templateId: String): List<TemplateModuleRecordEntity>

    @Query("SELECT * FROM template_module_records WHERE templateId = :templateId AND recordType = :recordType ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getTemplateRecordsByType(templateId: String, recordType: String): List<TemplateModuleRecordEntity>

    @Query("SELECT * FROM template_module_records WHERE id = :id LIMIT 1")
    suspend fun getTemplateRecordById(id: String): TemplateModuleRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateRecord(record: TemplateModuleRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplateRecordsIfMissing(records: List<TemplateModuleRecordEntity>)

    @Query("DELETE FROM template_module_records WHERE id = :id")
    suspend fun deleteTemplateRecord(id: String)

    // --- Per-Template Change History ---
    @Query("SELECT * FROM template_change_history WHERE templateId = :templateId ORDER BY changedAt DESC LIMIT 200")
    suspend fun getTemplateChangeHistory(templateId: String): List<TemplateChangeHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateChange(change: TemplateChangeHistoryEntity)

    // --- Per-Template Backups ---
    @Query("SELECT * FROM template_backups WHERE templateId = :templateId ORDER BY createdAt DESC")
    suspend fun getTemplateBackups(templateId: String): List<TemplateBackupEntity>

    @Query("SELECT * FROM template_backups WHERE id = :id LIMIT 1")
    suspend fun getTemplateBackupById(id: String): TemplateBackupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateBackup(backup: TemplateBackupEntity)

    @Query("DELETE FROM template_backups WHERE id = :id")
    suspend fun deleteTemplateBackup(id: String)
}
