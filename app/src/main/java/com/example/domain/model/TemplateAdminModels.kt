package com.example.domain.model

import com.example.data.local.BroadcastMessageEntity
import com.example.data.local.DeployedBotEntity
import com.example.data.local.ManagedUserEntity
import com.example.data.local.SystemLogEntity
import com.example.data.local.TemplateBackupEntity
import com.example.data.local.TemplateChangeHistoryEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.local.TemplateModuleRecordEntity

enum class TemplatePanelTab(val id: String, val labelFa: String) {
    // Shared core tabs (tailored per template context)
    DASHBOARD("dashboard", "داشبورد اختصاصی"),
    USERS("users", "مدیریت کاربران"),
    MESSAGES("messages", "پیام‌ها و اعلانات"),
    SETTINGS("settings", "تنظیمات و دسترسی"),
    REPORTS("reports", "گزارش‌ها و پشتیبان"),

    // Template 01: Referral & Membership
    CHANNELS("channels", "مدیریت کانال‌ها"),
    REFERRALS("referrals", "زیرمجموعه‌ها و ضدتقلب"),
    POINTS_LEADERBOARD("points_lb", "امتیازات و رتبه‌بندی"),

    // Template 02: World Strategy
    PLAYERS("players", "بازیکنان و کشورها"),
    ECONOMY_EVENTS("economy_events", "اقتصاد و رویدادها"),
    DIPLOMACY_RANK("diplomacy_rank", "دیپلماسی و رتبه‌بندی"),
    GAME_CONTROL("game_control", "کنترل و نسخه بازی"),

    // Template 03: JavaScript Code Studio
    PROJECTS_CODE("projects_code", "پروژه‌ها و ویرایشگر کد"),
    ENGINE_SANDBOX("engine_sandbox", "موتور اجرا و امنیت"),

    // Template 04: Media Downloader
    MEDIA_QUEUE("media_queue", "درخواست‌ها و صف"),
    EXTRACTOR_FORMATS("extractor_formats", "سرویس و فرمت‌ها"),

    // Template 05: Auto Reply & Channel
    KEYWORDS_RULES("keywords_rules", "کلمات کلیدی و شرطی"),
    CHANNEL_SCHEDULE("channel_schedule", "کانال، همگانی و زمان‌بندی"),

    // Template 06: Entertainment & Quiz
    HAFEZ_BANK("hafez_bank", "فال حافظ و بانک سوال"),
    CONTESTS_AWARDS("contests_awards", "مسابقات، جوایز و رتبه‌ها"),

    // Template 07: File Uploader
    FILES_LINKS("files_links", "فایل‌ها و لینک‌های دانلود"),
    STORAGE_CLEANUP("storage_cleanup", "فضا، پاک‌سازی و امنیت"),

    // Template 08: Temp Mail
    MAIL_SERVICES("mail_services", "سرویس‌ها و دامنه‌ها"),
    MAILBOXES_ABUSE("mailboxes_abuse", "ایمیل‌های فعال و ضدسوءاستفاده"),

    // Template 09: Music Search
    MUSIC_SERVICES("music_services", "سرویس‌ها و نتایج جستجو"),
    MUSIC_CATALOG("music_catalog", "دسته‌بندی و پیشنهاد آهنگ"),

    // Template 10: AI & Subscription
    AI_MODELS_KEYS("ai_models_keys", "مدل‌ها و کلیدهای API"),
    AI_PLANS_VIP("ai_plans_vip", "پلن‌های VIP، کیف پول و مصرف"),
    AI_PAYMENTS("ai_payments", "پرداخت‌ها و رسیدها"),

    // Template 11: Anonymous Chat
    ANON_QUEUE_MATCH("anon_queue_match", "صف انتظار و تطبیق"),
    ANON_MODERATION("anon_moderation", "گزارش‌ها، امنیت و حریم خصوصی"),

    // Template 12: Group Security
    GROUPS_RULES("groups_rules", "گروه‌ها، ضدتبلیغات و قوانین"),
    WARNINGS_FLOOD("warnings_flood", "اخطارها، ضدFlood و مدیران"),

    // Template 13: E-Commerce Store
    STORE_PRODUCTS("store_products", "محصولات، دسته‌بندی و موجودی"),
    STORE_ORDERS("store_orders", "سفارش‌ها (۹ وضعیت) و رسید"),
    STORE_MARKETING("store_marketing", "تخفیف، ارسال، سبد و وفاداری"),

