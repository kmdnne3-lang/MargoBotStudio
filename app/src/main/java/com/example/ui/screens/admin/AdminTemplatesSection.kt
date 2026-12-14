package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotCategory
import com.example.domain.model.TemplateDedicatedInsights
import com.example.ui.components.templateIconFor
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.CloudflareOrange

@Composable
fun AdminTemplatesSection(
    templateConfigs: List<TemplateConfigEntity>,
    bots: List<DeployedBotEntity>,
    selectedTemplateId: String?,
    insights: TemplateDedicatedInsights?,
    isLoadingInsights: Boolean,
    searchQuery: String,
    onOpenWorkspace: (String?) -> Unit,
    onSaveTemplateConfig: (TemplateConfigEntity) -> Unit,
    onManageBotClick: (String) -> Unit
) {
    if (selectedTemplateId != null) {
        val tpl = BotTemplateCatalog.findById(selectedTemplateId)
        val cfg = templateConfigs.firstOrNull { it.templateId == selectedTemplateId }
            ?: TemplateConfigEntity(
                templateId = tpl.id,
                customTitle = tpl.titleFa,
                customDescription = tpl.descriptionFa,
                categoryName = tpl.category.name,
                iconKey = tpl.id
            )
        TemplateDedicatedWorkspace(
            templateId = selectedTemplateId,
            config = cfg,
            bots = bots.filter { it.templateId == selectedTemplateId },
            insights = insights,
            isLoading = isLoadingInsights,
            onBack = { onOpenWorkspace(null) },
            onSaveConfig = onSaveTemplateConfig,
            onManageBotClick = onManageBotClick
        )
        return
    }

    var filterMode by remember { mutableStateOf("ALL") } // ALL, ACTIVE, ARCHIVED
    var editingConfig by remember { mutableStateOf<TemplateConfigEntity?>(null) }

    val mergedList = BotTemplateCatalog.allTemplates.map { tpl ->
        val cfg = templateConfigs.firstOrNull { it.templateId == tpl.id } ?: TemplateConfigEntity(
            templateId = tpl.id,
            customTitle = tpl.titleFa,
            customDescription = tpl.descriptionFa,
            categoryName = tpl.category.name,
            iconKey = tpl.id
        )
        tpl to cfg
    }.filter { (tpl, cfg) ->
        val qOk = searchQuery.isBlank() ||
            cfg.customTitle.contains(searchQuery, ignoreCase = true) ||
            tpl.id.contains(searchQuery, ignoreCase = true)
        val fOk = when (filterMode) {
            "ACTIVE" -> cfg.isEnabled && !cfg.isArchived
            "ARCHIVED" -> cfg.isArchived || !cfg.isEnabled
            else -> true
        }
        qOk && fOk
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مدیریت ۱۵ قالب ربات‌ساز", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "هر قالب دارای تنظیمات، نسخه، محدودیت استفاده و پنل اختصاصی مستقل است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("همه (${BotTemplateCatalog.allTemplates.size})") })
            FilterChip(selected = filterMode == "ACTIVE", onClick = { filterMode = "ACTIVE" }, label = { Text("فعال") })
            FilterChip(selected = filterMode == "ARCHIVED", onClick = { filterMode = "ARCHIVED" }, label = { Text("غیرفعال / آرشیو") })
        }

        mergedList.forEach { (tpl, cfg) ->
            val tplBots = bots.filter { it.templateId == tpl.id }
            val activeCount = tplBots.count { it.isActive }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (cfg.isEnabled && !cfg.isArchived) MaterialTheme.colorScheme.outline else CloudflareOrange.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                            Icon(
                                imageVector = templateIconFor(cfg.iconKey.ifBlank { tpl.id }),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(8.dp).size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cfg.customTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${tpl.id} • نسخه ${cfg.version} • ${runCatching { BotCategory.valueOf(cfg.categoryName).labelFa }.getOrDefault(tpl.category.labelFa)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary
                            )
                        }
                        Switch(
                            checked = cfg.isEnabled && !cfg.isArchived,
                            onCheckedChange = { enabled ->
                                onSaveTemplateConfig(cfg.copy(isEnabled = enabled, isArchived = if (enabled) false else cfg.isArchived))
                            }
                        )
                    }

                    Text(
                        cfg.customDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadge("ربات‌ها: ${tplBots.size}")
                        StatBadge("فعال: $activeCount")
                        StatBadge(if (cfg.usageLimit == 0) "سقف: نامحدود" else "سقف: ${cfg.usageLimit}")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onOpenWorkspace(tpl.id) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("tpl_workspace_${tpl.id}")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("پنل اختصاصی", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { editingConfig = cfg },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ویرایش", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSaveTemplateConfig(cfg.copy(isArchived = !cfg.isArchived, isEnabled = cfg.isArchived)) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                if (cfg.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = if (cfg.isArchived) "بازیابی" else "آرشیو",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    editingConfig?.let { target ->
        TemplateEditDialog(
            initial = target,
            onDismiss = { editingConfig = null },
            onSave = { updated ->
                onSaveTemplateConfig(updated)
                editingConfig = null
            }
        )
    }
}

