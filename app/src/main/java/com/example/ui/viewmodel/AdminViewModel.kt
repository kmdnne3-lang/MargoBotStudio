package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdminAccountEntity
import com.example.data.local.AdminAuditEntity
import com.example.data.local.AdminSessionEntity
import com.example.data.local.BackupSnapshotEntity
import com.example.data.local.BroadcastMessageEntity
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotEntity
import com.example.data.local.ExternalApiEntity
import com.example.data.local.ManagedUserEntity
import com.example.data.local.MargoDatabase
import com.example.data.local.MetricSnapshotEntity
import com.example.data.local.PlatformConfigEntity
import com.example.data.local.SystemLogEntity
import com.example.data.local.SystemNotificationEntity
import com.example.data.local.SystemSettingsEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.repository.AdminReportingAndBackup
import com.example.data.repository.AdminRepository
import com.example.data.repository.BotRepository
import com.example.domain.model.AdminDashboardStats
import com.example.domain.model.AdminMutationContext
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminSection
import com.example.domain.model.ApiResult
import com.example.domain.model.BotPlatform
import com.example.domain.model.DatabaseHealthReport
import com.example.domain.model.FinancialRecord
import com.example.domain.model.GeneratedReport
import com.example.domain.model.ReportType
import com.example.domain.model.TemplateDedicatedInsights
import com.example.domain.model.TimeRangeFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val isBootstrapped: Boolean = false,
    val hasAnyAdmin: Boolean = false,
    val isAuthenticated: Boolean = false,
    val currentAdmin: AdminAccountEntity? = null,
    val currentSession: AdminSessionEntity? = null,
    val selectedSection: AdminSection = AdminSection.DASHBOARD,
    val globalSearch: String = "",
    val timeRange: TimeRangeFilter = TimeRangeFilter.LAST_7_DAYS,
    val isSyncingTelemetry: Boolean = false,
    val dashboardStats: AdminDashboardStats = AdminDashboardStats(),
    val selectedTemplateId: String? = null,
    val templateInsights: TemplateDedicatedInsights? = null,
    val isLoadingTemplateInsights: Boolean = false,
    val financialRecords: List<FinancialRecord> = emptyList(),
    val isLoadingFinancials: Boolean = false,
    val selectedReportType: ReportType = ReportType.DAILY,
    val currentReport: GeneratedReport? = null,
    val databaseHealth: DatabaseHealthReport? = null,
    val isCheckingDbHealth: Boolean = false,
    val authFeedback: String? = null,
    val snackbarMessage: String? = null,
    val isBusy: Boolean = false
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MargoDatabase.getInstance(application)
    private val credentialsStore = CredentialsStore(application)
    private val botRepository = BotRepository(
        credentialsStore = credentialsStore,
        botDao = db.deployedBotDao(),
        adminDao = db.adminDao()
    )
    private val adminRepo = AdminRepository(
        adminDao = db.adminDao(),
        botDao = db.deployedBotDao(),
        credentialsStore = credentialsStore,
        botRepository = botRepository
    )

    val deployedBots: StateFlow<List<DeployedBotEntity>> = botRepository.deployedBotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val templateConfigs: StateFlow<List<TemplateConfigEntity>> = adminRepo.templateConfigsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val users: StateFlow<List<ManagedUserEntity>> = adminRepo.usersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val admins: StateFlow<List<AdminAccountEntity>> = adminRepo.adminsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeSessions: StateFlow<List<AdminSessionEntity>> = adminRepo.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val messages: StateFlow<List<BroadcastMessageEntity>> = adminRepo.messagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val systemLogs: StateFlow<List<SystemLogEntity>> = adminRepo.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notifications: StateFlow<List<SystemNotificationEntity>> = adminRepo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val auditLogs: StateFlow<List<AdminAuditEntity>> = adminRepo.auditsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val systemSettings: StateFlow<SystemSettingsEntity?> = adminRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val platformConfigs: StateFlow<List<PlatformConfigEntity>> = adminRepo.platformConfigsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val externalApis: StateFlow<List<ExternalApiEntity>> = adminRepo.externalApisFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val backups: StateFlow<List<BackupSnapshotEntity>> = adminRepo.backupsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val snapshots: StateFlow<List<MetricSnapshotEntity>> = adminRepo.snapshotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            adminRepo.ensureBootstrapped()
            val hasAdmin = adminRepo.hasAnyAdmin()
            val botsNow = botRepository.deployedBotsFlow.first()
            val initialStats = adminRepo.buildDashboardStats(botsNow)
            _uiState.update {
                it.copy(
                    isBootstrapped = true,
                    hasAnyAdmin = hasAdmin,
                    dashboardStats = initialStats
                )
            }
        }
    }

    private fun mutationCtx(): AdminMutationContext? {
        val sess = _uiState.value.currentSession ?: return null
        return AdminMutationContext(sess.token, sess.csrfToken)
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
    fun clearAuthFeedback() = _uiState.update { it.copy(authFeedback = null) }

    fun setGlobalSearch(q: String) = _uiState.update { it.copy(globalSearch = q) }
    fun setTimeRange(range: TimeRangeFilter) = _uiState.update { it.copy(timeRange = range) }

    fun selectSection(section: AdminSection) {
        if (section == AdminSection.LOGOUT) {
            logout()
            return
        }
        val admin = _uiState.value.currentAdmin
        if (admin != null && !admin.allowedSections().contains(section)) {
            _uiState.update { it.copy(snackbarMessage = "عدم دسترسی به بخش ${section.titleFa}") }
            return
        }
        _uiState.update { it.copy(selectedSection = section, selectedTemplateId = null) }
        when (section) {
            AdminSection.DASHBOARD -> refreshStatsOnly()
            AdminSection.FINANCIAL -> loadFinancialRecords()
            AdminSection.REPORTS -> generateReport(_uiState.value.selectedReportType)
            AdminSection.DATABASE -> checkDatabaseHealth()
            else -> Unit
        }
    }

    fun setupSuperAdmin(username: String, displayName: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authFeedback = null) }
            when (val res = adminRepo.setupInitialSuperAdmin(username, displayName, password)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            hasAnyAdmin = true,
                            isAuthenticated = true,
                            currentAdmin = res.data.admin,
                            currentSession = res.data.session,
                            selectedSection = AdminSection.DASHBOARD,
                            snackbarMessage = "حساب مدیر کل ایجاد شد و ورود با موفقیت انجام شد"
                        )
                    }
                    syncLiveTelemetry()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, authFeedback = res.message) }
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authFeedback = null) }
            when (val res = adminRepo.login(username, password)) {
                is ApiResult.Success -> {
                    val firstAllowed = res.data.admin.allowedSections()
                        .firstOrNull { it != AdminSection.LOGOUT } ?: AdminSection.DASHBOARD
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAuthenticated = true,
                            currentAdmin = res.data.admin,
                            currentSession = res.data.session,
                            selectedSection = if (res.data.admin.allowedSections().contains(AdminSection.DASHBOARD)) AdminSection.DASHBOARD else firstAllowed,
                            snackbarMessage = "خوش آمدید ${res.data.admin.displayName}"
                        )
                    }
                    syncLiveTelemetry()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, authFeedback = res.message) }
            }
        }
    }

    fun logout() {
        val tok = _uiState.value.currentSession?.token.orEmpty()
        viewModelScope.launch {
            adminRepo.logout(tok)
            _uiState.update {
                it.copy(
                    isAuthenticated = false,
                    currentAdmin = null,
                    currentSession = null,
                    selectedTemplateId = null,
                    snackbarMessage = "خروج امن از پنل مدیریت انجام شد"
                )
            }
        }
    }

    fun logoutAllSessions() {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.logoutAllSessions(ctx)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isAuthenticated = false,
                        currentAdmin = null,
                        currentSession = null,
                        snackbarMessage = "تمامی نشست‌های فعال ابطال شدند"
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun changeOwnPassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.changeOwnPassword(ctx, currentPassword, newPassword)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "رمز عبور با موفقیت تغییر یافت") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun refreshStatsOnly() {
        viewModelScope.launch {
            val stats = adminRepo.buildDashboardStats(deployedBots.value)
            _uiState.update { it.copy(dashboardStats = stats) }
        }
    }

    fun syncLiveTelemetry() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingTelemetry = true) }
            when (val res = adminRepo.syncLiveTelemetry(deployedBots.value)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isSyncingTelemetry = false,
                        dashboardStats = res.data,
                        snackbarMessage = "آمار زنده از کلادفلر و KV همگام‌سازی شد"
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSyncingTelemetry = false, snackbarMessage = res.message) }
            }
        }
    }

    fun chartSeries(range: TimeRangeFilter) = adminRepo.buildChartSeries(snapshots.value, range)

    // --- Template Management ---
    fun openTemplateDedicatedWorkspace(templateId: String?) {
        _uiState.update { it.copy(selectedTemplateId = templateId, templateInsights = null) }
        if (templateId != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingTemplateInsights = true) }
                val insights = adminRepo.loadTemplateDedicatedInsights(templateId, deployedBots.value)
                _uiState.update { it.copy(isLoadingTemplateInsights = false, templateInsights = insights) }
            }
        }
    }

    fun saveTemplateConfig(config: TemplateConfigEntity) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.saveTemplateConfig(ctx, config)) {
                is ApiResult.Success -> {
                    refreshStatsOnly()
                    _uiState.update { it.copy(snackbarMessage = "تنظیمات قالب «${config.customTitle}» ذخیره شد") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    // --- Bot Management ---
    fun toggleBotActive(bot: DeployedBotEntity, active: Boolean) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.setBotActiveStateAsAdmin(ctx, bot, active)) {
                is ApiResult.Success -> {
                    refreshStatsOnly()
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = if (active) "ربات فعال شد" else "ربات متوقف شد") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun restartBot(bot: DeployedBotEntity) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.restartBotAsAdmin(ctx, bot)) {
                is ApiResult.Success -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun deleteBot(bot: DeployedBotEntity, deleteRemote: Boolean) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.deleteBotAsAdmin(ctx, bot, deleteRemote)) {
                is ApiResult.Success -> {
                    refreshStatsOnly()
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "ربات با موفقیت حذف شد") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    // --- User & Subscription Governance ---
    fun updateUserGovernance(
        userId: String,
        isBanned: Boolean,
        maxBotsLimit: Int,
        maxDailyRequests: Int,
        roleLabel: String,
        subscriptionPlan: String,
        durationDays: Int
    ) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.updateUserGovernance(ctx, userId, isBanned, maxBotsLimit, maxDailyRequests, roleLabel, subscriptionPlan, durationDays)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "اطلاعات کاربر بروزرسانی شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    // --- Financials ---
    fun loadFinancialRecords() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFinancials = true) }
            val records = adminRepo.loadFinancialRecords(deployedBots.value)
            _uiState.update { it.copy(isLoadingFinancials = false, financialRecords = records) }
        }
    }

    fun reviewFinancialRecord(record: FinancialRecord, decision: String, reason: String) {
        val bot = deployedBots.value.firstOrNull { it.id == record.sourceBotId } ?: return
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.reviewFinancialRecord(ctx, record, bot, decision, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    loadFinancialRecords()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    // --- Messaging ---
    fun sendBroadcast(
        targetType: String,
        selectedUserIds: List<String>,
        platform: BotPlatform,
        title: String,
        body: String
    ) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.sendAdminBroadcast(ctx, targetType, selectedUserIds, platform, title, body, deployedBots.value)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        snackbarMessage = "ارسال انجام شد: ${res.data.sentCount} موفق | ${res.data.failedCount} ناموفق"
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    // --- Platforms & External APIs ---
    fun probePlatform(platformName: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.probePlatform(ctx, platformName, deployedBots.value)) {
                is ApiResult.Success -> _uiState.update { it.copy(isBusy = false, snackbarMessage = "${platformName}: ${res.data.lastStatus}") }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun savePlatformConfig(
        platformName: String,
        apiBaseUrl: String,
        newRawToken: String?,
        pollingSec: Int,
        autoRepair: Boolean,
        proxyEnabled: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.updatePlatformConfig(ctx, platformName, apiBaseUrl, newRawToken, pollingSec, autoRepair, proxyEnabled, notes)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "تنظیمات $platformName با رمزنگاری امن ذخیره شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun saveExternalApi(
        id: String?,
        name: String,
        provider: String,
        endpointUrl: String,
        rawApiKey: String?,
        isEnabled: Boolean,
        rateLimitPerMin: Int
    ) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.saveExternalApi(ctx, id, name, provider, endpointUrl, rawApiKey, isEnabled, rateLimitPerMin)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "تنظیمات API با رمزنگاری ذخیره شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun testExternalApi(apiId: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.testExternalApi(ctx, apiId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isBusy = false, snackbarMessage = "${res.data.name}: ${res.data.lastStatus} (${res.data.lastLatencyMs}ms)") }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun deleteExternalApi(apiId: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.deleteExternalApi(ctx, apiId)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "سرویس API حذف شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    // --- Reports, Logs, Admins, Database, Notifications, Settings ---
    fun generateReport(type: ReportType) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedReportType = type, isBusy = true) }
            val rep = adminRepo.generateReport(type, deployedBots.value)
            _uiState.update { it.copy(isBusy = false, currentReport = rep) }
        }
    }

    fun shareExportedText(fileName: String, content: String, mimeType: String) {
        runCatching {
            val ctx = getApplication<Application>()
            val file = AdminReportingAndBackup.writeExportToCacheFile(ctx, fileName, content)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "ارسال یا ذخیره فایل $fileName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(chooser)
        }.onFailure { err ->
            _uiState.update { it.copy(snackbarMessage = "خطا در خروجی فایل: ${err.localizedMessage}") }
        }
    }

    fun purgeLogs(daysToKeep: Int) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.purgeOldLogs(ctx, daysToKeep)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "${res.data} لاگ پاک‌سازی شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun saveManager(
        existingId: String?,
        username: String,
        displayName: String,
        role: AdminRole,
        permissions: Set<AdminSection>,
        passwordOrNull: String?,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.createOrUpdateManager(ctx, existingId, username, displayName, role, permissions, passwordOrNull, isActive)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "حساب مدیر ذخیره شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun deleteManager(managerId: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.deleteManager(ctx, managerId)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "مدیر حذف شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun checkDatabaseHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingDbHealth = true) }
            val report = adminRepo.checkDatabaseHealth(deployedBots.value)
            _uiState.update { it.copy(isCheckingDbHealth = false, databaseHealth = report) }
        }
    }

    fun createBackup(title: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.createBackup(ctx, title, deployedBots.value)) {
                is ApiResult.Success -> _uiState.update { it.copy(isBusy = false, snackbarMessage = "نسخه پشتیبان «${res.data.title}» ایجاد شد") }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun restoreBackup(payloadJson: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.restoreBackup(ctx, payloadJson)) {
                is ApiResult.Success -> {
                    refreshStatsOnly()
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun deleteBackup(backupId: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.deleteBackup(ctx, backupId)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "نسخه پشتیبان حذف شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun saveSettings(settings: SystemSettingsEntity) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.updateSystemSettings(ctx, settings)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "تنظیمات سیستم ذخیره و اعمال شد") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun markNotificationRead(id: String) = viewModelScope.launch { adminRepo.markNotificationRead(id) }
    fun markAllNotificationsRead() = viewModelScope.launch { adminRepo.markAllNotificationsRead() }
    fun deleteNotification(id: String) = viewModelScope.launch { adminRepo.deleteNotification(id) }
}
