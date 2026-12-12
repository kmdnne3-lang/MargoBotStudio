package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotPlatform
import com.example.ui.components.DeploymentOutcomeDialog
import com.example.ui.components.LtrCopyableBox
import com.example.ui.components.PlatformBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotDetailManageScreen(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onBack: () -> Unit,
    onRepairWebhooks: (DeployedBotEntity) -> Unit,
    onCheckDiagnostics: (DeployedBotEntity) -> Unit,
    onPingWorker: (String) -> Unit,
    onFetchWorkerLogs: (String) -> Unit,
    onTriggerWorkerRubikaPoll: (String) -> Unit,
    onPollRubikaOnce: (DeployedBotEntity) -> Unit,
    onToggleRubikaBridge: (DeployedBotEntity) -> Unit,
    onStopRubikaBridge: () -> Unit,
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
    var selectedTab by remember { mutableIntStateOf(0) }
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
        onCheckDiagnostics(bot)
        if (bot.kvNamespaceId.isNotBlank()) {
            onLoadKvKeys(bot.kvNamespaceId)
        }
    }

    DisposableEffect(bot.id) {
        onDispose {
            onStopRubikaBridge()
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
            val tabs = listOf("نمای کلی و وب‌هوک", "تست زنده", "دیتابیس KV", "کد ورکر")
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                when (selectedTab) {
                    0 -> OverviewTab(
                        bot = bot,
                        uiState = uiState,
                        onRepairWebhooks = { onRepairWebhooks(bot) },
                        onCheckDiagnostics = { onCheckDiagnostics(bot) },
                        onUpgradeFromTemplate = { onUpgradeFromTemplate(bot) }
                    )
                    1 -> LiveTestTab(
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
                    2 -> KvInspectorTab(
                        bot = bot,
                        uiState = uiState,
                        onRefreshKeys = { onLoadKvKeys(bot.kvNamespaceId) },
                        onReadKey = { k -> onReadKvKey(bot.kvNamespaceId, k) },
                        onSaveKey = { k, v -> onSaveKvKey(bot.kvNamespaceId, k, v) },
                        onDeleteKey = { k -> onDeleteKvKey(bot.kvNamespaceId, k) }
                    )
                    3 -> CodeEditorTab(
                        scriptText = scriptEditorText,
                        isDeploying = uiState.isDeploying,
                        onScriptChange = { scriptEditorText = it },
                        onPullFromCloudflare = {
                            onFetchRemoteScript(bot) { remote -> scriptEditorText = remote }
                        },
                        onRedeploy = { onRedeployScript(bot, scriptEditorText) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onRepairWebhooks: () -> Unit,
    onCheckDiagnostics: () -> Unit,
    onUpgradeFromTemplate: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LtrCopyableBox(label = "آدرس Cloudflare Worker", value = bot.workerUrl)
        }
        if (bot.kvNamespaceId.isNotBlank()) {
            item {
                LtrCopyableBox(label = "شناسه دیتابیس Cloudflare KV", value = bot.kvNamespaceId)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRepairWebhooks,
                    enabled = !uiState.isRunningDiagnostics,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("repair_webhook_btn")
                ) {
                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("ثبت/تعمیر وب‌هوک")
                }

                OutlinedButton(
                    onClick = onCheckDiagnostics,
                    enabled = !uiState.isRunningDiagnostics,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("بررسی سلامت")
                }
            }
        }

        if (bot.templateId != "custom_worker") {
            item {
                OutlinedButton(
                    onClick = onUpgradeFromTemplate,
                    enabled = !uiState.isDeploying,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upgrade_redeploy_btn")
                ) {
                    if (uiState.isDeploying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("بروزرسانی هسته ورکر و ثبت مجدد سکرت‌ها")
                }
            }
        }

        if (uiState.isRunningDiagnostics) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("در حال بررسی وضعیت ربات روی تلگرام و روبیکا...", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        items(uiState.activeBotDiagnostics) { diag ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (diag.isConfigured) SuccessGreen.copy(alpha = 0.5f) else ErrorRed.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(diag.platform)
                        Text(
                            text = if (diag.isConfigured) "متصل ✓" else "نیاز به تنظیم ✗",
                            color = if (diag.isConfigured) SuccessGreen else ErrorRed,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    if (diag.detailMessage.isNotBlank()) {
                        Text(diag.detailMessage, style = MaterialTheme.typography.bodySmall)
                    }
                    if (diag.currentUrl.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = diag.currentUrl,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (diag.lastError.isNotBlank()) {
                        Text(
                            text = "خطا: ${diag.lastError}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTestTab(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onPingWorker: () -> Unit,
    onFetchLogs: () -> Unit,
    onTriggerWorkerPoll: () -> Unit,
    onPollRubikaOnce: () -> Unit,
    onToggleRubikaBridge: () -> Unit,
    onSimulateRubika: (String) -> Unit,
    onSimulateTelegram: (String) -> Unit,
    onSendDirect: (BotPlatform, String, String, String) -> Unit
) {
    var simText by remember { mutableStateOf("/start") }
    var testChatId by remember(bot.adminChatId) { mutableStateOf(bot.adminChatId) }
    var testMessageText by remember { mutableStateOf("تست ارسال پیام از پنل ربات ساز مارگو ✅") }
    var selectedTestPlatform by remember(bot.platform) {
        mutableStateOf(
            when {
                bot.rubikaToken.isNotBlank() -> BotPlatform.RUBIKA
                else -> BotPlatform.TELEGRAM
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("۱. تست سلامت کلادفلر ورکر، لاگ‌ها و شبیه‌ساز", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPingWorker,
                            enabled = !uiState.isTestingConsole,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("تست GET / ورکر")
                        }
                        OutlinedButton(
                            onClick = onFetchLogs,
                            enabled = !uiState.isTestingConsole,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fetch_logs_btn")
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("لاگ زنده (/logs)")
                        }
                    }
                    OutlinedTextField(
                        value = simText,
                        onValueChange = { simText = it },
                        label = { Text("متن پیام شبیه‌سازی وب‌هوک") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (bot.rubikaToken.isNotBlank() || bot.platform != BotPlatform.TELEGRAM) {
                            Button(
                                onClick = { onSimulateRubika(simText) },
                                enabled = !uiState.isTestingConsole,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("تست وب‌هوک روبیکا")
                            }
                        }
                        if (bot.telegramToken.isNotBlank() || bot.platform != BotPlatform.RUBIKA) {
                            Button(
                                onClick = { onSimulateTelegram(simText) },
                                enabled = !uiState.isTestingConsole,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("تست وب‌هوک تلگرام")
                            }
                        }
                    }
                }
            }
        }

        if (bot.rubikaToken.isNotBlank() || bot.platform != BotPlatform.TELEGRAM) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isRubikaBridgeActive) SuccessGreen else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("۲. پل زنده روبیکا (دریافت واقعی پیام با getUpdates)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "اگر سرورهای روبیکا به آدرس workers.dev دسترسی مستقیم نداشته باشند، با این بخش پیام‌های واقعی روبیکا (getUpdates) مستقیماً دریافت و به ربات تحویل داده می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPollRubikaOnce,
                                enabled = !uiState.isTestingConsole && bot.rubikaToken.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("poll_rubika_once_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("دریافت فوری پیام‌ها")
                            }
                            OutlinedButton(
                                onClick = onTriggerWorkerPoll,
                                enabled = !uiState.isTestingConsole,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("worker_poll_rubika_btn")
                            ) {
                                Text("پولینگ از سرور کلادفلر")
                            }
                        }
                        Button(
                            onClick = onToggleRubikaBridge,
                            enabled = bot.rubikaToken.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.isRubikaBridgeActive) ErrorRed else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_rubika_bridge_btn")
                        ) {
                            Icon(
                                imageVector = if (uiState.isRubikaBridgeActive) Icons.Rounded.Stop else Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                if (uiState.isRubikaBridgeActive) {
                                    "توقف پل زنده روبیکا (در حال اجرا...)"
                                } else {
                                    "روشن کردن پل زنده روبیکا (تست آنی پیام‌ها)"
                                }
                            )
                        }
                        uiState.rubikaBridgeStatus?.let { status ->
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.isRubikaBridgeActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("۳. ارسال مستقیم پیام تست از طریق ربات", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (bot.rubikaToken.isNotBlank()) {
                            FilterChip(
                                selected = selectedTestPlatform == BotPlatform.RUBIKA,
                                onClick = { selectedTestPlatform = BotPlatform.RUBIKA },
                                label = { Text("روبیکا") }
                            )
                        }
                        if (bot.telegramToken.isNotBlank()) {
                            FilterChip(
                                selected = selectedTestPlatform == BotPlatform.TELEGRAM,
                                onClick = { selectedTestPlatform = BotPlatform.TELEGRAM },
                                label = { Text("تلگرام") }
                            )
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = testChatId,
                            onValueChange = { testChatId = it },
                            label = { Text("Target chat_id") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = testMessageText,
                        onValueChange = { testMessageText = it },
                        label = { Text("متن پیام") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    val activeToken = if (selectedTestPlatform == BotPlatform.RUBIKA) bot.rubikaToken else bot.telegramToken
                    Button(
                        onClick = { onSendDirect(selectedTestPlatform, activeToken, testChatId, testMessageText) },
                        enabled = !uiState.isTestingConsole && activeToken.isNotBlank() && testChatId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("ارسال پیام آزمایشی")
                    }
                }
            }
        }

        uiState.testConsoleOutput?.let { out ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = out,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KvInspectorTab(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onRefreshKeys: () -> Unit,
    onReadKey: (String) -> Unit,
    onSaveKey: (String, String) -> Unit,
    onDeleteKey: (String) -> Unit
) {
    var editKey by remember { mutableStateOf("") }
    var editVal by remember { mutableStateOf("") }

    LaunchedEffect(uiState.selectedKvPair) {
        uiState.selectedKvPair?.let {
            editKey = it.key
            editVal = it.value
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (bot.kvNamespaceId.isBlank()) {
            item {
                Text("این ورکر فاقد KV Namespace ثبت‌شده است.", style = MaterialTheme.typography.bodyMedium)
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("کلیدهای دیتابیس KV (${uiState.kvKeys.size})", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(onClick = onRefreshKeys, enabled = !uiState.isLoadingKv) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("بروزرسانی")
                }
            }
        }

        if (uiState.kvKeys.isNotEmpty()) {
            items(uiState.kvKeys) { key ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onReadKey(key) },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                        Text("مشاهده", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else if (!uiState.isLoadingKv) {
            item {
                Text(
                    text = "هنوز کلیدی در KV ذخیره نشده است (با اولین پیام کاربر در ربات ایجاد می‌شود).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ویرایش یا افزودن رکورد KV", style = MaterialTheme.typography.titleSmall)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = editKey,
                            onValueChange = { editKey = it },
                            label = { Text("Key Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editVal,
                            onValueChange = { editVal = it },
                            label = { Text("JSON / Text Value") },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveKey(editKey, editVal) },
                            enabled = editKey.isNotBlank() && !uiState.isLoadingKv,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("ذخیره در KV")
                        }
                        if (editKey.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onDeleteKey(editKey) },
                                enabled = !uiState.isLoadingKv
                            ) {
                                Text("حذف کلید")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeEditorTab(
    scriptText: String,
    isDeploying: Boolean,
    onScriptChange: (String) -> Unit,
    onPullFromCloudflare: () -> Unit,
    onRedeploy: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPullFromCloudflare,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("دریافت از کلادفلر")
                }
                Button(
                    onClick = onRedeploy,
                    enabled = !isDeploying && scriptText.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isDeploying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("استقرار مجدد")
                }
            }
        }

        item {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = scriptText,
                    onValueChange = onScriptChange,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    minLines = 18,
                    maxLines = 36,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
