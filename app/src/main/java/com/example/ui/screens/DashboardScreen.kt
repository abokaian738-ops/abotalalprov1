package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.RouterEntity
import com.example.ui.ConnectionScreenTab
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.dialogs.FeaturedToolsCatalogDialog
import java.text.DecimalFormat

private val HomeDeepBlue = Color(0xFF0A2E8A)
private val HomeBrightBlue = Color(0xFF1553D6)
private val HomeRoyalNavy = Color(0xFF071E66)
private val HomeCrimson = Color(0xFFD90429)
private val HomeCrimsonSoft = Color(0xFFEF233C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TalalProViewModel,
    onOpenDrawer: () -> Unit = {},
    onOpenBackgroundMonitor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeRouter by viewModel.activeRouter.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val devices by viewModel.allDevices.collectAsState()
    val userManagerUsers by viewModel.userManagerUsers.collectAsState()
    val hotspotUsers by viewModel.hotspotUsers.collectAsState()
    val hotspotActiveSessions by viewModel.hotspotActiveSessions.collectAsState()
    val financialRecords by viewModel.financialRecords.collectAsState()
    val cardBatches by viewModel.cardBatches.collectAsState()
    val isRefreshingDashboard by viewModel.isRefreshingDashboard.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    var showFeaturedToolsDialog by remember { mutableStateOf(false) }

    val displayRouter = activeRouter ?: routers.firstOrNull()
    val isOnline = displayRouter?.isOnline == true
    val networkDisplayName = displayRouter?.name?.ifBlank { displayRouter.host } ?: "شبكة الأمير"
    val hostDisplay = displayRouter?.host ?: "172.16.0.1"
    val routerVersion = displayRouter?.version?.takeIf { it.isNotBlank() } ?: "-"
    val routerUptime = displayRouter?.uptime?.takeIf { it.isNotBlank() } ?: "-"
    val routerTemp = displayRouter?.temperature?.takeIf { it.isNotBlank() } ?: "-"
    val routerCpu = if (displayRouter != null) "${displayRouter.cpuLoad}%" else "0%"
    val activeUsersCount = if (displayRouter != null) {
        maxOf(displayRouter.activeHotspotUsers + displayRouter.activePppoeUsers, hotspotActiveSessions.size)
    } else {
        0
    }
    val freeMem = displayRouter?.freeMemory?.takeIf { it.isNotBlank() } ?: "0 MB"
    val totalMem = displayRouter?.totalMemory?.takeIf { it.isNotBlank() } ?: "0 MB"
    val memoryRatio = remember(freeMem, totalMem) {
        val freeNum = freeMem.filter { it.isDigit() || it == '.' }.toFloatOrNull() ?: 0f
        val totalNum = totalMem.filter { it.isDigit() || it == '.' }.toFloatOrNull() ?: 0f
        if (totalNum > 0f) (freeNum / totalNum).coerceIn(0.05f, 1f) else 0.35f
    }

    val numberFmt = remember { DecimalFormat("#,##0") }
    val totalSalesAmount = remember(financialRecords) {
        financialRecords.filter { it.type == "INCOME" }.sumOf { it.amount }
    }
    val formattedSales = remember(totalSalesAmount) {
        if (totalSalesAmount <= 0.0) "-" else DecimalFormat("#,##0.##").format(totalSalesAmount)
    }
    val totalBatchGeneratedCards = remember(cardBatches) {
        cardBatches.sumOf { it.cardsCount }
    }
    val generatedLast30Days = remember(cardBatches) {
        val cutoff = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
        cardBatches.filter { it.createdAt >= cutoff }.sumOf { it.cardsCount }
    }
    val generatedCardsDisplay = remember(totalBatchGeneratedCards, hotspotUsers.size) {
        val total = if (totalBatchGeneratedCards > 0) totalBatchGeneratedCards else hotspotUsers.size
        numberFmt.format(total)
    }
    val soldCardsCount = remember(userManagerUsers, hotspotUsers) {
        val umUsed = userManagerUsers.count {
            it.uptime.isNotBlank() && it.uptime != "0s" && it.uptime != "00:00:00"
        }
        val hsUsed = hotspotUsers.count {
            it.uptime.isNotBlank() && it.uptime != "0s" && it.uptime != "00:00:00"
        }
        umUsed + hsUsed
    }
    val soldCardsDisplay = remember(soldCardsCount) {
        if (soldCardsCount <= 0) "-" else numberFmt.format(soldCardsCount)
    }
    val remainingCardsCount = remember(userManagerUsers, hotspotUsers) {
        val umUnused = userManagerUsers.count {
            !it.isDisabled && (it.uptime.isBlank() || it.uptime == "0s" || it.uptime == "00:00:00")
        }
        val hsUnused = hotspotUsers.count {
            !it.isDisabled && (it.uptime.isBlank() || it.uptime == "0s" || it.uptime == "00:00:00")
        }
        umUnused + hsUnused
    }
    val remainingCardsDisplay = remember(remainingCardsCount, soldCardsCount, hotspotUsers.size, userManagerUsers.size) {
        if (hotspotUsers.isEmpty() && userManagerUsers.isEmpty()) {
            "-"
        } else if (soldCardsCount <= 0 && remainingCardsCount <= 0) {
            "-"
        } else {
            numberFmt.format(remainingCardsCount)
        }
    }

    val bgTop = if (isDarkTheme) Color(0xFF0A1228) else Color(0xFFEAF1FD)
    val bgMid = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF6F9FF)
    val bgBottom = if (isDarkTheme) Color(0xFF091022) else Color(0xFFEEF4FF)
    val cardBg = if (isDarkTheme) Color(0xFF142240) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF263B66) else Color(0xFFE1EAF7)
    val textPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
    ) {
        // Decorative Bottom Corner Waves matching the screenshot (Top waves now sit inside UnifiedAppTopBrandBar)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Bottom-left red wave accent behind bottom bar
            val bottomRed = Path().apply {
                moveTo(0f, h * 0.90f)
                quadraticTo(w * 0.16f, h * 0.96f, w * 0.42f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = bottomRed,
                brush = Brush.linearGradient(
                    colors = listOf(HomeCrimson, HomeCrimsonSoft),
                    start = Offset(0f, h * 0.9f),
                    end = Offset(w * 0.42f, h)
                )
            )

            // Bottom-right blue wave accent behind bottom bar
            val bottomBlue = Path().apply {
                moveTo(w, h * 0.89f)
                quadraticTo(w * 0.72f, h * 0.95f, w * 0.35f, h)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = bottomBlue,
                brush = Brush.linearGradient(
                    colors = listOf(HomeBrightBlue, HomeRoyalNavy),
                    start = Offset(w, h * 0.89f),
                    end = Offset(w * 0.35f, h)
                )
            )
        }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // 2. PULL-TO-REFRESH + SCROLLABLE HOME CONTENT
            PullToRefreshBox(
                isRefreshing = isRefreshingDashboard,
                onRefresh = { viewModel.refreshDashboardTelemetry() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Pull to refresh pill bar ("اسحب للأسفل للتحديث ↻")
                    Surface(
                        onClick = { viewModel.refreshDashboardTelemetry() },
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("home_pull_refresh_bar")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isRefreshingDashboard) "جاري تحديث بيانات الراوتر..." else "اسحب للأسفل للتحديث",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تحديث",
                                tint = HomeDeepBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // 3. ROYAL BLUE HERO TELEMETRY CARD
                    HeroRouterTelemetryCard(
                        host = hostDisplay,
                        version = routerVersion,
                        uptime = routerUptime,
                        temperature = routerTemp,
                        cpu = routerCpu,
                        activeUsers = activeUsersCount.toString(),
                        memoryText = "$freeMem / $totalMem",
                        memoryRatio = memoryRatio,
                        isRefreshing = isRefreshingDashboard,
                        onRefresh = { viewModel.refreshDashboardTelemetry() }
                    )

                    // 4. 2x2 SUMMARY STATS GRID
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatMiniCard(
                                title = "إجمالي البيع",
                                value = formattedSales,
                                valueColor = textPrimary,
                                subtitle = "نظام الهوتسبوت",
                                icon = Icons.Default.PointOfSale,
                                iconBg = if (isDarkTheme) Color(0xFF16324A) else Color(0xFFEAF3F8),
                                iconTint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0F6B7A),
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                onClick = { viewModel.setTab(ScreenTab.FINANCE) },
                                testTag = "stat_total_sales",
                                modifier = Modifier.weight(1f)
                            )

                            SummaryStatMiniCard(
                                title = "الكروت المولدة",
                                value = generatedCardsDisplay,
                                valueColor = textPrimary,
                                subtitle = "الكروت خلال 30 يوماً: ${numberFmt.format(generatedLast30Days)}",
                                icon = Icons.Default.CreditCard,
                                iconBg = if (isDarkTheme) Color(0xFF3B2B14) else Color(0xFFFAF3E6),
                                iconTint = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309),
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                onClick = { viewModel.setTab(ScreenTab.ADD_CARDS) },
                                testTag = "stat_generated_cards",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatMiniCard(
                                title = "الكروت المباعة",
                                value = soldCardsDisplay,
                                valueColor = textPrimary,
                                subtitle = "كروت يوزرمانجر: ${numberFmt.format(userManagerUsers.size)}",
                                icon = Icons.Default.CheckCircle,
                                iconBg = if (isDarkTheme) Color(0xFF0E3B2E) else Color(0xFFE8F7F0),
                                iconTint = Color(0xFF10B981),
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                onClick = { viewModel.setTab(ScreenTab.USER_MANAGER) },
                                testTag = "stat_sold_cards",
                                modifier = Modifier.weight(1f)
                            )

                            SummaryStatMiniCard(
                                title = "الكروت المتبقية",
                                value = remainingCardsDisplay,
                                valueColor = textPrimary,
                                subtitle = "كروت الهوتسبوت: ${numberFmt.format(hotspotUsers.size)}",
                                icon = Icons.Default.Inventory2,
                                iconBg = if (isDarkTheme) Color(0xFF153447) else Color(0xFFEAF3F6),
                                iconTint = if (isDarkTheme) Color(0xFF2DD4BF) else Color(0xFF0E7490),
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                onClick = { viewModel.setTab(ScreenTab.HOTSPOT) },
                                testTag = "stat_remaining_cards",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 5. PROMOTIONAL / SYSTEM BANNER ("معاً لنظام ABOTALAL CARDS" + "عرض")
                    SystemShowcaseBanner(
                        isDarkTheme = isDarkTheme,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        textPrimary = textPrimary,
                        onActionClick = { viewModel.setTab(ScreenTab.CARD_DESIGNER) }
                    )

                    // 6. "الخدمات" SECTION RIBBON HEADER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                bottomStart = 18.dp,
                                topEnd = 6.dp,
                                bottomEnd = 6.dp
                            ),
                            color = HomeRoyalNavy,
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(HomeCrimson)
                                )
                                Text(
                                    text = "الخدمات",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 7. 11-TILE SERVICES GRID (Exact 3 + 3 + 3 + 2 arrangement from screenshot)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Row 1: نظام اليوزرمانجر | نظام الهوتسبوت | المصروفات
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceGridTile(
                                title = "نظام اليوزرمانجر",
                                icon = Icons.Default.Groups,
                                style = ServiceTileStyle.BLUE_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.USER_MANAGER) },
                                testTag = "service_user_manager",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "نظام الهوتسبوت",
                                icon = Icons.Default.Wifi,
                                style = ServiceTileStyle.BLUE_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = {
                                    viewModel.requestedHotspotTabIndex.value = 0
                                    viewModel.setTab(ScreenTab.HOTSPOT)
                                },
                                testTag = "service_hotspot",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "المصروفات",
                                icon = Icons.Default.ReceiptLong,
                                style = ServiceTileStyle.RED_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.EXPENSES) },
                                testTag = "service_expenses",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Row 2: تصاميم الكروت | الأكتف والهوست | الحسابات المالية
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceGridTile(
                                title = "تصاميم الكروت",
                                icon = Icons.Default.Palette,
                                style = ServiceTileStyle.WHITE_RED_ACCENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.CARD_DESIGNER) },
                                testTag = "service_card_designer",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "الأكتف والهوست",
                                icon = Icons.Default.CellTower,
                                style = ServiceTileStyle.WHITE_RED_ACCENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.openHotspotActiveSessions() },
                                testTag = "service_active_hosts",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "الحسابات المالية",
                                icon = Icons.Default.AccountBalanceWallet,
                                style = ServiceTileStyle.WHITE_RED_ACCENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.FINANCE) },
                                testTag = "service_finance",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Row 3: الملف الشخصي | النسخ الاحتياطية | الأنشطة الحديثة
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceGridTile(
                                title = "الملف الشخصي",
                                icon = Icons.Default.Person,
                                style = ServiceTileStyle.WHITE_RED_ACCENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.PROFILE) },
                                testTag = "service_profile",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "النسخ الاحتياطية",
                                icon = Icons.Default.Backup,
                                style = ServiceTileStyle.RED_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.TOOLS) },
                                testTag = "service_backups",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "الأنشطة الحديثة",
                                icon = Icons.Default.History,
                                style = ServiceTileStyle.BLUE_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.ACTIVITY) },
                                testTag = "service_activity",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Row 4: الإرشاد والمساعدة | حول التطبيق (2 wider tiles)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceGridTile(
                                title = "الإرشاد والمساعدة",
                                icon = Icons.Default.SupportAgent,
                                style = ServiceTileStyle.RED_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.setTab(ScreenTab.HELP) },
                                testTag = "service_help",
                                modifier = Modifier.weight(1f)
                            )
                            ServiceGridTile(
                                title = "حول التطبيق",
                                icon = Icons.Default.Info,
                                style = ServiceTileStyle.BLUE_GRADIENT,
                                isDarkTheme = isDarkTheme,
                                onClick = { viewModel.showAboutDialog.value = true },
                                testTag = "service_about",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 8. "الأدوات المميزة" SECTION — ALL APP & SIDE-DRAWER SECTIONS
                    FeaturedToolsDashboardSection(
                        routersCount = routers.size,
                        devicesCount = devices.size,
                        isDarkTheme = isDarkTheme,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onOpenCatalog = { showFeaturedToolsDialog = true },
                        onNavigateTab = { tab ->
                            if (tab == ScreenTab.HOTSPOT) {
                                viewModel.requestedHotspotTabIndex.value = 0
                            }
                            viewModel.setTab(tab)
                        }
                    )

                    // Extra bottom breathing room for floating curved bottom nav bar & system navigation bar
                    Spacer(modifier = Modifier.navigationBarsPadding().height(116.dp))
                }
            }
        }

        if (showFeaturedToolsDialog) {
            FeaturedToolsCatalogDialog(
                viewModel = viewModel,
                routersCount = routers.size,
                devicesCount = devices.size,
                isDarkTheme = isDarkTheme,
                onOpenBackgroundMonitor = onOpenBackgroundMonitor,
                onDismiss = { showFeaturedToolsDialog = false }
            )
        }
    }
}

