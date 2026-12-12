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
    modifier: Modifier = Modifier
) {
    val filtered = templates.filter { tpl ->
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
