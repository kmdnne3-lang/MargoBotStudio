package com.example.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotEntity
import com.example.data.local.MargoDatabase
import com.example.data.network.CloudflareApiClient
import com.example.data.network.RubikaBotApiClient
import com.example.data.repository.BotRepository
import com.example.domain.model.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class RubikaBridgeService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: BotRepository
    private var bridgeObserverJob: Job? = null
    private var pollingJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val manualTargetBotIdFlow = MutableStateFlow<String?>(null)
    private val preparedPollingBotKeys = ConcurrentHashMap.newKeySet<String>()
    private var lastNotificationUpdateMs = 0L
    private var lastNotificationText = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val fastClient = CloudflareApiClient.fastBridgeOkHttpClient()
        repository = BotRepository(
            credentialsStore = CredentialsStore(applicationContext),
            botDao = MargoDatabase.getInstance(applicationContext).deployedBotDao(),
            cloudflareApi = CloudflareApiClient(client = fastClient),
            rubikaApi = RubikaBotApiClient(client = fastClient)
        )
        startBridgeObserver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                manualTargetBotIdFlow.value = null
                pollingJob?.cancel()
                pollingJob = null
                releaseWakeLock()
                RubikaBridgeCoordinator.resetStopped()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_SINGLE -> {
                val botId = intent.getStringExtra(EXTRA_BOT_ID)
                manualTargetBotIdFlow.value = botId
            }
            ACTION_START_AUTO -> {
                manualTargetBotIdFlow.value = null
            }
        }
        val statusText = intent?.getStringExtra(EXTRA_STATUS)
            ?: RubikaBridgeCoordinator.state.value.rubikaBridgeStatus
            ?: "پل زنده روبیکا در پس‌زمینه فعال است"
        promoteToForeground(statusText)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        serviceScope.launch {
            val creds = runCatching { repository.credentialsFlow.first() }.getOrNull()
            val shouldStayAlive = creds?.autoRubikaBridge == true || !manualTargetBotIdFlow.value.isNullOrBlank()
            if (shouldStayAlive) {
                scheduleRestartAlarm()
            }
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        pollingJob?.cancel()
        bridgeObserverJob?.cancel()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun scheduleRestartAlarm() {
        runCatching {
            val restartIntent = Intent(applicationContext, RubikaBridgeService::class.java).apply {
                action = if (manualTargetBotIdFlow.value != null) ACTION_START_SINGLE else ACTION_START_AUTO
                putExtra(EXTRA_BOT_ID, manualTargetBotIdFlow.value)
            }
            val flags = PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
            val pending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(applicationContext, 4103, restartIntent, flags)
            } else {
                PendingIntent.getService(applicationContext, 4103, restartIntent, flags)
            }
            val alarm = getSystemService(AlarmManager::class.java) ?: return
            alarm.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 800L, pending)
        }
    }

    private fun startBridgeObserver() {
        bridgeObserverJob?.cancel()
        bridgeObserverJob = serviceScope.launch {
            combine(
                repository.credentialsFlow,
                repository.deployedBotsFlow,
                manualTargetBotIdFlow
            ) { creds, bots, manualBotId ->
                val rubikaBots = bots.filter { it.rubikaToken.isNotBlank() && it.isActive }
                val activeTargets = when {
                    creds.autoRubikaBridge -> rubikaBots
                    !manualBotId.isNullOrBlank() -> rubikaBots.filter { it.id == manualBotId }
                    else -> emptyList()
                }
                Triple(creds.autoRubikaBridge, manualBotId, activeTargets)
            }
                .distinctUntilChanged { a, b ->
                    a.first == b.first &&
                        a.second == b.second &&
                        a.third.map { "${it.id}:${it.lastDeployedAt}:${it.rubikaToken}:${it.workerUrl}" } ==
                        b.third.map { "${it.id}:${it.lastDeployedAt}:${it.rubikaToken}:${it.workerUrl}" }
                }
                .collect { (autoEnabled, manualBotId, targetBots) ->
                    pollingJob?.cancel()
                    pollingJob = null
                    if (targetBots.isEmpty()) {
                        releaseWakeLock()
                        RubikaBridgeCoordinator.resetStopped()
                        if (!autoEnabled && manualBotId.isNullOrBlank()) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                        return@collect
                    }

                    acquireWakeLock()
                    val firstBot = targetBots.first()
                    val initialStatus = if (autoEnabled) {
                        "🟢 پل زنده خودکار فعال برای ${targetBots.size} ربات روبیکا (فعال حتی در پس‌زمینه)"
                    } else {
                        "🟢 پل زنده فعال برای ${firstBot.displayName} (دریافت و پاسخ آنی)"
                    }
                    RubikaBridgeCoordinator.updateState {
                        it.copy(
                            isRubikaBridgeActive = true,
                            isAutoBridgeRunning = autoEnabled,
                            activeAutoBridgeBotsCount = if (autoEnabled) targetBots.size else 1,
                            rubikaBridgeBotId = firstBot.id,
                            rubikaBridgeBotName = if (targetBots.size == 1) firstBot.displayName else "${targetBots.size} ربات روبیکا",
                            rubikaBridgeStatus = initialStatus
                        )
                    }
                    updateNotificationThrottled(initialStatus, force = true)
                    pollingJob = launchPollingLoop(targetBots, autoEnabled)
                }
        }
    }

    private fun launchPollingLoop(
        targetBots: List<DeployedBotEntity>,
        autoMode: Boolean
    ): Job = serviceScope.launch {
        // Prepare polling endpoints in parallel (clears ReceiveUpdate & ReceiveInlineMessage)
        coroutineScope {
            targetBots.map { bot ->
                async {
                    val prepKey = "${bot.id}:${bot.lastDeployedAt}:${bot.rubikaToken}"
                    if (preparedPollingBotKeys.add(prepKey)) {
                        repository.rubikaApi.clearWebhookEndpoints(bot.rubikaToken, bot.workerUrl)
                    }
                }
            }.awaitAll()
        }

        while (isActive) {
            var cycleReplied = 0
            var cycleReceived = 0
            var lastCycleErr = ""

            val results = coroutineScope {
                targetBots.map { bot ->
                    async {
                        val offset = RubikaBridgeCoordinator.state.value.rubikaBridgeOffsets[bot.id]
                        bot to repository.pollRubikaAndForwardToWorker(bot, offset)
                    }
                }.awaitAll()
            }

            for ((bot, res) in results) {
                when (res) {
                    is ApiResult.Success -> {
                        val r = res.data
                        cycleReplied += r.repliedCount
                        cycleReceived += r.receivedCount
                        if (r.lastError.isNotBlank()) lastCycleErr = r.lastError
                        if (r.nextOffsetId.isNotBlank()) {
                            RubikaBridgeCoordinator.updateOffset(bot.id, r.nextOffsetId)
                        }
                    }
                    is ApiResult.Error -> {
                        lastCycleErr = res.message
                    }
                }
            }

            if (cycleReplied > 0 || lastCycleErr.isNotBlank()) {
                val nextTotal = RubikaBridgeCoordinator.state.value.rubikaBridgeForwardedCount + cycleReplied
                val statusMsg = when {
                    lastCycleErr.isNotBlank() && cycleReplied == 0 ->
                        "⚠️ پل زنده: $lastCycleErr"
                    autoMode ->
                        "🟢 پل زنده خودکار (${targetBots.size} ربات) — پاسخ‌های ارسالی: $nextTotal"
                    else ->
                        "🟢 پل زنده فعال (${targetBots.first().displayName}) — پاسخ‌های ارسالی: $nextTotal"
                }
                RubikaBridgeCoordinator.recordPollStats(cycleReplied, statusMsg)
                if (cycleReplied > 0) {
                    updateNotificationThrottled(
                        "فعال در پس‌زمینه (${targetBots.size} ربات) • پاسخ‌های ارسالی: $nextTotal"
                    )
                }
            }

            delay(if (cycleReceived > 0) 150L else 450L)
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(PowerManager::class.java) ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MargoBot::RubikaBridgeLock").apply {
                setReferenceCounted(false)
                acquire(6 * 60 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        }
    }

    private fun promoteToForeground(statusText: String) {
        val notification = buildNotification(statusText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        lastNotificationText = statusText
        lastNotificationUpdateMs = System.currentTimeMillis()
    }

    private fun updateNotificationThrottled(statusText: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && statusText == lastNotificationText) return
        if (!force && now - lastNotificationUpdateMs < 2500L) return
        lastNotificationText = statusText
        lastNotificationUpdateMs = now
        runCatching {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            mgr.notify(NOTIFICATION_ID, buildNotification(statusText))
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "پل زنده ربات‌های روبیکا",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "فعال نگه‌داشتن دریافت و پاسخ آنی پیام‌های ربات روبیکا حتی پس از خروج از برنامه"
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("پل زنده ربات‌ساز مارگو فعال است")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingOpen)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "margo_rubika_bridge"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_START_AUTO = "com.example.action.BRIDGE_AUTO"
        const val ACTION_START_SINGLE = "com.example.action.BRIDGE_SINGLE"
        const val ACTION_STOP = "com.example.action.BRIDGE_STOP"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_BOT_ID = "extra_bot_id"

        fun startAutoBridge(context: Context, statusText: String = "پل زنده خودکار در پس‌زمینه فعال است") {
            startInternal(context, ACTION_START_AUTO, statusText, null)
        }

        fun startSingleBot(context: Context, botId: String, statusText: String) {
            startInternal(context, ACTION_START_SINGLE, statusText, botId)
        }

        fun startOrUpdate(context: Context, statusText: String) {
            startAutoBridge(context, statusText)
        }

        private fun startInternal(context: Context, action: String, statusText: String, botId: String?) {
            runCatching {
                val intent = Intent(context, RubikaBridgeService::class.java).apply {
                    this.action = action
                    putExtra(EXTRA_STATUS, statusText)
                    if (botId != null) putExtra(EXTRA_BOT_ID, botId)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, RubikaBridgeService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }
}
