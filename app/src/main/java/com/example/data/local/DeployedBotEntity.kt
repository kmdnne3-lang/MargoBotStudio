package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.BotPlatform

@Entity(tableName = "deployed_bots")
data class DeployedBotEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val workerName: String,
    val workerUrl: String,
    val platformName: String,
    val templateId: String,
    val telegramToken: String,
    val telegramUsername: String,
    val rubikaToken: String,
    val rubikaUsername: String,
    val kvNamespaceId: String,
    val adminChatId: String,
    val aiApiKey: String,
    val extraConfigJson: String,
    val workerScript: String,
    val webhookStatusMessage: String,
    val lastDeployedAt: Long,
    val isActive: Boolean
) {
    val platform: BotPlatform
        get() = runCatching { BotPlatform.valueOf(platformName) }.getOrDefault(BotPlatform.TELEGRAM)
}
