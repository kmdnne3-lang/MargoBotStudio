package com.example.ui.screens.manage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.domain.model.BotPlatform
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotContentManagerTab(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onRefreshAll: () -> Unit,
    onRefreshLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onAddProduct: (String, String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, String) -> Unit,
    onReplyTicket: (String, String) -> Unit,
    onAddAutoRule: (String, String) -> Unit,
    onDeleteAutoRule: (String) -> Unit,
    onClearAnonQueue: () -> Unit,
    onSendMessageOrBroadcast: (String, String, BotPlatform?) -> Unit,
    onAddAiPlan: (String, String, Int, Int, Boolean) -> Unit,
    onDeleteAiPlan: (String) -> Unit,
    onApproveAiOrder: (String, Boolean) -> Unit,
    onGrantAiCredits: (String, Int, Int, Boolean) -> Unit,
    onApproveCoinOrder: (String) -> Unit,
    onRejectCoinOrder: (String, String) -> Unit,
    onRequestCoinReceipt: (String) -> Unit,
    onSendCoinUserMessage: (String, String) -> Unit,
    onSaveCoinPackages: (List<com.example.domain.model.BotCoinPackage>) -> Unit,
    onDeleteUploadedFile: (String) -> Unit,
    onInspectReceipt: (String, String) -> Unit,
    onClearReceiptUrl: () -> Unit,
    onTestAndSaveRateApi: (String, String, Boolean) -> Unit,
    onSaveQuickExtraConfig: (Map<String, String>) -> Unit
) {
    var broadcastMsg by remember { mutableStateOf("") }
    var targetChatInput by remember { mutableStateOf("") }
    var selectedTargetPlatform by remember { mutableStateOf<BotPlatform?>(null) }

    var prodName by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodDesc by remember { mutableStateOf("") }

    var ruleKeyword by remember { mutableStateOf("") }
    var ruleReply by remember { mutableStateOf("") }

    var logFilterLevel by remember { mutableStateOf("all") }
    val displayedLogs = remember(uiState.structuredLogs, logFilterLevel) {
        if (logFilterLevel == "all") uiState.structuredLogs
        else uiState.structuredLogs.filter { it.level.equals(logFilterLevel, ignoreCase = true) }
    }

    val ticketReplies = remember(bot.id) { mutableStateMapOf<String, String>() }

    uiState.resolvedReceiptUrl?.let { mediaUrl ->
        ReceiptMediaDialog(
            url = mediaUrl,
            onDismiss = onClearReceiptUrl
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مدیریت محتوا، پیام و لاگ‌ها", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = onRefreshAll,
                    enabled = !uiState.isManagingContent,
                    modifier = Modifier.testTag("content_refresh_btn")
                ) {
                    if (uiState.isManagingContent) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("بروزرسانی اطلاعات")
                }
            }
        }

        uiState.contentStatusMessage?.let { status ->
            item {
                Surface(
                    color = if (status.startsWith("❌")) ErrorRed.copy(alpha = 0.12f) else SuccessGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (status.startsWith("❌")) ErrorRed else SuccessGreen
                    )
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }

        // Template-specific manager: AI Assistant VIP & Quotas
        if (bot.templateId == "ai_assistant") {
            item {
                AiAssistantManagerPanel(
                    bot = bot,
                    uiState = uiState,
                    onAddAiPlan = onAddAiPlan,
                    onDeleteAiPlan = onDeleteAiPlan,
                    onApproveAiOrder = onApproveAiOrder,
                    onGrantAiCredits = onGrantAiCredits,
                    onInspectReceipt = onInspectReceipt
                )
            }
        }

        // Template-specific manager: Anonymous Chat — Coin Purchase System
        if (bot.templateId == "anon_chat") {
            item {
                AnonChatCoinManagerPanel(
                    bot = bot,
                    uiState = uiState,
                    onApproveCoinOrder = onApproveCoinOrder,
                    onRejectCoinOrder = onRejectCoinOrder,
                    onRequestCoinReceipt = onRequestCoinReceipt,
                    onSendCoinUserMessage = onSendCoinUserMessage,
                    onSaveCoinPackages = onSaveCoinPackages,
                    onInspectReceipt = onInspectReceipt
                )
            }
        }

        // Template-specific manager: File Uploader
        if (bot.templateId == "file_uploader") {
            item {
                FileUploaderManagerPanel(
                    bot = bot,
                    uiState = uiState,
                    onDeleteFile = onDeleteUploadedFile
                )
            }
        }

        // Template-specific manager: Currency & Crypto Custom API
        if (bot.templateId == "currency_crypto") {
            item {
                CurrencyCryptoApiPanel(
                    bot = bot,
                    uiState = uiState,
                    onTestRateApi = onTestAndSaveRateApi
                )
            }
        }

        // Template-specific manager: Group Guard Rules
        if (bot.templateId == "group_guard") {
            item {
                GroupGuardManagerPanel(
                    bot = bot,
                    uiState = uiState,
                    onSaveConfig = onSaveQuickExtraConfig
                )
            }
        }

        // Template-specific manager: Store Panel
        if (bot.templateId == "store_panel") {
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("مدیریت محصولات فروشگاه (${uiState.storeProducts.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedTextField(
                            value = prodName,
                            onValueChange = { prodName = it },
                            label = { Text("نام محصول") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = prodPrice,
                            onValueChange = { prodPrice = it },
                            label = { Text("قیمت (تومان)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = prodDesc,
                            onValueChange = { prodDesc = it },
                            label = { Text("توضیحات کوتاه") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onAddProduct(prodName, prodPrice, prodDesc)
                                prodName = ""
                                prodPrice = ""
                                prodDesc = ""
                            },
                            enabled = !uiState.isManagingContent && prodName.isNotBlank() && prodPrice.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_store_product_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("افزودن محصول به فروشگاه")
                        }

                        uiState.storeProducts.forEach { prod ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${prod.name} — ${prod.price} ت", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        if (prod.desc.isNotBlank()) {
                                            Text(prod.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف محصول", tint = ErrorRed)
                                    }
                                }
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
                        Text("سفارش‌های ثبت‌شده و رسیدها (${uiState.storeOrders.size})", style = MaterialTheme.typography.titleSmall)
                        if (uiState.storeOrders.isEmpty()) {
                            Text("هنوز سفارشی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            uiState.storeOrders.forEach { ord ->
                                StoreOrderReceiptItemCard(
                                    order = ord,
                                    isManagingContent = uiState.isManagingContent,
                                    onInspectReceipt = onInspectReceipt,
                                    onUpdateOrderStatus = onUpdateOrderStatus
                                )
                            }
                        }
                    }
                }
            }
        }

        // Template-specific manager: Support Tickets
        if (bot.templateId == "support_ticket") {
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("تیکت‌های پشتیبانی (${uiState.supportTickets.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        if (uiState.supportTickets.isEmpty()) {
                            Text("هنوز تیکتی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            uiState.supportTickets.forEach { t ->
                                val replyDraft = ticketReplies[t.id] ?: ""
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text("#${t.id} [${t.status}] • ${t.platform}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                        Text(t.message, style = MaterialTheme.typography.bodySmall)
                                        OutlinedTextField(
                                            value = replyDraft,
                                            onValueChange = { ticketReplies[t.id] = it },
                                            label = { Text("پاسخ ادمین به کاربر") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                onReplyTicket(t.id, replyDraft)
                                                ticketReplies[t.id] = ""
                                            },
                                            enabled = !uiState.isManagingContent && replyDraft.isNotBlank()
                                        ) {
                                            Text("ارسال پاسخ تیکت")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Template-specific manager: Channel Auto-Reply Rules
        if (bot.templateId == "channel_broadcaster") {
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
                        Text("قوانین پاسخ خودکار (${uiState.autoRules.size})", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = ruleKeyword,
                            onValueChange = { ruleKeyword = it },
                            label = { Text("کلمه کلیدی (مثلاً: قیمت)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ruleReply,
                            onValueChange = { ruleReply = it },
                            label = { Text("متن پاسخ خودکار") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onAddAutoRule(ruleKeyword, ruleReply)
                                ruleKeyword = ""
                                ruleReply = ""
                            },
                            enabled = !uiState.isManagingContent && ruleKeyword.isNotBlank() && ruleReply.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ثبت قانون خودکار")
                        }

                        uiState.autoRules.forEach { (k, v) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(k, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text(v, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteAutoRule(k) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف قانون", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (bot.templateId == "anon_chat") {
            item {
                OutlinedButton(
                    onClick = onClearAnonQueue,
                    enabled = !uiState.isManagingContent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک‌سازی صف انتظار چت ناشناس (anon_queue)")
                }
            }
        }

        // Universal Broadcast & Direct Reply Card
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "ارسال پیام به کاربران (${uiState.broadcastUsers.size} کاربر شناسایی‌شده)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    if (uiState.broadcastUsers.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = targetChatInput.isBlank(),
                                onClick = {
                                    targetChatInput = ""
                                    selectedTargetPlatform = null
                                },
                                label = { Text("همه کاربران (${uiState.broadcastUsers.size})") }
                            )
                            uiState.broadcastUsers.take(8).forEach { user ->
                                val platEnum = if (user.platform.equals("rubika", true)) BotPlatform.RUBIKA else BotPlatform.TELEGRAM
                                FilterChip(
                                    selected = targetChatInput == user.chatId,
                                    onClick = {
                                        targetChatInput = user.chatId
                                        selectedTargetPlatform = platEnum
                                    },
                                    label = { Text("${user.chatId.take(10)} (${platEnum.badge})") }
                                )
                            }
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = targetChatInput,
                            onValueChange = {
                                targetChatInput = it
                                selectedTargetPlatform = null
                            },
                            label = { Text("chat_id (خالی = ارسال همگانی)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = broadcastMsg,
                        onValueChange = { broadcastMsg = it },
                        label = { Text("متن پیام ارسالی از طرف ربات") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSendMessageOrBroadcast(broadcastMsg, targetChatInput, selectedTargetPlatform)
                            broadcastMsg = ""
                        },
                        enabled = !uiState.isManagingContent && broadcastMsg.isNotBlank() &&
                            (targetChatInput.isNotBlank() || uiState.broadcastUsers.isNotEmpty()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_broadcast_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (targetChatInput.isNotBlank()) "ارسال پیام به کاربر انتخاب‌شده" else "ارسال همگانی به همه")
                    }
                }
            }
        }

        // Structured Worker Logs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("لاگ رویدادهای اخیر (${displayedLogs.size})", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onClearLogs,
                            enabled = !uiState.isLoadingLogs && uiState.structuredLogs.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("clear_logs_btn")
                        ) {
                            Text("پاک کردن لاگ", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onRefreshLogs,
                            enabled = !uiState.isLoadingLogs,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("refresh_logs_btn")
                        ) {
                            Text("بروزرسانی", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "همه (${uiState.structuredLogs.size})",
                        "error" to "خطا (${uiState.structuredLogs.count { it.level.equals("error", true) }})",
                        "warn" to "هشدار (${uiState.structuredLogs.count { it.level.equals("warn", true) }})",
                        "info" to "اطلاعات (${uiState.structuredLogs.count { it.level.equals("info", true) }})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = logFilterLevel == key,
                            onClick = { logFilterLevel = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("log_filter_$key")
                        )
                    }
                }
            }
        }

        if (displayedLogs.isEmpty() && !uiState.isLoadingLogs) {
            item {
                Text(
                    text = if (uiState.structuredLogs.isEmpty()) "هنوز رویدادی در ورکر ثبت نشده است." else "لاگی در این فیلتر وجود ندارد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(displayedLogs) { log ->
                val accent = when (log.level.lowercase()) {
                    "error" -> ErrorRed
                    "warn" -> CloudflareOrange
                    else -> SuccessGreen
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${log.level.uppercase()} • ${log.source}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = log.at.take(19).replace("T", " "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = log.detail,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                    }
                }
            }
        }
    }
}
