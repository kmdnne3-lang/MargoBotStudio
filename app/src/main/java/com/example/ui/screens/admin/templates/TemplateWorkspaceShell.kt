package com.example.ui.screens.admin.templates

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.domain.model.BotPlatform
import com.example.domain.model.GeneratedReport
import com.example.domain.model.ReportType
import com.example.domain.model.TemplatePanelTab
import com.example.domain.model.TemplateRegistry
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.domain.model.TimeRangeFilter
import com.example.ui.screens.admin.AdminTrendChartCard
import com.example.ui.screens.admin.fmtTime
import com.example.ui.screens.manage.ReceiptMediaDialog
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import org.json.JSONObject

@Composable
fun TemplateWorkspaceShell(
    templateId: String,
    snapshot: TemplateWorkspaceSnapshot?,
    isLoading: Boolean,
    isBusy: Boolean,
    report: GeneratedReport?,
    resolvedReceiptUrl: String?,
    actions: TemplateWorkspaceActions
) {
    BackHandler { actions.onBack() }

    val spec = remember(templateId) { TemplateRegistry.specFor(templateId) }
    var activeTabId by rememberSaveable(templateId) { mutableStateOf(spec.menuTabs.first().id) }
    val activeTab = spec.menuTabs.firstOrNull { it.id == activeTabId } ?: spec.menuTabs.first()

    if (!resolvedReceiptUrl.isNullOrBlank()) {
        ReceiptMediaDialog(url = resolvedReceiptUrl, onDismiss = actions.onClearResolvedReceipt)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Dedicated Template Admin Header
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = actions.onBack,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("tpl_ws_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                        Spacer(Modifier.size(4.dp))
                        Text("لیست قالب‌ها")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Template ${spec.number.toString().padStart(2, '0')} • ${spec.managerTitleFa}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${spec.managerTitleEn} | Namespace: ${spec.namespacePrefix}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { actions.onReload(snapshot?.selectedBotId) }, modifier = Modifier.testTag("tpl_ws_refresh_btn")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "بروزرسانی زنده", tint = CyanPrimary)
                    }
                }

                // Target bot scope selector
                if (snapshot != null && snapshot.bots.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = snapshot.selectedBotId == null,
                            onClick = { actions.onReload(null) },
                            label = { Text("همه ربات‌های قالب (${snapshot.bots.size})") }
                        )
                        snapshot.bots.forEach { b ->
                            FilterChip(
                                selected = snapshot.selectedBotId == b.id,
                                onClick = { actions.onReload(b.id) },
                                label = { Text("${b.displayName} • ${if (b.isActive) "فعال" else "متوقف"}") }
                            )
                        }
                    }
                }
            }
        }

        // Custom per-template menu tabs
        val selectedIndex = spec.menuTabs.indexOfFirst { it.id == activeTab.id }.coerceAtLeast(0)
        ScrollableTabRow(selectedTabIndex = selectedIndex, edgePadding = 4.dp) {
            spec.menuTabs.forEach { tab ->
                Tab(
                    selected = tab.id == activeTab.id,
                    onClick = { activeTabId = tab.id },
                    text = { Text(tab.labelFa, maxLines = 1) },
                    modifier = Modifier.testTag("tpl_tab_${templateId}_${tab.id}")
                )
            }
        }

        if (isLoading || snapshot == null) {
            Row(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
            return
        }

        when (activeTab) {
            TemplatePanelTab.DASHBOARD -> TemplateSharedDashboardTab(snapshot, actions)
            TemplatePanelTab.USERS -> TemplateSharedUsersTab(snapshot, actions)
            TemplatePanelTab.MESSAGES -> TemplateSharedMessagesTab(snapshot, isBusy, actions)
            TemplatePanelTab.SETTINGS -> TemplateSharedSettingsTab(snapshot, isBusy, actions)
            TemplatePanelTab.REPORTS -> TemplateSharedReportsBackupTab(snapshot, report, isBusy, actions)
            else -> RenderSpecializedTemplateTab(templateId, activeTab, snapshot, isBusy, actions)
        }
    }
}

