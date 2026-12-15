package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.BotDeployScreen
import com.example.ui.screens.BotDetailManageScreen
import com.example.ui.screens.BotStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MyBotsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MargoTheme
import com.example.ui.viewmodel.MargoViewModel

object MargoRoutes {
    const val DASHBOARD = "dashboard"
    const val STUDIO = "studio"
    const val MY_BOTS = "my_bots"
    const val ADMIN = "admin"
    const val SETTINGS = "settings"
    const val DEPLOY = "deploy/{templateId}"
    const val MANAGE_BOT = "manage/{botId}?tab={tab}"

    fun deployRoute(templateId: String) = "deploy/$templateId"
    fun manageRoute(botId: String, tab: Int = 0) = "manage/$botId?tab=$tab"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MargoApp()
        }
    }
}

@Composable
fun MargoApp(viewModel: MargoViewModel = viewModel()) {
    val context = LocalContext.current
    val credentials by viewModel.credentials.collectAsStateWithLifecycle()
    val deployedBots by viewModel.deployedBots.collectAsStateWithLifecycle()
    val templateConfigs by viewModel.templateConfigs.collectAsStateWithLifecycle()
    val systemSettings by viewModel.systemSettings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val hasActiveRubikaBot = remember(deployedBots) {
        deployedBots.any { it.rubikaToken.isNotBlank() && it.isActive }
    }

    LaunchedEffect(credentials.autoRubikaBridge, hasActiveRubikaBot) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            credentials.autoRubikaBridge &&
            hasActiveRubikaBot &&
            !askedNotificationPermission
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    MargoTheme(darkTheme = credentials.darkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route

            val topNavItems = remember {
                listOf(
                    TopNavItem(MargoRoutes.DASHBOARD, "داشبورد", Icons.Rounded.Dashboard, "nav_dashboard"),
                    TopNavItem(MargoRoutes.STUDIO, "ساخت ربات", Icons.Rounded.AddBox, "nav_studio"),
                    TopNavItem(MargoRoutes.MY_BOTS, "ربات‌ها", Icons.Rounded.SmartToy, "nav_my_bots"),
                    TopNavItem(MargoRoutes.ADMIN, "مدیریت", Icons.Rounded.AdminPanelSettings, "nav_admin"),
                    TopNavItem(MargoRoutes.SETTINGS, "تنظیمات", Icons.Rounded.Settings, "nav_settings")
                )
            }
            val showTopNavChrome = currentRoute in topNavItems.map { it.route }

            val navigateTopLevel: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showTopNavChrome && !useNavRail) {
                            NavigationBar {
                                topNavItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = { navigateTopLevel(item.route) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showTopNavChrome && useNavRail) {
                            NavigationRail {
                                topNavItems.forEach { item ->
                                    NavigationRailItem(
                                        selected = currentRoute == item.route,
                                        onClick = { navigateTopLevel(item.route) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = MargoRoutes.DASHBOARD,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(MargoRoutes.DASHBOARD) {
                                DashboardScreen(
                                    credentials = credentials,
                                    deployedBots = deployedBots,
                                    templates = viewModel.templates,
                                    uiState = uiState,
                                    onOpenSettings = { navigateTopLevel(MargoRoutes.SETTINGS) },
                                    onOpenStudio = { navigateTopLevel(MargoRoutes.STUDIO) },
                                    onSelectTemplate = { tplId ->
                                        viewModel.clearTokenCheck()
                                        navController.navigate(MargoRoutes.deployRoute(tplId))
                                    },
                                    onSelectBot = { botId ->
                                        viewModel.clearTestConsole()
                                        navController.navigate(MargoRoutes.manageRoute(botId))
                                    },
                                    onSyncWorkers = { viewModel.syncWorkersFromCloudflare() }
                                )
                            }

                            composable(MargoRoutes.STUDIO) {
                                BotStudioScreen(
                                    templates = viewModel.templates,
                                    uiState = uiState,
                                    onCategoryChange = viewModel::setCategory,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onSelectTemplate = { tplId ->
                                        viewModel.clearTokenCheck()
                                        navController.navigate(MargoRoutes.deployRoute(tplId))
                                    },
                                    templateConfigs = templateConfigs,
                                    systemSettings = systemSettings
                                )
                            }

                            composable(MargoRoutes.MY_BOTS) {
                                MyBotsScreen(
                                    bots = deployedBots,
                                    uiState = uiState,
                                    cfConnected = credentials.isVerified && credentials.apiToken.isNotBlank(),
                                    autoRubikaBridgeEnabled = credentials.autoRubikaBridge,
                                    onToggleAutoRubikaBridge = viewModel::setAutoRubikaBridge,
                                    onSelectBot = { botId, tab ->
                                        viewModel.clearTestConsole()
                                        viewModel.clearTokenCheck()
                                        navController.navigate(MargoRoutes.manageRoute(botId, tab))
                                    },
                                    onToggleRubikaBridge = viewModel::toggleRubikaBridge,
                                    onRepairWebhooks = viewModel::repairWebhooks,
                                    onCreateNew = { navigateTopLevel(MargoRoutes.STUDIO) },
                                    onSyncWorkers = { viewModel.syncWorkersFromCloudflare() }
                                )
                            }

                            composable(MargoRoutes.ADMIN) {
                                com.example.ui.screens.admin.AdminShellScreen(
                                    darkTheme = credentials.darkTheme,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onOpenBotManager = { botId ->
                                        viewModel.clearTestConsole()
                                        viewModel.clearTokenCheck()
                                        navController.navigate(MargoRoutes.manageRoute(botId))
                                    }
                                )
                            }

                            composable(MargoRoutes.SETTINGS) {
                                SettingsScreen(
                                    credentials = credentials,
                                    uiState = uiState,
                                    onConnectCloudflare = viewModel::connectCloudflare,
                                    onFetchAccounts = viewModel::fetchCloudflareAccounts,
                                    onDisconnect = viewModel::disconnectCloudflare,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onToggleAutoBridge = viewModel::setAutoRubikaBridge
                                )
                            }

                            composable(
                                route = MargoRoutes.DEPLOY,
                                arguments = listOf(navArgument("templateId") { type = NavType.StringType })
                            ) { entry ->
                                val templateId = entry.arguments?.getString("templateId") ?: "ai_assistant"
                                val tplCfg = templateConfigs.firstOrNull { it.templateId == templateId }
                                BotDeployScreen(
                                    templateId = templateId,
                                    credentials = credentials,
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenSettings = { navigateTopLevel(MargoRoutes.SETTINGS) },
                                    onVerifyToken = viewModel::verifySingleBotToken,
                                    onDeploy = viewModel::deployBot,
                                    onClearOutcome = viewModel::clearDeployOutcome,
                                    onManageBot = { botId ->
                                        navController.navigate(MargoRoutes.manageRoute(botId)) {
                                            popUpTo(MargoRoutes.STUDIO)
                                        }
                                    },
                                    templateConfig = tplCfg,
                                    systemSettings = systemSettings
                                )
                            }

                            composable(
                                route = MargoRoutes.MANAGE_BOT,
                                arguments = listOf(
                                    navArgument("botId") { type = NavType.StringType },
                                    navArgument("tab") {
                                        type = NavType.IntType
                                        defaultValue = 0
                                    }
                                )
                            ) { entry ->
                                val botId = entry.arguments?.getString("botId") ?: ""
                                val initialTab = entry.arguments?.getInt("tab") ?: 0
                                val bot = deployedBots.firstOrNull { it.id == botId }
                                if (bot != null) {
                                    BotDetailManageScreen(
                                        bot = bot,
                                        uiState = uiState,
                                        autoRubikaBridgeEnabled = credentials.autoRubikaBridge,
                                        initialTab = initialTab,
                                        onBack = { navController.popBackStack() },
                                        onResetManageState = viewModel::resetPerBotManageState,
                                        onToggleAutoRubikaBridge = viewModel::setAutoRubikaBridge,
                                        onToggleWorkerActive = viewModel::toggleWorkerActive,
                                        onRepairWebhooks = viewModel::repairWebhooks,
                                        onCheckDiagnostics = viewModel::checkBotDiagnostics,
                                        onPingWorker = viewModel::pingWorker,
                                        onFetchWorkerLogs = viewModel::fetchWorkerLogs,
                                        onRefreshStructuredLogs = viewModel::refreshStructuredLogs,
                                        onClearStructuredLogs = viewModel::clearStructuredLogs,
                                        onLoadContentManager = viewModel::loadBotContentManager,
                                        onAddStoreProduct = viewModel::addStoreProduct,
                                        onDeleteStoreProduct = viewModel::deleteStoreProduct,
                                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                                        onReplyTicket = viewModel::replyToTicket,
                                        onAddAutoRule = viewModel::addAutoRule,
                                        onDeleteAutoRule = viewModel::deleteAutoRule,
                                        onClearAnonQueue = viewModel::clearAnonQueue,
                                        onSendMessageOrBroadcast = viewModel::sendMessageOrBroadcast,
                                        onAddAiPlan = viewModel::addAiPlan,
                                        onDeleteAiPlan = viewModel::deleteAiPlan,
                                        onApproveAiOrder = viewModel::approveOrRejectAiOrder,
                                        onGrantAiCredits = viewModel::grantManualAiCredits,
                                        onDeleteUploadedFile = viewModel::deleteUploadedFile,
                                        onInspectReceipt = viewModel::inspectReceiptMedia,
                                        onClearReceiptUrl = viewModel::clearResolvedReceiptUrl,
                                        onTestAndSaveRateApi = viewModel::testAndSaveRateApiConfig,
                                        onSaveQuickExtraConfig = viewModel::saveQuickBotExtraConfig,
                                        onVerifyToken = viewModel::verifySingleBotToken,
                                        onUpdateBotSettings = viewModel::updateBotSettings,
                                        onTriggerWorkerRubikaPoll = viewModel::triggerWorkerRubikaPoll,
                                        onPollRubikaOnce = viewModel::pollRubikaOnce,
                                        onToggleRubikaBridge = viewModel::toggleRubikaBridge,
                                        onSimulateRubikaWebhook = viewModel::simulateRubikaWebhook,
                                        onSimulateTelegramWebhook = viewModel::simulateTelegramWebhook,
                                        onSendTestMessage = viewModel::sendDirectTestMessage,
                                        onLoadKvKeys = viewModel::loadKvKeys,
                                        onReadKvKey = viewModel::readKvKey,
                                        onSaveKvKey = viewModel::saveKvKey,
                                        onDeleteKvKey = viewModel::deleteKvKey,
                                        onFetchRemoteScript = viewModel::fetchScriptFromCloudflare,
                                        onRedeployScript = viewModel::redeployEditedScript,
                                        onUpgradeFromTemplate = viewModel::upgradeBotFromLatestTemplate,
                                        onDeleteBot = { b, remote ->
                                            viewModel.deleteBot(b, remote) {
                                                navController.popBackStack()
                                            }
                                        },
                                        onClearOutcome = viewModel::clearDeployOutcome
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
