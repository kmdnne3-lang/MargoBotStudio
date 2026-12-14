package com.example.ui.screens.admin.templates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ToggleOff
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.local.TemplateConfigEntity
import com.example.data.local.TemplateModuleRecordEntity
import com.example.domain.model.BotPlatform
import com.example.domain.model.ReportType
import com.example.domain.model.TimeRangeFilter
import com.example.domain.model.TimeSeriesPoint
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import org.json.JSONObject

data class TemplateWorkspaceActions(
    val onBack: () -> Unit,
    val onReload: (targetBotId: String?) -> Unit,
    val onSaveTemplateConfig: (TemplateConfigEntity) -> Unit,
    val onSaveModuleRecord: (
        templateId: String,
        botId: String,
        existingId: String?,
        recordType: String,
        title: String,
        subtitle: String,
        payloadJson: String,
        isEnabled: Boolean
    ) -> Unit,
    val onDeleteModuleRecord: (templateId: String, recordId: String) -> Unit,
    val onApplyExtraConfig: (templateId: String, targetBotId: String?, updates: Map<String, String>) -> Unit,
    val onUpdateUser: (
        userId: String,
        isBanned: Boolean,
        maxBotsLimit: Int,
        maxDailyRequests: Int,
        roleLabel: String,
        subscriptionPlan: String,
        durationDays: Int
    ) -> Unit,
    val onSendBroadcast: (targetType: String, selectedUserIds: List<String>, platform: BotPlatform, title: String, body: String) -> Unit,
    val onAdjustWorldWarPlayer: (bot: DeployedBotEntity, userId: String, coinsDelta: Long, oilDelta: Long, steelDelta: Long, ban: Boolean) -> Unit,
    val onAdjustQuizScore: (bot: DeployedBotEntity, userId: String, delta: Int, reason: String) -> Unit,
    val onAdjustReferralCount: (bot: DeployedBotEntity, referrerId: String, delta: Int, reason: String) -> Unit,
    val onClearBotKvKey: (templateId: String, bot: DeployedBotEntity, kvKey: String) -> Unit,
    val onAddStoreProduct: (bot: DeployedBotEntity, name: String, price: String, desc: String) -> Unit,
    val onDeleteStoreProduct: (bot: DeployedBotEntity, productId: String) -> Unit,
    val onUpdateStoreOrderStatus: (bot: DeployedBotEntity, orderId: String, nextStatus: String) -> Unit,
    val onInspectMediaReceipt: (bot: DeployedBotEntity, platform: String, fileId: String) -> Unit,
    val onClearResolvedReceipt: () -> Unit,
    val onReplySupportTicket: (bot: DeployedBotEntity, ticketId: String, reply: String) -> Unit,
    val onSaveAutoReplyRule: (bot: DeployedBotEntity, keyword: String, replyText: String, remove: Boolean) -> Unit,
    val onSaveAiPlan: (bot: DeployedBotEntity, name: String, price: String, credits: Int, days: Int, unlimited: Boolean) -> Unit,
    val onDeleteAiPlan: (bot: DeployedBotEntity, planId: String) -> Unit,
    val onApproveOrRejectAiOrder: (bot: DeployedBotEntity, orderId: String, approve: Boolean) -> Unit,
    val onGrantAiCredits: (bot: DeployedBotEntity, userId: String, credits: Int, days: Int, unlimited: Boolean) -> Unit,
    val onDeleteUploadedFile: (bot: DeployedBotEntity, code: String) -> Unit,
    val onRedeployWorkerCode: (bot: DeployedBotEntity, newScript: String) -> Unit,
    val onProbeExternalUrl: (url: String) -> Unit,
    val onCreateTemplateBackup: (templateId: String, versionLabel: String) -> Unit,
    val onRestoreTemplateBackup: (templateId: String, backupId: String) -> Unit,
    val onGenerateTemplateReport: (ReportType) -> Unit,
    val onShareExport: (fileName: String, content: String, mimeType: String) -> Unit,
    val onToggleBotActive: (bot: DeployedBotEntity, active: Boolean) -> Unit,
    val onManageBotClick: (String) -> Unit,
    val onRangeChange: (TimeRangeFilter) -> Unit,
    val chartSeriesProvider: (TimeRangeFilter) -> List<TimeSeriesPoint>
)

@Composable
fun WorkspaceSectionCard(
    title: String,
    subtitle: String? = null,
    accent: Color = CyanPrimary,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            content()
        }
    }
}

