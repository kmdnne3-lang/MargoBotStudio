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
import com.example.domain.model.GeneratedReport
import com.example.domain.model.TemplateRegistry
import com.example.domain.model.TemplateWorkspaceSnapshot
import com.example.ui.components.templateIconFor
import com.example.ui.screens.admin.templates.TemplateWorkspaceActions
import com.example.ui.screens.admin.templates.TemplateWorkspaceShell
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.CloudflareOrange

@Composable
fun AdminTemplatesSection(
    templateConfigs: List<TemplateConfigEntity>,
    bots: List<DeployedBotEntity>,
    selectedTemplateId: String?,
    workspace: TemplateWorkspaceSnapshot?,
    isLoadingWorkspace: Boolean,
    isBusy: Boolean,
    templateReport: GeneratedReport?,
    resolvedReceiptUrl: String?,
    searchQuery: String,
    workspaceActions: TemplateWorkspaceActions,
    onOpenWorkspace: (String?) -> Unit,
    onSaveTemplateConfig: (TemplateConfigEntity) -> Unit
) {
    if (selectedTemplateId != null) {
        TemplateWorkspaceShell(
            templateId = selectedTemplateId,
            snapshot = workspace,
            isLoading = isLoadingWorkspace,
            isBusy = isBusy,
            report = templateReport,
            resolvedReceiptUrl = resolvedReceiptUrl,
            actions = workspaceActions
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
                        val spec = TemplateRegistry.specFor(tpl.id)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Template ${spec.number.toString().padStart(2, '0')} • ${cfg.customTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${spec.managerTitleEn} • نسخه ${cfg.version} • ${runCatching { BotCategory.valueOf(cfg.categoryName).labelFa }.getOrDefault(tpl.category.labelFa)}",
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

