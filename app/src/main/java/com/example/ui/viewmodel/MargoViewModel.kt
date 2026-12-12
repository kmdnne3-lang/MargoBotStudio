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
import com.example.domain.model.BotCategory
import com.example.domain.model.BotIdentity
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotTemplate
import com.example.domain.model.CloudflareAccount
import com.example.domain.model.CloudflareKvPair
import com.example.domain.model.CloudflareWorkerSummary
import com.example.domain.model.WebhookDiagnostic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
    val rubikaBridgeStatus: String? = null,
    val rubikaBridgeForwardedCount: Int = 0,
    val rubikaBridgeOffsetId: String? = null,
    val kvKeys: List<String> = emptyList(),
    val selectedKvPair: CloudflareKvPair? = null,
    val isLoadingKv: Boolean = false,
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

    val templates: List<BotTemplate> = BotTemplateCatalog.allTemplates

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
            when (val res = repository.pollRubikaAndForwardToWorker(bot, _uiState.value.rubikaBridgeOffsetId)) {
                is ApiResult.Success -> {
                    val (nextOffset, count) = res.data
                    _uiState.update {
                        it.copy(
                            isTestingConsole = false,
                            rubikaBridgeOffsetId = nextOffset.ifBlank { it.rubikaBridgeOffsetId },
                            rubikaBridgeForwardedCount = it.rubikaBridgeForwardedCount + count,
                            rubikaBridgeStatus = "✅ دریافت مستقیم روبیکا انجام شد ($count پیام جدید به ورکر ارسال شد)",
                            testConsoleOutput = "✅ دریافت getUpdates از روبیکا انجام شد:\nتعداد پیام‌های پردازش‌شده: $count\nOffset: ${nextOffset.ifBlank { "-" }}"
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
        if (_uiState.value.isRubikaBridgeActive) {
            stopRubikaBridge()
            return
        }
        rubikaBridgeJob?.cancel()
        _uiState.update {
            it.copy(
                isRubikaBridgeActive = true,
                rubikaBridgeStatus = "🔄 پل زنده روبیکا روشن شد؛ در انتظار پیام‌های جدید..."
            )
        }
        rubikaBridgeJob = viewModelScope.launch {
            while (isActive) {
                when (val res = repository.pollRubikaAndForwardToWorker(bot, _uiState.value.rubikaBridgeOffsetId)) {
                    is ApiResult.Success -> {
                        val (nextOffset, count) = res.data
                        _uiState.update {
                            val total = it.rubikaBridgeForwardedCount + count
                            it.copy(
                                rubikaBridgeOffsetId = nextOffset.ifBlank { it.rubikaBridgeOffsetId },
                                rubikaBridgeForwardedCount = total,
                                rubikaBridgeStatus = if (count > 0) {
                                    "✅ $count پیام جدید از روبیکا پردازش شد (مجموع: $total)"
                                } else {
                                    "🟢 متصل و فعال — در حال بررسی پیام‌های جدید روبیکا (ارسال‌شده: $total)"
                                }
                            )
                        }
                    }
                    is ApiResult.Error -> {
                        _uiState.update {
                            it.copy(rubikaBridgeStatus = "⚠️ خطا در پل زنده: ${res.message}")
                        }
                    }
                }
                delay(2500L)
            }
        }
    }

    fun stopRubikaBridge() {
        rubikaBridgeJob?.cancel()
        rubikaBridgeJob = null
        _uiState.update {
            it.copy(
                isRubikaBridgeActive = false,
                rubikaBridgeStatus = if (it.rubikaBridgeForwardedCount > 0) {
                    "پل زنده متوقف شد (مجموع پیام‌های پردازش‌شده: ${it.rubikaBridgeForwardedCount})"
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
}
