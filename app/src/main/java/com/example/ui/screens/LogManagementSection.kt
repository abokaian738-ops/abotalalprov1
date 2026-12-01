package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AlertSeverity
import com.example.data.model.DeviceStatus
import com.example.data.model.LogSeverity
import com.example.data.model.MikrotikLogEntry
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.utils.ArabicLogTranslator

private enum class LogFilterMode(val label: String) {
    ALL("الكل"),
    PROBLEMS("المشاكل والأخطاء"),
    WARNINGS("التحذيرات"),
    ROUTER_ONLY("سجل الراوتر"),
    APP_ONLY("سجل التطبيق")
}

@Composable
fun LogManagementSection(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    modifier: Modifier = Modifier
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val routerLogs by viewModel.routerLogs.collectAsState()
    val isLoading by viewModel.isLoadingRouterLogs.collectAsState()
    val routerError by viewModel.routerLogsError.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val allAlerts by viewModel.allAlerts.collectAsState()
    val allRouters by viewModel.allRouters.collectAsState()
    val allDevices by viewModel.allDevices.collectAsState()

    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val emeraldGreen = Color(0xFF10B981)
    val amberGold = Color(0xFFD97706)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    var filterMode by remember { mutableStateOf(LogFilterMode.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showRawOriginal by remember { mutableStateOf(false) }
    var visibleLimit by remember { mutableIntStateOf(60) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(router?.id) {
        if (router != null) {
            viewModel.loadRouterLogs(router)
        }
    }

    // Build unified Arabic log feed from MikroTik + App alerts + Offline/Error diagnostics + Recent Actions
    val unifiedLogs = remember(routerLogs, recentLogs, allAlerts, allRouters, allDevices) {
        val combined = mutableListOf<MikrotikLogEntry>()

        // 1. Live Router Connection Errors (if any)
        allRouters.forEach { r ->
            if (!r.isOnline || !r.lastError.isNullOrBlank()) {
                val errText = r.lastError?.takeIf { it.isNotBlank() }
                    ?.let { ArabicLogTranslator.translateAppErrorToArabic(it) }
                    ?: "الراوتر غير متصل أو لا يستجيب لطلبات الشبكة"
                combined.add(
                    MikrotikLogEntry(
                        id = "r_err_${r.id}",
                        time = if (r.lastChecked > 0L) ArabicLogTranslator.formatTimestamp(r.lastChecked) else "الآن",
                        topics = "router,error",
                        topicsAr = "اتصال الراوتر • ${r.name}",
                        originalMessage = r.lastError ?: "Offline",
                        arabicMessage = "مشكلة في راوتر [${r.name}]: $errText",
                        severity = LogSeverity.ERROR,
                        source = "التطبيق"
                    )
                )
            }
        }

        // 2. Network Devices with Issues / Offline
        allDevices.filter { it.hasIssue || it.status != DeviceStatus.ONLINE }.forEach { dev ->
            val issueMsg = dev.issueReason.takeIf { it.isNotBlank() }
                ?.let { ArabicLogTranslator.translateAppErrorToArabic(it) }
                ?: if (dev.status == DeviceStatus.OFFLINE) "الجهاز طافي / منقطع عن الشبكة" else "الجهاز في وضع الصيانة أو التحذير"
            combined.add(
                MikrotikLogEntry(
                    id = "dev_err_${dev.id}",
                    time = ArabicLogTranslator.formatTimestamp(dev.lastSeen),
                    topics = "device,warning",
                    topicsAr = "مراقبة الأجهزة • ${dev.name}",
                    originalMessage = "${dev.name} (${dev.ip})",
                    arabicMessage = "تنبيه جهاز [${dev.name} - ${dev.ip}]: $issueMsg",
                    severity = if (dev.status == DeviceStatus.OFFLINE) LogSeverity.ERROR else LogSeverity.WARNING,
                    source = "التطبيق"
                )
            )
        }

        // 3. Alerts from AlertEntity
        allAlerts.forEach { alert ->
            val sev = when (alert.severity) {
                AlertSeverity.ERROR -> LogSeverity.ERROR
                AlertSeverity.WARNING -> LogSeverity.WARNING
                AlertSeverity.INFO -> LogSeverity.INFO
            }
            combined.add(
                MikrotikLogEntry(
                    id = "alert_${alert.id}",
                    time = ArabicLogTranslator.formatTimestamp(alert.timestamp),
                    topics = "alert",
                    topicsAr = ArabicLogTranslator.translateAppErrorToArabic(alert.title),
                    originalMessage = alert.message,
                    arabicMessage = ArabicLogTranslator.translateAppErrorToArabic(alert.message),
                    severity = sev,
                    source = "التطبيق"
                )
            )
        }

        // 4. Local App Operation & Error Logs (NetworkLogEntity)
        recentLogs.forEach { log ->
            val actionAr = ArabicLogTranslator.translateAppErrorToArabic(log.action)
            val detailsAr = ArabicLogTranslator.translateAppErrorToArabic(log.details)
            combined.add(
                MikrotikLogEntry(
                    id = "app_log_${log.id}",
                    time = ArabicLogTranslator.formatTimestamp(log.timestamp),
                    topics = if (log.isSuccess) "app,info" else "app,error",
                    topicsAr = actionAr,
                    originalMessage = log.details,
                    arabicMessage = detailsAr,
                    severity = if (!log.isSuccess || detailsAr.contains("خطأ") || detailsAr.contains("فشل")) {
                        LogSeverity.ERROR
                    } else {
                        LogSeverity.INFO
                    },
                    source = "التطبيق"
                )
            )
        }

        // 5. Real RouterOS Logs (/log/print)
        combined.addAll(routerLogs)

        combined
    }

    val errorCount = remember(unifiedLogs) {
        unifiedLogs.count { it.severity == LogSeverity.ERROR || it.severity == LogSeverity.CRITICAL }
    }
    val warningCount = remember(unifiedLogs) {
        unifiedLogs.count { it.severity == LogSeverity.WARNING }
    }

    val filteredLogs = remember(unifiedLogs, filterMode, searchQuery) {
        unifiedLogs.filter { entry ->
            val matchesFilter = when (filterMode) {
                LogFilterMode.ALL -> true
                LogFilterMode.PROBLEMS -> entry.severity == LogSeverity.ERROR || entry.severity == LogSeverity.CRITICAL
                LogFilterMode.WARNINGS -> entry.severity == LogSeverity.WARNING
                LogFilterMode.ROUTER_ONLY -> entry.source == "الراوتر"
                LogFilterMode.APP_ONLY -> entry.source == "التطبيق"
            }
            val matchesQuery = searchQuery.isBlank() ||
                entry.arabicMessage.contains(searchQuery, ignoreCase = true) ||
                entry.topicsAr.contains(searchQuery, ignoreCase = true) ||
                entry.originalMessage.contains(searchQuery, ignoreCase = true) ||
                entry.time.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Statistics Card
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(royalBlue, brightBlue)
                                    )
                                )
                        ) {
                            Icon(
                                Icons.Default.ReceiptLong,
                                contentDescription = "سجل الأحداث",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "سجل النظام والمشاكل (Log)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = titleColor
                            )
                            Text(
                                text = "عرض جميع الأخطاء، التنبيهات، ورسائل المايكروتك بالعربية",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.loadRouterLogs(router) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_logs_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = accentBlue)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "تحديث السجل", tint = accentBlue)
                        }
                    }
                }

                // Summary Counters Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (errorCount > 0) {
                            crimsonRed.copy(alpha = if (isDarkTheme) 0.16f else 0.08f)
                        } else {
                            emeraldGreen.copy(alpha = if (isDarkTheme) 0.16f else 0.08f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (errorCount > 0) crimsonRed.copy(alpha = 0.35f) else emeraldGreen.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$errorCount",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = if (errorCount > 0) crimsonRed else emeraldGreen
                            )
                            Text("أخطاء ومشاكل", fontSize = 10.sp, color = subtitleColor)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = amberGold.copy(alpha = if (isDarkTheme) 0.16f else 0.08f),
                        border = BorderStroke(1.dp, amberGold.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$warningCount",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = amberGold
                            )
                            Text("تحذيرات", fontSize = 10.sp, color = subtitleColor)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brightBlue.copy(alpha = if (isDarkTheme) 0.16f else 0.08f),
                        border = BorderStroke(1.dp, brightBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${unifiedLogs.size}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = accentBlue
                            )
                            Text("إجمالي السجلات", fontSize = 10.sp, color = subtitleColor)
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث في المشاكل أو اسم الكرت أو IP...", fontSize = 12.sp, color = subtitleColor) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subtitleColor) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث", tint = subtitleColor)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = titleColor,
                        unfocusedTextColor = titleColor,
                        focusedContainerColor = innerBg,
                        unfocusedContainerColor = innerBg,
                        focusedBorderColor = brightBlue,
                        unfocusedBorderColor = cardBorder
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logs_search_input")
                )

                // Filter Chips (Horizontal Scroll)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LogFilterMode.entries.forEach { mode ->
                        val selected = filterMode == mode
                        val selectedColor = when (mode) {
                            LogFilterMode.PROBLEMS -> crimsonRed
                            LogFilterMode.WARNINGS -> amberGold
                            else -> brightBlue
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { filterMode = mode },
                            label = {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = selectedColor,
                                selectedLabelColor = Color.White,
                                containerColor = innerBg,
                                labelColor = titleColor
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = if (selected) selectedColor else cardBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("log_filter_${mode.name.lowercase()}")
                        )
                    }
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showRawOriginal = !showRawOriginal },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            if (showRawOriginal) Icons.Default.VisibilityOff else Icons.Default.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = accentBlue
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showRawOriginal) "إخفاء النص الأصلي" else "إظهار النص الأصلي",
                            fontSize = 11.sp,
                            color = titleColor,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = crimsonRed),
                        border = BorderStroke(1.dp, crimsonRed.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("clear_app_logs_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسح سجل التطبيق", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        // Router Connection Error Notice
        AnimatedVisibility(visible = !routerError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = crimsonRed.copy(alpha = if (isDarkTheme) 0.16f else 0.08f),
                border = BorderStroke(1.dp, crimsonRed.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = crimsonRed, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تعذر جلب سجل الراوتر المباشر (${router?.name ?: "غير محدد"})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color(0xFFFCA5A5) else crimsonRed
                        )
                        Text(
                            text = routerError ?: "",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                }
            }
        }

        // Logs List
        if (filteredLogs.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (filterMode == LogFilterMode.PROBLEMS) Icons.Default.VerifiedUser else Icons.Default.History,
                        contentDescription = null,
                        tint = if (filterMode == LogFilterMode.PROBLEMS) emeraldGreen else subtitleColor,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = if (filterMode == LogFilterMode.PROBLEMS) {
                            "لا توجد مشاكل أو أخطاء مسجلة حالياً"
                        } else {
                            "لا توجد رسائل مطابقة في السجل"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = titleColor
                    )
                    Text(
                        text = "اضغط على زر التحديث بالأعلى لسحب أحدث رسائل الراوتر وتفسيرها بالعربية",
                        fontSize = 11.sp,
                        color = subtitleColor
                    )
                }
            }
        } else {
            val displayed = filteredLogs.take(visibleLimit)
            displayed.forEach { entry ->
                LogEntryCard(
                    entry = entry,
                    showRawOriginal = showRawOriginal,
                    isDarkTheme = isDarkTheme,
                    cardBg = cardBg,
                    innerBg = innerBg,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    brightBlue = brightBlue,
                    crimsonRed = crimsonRed,
                    amberGold = amberGold
                )
            }

            if (filteredLogs.size > visibleLimit) {
                OutlinedButton(
                    onClick = { visibleLimit += 60 },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "عرض المزيد (${filteredLogs.size - visibleLimit} سجل متبقٍ)",
                        fontWeight = FontWeight.Bold,
                        color = accentBlue
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = cardBg,
            titleContentColor = titleColor,
            textContentColor = subtitleColor,
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = crimsonRed) },
            title = { Text("مسح سجل رسائل التطبيق؟", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف السجلات والتنبيهات المحفوظة محلياً داخل التطبيق مع الإبقاء على سجل الراوتر المباشر.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAppLogs()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("نعم، امسح السجل", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showClearConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء", color = titleColor)
                }
            }
        )
    }
}

