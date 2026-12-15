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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.domain.model.TemplatePanelTab
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen

@Composable
fun TemplatesGroup1Panels(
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
            "force_join_referral" -> Template01ReferralPanels(tab, snapshot, activeBot, isBusy, actions)
            "world_war" -> Template02WorldWarPanels(tab, snapshot, activeBot, isBusy, actions)
            "custom_worker" -> Template03CodeStudioPanels(tab, snapshot, activeBot, isBusy, actions)
            "media_info" -> Template04MediaPanels(tab, snapshot, activeBot, isBusy, actions)
        }
    }
}

@Composable
private fun Template01ReferralPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.CHANNELS -> {
            ExtraConfigFormCard(
                title = "پیکربندی کانال جوین اجباری در ورکر",
                templateId = "force_join_referral",
                selectedBot = bot,
                fields = listOf(Triple("REQUIRED_CHANNEL", "آیدی کانال اجباری (بدون @ یا با @)", "margo_channel")),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("force_join_referral", bot?.id, it) }
            )
            ModuleRecordsCrudCard(
                title = "بانک کانال‌ها و لینک‌های عضویت اجباری",
                subtitle = "افزودن کانال‌های تلگرام/روبیکا، لینک دعوت و اولویت بررسی",
                templateId = "force_join_referral",
                botId = bot?.id.orEmpty(),
                recordType = "CHANNEL",
                records = snapshot.moduleRecords,
                titleLabel = "نام و آیدی کانال (مثلاً @MargoNews)",
                subtitleLabel = "لینک دعوت یا توضیحات",
                payloadLabel = "پلتفرم / بررسی ادمین",
                actions = actions
            )
            if (bot != null && bot.workerUrl.isNotBlank()) {
                OutlinedButton(onClick = { actions.onProbeExternalUrl(bot.workerUrl) }, modifier = Modifier.fillMaxWidth()) {
                    Text("بررسی سلامت ورکر و عضویت کانال")
                }
            }
        }
        TemplatePanelTab.REFERRALS -> {
            var search by remember { mutableStateOf("") }
            var fraudThreshold by remember { mutableStateOf("25") }
            val threshold = fraudThreshold.toIntOrNull() ?: 25
            val filtered = snapshot.referrals.filter { search.isBlank() || it.referrerId.contains(search, true) }

            WorkspaceSectionCard("دعوت‌ها، زیرمجموعه‌ها و ضدتقلب (${filtered.size})", icon = Icons.Rounded.GroupAdd) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("جستجو معرف") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fraudThreshold, onValueChange = { fraudThreshold = it.filter(Char::isDigit) }, label = { Text("آستانه مشکوک") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                if (filtered.isEmpty()) {
                    Text("هنوز دعوتی در KV (کلیدهای refs_*) ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    filtered.forEach { rec ->
                        val suspicious = rec.referralCount >= threshold || rec.status != "عادی"
                        val targetBot = snapshot.bots.firstOrNull { it.id == rec.botId } ?: bot
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("معرف: ${rec.referrerId}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "دعوت موفق: ${rec.referralCount} • امتیاز: ${rec.bonusPoints} • وضعیت: ${if (suspicious) "مشکوک ⚠️" else rec.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (suspicious) ErrorRed else CyanPrimary
                                    )
                                }
                                if (targetBot != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(onClick = { actions.onAdjustReferralCount(targetBot, rec.referrerId, 1, "تشویق ادمین") }) { Text("+1") }
                                        OutlinedButton(onClick = { actions.onAdjustReferralCount(targetBot, rec.referrerId, -1, "بررسی تقلب") }) { Text("-1") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        TemplatePanelTab.POINTS_LEADERBOARD -> {
            ModuleRecordsCrudCard(
                title = "قوانین امتیازدهی و جوایز دعوت",
                subtitle = "تعریف امتیاز هر دعوت و پاداش رسیدن به سقف",
                templateId = "force_join_referral",
                botId = bot?.id.orEmpty(),
                recordType = "REWARD",
                records = snapshot.moduleRecords,
                titleLabel = "عنوان جایزه (مثلاً ۱۰ دعوت = اکانت ویژه)",
                subtitleLabel = "تعداد امتیاز مورد نیاز",
                actions = actions
            )
            WorkspaceSectionCard("جدول برترین معرف‌ها", accent = AmberSecondary, icon = Icons.Rounded.EmojiEvents) {
                val sorted = snapshot.referrals.sortedByDescending { it.referralCount }.take(15)
                if (sorted.isEmpty()) {
                    Text("رکوردی در جدول دعوت وجود ندارد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    sorted.forEachIndexed { idx, rec ->
                        Text("${idx + 1}. کاربر ${rec.referrerId} — ${rec.referralCount} دعوت (${rec.bonusPoints} امتیاز)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun Template02WorldWarPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.PLAYERS -> {
            var search by remember { mutableStateOf("") }
            val players = snapshot.worldWarPlayers.filter {
                search.isBlank() || it.name.contains(search, true) || it.country.contains(search, true) || it.userId.contains(search, true)
            }
            WorkspaceSectionCard("بازیکنان و فرماندهان آنلاین (${players.size})", icon = Icons.Rounded.Public) {
                OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("جستجو بازیکن / کشور") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (players.isEmpty()) {
                    Text("در حال حاضر بازیکنی در کلید ww_world وجود ندارد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    players.take(25).forEach { p ->
                        val targetBot = snapshot.bots.firstOrNull { it.id == p.botId } ?: bot
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${p.flag} ${p.name} • ${p.country} (${p.userId})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "قدرت: ${p.power} | سکه: ${p.coins} | نفت: ${p.oil} | فولاد: ${p.steel} | برد/باخت: ${p.wins}/${p.losses}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanPrimary
                                )
                                Text("ارتش: ${p.soldiers} سرباز، ${p.tanks} تانک، ${p.jets} جنگنده، ${p.missiles} موشک", style = MaterialTheme.typography.labelSmall)
                                if (targetBot != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { actions.onAdjustWorldWarPlayer(targetBot, p.userId, 500L, 100L, 100L, false) }) {
                                            Text("+۵۰۰ سکه/منابع")
                                        }
                                        OutlinedButton(
                                            onClick = { actions.onAdjustWorldWarPlayer(targetBot, p.userId, 0L, 0L, 0L, true) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                                        ) {
                                            Text("مسدود")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ModuleRecordsCrudCard(
                title = "کشورها، نقشه و ضرایب استراتژیک",
                subtitle = "تعریف کشورها و бонус تولید منابع",
                templateId = "world_war",
                botId = bot?.id.orEmpty(),
                recordType = "COUNTRY",
                records = snapshot.moduleRecords,
                titleLabel = "نام و پرچم کشور (مثلاً 🇮🇷 ایران)",
                subtitleLabel = "منطقه / مزیت اقتصادی",
                actions = actions
            )
        }
        TemplatePanelTab.ECONOMY_EVENTS -> {
            val totalCoins = snapshot.worldWarPlayers.sumOf { it.coins }
            val totalOil = snapshot.worldWarPlayers.sumOf { it.oil }
            val totalSteel = snapshot.worldWarPlayers.sumOf { it.steel }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceStatTile("کل سکه جهان", totalCoins.toString(), AmberSecondary, Modifier.weight(1f))
                WorkspaceStatTile("کل نفت", totalOil.toString(), CyanPrimary, Modifier.weight(1f))
                WorkspaceStatTile("کل فولاد", totalSteel.toString(), SuccessGreen, Modifier.weight(1f))
            }
            ModuleRecordsCrudCard(
                title = "رویدادهای جهانی، تحریم و پاداش فصل",
                subtitle = "ثبت رویدادهای جنگی و تغییرات اقتصادی بازی",
                templateId = "world_war",
                botId = bot?.id.orEmpty(),
                recordType = "GAME_EVENT",
                records = snapshot.moduleRecords,
                titleLabel = "عنوان رویداد (مثلاً هفته طلایی تولید نفت)",
                subtitleLabel = "ضریب و توضیح رویداد",
                actions = actions
            )
        }
        TemplatePanelTab.DIPLOMACY_RANK -> {
            WorkspaceSectionCard("ائتلاف‌های رسمی در KV (${snapshot.worldWarAlliances.size})", icon = Icons.Rounded.Security) {
                if (snapshot.worldWarAlliances.isEmpty()) {
                    Text("هنوز ائتلافی در ww_alliances ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    snapshot.worldWarAlliances.forEach { al ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("🛡️ ${al.name} (رهبر: ${al.leaderId})", fontWeight = FontWeight.Bold)
                                Text("${al.memberCount} عضو • قدرت ${al.totalPower}", color = AmberSecondary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            WorkspaceSectionCard("جدول رتبه‌بندی برترین قدرت‌های نظامی", accent = AmberSecondary, icon = Icons.Rounded.MilitaryTech) {
                snapshot.worldWarPlayers.sortedByDescending { it.power }.take(15).forEachIndexed { idx, p ->
                    Text("${idx + 1}. ${p.flag} ${p.name} (${p.country}) — قدرت ${p.power}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        TemplatePanelTab.GAME_CONTROL -> {
            ExtraConfigFormCard(
                title = "کنترل زنده قوانین، فصل و هوش استراتژیک جنگ جهانی",
                templateId = "world_war",
                selectedBot = bot,
                fields = listOf(
                    Triple("WORLD_NAME", "نام فصل / نقشه جهانی", "نبرد مارگو - فصل ۱"),
                    Triple("START_COINS", "سکه اولیه بازیکن جدید", "1200"),
                    Triple("ATTACK_COOLDOWN_SEC", "کول‌داون حمله (ثانیه)", "60"),
                    Triple("WORLD_LORE_PROMPT", "پرامپت سناریو و رویدادهای جنگی", "راوی استراتژیک و بی‌طرف نبردهای جهانی")
                ),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("world_war", bot?.id, it) }
            )
            if (bot != null) {
                WorkspaceSectionCard("کنترل وضعیت سرور بازی", accent = CloudflareOrange, icon = Icons.Rounded.Warning) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { actions.onToggleBotActive(bot, !bot.isActive) }, modifier = Modifier.weight(1f)) {
                            Text(if (bot.isActive) "توقف موقت بازی" else "ادامه سرور بازی")
                        }
                        OutlinedButton(
                            onClick = { actions.onClearBotKvKey("world_war", bot, "ww_alliances") },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ریست ائتلاف‌ها")
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun Template03CodeStudioPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.PROJECTS_CODE -> {
            var scriptCode by remember(bot?.id, bot?.workerScript) { mutableStateOf(bot?.workerScript.orEmpty()) }
            WorkspaceSectionCard("پروژه‌های استقراریافته JS (${snapshot.bots.size})", icon = Icons.Rounded.Code) {
                if (bot == null) {
                    Text("رباتی از قالب اسکریپت سفارشی یافت نشد.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("ورکر فعال: ${bot.workerName} • ${bot.workerUrl}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = scriptCode,
                            onValueChange = { scriptCode = it },
                            label = { Text("Worker JavaScript (ESM / fetch handler)") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            minLines = 10,
                            maxLines = 18,
                            modifier = Modifier.fillMaxWidth().testTag("custom_worker_editor")
                        )
                    }
                    Button(
                        onClick = { actions.onRedeployWorkerCode(bot, scriptCode) },
                        enabled = !isBusy && scriptCode.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("custom_worker_redeploy_btn")
                    ) {
                        Text("دیپلوی مستقیم کد جدید روی Cloudflare Worker")
                    }
                }
            }
        }
        TemplatePanelTab.ENGINE_SANDBOX -> {
            ExtraConfigFormCard(
                title = "متغیر محیطی و پیام خوش‌آمد ورکر سفارشی",
                templateId = "custom_worker",
                selectedBot = bot,
                fields = listOf(Triple("CUSTOM_GREETING", "پیام پیش‌فرض ورکر", "سلام! کد اختصاصی شما با موفقیت اجرا شد.")),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("custom_worker", bot?.id, it) }
            )
            ModuleRecordsCrudCard(
                title = "محدودیت منابع و سیاست ایزوله‌سازی (Sandbox)",
                subtitle = "تعیین سقف حافظه، Timeout اجرا و قوانین دسترسی شبکه",
                templateId = "custom_worker",
                botId = bot?.id.orEmpty(),
                recordType = "SANDBOX_POLICY",
                records = snapshot.moduleRecords,
                titleLabel = "نام سیاست (مثلاً سقف Timeout)",
                subtitleLabel = "مقدار مجاز (مثلاً 50ms CPU / 128MB)",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template04MediaPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.MEDIA_QUEUE -> {
            WorkspaceSectionCard("درخواست‌های استخراج‌شده از KV (${snapshot.mediaRequests.size})", icon = Icons.Rounded.Download) {
                if (snapshot.mediaRequests.isEmpty()) {
                    Text("هنوز درخواستی در کلیدهای media_res_* ذخیره نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    snapshot.mediaRequests.forEach { item ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.title.ifBlank { "درخواست رسانه" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text("کاربر: ${item.userId} • لینک: ${item.url}", style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                                Text(
                                    "ویدیو: ${if (item.videoUrl.isNotBlank()) "آماده" else "ندارد"} | صوت: ${if (item.audioUrl.isNotBlank()) "آماده" else "ندارد"}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
        TemplatePanelTab.EXTRACTOR_FORMATS -> {
            ExtraConfigFormCard(
                title = "تنظیمات سرویس استخراج یوتیوب و API واسط",
                templateId = "media_info",
                selectedBot = bot,
                fields = listOf(Triple("CUSTOM_MEDIA_API", "آدرس API استخراج رسانه (اختیاری)", "")),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("media_info", bot?.id, it) }
            )
            if (bot != null && bot.workerUrl.isNotBlank()) {
                OutlinedButton(onClick = { actions.onProbeExternalUrl(bot.workerUrl) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("تست سلامت سرویس استخراج رسانه")
                }
            }
            ModuleRecordsCrudCard(
                title = "فرمت‌ها و سقف حجم مجاز دانلود",
                subtitle = "تعریف کیفیت‌های مجاز (MP4 720p, MP3, WebM) و محدودیت حجم",
                templateId = "media_info",
                botId = bot?.id.orEmpty(),
                recordType = "MEDIA_FORMAT",
                records = snapshot.moduleRecords,
                titleLabel = "نام فرمت (مثلاً MP4 720p)",
                subtitleLabel = "سقف حجم (مثلاً 50MB)",
                actions = actions
            )
        }
        else -> Unit
    }
}
