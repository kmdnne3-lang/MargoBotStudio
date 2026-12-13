package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CloudflareCredentials
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotEntity
import com.example.data.local.MargoDatabase
import com.example.data.repository.BotRepository
import com.example.data.repository.DeployBotOutcome
import com.example.data.repository.DeployBotRequest
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.ApiResult
import com.example.domain.model.BotAiOrder
import com.example.domain.model.BotAiPlan
import com.example.domain.model.BotAiUserSummary
import com.example.domain.model.BotBroadcastUser
import com.example.domain.model.BotCategory
import com.example.domain.model.BotIdentity
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotStoreOrder
import com.example.domain.model.BotStoreProduct
import com.example.domain.model.BotSupportTicket
import com.example.domain.model.BotTemplate
import com.example.domain.model.BotUploadedFile
import com.example.domain.model.CloudflareAccount
import com.example.domain.model.CloudflareKvPair
import com.example.domain.model.CloudflareWorkerSummary
import com.example.domain.model.WebhookDiagnostic
import com.example.domain.model.WorkerLogEntry
import com.example.service.RubikaBridgeService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

data class MargoUiState(
    val selectedCategory: BotCategory = BotCategory.ALL,
    val selectedPlatformFilter: BotPlatform? = null,
    val searchQuery: String = "",
    val isConnectingCf: Boolean = false,
    val cfFeedbackMessage: String? = null,
    val cfAccounts: List<CloudflareAccount> = emptyList(),
    val isSyncingWorkers: Boolean = false,
    val remoteWorkersCount: Int = 0,
    val remoteWorkers: List<CloudflareWorkerSummary> = emptyList(),
    val isDeploying: Boolean = false,
    val lastDeployOutcome: DeployBotOutcome? = null,
    val tokenCheckStatus: String? = null,
    val isCheckingToken: Boolean = false,
    val activeBotDiagnostics: List<WebhookDiagnostic> = emptyList(),
    val isRunningDiagnostics: Boolean = false,
    val testConsoleOutput: String? = null,
    val isTestingConsole: Boolean = false,
    val isRubikaBridgeActive: Boolean = false,
    val isAutoBridgeRunning: Boolean = false,
    val activeAutoBridgeBotsCount: Int = 0,
    val rubikaBridgeBotId: String? = null,
    val rubikaBridgeBotName: String? = null,
    val rubikaBridgeStatus: String? = null,
    val rubikaBridgeForwardedCount: Int = 0,
    val rubikaBridgeOffsets: Map<String, String> = emptyMap(),
    val kvKeys: List<String> = emptyList(),
    val selectedKvPair: CloudflareKvPair? = null,
    val isLoadingKv: Boolean = false,
    val structuredLogs: List<WorkerLogEntry> = emptyList(),
    val isLoadingLogs: Boolean = false,
    val isTogglingWorkerState: Boolean = false,
    val isManagingContent: Boolean = false,
    val storeProducts: List<BotStoreProduct> = emptyList(),
    val storeOrders: List<BotStoreOrder> = emptyList(),
    val aiPlans: List<BotAiPlan> = emptyList(),
    val aiOrders: List<BotAiOrder> = emptyList(),
    val aiUsers: List<BotAiUserSummary> = emptyList(),
    val uploadedFiles: List<BotUploadedFile> = emptyList(),
    val resolvedReceiptUrl: String? = null,
    val customRateApiTestOutput: String? = null,
    val supportTickets: List<BotSupportTicket> = emptyList(),
    val autoRules: Map<String, String> = emptyMap(),
    val broadcastUsers: List<BotBroadcastUser> = emptyList(),
    val contentStatusMessage: String? = null,
    val snackbarMessage: String? = null
)

class MargoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BotRepository(
        credentialsStore = CredentialsStore(application),
        botDao = MargoDatabase.getInstance(application).deployedBotDao()
    )

    val credentials: StateFlow<CloudflareCredentials> = repository.credentialsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudflareCredentials())

    val deployedBots: StateFlow<List<DeployedBotEntity>> = repository.deployedBotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(MargoUiState())
    val uiState: StateFlow<MargoUiState> = _uiState.asStateFlow()

    private var rubikaBridgeJob: Job? = null
    private var autoBridgeJob: Job? = null
    private val preparedPollingBotIds = mutableSetOf<String>()

    val templates: List<BotTemplate> = BotTemplateCatalog.allTemplates

    init {
        startAutoRubikaBridgeObserver()
    }

    private fun startAutoRubikaBridgeObserver() {
        viewModelScope.launch {
            combine(
                repository.credentialsFlow,
                repository.deployedBotsFlow
            ) { creds, bots ->
                creds.autoRubikaBridge to bots.filter { it.rubikaToken.isNotBlank() && it.isActive }
            }
                .distinctUntilChanged { a, b ->
                    a.first == b.first &&
                        a.second.map { it.id + it.rubikaToken + it.workerUrl } ==
                        b.second.map { it.id + it.rubikaToken + it.workerUrl }
                }
                .collect { (autoEnabled, rubikaBots) ->
                    autoBridgeJob?.cancel()
                    autoBridgeJob = null
                    if (!autoEnabled || rubikaBots.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isAutoBridgeRunning = false,
                                activeAutoBridgeBotsCount = 0,
                                isRubikaBridgeActive = rubikaBridgeJob?.isActive == true
                            )
                        }
                        if (rubikaBridgeJob?.isActive != true) {
                            RubikaBridgeService.stop(getApplication())
                        }
                        return@collect
                    }

                    // Keep one unified always-on auto bridge for all active Rubika bots
                    rubikaBridgeJob?.cancel()
                    rubikaBridgeJob = null
                    _uiState.update {
                        it.copy(
                            isAutoBridgeRunning = true,
                            isRubikaBridgeActive = true,
                            activeAutoBridgeBotsCount = rubikaBots.size,
                            rubikaBridgeBotId = rubikaBots.firstOrNull()?.id,
                            rubikaBridgeBotName = if (rubikaBots.size == 1) rubikaBots.first().displayName else "${rubikaBots.size} ربات روبیکا",
                            rubikaBridgeStatus = "🟢 پل زنده خودکار فعال برای ${rubikaBots.size} ربات روبیکا (پاسخ آنی)"
                        )
                    }
                    RubikaBridgeService.startOrUpdate(
                        getApplication(),
                        "پل زنده خودکار برای ${rubikaBots.size} ربات روبیکا فعال است"
                    )

                    autoBridgeJob = viewModelScope.launch {
                        for (b in rubikaBots) {
                            if (preparedPollingBotIds.add(b.id)) {
                                repository.rubikaApi.clearWebhookEndpoints(b.rubikaToken, b.workerUrl)
                            }
                        }
                        while (isActive) {
                            var cycleReplied = 0
                            var cycleReceived = 0
                            var lastCycleErr = ""
                            for (b in rubikaBots) {
                                if (!isActive) break
                                val offset = _uiState.value.rubikaBridgeOffsets[b.id]
                                when (val res = repository.pollRubikaAndForwardToWorker(b, offset)) {
                                    is ApiResult.Success -> {
                                        val r = res.data
                                        cycleReplied += r.repliedCount
                                        cycleReceived += r.receivedCount
                                        if (r.lastError.isNotBlank()) lastCycleErr = r.lastError
                                        if (r.nextOffsetId.isNotBlank()) {
                                            _uiState.update {
                                                it.copy(rubikaBridgeOffsets = it.rubikaBridgeOffsets + (b.id to r.nextOffsetId))
                                            }
                                        }
                                    }
                                    is ApiResult.Error -> {
                                        lastCycleErr = res.message
                                    }
                                }
                            }
                            if (cycleReplied > 0 || lastCycleErr.isNotBlank()) {
                                _uiState.update {
                                    val total = it.rubikaBridgeForwardedCount + cycleReplied
                                    val status = if (lastCycleErr.isNotBlank() && cycleReplied == 0) {
                                        "⚠️ پل زنده خودکار: $lastCycleErr"
                                    } else {
                                        "🟢 پل زنده خودکار (${rubikaBots.size} ربات) — پاسخ‌های ارسالی: $total"
                                    }
                                    it.copy(
                                        rubikaBridgeForwardedCount = total,
                                        rubikaBridgeStatus = status
                                    )
                                }
                                if (cycleReplied > 0) {
                                    RubikaBridgeService.startOrUpdate(
                                        getApplication(),
                                        "فعال (${rubikaBots.size} ربات) • پاسخ‌های ارسالی: ${_uiState.value.rubikaBridgeForwardedCount}"
                                    )
                                }
                            }
                            delay(if (cycleReceived > 0) 600L else 1200L)
                        }
                    }
                }
        }
    }

    fun setAutoRubikaBridge(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoRubikaBridge(enabled)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (enabled) "پل زنده خودکار و همیشگی روبیکا فعال شد" else "حالت خودکار پل زنده غیرفعال شد"
                )
            }
        }
    }

    fun setCategory(category: BotCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setPlatformFilter(platform: BotPlatform?) {
        _uiState.update { it.copy(selectedPlatformFilter = platform) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(enabled) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearDeployOutcome() {
        _uiState.update { it.copy(lastDeployOutcome = null) }
    }

    fun clearTokenCheck() {
        _uiState.update { it.copy(tokenCheckStatus = null) }
    }

    fun clearTestConsole() {
        _uiState.update { it.copy(testConsoleOutput = null) }
    }

    fun connectCloudflare(apiToken: String, manualAccountId: String, manualSubdomain: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isConnectingCf = true, cfFeedbackMessage = null) }
            when (val res = repository.verifyAndConnectCloudflare(apiToken, manualAccountId, manualSubdomain)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isConnectingCf = false,
                            cfFeedbackMessage = "✅ اتصال کلادفلر برقرار شد (${res.data.accountName})",
                            snackbarMessage = "کلادفلر با موفقیت متصل شد"
                        )
                    }
                    syncWorkersFromCloudflare()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isConnectingCf = false,
                            cfFeedbackMessage = "❌ ${res.message}"
                        )
                    }
                }
            }
        }
    }

    fun disconnectCloudflare() {
        viewModelScope.launch {
            repository.clearCloudflareCredentials()
            _uiState.update {
                it.copy(
                    cfFeedbackMessage = "اتصال کلادفلر قطع شد.",
                    remoteWorkers = emptyList(),
                    remoteWorkersCount = 0
                )
            }
        }
    }

    fun fetchCloudflareAccounts(apiToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isConnectingCf = true) }
            when (val res = repository.fetchAccounts(apiToken)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isConnectingCf = false,
                        cfAccounts = res.data,
                        cfFeedbackMessage = "${res.data.size} اکانت کلادفلر پیدا شد."
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isConnectingCf = false, cfFeedbackMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun syncWorkersFromCloudflare() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingWorkers = true) }
            when (val res = repository.syncRemoteWorkers()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isSyncingWorkers = false,
                        remoteWorkers = res.data,
                        remoteWorkersCount = res.data.size,
                        snackbarMessage = "${res.data.size} ورکر از کلادفلر همگام‌سازی شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSyncingWorkers = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun verifySingleBotToken(platform: BotPlatform, token: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingToken = true, tokenCheckStatus = null) }
            when (val res = repository.validateBotToken(platform, token)) {
                is ApiResult.Success -> {
                    val id: BotIdentity = res.data
                    _uiState.update {
                        it.copy(
                            isCheckingToken = false,
                            tokenCheckStatus = "✅ توکن ${platform.labelFa} معتبر است: ${id.title} (@${id.username})"
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingToken = false,
                            tokenCheckStatus = "❌ ${res.message}"
                        )
                    }
                }
            }
        }
    }

    fun deployBot(request: DeployBotRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeploying = true, lastDeployOutcome = null) }
            val outcome = repository.deployBot(request)
            _uiState.update {
                it.copy(
                    isDeploying = false,
                    lastDeployOutcome = outcome,
                    snackbarMessage = outcome.summaryMessage
                )
            }
        }
    }

    fun repairWebhooks(bot: DeployedBotEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDiagnostics = true) }
            when (val res = repository.repairBotWebhooks(bot)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isRunningDiagnostics = false,
                        testConsoleOutput = "✅ وب‌هوک‌ها بروزرسانی شد:\n${res.data}",
                        snackbarMessage = "وب‌هوک ربات تعمیر و ثبت شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isRunningDiagnostics = false,
                        testConsoleOutput = "❌ خطا در ثبت وب‌هوک:\n${res.message}",
                        snackbarMessage = "خطا در تعمیر وب‌هوک"
                    )
                }
            }
        }
    }

    fun checkBotDiagnostics(bot: DeployedBotEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDiagnostics = true, activeBotDiagnostics = emptyList()) }
            val diags = repository.runDiagnostics(bot)
            _uiState.update { it.copy(isRunningDiagnostics = false, activeBotDiagnostics = diags) }
        }
    }

    fun pingWorker(workerUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            when (val res = repository.cloudflareApi.pingWorkerHealth(workerUrl)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "✅ پاسخ سلامت ورکر:\n${res.data}")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "❌ ${res.message}")
                }
            }
        }
    }

    fun fetchWorkerLogs(workerUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            when (val res = repository.fetchWorkerLogs(workerUrl)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "📋 لاگ‌های زنده ورکر:\n${res.data}")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "❌ ${res.message}")
                }
            }
        }
    }

    fun triggerWorkerRubikaPoll(workerUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            when (val res = repository.triggerWorkerRubikaPoll(workerUrl)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "🔄 نتیجه پولینگ از سرور کلادفلر:\n${res.data}")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "❌ ${res.message}")
                }
            }
        }
    }

    fun pollRubikaOnce(bot: DeployedBotEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            // Ensure Rubika is not locking updates behind an unreachable webhook
            repository.switchRubikaToPollingMode(bot)
            val currentOffset = _uiState.value.rubikaBridgeOffsets[bot.id]
            when (val res = repository.pollRubikaAndForwardToWorker(bot, currentOffset)) {
                is ApiResult.Success -> {
                    val r = res.data
                    _uiState.update {
                        val nextOffsets = if (r.nextOffsetId.isNotBlank()) {
                            it.rubikaBridgeOffsets + (bot.id to r.nextOffsetId)
                        } else it.rubikaBridgeOffsets
                        val errPart = if (r.lastError.isNotBlank()) "\n⚠️ خطای ارسال پاسخ: ${r.lastError}" else ""
                        it.copy(
                            isTestingConsole = false,
                            rubikaBridgeOffsets = nextOffsets,
                            rubikaBridgeForwardedCount = it.rubikaBridgeForwardedCount + r.repliedCount,
                            rubikaBridgeStatus = "✅ دریافت: ${r.receivedCount} پیام | پاسخ ارسال‌شده: ${r.repliedCount}$errPart",
                            testConsoleOutput = "✅ دریافت getUpdates از روبیکا انجام شد:\nپیام‌های دریافتی: ${r.receivedCount}\nپاسخ‌های ارسالی: ${r.repliedCount}\nOffset: ${r.nextOffsetId.ifBlank { "-" }}$errPart"
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isTestingConsole = false,
                        rubikaBridgeStatus = "❌ ${res.message}",
                        testConsoleOutput = "❌ خطا در دریافت از روبیکا:\n${res.message}"
                    )
                }
            }
        }
    }

    fun toggleRubikaBridge(bot: DeployedBotEntity) {
        if (credentials.value.autoRubikaBridge) {
            if (_uiState.value.isAutoBridgeRunning) {
                setAutoRubikaBridge(false)
                return
            }
        }
        if (_uiState.value.isRubikaBridgeActive && _uiState.value.rubikaBridgeBotId == bot.id) {
            stopRubikaBridge()
            return
        }
        rubikaBridgeJob?.cancel()
        _uiState.update {
            it.copy(
                isRubikaBridgeActive = true,
                rubikaBridgeBotId = bot.id,
                rubikaBridgeBotName = bot.displayName,
                rubikaBridgeStatus = "🔄 در حال فعال‌سازی دریافت سریع پیام‌ها (getUpdates)..."
            )
        }
        RubikaBridgeService.startOrUpdate(getApplication(), "پل زنده فعال برای ${bot.displayName}")
        rubikaBridgeJob = viewModelScope.launch {
            val clearRes = repository.switchRubikaToPollingMode(bot)
            if (clearRes is ApiResult.Error) {
                _uiState.update {
                    it.copy(rubikaBridgeStatus = "⚠️ هشدار تنظیم وب‌هوک: ${clearRes.message}")
                }
            }
            while (isActive) {
                val offset = _uiState.value.rubikaBridgeOffsets[bot.id]
                var gotUpdates = false
                when (val res = repository.pollRubikaAndForwardToWorker(bot, offset)) {
                    is ApiResult.Success -> {
                        val r = res.data
                        gotUpdates = r.receivedCount > 0
                        _uiState.update {
                            val total = it.rubikaBridgeForwardedCount + r.repliedCount
                            val nextOffsets = if (r.nextOffsetId.isNotBlank()) {
                                it.rubikaBridgeOffsets + (bot.id to r.nextOffsetId)
                            } else it.rubikaBridgeOffsets
                            val msg = when {
                                r.lastError.isNotBlank() -> "⚠️ خطا در ارسال پاسخ: ${r.lastError}"
                                r.repliedCount > 0 -> "✅ ${r.repliedCount} پاسخ سریع به روبیکا ارسال شد (مجموع: $total)"
                                r.receivedCount > 0 -> "📥 ${r.receivedCount} رویداد دریافت شد"
                                else -> "🟢 پل زنده فعال برای ${bot.displayName} — پاسخ آنی (پاسخ‌های ارسالی: $total)"
                            }
                            it.copy(
                                rubikaBridgeOffsets = nextOffsets,
                                rubikaBridgeForwardedCount = total,
                                rubikaBridgeStatus = msg
                            )
                        }
                    }
                    is ApiResult.Error -> {
                        _uiState.update {
                            it.copy(rubikaBridgeStatus = "⚠️ خطا در پل زنده: ${res.message}")
                        }
                    }
                }
                delay(if (gotUpdates) 600L else 1100L)
            }
        }
    }

    fun stopRubikaBridge() {
        rubikaBridgeJob?.cancel()
        rubikaBridgeJob = null
        autoBridgeJob?.cancel()
        autoBridgeJob = null
        if (_uiState.value.isAutoBridgeRunning) {
            viewModelScope.launch { repository.setAutoRubikaBridge(false) }
        }
        RubikaBridgeService.stop(getApplication())
        _uiState.update {
            it.copy(
                isRubikaBridgeActive = false,
                isAutoBridgeRunning = false,
                activeAutoBridgeBotsCount = 0,
                rubikaBridgeBotId = null,
                rubikaBridgeBotName = null,
                rubikaBridgeStatus = if (it.rubikaBridgeForwardedCount > 0) {
                    "پل زنده متوقف شد (مجموع پاسخ‌های ارسال‌شده: ${it.rubikaBridgeForwardedCount})"
                } else null
            )
        }
    }

    fun simulateRubikaWebhook(workerUrl: String, sampleText: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            val msgId = System.currentTimeMillis()
            val payload = """
                {
                  "update": {
                    "type": "NewMessage",
                    "chat_id": "b0TESTCHAT0001",
                    "new_message": {
                      "message_id": $msgId,
                      "text": "${sampleText.replace("\"", "\\\"")}",
                      "time": "${msgId / 1000}",
                      "is_edited": false,
                      "sender_type": "User",
                      "sender_id": "u0TESTUSER0001"
                    }
                  }
                }
            """.trimIndent()
            when (val res = repository.cloudflareApi.sendWebhookSimulation(workerUrl, "/receiveUpdate", payload)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "✅ تست دریافت آپدیت روبیکا موفق بود:\n${res.data}")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "❌ ${res.message}")
                }
            }
        }
    }

    fun simulateTelegramWebhook(workerUrl: String, sampleText: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            val msgId = System.currentTimeMillis() / 1000L
            val payload = """
                {
                  "update_id": $msgId,
                  "message": {
                    "message_id": $msgId,
                    "from": { "id": 100001, "is_bot": false, "first_name": "TestUser", "username": "margo_tester" },
                    "chat": { "id": 100001, "first_name": "TestUser", "type": "private" },
                    "date": $msgId,
                    "text": "${sampleText.replace("\"", "\\\"")}"
                  }
                }
            """.trimIndent()
            when (val res = repository.cloudflareApi.sendWebhookSimulation(workerUrl, "/telegram", payload)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "✅ تست وب‌هوک تلگرام موفق بود:\n${res.data}")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "❌ ${res.message}")
                }
            }
        }
    }

    fun sendDirectTestMessage(platform: BotPlatform, token: String, chatId: String, text: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConsole = true) }
            val workerUrl = deployedBots.value.firstOrNull { it.telegramToken == token }?.workerUrl.orEmpty()
            val res = when (platform) {
                BotPlatform.TELEGRAM -> repository.sendTelegramMessageWithFallback(workerUrl, token, chatId, text)
                BotPlatform.RUBIKA -> repository.rubikaApi.sendTestMessage(token, chatId, text)
                BotPlatform.DUAL -> ApiResult.Error("پلتفرم تلگرام یا روبیکا را انتخاب کنید.")
            }
            when (res) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "✅ ${res.data}")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isTestingConsole = false, testConsoleOutput = "❌ ${res.message}")
                }
            }
        }
    }

    fun redeployEditedScript(bot: DeployedBotEntity, newScript: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeploying = true) }
            val outcome = repository.updateBotScriptAndRedeploy(bot, newScript)
            _uiState.update {
                it.copy(
                    isDeploying = false,
                    lastDeployOutcome = outcome,
                    snackbarMessage = outcome.summaryMessage
                )
            }
        }
    }

    fun upgradeBotFromLatestTemplate(bot: DeployedBotEntity) {
        val freshScript = BotTemplateCatalog.generateWorkerScript(bot.templateId, bot.displayName)
        redeployEditedScript(bot, freshScript)
    }

    override fun onCleared() {
        rubikaBridgeJob?.cancel()
        autoBridgeJob?.cancel()
        RubikaBridgeService.stop(getApplication())
        super.onCleared()
    }

    fun fetchScriptFromCloudflare(bot: DeployedBotEntity, onLoaded: (String) -> Unit) {
        viewModelScope.launch {
            val creds = credentials.value
            when (val res = repository.cloudflareApi.getWorkerScriptContent(creds.apiToken, creds.accountId, bot.workerName)) {
                is ApiResult.Success -> onLoaded(res.data)
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    fun deleteBot(bot: DeployedBotEntity, alsoDeleteCloudflare: Boolean, onDeleted: () -> Unit) {
        viewModelScope.launch {
            when (val res = repository.deleteBot(bot, alsoDeleteCloudflare)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "ربات حذف شد") }
                    onDeleted()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(snackbarMessage = res.message) }
                }
            }
        }
    }

    fun loadKvKeys(namespaceId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingKv = true, kvKeys = emptyList(), selectedKvPair = null) }
            when (val res = repository.listKvKeys(namespaceId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoadingKv = false, kvKeys = res.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingKv = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun readKvKey(namespaceId: String, key: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingKv = true) }
            when (val res = repository.readKvValue(namespaceId, key)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoadingKv = false, selectedKvPair = res.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingKv = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun saveKvKey(namespaceId: String, key: String, value: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingKv = true) }
            when (val res = repository.writeKvValue(namespaceId, key, value)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingKv = false,
                            selectedKvPair = CloudflareKvPair(key, value),
                            snackbarMessage = "کلید KV ذخیره شد"
                        )
                    }
                    loadKvKeys(namespaceId)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingKv = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun deleteKvKey(namespaceId: String, key: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingKv = true) }
            when (val res = repository.deleteKvKey(namespaceId, key)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(isLoadingKv = false, selectedKvPair = null, snackbarMessage = "کلید حذف شد")
                    }
                    loadKvKeys(namespaceId)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingKv = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun clearContentStatus() {
        _uiState.update { it.copy(contentStatusMessage = null) }
    }

    fun resetPerBotManageState() {
        _uiState.update {
            it.copy(
                activeBotDiagnostics = emptyList(),
                testConsoleOutput = null,
                structuredLogs = emptyList(),
                storeProducts = emptyList(),
                storeOrders = emptyList(),
                aiPlans = emptyList(),
                aiOrders = emptyList(),
                aiUsers = emptyList(),
                uploadedFiles = emptyList(),
                resolvedReceiptUrl = null,
                customRateApiTestOutput = null,
                supportTickets = emptyList(),
                autoRules = emptyMap(),
                broadcastUsers = emptyList(),
                contentStatusMessage = null,
                kvKeys = emptyList(),
                selectedKvPair = null
            )
        }
    }

    fun toggleWorkerActive(bot: DeployedBotEntity, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingWorkerState = true) }
            when (val res = repository.setWorkerActiveState(bot, enabled)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isTogglingWorkerState = false,
                        snackbarMessage = if (enabled) "ورکر ربات فعال شد" else "ورکر ربات موقتاً متوقف شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isTogglingWorkerState = false,
                        snackbarMessage = "❌ ${res.message}"
                    )
                }
            }
        }
    }

    fun updateBotSettings(
        bot: DeployedBotEntity,
        displayName: String,
        platform: BotPlatform,
        telegramToken: String,
        rubikaToken: String,
        adminChatId: String,
        aiApiKey: String,
        extraConfig: Map<String, String>,
        regenerateScript: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeploying = true, lastDeployOutcome = null) }
            val outcome = repository.updateBotConfigAndRedeploy(
                bot = bot,
                displayName = displayName,
                platform = platform,
                telegramToken = telegramToken,
                rubikaToken = rubikaToken,
                adminChatId = adminChatId,
                aiApiKey = aiApiKey,
                extraConfig = extraConfig,
                regenerateTemplateScript = regenerateScript
            )
            _uiState.update {
                it.copy(
                    isDeploying = false,
                    lastDeployOutcome = outcome,
                    snackbarMessage = outcome.summaryMessage
                )
            }
        }
    }

    fun refreshStructuredLogs(workerUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLogs = true) }
            when (val res = repository.fetchStructuredWorkerLogs(workerUrl)) {
                is ApiResult.Success -> {
                    val discoveredUsers = extractUsersFromLogs(res.data)
                    _uiState.update { state ->
                        val merged = (state.broadcastUsers + discoveredUsers)
                            .distinctBy { "${it.platform.lowercase()}_${it.chatId}" }
                        state.copy(
                            isLoadingLogs = false,
                            structuredLogs = res.data,
                            broadcastUsers = merged
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingLogs = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun clearStructuredLogs(workerUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLogs = true) }
            when (val res = repository.clearWorkerLogs(workerUrl)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoadingLogs = false,
                        structuredLogs = emptyList(),
                        snackbarMessage = "لاگ‌های ورکر پاک شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingLogs = false, snackbarMessage = res.message)
                }
            }
        }
    }

    fun loadBotContentManager(bot: DeployedBotEntity) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isManagingContent = true,
                    contentStatusMessage = null
                )
            }
            val logsRes = repository.fetchStructuredWorkerLogs(bot.workerUrl)
            val logs = (logsRes as? ApiResult.Success)?.data ?: emptyList()
            val logUsers = extractUsersFromLogs(logs)

            val nsRes = repository.ensureKvNamespaceForBot(bot)
            val nsId = (nsRes as? ApiResult.Success)?.data ?: bot.kvNamespaceId

            var products = emptyList<BotStoreProduct>()
            var orders = emptyList<BotStoreOrder>()
            var aiPlans = emptyList<BotAiPlan>()
            var aiOrders = emptyList<BotAiOrder>()
            var aiUsers = emptyList<BotAiUserSummary>()
            var uploadedFiles = emptyList<BotUploadedFile>()
            var tickets = emptyList<BotSupportTicket>()
            var rules = emptyMap<String, String>()
            var kvUsers = emptyList<BotBroadcastUser>()
            var warningMsg: String? = (nsRes as? ApiResult.Error)?.message

            if (nsId.isNotBlank()) {
                kvUsers = (repository.loadBroadcastUsers(nsId) as? ApiResult.Success)?.data ?: emptyList()
                when (bot.templateId) {
                    "ai_assistant" -> {
                        when (val p = repository.loadAiPlans(nsId)) {
                            is ApiResult.Success -> aiPlans = p.data
                            is ApiResult.Error -> warningMsg = p.message
                        }
                        when (val o = repository.loadAiOrders(nsId)) {
                            is ApiResult.Success -> aiOrders = o.data
                            is ApiResult.Error -> warningMsg = warningMsg ?: o.message
                        }
                        when (val u = repository.loadAiUsers(nsId)) {
                            is ApiResult.Success -> aiUsers = u.data
                            is ApiResult.Error -> warningMsg = warningMsg ?: u.message
                        }
                    }
                    "file_uploader" -> {
                        when (val f = repository.loadUploadedFiles(nsId)) {
                            is ApiResult.Success -> uploadedFiles = f.data
                            is ApiResult.Error -> warningMsg = f.message
                        }
                    }
                    "store_panel" -> {
                        when (val p = repository.loadStoreProducts(nsId)) {
                            is ApiResult.Success -> products = p.data
                            is ApiResult.Error -> warningMsg = p.message
                        }
                        when (val o = repository.loadStoreOrders(nsId)) {
                            is ApiResult.Success -> orders = o.data
                            is ApiResult.Error -> warningMsg = warningMsg ?: o.message
                        }
                    }
                    "support_ticket" -> {
                        when (val t = repository.loadSupportTickets(nsId)) {
                            is ApiResult.Success -> tickets = t.data
                            is ApiResult.Error -> warningMsg = pOrError(t)
                        }
                    }
                    "channel_broadcaster" -> {
                        when (val r = repository.loadAutoRules(nsId)) {
                            is ApiResult.Success -> rules = r.data
                            is ApiResult.Error -> warningMsg = r.message
                        }
                    }
                }
            }

            val aiDiscovered = aiUsers.map { BotBroadcastUser(it.chatId, it.platform) }
            val mergedUsers = (kvUsers + aiDiscovered + logUsers)
                .distinctBy { "${it.platform.lowercase()}_${it.chatId}" }

            _uiState.update {
                it.copy(
                    isManagingContent = false,
                    structuredLogs = logs,
                    storeProducts = products,
                    storeOrders = orders,
                    aiPlans = aiPlans,
                    aiOrders = aiOrders,
                    aiUsers = aiUsers,
                    uploadedFiles = uploadedFiles,
                    supportTickets = tickets,
                    autoRules = rules,
                    broadcastUsers = mergedUsers,
                    contentStatusMessage = warningMsg
                )
            }
        }
    }

    private fun pOrError(res: ApiResult<*>): String? = (res as? ApiResult.Error)?.message

    private fun extractUsersFromLogs(logs: List<WorkerLogEntry>): List<BotBroadcastUser> {
        return buildList {
            logs.forEach { entry ->
                if (entry.source.startsWith("incoming:")) {
                    val plat = entry.source.removePrefix("incoming:").trim()
                    val cid = runCatching { JSONObject(entry.detail).optString("chatId") }.getOrDefault("")
                    if (cid.isNotBlank()) {
                        add(BotBroadcastUser(chatId = cid, platform = plat))
                    }
                }
            }
        }
    }

    fun addStoreProduct(bot: DeployedBotEntity, name: String, price: String, desc: String) {
        val cleanName = name.trim()
        val cleanPrice = price.trim()
        if (cleanName.isBlank() || cleanPrice.isBlank()) {
            _uiState.update { it.copy(contentStatusMessage = "نام و قیمت محصول الزامی است.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            val current = (_uiState.value.storeProducts).ifEmpty {
                (repository.loadStoreProducts(nsId) as? ApiResult.Success)?.data ?: emptyList()
            }
            val newItem = BotStoreProduct(
                id = "p" + System.currentTimeMillis().toString().takeLast(5),
                name = cleanName,
                price = cleanPrice,
                desc = desc.trim()
            )
            val updated = current + newItem
            when (val res = repository.saveStoreProducts(nsId, updated)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        storeProducts = updated,
                        contentStatusMessage = "✅ محصول «$cleanName» در دیتابیس KV ذخیره شد.",
                        snackbarMessage = "محصول جدید ثبت شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun deleteStoreProduct(bot: DeployedBotEntity, productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            val updated = _uiState.value.storeProducts.filterNot { it.id == productId }
            when (val res = repository.saveStoreProducts(nsId, updated)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        storeProducts = updated,
                        contentStatusMessage = "🗑️ محصول حذف شد."
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun updateOrderStatus(bot: DeployedBotEntity, orderId: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            when (val res = repository.updateStoreOrderStatus(bot, orderId, newStatus)) {
                is ApiResult.Success -> {
                    val refreshed = if (bot.kvNamespaceId.isNotBlank()) {
                        (repository.loadStoreOrders(bot.kvNamespaceId) as? ApiResult.Success)?.data
                            ?: _uiState.value.storeOrders
                    } else _uiState.value.storeOrders
                    _uiState.update {
                        it.copy(
                            isManagingContent = false,
                            storeOrders = refreshed,
                            contentStatusMessage = "✅ ${res.data}",
                            snackbarMessage = res.data
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun replyToTicket(bot: DeployedBotEntity, ticketId: String, replyText: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            when (val res = repository.replySupportTicket(bot, ticketId, replyText)) {
                is ApiResult.Success -> {
                    val refreshed = if (bot.kvNamespaceId.isNotBlank()) {
                        (repository.loadSupportTickets(bot.kvNamespaceId) as? ApiResult.Success)?.data
                            ?: _uiState.value.supportTickets
                    } else _uiState.value.supportTickets
                    _uiState.update {
                        it.copy(
                            isManagingContent = false,
                            supportTickets = refreshed,
                            contentStatusMessage = "✅ ${res.data}",
                            snackbarMessage = "پاسخ تیکت ارسال شد"
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun addAutoRule(bot: DeployedBotEntity, keyword: String, reply: String) {
        val cleanKey = keyword.trim()
        val cleanReply = reply.trim()
        if (cleanKey.isBlank() || cleanReply.isBlank()) {
            _uiState.update { it.copy(contentStatusMessage = "کلیدواژه و متن پاسخ را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            val next = _uiState.value.autoRules.toMutableMap().apply { put(cleanKey, cleanReply) }
            when (val res = repository.saveAutoRules(nsId, next)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        autoRules = next,
                        contentStatusMessage = "✅ قانون «$cleanKey» ذخیره شد.",
                        snackbarMessage = "قانون پاسخ خودکار ثبت شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun deleteAutoRule(bot: DeployedBotEntity, keyword: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            val next = _uiState.value.autoRules.toMutableMap().apply { remove(keyword) }
            when (val res = repository.saveAutoRules(nsId, next)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        autoRules = next,
                        contentStatusMessage = "🗑️ قانون «$keyword» حذف شد."
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun clearAnonQueue(bot: DeployedBotEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            when (val res = repository.deleteKvKey(nsId, "anon_queue")) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        contentStatusMessage = "✅ صف انتظار چت ناشناس پاک‌سازی شد.",
                        snackbarMessage = "صف چت ناشناس ریست شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun addAiPlan(
        bot: DeployedBotEntity,
        name: String,
        price: String,
        credits: Int,
        days: Int,
        unlimited: Boolean
    ) {
        val cleanName = name.trim()
        val cleanPrice = price.trim()
        if (cleanName.isBlank() || cleanPrice.isBlank()) {
            _uiState.update { it.copy(contentStatusMessage = "نام و قیمت بسته الزامی است.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            val current = _uiState.value.aiPlans.ifEmpty {
                (repository.loadAiPlans(nsId) as? ApiResult.Success)?.data ?: emptyList()
            }
            val newPlan = BotAiPlan(
                id = "vip_${System.currentTimeMillis().toString().takeLast(5)}",
                name = cleanName,
                price = cleanPrice,
                credits = if (unlimited) 99999 else credits.coerceAtLeast(1),
                days = days.coerceAtLeast(1),
                unlimited = unlimited
            )
            val updated = current + newPlan
            when (val res = repository.saveAiPlans(nsId, updated)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        aiPlans = updated,
                        contentStatusMessage = "✅ بسته اشتراک «$cleanName» ذخیره شد.",
                        snackbarMessage = "بسته اشتراک ثبت شد"
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun deleteAiPlan(bot: DeployedBotEntity, planId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            val updated = _uiState.value.aiPlans.filterNot { it.id == planId }
            when (val res = repository.saveAiPlans(nsId, updated)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isManagingContent = false, aiPlans = updated, contentStatusMessage = "🗑️ بسته حذف شد.")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun approveOrRejectAiOrder(bot: DeployedBotEntity, orderId: String, approve: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            when (val res = repository.approveOrRejectAiOrder(bot, orderId, approve)) {
                is ApiResult.Success -> {
                    val nsId = bot.kvNamespaceId.ifBlank {
                        (repository.ensureKvNamespaceForBot(bot) as? ApiResult.Success)?.data.orEmpty()
                    }
                    val nextOrders = if (nsId.isNotBlank()) (repository.loadAiOrders(nsId) as? ApiResult.Success)?.data ?: _uiState.value.aiOrders else _uiState.value.aiOrders
                    val nextUsers = if (nsId.isNotBlank()) (repository.loadAiUsers(nsId) as? ApiResult.Success)?.data ?: _uiState.value.aiUsers else _uiState.value.aiUsers
                    _uiState.update {
                        it.copy(
                            isManagingContent = false,
                            aiOrders = nextOrders,
                            aiUsers = nextUsers,
                            contentStatusMessage = "✅ ${res.data}",
                            snackbarMessage = res.data
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun grantManualAiCredits(bot: DeployedBotEntity, userId: String, credits: Int, days: Int, unlimited: Boolean) {
        if (userId.isBlank()) {
            _uiState.update { it.copy(contentStatusMessage = "شناسه کاربر را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            when (val res = repository.grantManualAiCredits(bot, userId.trim(), addCredits = credits, vipDays = days, unlimited = unlimited)) {
                is ApiResult.Success -> {
                    val nsId = bot.kvNamespaceId.ifBlank {
                        (repository.ensureKvNamespaceForBot(bot) as? ApiResult.Success)?.data.orEmpty()
                    }
                    val nextUsers = if (nsId.isNotBlank()) (repository.loadAiUsers(nsId) as? ApiResult.Success)?.data ?: _uiState.value.aiUsers else _uiState.value.aiUsers
                    _uiState.update {
                        it.copy(
                            isManagingContent = false,
                            aiUsers = nextUsers,
                            contentStatusMessage = "✅ ${res.data}",
                            snackbarMessage = "سهمیه کاربر بروزرسانی شد"
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun deleteUploadedFile(bot: DeployedBotEntity, code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            val nsRes = repository.ensureKvNamespaceForBot(bot)
            if (nsRes is ApiResult.Error) {
                _uiState.update { it.copy(isManagingContent = false, contentStatusMessage = "❌ ${nsRes.message}") }
                return@launch
            }
            val nsId = (nsRes as ApiResult.Success).data
            when (val res = repository.deleteUploadedFile(nsId, code)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isManagingContent = false,
                        uploadedFiles = it.uploadedFiles.filterNot { f -> f.code == code },
                        contentStatusMessage = "🗑️ فایل $code حذف شد."
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun inspectReceiptMedia(bot: DeployedBotEntity, platform: String, fileId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            when (val res = repository.resolveMediaFileUrl(bot, platform, fileId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isManagingContent = false, resolvedReceiptUrl = res.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                }
            }
        }
    }

    fun clearResolvedReceiptUrl() {
        _uiState.update { it.copy(resolvedReceiptUrl = null) }
    }

    fun testAndSaveRateApiConfig(bot: DeployedBotEntity, customUrl: String, fallbackUsdToman: String, saveAlso: Boolean) {
        viewModelScope.launch {
            if (customUrl.isNotBlank()) {
                _uiState.update { it.copy(isManagingContent = true, customRateApiTestOutput = null) }
                when (val testRes = repository.testCustomRateApiUrl(customUrl)) {
                    is ApiResult.Success -> _uiState.update {
                        it.copy(customRateApiTestOutput = "✅ پاسخ JSON از API دریافت شد:\n${testRes.data.take(400)}")
                    }
                    is ApiResult.Error -> _uiState.update {
                        it.copy(isManagingContent = false, customRateApiTestOutput = "❌ ${testRes.message}")
                    }
                }
            }
            if (saveAlso) {
                _uiState.update { it.copy(isDeploying = true, isManagingContent = true) }
                val outcome = repository.updateBotExtraConfigAndRedeploy(
                    bot = bot,
                    updates = mapOf(
                        "CUSTOM_RATE_API" to customUrl.trim(),
                        "TOMAN_USD_FALLBACK" to fallbackUsdToman.trim().ifBlank { "70000" }
                    )
                )
                _uiState.update {
                    it.copy(
                        isDeploying = false,
                        isManagingContent = false,
                        lastDeployOutcome = outcome,
                        contentStatusMessage = if (outcome.success) "✅ تنظیمات API نرخ ارز ذخیره و روی ورکر اعمال شد." else "❌ ${outcome.summaryMessage}",
                        snackbarMessage = outcome.summaryMessage
                    )
                }
            } else {
                _uiState.update { it.copy(isManagingContent = false) }
            }
        }
    }

    fun saveQuickBotExtraConfig(bot: DeployedBotEntity, updates: Map<String, String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeploying = true, isManagingContent = true) }
            val outcome = repository.updateBotExtraConfigAndRedeploy(bot, updates)
            _uiState.update {
                it.copy(
                    isDeploying = false,
                    isManagingContent = false,
                    lastDeployOutcome = outcome,
                    contentStatusMessage = if (outcome.success) "✅ تنظیمات ذخیره و روی ورکر اعمال شد." else "❌ ${outcome.summaryMessage}",
                    snackbarMessage = outcome.summaryMessage
                )
            }
        }
    }

    fun sendMessageOrBroadcast(
        bot: DeployedBotEntity,
        messageText: String,
        targetChatId: String = "",
        targetPlatform: BotPlatform? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingContent = true) }
            if (targetChatId.isNotBlank()) {
                when (val res = repository.sendBotMessage(bot, targetPlatform ?: bot.platform, targetChatId, messageText)) {
                    is ApiResult.Success -> _uiState.update {
                        it.copy(
                            isManagingContent = false,
                            contentStatusMessage = "✅ ${res.data}",
                            snackbarMessage = "پیام ارسال شد"
                        )
                    }
                    is ApiResult.Error -> _uiState.update {
                        it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                    }
                }
            } else {
                when (val res = repository.broadcastToTargets(bot, _uiState.value.broadcastUsers, messageText)) {
                    is ApiResult.Success -> {
                        val (sent, failed) = res.data
                        val msg = "📢 ارسال همگانی انجام شد — موفق: $sent | ناموفق: $failed"
                        _uiState.update {
                            it.copy(
                                isManagingContent = false,
                                contentStatusMessage = msg,
                                snackbarMessage = msg
                            )
                        }
                    }
                    is ApiResult.Error -> _uiState.update {
                        it.copy(isManagingContent = false, contentStatusMessage = "❌ ${res.message}")
                    }
                }
            }
        }
    }
}
