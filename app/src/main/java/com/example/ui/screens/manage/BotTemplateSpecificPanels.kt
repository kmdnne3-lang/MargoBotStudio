package com.example.ui.screens.manage

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.domain.model.BotAiOrder
import com.example.domain.model.BotCoinOrder
import com.example.domain.model.BotCoinPackage
import com.example.domain.model.BotAiPlan
import com.example.domain.model.BotAiUserSummary
import com.example.domain.model.BotStoreOrder
import com.example.domain.model.BotUploadedFile
import com.example.ui.components.LtrCopyableBox
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState
import org.json.JSONObject

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantManagerPanel(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onAddAiPlan: (name: String, price: String, credits: Int, days: Int, unlimited: Boolean) -> Unit,
    onDeleteAiPlan: (String) -> Unit,
    onApproveAiOrder: (orderId: String, approve: Boolean) -> Unit,
    onGrantAiCredits: (userId: String, credits: Int, days: Int, unlimited: Boolean) -> Unit,
    onInspectReceipt: (platform: String, fileId: String) -> Unit
) {
    var planName by remember { mutableStateOf("") }
    var planPrice by remember { mutableStateOf("") }
    var planCredits by remember { mutableStateOf("50") }
    var planDays by remember { mutableStateOf("30") }
    var planUnlimited by remember { mutableStateOf(false) }

    var manualUserId by remember { mutableStateOf("") }
    var manualCredits by remember { mutableStateOf("50") }
    var manualDays by remember { mutableStateOf("30") }
    var manualUnlimited by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. VIP Plans Card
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
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "مدیریت بسته‌های اشتراک هوش مصنوعی (${uiState.aiPlans.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Text(
                    text = if (bot.aiApiKey.isNotBlank()) "توکن AI اختصاصی ثبت شده است (${bot.aiApiKey.take(6)}...)" else "در حال استفاده از Workers AI کلادفلر / سرویس رایگان",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = planName,
                    onValueChange = { planName = it },
                    label = { Text("نام بسته (مثلاً اشتراک طلایی ماهانه)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_plan_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = planPrice,
                        onValueChange = { planPrice = it },
                        label = { Text("قیمت (تومان)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_plan_price_input")
                    )
                    OutlinedTextField(
                        value = planDays,
                        onValueChange = { planDays = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت (روز)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اشتراک نامحدود (VIP)", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = planUnlimited,
                        onCheckedChange = { planUnlimited = it }
                    )
                }

                if (!planUnlimited) {
                    OutlinedTextField(
                        value = planCredits,
                        onValueChange = { planCredits = it.filter { ch -> ch.isDigit() } },
                        label = { Text("تعداد پیام اعتبار") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        onAddAiPlan(
                            planName,
                            planPrice,
                            planCredits.toIntOrNull() ?: 50,
                            planDays.toIntOrNull() ?: 30,
                            planUnlimited
                        )
                        planName = ""
                        planPrice = ""
                    },
                    enabled = !uiState.isManagingContent && planName.isNotBlank() && planPrice.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_ai_plan_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("افزودن بسته اشتراک")
                }

                uiState.aiPlans.forEach { plan: BotAiPlan ->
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
                                Text(
                                    text = "${plan.name} — ${plan.price} ت",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (plan.unlimited) "نامحدود (${plan.days} روز)" else "${plan.credits} پیام (${plan.days} روز)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteAiPlan(plan.id) },
                                modifier = Modifier.testTag("delete_ai_plan_${plan.id}")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف بسته", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }

        // 2. AI Subscription Orders & Receipts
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
                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("سفارش‌ها و رسیدهای اشتراک (${uiState.aiOrders.size})", style = MaterialTheme.typography.titleSmall)
                }

                if (uiState.aiOrders.isEmpty()) {
                    Text(
                        text = "هنوز سفارشی برای اشتراک VIP ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    uiState.aiOrders.forEach { ord: BotAiOrder ->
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
                                Text(
                                    text = "${ord.id} | ${ord.planName} (${ord.price} ت)",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "وضعیت: ${ord.status} • کاربر: ${ord.userId} (${ord.platform})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ord.status.contains("تایید شده")) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (ord.receiptText.isNotBlank()) {
                                    Text(
                                        text = "متن رسید: ${ord.receiptText}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (ord.receiptFileId.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onInspectReceipt(ord.receiptPlatform.ifBlank { ord.platform }, ord.receiptFileId) },
                                        enabled = !uiState.isManagingContent,
                                        modifier = Modifier.testTag("ai_receipt_file_btn_${ord.id}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("مشاهده فایل رسید 🧾")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApproveAiOrder(ord.id, true) },
                                        enabled = !uiState.isManagingContent,
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("approve_ai_order_${ord.id}")
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("تایید اشتراک ✅", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onApproveAiOrder(ord.id, false) },
                                        enabled = !uiState.isManagingContent,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("reject_ai_order_${ord.id}")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("رد ❌", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Users & Manual Quota Grant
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
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("کاربران و اعطای دستی سهمیه (${uiState.aiUsers.size})", style = MaterialTheme.typography.titleSmall)
                }

                if (uiState.aiUsers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.aiUsers.take(12).forEach { u: BotAiUserSummary ->
                            val badge = if (u.isVip || u.unlimited) "VIP" else "${u.credits} اعتبار"
                            FilterChip(
                                selected = manualUserId == u.userId,
                                onClick = { manualUserId = u.userId },
                                label = { Text("${u.userId.take(10)} ($badge)") }
                            )
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = manualUserId,
                        onValueChange = { manualUserId = it },
                        label = { Text("User ID کاربر") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_manual_userid_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualCredits,
                        onValueChange = { manualCredits = it.filter { ch -> ch.isDigit() } },
                        label = { Text("تعداد اعتبار اضافی") },
                        singleLine = true,
                        enabled = !manualUnlimited,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualDays,
                        onValueChange = { manualDays = it.filter { ch -> ch.isDigit() } },
                        label = { Text("روز VIP") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تبدیل به VIP نامحدود", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = manualUnlimited,
                        onCheckedChange = { manualUnlimited = it }
                    )
                }

                Button(
                    onClick = {
                        onGrantAiCredits(
                            manualUserId,
                            manualCredits.toIntOrNull() ?: 50,
                            manualDays.toIntOrNull() ?: 30,
                            manualUnlimited
                        )
                    },
                    enabled = !uiState.isManagingContent && manualUserId.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grant_ai_credits_btn")
                ) {
                    Text("اعطای سهمیه / فعال‌سازی VIP")
                }
            }
        }
    }
}

@Composable
fun StoreOrderReceiptItemCard(
    order: BotStoreOrder,
    isManagingContent: Boolean,
    onInspectReceipt: (platform: String, fileId: String) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String) -> Unit
) {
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
            Text(
                text = "${order.id} | ${order.total} ت | ${order.status}",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
            if (order.itemsSummary.isNotBlank()) {
                Text("اقلام: ${order.itemsSummary}", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = "کاربر: ${order.userId} (${order.platform})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (order.receiptText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "🧾 رسید متنی مشتری:\n${order.receiptText}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }
            }
            if (order.receiptFileId.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        onInspectReceipt(
                            order.receiptPlatform.ifBlank { order.platform },
                            order.receiptFileId
                        )
                    },
                    enabled = !isManagingContent,
                    modifier = Modifier.testTag("store_receipt_file_btn_${order.id}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("مشاهده فایل رسید 🧾")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("تایید شد", "ارسال شد", "لغو شد").forEach { st ->
                    OutlinedButton(
                        onClick = { onUpdateOrderStatus(order.id, st) },
                        enabled = !isManagingContent,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("store_order_status_${order.id}_$st")
                    ) {
                        Text(st, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun FileUploaderManagerPanel(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onDeleteFile: (code: String) -> Unit
) {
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
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("فایل‌های آپلودشده (${uiState.uploadedFiles.size})", style = MaterialTheme.typography.titleSmall)
            }
            if (uiState.uploadedFiles.isEmpty()) {
                Text(
                    text = "هنوز فایلی برای این ربات آپلود نشده است. یک فایل یا عکس داخل ربات بفرستید تا لینک دانلود آن ساخته شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val base = bot.workerUrl.trimEnd('/')
                uiState.uploadedFiles.forEach { file: BotUploadedFile ->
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${file.name.ifBlank { file.fileType }} • کد: ${file.code}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "پلتفرم: ${file.platform} • دانلودها: ${file.downloads}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteFile(file.code) },
                                    modifier = Modifier.testTag("delete_uploaded_file_${file.code}")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف فایل", tint = ErrorRed)
                                }
                            }
                            if (base.isNotBlank()) {
                                LtrCopyableBox(
                                    label = "لینک مستقیم دانلود",
                                    value = "$base/download/${file.code}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CurrencyCryptoApiPanel(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onTestRateApi: (customUrl: String, fallbackUsdToman: String, saveAlso: Boolean) -> Unit
) {
    val parsedExtra = remember(bot.extraConfigJson) {
        runCatching { JSONObject(bot.extraConfigJson.ifBlank { "{}" }) }.getOrDefault(JSONObject())
    }
    var customApiUrl by remember(bot.id, bot.extraConfigJson) {
        mutableStateOf(parsedExtra.optString("CUSTOM_RATE_API", ""))
    }
    var usdFallback by remember(bot.id, bot.extraConfigJson) {
        mutableStateOf(parsedExtra.optString("TOMAN_USD_FALLBACK", "70000").ifBlank { "70000" })
    }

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
                Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = CloudflareOrange)
                Text("اتصال API نرخ ارز و رمزارز اختصاصی", style = MaterialTheme.typography.titleSmall)
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = customApiUrl,
                    onValueChange = { customApiUrl = it },
                    label = { Text("CUSTOM_RATE_API (URL JSON)") },
                    placeholder = { Text("https://api.example.com/rates.json") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_rate_api_input")
                )
                OutlinedTextField(
                    value = usdFallback,
                    onValueChange = { usdFallback = it.filter { ch -> ch.isDigit() } },
                    label = { Text("TOMAN_USD_FALLBACK (نرخ پایه دلار به تومان)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("usd_fallback_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onTestRateApi(customApiUrl, usdFallback, false) },
                    enabled = !uiState.isManagingContent && customApiUrl.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_rate_api_btn")
                ) {
                    Text("تست JSON")
                }
                Button(
                    onClick = { onTestRateApi(customApiUrl, usdFallback, true) },
                    enabled = !uiState.isManagingContent && !uiState.isDeploying,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("save_rate_api_btn")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("تست و ذخیره روی ورکر")
                }
            }

            uiState.customRateApiTestOutput?.let { out ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = out,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GroupGuardManagerPanel(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onSaveConfig: (Map<String, String>) -> Unit
) {
    val parsedExtra = remember(bot.extraConfigJson) {
        runCatching { JSONObject(bot.extraConfigJson.ifBlank { "{}" }) }.getOrDefault(JSONObject())
    }
    var badWords by remember(bot.id, bot.extraConfigJson) {
        mutableStateOf(parsedExtra.optString("BAD_WORDS", "تبلیغ,قمار"))
    }
    var welcomeGroup by remember(bot.id, bot.extraConfigJson) {
        mutableStateOf(parsedExtra.optString("WELCOME_GROUP", "خوش آمدی! لطفاً قوانین گروه را رعایت کن و لینک نفرست."))
    }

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
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("تنظیمات ضدلینک و مدیریت گروه", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = "داخل گروه دستور /panel یا /lock link را بزنید؛ پنل دکمه‌ای قفل لینک و ضداسپم برای ادمین گروه نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = badWords,
                onValueChange = { badWords = it },
                label = { Text("کلمات ممنوعه (با کاما جدا کنید)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guard_bad_words_input")
            )
            OutlinedTextField(
                value = welcomeGroup,
                onValueChange = { welcomeGroup = it },
                label = { Text("پیام خوش‌آمد عضو جدید") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guard_welcome_input")
            )
            Button(
                onClick = {
                    onSaveConfig(
                        mapOf(
                            "BAD_WORDS" to badWords.trim(),
                            "WELCOME_GROUP" to welcomeGroup.trim()
                        )
                    )
                },
                enabled = !uiState.isManagingContent && !uiState.isDeploying,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_guard_rules_btn")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("ذخیره قوانین ضدلینک در ورکر")
            }
        }
    }
}

@Composable
fun ReceiptMediaDialog(
    url: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فایل رسید پرداخت") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "لینک مستقیم فایل رسید از سرور پیام‌رسان دریافت شد:",
                    style = MaterialTheme.typography.bodySmall
                )
                LtrCopyableBox(label = "آدرس دانلود فایل", value = url)
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_receipt_browser_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("باز کردن در مرورگر")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}

// ================= Anonymous Chat — Coin Purchase Management =================

private fun coinPayAmount(p: BotCoinPackage): Long =
    p.price - (p.price * p.discount.coerceIn(0, 90) / 100L)

private fun coinStatusFa(status: String): String = when (status) {
    "PENDING" -> "ثبت شده ⏳"
    "AWAITING_RECEIPT" -> "در انتظار رسید 🧾"
    "UNDER_REVIEW" -> "در انتظار بررسی 👀"
    "PAID" -> "پرداخت شد 💳"
    "REJECTED" -> "رد شده ❌"
    "CANCELLED" -> "لغو شده 🚫"
    "COMPLETED" -> "تکمیل شده ✅"
    else -> status
}

private fun coinStatusColor(status: String): androidx.compose.ui.graphics.Color = when (status) {
    "COMPLETED" -> SuccessGreen
    "REJECTED", "CANCELLED" -> ErrorRed
    else -> CloudflareOrange
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun AnonChatCoinManagerPanel(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onApproveCoinOrder: (String) -> Unit,
    onRejectCoinOrder: (String, String) -> Unit,
    onRequestCoinReceipt: (String) -> Unit,
    onSendCoinUserMessage: (String, String) -> Unit,
    onSaveCoinPackages: (List<BotCoinPackage>) -> Unit,
    onInspectReceipt: (platform: String, fileId: String) -> Unit
) {
    var pkgDraft by remember { mutableStateOf<List<BotCoinPackage>>(emptyList()) }
    var editingPkg by remember { mutableStateOf<BotCoinPackage?>(null) }
    var addingPkg by remember { mutableStateOf(false) }
    var rejectOrderId by remember { mutableStateOf<String?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var msgOrderId by remember { mutableStateOf<String?>(null) }
    var msgText by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    // keep draft in sync with loaded data
    androidx.compose.runtime.LaunchedEffect(uiState.coinPackages) {
        pkgDraft = uiState.coinPackages
    }

    val filters = listOf(
        "ALL" to "همه سفارش‌ها",
        "AWAITING_RECEIPT" to "سفارش‌های جدید",
        "UNDER_REVIEW" to "رسیدهای در انتظار بررسی",
        "COMPLETED" to "خریدهای تکمیل‌شده",
        "REJECTED" to "ردشده",
        "CANCELLED" to "لغوشده"
    )
    val filteredOrders = uiState.coinOrders.filter {
        statusFilter == "ALL" || it.status == statusFilter
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // ---------- 1. Coin packages management ----------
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
                    Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("بسته‌های سکه (${pkgDraft.size})", style = MaterialTheme.typography.titleSmall)
                }

                if (pkgDraft.isEmpty()) {
                    Text(
                        text = "هنوز بسته‌ای تعریف نشده است. با دکمه «افزودن بسته» اولین بسته را بسازید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    pkgDraft.sortedBy { it.sort }.forEachIndexed { idx, p ->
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = (if (p.active) "🟢 " else "🔴 ") + p.name + " — " + p.coins + " سکه",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "قیمت: " + p.price + " ت" +
                                                (if (p.discount > 0) " | تخفیف: " + p.discount + "% (پرداخت: " + coinPayAmount(p) + " ت)" else ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingPkg = p },
                                        modifier = Modifier.testTag("edit_coin_pkg_${p.id}")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = "ویرایش بسته", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = {
                                            pkgDraft = pkgDraft.filterNot { it.id == p.id }
                                        },
                                        modifier = Modifier.testTag("delete_coin_pkg_${p.id}")
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف بسته", tint = ErrorRed)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val sorted = pkgDraft.sortedBy { it.sort }
                                                val a = sorted[idx - 1]
                                                val b = sorted[idx]
                                                pkgDraft = pkgDraft.map {
                                                    when (it.id) {
                                                        a.id -> it.copy(sort = b.sort)
                                                        b.id -> it.copy(sort = a.sort)
                                                        else -> it
                                                    }
                                                }
                                            }
                                        },
                                        enabled = idx > 0
                                    ) {
                                        Text("↑ بالاتر")
                                    }
                                    TextButton(
                                        onClick = {
                                            val sorted = pkgDraft.sortedBy { it.sort }
                                            if (idx < sorted.size - 1) {
                                                val a = sorted[idx + 1]
                                                val b = sorted[idx]
                                                pkgDraft = pkgDraft.map {
                                                    when (it.id) {
                                                        a.id -> it.copy(sort = b.sort)
                                                        b.id -> it.copy(sort = a.sort)
                                                        else -> it
                                                    }
                                                }
                                            }
                                        },
                                        enabled = idx < pkgDraft.size - 1
                                    ) {
                                        Text("↓ پایین‌تر")
                                    }
                                    TextButton(
                                        onClick = {
                                            pkgDraft = pkgDraft.map {
                                                if (it.id == p.id) it.copy(active = !it.active) else it
                                            }
                                        }
                                    ) {
                                        Text(if (p.active) "غیرفعال‌سازی" else "فعال‌سازی")
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { addingPkg = true },
                        enabled = !uiState.isManagingContent,
                        modifier = Modifier.testTag("add_coin_pkg_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("افزودن بسته")
                    }
                    OutlinedButton(
                        onClick = { onSaveCoinPackages(pkgDraft.sortedBy { it.sort }) },
                        enabled = !uiState.isManagingContent && pkgDraft.isNotEmpty(),
                        modifier = Modifier.testTag("save_coin_pkgs_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("ذخیره تغییرات بسته‌ها")
                    }
                }
            }
        }

        // ---------- 2. Coin purchase orders ----------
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
                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("مدیریت خرید سکه (${uiState.coinOrders.size} سفارش)", style = MaterialTheme.typography.titleSmall)
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (filteredOrders.isEmpty()) {
                    Text(
                        text = "سفارشی در این دسته وجود ندارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    filteredOrders.forEach { ord: BotCoinOrder ->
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = ord.id + " | " + ord.pkgName,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = coinStatusFa(ord.status),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = coinStatusColor(ord.status)
                                    )
                                }
                                Text(
                                    text = "کاربر: " + ord.userId + " (" + ord.platform + ") | " + ord.coins + " سکه | " + ord.payAmount + " ت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "تاریخ خرید: " + ord.createdAt.take(16).replace("T", " ") +
                                        " | رسیدها: " + ord.receipts.size,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (ord.rejectReason.isNotBlank()) {
                                    Text(
                                        text = "دلیل رد: " + ord.rejectReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRed
                                    )
                                }
                                if (ord.txId.isNotBlank()) {
                                    Text(
                                        text = "شناسه تراکنش شارژ: " + ord.txId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen
                                    )
                                }
                                ord.receipts.lastOrNull()?.let { rc ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (rc.fileId.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onInspectReceipt(rc.platform.ifBlank { ord.platform }, rc.fileId) },
                                                enabled = !uiState.isManagingContent,
                                                modifier = Modifier.testTag("coin_receipt_file_btn_${ord.id}")
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text("مشاهده رسید #" + rc.n + " 🧾", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (rc.text.isNotBlank()) {
                                            Text(
                                                text = "متن رسید: " + rc.text.take(120),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!ord.charged && ord.status != "COMPLETED") {
                                        Button(
                                            onClick = { onApproveCoinOrder(ord.id) },
                                            enabled = !uiState.isManagingContent,
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("approve_coin_order_${ord.id}")
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("تایید پرداخت ✅", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                rejectOrderId = ord.id
                                                rejectReason = ""
                                            },
                                            enabled = !uiState.isManagingContent,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("reject_coin_order_${ord.id}")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("رد پرداخت ❌", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                        }
                                        OutlinedButton(
                                            onClick = { onRequestCoinReceipt(ord.id) },
                                            enabled = !uiState.isManagingContent,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("درخواست رسید جدید 🧾", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            msgOrderId = ord.id
                                            msgText = ""
                                        },
                                        enabled = !uiState.isManagingContent,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("msg_coin_user_${ord.id}")
                                    ) {
                                        Text("ارسال پیام به کاربر 📨", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (ord.statusHistory.isNotEmpty()) {
                                    Text(
                                        text = "🕘 تاریخچه: " + ord.statusHistory.takeLast(3).joinToString(" | "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------- dialogs ----------
    editingPkg?.let { current ->
        var name by remember(current.id) { mutableStateOf(current.name) }
        var coins by remember(current.id) { mutableStateOf(current.coins.toString()) }
        var price by remember(current.id) { mutableStateOf(current.price.toString()) }
        var discount by remember(current.id) { mutableStateOf(current.discount.toString()) }
        var desc by remember(current.id) { mutableStateOf(current.desc) }
        var active by remember(current.id) { mutableStateOf(current.active) }
        AlertDialog(
            onDismissRequest = { editingPkg = null },
            title = { Text("ویرایش بسته سکه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام بسته") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = coins,
                            onValueChange = { coins = it.filter { ch -> ch.isDigit() } },
                            label = { Text("تعداد سکه") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                            label = { Text("قیمت (تومان)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("تخفیف (درصد)") },
                        singleLine = true
                    )
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") })
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("بسته فعال باشد؟")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = BotCoinPackage(
                            id = current.id,
                            name = name.ifBlank { current.name },
                            coins = coins.toIntOrNull() ?: current.coins,
                            price = price.toLongOrNull() ?: current.price,
                            discount = discount.toIntOrNull() ?: 0,
                            desc = desc,
                            active = active,
                            sort = current.sort
                        )
                        pkgDraft = pkgDraft.map { if (it.id == current.id) updated else it }
                        onSaveCoinPackages(pkgDraft.sortedBy { it.sort })
                        editingPkg = null
                    },
                    enabled = name.isNotBlank() && (coins.toIntOrNull() ?: 0) > 0
                ) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPkg = null }) { Text("انصراف") }
            }
        )
    }

    if (addingPkg) {
        var name by remember { mutableStateOf("") }
        var coins by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var discount by remember { mutableStateOf("0") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingPkg = false },
            title = { Text("افزودن بسته سکه جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام بسته (مثلاً بسته طلایی)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = coins,
                            onValueChange = { coins = it.filter { ch -> ch.isDigit() } },
                            label = { Text("تعداد سکه") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                            label = { Text("قیمت (تومان)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("تخفیف (درصد، اختیاری)") },
                        singleLine = true
                    )
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val maxSort = pkgDraft.maxOfOrNull { it.sort } ?: 0
                        val newPkg = BotCoinPackage(
                            id = "cp_" + System.currentTimeMillis().toString(36),
                            name = name,
                            coins = coins.toIntOrNull() ?: 0,
                            price = price.toLongOrNull() ?: 0L,
                            discount = discount.toIntOrNull() ?: 0,
                            desc = desc,
                            active = true,
                            sort = maxSort + 1
                        )
                        pkgDraft = pkgDraft + newPkg
                        onSaveCoinPackages(pkgDraft.sortedBy { it.sort })
                        addingPkg = false
                    },
                    enabled = name.isNotBlank() && (coins.toIntOrNull() ?: 0) > 0 && (price.toLongOrNull() ?: 0L) > 0
                ) {
                    Text("افزودن و ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { addingPkg = false }) { Text("انصراف") }
            }
        )
    }

    rejectOrderId?.let { oid ->
        AlertDialog(
            onDismissRequest = { rejectOrderId = null },
            title = { Text("رد پرداخت سفارش $oid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("دلیل رد رسید برای کاربر ارسال می‌شود:")
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("دلیل رد (مثلاً مبلغ واریزی ناقص است)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectCoinOrder(oid, rejectReason)
                        rejectOrderId = null
                    },
                    enabled = rejectReason.isNotBlank()
                ) {
                    Text("رد پرداخت ❌")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectOrderId = null }) { Text("انصراف") }
            }
        )
    }

    msgOrderId?.let { oid ->
        AlertDialog(
            onDismissRequest = { msgOrderId = null },
            title = { Text("ارسال پیام به کاربر سفارش $oid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("پیام از طریق همان ربات برای کاربر ارسال می‌شود:")
                    OutlinedTextField(
                        value = msgText,
                        onValueChange = { msgText = it },
                        label = { Text("متن پیام") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendCoinUserMessage(oid, msgText)
                        msgOrderId = null
                    },
                    enabled = msgText.isNotBlank()
                ) {
                    Text("ارسال پیام 📨")
                }
            },
            dismissButton = {
                TextButton(onClick = { msgOrderId = null }) { Text("انصراف") }
            }
        )
    }
}
