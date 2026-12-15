package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "template_module_records")
data class TemplateModuleRecordEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val namespacePrefix: String, // margo:template:01: .. margo:template:15:
    val botId: String = "",
    val recordType: String, // CHANNEL, COUNTRY, GAME_EVENT, CONDITIONAL_RULE, SCHEDULED_JOB, QUIZ_Q, HAFEZ_FAL, DISCOUNT, INVENTORY, SHIPPING, LOYALTY, OPERATOR, CANNED_REPLY, SLA, CURRENCY_ASSET, TEMPLATE_MANAGER, USER_NOTE, SANDBOX_POLICY, MAIL_DOMAIN, MUSIC_TRACK, MEDIA_FORMAT
    val title: String,
    val subtitle: String = "",
    val payloadJson: String = "{}",
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "template_change_history")
data class TemplateChangeHistoryEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val botId: String = "",
    val adminId: String,
    val adminName: String,
    val fieldName: String,
    val oldValue: String,
    val newValue: String,
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "template_backups")
data class TemplateBackupEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val namespacePrefix: String,
    val versionLabel: String,
    val recordCount: Int,
    val payloadJson: String,
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis()
)