@Composable
private fun TemplateDedicatedWorkspace(
    templateId: String,
    config: TemplateConfigEntity,
    bots: List<DeployedBotEntity>,
    insights: TemplateDedicatedInsights?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onSaveConfig: (TemplateConfigEntity) -> Unit,
    onManageBotClick: (String) -> Unit
) {
    val specificFocus = remember(templateId) { dedicatedCapabilitiesForTemplate(templateId) }
    var quickNote by remember(config.templateId) { mutableStateOf(config.customDefaultsJson) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                Spacer(Modifier.size(4.dp))
                Text("بازگشت به لیست")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("مدیریت اختصاصی: ${config.customTitle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("شناسه مستقل: $templateId | نسخه ${config.version}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
            }
        }

        if (isLoading) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(modifier = Modifier.padding(16.dp))
            }
        } else if (insights != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBadge("کل ربات‌ها: ${insights.botsCount}")
                StatBadge("فعال: ${insights.activeBotsCount}")
                StatBadge("کاربران: ${insights.usersCount}")
                StatBadge("خطاها: ${insights.relatedErrorsCount}")
            }

            if (insights.customHighlights.isNotEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("داده‌های زنده استخراج‌شده از KV ربات‌های این قالب:", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                        insights.customHighlights.forEach { (bName, summary) ->
                            Text("• $bName: $summary", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Dedicated template module capabilities card
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("بخش‌های عملیاتی اختصاصی این قالب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                specificFocus.forEach { bullet ->
                    Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Independent defaults editor (JSON)
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تنظیمات پیش‌فرض مستقل قالب (JSON)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = quickNote,
                    onValueChange = { quickNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    label = { Text("پیکربندی پیش‌فرض") }
                )
                Button(
                    onClick = { onSaveConfig(config.copy(customDefaultsJson = quickNote)) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("ذخیره تنظیمات مستقل قالب")
                }
            }
        }

        // Bots built with this template
        Text("ربات‌های ساخته‌شده با این قالب (${bots.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (bots.isEmpty()) {
            Text("هنوز رباتی با این قالب ساخته نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            bots.forEach { b ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = if (b.isActive) SuccessGreen else ErrorRed)
                            Column {
                                Text(b.displayName, style = MaterialTheme.typography.labelLarge)
                                Text("${b.workerName} • ${b.platform.labelFa}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FilledTonalButton(onClick = { onManageBotClick(b.id) }) {
                            Text("مدیریت ربات")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateEditDialog(
    initial: TemplateConfigEntity,
    onDismiss: () -> Unit,
    onSave: (TemplateConfigEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial.customTitle) }
    var desc by remember { mutableStateOf(initial.customDescription) }
    var version by remember { mutableStateOf(initial.version) }
    var limitStr by remember { mutableStateOf(initial.usageLimit.toString()) }
    var iconKey by remember { mutableStateOf(initial.iconKey) }

    val iconOptions = listOf("ai_assistant", "world_war", "store_panel", "group_guard", "currency_crypto", "temp_mail", "music_finder", "media_info", "custom_worker")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش قالب ${initial.templateId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("نام قالب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("نسخه") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = limitStr, onValueChange = { limitStr = it.filter(Char::isDigit) }, label = { Text("سقف ساخت (۰=نامحدود)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("انتخاب آیکون:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    iconOptions.take(5).forEach { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Icon(templateIconFor(key), contentDescription = key, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        customTitle = title,
                        customDescription = desc,
                        version = version,
                        usageLimit = limitStr.toIntOrNull() ?: 0,
                        iconKey = iconKey
                    )
                )
            }) { Text("ذخیره تغییرات") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun StatBadge(text: String) {
    Surface(
        color = AmberSecondary.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = AmberSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun dedicatedCapabilitiesForTemplate(templateId: String): List<String> = when (templateId) {
    "force_join_referral" -> listOf(
        "مدیریت کانال‌های اجباری، لینک عضویت و بررسی دسترسی ربات",
        "مشاهده کاربران عضو، زیرمجموعه‌ها، امتیازات و نرخ تبدیل دعوت"
    )
    "world_war" -> listOf(
        "مدیریت فصل‌های جنگ جهانی، کشورها، سکه اولیه و زمان کول‌داون حملات",
        "نظارت بر اقتصاد بازی (سکه، نفت، فولاد)، ائتلاف‌ها و جدول قدرت جهانی"
    )
    "custom_worker" -> listOf(
        "مدیریت محدودیت مصرف منابع، رپ خودکار ایمن [10068] و خطاهای جاوااسکریپت",
        "جداسازی اجرای کد و بررسی سلامت اندپوینت‌های اختصاصی"
    )
    "media_info" -> listOf(
        "مدیریت سرویس استخراج یوتیوب (ANDROID_VR) و API پردازش اختصاصی",
        "آمار درخواست‌های دانلود ویدیو MP4، صوت و خطاهای سرویس"
    )
    "channel_broadcaster" -> listOf(
        "مدیریت قوانین پاسخ‌گوی خودکار کلمات کلیدی و کانال مقصد",
        "گزارش ارسال همگانی، آمار کاربران عضو و جلوگیری از اسپم"
    )
    "entertainment_quiz" -> listOf(
        "مدیریت سوالات مسابقه ۴ گزینه‌ای، مجموعه فال حافظ و امتیازات",
        "پایش شرکت‌کنندگان، جدول رتبه‌بندی و تاریخچه برندگان"
    )
    "file_uploader" -> listOf(
        "مدیریت فایل‌های آپلودشده، لینک مستقیم HTTPS و شمارنده دانلود",
        "کنترل حجم، نوع فایل و مجوز آپلود عمومی یا ادمین"
    )
    "temp_mail" -> listOf(
        "پایش وضعیت سرویس‌های ایمیل موقت (GuerrillaMail / Maildrop / Mail.tm)",
        "تنظیم زمان اعتبار صندوق ورودی (۲۴ ساعت) و حفاظت از حریم خصوصی"
    )
    "music_finder" -> listOf(
        "مدیریت سرویس جستجوی همزمان Deezer و Apple Music",
        "آمار جستجوهای محبوب، پیش‌نمایش‌های صوتی و خطاهای احتمالی"
    )
    "ai_assistant" -> listOf(
        "مدیریت ارائه‌دهندگان Gemini / OpenAI / Cloudflare AI با کلید رمزنگاری‌شده",
        "مدیریت پلن‌های اشتراک VIP، سهمیه رایگان، اعتبار کاربران و گزارش مصرف"
    )
    "anon_chat" -> listOf(
        "نظارت بر صف انتظار چت ناشناس، تعداد کاربران و آمار اتصال‌ها بدون نقض حریم خصوصی",
        "مدیریت گزارش تخلفات و قطع مکالمه فوری"
    )
    "group_guard" -> listOf(
        "مدیریت گروه‌ها، کلمات ممنوعه، قفل لینک و حساسیت ضدرگبار (Anti-Flood)",
        "گزارش اخطارهای سه‌مرحله‌ای و اخراج خودکار متخلفان"
    )
    "store_panel" -> listOf(
        "مدیریت کاتالوگ محصولات، سبد خرید، سفارش‌ها و بررسی دستی رسید پرداخت",
        "گزارش فروش روزانه/ماهانه و تاریخچه مشتریان"
    )
    "support_ticket" -> listOf(
        "مدیریت تیکت‌های باز، پاسخ‌داده‌شده و بسته‌شده با کد رهگیری",
        "پایش عملکرد پاسخگویی و ارجاع مستقیم به ادمین"
    )
    else -> listOf(
        "مدیریت نرخ ارز، طلا (PAXG) و رمزارزها (BTC, ETH, TON) و اتصال JSON API اختصاصی",
        "پایش وضعیت بروزرسانی قیمت‌ها و ماشین‌حساب تبدیل (/calc)"
    )
}
