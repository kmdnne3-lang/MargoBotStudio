package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AdminAuditEntity
import com.example.data.local.DeployedBotEntity
import com.example.data.local.SystemLogEntity
import com.example.domain.model.AdminDashboardStats
import com.example.domain.model.TimeRangeFilter
import com.example.domain.model.TimeSeriesPoint
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.RubikaEmerald
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.CloudflareOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDashboardSection(
    stats: AdminDashboardStats,
    bots: List<DeployedBotEntity>,
    series: List<TimeSeriesPoint>,
    selectedRange: TimeRangeFilter,
    isSyncing: Boolean,
    recentLogs: List<SystemLogEntity>,
    recentAudits: List<AdminAuditEntity>,
    onRangeChange: (TimeRangeFilter) -> Unit,
    onSyncLiveTelemetry: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("داشبورد مرکزی فرماندهی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "نمای لحظه‌ای از کل اکوسیستم Margo Bot Studio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onSyncLiveTelemetry,
                enabled = !isSyncing,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("admin_sync_telemetry_btn")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Sync, contentDescription = null)
                }
                Spacer(modifier = Modifier.size(6.dp))
                Text("همگام‌سازی زنده")
            }
        }

        // 12 Real KPI Cards in clean 2-column rows (mobile-friendly & crisp on desktop)
        val kpis = listOf(
            Triple("کل ربات‌های ساخته‌شده", stats.totalBots.toString(), Icons.Rounded.SmartToy to CyanPrimary),
            Triple("ربات‌های فعال", stats.activeBots.toString(), Icons.Rounded.CheckCircle to SuccessGreen),
            Triple("ربات‌های غیرفعال", stats.inactiveBots.toString(), Icons.Rounded.PauseCircle to CloudflareOrange),
            Triple("کاربران کل سیستم", stats.totalUsers.toString(), Icons.Rounded.Group to CyanPrimary),
            Triple("کاربران فعال امروز", stats.activeUsersToday.toString(), Icons.Rounded.Bolt to AmberSecondary),
            Triple("ربات‌های تلگرام", stats.telegramBotsCount.toString(), Icons.Rounded.Send to TelegramBlue),
            Triple("ربات‌های روبیکا", stats.rubikaBotsCount.toString(), Icons.Rounded.Forum to RubikaEmerald),
            Triple("پیام‌های پردازش‌شده", stats.sentMessagesTotal.toString(), Icons.Rounded.Forum to SuccessGreen),
            Triple("درخواست‌های امروز", stats.todayRequests.toString(), Icons.Rounded.Bolt to CyanPrimary),
            Triple("خطاهای امروز", stats.todayErrorsCount.toString(), Icons.Rounded.ErrorOutline to ErrorRed),
            Triple("قالب‌های فعال", stats.activeTemplatesCount.toString(), Icons.Rounded.Hub to AmberSecondary),
            Triple("مصرف منابع", stats.resourceUsageLabel, Icons.Rounded.Memory to CyanPrimary)
        )

        kpis.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (title, value, iconPair) ->
                    AdminKpiCard(
                        title = title,
                        value = value,
                        icon = iconPair.first,
                        accent = iconPair.second,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4 Infrastructure Connectivity Status Cards
        Text("وضعیت سرویس‌ها و زیرساخت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServiceHealthTile(
                title = "API تلگرام",
                status = stats.telegramStatusText,
                healthy = stats.telegramApiHealthy,
                icon = Icons.Rounded.Send,
                modifier = Modifier.weight(1f)
            )
            ServiceHealthTile(
                title = "API روبیکا",
                status = stats.rubikaStatusText,
                healthy = stats.rubikaApiHealthy,
                icon = Icons.Rounded.Forum,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServiceHealthTile(
                title = "Cloudflare Workers",
                status = stats.cloudflareStatusText,
                healthy = stats.cloudflareWorkersHealthy,
                icon = Icons.Rounded.CloudDone,
                modifier = Modifier.weight(1f)
            )
            ServiceHealthTile(
                title = "دیتابیس و KV",
                status = stats.databaseKvStatusText,
                healthy = stats.databaseKvHealthy,
                icon = Icons.Rounded.Storage,
                modifier = Modifier.weight(1f)
            )
        }

        // Charts
        AdminTrendChartCard(
            series = series,
            selectedRange = selectedRange,
            onRangeChange = onRangeChange
        )
        AdminDistributionChartsCard(bots = bots)

        // Recent Activity Feed
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("فعالیت‌های اخیر سیستم و مدیران", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (recentAudits.isEmpty() && recentLogs.isEmpty()) {
                    Text(
                        "هنوز رویدادی ثبت نشده است. با همگام‌سازی زنده یا تغییر تنظیمات، فعالیت‌ها اینجا ثبت می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recentAudits.take(4).forEach { aud ->
                        ActivityLine(
                            badge = aud.action,
                            title = "${aud.adminName}: ${aud.detail}",
                            time = fmtTime(aud.createdAt),
                            color = CyanPrimary
                        )
                    }
                    recentLogs.take(5).forEach { log ->
                        val c = when (log.severity) {
                            "CRITICAL", "ERROR" -> ErrorRed
                            "WARN" -> CloudflareOrange
                            else -> SuccessGreen
                        }
                        ActivityLine(
                            badge = log.category,
                            title = log.message,
                            time = fmtTime(log.createdAt),
                            color = c
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ServiceHealthTile(
    title: String,
    status: String,
    healthy: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val badgeColor = if (healthy) SuccessGreen else CloudflareOrange
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(status, style = MaterialTheme.typography.bodySmall, color = badgeColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ActivityLine(badge: String, title: String, time: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = color.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun fmtTime(ts: Long): String {
    if (ts <= 0L) return "-"
    return SimpleDateFormat("MM/dd HH:mm", Locale.US).format(Date(ts))
}
