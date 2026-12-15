package com.example.ui.screens.admin.templates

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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.domain.model.TemplatePanelTab
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen

@Composable
fun TemplatesGroup4Panels(
    templateId: String,
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    var pickedBotId by remember(snapshot.selectedBotId, snapshot.bots) {
        mutableStateOf(snapshot.selectedBotId ?: snapshot.bots.firstOrNull()?.id.orEmpty())
    }
    val activeBot = snapshot.bots.firstOrNull { it.id == pickedBotId } ?: snapshot.bots.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BotTargetPickerRow(snapshot.bots, activeBot) { pickedBotId = it.id }

        when (templateId) {
            "store_panel" -> Template13StorePanels(tab, snapshot, activeBot, isBusy, actions)
            "support_ticket" -> Template14SupportPanels(tab, snapshot, activeBot, isBusy, actions)
            else -> Template15CurrencyPanels(tab, snapshot, activeBot, isBusy, actions)
        }
    }
}

@Composable
private fun Template13StorePanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.STORE_PRODUCTS -> {
            var pName by remember { mutableStateOf("") }
            var pPrice by remember { mutableStateOf("") }
            var pDesc by remember { mutableStateOf("") }

            WorkspaceSectionCard("کاتالوگ محصولات زنده در KV (${snapshot.storeProducts.size})", icon = Icons.Rounded.Storefront) {
                OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text("نام محصول") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pPrice, onValueChange = { pPrice = it }, label = { Text("قیمت (تومان)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pDesc, onValueChange = { pDesc = it }, label = { Text("توضیحات محصول") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (bot != null) {
                            actions.onAddStoreProduct(bot, pName, pPrice, pDesc)
                            pName = ""
                            pPrice = ""
                            pDesc = ""
                        }
                    },
                    enabled = bot != null && pName.isNotBlank() && pPrice.isNotBlank() && !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ثبت محصول در KV فروشگاه")
                }

                snapshot.storeProducts.forEach { prod ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${prod.name} — ${prod.price} ت", fontWeight = FontWeight.Bold)
                                if (prod.desc.isNotBlank()) Text(prod.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (bot != null) {
                                IconButton(onClick = { actions.onDeleteStoreProduct(bot, prod.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف محصول", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }

            ModuleRecordsCrudCard(
                title = "دسته‌بندی‌ها و کنترل موجودی انبار (هشدار اتمام)",
                subtitle = "تعریف دسته‌بندی کالاها و حداقل موجودی انبار",
                templateId = "store_panel",
                botId = bot?.id.orEmpty(),
                recordType = "INVENTORY",
                records = snapshot.moduleRecords,
                titleLabel = "نام دسته / کالا",
                subtitleLabel = "تعداد موجودی فعلی و آستانه هشدار (مثلاً موجودی: ۵ | هشدار: ۲)",
                actions = actions
            )
        }
        TemplatePanelTab.STORE_ORDERS -> {
            val allStatuses = listOf(
                "همه", "جدید", "در انتظار پرداخت", "در انتظار بررسی",
                "پرداخت‌شده", "در حال آماده‌سازی", "ارسال‌شده", "تکمیل‌شده", "لغوشده", "مرجوع‌شده"
            )
            var statusFilter by remember { mutableStateOf("همه") }
            val filteredOrders = snapshot.storeOrders.filter {
                statusFilter == "همه" || it.status.contains(statusFilter, true)
            }

            WorkspaceSectionCard("سفارش‌های فروشگاه و تغییر وضعیت ۹ مرحله‌ای (${filteredOrders.size})", icon = Icons.AutoMirrored.Rounded.ReceiptLong) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allStatuses.forEach { st ->
                        FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                    }
                }
                if (filteredOrders.isEmpty()) {
                    Text("سفارشی با این فیلتر یافت نشد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    filteredOrders.forEach { ord ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ord.id} | ${ord.total} ت | وضعیت: ${ord.status}", fontWeight = FontWeight.Bold)
                                if (ord.itemsSummary.isNotBlank()) Text("اقلام: ${ord.itemsSummary}", style = MaterialTheme.typography.bodySmall)
                                Text("مشتری: ${ord.userId} (${ord.platform}) • ${ord.createdAt}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                if (ord.receiptText.isNotBlank()) Text("رسید: ${ord.receiptText}", style = MaterialTheme.typography.bodySmall)
                                if (ord.receiptFileId.isNotBlank() && bot != null) {
                                    OutlinedButton(onClick = { actions.onInspectMediaReceipt(bot, ord.receiptPlatform.ifBlank { ord.platform }, ord.receiptFileId) }) {
                                        Text("مشاهده فایل رسید 🧾")
                                    }
                                }
                                if (bot != null) {
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        allStatuses.drop(1).forEach { nextSt ->
                                            OutlinedButton(
                                                onClick = { actions.onUpdateStoreOrderStatus(bot, ord.id, nextSt) },
                                                enabled = !isBusy
                                            ) {
                                                Text(nextSt, style = MaterialTheme.typography.labelSmall)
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
        TemplatePanelTab.STORE_MARKETING -> {
            ExtraConfigFormCard(
                title = "نام فروشگاه و اطلاعات درگاه/کارت بانکی",
                templateId = "store_panel",
                selectedBot = bot,
                fields = listOf(
                    Triple("SHOP_NAME", "نام فروشگاه", "فروشگاه مارگو"),
                    Triple("PAYMENT_INFO", "شماره کارت / راهنمای پرداخت", "شماره کارت جهت واریز وجه پس از ثبت سفارش ارسال می‌شود.")
                ),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("store_panel", bot?.id, it) }
            )
            ModuleRecordsCrudCard(
                title = "کدهای تخفیف، روش‌های ارسال و باشگاه مشتریان",
                subtitle = "تعریف کد تخفیف، تعرفه ارسال پستی/پیک و امتیاز وفاداری",
                templateId = "store_panel",
                botId = bot?.id.orEmpty(),
                recordType = "DISCOUNT",
                records = snapshot.moduleRecords,
                titleLabel = "کد تخفیف / روش ارسال / سطح وفاداری",
                subtitleLabel = "درصد تخفیف یا هزینه (مثلاً ۲۰٪ تا ۱۰۰ هزار تومان)",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template14SupportPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.TICKETS_INBOX -> {
            var search by remember { mutableStateOf("") }
            var statusFilter by remember { mutableStateOf("ALL") }
            val cannedReplies = snapshot.moduleRecords.filter { it.recordType == "CANNED_REPLY" && it.isEnabled }
            val filtered = snapshot.tickets.filter { t ->
                val qOk = search.isBlank() || t.id.contains(search, true) || t.message.contains(search, true) || t.userId.contains(search, true)
                val sOk = when (statusFilter) {
                    "OPEN" -> !t.status.contains("بسته") && !t.status.contains("پاسخ")
                    "REPLIED" -> t.status.contains("پاسخ")
                    else -> true
                }
                qOk && sOk
            }

            WorkspaceSectionCard("صندوق تیکت‌های پشتیبانی در KV (${filtered.size})", icon = Icons.Rounded.SupportAgent) {
                OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("جستجو کد تیکت، پیام یا کاربر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = statusFilter == "ALL", onClick = { statusFilter = "ALL" }, label = { Text("همه") })
                    FilterChip(selected = statusFilter == "OPEN", onClick = { statusFilter = "OPEN" }, label = { Text("باز") })
                    FilterChip(selected = statusFilter == "REPLIED", onClick = { statusFilter = "REPLIED" }, label = { Text("پاسخ‌داده‌شده") })
                }
                if (filtered.isEmpty()) {
                    Text("تیکتی با این شرایط ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    filtered.forEach { t ->
                        var replyDraft by remember(t.id) { mutableStateOf("") }
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${t.id} • وضعیت: ${t.status} • کاربر: ${t.userId} (${t.platform})", fontWeight = FontWeight.Bold, color = CyanPrimary)
                                Text(t.message, style = MaterialTheme.typography.bodyMedium)
                                if (cannedReplies.isNotEmpty()) {
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        cannedReplies.take(5).forEach { cr ->
                                            FilterChip(selected = false, onClick = { replyDraft = cr.subtitle.ifBlank { cr.title } }, label = { Text("⚡ ${cr.title}") })
                                        }
                                    }
                                }
                                OutlinedTextField(value = replyDraft, onValueChange = { replyDraft = it }, label = { Text("پاسخ مستقیم به کاربر") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                if (bot != null) {
                                    Button(
                                        onClick = {
                                            actions.onReplySupportTicket(bot, t.id, replyDraft)
                                            replyDraft = ""
                                        },
                                        enabled = !isBusy && replyDraft.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("ارسال پاسخ به کاربر")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        TemplatePanelTab.OPERATORS_SLA -> {
            ExtraConfigFormCard(
                title = "عنوان و پیام هدر پشتیبانی",
                templateId = "support_ticket",
                selectedBot = bot,
                fields = listOf(Triple("SUPPORT_HEADER", "پیام خوش‌آمد بخش پشتیبانی", "به بخش پشتیبانی خوش آمدید. پیام یا درخواست خود را ارسال کنید.")),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("support_ticket", bot?.id, it) }
            )
            ModuleRecordsCrudCard(
                title = "پاسخ‌های آماده (Canned Replies)",
                subtitle = "این پاسخ‌ها به‌صورت دکمه سریع داخل هر تیکت نمایش داده می‌شوند",
                templateId = "support_ticket",
                botId = bot?.id.orEmpty(),
                recordType = "CANNED_REPLY",
                records = snapshot.moduleRecords,
                titleLabel = "عنوان کوتاه (مثلاً پیگیری سفارش)",
                subtitleLabel = "متن کامل پاسخ آماده",
                actions = actions
            )
            ModuleRecordsCrudCard(
                title = "اپراتورها، دسته‌بندی و SLA زمان پاسخگویی",
                subtitle = "تعریف تیم پشتیبانی و سقف زمان مجاز پاسخ (دقیقه)",
                templateId = "support_ticket",
                botId = bot?.id.orEmpty(),
                recordType = "SLA",
                records = snapshot.moduleRecords,
                titleLabel = "نام بخش / اپراتور",
                subtitleLabel = "زمان هدف پاسخگویی (مثلاً ۱۵ دقیقه)",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template15CurrencyPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.MARKET_ASSETS -> {
            WorkspaceSectionCard("نرخ‌های لحظه‌ای استخراج‌شده (Coinbase & Fallback)", icon = Icons.Rounded.CurrencyExchange) {
                if (snapshot.liveRates.isEmpty()) {
                    Text("نرخ‌های لحظه‌ای در حال بارگذاری یا ناموجود هستند؛ از دکمه بروزرسانی استفاده کنید.", style = MaterialTheme.typography.bodySmall)
                } else {
                    snapshot.liveRates.forEach { rate ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(rate.asset, fontWeight = FontWeight.Bold)
                                    Text("منبع: ${rate.source}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${String.format("%.2f", rate.priceUsd)} $", fontWeight = FontWeight.Bold, color = AmberSecondary)
                                    Text("${rate.priceToman} تومان", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }
            ModuleRecordsCrudCard(
                title = "ارزها، طلا، سکه و دارایی‌های سفارشی",
                subtitle = "تعریف یا ویرایش نرخ پایه و واحدهای قابل نمایش",
                templateId = "currency_crypto",
                botId = bot?.id.orEmpty(),
                recordType = "CURRENCY_ASSET",
                records = snapshot.moduleRecords,
                titleLabel = "نام دارایی (مثلاً طلای ۱۸ عیار / یورو)",
                subtitleLabel = "نرخ پایه یا فرمول محاسبه",
                actions = actions
            )
        }
        TemplatePanelTab.MARKET_TOOLS -> {
            var amountText by remember { mutableStateOf("100") }
            val usdRate = snapshot.liveRates.firstOrNull { it.asset.contains("USD") }?.priceToman ?: 70000L
            val btcUsd = snapshot.liveRates.firstOrNull { it.asset.contains("BTC") }?.priceUsd ?: 95000.0
            val ethUsd = snapshot.liveRates.firstOrNull { it.asset.contains("ETH") }?.priceUsd ?: 3200.0
            val amt = amountText.toDoubleOrNull() ?: 0.0

            WorkspaceSectionCard("ماشین‌حساب تبدیل لحظه‌ای (/calc)", accent = AmberSecondary, icon = Icons.Rounded.Calculate) {
                OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("مقدار ورودی (دلار / رمزارز)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("• $amt دلار ≈ ${(amt * usdRate).toLong()} تومان", fontWeight = FontWeight.Bold, color = SuccessGreen)
                Text("• $amt BTC ≈ $${String.format("%.2f", amt * btcUsd)} (${(amt * btcUsd * usdRate).toLong()} تومان)", style = MaterialTheme.typography.bodySmall)
                Text("• $amt ETH ≈ $${String.format("%.2f", amt * ethUsd)} (${(amt * ethUsd * usdRate).toLong()} تومان)", style = MaterialTheme.typography.bodySmall)
            }

            ExtraConfigFormCard(
                title = "تنظیم API نرخ سفارشی و نرخ پایه دلار",
                templateId = "currency_crypto",
                selectedBot = bot,
                fields = listOf(
                    Triple("CUSTOM_RATE_API", "آدرس JSON API نرخ اختصاصی", ""),
                    Triple("TOMAN_USD_FALLBACK", "نرخ پایه دلار (تومان)", "70000")
                ),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("currency_crypto", bot?.id, it) }
            )
            OutlinedButton(
                onClick = { actions.onProbeExternalUrl("https://api.coinbase.com/v2/prices/BTC-USD/spot") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("تست اتصال زنده به Coinbase Price API")
            }
        }
        else -> Unit
    }
}