@Composable
private fun HeroRouterTelemetryCard(
    host: String,
    version: String,
    uptime: String,
    temperature: String,
    cpu: String,
    activeUsers: String,
    memoryText: String,
    memoryRatio: Float,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_telemetry_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF061B59),
                            Color(0xFF0D3AA9),
                            Color(0xFF144FE0),
                            Color(0xFF07206A)
                        )
                    )
                )
        ) {
            // Subtle diagonal highlight glow matching screenshot
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.22f, size.height * 0.12f)
                )
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.10f),
                    radius = size.width * 0.35f,
                    center = Offset(size.width * 0.85f, size.height * 0.85f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Row inside Hero Card: Router Icon + IP on RTL Start, Circular Refresh on RTL End
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Router,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = host,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("hero_router_host")
                        )
                    }

                    Surface(
                        onClick = onRefresh,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("hero_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(17.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تحديث الراوتر",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 2 Columns x 3 Rows Telemetry Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Right Column in RTL
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        TelemetryRowPill(
                            icon = Icons.Default.SystemUpdateAlt,
                            label = "إصدار الراوتر",
                            value = version
                        )
                        TelemetryRowPill(
                            icon = Icons.Default.Thermostat,
                            label = "الحرارة",
                            value = temperature
                        )
                        TelemetryRowPill(
                            icon = Icons.Default.Podcasts,
                            label = "المستخدمون النشطون",
                            value = activeUsers
                        )
                    }

                    // Left Column in RTL
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        TelemetryRowPill(
                            icon = Icons.Default.Schedule,
                            label = "مدة التشغيل",
                            value = uptime
                        )
                        TelemetryRowPill(
                            icon = Icons.Default.Memory,
                            label = "المعالج",
                            value = cpu
                        )
                        TelemetryMemoryPill(
                            label = "الذاكرة",
                            value = memoryText,
                            ratio = memoryRatio
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryRowPill(
    icon: ImageVector,
    label: String,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF041342).copy(alpha = 0.45f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF93C5FD),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    color = Color(0xFFCBD5E1),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = value,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TelemetryMemoryPill(
    label: String,
    value: String,
    ratio: Float
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF041342).copy(alpha = 0.45f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = label,
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LinearProgressIndicator(
                progress = { ratio },
                color = Color(0xFF93C5FD),
                trackColor = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun SummaryStatMiniCard(
    title: String,
    value: String,
    valueColor: Color,
    valueFontSizeSp: Int = 18,
    subtitle: String?,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    fontSize = valueFontSizeSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemShowcaseBanner(
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    onActionClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("home_showcase_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
        ) {
            // Wave decoration matching the screenshot banner
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                val rightWave = Path().apply {
                    moveTo(w * 0.72f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h)
                    lineTo(w * 0.58f, h)
                    quadraticTo(w * 0.68f, h * 0.45f, w * 0.72f, 0f)
                    close()
                }
                drawPath(
                    path = rightWave,
                    brush = Brush.linearGradient(
                        colors = listOf(HomeBrightBlue, HomeRoyalNavy),
                        start = Offset(w * 0.58f, 0f),
                        end = Offset(w, h)
                    )
                )

                val rightRedAccent = Path().apply {
                    moveTo(w * 0.65f, h)
                    quadraticTo(w * 0.75f, h * 0.55f, w * 0.85f, 0f)
                    lineTo(w * 0.80f, 0f)
                    quadraticTo(w * 0.70f, h * 0.5f, w * 0.58f, h)
                    close()
                }
                drawPath(path = rightRedAccent, color = HomeCrimson.copy(alpha = 0.85f))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Right in RTL: Brand Logo Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo_img),
                        contentDescription = "ABOTALAL CARDS",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                }

                // Center Text: معاً لنظام ABOTALAL CARDS
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = if (isDarkTheme) Color(0xFF93C5FD) else HomeDeepBlue,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("ABOTALAL ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = HomeCrimson,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("CARDS")
                                }
                            },
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "معاً لنظام",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1
                    )
                }

                // Left in RTL: Red "عرض" button
                Surface(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(12.dp),
                    color = HomeCrimson,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("home_banner_view_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "عرض",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class ServiceTileStyle {
    BLUE_GRADIENT,
    RED_GRADIENT,
    WHITE_RED_ACCENT
}

@Composable
private fun ServiceGridTile(
    title: String,
    icon: ImageVector,
    style: ServiceTileStyle,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = when (style) {
        ServiceTileStyle.BLUE_GRADIENT -> if (isDarkTheme) {
            Brush.verticalGradient(listOf(Color(0xFF1A3A7A), Color(0xFF13295B)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFA7CEFF), Color(0xFFDCEBFF)))
        }
        ServiceTileStyle.RED_GRADIENT -> if (isDarkTheme) {
            Brush.verticalGradient(listOf(Color(0xFF5C1524), Color(0xFF3E101A)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF9B8C2), Color(0xFFFDE3E7)))
        }
        ServiceTileStyle.WHITE_RED_ACCENT -> if (isDarkTheme) {
            SolidColor(Color(0xFF142240))
        } else {
            SolidColor(Color.White)
        }
    }

    val borderColor = when (style) {
        ServiceTileStyle.BLUE_GRADIENT -> if (isDarkTheme) Color(0xFF3B82F6) else Color(0xFF2563EB)
        ServiceTileStyle.RED_GRADIENT -> if (isDarkTheme) Color(0xFFEF4444) else HomeCrimson
        ServiceTileStyle.WHITE_RED_ACCENT -> if (isDarkTheme) Color(0xFF2B4270) else Color(0xFFE2E8F0)
    }

    val iconBg = when (style) {
        ServiceTileStyle.BLUE_GRADIENT -> if (isDarkTheme) Color(0xFF0E224D) else Color.White.copy(alpha = 0.65f)
        ServiceTileStyle.RED_GRADIENT -> if (isDarkTheme) Color(0xFF3A0C16) else Color.White.copy(alpha = 0.65f)
        ServiceTileStyle.WHITE_RED_ACCENT -> if (isDarkTheme) Color(0xFF3A121D) else Color(0xFFFEECEE)
    }

    val iconTint = when (style) {
        ServiceTileStyle.BLUE_GRADIENT -> if (isDarkTheme) Color(0xFF93C5FD) else HomeDeepBlue
        ServiceTileStyle.RED_GRADIENT -> if (isDarkTheme) Color(0xFFFCA5A5) else HomeCrimson
        ServiceTileStyle.WHITE_RED_ACCENT -> if (isDarkTheme) Color(0xFFFCA5A5) else HomeCrimson
    }

    val labelColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f)),
        modifier = modifier
            .heightIn(min = 104.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 104.dp)
                .background(bgBrush)
        ) {
            if (style == ServiceTileStyle.WHITE_RED_ACCENT) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val accentPath = Path().apply {
                        moveTo(0f, size.height * 0.72f)
                        quadraticTo(size.width * 0.12f, size.height * 0.90f, size.width * 0.28f, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path = accentPath, color = HomeCrimson.copy(alpha = 0.85f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconBg,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun FeaturedToolsDashboardSection(
    routersCount: Int,
    devicesCount: Int,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    onOpenCatalog: () -> Unit,
    onNavigateTab: (ScreenTab) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Ribbon Header: الأدوات المميزة + عرض الكل
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onOpenCatalog,
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    bottomStart = 18.dp,
                    topEnd = 6.dp,
                    bottomEnd = 6.dp
                ),
                color = HomeRoyalNavy,
                shadowElevation = 3.dp,
                modifier = Modifier.testTag("home_featured_tools_ribbon")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(HomeCrimson)
                    )
                    Text(
                        text = "الأدوات المميزة",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = onOpenCatalog,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_featured_tools_view_all")
            ) {
                Text(
                    text = "عرض جميع الأقسام",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color(0xFF93C5FD) else HomeBrightBlue
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.AutoAwesomeMosaic,
                    contentDescription = "عرض جميع الأقسام",
                    tint = if (isDarkTheme) Color(0xFF93C5FD) else HomeBrightBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Featured Tools Showcase Card
        Surface(
            onClick = onOpenCatalog,
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_featured_tools_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDarkTheme) Color(0xFF1D3366) else Color(0xFFEFF4FF),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = "الأدوات المميزة",
                                    tint = if (isDarkTheme) Color(0xFF93C5FD) else HomeDeepBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "مركز الأدوات والأقسام الشامل",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                            Text(
                                text = "وصول سريع لكل أقسام التطبيق والقائمة الجانبية ($routersCount راوتر • $devicesCount جهاز)",
                                fontSize = 10.sp,
                                color = textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HomeCrimson
                    ) {
                        Text(
                            text = "فتح الكل",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickPills = listOf(
                        Triple("إنشاء الكروت", Icons.Default.AddCard, ScreenTab.ADD_CARDS),
                        Triple("أدوات خاصة", Icons.Default.Build, ScreenTab.TOOLS),
                        Triple("المنافذ والترافيك", Icons.Default.SettingsEthernet, ScreenTab.PORTS_AND_DEVICES),
                        Triple("راوترات MikroTik", Icons.Default.Dns, ScreenTab.ROUTERS),
                        Triple("الأبراج والأجهزة", Icons.Default.Hub, ScreenTab.DEVICES),
                        Triple("خريطة الشبكة", Icons.Default.Map, ScreenTab.MAP),
                        Triple("تليجرام Pro", Icons.Default.AutoAwesome, ScreenTab.ADVANCED_TELEGRAM),
                        Triple("المساعد الذكي", Icons.Default.SmartToy, ScreenTab.ASSISTANT)
                    )
                    quickPills.forEach { (label, icon, tab) ->
                        AssistChip(
                            onClick = { onNavigateTab(tab) },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isDarkTheme) Color(0xFF93C5FD) else HomeBrightBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("featured_pill_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