@Composable
private fun LogEntryCard(
    entry: MikrotikLogEntry,
    showRawOriginal: Boolean,
    isDarkTheme: Boolean,
    cardBg: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    brightBlue: Color,
    crimsonRed: Color,
    amberGold: Color
) {
    val (accentColor, icon) = when (entry.severity) {
        LogSeverity.CRITICAL -> crimsonRed to Icons.Default.GppBad
        LogSeverity.ERROR -> crimsonRed to Icons.Default.ErrorOutline
        LogSeverity.WARNING -> amberGold to Icons.Default.WarningAmber
        LogSeverity.INFO -> brightBlue to Icons.Default.Info
    }
    val bgTint = accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)

    val severityLabel = when (entry.severity) {
        LogSeverity.CRITICAL -> "حرج"
        LogSeverity.ERROR -> "مشكلة / خطأ"
        LogSeverity.WARNING -> "تحذير"
        LogSeverity.INFO -> "إشعار"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = bgTint,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = severityLabel, tint = accentColor, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = bgTint
                        ) {
                            Text(
                                text = severityLabel,
                                color = accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = innerBg
                        ) {
                            Text(
                                text = entry.source,
                                color = titleColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = entry.topicsAr,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = entry.time,
                        fontSize = 10.sp,
                        color = subtitleColor
                    )
                }

                Text(
                    text = entry.arabicMessage,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = titleColor,
                    fontWeight = if (entry.severity == LogSeverity.ERROR || entry.severity == LogSeverity.CRITICAL) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    }
                )

                if (showRawOriginal && entry.originalMessage.isNotBlank() && entry.originalMessage != entry.arabicMessage) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = innerBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "الأصل: ${entry.originalMessage}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = subtitleColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
