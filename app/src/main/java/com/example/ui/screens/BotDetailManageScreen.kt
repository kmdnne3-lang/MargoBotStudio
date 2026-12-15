package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotPlatform
import com.example.ui.components.DeploymentOutcomeDialog
import com.example.ui.components.PlatformBadge
import com.example.ui.screens.manage.BotCodeEditorTab
import com.example.ui.screens.manage.BotContentManagerTab
import com.example.ui.screens.manage.BotKvInspectorTab
import com.example.ui.screens.manage.BotLiveTestTab
import com.example.ui.screens.manage.BotOverviewTab
import com.example.ui.screens.manage.BotSettingsEditTab
import com.example.ui.theme.ErrorRed
import com.example.ui.viewmodel.MargoUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotDetailManageScreen(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    autoRubikaBridgeEnabled: Boolean,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onResetManageState: () -> Unit,
    onToggleAutoRubikaBridge: (Boolean) -> Unit,
    onToggleWorkerActive: (DeployedBotEntity, Boolean) -> Unit,
    onRepairWebhooks: (DeployedBotEntity) -> Unit,
    onCheckDiagnostics: (DeployedBotEntity) -> Unit,
    onPingWorker: (String) -> Unit,
    onFetchWorkerLogs: (String) -> Unit,
    onRefreshStructuredLogs: (String) -> Unit,
    onClearStructuredLogs: (String) -> Unit,
    onLoadContentManager: (DeployedBotEntity) -> Unit,
    onAddStoreProduct: (DeployedBotEntity, String, String, String) -> Unit,
    onDeleteStoreProduct: (DeployedBotEntity, String) -> Unit,
    onUpdateOrderStatus: (DeployedBotEntity, String, String) -> Unit,
    onReplyTicket: (DeployedBotEntity, String, String) -> Unit,
    onAddAutoRule: (DeployedBotEntity, String, String) -> Unit,
    onDeleteAutoRule: (DeployedBotEntity, String) -> Unit,
    onClearAnonQueue: (DeployedBotEntity) -> Unit,
    onSendMessageOrBroadcast: (DeployedBotEntity, String, String, BotPlatform?) -> Unit,
    onAddAiPlan: (DeployedBotEntity, String, String, Int, Int, Boolean) -> Unit,
    onDeleteAiPlan: (DeployedBotEntity, String) -> Unit,
    onApproveAiOrder: (DeployedBotEntity, String, Boolean) -> Unit,
    onGrantAiCredits: (DeployedBotEntity, String, Int, Int, Boolean) -> Unit,
    onApproveCoinOrder: (DeployedBotEntity, String) -> Unit,
    onRejectCoinOrder: (DeployedBotEntity, String, String) -> Unit,
    onRequestCoinReceipt: (DeployedBotEntity, String) -> Unit,
    onSendCoinUserMessage: (DeployedBotEntity, String, String) -> Unit,
    onSaveCoinPackages: (DeployedBotEntity, List<com.example.domain.model.BotCoinPackage>) -> Unit,
    onDeleteUploadedFile: (DeployedBotEntity, String) -> Unit,
    onInspectReceipt: (DeployedBotEntity, String, String) -> Unit,
    onClearReceiptUrl: () -> Unit,
    onTestAndSaveRateApi: (DeployedBotEntity, String, String, Boolean) -> Unit,
    onSaveQuickExtraConfig: (DeployedBotEntity, Map<String, String>) -> Unit,
    onVerifyToken: (BotPlatform, String) -> Unit,
    onUpdateBotSettings: (
        DeployedBotEntity,
        String,
        BotPlatform,
        String,
        String,
        String,
        String,
        Map<String, String>,
        Boolean
    ) -> Unit,
    onTriggerWorkerRubikaPoll: (String) -> Unit,
    onPollRubikaOnce: (DeployedBotEntity) -> Unit,
    onToggleRubikaBridge: (DeployedBotEntity) -> Unit,
    onSimulateRubikaWebhook: (String, String) -> Unit,
    onSimulateTelegramWebhook: (String, String) -> Unit,
    onSendTestMessage: (BotPlatform, String, String, String) -> Unit,
    onLoadKvKeys: (String) -> Unit,
    onReadKvKey: (String, String) -> Unit,
    onSaveKvKey: (String, String, String) -> Unit,
    onDeleteKvKey: (String, String) -> Unit,
    onFetchRemoteScript: (DeployedBotEntity, (String) -> Unit) -> Unit,
    onRedeployScript: (DeployedBotEntity, String) -> Unit,
    onUpgradeFromTemplate: (DeployedBotEntity) -> Unit,
    onDeleteBot: (DeployedBotEntity, Boolean) -> Unit,
    onClearOutcome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(bot.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteRemoteWorker by remember { mutableStateOf(true) }

    var scriptEditorText by remember(bot.id, bot.workerScript) {
        mutableStateOf(
            bot.workerScript.ifBlank {
                BotTemplateCatalog.generateWorkerScript(bot.templateId, bot.displayName)
            }
        )
    }

    LaunchedEffect(bot.id) {
        onResetManageState()
        onCheckDiagnostics(bot)
        onLoadContentManager(bot)
        if (bot.kvNamespaceId.isNotBlank()) {
            onLoadKvKeys(bot.kvNamespaceId)
        }
    }

    LaunchedEffect(selectedTab, bot.kvNamespaceId) {
        if (selectedTab == 1) {
            onLoadContentManager(bot)
        } else if (selectedTab == 4 && bot.kvNamespaceId.isNotBlank()) {
            onLoadKvKeys(bot.kvNamespaceId)
        }
    }

    uiState.lastDeployOutcome?.let { outcome ->
        DeploymentOutcomeDialog(
            outcome = outcome,
            onDismiss = onClearOutcome
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف ربات ${bot.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("آیا از حذف این ربات مطمئن هستید؟")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { deleteRemoteWorker = !deleteRemoteWorker }
                    ) {
                        Checkbox(checked = deleteRemoteWorker, onCheckedChange = { deleteRemoteWorker = it })
                        Text("ورکر از کلادفلر هم حذف شود", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteBot(bot, deleteRemoteWorker)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("حذف نهایی")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("انصراف") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(bot.displayName, style = MaterialTheme.typography.titleLarge)
                        PlatformBadge(bot.platform)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("manage_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("manage_delete_btn")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف ربات", tint = ErrorRed)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val tabs = listOf(
                "نمای کلی",
                "محتوا و پیام",
                "تنظیمات",
                "تست زنده",
                "دیتابیس KV",
                "کد ورکر"
            )
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("manage_tab_$idx")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                when (selectedTab) {
                    0 -> BotOverviewTab(
                        bot = bot,
                        uiState = uiState,
                        autoRubikaBridgeEnabled = autoRubikaBridgeEnabled,
                        onToggleAutoRubikaBridge = onToggleAutoRubikaBridge,
                        onToggleWorkerActive = { enabled -> onToggleWorkerActive(bot, enabled) },
                        onRepairWebhooks = { onRepairWebhooks(bot) },
                        onCheckDiagnostics = { onCheckDiagnostics(bot) },
                        onUpgradeFromTemplate = { onUpgradeFromTemplate(bot) },
                        onToggleRubikaBridge = { onToggleRubikaBridge(bot) },
                        onPollRubikaOnce = { onPollRubikaOnce(bot) }
                    )
                    1 -> BotContentManagerTab(
                        bot = bot,
                        uiState = uiState,
                        onRefreshAll = { onLoadContentManager(bot) },
                        onRefreshLogs = { onRefreshStructuredLogs(bot.workerUrl) },
                        onClearLogs = { onClearStructuredLogs(bot.workerUrl) },
                        onAddProduct = { n, p, d -> onAddStoreProduct(bot, n, p, d) },
                        onDeleteProduct = { pid -> onDeleteStoreProduct(bot, pid) },
                        onUpdateOrderStatus = { oid, st -> onUpdateOrderStatus(bot, oid, st) },
                        onReplyTicket = { tid, txt -> onReplyTicket(bot, tid, txt) },
                        onAddAutoRule = { k, v -> onAddAutoRule(bot, k, v) },
                        onDeleteAutoRule = { k -> onDeleteAutoRule(bot, k) },
                        onClearAnonQueue = { onClearAnonQueue(bot) },
                        onSendMessageOrBroadcast = { msg, cid, plat ->
                            onSendMessageOrBroadcast(bot, msg, cid, plat)
                        },
                        onAddAiPlan = { name, price, credits, days, unlimited ->
                            onAddAiPlan(bot, name, price, credits, days, unlimited)
                        },
                        onDeleteAiPlan = { pid -> onDeleteAiPlan(bot, pid) },
                        onApproveAiOrder = { oid, approve -> onApproveAiOrder(bot, oid, approve) },
                        onGrantAiCredits = { uid, credits, days, unlimited ->
                            onGrantAiCredits(bot, uid, credits, days, unlimited)
                        },
                        onApproveCoinOrder = { oid -> onApproveCoinOrder(bot, oid) },
                        onRejectCoinOrder = { oid, reason -> onRejectCoinOrder(bot, oid, reason) },
                        onRequestCoinReceipt = { oid -> onRequestCoinReceipt(bot, oid) },
                        onSendCoinUserMessage = { oid, msg -> onSendCoinUserMessage(bot, oid, msg) },
                        onSaveCoinPackages = { pkgs -> onSaveCoinPackages(bot, pkgs) },
                        onDeleteUploadedFile = { code -> onDeleteUploadedFile(bot, code) },
                        onInspectReceipt = { plat, fid -> onInspectReceipt(bot, plat, fid) },
                        onClearReceiptUrl = onClearReceiptUrl,
                        onTestAndSaveRateApi = { url, fallback, save ->
                            onTestAndSaveRateApi(bot, url, fallback, save)
                        },
                        onSaveQuickExtraConfig = { updates -> onSaveQuickExtraConfig(bot, updates) }
                    )
                    2 -> BotSettingsEditTab(
                        bot = bot,
                        uiState = uiState,
                        onVerifyToken = onVerifyToken,
                        onSaveAndRedeploy = { name, plat, tg, rb, admin, ai, extra, regen ->
                            onUpdateBotSettings(bot, name, plat, tg, rb, admin, ai, extra, regen)
                        }
                    )
                    3 -> BotLiveTestTab(
                        bot = bot,
                        uiState = uiState,
                        onPingWorker = { onPingWorker(bot.workerUrl) },
                        onFetchLogs = { onFetchWorkerLogs(bot.workerUrl) },
                        onTriggerWorkerPoll = { onTriggerWorkerRubikaPoll(bot.workerUrl) },
                        onPollRubikaOnce = { onPollRubikaOnce(bot) },
                        onToggleRubikaBridge = { onToggleRubikaBridge(bot) },
                        onSimulateRubika = { txt -> onSimulateRubikaWebhook(bot.workerUrl, txt) },
                        onSimulateTelegram = { txt -> onSimulateTelegramWebhook(bot.workerUrl, txt) },
                        onSendDirect = onSendTestMessage
                    )
                    4 -> BotKvInspectorTab(
                        bot = bot,
                        uiState = uiState,
                        onRefreshKeys = { onLoadKvKeys(bot.kvNamespaceId) },
                        onReadKey = { k -> onReadKvKey(bot.kvNamespaceId, k) },
                        onSaveKey = { k, v -> onSaveKvKey(bot.kvNamespaceId, k, v) },
                        onDeleteKey = { k -> onDeleteKvKey(bot.kvNamespaceId, k) }
                    )
                    5 -> BotCodeEditorTab(
                        scriptText = scriptEditorText,
                        isDeploying = uiState.isDeploying,
                        onScriptChange = { scriptEditorText = it },
                        onPullFromCloudflare = {
                            onFetchRemoteScript(bot) { remote -> scriptEditorText = remote }
                        },
                        onRedeploy = { onRedeployScript(bot, scriptEditorText) },
                        onResetToTemplate = {
                            scriptEditorText = BotTemplateCatalog.generateWorkerScript(bot.templateId, bot.displayName)
                        }
                    )
                }
            }
        }
    }
}
