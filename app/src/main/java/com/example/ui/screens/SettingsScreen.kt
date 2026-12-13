package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CloudflareCredentials
import com.example.ui.components.LtrCopyableBox
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubikaEmerald
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MargoUiState

@Composable
fun SettingsScreen(
    credentials: CloudflareCredentials,
    uiState: MargoUiState,
    onConnectCloudflare: (token: String, accountId: String, subdomain: String) -> Unit,
    onFetchAccounts: (token: String) -> Unit,
    onDisconnect: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleAutoBridge: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var tokenInput by remember(credentials.apiToken) { mutableStateOf(credentials.apiToken) }
    var accountIdInput by remember(credentials.accountId) { mutableStateOf(credentials.accountId) }
    var subdomainInput by remember(credentials.workersSubdomain) { mutableStateOf(credentials.workersSubdomain) }
    var showToken by remember { mutableStateOf(false) }
    var githubUsername by remember { mutableStateOf("") }

    LaunchedEffect(credentials) {
        if (tokenInput.isBlank() && credentials.apiToken.isNotBlank()) tokenInput = credentials.apiToken
        if (accountIdInput.isBlank() && credentials.accountId.isNotBlank()) accountIdInput = credentials.accountId
        if (subdomainInput.isBlank() && credentials.workersSubdomain.isNotBlank()) subdomainInput = credentials.workersSubdomain
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "اتصال کلادفلر و تنظیمات استودیو",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = CloudflareOrange
                            )
                            Text(
                                text = "احراز هویت Cloudflare API",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = tokenInput,
                                onValueChange = { tokenInput = it },
                                label = { Text("Cloudflare API Token") },
                                placeholder = { Text("Bearer token...") },
                                singleLine = true,
                                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showToken = !showToken }) {
                                        Icon(
                                            imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "نمایش یا مخفی‌سازی توکن"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cf_token_input")
                            )

                            OutlinedTextField(
                                value = accountIdInput,
                                onValueChange = { accountIdInput = it },
                                label = { Text("Account ID (خودکار یا دستی)") },
                                placeholder = { Text("خالی بگذارید تا خودکار شناسایی شود") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cf_account_id_input")
                            )

                            OutlinedTextField(
                                value = subdomainInput,
                                onValueChange = { subdomainInput = it },
                                label = { Text("Workers Subdomain (اختیاری)") },
                                placeholder = { Text("مثلاً my-studio برای my-studio.workers.dev") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cf_subdomain_input")
                            )
                        }

                        if (uiState.cfAccounts.isNotEmpty()) {
                            Text(
                                text = "اکانت‌های یافت‌شده (برای انتخاب لمس کنید):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            uiState.cfAccounts.forEach { acc ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { accountIdInput = acc.id },
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                        Column {
                                            Text(acc.name, style = MaterialTheme.typography.titleSmall)
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    acc.id,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        uiState.cfFeedbackMessage?.let { msg ->
                            Surface(
                                color = if (msg.startsWith("✅")) SuccessGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onConnectCloudflare(tokenInput, accountIdInput, subdomainInput)
                                },
                                enabled = !uiState.isConnectingCf && tokenInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("verify_cf_button")
                            ) {
                                if (uiState.isConnectingCf) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.CloudDone, contentDescription = null)
                                }
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("تأیید و ذخیره")
                            }

                            OutlinedButton(
                                onClick = { onFetchAccounts(tokenInput) },
                                enabled = !uiState.isConnectingCf && tokenInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("یافتن اکانت")
                            }
                        }

                        if (credentials.apiToken.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    tokenInput = ""
                                    accountIdInput = ""
                                    subdomainInput = ""
                                    onDisconnect()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("پاک کردن توکن ذخیره‌شده")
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("حالت شب استودیو (Dark Mode)", style = MaterialTheme.typography.titleSmall)
                                Text("ظاهر تیره مناسب برنامه‌نویسی و مدیریت سرور", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = credentials.darkTheme,
                            onCheckedChange = onToggleTheme,
                            modifier = Modifier.testTag("theme_switch")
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = RubikaEmerald)
                            Column {
                                Text("پل زنده خودکار و دائم روبیکا", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "تمام ربات‌های روبیکا به‌صورت خودکار و مداوم در پس‌زمینه آنلاین می‌مانند و بدون قطعی پاسخ می‌دهند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = credentials.autoRubikaBridge,
                            onCheckedChange = onToggleAutoBridge,
                            modifier = Modifier.testTag("settings_auto_bridge_switch")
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("راهنمای سریع ساخت توکن کلادفلر و ربات روبیکا", style = MaterialTheme.typography.titleMedium)
                        }

                        Text(
                            text = "۱. دریافت توکن کلادفلر:\nوارد dash.cloudflare.com شوید > My Profile > API Tokens > Create Custom Token و این دسترسی‌ها را بدهید:\n• Account -> Workers Scripts: Edit\n• Account -> Workers KV Storage: Edit\n• Account -> Account Settings: Read\n• Account -> Workers AI: Read (اختیاری برای ربات هوش مصنوعی)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "۲. ساخت ربات روبیکا (بدون خطا):\nوارد بات @BotFather در روبیکا شوید، ربات بسازید و توکن را کپی کنید. مارگو طبق مستندات رسمی botapi.rubika.ir/v3 متدهای getMe و updateBotEndpoints (ReceiveUpdate و ReceiveInlineMessage) را خودکار روی کلادفلر ثبت می‌کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "۳. ساخت ربات تلگرام:\nاز @BotFather تلگرام دستور /newbot را بزنید و توکن را در بخش ساخت ربات وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                val cleanUser = githubUsername.trim().ifBlank { "USERNAME" }
                val directApkUrl = "https://github.com/$cleanUser/margo-bot-builder/releases/latest/download/margo-bot-builder-debug.apk"
                val gitCommands = "git init && git add . && git commit -m \"Initial Margo Bot Builder\" && git branch -M main && git remote add origin https://github.com/$cleanUser/margo-bot-builder.git && git push -u origin main"

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RubikaEmerald.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = RubikaEmerald)
                            Text(
                                text = "انتشار گیت‌هاب و لینک دانلود APK",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = "نام کاربری گیت‌هاب خود را وارد کنید تا لینک دانلود مستقیم فایل margo-bot-builder-debug.apk و دستورات ارسال به مخزن margo-bot-builder آماده شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = githubUsername,
                                onValueChange = { githubUsername = it },
                                label = { Text("GitHub Username") },
                                placeholder = { Text("مثلاً ali-dev") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("github_username_input")
                            )
                        }

                        LtrCopyableBox(
                            label = "لینک دانلود مستقیم آخرین APK (پس از Push)",
                            value = directApkUrl,
                            modifier = Modifier.testTag("github_apk_url_box")
                        )

                        LtrCopyableBox(
                            label = "دستور ارسال ZIP به مخزن margo-bot-builder",
                            value = gitCommands
                        )
                    }
                }
            }
        }
    }
}