@Composable
private fun RenderSpecializedTemplateTab(
    templateId: String,
    tab: TemplatePanelTab,
    snapshot: TemplateWorkspaceSnapshot,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    when (templateId) {
        "force_join_referral", "world_war", "custom_worker", "media_info" ->
            TemplatesGroup1Panels(templateId, tab, snapshot, isBusy, actions)
        "channel_broadcaster", "entertainment_quiz", "file_uploader", "temp_mail" ->
            TemplatesGroup2Panels(templateId, tab, snapshot, isBusy, actions)
        "music_finder", "ai_assistant", "anon_chat", "group_guard" ->
            TemplatesGroup3Panels(templateId, tab, snapshot, isBusy, actions)
        else ->
            TemplatesGroup4Panels(templateId, tab, snapshot, isBusy, actions)
    }
}

@Composable
private fun TemplateSharedDashboardTab(
    snapshot: TemplateWorkspaceSnapshot,
    actions: TemplateWorkspaceActions
) {
    var selectedRange by remember { mutableStateOf(TimeRangeFilter.LAST_7_DAYS) }
    val activeBots = snapshot.bots.count { it.isActive }
    val errCount = snapshot.logs.count { it.severity == "ERROR" || it.severity == "CRITICAL" }
    val totalKvKeys = snapshot.kvKeyCounts.values.sum()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkspaceStatTile("ربات‌های مستقر", "${snapshot.bots.size} (فعال: $activeBots)", CyanPrimary, Modifier.weight(1f))
            WorkspaceStatTile("کاربران ثبت‌شده", snapshot.users.size.toString(), SuccessGreen, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkspaceStatTile("کلیدهای زنده KV", totalKvKeys.toString(), AmberSecondary, Modifier.weight(1f))
            WorkspaceStatTile("خطاهای ثبت‌شده", errCount.toString(), if (errCount > 0) ErrorRed else SuccessGreen, Modifier.weight(1f))
        }

        if (snapshot.liveProbeSummary.isNotBlank()) {
            WorkspaceSectionCard("خلاصه زنده استخراج‌شده از کلادفلر و KV", accent = SuccessGreen, icon = Icons.Rounded.CheckCircle) {
                Text(snapshot.liveProbeSummary, style = MaterialTheme.typography.bodySmall)
            }
        }

        AdminTrendChartCard(
            series = actions.chartSeriesProvider(selectedRange),
            selectedRange = selectedRange,
            onRangeChange = {
                selectedRange = it
                actions.onRangeChange(it)
            }
        )

        WorkspaceSectionCard("ربات‌های متصل به این قالب (${snapshot.bots.size})", icon = Icons.Rounded.SmartToy) {
            if (snapshot.bots.isEmpty()) {
                Text("هنوز رباتی با این قالب ساخته نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                snapshot.bots.forEach { b ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${b.displayName} (${b.platform.labelFa})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("${b.workerName} • کلیدهای KV: ${snapshot.kvKeyCounts[b.id] ?: 0}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Switch(checked = b.isActive, onCheckedChange = { actions.onToggleBotActive(b, it) })
                                OutlinedButton(onClick = { actions.onManageBotClick(b.id) }) {
                                    Text("مدیریت")
                                }
                            }
                        }
                    }
                }
            }
        }

        WorkspaceSectionCard("آخرین خطاها و تغییرات قالب", accent = AmberSecondary, icon = Icons.Rounded.History) {
            if (snapshot.logs.isEmpty() && snapshot.changeHistory.isEmpty()) {
                Text("خطا یا تغییری ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                snapshot.changeHistory.take(4).forEach { ch ->
                    Text("• ${ch.adminName}: «${ch.fieldName}» ← ${ch.newValue} (${fmtTime(ch.changedAt)})", style = MaterialTheme.typography.bodySmall)
                }
                snapshot.logs.take(5).forEach { log ->
                    Text(
                        "• [${log.severity}] ${log.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (log.severity == "ERROR" || log.severity == "CRITICAL") ErrorRed else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateSharedUsersTab(
    snapshot: TemplateWorkspaceSnapshot,
    actions: TemplateWorkspaceActions
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, BANNED, VIP
    val notes = snapshot.moduleRecords.filter { it.recordType == "USER_NOTE" }
    val filteredUsers = snapshot.users.filter { u ->
        val qOk = search.isBlank() || u.displayName.contains(search, true) || u.userId.contains(search, true)
        val mOk = when (filterMode) {
            "BANNED" -> u.isBanned
            "VIP" -> !u.subscriptionPlan.equals("FREE", true)
            else -> true
        }
        qOk && mOk
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WorkspaceSectionCard("کاربران اختصاصی قالب (${snapshot.users.size})", icon = Icons.Rounded.Group) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("جستجو با نام یا شناسه کاربر") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("همه") })
                FilterChip(selected = filterMode == "BANNED", onClick = { filterMode = "BANNED" }, label = { Text("مسدود") })
                FilterChip(selected = filterMode == "VIP", onClick = { filterMode = "VIP" }, label = { Text("VIP") })
            }
            if (filteredUsers.isEmpty()) {
                Text("کاربری برای این قالب در تاریخچه پیام‌ها یا KV یافت نشد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                filteredUsers.forEach { u ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.displayName} (${u.userId})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${u.platform} • فعالیت: ${u.activityCount} • پلن: ${u.subscriptionPlan} • ${if (u.isBanned) "مسدود" else "آزاد"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (u.isBanned) ErrorRed else CyanPrimary
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    actions.onUpdateUser(
                                        u.userId, !u.isBanned, u.maxBotsLimit, u.maxDailyRequests,
                                        u.roleLabel, u.subscriptionPlan, 30
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(15.dp), tint = if (u.isBanned) SuccessGreen else ErrorRed)
                                Spacer(Modifier.size(4.dp))
                                Text(if (u.isBanned) "رفع مسدودیت" else "مسدود")
                            }
                        }
                    }
                }
            }
        }

        ModuleRecordsCrudCard(
            title = "یادداشت‌ها و برچسب‌های ادمین روی کاربران",
            subtitle = "ذخیره‌شده در ${snapshot.spec.namespacePrefix}user_notes",
            templateId = snapshot.spec.templateId,
            botId = snapshot.selectedBotId.orEmpty(),
            recordType = "USER_NOTE",
            records = notes,
            titleLabel = "شناسه کاربر / عنوان برچسب",
            subtitleLabel = "یادداشت یا وضعیت پیگیری",
            actions = actions
        )
    }
}

