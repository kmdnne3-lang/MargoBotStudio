package com.example.ui.screens.manage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.DeployedBotEntity
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotPlatform
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState
import org.json.JSONObject

@Composable
fun BotSettingsEditTab(
    bot: DeployedBotEntity,
    uiState: MargoUiState,
    onVerifyToken: (BotPlatform, String) -> Unit,
    onSaveAndRedeploy: (
        displayName: String,
        platform: BotPlatform,
        telegramToken: String,
        rubikaToken: String,
        adminChatId: String,
        aiApiKey: String,
        extraConfig: Map<String, String>,
        regenerateScript: Boolean
    ) -> Unit
) {
    val template = remember(bot.templateId) { BotTemplateCatalog.findById(bot.templateId) }

    var displayName by remember(bot.id, bot.displayName) { mutableStateOf(bot.displayName) }
    var platform by remember(bot.id, bot.platformName) { mutableStateOf(bot.platform) }
    var telegramToken by remember(bot.id, bot.telegramToken) { mutableStateOf(bot.telegramToken) }
    var rubikaToken by remember(bot.id, bot.rubikaToken) { mutableStateOf(bot.rubikaToken) }
    var adminChatId by remember(bot.id, bot.adminChatId) { mutableStateOf(bot.adminChatId) }
    var aiApiKey by remember(bot.id, bot.aiApiKey) { mutableStateOf(bot.aiApiKey) }
    var regenerateScript by remember(bot.id) { mutableStateOf(bot.templateId != "custom_worker") }

    val extraMap = remember(bot.id, bot.extraConfigJson) {
        mutableStateMapOf<String, String>().apply {
            val parsed = runCatching { JSONObject(bot.extraConfigJson) }.getOrNull()
            template.configFields.forEach { field ->
                val savedVal = parsed?.optString(field.key, "")?.takeIf { it.isNotEmpty() }
                put(field.key, savedVal ?: field.defaultValue)
            }
            parsed?.keys()?.forEach { k ->
                if (!containsKey(k)) {
                    put(k, parsed.optString(k))
                }
            }
        }
    }

    val needsTg = platform == BotPlatform.TELEGRAM || platform == BotPlatform.DUAL
    val needsRubika = platform == BotPlatform.RUBIKA || platform == BotPlatform.DUAL

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("۱. هویت و پلتفرم ربات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("نام نمایشی ربات") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_display_name_input")
                    )

                    Text("پلتفرم فعال:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BotPlatform.entries.forEach { p ->
                            FilterChip(
                                selected = platform == p,
                                onClick = { platform = p },
                                label = { Text(p.labelFa) },
                                modifier = Modifier.testTag("settings_platform_${p.name}")
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("۲. توکن‌ها و دسترسی ادمین", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    if (needsTg) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = telegramToken,
                                onValueChange = { telegramToken = it },
                                label = { Text("Telegram Bot Token") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedButton(
                            onClick = { onVerifyToken(BotPlatform.TELEGRAM, telegramToken) },
                            enabled = !uiState.isCheckingToken && telegramToken.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("بررسی توکن تلگرام (getMe)")
                        }
                    }

                    if (needsRubika) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = rubikaToken,
                                onValueChange = { rubikaToken = it },
                                label = { Text("Rubika Bot Token (v3)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedButton(
                            onClick = { onVerifyToken(BotPlatform.RUBIKA, rubikaToken) },
                            enabled = !uiState.isCheckingToken && rubikaToken.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("بررسی توکن روبیکا (getMe)")
                        }
                    }

                    uiState.tokenCheckStatus?.let { msg ->
                        Surface(
                            color = if (msg.startsWith("✅")) SuccessGreen.copy(alpha = 0.12f) else ErrorRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = adminChatId,
                            onValueChange = { adminChatId = it },
                            label = { Text("Admin Chat ID / User ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (template.usesAiBinding || aiApiKey.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = aiApiKey,
                                onValueChange = { aiApiKey = it },
                                label = { Text("AI API Key (Gemini / OpenAI - Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        if (template.configFields.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("۳. تنظیمات اختصاصی الگو (${template.titleFa})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        template.configFields.forEach { field ->
                            OutlinedTextField(
                                value = extraMap[field.key] ?: "",
                                onValueChange = { extraMap[field.key] = it },
                                label = { Text(field.labelFa) },
                                placeholder = { Text(field.hintFa) },
                                minLines = if (field.isMultiline) 3 else 1,
                                maxLines = if (field.isMultiline) 6 else 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        if (bot.templateId != "custom_worker") {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { regenerateScript = !regenerateScript }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = regenerateScript,
                        onCheckedChange = { regenerateScript = it }
                    )
                    Text(
                        text = "بازتولید و بروزرسانی کد ورکر به آخرین نسخه الگو هنگام ذخیره",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            val canSave = !uiState.isDeploying &&
                displayName.isNotBlank() &&
                (!needsTg || telegramToken.isNotBlank()) &&
                (!needsRubika || rubikaToken.isNotBlank())

            Button(
                onClick = {
                    onSaveAndRedeploy(
                        displayName,
                        platform,
                        telegramToken,
                        rubikaToken,
                        adminChatId,
                        aiApiKey,
                        extraMap.toMap(),
                        regenerateScript
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_bot_settings_btn")
            ) {
                if (uiState.isDeploying) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.size(8.dp))
                Text("ذخیره تغییرات و استقرار مجدد روی کلادفلر")
            }
        }
    }
}
