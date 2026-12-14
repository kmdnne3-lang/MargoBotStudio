package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotCategory
import com.example.domain.model.BotTemplate
import com.example.ui.components.TemplateCard
import com.example.ui.viewmodel.MargoUiState

@Composable
fun BotStudioScreen(
    templates: List<BotTemplate>,
    uiState: MargoUiState,
    onCategoryChange: (BotCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectTemplate: (String) -> Unit,
    modifier: Modifier = Modifier,
    templateConfigs: List<com.example.data.local.TemplateConfigEntity> = emptyList(),
    systemSettings: com.example.data.local.SystemSettingsEntity? = null
) {
    val mergedTemplates = templates.mapNotNull { tpl ->
        val cfg = templateConfigs.firstOrNull { it.templateId == tpl.id }
        if (cfg != null && (!cfg.isEnabled || cfg.isArchived)) {
            null
        } else if (cfg != null) {
            tpl.copy(
                titleFa = cfg.customTitle.ifBlank { tpl.titleFa },
                descriptionFa = cfg.customDescription.ifBlank { tpl.descriptionFa }
            )
        } else {
            tpl
        }
    }

    val filtered = mergedTemplates.filter { tpl ->
        val matchesCategory = uiState.selectedCategory == BotCategory.ALL || tpl.category == uiState.selectedCategory
        val q = uiState.searchQuery.trim()
        val matchesSearch = q.isBlank() ||
            tpl.titleFa.contains(q, ignoreCase = true) ||
            tpl.subtitleFa.contains(q, ignoreCase = true) ||
            tpl.descriptionFa.contains(q, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "استودیو ساخت ربات",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "هر الگو به صورت واقعی روی Cloudflare Workers + KV مستقر شده و همزمان تلگرام و روبیکا را پشتیبانی می‌کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (systemSettings?.maintenanceMode == true) {
                    androidx.compose.material3.Surface(
                        color = com.example.ui.theme.ErrorRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚠️ حالت تعمیرات سیستم فعال است؛ ساخت ربات جدید موقتاً متوقف شده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.ui.theme.ErrorRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (!systemSettings?.publicAnnouncement.isNullOrBlank()) {
                    androidx.compose.material3.Surface(
                        color = com.example.ui.theme.CyanPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "📢 ${systemSettings?.publicAnnouncement}",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.ui.theme.CyanPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("جستجوی ربات (مثلاً چت ناشناس، فروشگاه، هوش مصنوعی...)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "پاک کردن")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_search_input")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(BotCategory.entries) { category ->
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = { onCategoryChange(category) },
                            label = { Text(category.labelFa) },
                            modifier = Modifier.testTag("category_chip_${category.name}")
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("studio_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { tpl ->
                    TemplateCard(
                        template = tpl,
                        onSelect = { onSelectTemplate(tpl.id) }
                    )
                }
            }
        }
    }
}