@Composable
private fun TemplateSharedMessagesTab(
    snapshot: TemplateWorkspaceSnapshot,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    var title by remember { mutableStateOf("اطلاعیه ${snapshot.config.customTitle}") }
    var body by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf(BotPlatform.DUAL) }
    var search by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WorkspaceSectionCard("ارسال پیام همگانی و اعلان در این قالب", icon = Icons.Rounded.Forum) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BotPlatform.entries.forEach { p ->
                    FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p.labelFa) })
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان پیام / اعلان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("متن پیام برای کاربران این قالب") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val ids = snapshot.users.map { it.userId }.distinct()
                    actions.onSendBroadcast(if (ids.isEmpty()) "ALL" else "SELECTED", ids, platform, title.trim(), body.trim())
                    body = ""
                },
                enabled = !isBusy && body.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("tpl_send_broadcast_btn")
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("ارسال پیام واقعی (${snapshot.users.size} کاربر ثبت‌شده)")
            }
        }

        WorkspaceSectionCard("تاریخچه پیام‌های ارسال‌شده (${snapshot.messages.size})", accent = AmberSecondary) {
            OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("جستجو در پیام‌ها") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val list = snapshot.messages.filter { search.isBlank() || it.title.contains(search, true) || it.body.contains(search, true) }
            if (list.isEmpty()) {
                Text("پیامی برای این قالب ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                list.take(12).forEach { msg ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${msg.title} • ${msg.platform}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(msg.body, style = MaterialTheme.typography.bodySmall)
                            Text("موفق: ${msg.sentCount} | ناموفق: ${msg.failedCount} | ${fmtTime(msg.createdAt)}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateSharedSettingsTab(
    snapshot: TemplateWorkspaceSnapshot,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    var title by remember(snapshot.config.templateId) { mutableStateOf(snapshot.config.customTitle) }
    var desc by remember(snapshot.config.templateId) { mutableStateOf(snapshot.config.customDescription) }
    var version by remember(snapshot.config.templateId) { mutableStateOf(snapshot.config.version) }
    var limit by remember(snapshot.config.templateId) { mutableStateOf(snapshot.config.usageLimit.toString()) }
    var defaultsJson by remember(snapshot.config.templateId) { mutableStateOf(snapshot.config.customDefaultsJson) }
    var enabled by remember(snapshot.config.templateId) { mutableStateOf(snapshot.config.isEnabled) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WorkspaceSectionCard("تنظیمات هسته قالب (${snapshot.spec.namespacePrefix})", icon = Icons.Rounded.Tune) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("وضعیت دسترسی و ساخت ربات از این قالب", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("نام نمایشی قالب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("نسخه") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = limit, onValueChange = { limit = it.filter(Char::isDigit) }, label = { Text("سقف ساخت (۰=نامحدود)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = defaultsJson, onValueChange = { defaultsJson = it }, label = { Text("پیکربندی پیش‌فرض JSON") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    actions.onSaveTemplateConfig(
                        snapshot.config.copy(
                            customTitle = title.trim(),
                            customDescription = desc.trim(),
                            version = version.trim(),
                            usageLimit = limit.toIntOrNull() ?: 0,
                            customDefaultsJson = defaultsJson,
                            isEnabled = enabled
                        )
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("tpl_save_core_settings_btn")
            ) {
                Text("ذخیره تنظیمات مستقل قالب")
            }
        }

        ModuleRecordsCrudCard(
            title = "مدیران اختصاصی و سطوح دسترسی این قالب",
            subtitle = "تعیین نقش، دسترسی ویرایش/پشتیبان/کاربران فقط در همین قالب",
            templateId = snapshot.spec.templateId,
            botId = snapshot.selectedBotId.orEmpty(),
            recordType = "TEMPLATE_MANAGER",
            records = snapshot.moduleRecords,
            titleLabel = "نام کاربری مدیر قالب",
            subtitleLabel = "سطح دسترسی (مثلاً: مدیر قالب / اپراتور / فقط خواندنی)",
            payloadLabel = "بخش‌های مجاز (مثلاً: USERS,SETTINGS,REPORTS)",
            actions = actions
        )

        WorkspaceSectionCard("تاریخچه کامل تغییرات قالب (${snapshot.changeHistory.size})", accent = AmberSecondary, icon = Icons.Rounded.AdminPanelSettings) {
            if (snapshot.changeHistory.isEmpty()) {
                Text("تغییری ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                snapshot.changeHistory.take(15).forEach { ch ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${ch.adminName} • ${ch.fieldName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            Text("قبلی: ${ch.oldValue}  ←  جدید: ${ch.newValue}", style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                            Text(fmtTime(ch.changedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateSharedReportsBackupTab(
    snapshot: TemplateWorkspaceSnapshot,
    report: GeneratedReport?,
    isBusy: Boolean,
    actions: TemplateWorkspaceActions
) {
    var versionLabel by remember { mutableStateOf("v${snapshot.config.version}") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WorkspaceSectionCard("گزارش‌گیری اختصاصی قالب (CSV / JSON)", icon = Icons.Rounded.Assessment) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReportType.entries.forEach { rt ->
                    FilterChip(
                        selected = report?.type == rt,
                        onClick = { actions.onGenerateTemplateReport(rt) },
                        label = { Text(rt.titleFa) }
                    )
                }
            }
            if (report == null) {
                Button(onClick = { actions.onGenerateTemplateReport(ReportType.DAILY) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("تولید گزارش تحلیلی قالب")
                }
            } else {
                Text(report.type.titleFa, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Text(report.summaryText, style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { actions.onShareExport("${snapshot.spec.templateId}_report.csv", report.csvContent, "text/csv") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("خروجی CSV")
                    }
                    OutlinedButton(
                        onClick = { actions.onShareExport("${snapshot.spec.templateId}_report.json", report.jsonContent, "application/json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("خروجی JSON")
                    }
                }
            }
        }

        WorkspaceSectionCard("پشتیبان‌گیری و بازگردانی مستقل قالب (${snapshot.backups.size})", accent = AmberSecondary, icon = Icons.Rounded.Backup) {
            OutlinedTextField(
                value = versionLabel,
                onValueChange = { versionLabel = it },
                label = { Text("برچسب نسخه پشتیبان") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { actions.onCreateTemplateBackup(snapshot.spec.templateId, versionLabel.trim()) },
                enabled = !isBusy && versionLabel.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("tpl_create_backup_btn")
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("گرفتن بکاپ مستقل قالب (MARGO_TPL_BACKUP_V1)")
            }

            snapshot.backups.forEach { bk ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${bk.versionLabel} • ${bk.recordCount} رکورد", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text("توسط: ${bk.createdBy} • ${fmtTime(bk.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = { actions.onShareExport("${snapshot.spec.templateId}_${bk.versionLabel}.json", bk.payloadJson, "application/json") }) {
                                Icon(Icons.Rounded.Share, contentDescription = "اشتراک بکاپ", tint = CyanPrimary)
                            }
                            OutlinedButton(onClick = { actions.onRestoreTemplateBackup(snapshot.spec.templateId, bk.id) }) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("بازگردانی")
                            }
                        }
                    }
                }
            }
        }
    }
}
