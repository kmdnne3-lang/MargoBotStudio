package com.example.ui.screens.manage

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.ui.components.LtrCopyableBox
import com.example.ui.components.PlatformBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@Composable
fun BotOverviewTab(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    autoRubikaBridgeEnabled: Boolean,
    onToggleAutoRubikaBridge: (Boolean) -> Unit,
    onToggleWorkerActive: (Boolean) -> Unit,
    onRepairWebhooks: () -> Unit,
    onCheckDiagnostics: () -> Unit,
    onUpgradeFromTemplate: () -> Unit,
    onToggleRubikaBridge: () -> Unit,
    onPollRubikaOnce: () -> Unit
) {
    val bridgeRunningHere = uiState.isAutoBridgeRunning || (uiState.isRubikaBridgeActive && uiState.rubikaBridgeBotId == bot.id)
    val template = remember(bot.templateId) { BotTemplateCatalog.findById(bot.templateId) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (bot.isActive) SuccessGreen.copy(alpha = 0.45f) else ErrorRed.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = if (bot.isActive) SuccessGreen else ErrorRed
                            )
                            Column {
                                Text(
                                    text = if (bot.isActive) "ربات فعال و آنلاین است" else "ربات موقتاً متوقف شده",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bot.isActive) SuccessGreen else ErrorRed
                                )
                                Text(
                                    text = "الگو: ${template.titleFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (uiState.isTogglingWorkerState) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Switch(
                                checked = bot.isActive,
                                onCheckedChange = onToggleWorkerActive,
                                modifier = Modifier.testTag("overview_worker_active_switch")
                            )
                        }
                    }

                    val handles = buildList {
                        if (bot.telegramUsername.isNotBlank()) add("تلگرام: @${bot.telegramUsername}")
                        if (bot.rubikaUsername.isNotBlank()) add("روبیکا: @${bot.rubikaUsername}")
                    }.joinToString("  |  ")
                    if (handles.isNotBlank()) {
                        Text(
                            text = handles,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (bot.webhookStatusMessage.isNotBlank()) {
                        Text(
                            text = "وضعیت: ${bot.webhookStatusMessage}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            LtrCopyableBox(label = "آدرس Cloudflare Worker", value = bot.workerUrl)
        }

        if (bot.kvNamespaceId.isNotBlank()) {
            item {
                LtrCopyableBox(label = "شناسه دیتابیس Cloudflare KV", value = bot.kvNamespaceId)
            }
        }

        if (bot.rubikaToken.isNotBlank()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (bridgeRunningHere) {
                            SuccessGreen.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (bridgeRunningHere) SuccessGreen else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "اتصال خودکار و همیشگی پل زنده (Auto-Bridge)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (autoRubikaBridgeEnabled) "روشن — تمام پیام‌ها و دکمه‌ها در روبیکا خودکار و بدون قطعی پاسخ داده می‌شوند" else "خاموش — فقط اتصال دستی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoRubikaBridgeEnabled,
                                onCheckedChange = onToggleAutoRubikaBridge,
                                modifier = Modifier.testTag("overview_auto_bridge_switch")
                            )
                        }

                        Text(
                            text = if (bridgeRunningHere) {
                                "🟢 پل زنده روبیکا فعال است (در حال دریافت و پاسخ آنی)"
                            } else {
                                "⚡ اتصال مستقیم پل زنده روبیکا"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleRubikaBridge,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (bridgeRunningHere) ErrorRed else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("overview_toggle_rubika_bridge_btn")
                            ) {
                                Icon(
                                    imageVector = if (bridgeRunningHere) Icons.Rounded.Stop else Icons.Rounded.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (bridgeRunningHere) "توقف پل زنده" else "روشن کردن پل زنده")
                            }
                            OutlinedButton(
                                onClick = onPollRubikaOnce,
                                enabled = !uiState.isTestingConsole,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("دریافت ۱ بار")
                            }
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
                    modifier = Modifier
                        .weight(1f)
                        .testTag("check_diagnostics_btn")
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