@Composable
fun WorkspaceStatTile(
    label: String,
    value: String,
    accent: Color = CyanPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun BotTargetPickerRow(
    bots: List<DeployedBotEntity>,
    selectedBot: DeployedBotEntity?,
    onSelect: (DeployedBotEntity) -> Unit
) {
    if (bots.isEmpty()) {
        Surface(color = ErrorRed.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                "هنوز رباتی با این قالب مستقر نشده است؛ ابتدا از بخش ساخت ربات یک ربات مستقر کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = ErrorRed,
                modifier = Modifier.padding(10.dp)
            )
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        bots.forEach { b ->
            FilterChip(
                selected = selectedBot?.id == b.id,
                onClick = { onSelect(b) },
                label = { Text("${b.displayName} (${b.platform.labelFa})") }
            )
        }
    }
}

@Composable
fun ExtraConfigFormCard(
    title: String,
    templateId: String,
    selectedBot: DeployedBotEntity?,
    fields: List<Triple<String, String, String>>, // key, labelFa, defaultValue
    isBusy: Boolean,
    onApply: (Map<String, String>) -> Unit
) {
    val parsed = remember(selectedBot?.id, selectedBot?.extraConfigJson) {
        runCatching { JSONObject(selectedBot?.extraConfigJson?.ifBlank { "{}" } ?: "{}") }.getOrDefault(JSONObject())
    }
    val values = remember(selectedBot?.id, templateId, fields) {
        mutableStateMapOf<String, String>().apply {
            fields.forEach { (key, _, def) ->
                put(key, parsed.optString(key, def).ifBlank { def })
            }
        }
    }

    WorkspaceSectionCard(
        title = title,
        subtitle = selectedBot?.let { "اعمال مستقیم روی ربات: ${it.displayName} (Cloudflare Worker / KV)" }
            ?: "اعمال روی همه ربات‌های این قالب در Cloudflare Worker",
        accent = AmberSecondary,
        icon = Icons.Rounded.Save
    ) {
        fields.forEach { (key, label, _) ->
            val isLtrKey = key.contains("URL", true) || key.contains("API", true) ||
                key.contains("CHANNEL", true) || key.contains("MODEL", true) ||
                key.contains("PROVIDER", true) || key.contains("COOLDOWN", true) ||
                key.contains("COINS", true) || key.contains("QUOTA", true) ||
                key.contains("FALLBACK", true) || key.contains("USERNAME", true)
            if (isLtrKey) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = values[key].orEmpty(),
                        onValueChange = { values[key] = it },
                        label = { Text("$label ($key)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("extra_${templateId}_$key")
                    )
                }
            } else {
                OutlinedTextField(
                    value = values[key].orEmpty(),
                    onValueChange = { values[key] = it },
                    label = { Text(label) },
                    minLines = if (key.contains("PROMPT") || key.contains("WELCOME") || key.contains("INFO")) 2 else 1,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("extra_${templateId}_$key")
                )
            }
        }
        Button(
            onClick = { onApply(values.toMap()) },
            enabled = !isBusy,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("apply_extra_$templateId")
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text("ذخیره و اعمال زنده روی ربات‌های قالب")
        }
    }
}

@Composable
fun ModuleRecordsCrudCard(
    title: String,
    subtitle: String,
    templateId: String,
    botId: String,
    recordType: String,
    records: List<TemplateModuleRecordEntity>,
    titleLabel: String,
    subtitleLabel: String,
    payloadLabel: String = "جزئیات / JSON تکمیلی",
    actions: TemplateWorkspaceActions
) {
    var newTitle by remember { mutableStateOf("") }
    var newSub by remember { mutableStateOf("") }
    var newPayload by remember { mutableStateOf("") }
    val filtered = records.filter { it.recordType == recordType }

    WorkspaceSectionCard(
        title = "$title (${filtered.size})",
        subtitle = subtitle,
        accent = CyanPrimary,
        icon = Icons.Rounded.Add
    ) {
        OutlinedTextField(
            value = newTitle,
            onValueChange = { newTitle = it },
            label = { Text(titleLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mod_title_${templateId}_$recordType")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newSub,
                onValueChange = { newSub = it },
                label = { Text(subtitleLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = newPayload,
                onValueChange = { newPayload = it },
                label = { Text(payloadLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Button(
            onClick = {
                val safePayload = newPayload.trim().let {
                    if (it.startsWith("{")) it else JSONObject().put("value", it).toString()
                }
                actions.onSaveModuleRecord(templateId, botId, null, recordType, newTitle.trim(), newSub.trim(), safePayload, true)
                newTitle = ""
                newSub = ""
                newPayload = ""
            },
            enabled = newTitle.isNotBlank(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("mod_add_${templateId}_$recordType")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text("ثبت مورد جدید در فضای مستقل قالب")
        }

        if (filtered.isEmpty()) {
            Text("موردی در این بخش ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            filtered.forEach { rec ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rec.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (rec.subtitle.isNotBlank()) {
                                Text(rec.subtitle, style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                            }
                            if (rec.payloadJson.isNotBlank() && rec.payloadJson != "{}") {
                                Text(
                                    rec.payloadJson,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    actions.onSaveModuleRecord(
                                        templateId, rec.botId, rec.id, rec.recordType,
                                        rec.title, rec.subtitle, rec.payloadJson, !rec.isEnabled
                                    )
                                }
                            ) {
                                Icon(
                                    if (rec.isEnabled) Icons.Rounded.ToggleOn else Icons.Rounded.ToggleOff,
                                    contentDescription = if (rec.isEnabled) "فعال" else "غیرفعال",
                                    tint = if (rec.isEnabled) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { actions.onDeleteModuleRecord(templateId, rec.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
