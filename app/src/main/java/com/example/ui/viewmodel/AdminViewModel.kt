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
import com.example.domain.model.BotAiPlan
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotStoreProduct
import com.example.domain.model.DatabaseHealthReport
import com.example.domain.model.FinancialRecord
import com.example.domain.model.GeneratedReport
import com.example.domain.model.ReportType
import com.example.domain.model.TemplateDedicatedInsights
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.domain.model.TimeRangeFilter
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID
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
    val selectedTemplateBotId: String? = null,
    val templateInsights: TemplateDedicatedInsights? = null,
    val isLoadingTemplateInsights: Boolean = false,
    val templateWorkspace: TemplateWorkspaceSnapshot? = null,
    val isLoadingTemplateWorkspace: Boolean = false,
    val templateReport: GeneratedReport? = null,
    val resolvedReceiptUrl: String? = null,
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
    fun openTemplateDedicatedWorkspace(templateId: String?, targetBotId: String? = null) {
        _uiState.update {
            it.copy(
                selectedTemplateId = templateId,
                selectedTemplateBotId = targetBotId,
                templateInsights = null,
                templateWorkspace = null,
                templateReport = null
            )
        }
        if (templateId != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingTemplateInsights = true, isLoadingTemplateWorkspace = true) }
                val insights = adminRepo.loadTemplateDedicatedInsights(templateId, deployedBots.value)
                val ws = adminRepo.templateWorkspace.loadWorkspace(templateId, deployedBots.value, targetBotId)
                _uiState.update {
                    it.copy(
                        isLoadingTemplateInsights = false,
                        isLoadingTemplateWorkspace = false,
                        templateInsights = insights,
                        templateWorkspace = ws
                    )
                }
            }
        }
    }

    fun reloadCurrentTemplateWorkspace(targetBotId: String? = _uiState.value.selectedTemplateBotId) {
        val tid = _uiState.value.selectedTemplateId ?: return
        openTemplateDedicatedWorkspace(tid, targetBotId)
    }

    fun saveTemplateConfig(config: TemplateConfigEntity) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.saveTemplateConfig(ctx, config)) {
                is ApiResult.Success -> {
                    refreshStatsOnly()
                    reloadCurrentTemplateWorkspace()
                    _uiState.update { it.copy(snackbarMessage = "تنظیمات قالب «${config.customTitle}» ذخیره شد") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun saveTemplateModuleRecord(
        templateId: String,
        botId: String,
        existingId: String?,
        recordType: String,
        title: String,
        subtitle: String,
        payloadJson: String,
        isEnabled: Boolean = true
    ) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.saveModuleRecord(ctx, templateId, botId, existingId, recordType, title, subtitle, payloadJson, isEnabled)) {
                is ApiResult.Success -> {
                    reloadCurrentTemplateWorkspace()
                    _uiState.update { it.copy(snackbarMessage = "رکورد «$title» در فضای مستقل قالب ذخیره شد") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun deleteTemplateModuleRecord(templateId: String, recordId: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.deleteModuleRecord(ctx, templateId, recordId)) {
                is ApiResult.Success -> {
                    reloadCurrentTemplateWorkspace()
                    _uiState.update { it.copy(snackbarMessage = "رکورد حذف شد") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun applyTemplateExtraConfig(templateId: String, targetBotId: String?, updates: Map<String, String>) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.templateWorkspace.applyExtraConfigToTemplateBots(ctx, templateId, targetBotId, deployedBots.value, updates)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun adjustWorldWarPlayer(bot: DeployedBotEntity, userId: String, coinsDelta: Long, oilDelta: Long, steelDelta: Long, ban: Boolean) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            _uiState.update { it.copy(isBusy = true) }
            when (val res = adminRepo.templateWorkspace.adjustWorldWarPlayerInKv(ctx, bot, userId, coinsDelta, oilDelta, steelDelta, ban)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun adjustQuizScore(bot: DeployedBotEntity, userId: String, delta: Int, reason: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.adjustQuizScoreInKv(ctx, bot, userId, delta, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun adjustReferralCount(bot: DeployedBotEntity, referrerId: String, delta: Int, reason: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.adjustReferralPointsInKv(ctx, bot, referrerId, delta, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun clearBotKvKey(templateId: String, bot: DeployedBotEntity, kvKey: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.clearKvKeySafely(ctx, templateId, bot, kvKey)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun addStoreProductForTemplate(bot: DeployedBotEntity, name: String, price: String, desc: String) {
        viewModelScope.launch {
            if (bot.kvNamespaceId.isBlank()) {
                _uiState.update { it.copy(snackbarMessage = "دیتابیس KV متصل نیست") }
                return@launch
            }
            _uiState.update { it.copy(isBusy = true) }
            val existing = (botRepository.loadStoreProducts(bot.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
            val next = existing + BotStoreProduct("p_${UUID.randomUUID().toString().take(6)}", name.trim(), price.trim(), desc.trim())
            when (val res = botRepository.saveStoreProducts(bot.kvNamespaceId, next)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "محصول «$name» در KV فروشگاه ثبت شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun deleteStoreProductForTemplate(bot: DeployedBotEntity, productId: String) {
        viewModelScope.launch {
            if (bot.kvNamespaceId.isBlank()) return@launch
            val existing = (botRepository.loadStoreProducts(bot.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
            when (val res = botRepository.saveStoreProducts(bot.kvNamespaceId, existing.filterNot { it.id == productId })) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "محصول حذف شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun updateStoreOrderStatusForTemplate(bot: DeployedBotEntity, orderId: String, nextStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = botRepository.updateStoreOrderStatus(bot, orderId, nextStatus)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun inspectMediaReceipt(bot: DeployedBotEntity, platform: String, fileId: String) {
        viewModelScope.launch {
            when (val res = botRepository.resolveMediaFileUrl(bot, platform, fileId)) {
                is ApiResult.Success -> _uiState.update { it.copy(resolvedReceiptUrl = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun clearResolvedReceiptUrl() = _uiState.update { it.copy(resolvedReceiptUrl = null) }

    fun replySupportTicketForTemplate(bot: DeployedBotEntity, ticketId: String, reply: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = botRepository.replySupportTicket(bot, ticketId, reply)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun saveAutoReplyRuleForTemplate(bot: DeployedBotEntity, keyword: String, replyText: String, remove: Boolean = false) {
        viewModelScope.launch {
            if (bot.kvNamespaceId.isBlank()) return@launch
            val cur = (botRepository.loadAutoRules(bot.kvNamespaceId) as? ApiResult.Success)?.data?.toMutableMap() ?: mutableMapOf()
            if (remove) cur.remove(keyword) else cur[keyword.trim()] = replyText.trim()
            when (val res = botRepository.saveAutoRules(bot.kvNamespaceId, cur)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = if (remove) "قانون حذف شد" else "قانون پاسخ خودکار ثبت شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun saveAiPlanForTemplate(bot: DeployedBotEntity, name: String, price: String, credits: Int, days: Int, unlimited: Boolean) {
        viewModelScope.launch {
            if (bot.kvNamespaceId.isBlank()) return@launch
            val cur = (botRepository.loadAiPlans(bot.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
            val next = cur + BotAiPlan("vip_${UUID.randomUUID().toString().take(5)}", name.trim(), price.trim(), credits, days, unlimited)
            when (val res = botRepository.saveAiPlans(bot.kvNamespaceId, next)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "پلن VIP «$name» در KV ثبت شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun deleteAiPlanForTemplate(bot: DeployedBotEntity, planId: String) {
        viewModelScope.launch {
            if (bot.kvNamespaceId.isBlank()) return@launch
            val cur = (botRepository.loadAiPlans(bot.kvNamespaceId) as? ApiResult.Success)?.data.orEmpty()
            when (val res = botRepository.saveAiPlans(bot.kvNamespaceId, cur.filterNot { it.id == planId })) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "پلن حذف شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun approveOrRejectAiOrderForTemplate(bot: DeployedBotEntity, orderId: String, approve: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = botRepository.approveOrRejectAiOrder(bot, orderId, approve)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun grantAiCreditsForTemplate(bot: DeployedBotEntity, userId: String, credits: Int, days: Int, unlimited: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = botRepository.grantManualAiCredits(bot, userId.trim(), userId.trim(), bot.platformName.lowercase(), credits, days, unlimited)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
            }
        }
    }

    fun deleteUploadedFileForTemplate(bot: DeployedBotEntity, code: String) {
        viewModelScope.launch {
            if (bot.kvNamespaceId.isBlank()) return@launch
            when (val res = botRepository.deleteUploadedFile(bot.kvNamespaceId, code)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "فایل $code حذف شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun redeployWorkerCodeForTemplate(bot: DeployedBotEntity, newScript: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val out = botRepository.updateBotScriptAndRedeploy(bot, newScript)
            _uiState.update { it.copy(isBusy = false, snackbarMessage = out.summaryMessage) }
            reloadCurrentTemplateWorkspace()
        }
    }

    fun probeTemplateExternalUrl(url: String) {
        viewModelScope.launch {
            when (val res = adminRepo.templateWorkspace.probeUrlHealth(url)) {
                is ApiResult.Success -> _uiState.update { it.copy(snackbarMessage = "سرویس سالم است: HTTP ${res.data.first} (${res.data.second}ms)") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = "خطا در تست سرویس: ${res.message}") }
            }
        }
    }

    fun createTemplateBackup(templateId: String, versionLabel: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.createTemplateBackup(ctx, templateId, versionLabel)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "نسخه پشتیبان ${res.data.versionLabel} ذخیره شد") }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun restoreTemplateBackup(templateId: String, backupId: String) {
        viewModelScope.launch {
            val ctx = mutationCtx() ?: return@launch
            when (val res = adminRepo.templateWorkspace.restoreTemplateBackup(ctx, templateId, backupId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = res.data) }
                    reloadCurrentTemplateWorkspace()
                }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun generateTemplateReport(type: ReportType) {
        val ws = _uiState.value.templateWorkspace ?: return
        viewModelScope.launch {
            val rep = adminRepo.templateWorkspace.generateTemplateReport(ws.spec.templateId, type, ws)
            _uiState.update { it.copy(templateReport = rep) }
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

    fun syncRealUsersFromBots() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, snackbarMessage = "در حال همگام‌سازی کاربران واقعی از ربات‌ها...") }
            when (val res = adminRepo.syncRealUsersFromBots()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        snackbarMessage = "همگام‌سازی انجام شد: ${res.data.usersImported} کاربر واقعی از ${res.data.botsScanned} ربات\n" + res.data.details.joinToString(" | ")
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, snackbarMessage = res.message) }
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
