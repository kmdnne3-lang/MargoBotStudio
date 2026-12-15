package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BroadcastMessageEntity
import com.example.data.local.DeployedBotEntity
import com.example.data.local.ExternalApiEntity
import com.example.data.local.ManagedUserEntity
import com.example.data.local.PlatformConfigEntity
import com.example.data.security.CryptoManager
import com.example.domain.model.BotPlatform
import com.example.domain.model.FinancialRecord
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.RubikaEmerald
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TelegramBlue

@Composable
fun AdminFinancialSection(
    records: List<FinancialRecord>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onReviewDecision: (record: FinancialRecord, decision: String, reason: String) -> Unit
) {
    var filterStatus by remember { mutableStateOf("ALL") } // ALL, PENDING, DONE
    var inspectingRecord by remember { mutableStateOf<FinancialRecord?>(null) }
    var rejectTarget by remember { mutableStateOf<FinancialRecord?>(null) }

    val filtered = records.filter { r ->
        when (filterStatus) {
            "PENDING" -> r.status.contains("انتظار")
            "DONE" -> !r.status.contains("انتظار")
            else -> true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مدیریت مالی و بررسی رسیدها", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "سفارش‌های فروشگاه و خرید اشتراک VIP هوش مصنوعی؛ بررسی دستی و تایید ادمین الزامی است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onRefresh, enabled = !isLoading, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "بروزرسانی", modifier = Modifier.size(16.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filterStatus == "ALL", onClick = { filterStatus = "ALL" }, label = { Text("همه (${records.size})") })
            FilterChip(selected = filterStatus == "PENDING", onClick = { filterStatus = "PENDING" }, label = { Text("در انتظار بررسی (${records.count { it.status.contains("انتظار") }})") })
            FilterChip(selected = filterStatus == "DONE", onClick = { filterStatus = "DONE" }, label = { Text("تعیین‌تکلیف‌شده") })
        }

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (filtered.isEmpty()) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "سفارش یا رسید مالی ثبت‌شده‌ای یافت نشد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { rec ->
                val isApproved = rec.status.contains("تایید") || rec.status.contains("تکمیل")
                val isRejected = rec.status.contains("رد") || rec.status.contains("بازپرداخت")
                val statusColor = when {
                    isApproved -> SuccessGreen
                    isRejected -> ErrorRed
                    else -> AmberSecondary
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = statusColor)
                                Column {
                                    Text("${rec.title} • ${rec.amount}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${rec.sourceBotName} (${rec.sourceKind}) • کاربر ${rec.userId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                Text(rec.status, style = MaterialTheme.typography.labelSmall, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }

                        if (rec.receiptText.isNotBlank() || rec.receiptFileId.isNotBlank()) {
                            Text(
                                "رسید: ${rec.receiptText.ifBlank { "تصویر / فایل ضمیمه (${rec.receiptFileId.take(14)})" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onReviewDecision(rec, "APPROVE", "تایید دستی توسط مدیر مالی") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("تایید رسید")
                            }
                            OutlinedButton(
                                onClick = { rejectTarget = rec },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("رد / بازپرداخت")
                            }
                            TextButton(onClick = { inspectingRecord = rec }) {
                                Text("مشاهده رسید")
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { inspectingRecord = null },
            title = { Text("جزئیات رسید #${rec.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ربات: ${rec.sourceBotName} (${rec.sourceKind})", style = MaterialTheme.typography.bodySmall)
                    Text("کاربر: ${rec.userId} | پلتفرم: ${rec.platform}", style = MaterialTheme.typography.bodySmall)
                    Text("عنوان / اقلام: ${rec.title}", style = MaterialTheme.typography.bodySmall)
                    Text("مبلغ: ${rec.amount}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("متن رسید: ${rec.receiptText.ifBlank { "ندارد" }}", style = MaterialTheme.typography.bodySmall)
                    Text("شناسه فایل ضمیمه: ${rec.receiptFileId.ifBlank { "ندارد" }}", style = MaterialTheme.typography.bodySmall)
                    Text("وضعیت فعلی: ${rec.status}", style = MaterialTheme.typography.bodySmall, color = AmberSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingRecord = null }) { Text("بستن") }
            }
        )
    }

    rejectTarget?.let { rec ->
        var reason by remember { mutableStateOf("") }
        var isRefund by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("رد یا بازپرداخت سفارش ${rec.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("دلیل رد / یادداشت") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isRefund, onClick = { isRefund = false }, label = { Text("رد رسید") })
                        FilterChip(selected = isRefund, onClick = { isRefund = true }, label = { Text("ثبت بازپرداخت") })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewDecision(rec, if (isRefund) "REFUND" else "REJECT", reason)
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) { Text("ثبت تصمیم") }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun AdminMessagingSection(
    users: List<ManagedUserEntity>,
    messages: List<BroadcastMessageEntity>,
    isBusy: Boolean,
    onSendMessage: (targetType: String, selectedIds: List<String>, platform: BotPlatform, title: String, body: String) -> Unit
) {
    var targetType by remember { mutableStateOf("ALL") } // ALL, SELECTED, ADMINS, BOT_OWNERS, NOTICE
    var platform by remember { mutableStateOf(BotPlatform.DUAL) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var customUserIds by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مرکز ارسال پیام و اطلاعیه‌ها", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "ارسال پیام تفکیک‌شده برای تلگرام و روبیکا به کاربران، مدیران، مالکان ربات یا اطلاعیه عمومی",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("گیرندگان:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "همه کاربران",
                        "SELECTED" to "کاربران خاص",
                        "ADMINS" to "مدیران",
                        "BOT_OWNERS" to "مالکان ربات",
                        "NOTICE" to "اطلاعیه سیستمی"
                    ).forEach { (k, label) ->
                        FilterChip(selected = targetType == k, onClick = { targetType = k }, label = { Text(label) })
                    }
                }

                Text("پلتفرم ارسال (تفکیک‌شده):", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotPlatform.entries.forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p.labelFa) })
                    }
                }

                if (targetType == "SELECTED") {
                    OutlinedTextField(
                        value = customUserIds,
                        onValueChange = { customUserIds = it },
                        label = { Text("شناسه‌های کاربری (با کاما یا خط جدید جدا کنید)") },
                        placeholder = { Text("مثال: ${users.take(2).joinToString(",") { it.userId }}") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان پیام / اطلاعیه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("متن پیام") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val ids = customUserIds.split(",", "\n", " ").map { it.trim() }.filter { it.isNotBlank() }
                        onSendMessage(targetType, ids, platform, title, body)
                    },
                    enabled = !isBusy && body.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_send_broadcast_btn")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("ارسال واقعی پیام")
                }
            }
        }

        Text("تاریخچه ارسال پیام‌ها (${messages.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        messages.forEach { msg ->
            val stColor = when (msg.status) {
                "SENT" -> SuccessGreen
                "PARTIAL" -> CloudflareOrange
                else -> ErrorRed
            }
            Card(
                shape = MaterialTheme.shapes.small,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(msg.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        MiniInfoBadge("${msg.platform} • ${msg.status}", stColor)
                    }
                    Text(msg.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "موفق: ${msg.sentCount} | ناموفق: ${msg.failedCount} | توسط ${msg.createdByAdmin} در ${fmtTime(msg.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun AdminPlatformDedicatedSection(
    platformName: String,
    config: PlatformConfigEntity?,
    bots: List<DeployedBotEntity>,
    isBusy: Boolean,
    onProbe: (String) -> Unit,
    onSaveConfig: (platformName: String, baseUrl: String, newRawToken: String?, pollingSec: Int, autoRepair: Boolean, proxy: Boolean, notes: String) -> Unit
) {
    val isTg = platformName == "TELEGRAM"
    val accent = if (isTg) TelegramBlue else RubikaEmerald
    val platformBots = bots.filter {
        if (isTg) it.platform == BotPlatform.TELEGRAM || it.platform == BotPlatform.DUAL
        else it.platform == BotPlatform.RUBIKA || it.platform == BotPlatform.DUAL
    }

    var baseUrl by remember(config?.apiBaseUrl) { mutableStateOf(config?.apiBaseUrl ?: if (isTg) "https://api.telegram.org" else "https://botapi.rubika.ir/v3") }
    var newToken by remember { mutableStateOf("") }
    var pollingSec by remember(config?.pollingIntervalSec) { mutableStateOf((config?.pollingIntervalSec ?: 3).toString()) }
    var autoRepair by remember(config?.autoWebhookRepair) { mutableStateOf(config?.autoWebhookRepair ?: true) }
    var customProxy by remember(config?.customProxyEnabled) { mutableStateOf(config?.customProxyEnabled ?: false) }
    var notes by remember(config?.notes) { mutableStateOf(config?.notes ?: "") }

    val maskedSavedToken = remember(config?.encryptedDefaultToken) {
        val raw = CryptoManager.decrypt(config?.encryptedDefaultToken.orEmpty())
        CryptoManager.maskSecret(raw)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (isTg) "مدیریت اختصاصی API تلگرام" else "مدیریت اختصاصی API روبیکا و پل زنده",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (isTg) Icons.Rounded.Send else Icons.Rounded.Forum, contentDescription = null, tint = accent)
                        Column {
                            Text(config?.lastStatus ?: "آماده بررسی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                            Text("ربات‌های متصل: ${platformBots.size} | فعال: ${platformBots.count { it.isActive }}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Button(onClick = { onProbe(platformName) }, enabled = !isBusy, shape = RoundedCornerShape(10.dp)) {
                        Text("تست اتصال زنده")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniInfoBadge("درخواست امروز: ${config?.requestCountToday ?: 0}", accent)
                    MiniInfoBadge("خطاهای امروز: ${config?.errorCountToday ?: 0}", if ((config?.errorCountToday ?: 0) > 0) ErrorRed else SuccessGreen)
                }
                if (!config?.lastError.isNullOrBlank()) {
                    Text("آخرین خطا: ${config?.lastError}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("پیکربندی و امنیت اتصال", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("آدرس پایه API") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = newToken,
                    onValueChange = { newToken = it },
                    label = { Text("توکن تست پیش‌فرض (رمزنگاری AES-GCM)") },
                    placeholder = { Text("ذخیره‌شده: $maskedSavedToken") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = pollingSec, onValueChange = { pollingSec = it.filter(Char::isDigit) }, label = { Text("بازه پولینگ / همگام‌سازی (ثانیه)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تعمیر خودکار وب‌هوک / پل زنده", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoRepair, onCheckedChange = { autoRepair = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("پروکسی رله کلادفلر", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = customProxy, onCheckedChange = { customProxy = it })
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("یادداشت فنی") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSaveConfig(platformName, baseUrl, newToken.ifBlank { null }, pollingSec.toIntOrNull() ?: 3, autoRepair, customProxy, notes)
                        newToken = ""
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ذخیره تنظیمات پلتفرم") }
            }
        }
    }
}

@Composable
fun AdminExternalApisSection(
    apis: List<ExternalApiEntity>,
    isBusy: Boolean,
    onSaveApi: (id: String?, name: String, provider: String, endpoint: String, rawKey: String?, enabled: Boolean, rateLimit: Int) -> Unit,
    onTestApi: (String) -> Unit,
    onDeleteApi: (String) -> Unit
) {
    var editingApi by remember { mutableStateOf<ExternalApiEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مدیریت متمرکز APIهای خارجی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "مدیریت و تست سرویس‌های هوش مصنوعی، نرخ ارز، ایمیل موقت و موزیک با کلیدهای رمزنگاری‌شده",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { showCreateDialog = true }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("افزودن API")
            }
        }

        apis.forEach { api ->
            val masked = remember(api.encryptedApiKey) {
                CryptoManager.maskSecret(CryptoManager.decrypt(api.encryptedApiKey))
            }
            val ok = api.lastError.isBlank()
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (api.isEnabled) MaterialTheme.colorScheme.outline else CloudflareOrange.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Api, contentDescription = null, tint = if (ok) CyanPrimary else ErrorRed)
                            Column {
                                Text(api.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${api.provider} • کلید: $masked", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        MiniInfoBadge(api.lastStatus, if (ok) SuccessGreen else ErrorRed)
                    }
                    Text(api.endpointUrl, style = MaterialTheme.typography.labelSmall, color = CyanPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniInfoBadge("محدودیت: ${api.rateLimitPerMin}/دقیقه")
                        if (api.lastLatencyMs > 0) MiniInfoBadge("تأخیر: ${api.lastLatencyMs}ms", AmberSecondary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onTestApi(api.id) }, enabled = !isBusy, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("تست سلامت")
                        }
                        OutlinedButton(onClick = { editingApi = api }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("کلید / ویرایش")
                        }
                        TextButton(onClick = { onDeleteApi(api.id) }, colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingApi != null) {
        val target = editingApi
        var name by remember { mutableStateOf(target?.name ?: "") }
        var provider by remember { mutableStateOf(target?.provider ?: "Custom") }
        var endpoint by remember { mutableStateOf(target?.endpointUrl ?: "https://") }
        var rawKey by remember { mutableStateOf("") }
        var rate by remember { mutableStateOf((target?.rateLimitPerMin ?: 60).toString()) }
        var enabled by remember { mutableStateOf(target?.isEnabled ?: true) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false; editingApi = null },
            title = { Text(if (target == null) "افزودن سرویس API جدید" else "ویرایش ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام سرویس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("ارائه‌دهنده (Provider)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("آدرس Endpoint") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = rawKey,
                        onValueChange = { rawKey = it },
                        label = { Text("API Key جدید (اختیاری در ویرایش)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = rate, onValueChange = { rate = it.filter(Char::isDigit) }, label = { Text("سقف درخواست در دقیقه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("سرویس فعال باشد", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveApi(target?.id, name, provider, endpoint, rawKey.ifBlank { null }, enabled, rate.toIntOrNull() ?: 60)
                    showCreateDialog = false
                    editingApi = null
                }) { Text("ذخیره امن") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false; editingApi = null }) { Text("انصراف") }
            }
        )
    }
}
