package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotPlatform
import com.example.ui.components.PlatformBadge
import com.example.ui.components.templateIconFor
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyBotsScreen(
    bots: List<DeployedBotEntity>,
    uiState: MargoUiState,
    cfConnected: Boolean,
    autoRubikaBridgeEnabled: Boolean,
    onToggleAutoRubikaBridge: (Boolean) -> Unit,
    onSelectBot: (String, Int) -> Unit,
    onToggleRubikaBridge: (DeployedBotEntity) -> Unit,
    onRepairWebhooks: (DeployedBotEntity) -> Unit,
    onCreateNew: () -> Unit,
    onSyncWorkers: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchText by remember { mutableStateOf("") }
    var platformFilter by remember { mutableStateOf<BotPlatform?>(null) }

    val filteredBots = remember(bots, searchText, platformFilter) {
        bots.filter { bot ->
            val matchesPlatform = platformFilter == null || bot.platform == platformFilter
            val q = searchText.trim()
            val matchesQuery = q.isBlank() ||
                bot.displayName.contains(q, ignoreCase = true) ||
                bot.workerName.contains(q, ignoreCase = true) ||
                bot.telegramUsername.contains(q, ignoreCase = true) ||
                bot.rubikaUsername.contains(q, ignoreCase = true)
            matchesPlatform && matchesQuery
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ربات‌های من و پنل مدیریت",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${bots.size} ربات ثبت‌شده (${bots.count { it.isActive }} فعال)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = onSyncWorkers,
                    enabled = cfConnected && !uiState.isSyncingWorkers,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("my_bots_sync_btn")
                ) {
                    if (uiState.isSyncingWorkers) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("همگام‌سازی")
                }
            }

            if (bots.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text("جستجوی نام، آیدی یا ورکر...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchText.isNotEmpty()) {
                                IconButton(onClick = { searchText = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_bots_search_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = platformFilter == null,
                            onClick = { platformFilter = null },
                            label = { Text("همه (${bots.size})") }
                        )
                        BotPlatform.entries.forEach { plat ->
                            val count = bots.count { it.platform == plat }
                            FilterChip(
                                selected = platformFilter == plat,
                                onClick = { platformFilter = if (platformFilter == plat) null else plat },
                                label = { Text("${plat.labelFa} ($count)") }
                            )
                        }
                    }
                }
            }

            val hasRubikaBots = remember(bots) { bots.any { it.rubikaToken.isNotBlank() } }
            if (hasRubikaBots) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.isAutoBridgeRunning) SuccessGreen.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isAutoBridgeRunning) SuccessGreen else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "پل زنده خودکار همیشگی روبیکا",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = uiState.rubikaBridgeStatus ?: if (autoRubikaBridgeEnabled) "آماده اتصال خودکار برای تمام ربات‌های روبیکا" else "حالت خودکار غیرفعال است",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoRubikaBridgeEnabled,
                                onCheckedChange = onToggleAutoRubikaBridge,
                                modifier = Modifier.testTag("my_bots_auto_bridge_switch")
                            )
                        }
                    }
                }
            } else if (uiState.isRubikaBridgeActive) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, SuccessGreen)
                ) {
                    Text(
                        text = uiState.rubikaBridgeStatus ?: "🟢 پل زنده روبیکا در حال اجراست",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (bots.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "هنوز رباتی نساخته‌اید",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "یکی از ۱۴ الگوی آماده تلگرام و روبیکا را انتخاب کنید یا ورکرهای موجود کلادفلر خود را همگام‌سازی کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onCreateNew,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.AddCircle, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("ساخت اولین ربات")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredBots, key = { it.id }) { bot ->
                        val tplTitle = remember(bot.templateId) {
                            BotTemplateCatalog.findById(bot.templateId).titleFa
                        }
                        val bridgeRunningHere = uiState.isAutoBridgeRunning || (uiState.isRubikaBridgeActive && uiState.rubikaBridgeBotId == bot.id)
                        val handles = buildList {
                            if (bot.telegramUsername.isNotBlank()) add("@${bot.telegramUsername}")
                            if (bot.rubikaUsername.isNotBlank()) add("@${bot.rubikaUsername}")
                        }.joinToString(" • ")

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBot(bot.id, 0) }
                                .testTag("bot_item_${bot.workerName}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = templateIconFor(bot.templateId),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column {
                                            Text(
                                                text = bot.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (handles.isNotBlank()) "$tplTitle  ($handles)" else tplTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = bot.webhookStatusMessage.ifBlank { "مستقر شده" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (bot.isActive) SuccessGreen else ErrorRed
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PlatformBadge(bot.platform)
                                        Icon(
                                            imageVector = if (bot.isActive) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = if (bot.isActive) "فعال" else "نیاز به بررسی",
                                            tint = if (bot.isActive) SuccessGreen else ErrorRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = bot.workerUrl,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onSelectBot(bot.id, 0) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1.1f)
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("مدیریت کامل", style = MaterialTheme.typography.labelSmall)
                                    }

                                    OutlinedButton(
                                        onClick = { onSelectBot(bot.id, 2) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(0.9f)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("تنظیمات", style = MaterialTheme.typography.labelSmall)
                                    }

                                    if (bot.rubikaToken.isNotBlank()) {
                                        Button(
                                            onClick = { onToggleRubikaBridge(bot) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (bridgeRunningHere) ErrorRed else SuccessGreen
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.95f)
                                        ) {
                                            Icon(
                                                imageVector = if (bridgeRunningHere) Icons.Rounded.Stop else Icons.Rounded.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text(
                                                if (bridgeRunningHere) "توقف پل" else "پل زنده",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onRepairWebhooks(bot) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.95f)
                                        ) {
                                            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("وب‌هوک", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
