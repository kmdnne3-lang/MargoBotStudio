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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.local.ManagedUserEntity
import com.example.data.local.SystemLogEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotPlatform
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.RubikaEmerald
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TelegramBlue

@Composable
fun AdminBotsSection(
    bots: List<DeployedBotEntity>,
    logs: List<SystemLogEntity>,
    users: List<ManagedUserEntity>,
    searchQuery: String,
    isBusy: Boolean,
    onToggleBotActive: (DeployedBotEntity, Boolean) -> Unit,
    onRestartBot: (DeployedBotEntity) -> Unit,
    onDeleteBot: (DeployedBotEntity, Boolean) -> Unit,
    onOpenBotManager: (String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, STOPPED
    var platformFilter by remember { mutableStateOf<BotPlatform?>(null) }
    var templateFilter by remember { mutableStateOf<String?>(null) }
    var inspectingBot by remember { mutableStateOf<DeployedBotEntity?>(null) }
    var deletingBot by remember { mutableStateOf<DeployedBotEntity?>(null) }

    val filtered = bots.filter { b ->
        val qOk = searchQuery.isBlank() ||
            b.displayName.contains(searchQuery, ignoreCase = true) ||
            b.workerName.contains(searchQuery, ignoreCase = true) ||
            b.id.contains(searchQuery, ignoreCase = true) ||
            b.adminChatId.contains(searchQuery, ignoreCase = true)
        val stOk = when (statusFilter) {
            "ACTIVE" -> b.isActive
            "STOPPED" -> !b.isActive
            else -> true
        }
        val pOk = platformFilter == null || b.platform == platformFilter
        val tOk = templateFilter == null || b.templateId == templateFilter
        qOk && stOk && pOk && tOk
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مدیریت متمرکز ربات‌ها (${bots.size})", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "کنترل وضعیت، راه‌اندازی مجدد، حذف امن و مشاهده خطاها و کاربران هر ربات",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = statusFilter == "ALL", onClick = { statusFilter = "ALL" }, label = { Text("همه (${bots.size})") })
            FilterChip(selected = statusFilter == "ACTIVE", onClick = { statusFilter = "ACTIVE" }, label = { Text("فعال (${bots.count { it.isActive }})") })
            FilterChip(selected = statusFilter == "STOPPED", onClick = { statusFilter = "STOPPED" }, label = { Text("متوقف (${bots.count { !it.isActive }})") })
            FilterChip(selected = platformFilter == BotPlatform.TELEGRAM, onClick = {
                platformFilter = if (platformFilter == BotPlatform.TELEGRAM) null else BotPlatform.TELEGRAM
            }, label = { Text("تلگرام") })
            FilterChip(selected = platformFilter == BotPlatform.RUBIKA, onClick = {
                platformFilter = if (platformFilter == BotPlatform.RUBIKA) null else BotPlatform.RUBIKA
            }, label = { Text("روبیکا") })
            FilterChip(selected = platformFilter == BotPlatform.DUAL, onClick = {
                platformFilter = if (platformFilter == BotPlatform.DUAL) null else BotPlatform.DUAL
            }, label = { Text("دوپلتفرمی") })
        }

        val usedTemplates = bots.map { it.templateId }.distinct()
        if (usedTemplates.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = templateFilter == null, onClick = { templateFilter = null }, label = { Text("همه قالب‌ها") })
                usedTemplates.forEach { tid ->
                    val title = BotTemplateCatalog.findById(tid).titleFa
                    FilterChip(
                        selected = templateFilter == tid,
                        onClick = { templateFilter = if (templateFilter == tid) null else tid },
                        label = { Text(title, maxLines = 1) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "رباتی با فیلتر فعلی پیدا نشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { bot ->
                val tplTitle = BotTemplateCatalog.findById(bot.templateId).titleFa
                val errCount = logs.count { it.botId == bot.id && (it.severity == "ERROR" || it.severity == "CRITICAL") }
                val platColor = when (bot.platform) {
                    BotPlatform.TELEGRAM -> TelegramBlue
                    BotPlatform.RUBIKA -> RubikaEmerald
                    BotPlatform.DUAL -> CyanPrimary
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (bot.isActive) MaterialTheme.colorScheme.outline else CloudflareOrange.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("admin_bot_card_${bot.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = if (bot.isActive) SuccessGreen else CloudflareOrange
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bot.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "$tplTitle • ورکر: ${bot.workerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(color = platColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    bot.platform.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = platColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniInfoBadge("ID: ${bot.id.take(8)}")
                            MiniInfoBadge("مالک: ${bot.adminChatId.ifBlank { "-" }.take(12)}")
                            MiniInfoBadge("آخرین فعالیت: ${fmtTime(bot.lastDeployedAt)}")
                            if (errCount > 0) MiniInfoBadge("خطا: $errCount", ErrorRed)
                        }

                        if (bot.webhookStatusMessage.isNotBlank()) {
                            Text(
                                bot.webhookStatusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onToggleBotActive(bot, !bot.isActive) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("admin_bot_toggle_${bot.id}")
                            ) {
                                Icon(
                                    if (bot.isActive) Icons.Rounded.PauseCircle else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(if (bot.isActive) "توقف" else "فعال", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onRestartBot(bot) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ری‌استارت", maxLines = 1)
                            }
                            Button(
                                onClick = { onOpenBotManager(bot.id) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("مدیریت", maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { inspectingBot = bot }) {
                                Text("جزئیات، لاگ و خطاها")
                            }
                            TextButton(
                                onClick = { deletingBot = bot },
                                colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف ربات")
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingBot?.let { bot ->
        val botLogs = logs.filter { it.botId == bot.id }.take(10)
        val botUsers = users.filter { it.sourceBotIdsCsv.split(",").contains(bot.id) }
        AlertDialog(
            onDismissRequest = { inspectingBot = null },
            title = { Text("جزئیات کامل ربات ${bot.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("شناسه: ${bot.id}", style = MaterialTheme.typography.bodySmall)
                    Text("آدرس ورکر: ${bot.workerUrl.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("شناسه KV: ${bot.kvNamespaceId.ifBlank { "ندارد" }}", style = MaterialTheme.typography.bodySmall)
                    Text("تعداد کاربران مرتبط: ${botUsers.size}", style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                    Text("تعداد لاگ‌ها/خطاهای اخیر: ${botLogs.size}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    botLogs.take(5).forEach { log ->
                        Text(
                            "• [${log.severity}] ${log.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (log.severity == "ERROR" || log.severity == "CRITICAL") ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = bot.id
                    inspectingBot = null
                    onOpenBotManager(id)
                }) { Text("ورود به پنل ربات") }
            },
            dismissButton = {
                TextButton(onClick = { inspectingBot = null }) { Text("بستن") }
            }
        )
    }

    deletingBot?.let { target ->
        var deleteRemote by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { deletingBot = null },
            title = { Text("تأیید حذف ربات «${target.displayName}»") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("آیا مطمئن هستید که می‌خواهید این ربات را حذف کنید؟ این عملیات قابل بازگشت نیست.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = deleteRemote, onCheckedChange = { deleteRemote = it })
                        Text("حذف ورکر از Cloudflare Workers نیز انجام شود", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBot(target, deleteRemote)
                        deletingBot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) { Text("حذف قطعی") }
            },
            dismissButton = {
                TextButton(onClick = { deletingBot = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun AdminUsersAndSubscriptionsSection(
    users: List<ManagedUserEntity>,
    bots: List<DeployedBotEntity>,
    searchQuery: String,
    initialSubFilter: Boolean = false,
    onUpdateUser: (userId: String, banned: Boolean, maxBots: Int, maxDaily: Int, roleLabel: String, plan: String, days: Int) -> Unit,
    onSyncRealUsers: () -> Unit = {},
    isSyncing: Boolean = false
) {
    var filterMode by remember(initialSubFilter) { mutableStateOf(if (initialSubFilter) "VIP" else "ALL") }
    var editingUser by remember { mutableStateOf<ManagedUserEntity?>(null) }

    val filtered = users.filter { u ->
        val qOk = searchQuery.isBlank() ||
            u.userId.contains(searchQuery, ignoreCase = true) ||
            u.displayName.contains(searchQuery, ignoreCase = true) ||
            u.platform.contains(searchQuery, ignoreCase = true) ||
            u.roleLabel.contains(searchQuery, ignoreCase = true)
        val fOk = when (filterMode) {
            "BANNED" -> u.isBanned
            "VIP" -> u.subscriptionPlan != "رایگان"
            "NEW" -> System.currentTimeMillis() - u.joinedAt < 24 * 60 * 60 * 1000L
            "ACTIVE" -> System.currentTimeMillis() - u.lastActiveAt < 7 * 24 * 60 * 60 * 1000L
            else -> true
        }
        qOk && fOk
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (initialSubFilter) "مدیریت پلن‌ها و اشتراک‌ها" else "مدیریت کاربران و سطح دسترسی",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "نظارت بر کاربران کشف‌شده از ربات‌ها، محدودیت ساخت ربات، مسدودسازی و ارتقای اشتراک (رایگان / ویژه / VIP)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("همه (${users.size})") })
            FilterChip(selected = filterMode == "VIP", onClick = { filterMode = "VIP" }, label = { Text("اشتراک ویژه/VIP (${users.count { it.subscriptionPlan != "رایگان" }})") })
            FilterChip(selected = filterMode == "BANNED", onClick = { filterMode = "BANNED" }, label = { Text("مسدود (${users.count { it.isBanned }})") })
            FilterChip(selected = filterMode == "ACTIVE", onClick = { filterMode = "ACTIVE" }, label = { Text("فعال اخیر (${users.count { System.currentTimeMillis() - it.lastActiveAt < 7 * 24 * 60 * 60 * 1000L }})") })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = filterMode == "NEW", onClick = { filterMode = "NEW" }, label = { Text("کاربران جدید (${users.count { System.currentTimeMillis() - it.joinedAt < 24 * 60 * 60 * 1000L }})") })
            Button(
                onClick = onSyncRealUsers,
                enabled = !isSyncing,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isSyncing) "در حال همگام‌سازی..." else "همگام‌سازی کاربران واقعی از ربات‌ها 🔄")
            }
        }

        if (filtered.isEmpty()) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "کاربری در این فهرست وجود ندارد. با «همگام‌سازی زنده» کاربران واقعی از KV و ربات‌ها بارگذاری می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { user ->
                val userBotsCount = user.sourceBotIdsCsv.split(",").count { it.isNotBlank() }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (user.isBanned) ErrorRed.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "شناسه: ${user.userId} • ${user.platform} • ${user.roleLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (user.subscriptionPlan == "VIP") AmberSecondary.copy(alpha = 0.18f)
                                else CyanPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    user.subscriptionPlan,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (user.subscriptionPlan == "VIP") AmberSecondary else CyanPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniInfoBadge("ربات‌ها: ${maxOf(user.botsBuiltCount, userBotsCount)}/${user.maxBotsLimit}")
                            MiniInfoBadge("فعالیت: ${user.activityCount}")
                            MiniInfoBadge("سقف روزانه: ${user.maxDailyRequests}")
                            if (user.isBanned) MiniInfoBadge("مسدود", ErrorRed)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { editingUser = user },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ویرایش و اشتراک")
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateUser(
                                        user.userId,
                                        !user.isBanned,
                                        user.maxBotsLimit,
                                        user.maxDailyRequests,
                                        user.roleLabel,
                                        user.subscriptionPlan,
                                        30
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (user.isBanned) Icons.Rounded.VerifiedUser else Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = if (user.isBanned) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(if (user.isBanned) "رفع مسدودیت" else "مسدودسازی")
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        var banned by remember { mutableStateOf(target.isBanned) }
        var maxBots by remember { mutableStateOf(target.maxBotsLimit.toString()) }
        var maxDaily by remember { mutableStateOf(target.maxDailyRequests.toString()) }
        var roleLabel by remember { mutableStateOf(target.roleLabel) }
        var plan by remember { mutableStateOf(target.subscriptionPlan) }
        var days by remember { mutableStateOf("30") }

        val relatedBots = bots.filter {
            target.sourceBotIdsCsv.split(",").contains(it.id) ||
                it.adminChatId.split(",").map(String::trim).contains(target.userId)
        }

        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("مدیریت کاربر ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ربات‌های مرتبط: ${relatedBots.joinToString("، ") { it.displayName }.ifBlank { "ندارد" }}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = roleLabel, onValueChange = { roleLabel = it }, label = { Text("نقش / برچسب کاربر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maxBots, onValueChange = { maxBots = it.filter(Char::isDigit) }, label = { Text("سقف ربات") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxDaily, onValueChange = { maxDaily = it.filter(Char::isDigit) }, label = { Text("سقف درخواست") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text("طرح اشتراک:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("رایگان", "ویژه", "VIP").forEach { p ->
                            FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text(p) })
                        }
                    }
                    if (plan != "رایگان") {
                        OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("مدت اعتبار (روز)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = banned, onCheckedChange = { banned = it })
                        Text("مسدود کردن دسترسی کاربر", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateUser(
                        target.userId,
                        banned,
                        maxBots.toIntOrNull() ?: target.maxBotsLimit,
                        maxDaily.toIntOrNull() ?: target.maxDailyRequests,
                        roleLabel,
                        plan,
                        days.toIntOrNull() ?: 30
                    )
                    editingUser = null
                }) { Text("ذخیره تغییرات") }
            },
            dismissButton = {
                TextButton(onClick = { editingUser = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
internal fun MiniInfoBadge(text: String, tint: androidx.compose.ui.graphics.Color = CyanPrimary) {
    Surface(color = tint.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
