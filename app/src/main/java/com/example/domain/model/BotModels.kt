package com.example.domain.model

enum class BotPlatform(val labelFa: String, val badge: String) {
    TELEGRAM("تلگرام", "TG"),
    RUBIKA("روبیکا", "RUBIKA"),
    DUAL("تلگرام + روبیکا", "DUAL")
}

enum class BotCategory(val labelFa: String) {
    ALL("همه"),
    AI("هوش مصنوعی"),
    MODERATION("مدیریت و ضدلینک"),
    COMMERCE("فروشگاه و پشتیبانی"),
    SOCIAL("چت ناشناس و سرگرمی"),
    UTILITY("ابزار، ارز و رسانه")
}

data class BotConfigField(
    val key: String,
    val labelFa: String,
    val hintFa: String,
    val defaultValue: String = "",
    val isSecret: Boolean = false,
    val isRequired: Boolean = false,
    val isMultiline: Boolean = false
)

data class BotTemplate(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val descriptionFa: String,
    val category: BotCategory,
    val supportedPlatforms: List<BotPlatform>,
    val features: List<String>,
    val configFields: List<BotConfigField>,
    val usesAiBinding: Boolean = false,
    val isPopular: Boolean = false
)

data class CloudflareAccount(
    val id: String,
    val name: String
)

data class CloudflareWorkerSummary(
    val id: String,
    val createdOn: String,
    val modifiedOn: String
)

data class CloudflareKvNamespace(
    val id: String,
    val title: String
)

data class CloudflareKvPair(
    val key: String,
    val value: String
)

data class BotIdentity(
    val platform: BotPlatform,
    val id: String,
    val title: String,
    val username: String,
    val shareUrl: String = ""
)

data class WebhookDiagnostic(
    val platform: BotPlatform,
    val isConfigured: Boolean,
    val currentUrl: String,
    val pendingUpdates: Int = 0,
    val lastError: String = "",
    val detailMessage: String = ""
)

data class DeploymentStepResult(
    val stepTitle: String,
    val success: Boolean,
    val message: String
)

data class RubikaUpdatesPage(
    val updatesJson: List<String>,
    val nextOffsetId: String
)

data class WorkerLogEntry(
    val at: String,
    val level: String,
    val source: String,
    val detail: String
)

data class BotStoreProduct(
    val id: String,
    val name: String,
    val price: String,
    val desc: String
)

data class BotStoreOrder(
    val id: String,
    val userId: String,
    val chatId: String,
    val platform: String,
    val total: String,
    val status: String,
    val createdAt: String,
    val itemsSummary: String,
    val receiptText: String = "",
    val receiptFileId: String = "",
    val receiptPlatform: String = ""
)

data class BotAiPlan(
    val id: String,
    val name: String,
    val price: String,
    val credits: Int,
    val days: Int = 30,
    val unlimited: Boolean = false
)

data class BotAiOrder(
    val id: String,
    val userId: String,
    val chatId: String,
    val platform: String,
    val planId: String,
    val planName: String,
    val price: String,
    val credits: Int,
    val days: Int,
    val unlimited: Boolean,
    val receiptText: String,
    val receiptFileId: String,
    val receiptPlatform: String,
    val status: String,
    val createdAt: String
)

data class BotAiUserSummary(
    val userId: String,
    val chatId: String,
    val platform: String,
    val credits: Int,
    val isVip: Boolean,
    val vipUntil: Long,
    val unlimited: Boolean,
    val usedCount: Int
)

data class BotUploadedFile(
    val code: String,
    val fileId: String,
    val fileType: String,
    val name: String,
    val platform: String,
    val downloads: Int,
    val uploadedAt: Long
)

data class BotSupportTicket(
    val id: String,
    val userId: String,
    val chatId: String,
    val platform: String,
    val message: String,
    val status: String,
    val createdAt: String
)

data class BotBroadcastUser(
    val chatId: String,
    val platform: String
)

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val message: String, val code: Int = -1) : ApiResult<Nothing>
}
