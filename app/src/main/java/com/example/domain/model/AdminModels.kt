package com.example.domain.model

enum class AdminSection(val titleFa: String, val order: Int) {
    DASHBOARD("داشبورد", 1),
    TEMPLATES("مدیریت قالب‌ها", 2),
    BOTS("مدیریت ربات‌ها", 3),
    USERS("مدیریت کاربران", 4),
    SUBSCRIPTIONS("مدیریت اشتراک‌ها", 5),
    FINANCIAL("مدیریت مالی", 6),
    MESSAGES("مدیریت پیام‌ها", 7),
    TELEGRAM("مدیریت تلگرام", 8),
    RUBIKA("مدیریت روبیکا", 9),
    APIS("مدیریت API", 10),
    MONITORING("مانیتورینگ", 11),
    REPORTS("گزارش‌ها", 12),
    LOGS("لاگ‌ها", 13),
    ADMINS("مدیران", 14),
    DATABASE("پشتیبان‌گیری و دیتابیس", 15),
    NOTIFICATIONS("اعلان‌ها", 16),
    SECURITY("امنیت", 17),
    SETTINGS("تنظیمات", 18),
    LOGOUT("خروج", 19);

    companion object {
        val sidebarSections: List<AdminSection> = entries.sortedBy { it.order }
    }
}

enum class AdminRole(
    val labelFa: String,
    val defaultSections: Set<AdminSection>
) {
    SUPER_ADMIN(
        labelFa = "مدیر کل (Super Admin)",
        defaultSections = AdminSection.entries.toSet()
    ),
    TECH_ADMIN(
        labelFa = "مدیر فنی (Technical Admin)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.TEMPLATES, AdminSection.BOTS,
            AdminSection.TELEGRAM, AdminSection.RUBIKA, AdminSection.APIS,
            AdminSection.MONITORING, AdminSection.LOGS, AdminSection.DATABASE,
            AdminSection.NOTIFICATIONS, AdminSection.SECURITY, AdminSection.LOGOUT
        )
    ),
    BOT_MANAGER(
        labelFa = "مدیر ربات‌ها (Bot Manager)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.BOTS, AdminSection.TELEGRAM,
            AdminSection.RUBIKA, AdminSection.MONITORING, AdminSection.LOGS,
            AdminSection.NOTIFICATIONS, AdminSection.LOGOUT
        )
    ),
    USER_MANAGER(
        labelFa = "مدیر کاربران (User Manager)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.USERS, AdminSection.SUBSCRIPTIONS,
            AdminSection.MESSAGES, AdminSection.NOTIFICATIONS, AdminSection.LOGOUT
        )
    ),
    TEMPLATE_MANAGER(
        labelFa = "مدیر قالب‌ها (Template Manager)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.TEMPLATES, AdminSection.BOTS,
            AdminSection.REPORTS, AdminSection.NOTIFICATIONS, AdminSection.LOGOUT
        )
    ),
    FINANCIAL_MANAGER(
        labelFa = "مدیر مالی (Financial Manager)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.FINANCIAL, AdminSection.SUBSCRIPTIONS,
            AdminSection.REPORTS, AdminSection.NOTIFICATIONS, AdminSection.LOGOUT
        )
    ),
    SUPPORT_MANAGER(
        labelFa = "مدیر پشتیبانی (Support Manager)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.USERS, AdminSection.MESSAGES,
            AdminSection.BOTS, AdminSection.NOTIFICATIONS, AdminSection.LOGOUT
        )
    ),
    READ_ONLY_ADMIN(
        labelFa = "مدیر مشاهده (Read Only)",
        defaultSections = setOf(
            AdminSection.DASHBOARD, AdminSection.REPORTS, AdminSection.MONITORING,
            AdminSection.LOGS, AdminSection.NOTIFICATIONS, AdminSection.LOGOUT
        )
    );

    fun isReadOnly(): Boolean = this == READ_ONLY_ADMIN

    companion object {
        fun fromNameOrDefault(name: String): AdminRole =
            entries.firstOrNull { it.name == name } ?: READ_ONLY_ADMIN
    }
}

enum class TimeRangeFilter(val labelFa: String, val days: Int) {
    TODAY("امروز", 1),
    YESTERDAY("دیروز", 2),
    LAST_7_DAYS("۷ روز گذشته", 7),
    LAST_30_DAYS("۳۰ روز گذشته", 30),
    LAST_90_DAYS("۹۰ روز گذشته", 90)
}

enum class ReportType(val titleFa: String, val fileSlug: String) {
    DAILY("گزارش روزانه", "daily_report"),
    WEEKLY("گزارش هفتگی", "weekly_report"),
    MONTHLY("گزارش ماهانه", "monthly_report"),
    USERS("گزارش کاربران", "users_report"),
    BOTS("گزارش ربات‌ها", "bots_report"),
    TEMPLATES("گزارش قالب‌ها", "templates_report"),
    ERRORS("گزارش خطاها", "errors_report"),
    MESSAGES("گزارش پیام‌ها", "messages_report"),
    RESOURCES("گزارش مصرف منابع", "resources_report")
}

data class AdminDashboardStats(
    val totalBots: Int = 0,
    val activeBots: Int = 0,
    val inactiveBots: Int = 0,
    val telegramBotsCount: Int = 0,
    val rubikaBotsCount: Int = 0,
    val totalUsers: Int = 0,
    val activeUsersToday: Int = 0,
    val sentMessagesTotal: Int = 0,
    val todayRequests: Int = 0,
    val todayErrorsCount: Int = 0,
    val activeTemplatesCount: Int = 15,
    val resourceUsageLabel: String = "۰٪",
    val telegramApiHealthy: Boolean = false,
    val telegramStatusText: String = "بررسی نشده",
    val rubikaApiHealthy: Boolean = false,
    val rubikaStatusText: String = "بررسی نشده",
    val cloudflareWorkersHealthy: Boolean = false,
    val cloudflareStatusText: String = "متصل نیست",
    val databaseKvHealthy: Boolean = true,
    val databaseKvStatusText: String = "سالم"
)

data class TimeSeriesPoint(
    val label: String,
    val requests: Int,
    val messages: Int,
    val errors: Int
)

data class GeneratedReport(
    val type: ReportType,
    val generatedAt: Long,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summaryText: String,
    val csvContent: String,
    val jsonContent: String
)

data class DatabaseHealthReport(
    val roomBotsCount: Int,
    val roomUsersCount: Int,
    val roomTemplatesCount: Int,
    val roomLogsCount: Int,
    val roomMessagesCount: Int,
    val roomNotificationsCount: Int,
    val cfKvNamespacesCount: Int,
    val cfWorkersCount: Int,
    val integrityOk: Boolean,
    val issues: List<String>,
    val checkedAt: Long
)

data class AdminMutationContext(
    val sessionToken: String,
    val csrfToken: String
)

data class FinancialRecord(
    val id: String,
    val sourceBotId: String,
    val sourceBotName: String,
    val sourceKind: String, // STORE / AI_VIP
    val userId: String,
    val platform: String,
    val title: String,
    val amount: String,
    val status: String,
    val receiptText: String,
    val receiptFileId: String,
    val createdAt: String
)

data class TemplateDedicatedInsights(
    val templateId: String,
    val botsCount: Int,
    val activeBotsCount: Int,
    val usersCount: Int,
    val ordersCount: Int,
    val ticketsCount: Int,
    val filesCount: Int,
    val rulesCount: Int,
    val customHighlights: List<Pair<String, String>>,
    val relatedErrorsCount: Int
)
