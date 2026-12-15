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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.domain.model.BotPlatform
import com.example.domain.model.TemplatePanelTab
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.ui.components.LtrCopyableBox
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen

@Composable
fun TemplatesGroup2Panels(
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
            "channel_broadcaster" -> Template05AutoReplyPanels(tab, snapshot, activeBot, isBusy, actions)
            "entertainment_quiz" -> Template06QuizPanels(tab, snapshot, activeBot, actions)
            "file_uploader" -> Template07UploaderPanels(tab, snapshot, activeBot, isBusy, actions)
            "temp_mail" -> Template08TempMailPanels(tab, snapshot, activeBot, actions)
        }
    }
}

@Composable
private fun Template05AutoReplyPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.KEYWORDS_RULES -> {
            var keyword by remember { mutableStateOf("") }
            var replyText by remember { mutableStateOf("") }
            WorkspaceSectionCard("قوانین زنده پاسخگوی خودکار در KV (${snapshot.autoRules.size})", icon = Icons.Rounded.Reply) {
                OutlinedTextField(value = keyword, onValueChange = { keyword = it }, label = { Text("کلمه کلیدی (مثلاً قیمت)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("پاسخ ربات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (bot != null) {
                            actions.onSaveAutoReplyRule(bot, keyword, replyText, false)
                            keyword = ""
                            replyText = ""
                        }
                    },
                    enabled = bot != null && keyword.isNotBlank() && replyText.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ثبت قانون در auto_rules ربات")
                }
                snapshot.autoRules.forEach { (k, v) ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("کلیدواژه: $k", fontWeight = FontWeight.Bold, color = CyanPrimary)
                                Text(v, style = MaterialTheme.typography.bodySmall)
                            }
                            if (bot != null) {
                                IconButton(onClick = { actions.onSaveAutoReplyRule(bot, k, "", true) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف قانون", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
            ModuleRecordsCrudCard(
                title = "قوانین شرطی، رسانه‌ای و دکمه‌دار پیشرفته",
                subtitle = "شامل تطبیق دقیق/جزئی و پاسخ رسانه‌ای",
                templateId = "channel_broadcaster",
                botId = bot?.id.orEmpty(),
                recordType = "CONDITIONAL_RULE",
                records = snapshot.moduleRecords,
                titleLabel = "شرط / الگو",
                subtitleLabel = "نوع تطبیق (دقیق / شامل / رگولار) و رسانه",
                actions = actions
            )
        }
        TemplatePanelTab.CHANNEL_SCHEDULE -> {
            ExtraConfigFormCard(
                title = "تنظیم کانال مقصد انتشار",
                templateId = "channel_broadcaster",
                selectedBot = bot,
                fields = listOf(Triple("TARGET_CHANNEL_ID", "شناسه کانال مقصد", "@my_channel")),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("channel_broadcaster", bot?.id, it) }
            )
            ModuleRecordsCrudCard(
                title = "صف پیام‌های زمان‌بندی‌شده کانال (${snapshot.broadcastUsers.size} کاربر در KV)",
                subtitle = "برنامه‌ریزی ارسال خودکار پست و اطلاعیه",
                templateId = "channel_broadcaster",
                botId = bot?.id.orEmpty(),
                recordType = "SCHEDULED_JOB",
                records = snapshot.moduleRecords,
                titleLabel = "عنوان پست زمان‌بندی‌شده",
                subtitleLabel = "زمان ارسال (مثلاً هر روز ساعت ۱۰:۰۰)",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template06QuizPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.HAFEZ_BANK -> {
            ModuleRecordsCrudCard(
                title = "بانک سوالات ۴ گزینه‌ای مسابقه",
                subtitle = "افزودن سوال، ۴ گزینه و گزینه صحیح برای مسابقات ربات",
                templateId = "entertainment_quiz",
                botId = bot?.id.orEmpty(),
                recordType = "QUIZ_Q",
                records = snapshot.moduleRecords,
                titleLabel = "متن سوال",
                subtitleLabel = "گزینه‌ها و جواب صحیح (مثلاً الف|ب|ج|د -> ج)",
                actions = actions
            )
            ModuleRecordsCrudCard(
                title = "مجموعه فال حافظ و تعبیر اختصاصی",
                subtitle = "مدیریت غزل‌ها، تعابیر و فعال/غیرفعال‌سازی",
                templateId = "entertainment_quiz",
                botId = bot?.id.orEmpty(),
                recordType = "HAFEZ_FAL",
                records = snapshot.moduleRecords,
                titleLabel = "شماره و مطلع غزل",
                subtitleLabel = "تعبیر فال",
                actions = actions
            )
        }
        TemplatePanelTab.CONTESTS_AWARDS -> {
            WorkspaceSectionCard("جدول امتیازات زنده quiz_board (${snapshot.quizScores.size})", accent = AmberSecondary, icon = Icons.Rounded.EmojiEvents) {
                if (snapshot.quizScores.isEmpty()) {
                    Text("هنوز امتیازی در کلید quiz_board ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    snapshot.quizScores.forEachIndexed { idx, entry ->
                        val targetBot = snapshot.bots.firstOrNull { it.id == entry.botId } ?: bot
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}. کاربر ${entry.userId} — ${entry.score} امتیاز", fontWeight = FontWeight.Bold)
                                if (targetBot != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(onClick = { actions.onAdjustQuizScore(targetBot, entry.userId, 10, "جایزه ادمین") }) { Text("+10") }
                                        OutlinedButton(onClick = { actions.onAdjustQuizScore(targetBot, entry.userId, -10, "اصلاح امتیاز") }) { Text("-10") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ModuleRecordsCrudCard(
                title = "مسابقات روزانه، فصلی و جوایز",
                subtitle = "زمان‌بندی مسابقه و جوایز نفرات برتر",
                templateId = "entertainment_quiz",
                botId = bot?.id.orEmpty(),
                recordType = "CONTEST",
                records = snapshot.moduleRecords,
                titleLabel = "عنوان مسابقه یا فصل",
                subtitleLabel = "جایزه و زمان برگزاری",
                actions = actions
            )
        }
        else -> Unit
    }
}

@Composable
private fun Template07UploaderPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.FILES_LINKS -> {
            var search by remember { mutableStateOf("") }
            val files = snapshot.uploadedFiles.filter {
                search.isBlank() || it.name.contains(search, true) || it.code.contains(search, true) || it.fileType.contains(search, true)
            }
            WorkspaceSectionCard("فایل‌ها و لینک‌های مستقیم (${files.size})", icon = Icons.Rounded.CloudUpload) {
                OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("جستجو نام یا کد فایل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (files.isEmpty()) {
                    Text("فایلی در KV آپلودر ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val base = bot?.workerUrl?.trimEnd('/').orEmpty()
                    files.forEach { f ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${f.name.ifBlank { f.fileType }} • کد: ${f.code}", fontWeight = FontWeight.Bold)
                                        Text("${f.platform} • دانلودها: ${f.downloads}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                    }
                                    if (bot != null) {
                                        IconButton(onClick = { actions.onDeleteUploadedFile(bot, f.code) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "حذف فایل", tint = ErrorRed)
                                        }
                                    }
                                }
                                if (base.isNotBlank()) {
                                    LtrCopyableBox(label = "لینک دانلود مستقیم", value = "$base/download/${f.code}")
                                }
                            }
                        }
                    }
                }
            }
        }
        TemplatePanelTab.STORAGE_CLEANUP -> {
            val totalDownloads = snapshot.uploadedFiles.sumOf { it.downloads }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceStatTile("تعداد فایل‌ها", snapshot.uploadedFiles.size.toString(), CyanPrimary, Modifier.weight(1f))
                WorkspaceStatTile("کل دانلودها", totalDownloads.toString(), SuccessGreen, Modifier.weight(1f))
            }
            ExtraConfigFormCard(
                title = "تنظیمات دسترسی آپلود و لینک‌سازی",
                templateId = "file_uploader",
                selectedBot = bot,
                fields = listOf(
                    Triple("BOT_USERNAME_FOR_LINK", "نام کاربری ربات برای لینک", "margo_uploader_bot"),
                    Triple("PUBLIC_UPLOAD", "آپلود عمومی (true/false)", "true")
                ),
                isBusy = isBusy,
                onApply = { actions.onApplyExtraConfig("file_uploader", bot?.id, it) }
            )
            if (bot != null) {
                OutlinedButton(
                    onClick = { actions.onClearBotKvKey("file_uploader", bot, "uploaded_files_list") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک‌سازی فهرست فایل‌های منقضی‌شده در KV")
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun Template08TempMailPanels(
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    bot: DeployedBotEntity?,
    actions: TemplateWorkspaceActions
) {
    when (tab) {
        TemplatePanelTab.MAIL_SERVICES -> {
            WorkspaceSectionCard("پایش زنده سرویس‌های ایمیل موقت", icon = Icons.Rounded.Email) {
                listOf(
                    "GuerrillaMail API" to "https://api.guerrillamail.com/ajax.php?f=get_email_address",
                    "Mail.tm API" to "https://api.mail.tm/domains",
                    "Maildrop GraphQL" to "https://api.maildrop.cc/graphql"
                ).forEach { (name, url) ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = { actions.onProbeExternalUrl(url) }) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("بررسی سلامت")
                            }
                        }
                    }
                }
            }
            ModuleRecordsCrudCard(
                title = "دامنه‌های مجاز ایمیل موقت",
                subtitle = "فعال یا مسدود کردن دامنه‌های پشتیبانی‌شده",
                templateId = "temp_mail",
                botId = bot?.id.orEmpty(),
                recordType = "MAIL_DOMAIN",
                records = snapshot.moduleRecords,
                titleLabel = "نام دامنه (مثلاً mail.tm یا guerrillamail.com)",
                subtitleLabel = "اولویت سرویس / وضعیت",
                actions = actions
            )
        }
        TemplatePanelTab.MAILBOXES_ABUSE -> {
            WorkspaceSectionCard("حفاظت از حریم خصوصی و شمارش صندوق‌های فعال", accent = SuccessGreen, icon = Icons.Rounded.Lock) {
                WorkspaceStatTile("صندوق‌های ایمیل فعال در KV (متادیتا)", snapshot.tempMailActiveBoxes.toString(), CyanPrimary, Modifier.fillMaxWidth())
                Text(
                    "سیاست امنیتی حریم خصوصی: محتوای ایمیل‌های دریافتی کاربران به هیچ‌وجه در پنل ادمین خوانده یا نمایش داده نمی‌شود و تنها شمارنده و زمان انقضا (۲۴ ساعت) پایش می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen
                )
            }
            ModuleRecordsCrudCard(
                title = "تنظیمات ضدسوءاستفاده و محدودیت نرخ",
                subtitle = "سقف ساخت ایمیل در روز و زمان انقضای صندوق",
                templateId = "temp_mail",
                botId = bot?.id.orEmpty(),
                recordType = "ABUSE_RULE",
                records = snapshot.moduleRecords,
                titleLabel = "نام محدودیت (مثلاً سقف ایمیل روزانه کاربر)",
                subtitleLabel = "مقدار (مثلاً ۵ ایمیل / ۲۴ ساعت)",
                actions = actions
            )
        }
        else -> Unit
    }
}