    // Template 14: Support & Tickets
    TICKETS_INBOX("tickets_inbox", "تیکت‌ها و پاسخگویی"),
    OPERATORS_SLA("operators_sla", "اپراتورها، SLA و پاسخ آماده"),

    // Template 15: Financial Market
    MARKET_ASSETS("market_assets", "ارزها، طلا و رمزارزها"),
    MARKET_TOOLS("market_tools", "API، کش، ماشین‌حساب و تاریخچه")
}

data class TemplateSpec(
    val number: Int,
    val templateId: String,
    val managerTitleEn: String,
    val managerTitleFa: String,
    val namespacePrefix: String,
    val menuTabs: List<TemplatePanelTab>
)

object TemplateRegistry {
    val specs: List<TemplateSpec> = listOf(
        TemplateSpec(
            1, "force_join_referral", "Referral & Membership Manager",
            "مدیریت زیرمجموعه‌گیری و جوین اجباری", "margo:template:01:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.CHANNELS, TemplatePanelTab.REFERRALS,
                TemplatePanelTab.POINTS_LEADERBOARD, TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES,
                TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            2, "world_war", "World Strategy Manager",
            "مدیریت استراتژیک جنگ جهانی", "margo:template:02:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.PLAYERS, TemplatePanelTab.ECONOMY_EVENTS,
                TemplatePanelTab.DIPLOMACY_RANK, TemplatePanelTab.GAME_CONTROL, TemplatePanelTab.USERS,
                TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            3, "custom_worker", "JavaScript Code Studio",
            "استودیو کد جاوااسکریپت و ورکر", "margo:template:03:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.PROJECTS_CODE, TemplatePanelTab.ENGINE_SANDBOX,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            4, "media_info", "Media Downloader Manager",
            "مدیریت دانلود یوتیوب و رسانه", "margo:template:04:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.MEDIA_QUEUE, TemplatePanelTab.EXTRACTOR_FORMATS,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            5, "channel_broadcaster", "Auto Reply & Channel Manager",
            "مدیریت پاسخگویی خودکار و کانال", "margo:template:05:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.KEYWORDS_RULES, TemplatePanelTab.CHANNEL_SCHEDULE,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            6, "entertainment_quiz", "Entertainment & Quiz Manager",
            "مدیریت سرگرمی، فال حافظ و مسابقه", "margo:template:06:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.HAFEZ_BANK, TemplatePanelTab.CONTESTS_AWARDS,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            7, "file_uploader", "File Upload & Download Manager",
            "مدیریت آپلود و لینک دانلود", "margo:template:07:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.FILES_LINKS, TemplatePanelTab.STORAGE_CLEANUP,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            8, "temp_mail", "Temporary Email Manager",
            "مدیریت ایمیل موقت واقعی", "margo:template:08:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.MAIL_SERVICES, TemplatePanelTab.MAILBOXES_ABUSE,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            9, "music_finder", "Music Search Manager",
            "مدیریت جستجوی آهنگ و پیش‌نمایش", "margo:template:09:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.MUSIC_SERVICES, TemplatePanelTab.MUSIC_CATALOG,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            10, "ai_assistant", "AI & Subscription Manager",
            "مدیریت هوش مصنوعی و اشتراک VIP", "margo:template:10:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.AI_MODELS_KEYS, TemplatePanelTab.AI_PLANS_VIP,
                TemplatePanelTab.AI_PAYMENTS, TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES,
                TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            11, "anon_chat", "Anonymous Chat Manager",
            "مدیریت چت ناشناس حرفه‌ای", "margo:template:11:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.ANON_QUEUE_MATCH, TemplatePanelTab.ANON_MODERATION,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            12, "group_guard", "Group Security Manager",
            "مدیریت ضدتبلیغات و امنیت گروه", "margo:template:12:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.GROUPS_RULES, TemplatePanelTab.WARNINGS_FLOOD,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            13, "store_panel", "E-Commerce Manager",
            "مدیریت جامع فروشگاه و سفارش‌ها", "margo:template:13:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.STORE_PRODUCTS, TemplatePanelTab.STORE_ORDERS,
                TemplatePanelTab.STORE_MARKETING, TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES,
                TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            14, "support_ticket", "Support & Ticket Manager",
            "مدیریت پشتیبانی و تیکتینگ", "margo:template:14:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.TICKETS_INBOX, TemplatePanelTab.OPERATORS_SLA,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            15, "currency_crypto", "Financial Market Manager",
            "مدیریت نرخ دلار، طلا و رمزارز", "margo:template:15:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.MARKET_ASSETS, TemplatePanelTab.MARKET_TOOLS,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        ),
        TemplateSpec(
            16, "coin_shop", "Coin Economy Manager",
            "مدیریت فروشگاه سکه، کیف پول و رسیدها", "margo:template:16:",
            listOf(
                TemplatePanelTab.DASHBOARD, TemplatePanelTab.STORE_PRODUCTS, TemplatePanelTab.STORE_ORDERS,
                TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS
            )
        )
    )

    fun specFor(templateId: String): TemplateSpec =
        specs.firstOrNull { it.templateId == templateId }
            ?: TemplateSpec(15, templateId, "Template Manager", templateId, "margo:template:00:", listOf(TemplatePanelTab.DASHBOARD, TemplatePanelTab.USERS, TemplatePanelTab.MESSAGES, TemplatePanelTab.SETTINGS, TemplatePanelTab.REPORTS))
}

// Live KV domain models extracted per template
data class WorldWarPlayer(
    val userId: String,
    val name: String,
    val country: String,
    val flag: String,
    val coins: Long,
    val oil: Long,
    val steel: Long,
    val soldiers: Int,
    val tanks: Int,
    val jets: Int,
    val airDefense: Int,
    val missiles: Int,
    val power: Long,
    val wins: Int,
    val losses: Int,
    val alliance: String,
    val botId: String
)

data class WorldWarAlliance(
    val name: String,
    val leaderId: String,
    val memberCount: Int,
    val totalPower: Long,
    val botId: String
)

data class ReferralRecord(
    val referrerId: String,
    val referralCount: Int,
    val bonusPoints: Int,
    val status: String,
    val botId: String
)

data class QuizLeaderboardEntry(
    val userId: String,
    val score: Int,
    val botId: String
)

data class GroupGuardState(
    val chatId: String,
    val botId: String,
    val botName: String,
    val lockLink: Boolean,
    val lockFlood: Boolean,
    val deletedCount: Int
)

data class MediaRequestItem(
    val userId: String,
    val url: String,
    val title: String,
    val videoUrl: String,
    val audioUrl: String,
    val botId: String
)

data class MusicSearchItem(
    val userId: String,
    val title: String,
    val artist: String,
    val album: String,
    val source: String,
    val previewUrl: String,
    val botId: String
)

data class LiveRateSnapshot(
    val asset: String,
    val priceUsd: Double,
    val priceToman: Long,
    val source: String
)

data class TemplateWorkspaceSnapshot(
    val spec: TemplateSpec,
    val config: TemplateConfigEntity,
    val selectedBotId: String? = null,
    val bots: List<DeployedBotEntity> = emptyList(),
    val users: List<ManagedUserEntity> = emptyList(),
    val logs: List<SystemLogEntity> = emptyList(),
    val messages: List<BroadcastMessageEntity> = emptyList(),
    val moduleRecords: List<TemplateModuleRecordEntity> = emptyList(),
    val changeHistory: List<TemplateChangeHistoryEntity> = emptyList(),
    val backups: List<TemplateBackupEntity> = emptyList(),
    val seriesPoints: List<TimeSeriesPoint> = emptyList(),
    // Live KV data across templates
    val kvKeyCounts: Map<String, Int> = emptyMap(),
    val storeProducts: List<BotStoreProduct> = emptyList(),
    val storeOrders: List<BotStoreOrder> = emptyList(),
    val aiPlans: List<BotAiPlan> = emptyList(),
    val aiOrders: List<BotAiOrder> = emptyList(),
    val aiUsers: List<BotAiUserSummary> = emptyList(),
    val tickets: List<BotSupportTicket> = emptyList(),
    val autoRules: Map<String, String> = emptyMap(),
    val broadcastUsers: List<BotBroadcastUser> = emptyList(),
    val uploadedFiles: List<BotUploadedFile> = emptyList(),
    val worldWarPlayers: List<WorldWarPlayer> = emptyList(),
    val worldWarAlliances: List<WorldWarAlliance> = emptyList(),
    val referrals: List<ReferralRecord> = emptyList(),
    val quizScores: List<QuizLeaderboardEntry> = emptyList(),
    val anonQueueSize: Int = 0,
    val anonActivePairs: Int = 0,
    val anonProfilesCount: Int = 0,
    val groupGuardStates: List<GroupGuardState> = emptyList(),
    val groupWarningsCount: Int = 0,
    val tempMailActiveBoxes: Int = 0,
    val mediaRequests: List<MediaRequestItem> = emptyList(),
    val musicResults: List<MusicSearchItem> = emptyList(),
    val liveRates: List<LiveRateSnapshot> = emptyList(),
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val liveProbeSummary: String = ""
)
