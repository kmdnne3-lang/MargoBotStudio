package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.data.local.CloudflareCredentials
import com.example.data.repository.BotRepository
import com.example.data.repository.DeployBotRequest
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.BotPlatform
import com.example.ui.components.DeploymentOutcomeDialog
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotDeployScreen(
    templateId: String,
    credentials: CloudflareCredentials,
    uiState: MargoUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onVerifyToken: (BotPlatform, String) -> Unit,
    onDeploy: (DeployBotRequest) -> Unit,
    onClearOutcome: () -> Unit,
    onManageBot: (String) -> Unit,
    modifier: Modifier = Modifier,
    templateConfig: com.example.data.local.TemplateConfigEntity? = null,
    systemSettings: com.example.data.local.SystemSettingsEntity? = null
) {
    val template = remember(templateId) { BotTemplateCatalog.findById(templateId) }
    val blockedByAdmin = (systemSettings?.maintenanceMode == true) || (templateConfig != null && (!templateConfig.isEnabled || templateConfig.isArchived))
    var selectedPlatform by remember { mutableStateOf(BotPlatform.RUBIKA) }
    var displayName by remember(templateId) { mutableStateOf(template.titleFa) }
    var workerName by remember(templateId) {
        mutableStateOf(
            BotRepository.sanitizeWorkerName(
                "margo-${template.id.replace("_", "-")}-${(100..999).random()}"
            )
        )
    }
    var telegramToken by remember { mutableStateOf("") }
    var rubikaToken by remember { mutableStateOf("") }
    var adminChatId by remember { mutableStateOf("") }
    var aiApiKey by remember { mutableStateOf("") }

    val extraConfigState = remember(templateId) {
        mutableStateMapOf<String, String>().apply {
            template.configFields.forEach { field -> put(field.key, field.defaultValue) }
        }
    }

    var showCodeEditor by remember { mutableStateOf(template.id == "custom_worker") }
    var customScript by remember(templateId) {
        mutableStateOf(BotTemplateCatalog.generateEditableHandler(template.id))
    }

    val needsTg = selectedPlatform == BotPlatform.TELEGRAM || selectedPlatform == BotPlatform.DUAL
    val needsRubika = selectedPlatform == BotPlatform.RUBIKA || selectedPlatform == BotPlatform.DUAL
    val cfReady = credentials.isVerified && credentials.apiToken.isNotBlank() && credentials.accountId.isNotBlank()

    uiState.lastDeployOutcome?.let { outcome ->
        DeploymentOutcomeDialog(
            outcome = outcome,
            onDismiss = onClearOutcome,
            onManageBot = { botId ->
                onClearOutcome()
                onManageBot(botId)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("پیکربندی و ساخت ربات", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("deploy_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("deploy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (blockedByAdmin) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.ErrorRed.copy(alpha = 0.14f)),
                            border = BorderStroke(1.dp, com.example.ui.theme.ErrorRed)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = com.example.ui.theme.ErrorRed)
                                Text(
                                    text = if (systemSettings?.maintenanceMode == true) {
                                        "حالت تعمیرات سیستم فعال است؛ استقرار ربات جدید موقتاً متوقف شده است."
                                    } else {
                                        "این قالب توسط مدیر سیستم غیرفعال یا آرشیو شده است."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.ErrorRed
                                )
                            }
                        }
                    }
                }

                if (!cfReady) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = CloudflareOrange.copy(alpha = 0.14f)),
                            border = BorderStroke(1.dp, CloudflareOrange)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = CloudflareOrange)
                                    Text(
                                        text = "ابتدا توکن کلادفلر خود را در تنظیمات متصل کنید تا استقرار ابری فعال شود.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                OutlinedButton(onClick = onOpenSettings) {
                                    Text("تنظیمات")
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
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(template.titleFa, style = MaterialTheme.typography.titleMedium)
                            Text(
                                template.descriptionFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("۱. انتخاب پلتفرم ربات", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BotPlatform.entries.forEach { platform ->
                                    FilterChip(
                                        selected = selectedPlatform == platform,
                                        onClick = { selectedPlatform = platform },
                                        label = { Text(platform.labelFa) },
                                        modifier = Modifier.testTag("platform_chip_${platform.name}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("نام نمایشی ربات در پنل") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = workerName,
                                    onValueChange = { workerName = it.lowercase() },
                                    label = { Text("Cloudflare Worker Name (a-z, 0-9, -)") },
                                    supportingText = {
                                        val sub = credentials.workersSubdomain.ifBlank { "your-sub" }
                                        Text("https://${BotRepository.sanitizeWorkerName(workerName)}.$sub.workers.dev")
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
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
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("۲. توکن‌های ربات", style = MaterialTheme.typography.titleMedium)

                            if (needsRubika) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = rubikaToken,
                                        onValueChange = { rubikaToken = it },
                                        label = { Text("Rubika Bot Token (از @BotFather روبیکا)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("rubika_token_input")
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onVerifyToken(BotPlatform.RUBIKA, rubikaToken) },
                                    enabled = !uiState.isCheckingToken && rubikaToken.isNotBlank(),
                                    modifier = Modifier.testTag("test_rubika_token_btn")
                                ) {
                                    Text("تست زنده توکن روبیکا (getMe)")
                                }
                            }

                            if (needsTg) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = telegramToken,
                                        onValueChange = { telegramToken = it },
                                        label = { Text("Telegram Bot Token (از @BotFather تلگرام)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("telegram_token_input")
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onVerifyToken(BotPlatform.TELEGRAM, telegramToken) },
                                    enabled = !uiState.isCheckingToken && telegramToken.isNotBlank(),
                                    modifier = Modifier.testTag("test_telegram_token_btn")
                                ) {
                                    Text("تست زنده توکن تلگرام (getMe)")
                                }
                            }

                            uiState.tokenCheckStatus?.let { status ->
                                Surface(
                                    color = if (status.startsWith("✅")) SuccessGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (status.startsWith("✅")) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                        }
                                        Text(status, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = adminChatId,
                                    onValueChange = { adminChatId = it },
                                    label = { Text("Admin Chat / User ID (برای دریافت سفارش، تیکت و پنل ادمین)") },
                                    placeholder = { Text("مثلاً 123456789 یا b0QF...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (template.usesAiBinding) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = aiApiKey,
                                        onValueChange = { aiApiKey = it },
                                        label = { Text("AI API Key (اختیاری — برای Gemini یا OpenAI)") },
                                        supportingText = { Text("اگر از سرویس Workers AI کلادفلر (cf) استفاده می‌کنید، این فیلد می‌تواند خالی بماند.") },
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
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("۳. تنظیمات اختصاصی الگو", style = MaterialTheme.typography.titleMedium)
                                template.configFields.forEach { field ->
                                    OutlinedTextField(
                                        value = extraConfigState[field.key] ?: "",
                                        onValueChange = { extraConfigState[field.key] = it },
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

                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("کد JavaScript ورکر کلادفلر", style = MaterialTheme.typography.titleSmall)
                                }
                                IconButton(onClick = { showCodeEditor = !showCodeEditor }) {
                                    Icon(
                                        imageVector = if (showCodeEditor) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "باز و بسته کردن کد"
                                    )
                                }
                            }
                            AnimatedVisibility(visible = showCodeEditor) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "هسته ارتباطی تلگرام، روبیکا و KV مارگو هنگام آپلود به صورت خودکار به کد شما متصل می‌شود.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                customScript = BotTemplateCatalog.generateEditableHandler(template.id)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("reset_custom_script_btn")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("بازنشانی کد", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        OutlinedTextField(
                                            value = customScript,
                                            onValueChange = { customScript = it },
                                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            minLines = 10,
                                            maxLines = 22,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("custom_script_editor")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val canDeploy = cfReady &&
                        !blockedByAdmin &&
                        !uiState.isDeploying &&
                        (!needsTg || telegramToken.isNotBlank()) &&
                        (!needsRubika || rubikaToken.isNotBlank())

                    Button(
                        onClick = {
                            onDeploy(
                                DeployBotRequest(
                                    displayName = displayName,
                                    workerName = workerName,
                                    platform = selectedPlatform,
                                    templateId = template.id,
                                    telegramToken = telegramToken,
                                    rubikaToken = rubikaToken,
                                    adminChatId = adminChatId,
                                    aiApiKey = aiApiKey,
                                    extraConfig = extraConfigState.toMap(),
                                    customWorkerScript = customScript
                                )
                            )
                        },
                        enabled = canDeploy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("deploy_bot_button")
                    ) {
                        if (uiState.isDeploying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text("در حال استقرار روی کلادفلر و ثبت وب‌هوک...")
                        } else {
                            Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("استقرار واقعی روی کلادفلر و اتصال ربات", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
