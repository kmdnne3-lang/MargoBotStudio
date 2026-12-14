package com.example.ui.screens.manage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.domain.model.BotPlatform
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@Composable
fun BotLiveTestTab(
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
            val bridgeRunningHere = uiState.isRubikaBridgeActive && uiState.rubikaBridgeBotId == bot.id
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (bridgeRunningHere) SuccessGreen else MaterialTheme.colorScheme.outline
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
                                containerColor = if (bridgeRunningHere) ErrorRed else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_rubika_bridge_btn")
                        ) {
                            Icon(
                                imageVector = if (bridgeRunningHere) Icons.Rounded.Stop else Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                if (bridgeRunningHere) {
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
                                color = if (bridgeRunningHere) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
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
fun BotKvInspectorTab(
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
                Text(
                    "این ورکر هنوز KV Namespace ثبت‌شده ندارد. برای ساخت خودکار KV، وارد تب «محتوا و پیام» شوید یا تنظیمات ربات را ذخیره کنید.",
                    style = MaterialTheme.typography.bodyMedium
                )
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
fun BotCodeEditorTab(
    scriptText: String,
    isDeploying: Boolean,
    onScriptChange: (String) -> Unit,
    onPullFromCloudflare: () -> Unit,
    onRedeploy: () -> Unit,
    onResetToTemplate: (() -> Unit)? = null
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "می‌توانید کد کامل Worker یا فقط تابع handleBotEvent(ctx) را ویرایش کنید؛ مارگو هنگام استقرار، هندلر کلادفلر (export default) را به صورت خودکار تضمین می‌کند.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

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
                if (onResetToTemplate != null) {
                    OutlinedButton(
                        onClick = onResetToTemplate,
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("بازنشانی الگو")
                    }
                }
            }
        }

        item {
            Button(
                onClick = onRedeploy,
                enabled = !isDeploying && scriptText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isDeploying) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.size(6.dp))
                Text("استقرار مجدد روی کلادفلر")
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
