package com.example.ui.screens.admin.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun TemplatesGroup3Panels(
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
            "music_finder" -> Template09MusicPanels(tab, snapshot, activeBot, actions)
            "ai_assistant" -> Template10AiPanels(tab, snapshot, activeBot, isBusy, actions)
            "anon_chat" -> Template11AnonChatPanels(tab, snapshot, activeBot, isBusy, actions)
            "group_guard" -> Template12GroupGuardPanels(tab, snapshot, activeBot, isBusy, actions)
        }
    }
}

@Composable
private fun Template09MusicPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.MUSIC_SERVICES -> {
            WorkspaceSectionCard("وضعیت سرویس‌های جستجوی آهنگ", icon = Icons.Rounded.MusicNote) {
                listOf(
                    "Deezer Search API" to "https://api.deezer.com/search?q=mohsen",
                    "Apple iTunes Search API" to "https://itunes.apple.com/search?term=iran&limit=1"
                ).forEach { (name, url) ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(name, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = { actions.onProbeExternalUrl(url) }) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("تست آنلاین")
                            }
                        }
                    }
                }
            }
            WorkspaceSectionCard("جستجوها و نتایج کش‌شده در KV (${snapshot.musicResults.size})", accent = AmberSecondary) {
                if (snapshot.musicResults.isEmpty()) {
                    Text("نتیجه جستجویی در کلیدهای music_res_* یافت نشد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    snapshot.musicResults.forEach { m ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${m.title} — ${m.artist}", fontWeight = FontWeight.Bold)
                                Text("آلبوم: ${m.album} • منبع: ${m.source} • کاربر: ${m.userId}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                            }
                        }
                    }
                }
            }
        }
        TemplatePanelTab.MUSIC_CATALOG -> {
            ModuleRecordsCrudCard(
                title = "دسته‌بندی‌ها، تگ‌ها و آهنگ‌های پیشنهادی",
                subtitle = "افزودن آهنگ‌های ویژه برای نمایش سریع در ربات",
                templateId = "music_finder",
                botId = bot?.id.orEmpty(),
                recordType = "MUSIC_TRACK",
                records = snapshot.moduleRecords,
                titleLabel = "نام آهنگ و خواننده",
                subtitleLabel = "سبک / ژانر (مثلاً پاپ، سنتی، بی‌کلام)",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template10AiPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.AI_MODELS_KEYS -> {
            ExtraConfigFormCard(
                title = "تنظیمات مدل هوش مصنوعی، پرامپت سیستم و سهمیه رایگان",
                templateId = "ai_assistant",
                selectedBot = bot,
                fields = listOf(
                    Triple("AI_PROVIDER", "ارائه‌دهنده (gemini / openai / cloudflare)", "gemini"),
                    Triple("AI_MODEL", "نام مدل فعال", "gemini-2.5-flash"),
                    Triple("FREE_QUOTA", "تعداد پیام رایگان کاربر جدید", "10"),
                    Triple("PAYMENT_CARD_INFO", "شماره کارت و راهنمای پرداخت VIP", "شماره کارت جهت خرید اشتراک VIP را از ادمین دریافت کنید."),
                    Triple("SYSTEM_PROMPT", "پرامپت سیستم و رفتار ربات", "شما یک دستیار هوشمند فارسی‌زبان، دقیق و حرفه‌ای هستید.")
                ),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("ai_assistant", bot?.id, it) }
            )
        }
        TemplatePanelTab.AI_PLANS_VIP -> {
            var pName by remember { mutableStateOf("") }
            var pPrice by remember { mutableStateOf("") }
            var pCredits by remember { mutableStateOf("100") }
            var pDays by remember { mutableStateOf("30") }
            var pUnlimited by remember { mutableStateOf(false) }

            WorkspaceSectionCard("پلن‌های اشتراک VIP در KV (${snapshot.aiPlans.size})", icon = Icons.Rounded.AutoAwesome) {
                OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text("نام پلن (مثلاً اشتراک نقره‌ای)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pPrice, onValueChange = { pPrice = it }, label = { Text("قیمت (تومان)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pDays, onValueChange = { pDays = it.filter(Char::isDigit) }, label = { Text("مدت (روز)") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("نامحدود VIP")
                    Switch(checked = pUnlimited, onCheckedChange = { pUnlimited = it })
                }
                if (!pUnlimited) {
                    OutlinedTextField(value = pCredits, onValueChange = { pCredits = it.filter(Char::isDigit) }, label = { Text("تعداد اعتبار پیام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Button(
                    onClick = {
                        if (bot != null) {
                            actions.onSaveAiPlan(bot, pName, pPrice, pCredits.toIntOrNull() ?: 50, pDays.toIntOrNull() ?: 30, pUnlimited)
                            pName = ""
                            pPrice = ""
                        }
                    },
                    enabled = bot != null && pName.isNotBlank() && pPrice.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ثبت پلن در KV ربات")
                }
                snapshot.aiPlans.forEach { pl ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${pl.name} — ${pl.price} ت", fontWeight = FontWeight.Bold)
                                Text(if (pl.unlimited) "نامحدود (${pl.days} روز)" else "${pl.credits} اعتبار (${pl.days} روز)", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                            }
                            if (bot != null) {
                                IconButton(onClick = { actions.onDeleteAiPlan(bot, pl.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }

            var targetUserId by remember { mutableStateOf("") }
            var grantCredits by remember { mutableStateOf("50") }
            var grantDays by remember { mutableStateOf("30") }
            var grantUnlimited by remember { mutableStateOf(false) }

            WorkspaceSectionCard("کیف پول کاربران و اعطای دستی اعتبار (${snapshot.aiUsers.size})", accent = AmberSecondary) {
                OutlinedTextField(value = targetUserId, onValueChange = { targetUserId = it }, label = { Text("User ID کاربر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = grantCredits, onValueChange = { grantCredits = it.filter(Char::isDigit) }, label = { Text("اعتبار") }, singleLine = true, enabled = !grantUnlimited, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = grantDays, onValueChange = { grantDays = it.filter(Char::isDigit) }, label = { Text("روز VIP") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("VIP نامحدود")
                    Switch(checked = grantUnlimited, onCheckedChange = { grantUnlimited = it })
                }
                Button(
                    onClick = {
                        if (bot != null && targetUserId.isNotBlank()) {
                            actions.onGrantAiCredits(bot, targetUserId, grantCredits.toIntOrNull() ?: 50, grantDays.toIntOrNull() ?: 30, grantUnlimited)
                        }
                    },
                    enabled = bot != null && targetUserId.isNotBlank() && !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("اعمال اعتبار در KV کاربر")
                }
                snapshot.aiUsers.take(15).forEach { u ->
                    Text("• کاربر ${u.userId} (${u.platform}) — ${if (u.isVip || u.unlimited) "VIP" else "${u.credits} اعتبار"} • مصرف: ${u.usedCount}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        TemplatePanelTab.AI_PAYMENTS -> {
            WorkspaceSectionCard("بررسی پرداخت‌ها و رسیدهای اشتراک (${snapshot.aiOrders.size})", icon = Icons.AutoMirrored.Rounded.ReceiptLong) {
                if (snapshot.aiOrders.isEmpty()) {
                    Text("سفارشی در ai_orders ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    snapshot.aiOrders.forEach { ord ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ord.id} | ${ord.planName} (${ord.price} ت)", fontWeight = FontWeight.Bold)
                                Text("وضعیت: ${ord.status} • کاربر: ${ord.userId} (${ord.platform})", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                if (ord.receiptText.isNotBlank()) Text("رسید: ${ord.receiptText}", style = MaterialTheme.typography.bodySmall)
                                if (ord.receiptFileId.isNotBlank() && bot != null) {
                                    OutlinedButton(onClick = { actions.onInspectMediaReceipt(bot, ord.receiptPlatform.ifBlank { ord.platform }, ord.receiptFileId) }) {
                                        Text("مشاهده فایل رسید 🧾")
                                    }
                                }
                                if (bot != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { actions.onApproveOrRejectAiOrder(bot, ord.id, true) }, colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("تایید")
                                        }
                                        OutlinedButton(onClick = { actions.onApproveOrRejectAiOrder(bot, ord.id, false) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("رد", color = ErrorRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun Template11AnonChatPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.ANON_QUEUE_MATCH -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceStatTile("در صف انتظار", snapshot.anonQueueSize.toString(), AmberSecondary, Modifier.weight(1f))
                WorkspaceStatTile("مکالمه فعال", snapshot.anonActivePairs.toString(), SuccessGreen, Modifier.weight(1f))
                WorkspaceStatTile("پروفایل‌ها", snapshot.anonProfilesCount.toString(), CyanPrimary, Modifier.weight(1f))
            }
            ExtraConfigFormCard(
                title = "تنظیمات خوش‌آمد و قوانین تطبیق ناشناس",
                templateId = "anon_chat",
                selectedBot = bot,
                fields = listOf(Triple("WELCOME_TEXT", "پیام شروع چت ناشناس", "سلام! به چت ناشناس حرفه‌ای خوش آمدی. پروفایلت رو بساز و وصل شو!")),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("anon_chat", bot?.id, it) }
            )
            if (bot != null) {
                OutlinedButton(
                    onClick = { actions.onClearBotKvKey("anon_chat", bot, "anon_queue") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک‌سازی صف انتظار گیرکرده (anon_queue)")
                }
            }
        }
        TemplatePanelTab.ANON_MODERATION -> {
            WorkspaceSectionCard("حفاظت از حریم خصوصی مکالمات ناشناس", accent = SuccessGreen, icon = Icons.Rounded.Lock) {
                Text(
                    "سیاست محرمانگی فعال است: محتوای چت‌های خصوصی کاربران رمزنگاری و در پنل نمایش داده نمی‌شود؛ تنها شمارنده اتصال‌ها، گزارش تخلف و مسدودسازی کاربر گزارش‌شده در دسترس است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen
                )
            }
            ModuleRecordsCrudCard(
                title = "گزارش تخلفات، اسپم و کاربران مسدودشده چت ناشناس",
                subtitle = "ثبت پرونده گزارش تخلف و تصمیم مسدودسازی",
                templateId = "anon_chat",
                botId = bot?.id.orEmpty(),
                recordType = "ABUSE_REPORT",
                records = snapshot.moduleRecords,
                titleLabel = "شناسه کاربر متخلف",
                subtitleLabel = "علت گزارش (تبلیغات / توهین / اسپم)",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template12GroupGuardPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.GROUPS_RULES -> {
            WorkspaceSectionCard("گروه‌های تحت حفاظت در KV (${snapshot.groupGuardStates.size})", icon = Icons.Rounded.Security) {
                if (snapshot.groupGuardStates.isEmpty()) {
                    Text("هنوز گروهی با کلید settings_* در KV ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    snapshot.groupGuardStates.forEach { g ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("گروه ${g.chatId} • ${g.botName}", fontWeight = FontWeight.Bold)
                                Text(
                                    "قفل لینک: ${if (g.lockLink) "فعال" else "خاموش"} • ضدرگبار: ${if (g.lockFlood) "فعال" else "خاموش"} • پیام حذفی: ${g.deletedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary
                                )
                            }
                        }
                    }
                }
            }
            ExtraConfigFormCard(
                title = "کلمات ممنوعه و خوش‌آمد عضو جدید",
                templateId = "group_guard",
                selectedBot = bot,
                fields = listOf(
                    Triple("BAD_WORDS", "کلمات ممنوعه (جدا با کاما)", "تبلیغ,قمار"),
                    Triple("WELCOME_GROUP", "متن خوش‌آمدگویی در گروه", "خوش آمدی! لطفاً قوانین گروه را رعایت کن و لینک نفرست.")
                ),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("group_guard", bot?.id, it) }
            )
            ModuleRecordsCrudCard(
                title = "قوانین اختصاصی ضدلینک، استثناها و فهرست سفید",
                subtitle = "دامنه‌های مجاز و گروه‌های مستثنی",
                templateId = "group_guard",
                botId = bot?.id.orEmpty(),
                recordType = "GUARD_RULE",
                records = snapshot.moduleRecords,
                titleLabel = "دامنه یا شناسه مجاز (Whitelist)",
                subtitleLabel = "نوع قانون (لینک مجاز / فوروارد / ربات)",
                actions = actions
            )
        }
        TemplatePanelTab.WARNINGS_FLOOD -> {
            WorkspaceStatTile("کل اخطارهای فعال در KV (warn_*)", snapshot.groupWarningsCount.toString(), CloudflareOrange, Modifier.fillMaxWidth())
            ModuleRecordsCrudCard(
                title = "آستانه اخطار سه‌مرحله‌ای، ضدFlood و مدیران گروه",
                subtitle = "تنظیم سقف اخطار تا اخراج، آستانه پیام در ۵ ثانیه و مدیران گروه",
                templateId = "group_guard",
                botId = bot?.id.orEmpty(),
                recordType = "FLOOD_POLICY",
                records = snapshot.moduleRecords,
                titleLabel = "نام سیاست (مثلاً سقف اخطار خودکار)",
                subtitleLabel = "مقدار (مثلاً ۳ اخطار = بن / ۵ پیام در ۴ ثانیه)",
                actions = actions
            )
        }
        else -> Unit
    }
}
