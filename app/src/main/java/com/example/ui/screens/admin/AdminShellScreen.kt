package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AdminAccountEntity
import com.example.domain.model.AdminSection
import com.example.ui.screens.admin.templates.TemplateWorkspaceActions
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

@Composable
fun AdminShellScreen(
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onOpenBotManager: (String) -> Unit,
    adminViewModel: AdminViewModel = viewModel()
) {
    val uiState by adminViewModel.uiState.collectAsStateWithLifecycle()
    val bots by adminViewModel.deployedBots.collectAsStateWithLifecycle()
    val templateConfigs by adminViewModel.templateConfigs.collectAsStateWithLifecycle()
    val users by adminViewModel.users.collectAsStateWithLifecycle()
    val admins by adminViewModel.admins.collectAsStateWithLifecycle()
    val sessions by adminViewModel.activeSessions.collectAsStateWithLifecycle()
    val messages by adminViewModel.messages.collectAsStateWithLifecycle()
    val logs by adminViewModel.systemLogs.collectAsStateWithLifecycle()
    val notifications by adminViewModel.notifications.collectAsStateWithLifecycle()
    val audits by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val settings by adminViewModel.systemSettings.collectAsStateWithLifecycle()
    val platforms by adminViewModel.platformConfigs.collectAsStateWithLifecycle()
    val apis by adminViewModel.externalApis.collectAsStateWithLifecycle()
    val backups by adminViewModel.backups.collectAsStateWithLifecycle()
    val snapshots by adminViewModel.snapshots.collectAsStateWithLifecycle()

    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHost.showSnackbar(msg)
            adminViewModel.clearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!uiState.isBootstrapped) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (!uiState.isAuthenticated || uiState.currentAdmin == null) {
                AdminAuthGate(
                    hasAnyAdmin = uiState.hasAnyAdmin,
                    isBusy = uiState.isBusy,
                    feedback = uiState.authFeedback,
                    panelTitle = settings?.panelTitle ?: "پنل مدیریت جامع مارگو",
                    onSetupSuperAdmin = adminViewModel::setupSuperAdmin,
                    onLogin = adminViewModel::login
                )
            } else {
                val currentAdmin = uiState.currentAdmin!!
                val allowedSections = remember(currentAdmin) {
                    AdminSection.sidebarSections.filter { currentAdmin.allowedSections().contains(it) }
                }
                val unreadNotifs = notifications.count { !it.isRead }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWide = maxWidth >= 840.dp
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    val scope = rememberCoroutineScope()

                    val sidebarContent: @Composable () -> Unit = {
                        AdminSidebarContent(
                            admin = currentAdmin,
                            panelTitle = settings?.panelTitle ?: "Margo Admin V1",
                            version = settings?.systemVersion ?: "3.5.0",
                            sections = allowedSections,
                            selectedSection = uiState.selectedSection,
                            unreadNotifs = unreadNotifs,
                            onSelect = { sec ->
                                adminViewModel.selectSection(sec)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    val mainContent: @Composable () -> Unit = {
                        Column(modifier = Modifier.fillMaxSize()) {
                            AdminTopHeader(
                                admin = currentAdmin,
                                selectedSection = uiState.selectedSection,
                                searchQuery = uiState.globalSearch,
                                unreadNotifs = unreadNotifs,
                                darkTheme = darkTheme,
                                showMenuButton = !isWide,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onSearchChange = adminViewModel::setGlobalSearch,
                                onOpenNotifications = { adminViewModel.selectSection(AdminSection.NOTIFICATIONS) },
                                onToggleTheme = onToggleTheme
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                when (uiState.selectedSection) {
                                    AdminSection.DASHBOARD -> AdminDashboardSection(
                                        stats = uiState.dashboardStats,
                                        bots = bots,
                                        series = adminViewModel.chartSeries(uiState.timeRange),
                                        selectedRange = uiState.timeRange,
                                        isSyncing = uiState.isSyncingTelemetry,
                                        recentLogs = logs,
                                        recentAudits = audits,
                                        onRangeChange = adminViewModel::setTimeRange,
                                        onSyncLiveTelemetry = adminViewModel::syncLiveTelemetry
                                    )
                                    AdminSection.TEMPLATES -> {
                                        val workspaceActions = remember(adminViewModel, onOpenBotManager) {
                                            TemplateWorkspaceActions(
                                                onBack = { adminViewModel.openTemplateDedicatedWorkspace(null) },
                                                onReload = { botId -> adminViewModel.reloadCurrentTemplateWorkspace(botId) },
                                                onSaveTemplateConfig = adminViewModel::saveTemplateConfig,
                                                onSaveModuleRecord = adminViewModel::saveTemplateModuleRecord,
                                                onDeleteModuleRecord = adminViewModel::deleteTemplateModuleRecord,
                                                onApplyExtraConfig = adminViewModel::applyTemplateExtraConfig,
                                                onUpdateUser = adminViewModel::updateUserGovernance,
                                                onSendBroadcast = adminViewModel::sendBroadcast,
                                                onAdjustWorldWarPlayer = adminViewModel::adjustWorldWarPlayer,
                                                onAdjustQuizScore = adminViewModel::adjustQuizScore,
                                                onAdjustReferralCount = adminViewModel::adjustReferralCount,
                                                onClearBotKvKey = adminViewModel::clearBotKvKey,
                                                onAddStoreProduct = adminViewModel::addStoreProductForTemplate,
                                                onDeleteStoreProduct = adminViewModel::deleteStoreProductForTemplate,
                                                onUpdateStoreOrderStatus = adminViewModel::updateStoreOrderStatusForTemplate,
                                                onInspectMediaReceipt = adminViewModel::inspectMediaReceipt,
                                                onClearResolvedReceipt = adminViewModel::clearResolvedReceiptUrl,
                                                onReplySupportTicket = adminViewModel::replySupportTicketForTemplate,
                                                onSaveAutoReplyRule = adminViewModel::saveAutoReplyRuleForTemplate,
                                                onSaveAiPlan = adminViewModel::saveAiPlanForTemplate,
                                                onDeleteAiPlan = adminViewModel::deleteAiPlanForTemplate,
                                                onApproveOrRejectAiOrder = adminViewModel::approveOrRejectAiOrderForTemplate,
                                                onGrantAiCredits = adminViewModel::grantAiCreditsForTemplate,
                                                onDeleteUploadedFile = adminViewModel::deleteUploadedFileForTemplate,
                                                onRedeployWorkerCode = adminViewModel::redeployWorkerCodeForTemplate,
                                                onProbeExternalUrl = adminViewModel::probeTemplateExternalUrl,
                                                onCreateTemplateBackup = adminViewModel::createTemplateBackup,
                                                onRestoreTemplateBackup = adminViewModel::restoreTemplateBackup,
                                                onGenerateTemplateReport = adminViewModel::generateTemplateReport,
                                                onShareExport = adminViewModel::shareExportedText,
                                                onToggleBotActive = adminViewModel::toggleBotActive,
                                                onManageBotClick = onOpenBotManager,
                                                onRangeChange = adminViewModel::setTimeRange,
                                                chartSeriesProvider = adminViewModel::chartSeries
                                            )
                                        }
                                        AdminTemplatesSection(
                                            templateConfigs = templateConfigs,
                                            bots = bots,
                                            selectedTemplateId = uiState.selectedTemplateId,
                                            workspace = uiState.templateWorkspace,
                                            isLoadingWorkspace = uiState.isLoadingTemplateWorkspace,
                                            isBusy = uiState.isBusy,
                                            templateReport = uiState.templateReport,
                                            resolvedReceiptUrl = uiState.resolvedReceiptUrl,
                                            searchQuery = uiState.globalSearch,
                                            workspaceActions = workspaceActions,
                                            onOpenWorkspace = { tid -> adminViewModel.openTemplateDedicatedWorkspace(tid) },
                                            onSaveTemplateConfig = adminViewModel::saveTemplateConfig
                                        )
                                    }
                                    AdminSection.BOTS -> AdminBotsSection(
                                        bots = bots,
                                        logs = logs,
                                        users = users,
                                        searchQuery = uiState.globalSearch,
                                        isBusy = uiState.isBusy,
                                        onToggleBotActive = adminViewModel::toggleBotActive,
                                        onRestartBot = adminViewModel::restartBot,
                                        onDeleteBot = adminViewModel::deleteBot,
                                        onOpenBotManager = onOpenBotManager
                                    )
                                    AdminSection.USERS -> AdminUsersAndSubscriptionsSection(
                                        users = users,
                                        bots = bots,
                                        searchQuery = uiState.globalSearch,
                                        initialSubFilter = false,
                                        onUpdateUser = adminViewModel::updateUserGovernance,
                                        onSyncRealUsers = adminViewModel::syncRealUsersFromBots,
                                        isSyncing = uiState.isBusy
                                    )
                                    AdminSection.SUBSCRIPTIONS -> AdminUsersAndSubscriptionsSection(
                                        users = users,
                                        bots = bots,
                                        searchQuery = uiState.globalSearch,
                                        initialSubFilter = true,
                                        onUpdateUser = adminViewModel::updateUserGovernance,
                                        onSyncRealUsers = adminViewModel::syncRealUsersFromBots,
                                        isSyncing = uiState.isBusy
                                    )
                                    AdminSection.FINANCIAL -> AdminFinancialSection(
                                        records = uiState.financialRecords,
                                        isLoading = uiState.isLoadingFinancials,
                                        onRefresh = adminViewModel::loadFinancialRecords,
                                        onReviewDecision = adminViewModel::reviewFinancialRecord
                                    )
                                    AdminSection.MESSAGES -> AdminMessagingSection(
                                        users = users,
                                        messages = messages,
                                        isBusy = uiState.isBusy,
                                        onSendMessage = adminViewModel::sendBroadcast
                                    )
                                    AdminSection.TELEGRAM -> AdminPlatformDedicatedSection(
                                        platformName = "TELEGRAM",
                                        config = platforms.firstOrNull { it.platformName == "TELEGRAM" },
                                        bots = bots,
                                        isBusy = uiState.isBusy,
                                        onProbe = adminViewModel::probePlatform,
                                        onSaveConfig = adminViewModel::savePlatformConfig
                                    )
                                    AdminSection.RUBIKA -> AdminPlatformDedicatedSection(
                                        platformName = "RUBIKA",
                                        config = platforms.firstOrNull { it.platformName == "RUBIKA" },
                                        bots = bots,
                                        isBusy = uiState.isBusy,
                                        onProbe = adminViewModel::probePlatform,
                                        onSaveConfig = adminViewModel::savePlatformConfig
                                    )
                                    AdminSection.APIS -> AdminExternalApisSection(
                                        apis = apis,
                                        isBusy = uiState.isBusy,
                                        onSaveApi = adminViewModel::saveExternalApi,
                                        onTestApi = adminViewModel::testExternalApi,
                                        onDeleteApi = adminViewModel::deleteExternalApi
                                    )
                                    AdminSection.MONITORING -> AdminMonitoringSection(
                                        stats = uiState.dashboardStats,
                                        bots = bots,
                                        logs = logs,
                                        isSyncing = uiState.isSyncingTelemetry,
                                        onSyncTelemetry = adminViewModel::syncLiveTelemetry,
                                        onOpenBotManager = onOpenBotManager
                                    )
                                    AdminSection.REPORTS -> AdminReportsSection(
                                        selectedType = uiState.selectedReportType,
                                        report = uiState.currentReport,
                                        isBusy = uiState.isBusy,
                                        onSelectType = adminViewModel::generateReport,
                                        onShareExport = adminViewModel::shareExportedText
                                    )
                                    AdminSection.LOGS -> AdminLogsSection(
                                        logs = logs,
                                        searchQuery = uiState.globalSearch,
                                        onPurgeLogs = adminViewModel::purgeLogs,
                                        onExportLogsCsv = { csv -> adminViewModel.shareExportedText("margo_system_logs.csv", csv, "text/csv") },
                                        onExportLogsJson = { json -> adminViewModel.shareExportedText("margo_system_logs.json", json, "application/json") }
                                    )
                                    AdminSection.ADMINS -> AdminManagersSection(
                                        admins = admins,
                                        audits = audits,
                                        currentAdminId = currentAdmin.id,
                                        onSaveManager = adminViewModel::saveManager,
                                        onDeleteManager = adminViewModel::deleteManager
                                    )
                                    AdminSection.DATABASE -> AdminDatabaseBackupSection(
                                        health = uiState.databaseHealth,
                                        isCheckingHealth = uiState.isCheckingDbHealth,
                                        backups = backups,
                                        isBusy = uiState.isBusy,
                                        onCheckHealth = adminViewModel::checkDatabaseHealth,
                                        onCreateBackup = adminViewModel::createBackup,
                                        onRestoreBackup = adminViewModel::restoreBackup,
                                        onDeleteBackup = adminViewModel::deleteBackup,
                                        onShareBackup = adminViewModel::shareExportedText
                                    )
                                    AdminSection.NOTIFICATIONS -> AdminNotificationsSection(
                                        notifications = notifications,
                                        onMarkRead = adminViewModel::markNotificationRead,
                                        onMarkAllRead = adminViewModel::markAllNotificationsRead,
                                        onDeleteNotification = adminViewModel::deleteNotification
                                    )
                                    AdminSection.SECURITY -> AdminSecuritySection(
                                        sessions = sessions,
                                        onChangePassword = adminViewModel::changeOwnPassword,
                                        onLogoutAllSessions = adminViewModel::logoutAllSessions
                                    )
                                    AdminSection.SETTINGS -> AdminSystemSettingsSection(
                                        settings = settings,
                                        darkTheme = darkTheme,
                                        onToggleTheme = onToggleTheme,
                                        onSaveSettings = adminViewModel::saveSettings
                                    )
                                    AdminSection.LOGOUT -> Unit
                                }
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }

                    if (isWide) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.width(268.dp).fillMaxHeight()
                            ) {
                                sidebarContent()
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                mainContent()
                            }
                        }
                    } else {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            drawerContent = {
                                ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                                    sidebarContent()
                                }
                            },
                            content = mainContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAuthGate(
    hasAnyAdmin: Boolean,
    isBusy: Boolean,
    feedback: String?,
    panelTitle: String,
    onSetupSuperAdmin: (username: String, displayName: String, password: String) -> Unit,
    onLogin: (username: String, password: String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = CyanPrimary.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = CyanPrimary, modifier = Modifier.padding(10.dp).size(26.dp))
                    }
                    Column {
                        Text(panelTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (hasAnyAdmin) "ورود امن به مرکز فرماندهی سیستم" else "راه‌اندازی اولیه حساب مدیر کل (Super Admin)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!feedback.isNullOrBlank()) {
                    Surface(color = ErrorRed.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(feedback, color = ErrorRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("نام کاربری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_auth_username")
                )

                if (!hasAnyAdmin) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("نام نمایشی مدیر کل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_auth_displayname")
                    )
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("رمز عبور") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_auth_password")
                )

                Button(
                    onClick = {
                        if (hasAnyAdmin) onLogin(username, password)
                        else onSetupSuperAdmin(username, displayName, password)
                    },
                    enabled = !isBusy && username.isNotBlank() && password.length >= 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_auth_submit_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (hasAnyAdmin) "ورود امن به پنل" else "ایجاد مدیر کل و ورود")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSidebarContent(
    admin: AdminAccountEntity,
    panelTitle: String,
    version: String,
    sections: List<AdminSection>,
    selectedSection: AdminSection,
    unreadNotifs: Int,
    onSelect: (AdminSection) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp, horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(panelTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CyanPrimary)
            Text("${admin.displayName} • ${admin.role.labelFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("نسخه $version", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

        sections.forEach { sec ->
            val icon = sectionIcon(sec)
            NavigationDrawerItem(
                selected = selectedSection == sec,
                onClick = { onSelect(sec) },
                icon = {
                    if (sec == AdminSection.NOTIFICATIONS && unreadNotifs > 0) {
                        BadgedBox(badge = { Badge { Text(unreadNotifs.toString()) } }) {
                            Icon(icon, contentDescription = sec.titleFa)
                        }
                    } else {
                        Icon(icon, contentDescription = sec.titleFa, tint = if (sec == AdminSection.LOGOUT) ErrorRed else MaterialTheme.colorScheme.onSurface)
                    }
                },
                label = { Text(sec.titleFa, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("admin_nav_${sec.name}")
            )
        }
    }
}

@Composable
private fun AdminTopHeader(
    admin: AdminAccountEntity,
    selectedSection: AdminSection,
    searchQuery: String,
    unreadNotifs: Int,
    darkTheme: Boolean,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleTheme: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                if (showMenuButton) {
                    IconButton(onClick = onMenuClick, modifier = Modifier.testTag("admin_drawer_menu_btn")) {
                        Icon(Icons.Rounded.Menu, contentDescription = "منوی مدیریت")
                    }
                }
                Column {
                    Text(selectedSection.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${admin.displayName} (${admin.role.labelFa})", style = MaterialTheme.typography.labelSmall, color = CyanPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("admin_header_notif_btn")) {
                    BadgedBox(badge = { if (unreadNotifs > 0) Badge { Text(unreadNotifs.toString()) } }) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "اعلان‌ها")
                    }
                }
                IconButton(onClick = { onToggleTheme(!darkTheme) }) {
                    Icon(if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, contentDescription = "تغییر تم")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("جستجوی سراسری در قالب‌ها، ربات‌ها، کاربران و لاگ‌ها...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "پاک کردن")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("admin_global_search")
        )
    }
}

private fun sectionIcon(sec: AdminSection): ImageVector = when (sec) {
    AdminSection.DASHBOARD -> Icons.Rounded.Dashboard
    AdminSection.TEMPLATES -> Icons.Rounded.Hub
    AdminSection.BOTS -> Icons.Rounded.SmartToy
    AdminSection.USERS -> Icons.Rounded.Group
    AdminSection.SUBSCRIPTIONS -> Icons.Rounded.CardMembership
    AdminSection.FINANCIAL -> Icons.Rounded.Payments
    AdminSection.MESSAGES -> Icons.Rounded.Forum
    AdminSection.TELEGRAM -> Icons.Rounded.Send
    AdminSection.RUBIKA -> Icons.Rounded.Forum
    AdminSection.APIS -> Icons.Rounded.Api
    AdminSection.MONITORING -> Icons.Rounded.MonitorHeart
    AdminSection.REPORTS -> Icons.Rounded.Assessment
    AdminSection.LOGS -> Icons.Rounded.ReceiptLong
    AdminSection.ADMINS -> Icons.Rounded.AdminPanelSettings
    AdminSection.DATABASE -> Icons.Rounded.Backup
    AdminSection.NOTIFICATIONS -> Icons.Rounded.Notifications
    AdminSection.SECURITY -> Icons.Rounded.Security
    AdminSection.SETTINGS -> Icons.Rounded.Settings
    AdminSection.LOGOUT -> Icons.AutoMirrored.Rounded.Logout
}
