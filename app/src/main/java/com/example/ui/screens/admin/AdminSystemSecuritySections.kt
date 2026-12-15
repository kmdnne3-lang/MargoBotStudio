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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.AdminAccountEntity
import com.example.data.local.AdminAuditEntity
import com.example.data.local.AdminSessionEntity
import com.example.data.local.BackupSnapshotEntity
import com.example.data.local.SystemNotificationEntity
import com.example.data.local.SystemSettingsEntity
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminSection
import com.example.domain.model.DatabaseHealthReport
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminManagersSection(
    admins: List<AdminAccountEntity>,
    audits: List<AdminAuditEntity>,
    currentAdminId: String,
    onSaveManager: (id: String?, username: String, displayName: String, role: AdminRole, perms: Set<AdminSection>, password: String?, active: Boolean) -> Unit,
    onDeleteManager: (String) -> Unit
) {
    var editingAdmin by remember { mutableStateOf<AdminAccountEntity?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مدیریت مدیران و سطوح دسترسی (RBAC)", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "تعریف ۸ نقش تخصصی با بررسی دسترسی سمت مخزن و جلوگیری از تغییرات توسط مدیر مشاهده",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { showCreate = true }, shape = RoundedCornerShape(10.dp), modifier = Modifier.testTag("add_manager_btn")) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("مدیر جدید")
            }
        }

        admins.forEach { adm ->
            val perms = adm.allowedSections()
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (adm.isActive) MaterialTheme.colorScheme.outline else ErrorRed.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = if (adm.isActive) CyanPrimary else ErrorRed)
                            Column {
                                Text(adm.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("@${adm.username} • ${adm.role.labelFa}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        MiniInfoBadge(if (adm.isActive) "فعال" else "غیرفعال", if (adm.isActive) SuccessGreen else ErrorRed)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniInfoBadge("دسترسی: ${perms.size} بخش")
                        MiniInfoBadge("آخرین ورود: ${fmtTime(adm.lastLoginAt)}", AmberSecondary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editingAdmin = adm }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ویرایش / دسترسی")
                        }
                        if (adm.id != currentAdminId) {
                            TextButton(onClick = { onDeleteManager(adm.id) }, colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }

        Text("تاریخچه ممیزی عملیات مدیران (Audit Trail)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        audits.take(15).forEach { aud ->
            Card(shape = MaterialTheme.shapes.small, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${aud.adminName} • ${aud.action}", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                        Text("${aud.target}: ${aud.detail}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(fmtTime(aud.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showCreate || editingAdmin != null) {
        val target = editingAdmin
        var username by remember { mutableStateOf(target?.username ?: "") }
        var displayName by remember { mutableStateOf(target?.displayName ?: "") }
        var role by remember { mutableStateOf(target?.role ?: AdminRole.BOT_MANAGER) }
        var perms by remember { mutableStateOf(target?.allowedSections() ?: role.defaultSections) }
        var password by remember { mutableStateOf("") }
        var isActive by remember { mutableStateOf(target?.isActive ?: true) }

        AlertDialog(
            onDismissRequest = { showCreate = false; editingAdmin = null },
            title = { Text(if (target == null) "افزودن مدیر جدید" else "ویرایش مدیر ${target.displayName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = username, onValueChange = { username = it }, enabled = target == null, label = { Text("نام کاربری (انگلیسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("نام نمایشی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(if (target == null) "رمز عبور (حداقل ۶ کاراکتر)" else "رمز عبور جدید (اختیاری)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("نقش مدیر:", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminRole.entries.forEach { r ->
                            FilterChip(
                                selected = role == r,
                                onClick = {
                                    role = r
                                    perms = r.defaultSections
                                },
                                label = { Text(r.labelFa) }
                            )
                        }
                    }
                    if (role != AdminRole.SUPER_ADMIN) {
                        Text("دسترسی اختصاصی بخش‌ها:", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdminSection.sidebarSections.filter { it != AdminSection.LOGOUT }.forEach { sec ->
                                val checked = perms.contains(sec)
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        perms = if (checked) perms - sec else perms + sec
                                    },
                                    label = { Text(sec.titleFa) }
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("حساب مدیر فعال است", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveManager(target?.id, username, displayName, role, perms, password.ifBlank { null }, isActive)
                    showCreate = false
                    editingAdmin = null
                }) { Text("ذخیره مدیر") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false; editingAdmin = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun AdminDatabaseBackupSection(
    health: DatabaseHealthReport?,
    isCheckingHealth: Boolean,
    backups: List<BackupSnapshotEntity>,
    isBusy: Boolean,
    onCheckHealth: () -> Unit,
    onCreateBackup: (String) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onShareBackup: (String, String, String) -> Unit
) {
    var backupTitle by remember { mutableStateOf("") }
    var restoreJson by remember { mutableStateOf("") }
    var confirmRestorePayload by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مدیریت دیتابیس، KV و پشتیبان‌گیری", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "بررسی سلامت جداول Room و Cloudflare KV، گرفتن بکاپ کامل و بازیابی تاییدشده",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(onClick = onCheckHealth, enabled = !isCheckingHealth, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("تست سلامت")
            }
        }

        if (isCheckingHealth) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (health != null) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (health.integrityOk) SuccessGreen.copy(alpha = 0.5f) else CloudflareOrange.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (health.integrityOk) "✅ یکپارچگی دیتابیس و جداول تایید شد" else "⚠️ موارد نیازمند بررسی شناسایی شد",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (health.integrityOk) SuccessGreen else CloudflareOrange,
                        fontWeight = FontWeight.Bold
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniInfoBadge("ربات: ${health.roomBotsCount}")
                        MiniInfoBadge("کاربر: ${health.roomUsersCount}")
                        MiniInfoBadge("قالب: ${health.roomTemplatesCount}")
                        MiniInfoBadge("لاگ: ${health.roomLogsCount}")
                        MiniInfoBadge("KV کلادفلر: ${health.cfKvNamespacesCount}")
                    }
                    health.issues.forEach { issue ->
                        Text("• $issue", style = MaterialTheme.typography.bodySmall, color = CloudflareOrange)
                    }
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تهیه نسخه پشتیبان (Export Backup)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = backupTitle,
                    onValueChange = { backupTitle = it },
                    label = { Text("عنوان نسخه پشتیبان (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onCreateBackup(backupTitle)
                        backupTitle = ""
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_backup_btn")
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("ایجاد بکاپ ایمن سیستم")
                }
            }
        }

        backups.forEach { snap ->
            Card(
                shape = MaterialTheme.shapes.small,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snap.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        MiniInfoBadge("${snap.recordCount} رکورد | ${snap.sizeBytes / 1024 + 1}KB")
                    }
                    Text("ایجاد توسط ${snap.createdBy} در ${fmtTime(snap.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            onShareBackup("${snap.id}.json", snap.payloadJson, "application/json")
                        }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("خروجی فایل")
                        }
                        OutlinedButton(onClick = { confirmRestorePayload = snap.payloadJson }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("بازیابی")
                        }
                        TextButton(onClick = { onDeleteBackup(snap.id) }, colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("بازیابی از فایل JSON پشتیبان", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = restoreJson,
                    onValueChange = { restoreJson = it },
                    label = { Text("متن JSON نسخه پشتیبان (MARGO_BACKUP_V1)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { confirmRestorePayload = restoreJson },
                    enabled = restoreJson.isNotBlank() && !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("اعتبارسنجی و بازیابی پشتیبان")
                }
            }
        }
    }

    confirmRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = { confirmRestorePayload = null },
            title = { Text("تأیید بازیابی اطلاعات") },
            text = { Text("با بازیابی این نسخه، تنظیمات سیستم، قالب‌ها، کاربران و سرویس‌های API مطابق فایل پشتیبان جایگزین و بروزرسانی می‌شوند. ادامه می‌دهید؟") },
            confirmButton = {
                Button(onClick = {
                    onRestoreBackup(payload)
                    confirmRestorePayload = null
                    restoreJson = ""
                }) { Text("تایید و بازیابی") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestorePayload = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun AdminNotificationsSection(
    notifications: List<SystemNotificationEntity>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مرکز اعلان‌های سیستم", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("خوانده‌نشده: ${notifications.count { !it.isRead }} از ${notifications.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(onClick = onMarkAllRead, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("خواندن همه")
            }
        }

        if (notifications.isEmpty()) {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Text("اعلانی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp))
            }
        } else {
            notifications.forEach { n ->
                val sevColor = when (n.severity) {
                    "CRITICAL" -> ErrorRed
                    "WARN" -> CloudflareOrange
                    else -> CyanPrimary
                }
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else sevColor.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, if (n.isRead) MaterialTheme.colorScheme.outline else sevColor.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = sevColor, modifier = Modifier.size(16.dp))
                                Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(fmtTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(n.message, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!n.isRead) {
                                TextButton(onClick = { onMarkRead(n.id) }) { Text("علامت خوانده‌شده") }
                            }
                            TextButton(onClick = { onDeleteNotification(n.id) }, colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)) {
                                Text("حذف")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSecuritySection(
    sessions: List<AdminSessionEntity>,
    onChangePassword: (current: String, next: String) -> Unit,
    onLogoutAllSessions: () -> Unit
) {
    var curPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmRevokeAll by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("کنسول امنیت و نشست‌های فعال", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "احراز هویت PBKDF2-HMAC-SHA256، رمزنگاری توکن‌ها با Android Keystore AES-256-GCM، قفل ۵ خطای ورود و محافظت CSRF فعال هستند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = SuccessGreen)
                    Text("وضعیت استانداردهای امنیتی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SuccessGreen)
                }
                Text("• هش رمز عبور: PBKDF2WithHmacSHA256 (۱۲۰٬۰۰۰ تکرار + Salt تصادفی)", style = MaterialTheme.typography.bodySmall)
                Text("• توکن نشست و CSRF: انقضای ۱۲ ساعته با بررسی در تمام عملیات تغییردهنده", style = MaterialTheme.typography.bodySmall)
                Text("• حفاظت از لاگ‌ها: ماسک خودکار توکن‌های تلگرام، روبیکا و کلادفلر", style = MaterialTheme.typography.bodySmall)
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تغییر رمز عبور حساب فعلی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = curPass,
                    onValueChange = { curPass = it },
                    label = { Text("رمز عبور فعلی") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("رمز عبور جدید (حداقل ۶ کاراکتر)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onChangePassword(curPass, newPass)
                        curPass = ""
                        newPass = ""
                    },
                    enabled = curPass.isNotBlank() && newPass.length >= 6,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.LockReset, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("بروزرسانی امن رمز عبور")
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("نشست‌های فعال (${sessions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { confirmRevokeAll = true }, colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)) {
                        Text("خروج همه نشست‌ها")
                    }
                }
                sessions.forEach { s ->
                    Text(
                        "• نشست ${s.token.take(10)}... | مدیر: ${s.adminId} | انقضا: ${fmtTime(s.expiresAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (confirmRevokeAll) {
        AlertDialog(
            onDismissRequest = { confirmRevokeAll = false },
            title = { Text("ابطال تمامی نشست‌ها") },
            text = { Text("تمام مدیران و همین نشست فعلی بلافاصله خارج خواهند شد و نیاز به ورود مجدد است.") },
            confirmButton = {
                Button(onClick = {
                    confirmRevokeAll = false
                    onLogoutAllSessions()
                }, colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)) { Text("ابطال همه") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevokeAll = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun AdminSystemSettingsSection(
    settings: SystemSettingsEntity?,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSaveSettings: (SystemSettingsEntity) -> Unit
) {
    val base = settings ?: SystemSettingsEntity()
    var systemName by remember(base) { mutableStateOf(base.systemName) }
    var panelTitle by remember(base) { mutableStateOf(base.panelTitle) }
    var version by remember(base) { mutableStateOf(base.systemVersion) }
    var announcement by remember(base) { mutableStateOf(base.publicAnnouncement) }
    var welcomeMsg by remember(base) { mutableStateOf(base.welcomeMessage) }
    var defaultUserLimit by remember(base) { mutableStateOf(base.defaultUserLimit.toString()) }
    var defaultBotLimit by remember(base) { mutableStateOf(base.defaultBotLimit.toString()) }
    var defaultRateLimit by remember(base) { mutableStateOf(base.defaultRateLimitPerMin.toString()) }
    var allowRegistration by remember(base) { mutableStateOf(base.allowRegistration) }
    var maintenanceMode by remember(base) { mutableStateOf(base.maintenanceMode) }
    var autoBackup by remember(base) { mutableStateOf(base.autoBackupEnabled) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("تنظیمات کلان سیستم", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "تنظیم نام پروژه، محدودیت ساخت ربات، حالت تعمیرات (جلوگیری از ساخت ربات جدید) و ظاهر پنل",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, if (maintenanceMode) ErrorRed else MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = systemName, onValueChange = { systemName = it }, label = { Text("نام سیستم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = panelTitle, onValueChange = { panelTitle = it }, label = { Text("عنوان پنل مدیریت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("نسخه سیستم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("اطلاعیه عمومی بالای استودیو") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = welcomeMsg, onValueChange = { welcomeMsg = it }, label = { Text("متن خوش‌آمدگویی") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = defaultBotLimit, onValueChange = { defaultBotLimit = it.filter(Char::isDigit) }, label = { Text("سقف ساخت ربات") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = defaultUserLimit, onValueChange = { defaultUserLimit = it.filter(Char::isDigit) }, label = { Text("سقف کاربر") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = defaultRateLimit, onValueChange = { defaultRateLimit = it.filter(Char::isDigit) }, label = { Text("نرخ API/دقیقه") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("حالت تعمیرات (Maintenance Mode)", style = MaterialTheme.typography.bodyMedium, color = if (maintenanceMode) ErrorRed else MaterialTheme.colorScheme.onSurface)
                    Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it }, modifier = Modifier.testTag("settings_maintenance_switch"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("اجازه ثبت‌نام و پذیرش کاربر جدید", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = allowRegistration, onCheckedChange = { allowRegistration = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("پشتیبان‌گیری دوره‌ای خودکار", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoBackup, onCheckedChange = { autoBackup = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("حالت تاریک / روشن برنامه", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
                }

                Button(
                    onClick = {
                        onSaveSettings(
                            base.copy(
                                systemName = systemName,
                                panelTitle = panelTitle,
                                systemVersion = version,
                                publicAnnouncement = announcement,
                                welcomeMessage = welcomeMsg,
                                defaultUserLimit = defaultUserLimit.toIntOrNull() ?: base.defaultUserLimit,
                                defaultBotLimit = defaultBotLimit.toIntOrNull() ?: base.defaultBotLimit,
                                defaultRateLimitPerMin = defaultRateLimit.toIntOrNull() ?: base.defaultRateLimitPerMin,
                                allowRegistration = allowRegistration,
                                maintenanceMode = maintenanceMode,
                                autoBackupEnabled = autoBackup
                            )
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_system_settings_btn")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("ذخیره تنظیمات کلان سیستم")
                }
            }
        }
    }
}
