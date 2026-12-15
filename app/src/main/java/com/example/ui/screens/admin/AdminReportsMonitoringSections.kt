package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.example.data.local.SystemLogEntity
import com.example.domain.model.AdminDashboardStats
import com.example.domain.model.GeneratedReport
import com.example.domain.model.ReportType
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CloudflareOrange
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminMonitoringSection(
    stats: AdminDashboardStats,
    bots: List<DeployedBotEntity>,
    logs: List<SystemLogEntity>,
    isSyncing: Boolean,
    onSyncTelemetry: () -> Unit,
    onOpenBotManager: (String) -> Unit
) {
    val recentErrors = logs.filter { it.severity == "ERROR" || it.severity == "CRITICAL" }.take(15)
    val stoppedBots = bots.filter { !it.isActive }
    val activeBots = bots.filter { it.isActive }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مانیتورینگ زنده و سلامت سیستم", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "پایش لحظه‌ای Cloudflare Workers، فضای KV، وضعیت ربات‌ها و هشدارهای خطا",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onSyncTelemetry, enabled = !isSyncing, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("بروزرسانی")
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, if (stats.cloudflareWorkersHealthy) SuccessGreen.copy(alpha = 0.5f) else CloudflareOrange.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = if (stats.cloudflareWorkersHealthy) SuccessGreen else CloudflareOrange)
                    Text("وضعیت Cloudflare Workers & KV", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text("Workers: ${stats.cloudflareStatusText}", style = MaterialTheme.typography.bodySmall)
                Text("دیتابیس و KV: ${stats.databaseKvStatusText}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniInfoBadge("ربات فعال: ${activeBots.size}", SuccessGreen)
                    MiniInfoBadge("ربات متوقف: ${stoppedBots.size}", CloudflareOrange)
                    MiniInfoBadge("خطاهای اخیر: ${recentErrors.size}", if (recentErrors.isNotEmpty()) ErrorRed else SuccessGreen)
                }
            }
        }

        if (stoppedBots.isNotEmpty()) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CloudflareOrange.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ربات‌های متوقف یا نیازمند بررسی (${stoppedBots.size})", style = MaterialTheme.typography.titleSmall, color = CloudflareOrange, fontWeight = FontWeight.Bold)
                    stoppedBots.forEach { b ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("• ${b.displayName} (${b.workerName})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            FilledTonalButton(onClick = { onOpenBotManager(b.id) }) { Text("بررسی") }
                        }
                    }
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("هشدارهای خطا و ردیابی مشکلات سیستم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (recentErrors.isEmpty()) {
                    Text("هیچ خطای فعالی در سیستم مشاهده نشده است.", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                } else {
                    recentErrors.forEach { err ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${err.botName.ifBlank { err.category }} • ${fmtTime(err.createdAt)}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                Text(err.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLogsSection(
    logs: List<SystemLogEntity>,
    searchQuery: String,
    onPurgeLogs: (Int) -> Unit,
    onExportLogsCsv: (String) -> Unit,
    onExportLogsJson: (String) -> Unit
) {
    var categoryFilter by remember { mutableStateOf("ALL") } // ALL, BOT, USER, ADMIN, API, SECURITY
    var severityFilter by remember { mutableStateOf("ALL") } // ALL, INFO, WARN, ERROR, CRITICAL

    val filtered = logs.filter { l ->
        val cOk = categoryFilter == "ALL" || l.category == categoryFilter
        val sOk = severityFilter == "ALL" || l.severity == severityFilter
        val qOk = searchQuery.isBlank() ||
            l.message.contains(searchQuery, ignoreCase = true) ||
            l.botName.contains(searchQuery, ignoreCase = true) ||
            l.userId.contains(searchQuery, ignoreCase = true) ||
            l.source.contains(searchQuery, ignoreCase = true)
        cOk && sOk && qOk
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("گزارش لاگ‌های سیستم و امنیت (${logs.size})", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "تمام لاگ‌ها به‌صورت خودکار ضدعفونی می‌شوند و هیچ توکن یا کلید محرمانه‌ای در آن‌ها ثبت نمی‌گردد.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL" to "همه", "BOT" to "ربات", "USER" to "کاربر", "ADMIN" to "مدیر", "API" to "API", "SECURITY" to "امنیت").forEach { (k, lbl) ->
                FilterChip(selected = categoryFilter == k, onClick = { categoryFilter = k }, label = { Text(lbl) })
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL" to "همه سطوح", "CRITICAL" to "بحرانی", "ERROR" to "خطا", "WARN" to "هشدار", "INFO" to "اطلاعات").forEach { (k, lbl) ->
                FilterChip(selected = severityFilter == k, onClick = { severityFilter = k }, label = { Text(lbl) })
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val csv = buildString {
                    append("\uFEFFid,category,severity,bot,source,message,time\n")
                    filtered.forEach { l ->
                        append("\"${l.id}\",\"${l.category}\",\"${l.severity}\",\"${l.botName}\",\"${l.source}\",\"${l.message.replace("\"", "\"\"")}\",\"${fmtTime(l.createdAt)}\"\n")
                    }
                }
                onExportLogsCsv(csv)
            }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("خروجی CSV")
            }
            OutlinedButton(onClick = {
                val json = org.json.JSONArray().apply {
                    filtered.forEach { l ->
                        put(org.json.JSONObject()
                            .put("id", l.id)
                            .put("category", l.category)
                            .put("severity", l.severity)
                            .put("bot", l.botName)
                            .put("message", l.message)
                            .put("createdAt", l.createdAt))
                    }
                }.toString(2)
                onExportLogsJson(json)
            }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                Text("خروجی JSON")
            }
            FilledTonalButton(onClick = { onPurgeLogs(7) }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = "پاکسازی", modifier = Modifier.size(16.dp))
            }
        }

        if (filtered.isEmpty()) {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Text("لاگی مطابق فیلتر یافت نشد.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp))
            }
        } else {
            filtered.take(80).forEach { log ->
                val sevColor = when (log.severity) {
                    "CRITICAL", "ERROR" -> ErrorRed
                    "WARN" -> CloudflareOrange
                    else -> CyanPrimary
                }
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sevColor.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniInfoBadge("${log.category} • ${log.severity}", sevColor)
                            Text(fmtTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(log.message, style = MaterialTheme.typography.bodySmall)
                        if (log.botName.isNotBlank() || log.detail.isNotBlank()) {
                            Text(
                                "${log.botName} ${log.detail}".trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReportsSection(
    selectedType: ReportType,
    report: GeneratedReport?,
    isBusy: Boolean,
    onSelectType: (ReportType) -> Unit,
    onShareExport: (fileName: String, content: String, mime: String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("گزارش‌گیری و تحلیل پیشرفته", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "تولید ۹ نوع گزارش رسمی از داده‌های واقعی سیستم همراه با خروجی استاندارد CSV (اکسل فارسی) و JSON",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { onSelectType(type) },
                    label = { Text(type.titleFa) },
                    modifier = Modifier.testTag("report_chip_${type.name}")
                )
            }
        }

        if (isBusy) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (report != null) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null, tint = CyanPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(report.type.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("تولید در ${fmtTime(report.generatedAt)} • ${report.rows.size} ردیف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onShareExport("margo_report_${report.type.name.lowercase()}.csv", report.csvContent, "text/csv") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("export_csv_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("خروجی اکسل (CSV)")
                        }
                        FilledTonalButton(
                            onClick = { onShareExport("margo_report_${report.type.name.lowercase()}.json", report.jsonContent, "application/json") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("export_json_btn")
                        ) {
                            Text("خروجی JSON")
                        }
                    }

                    if (report.rows.isEmpty()) {
                        Text("برای این بخش هنوز داده‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        report.rows.take(25).forEach { row ->
                            Card(
                                shape = MaterialTheme.shapes.small,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        row.mapIndexed { idx, v -> "${report.headers.getOrElse(idx) { "" }}: $v" }.joinToString("  |  "),
                                        style = MaterialTheme.typography.bodySmall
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
