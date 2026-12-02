package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.components.SysRoyalNavy
import com.example.ui.components.SystemModuleBackground
import com.example.ui.components.SystemSubViewTopBar

private val SYSTEM_TOOL_ROUTES = setOf(
    ToolPageRoute.PACKAGES,
    ToolPageRoute.VLANS,
    ToolPageRoute.LOGS,
    ToolPageRoute.PPPOE,
    ToolPageRoute.HTML_DIR,
    ToolPageRoute.FREE_NET,
    ToolPageRoute.BLUETOOTH_TTL,
    ToolPageRoute.CPU_RESOURCES,
    ToolPageRoute.TRAFFIC_INTERFACES,
    ToolPageRoute.ROUTERBOARD,
    ToolPageRoute.ACTIVE_CONNECTIONS,
    ToolPageRoute.SYSTEM_HEALTH,
    ToolPageRoute.SYSTEM_USERS,
    ToolPageRoute.BACKUP_POWER
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecialToolsScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val selectedRouter by viewModel.selectedToolsRouter.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    val activeRouter = selectedRouter ?: routers.firstOrNull()

    LaunchedEffect(routers, selectedRouter) {
        if (selectedRouter == null && routers.isNotEmpty()) {
            viewModel.selectedToolsRouter.value = routers.first()
        }
    }

    var activeToolPage by remember { mutableStateOf<ToolPageRoute?>(null) }

    BackHandler(enabled = activeToolPage != null) {
        activeToolPage = null
    }

    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    SystemModuleBackground(
        isDarkTheme = isDarkTheme,
        modifier = modifier.fillMaxSize()
    ) {
        val currentPage = activeToolPage
        if (currentPage != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                SystemSubViewTopBar(
                    title = currentPage.title,
                    subtitle = activeRouter?.let { "${it.name} (${it.host})" } ?: currentPage.subtitle,
                    isDarkTheme = isDarkTheme,
                    isSyncing = false,
                    onBackClick = { activeToolPage = null }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentPage) {
                        ToolPageRoute.UM_MANAGER_PRO -> UserManagerProSetupFullPage(
                            viewModel = viewModel,
                            router = activeRouter,
                            isDarkTheme = isDarkTheme
                        )
                        ToolPageRoute.SCRIPTS_MANAGER -> ScriptsManagerFullPage(
                            viewModel = viewModel,
                            router = activeRouter,
                            isDarkTheme = isDarkTheme
                        )
                        in SYSTEM_TOOL_ROUTES -> SpecialToolSystemPageRouter(
                            route = currentPage,
                            viewModel = viewModel,
                            router = activeRouter,
                            isDarkTheme = isDarkTheme
                        )
                        else -> SpecialToolNetworkPageRouter(
                            route = currentPage,
                            viewModel = viewModel,
                            router = activeRouter,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Luxury Branded Header & Target Router Picker
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.setTab(ScreenTab.DASHBOARD) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(innerBg)
                                            .testTag("tools_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "رجوع للرئيسية",
                                            tint = if (isDarkTheme) Color.White else SysDeepBlue
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "الأدوات المميزة الشاملة",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Black,
                                            color = titleColor
                                        )
                                        Text(
                                            text = "كل قسم يفتح في صفحة مستقلة بجميع الإعدادات والتحكمات",
                                            fontSize = 11.sp,
                                            color = subtitleColor
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SysBrightBlue.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "Pro Suite ⚡",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            var routerMenuOpen by remember { mutableStateOf(false) }
                            Box {
                                Surface(
                                    onClick = { routerMenuOpen = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = innerBg,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("tools_router_picker")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(if (activeRouter?.isOnline == true) SysEmerald else SysAmber)
                                            )
                                            Text(
                                                text = activeRouter?.let { "الراوتر: ${it.name} (${it.host})" } ?: "اختر راوتر للتنفيذ...",
                                                color = titleColor,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "اختيار الراوتر", tint = accentBlue)
                                    }
                                }
                                DropdownMenu(
                                    expanded = routerMenuOpen,
                                    onDismissRequest = { routerMenuOpen = false },
                                    modifier = Modifier.background(cardBg)
                                ) {
                                    routers.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text("${r.name} (${r.host})", color = titleColor) },
                                            onClick = {
                                                viewModel.selectedToolsRouter.value = r
                                                routerMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. الأقسام الرئيسية المستقلة (اليوزرمانجر، السكربتات، الباقات، الفيلانات، السجلات)
                item {
                    ToolsGroupCard(
                        title = "الإدارة الأساسية المتقدمة",
                        count = 5,
                        accentColor = SysBrightBlue,
                        icon = Icons.Default.DashboardCustomize,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FeatureRowBannerCard(
                                title = "تثبيت وتهيئة اليوزرمانجر الشامل (v6 & v7)",
                                subtitle = "فحص، تنزيل وتنصيب الحزمة، ربط RADIUS، إدارة المدراء، والنسخ الاحتياطي",
                                buttonLabel = "فتح المعالج",
                                icon = Icons.Default.AdminPanelSettings,
                                accentColor = Color(0xFF7C3AED),
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_page_um_manager_pro",
                                onClick = { activeToolPage = ToolPageRoute.UM_MANAGER_PRO }
                            )
                            FeatureRowBannerCard(
                                title = "مدير السكربتات والمهام والجدولة (Scripts)",
                                subtitle = "عرض السكربتات وشرح وظائفها بالعربية، إضافة، تعديل، تشغيل، وجدولة تلقائية",
                                buttonLabel = "فتح السكربتات",
                                icon = Icons.Default.Terminal,
                                accentColor = SysAmber,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_page_scripts_manager",
                                onClick = { activeToolPage = ToolPageRoute.SCRIPTS_MANAGER }
                            )
                            FeatureRowBannerCard(
                                title = "إدارة الباقات الشاملة (يوزرمانجر وهوتسبوت)",
                                subtitle = "إضافة، تعديل، تحديث، استيراد، وحذف الباقات مباشرة من الراوتر",
                                buttonLabel = "فتح الصفحة",
                                icon = Icons.Default.TableView,
                                accentColor = SysBrightBlue,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_page_packages",
                                onClick = { activeToolPage = ToolPageRoute.PACKAGES }
                            )
                            FeatureRowBannerCard(
                                title = "إدارة الفيلانات المتكاملة (VLANs)",
                                subtitle = "عرض، إنشاء، تعديل، وتعيين عناوين IP للفيلانات",
                                buttonLabel = "فتح الصفحة",
                                icon = Icons.Default.Lan,
                                accentColor = if (isDarkTheme) Color(0xFF818CF8) else SysDeepBlue,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_page_vlans",
                                onClick = { activeToolPage = ToolPageRoute.VLANS }
                            )
                            FeatureRowBannerCard(
                                title = "سجل النظام والمشاكل بالعربية (Log)",
                                subtitle = "مراقبة وترجمة جميع تنبيهات الراوتر وسجلات التطبيق",
                                buttonLabel = "فتح الصفحة",
                                icon = Icons.Default.Article,
                                accentColor = SysEmerald,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_page_logs",
                                onClick = { activeToolPage = ToolPageRoute.LOGS }
                            )
                        }
                    }
                }

                // 3. الربط والمميزات المتقدمة السريعة (6 بطاقات)
                item {
                    ToolsGroupCard(
                        title = "الربط والمميزات المتقدمة السريعة",
                        count = 6,
                        accentColor = SysBrightBlue,
                        icon = Icons.Default.Bolt,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FeatureRowBannerCard(
                                title = "حسابات البروبانـد (PPPoE)",
                                subtitle = "إدارة المشتركين، الجلسات النشطة، الباقات، وإضافة عملاء جدد",
                                buttonLabel = "دخول للإدارة",
                                icon = Icons.Default.Assessment,
                                accentColor = SysAmber,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_pppoe_btn",
                                onClick = { activeToolPage = ToolPageRoute.PPPOE }
                            )
                            FeatureRowBannerCard(
                                title = "تغيير مجلد HTML للـ Hotspot",
                                subtitle = "استعراض ملفات الصفحات وتغيير مجلد الدخول لكل سيرفر",
                                buttonLabel = "فتح الإعدادات",
                                icon = Icons.Default.FolderOpen,
                                accentColor = SysEmerald,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_html_dir_btn",
                                onClick = { activeToolPage = ToolPageRoute.HTML_DIR }
                            )
                            FeatureRowBannerCard(
                                title = "تفعيل الشبكة مجاناً (Free)",
                                subtitle = "التحكم في السيرفرات وتشغيل / إيقاف بوابة الكروت",
                                buttonLabel = "تحكم الآن",
                                icon = Icons.Default.Wifi,
                                accentColor = Color(0xFF7C3AED),
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_free_net_btn",
                                onClick = { activeToolPage = ToolPageRoute.FREE_NET }
                            )
                            FeatureRowBannerCard(
                                title = "إيقاف مشاركة الإنترنت (بلوتوث TTL=1)",
                                subtitle = "إدارة قواعد Mangle ومنع بث الشبكة عبر الجوال",
                                buttonLabel = "إدارة القواعد",
                                icon = Icons.Default.BluetoothDisabled,
                                accentColor = SysCrimson,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_ttl_block_btn",
                                onClick = { activeToolPage = ToolPageRoute.BLUETOOTH_TTL }
                            )
                            FeatureRowBannerCard(
                                title = "عرض المنافذ واستهلاك الإنترنت",
                                subtitle = "مراقبة حركة المرور واستخدام البيانات لكل منفذ",
                                buttonLabel = "عرض المنافذ",
                                icon = Icons.Default.Speed,
                                accentColor = SysBrightBlue,
                                innerBg = innerBg,
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                testTag = "tools_ports_btn",
                                onClick = { viewModel.setTab(ScreenTab.PORTS_AND_DEVICES) }
                            )

                            // Telegram Integration Banner
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = innerBg,
                                border = BorderStroke(1.dp, SysBrightBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(SysBrightBlue.copy(alpha = 0.14f))
                                        ) {
                                            Icon(Icons.Default.Send, contentDescription = null, tint = accentBlue)
                                        }
                                        Column {
                                            Text("ربط وإشعارات التيليجرام", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                            Text("استقبل تنبيهات المبيعات وحالة السيرفر مباشرة", fontSize = 11.sp, color = subtitleColor)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.setTab(ScreenTab.TELEGRAM) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("tools_telegram_btn")
                                        ) {
                                            Text("ضبط البوت", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                        Button(
                                            onClick = { viewModel.setTab(ScreenTab.ADVANCED_TELEGRAM) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("tools_adv_telegram_btn")
                                        ) {
                                            Text("تخصيص المميزات", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. مراقبة الأداء (6)
                item {
                    val items = listOf(
                        ToolTileSpec("CPU / ذاكرة", Icons.Default.Memory, SysAmber, "tools_tile_cpu") {
                            activeToolPage = ToolPageRoute.CPU_RESOURCES
                        },
                        ToolTileSpec("مراقبة المرور", Icons.Default.Traffic, SysBrightBlue, "tools_tile_traffic") {
                            activeToolPage = ToolPageRoute.TRAFFIC_INTERFACES
                        },
                        ToolTileSpec("RouterBOARD", Icons.Default.DeveloperBoard, if (isDarkTheme) Color(0xFF60A5FA) else SysDeepBlue, "tools_tile_routerboard") {
                            activeToolPage = ToolPageRoute.ROUTERBOARD
                        },
                        ToolTileSpec("اتصالات نشطة", Icons.Default.Link, Color(0xFF7C3AED), "tools_tile_active_conn") {
                            activeToolPage = ToolPageRoute.ACTIVE_CONNECTIONS
                        },
                        ToolTileSpec("صحة الجهاز", Icons.Default.HealthAndSafety, Color(0xFF0F766E), "tools_tile_health") {
                            activeToolPage = ToolPageRoute.SYSTEM_HEALTH
                        },
                        ToolTileSpec("الموارد والتخزين", Icons.Default.SettingsInputComponent, SysEmerald, "tools_tile_resources") {
                            activeToolPage = ToolPageRoute.CPU_RESOURCES
                        }
                    )
                    ToolsGroupCard(
                        title = "مراقبة الأداء",
                        count = 6,
                        accentColor = SysBrightBlue,
                        icon = Icons.Default.BarChart,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 5. أدوات التشخيص (10)
                item {
                    val items = listOf(
                        ToolTileSpec("اختبار النطاق", Icons.Default.Speed, SysAmber, "tools_tile_bandwidth") {
                            activeToolPage = ToolPageRoute.BANDWIDTH_TEST
                        },
                        ToolTileSpec("Ping", Icons.Default.NetworkPing, SysBrightBlue, "tools_tile_ping") {
                            activeToolPage = ToolPageRoute.PING
                        },
                        ToolTileSpec("تنقيط الحزم", Icons.Default.TrackChanges, Color(0xFFDB2777), "tools_tile_diag_queues") {
                            activeToolPage = ToolPageRoute.QUEUES
                        },
                        ToolTileSpec("Torch", Icons.Default.FlashOn, Color(0xFF7C3AED), "tools_tile_torch") {
                            activeToolPage = ToolPageRoute.TORCH
                        },
                        ToolTileSpec("مراقبة الشبكة", Icons.Default.Visibility, SysCrimson, "tools_tile_netwatch") {
                            activeToolPage = ToolPageRoute.NETWATCH
                        },
                        ToolTileSpec("الرسوم البيانية", Icons.Default.Timeline, Color(0xFF0284C7), "tools_tile_graphing") {
                            activeToolPage = ToolPageRoute.GRAPHING
                        },
                        ToolTileSpec("بريد إلكتروني", Icons.Default.Email, Color(0xFF64748B), "tools_tile_email") {
                            activeToolPage = ToolPageRoute.EMAIL_TOOL
                        },
                        ToolTileSpec("أجهزة البث (Neighbor)", Icons.Default.Sensors, SysCrimson, "tools_tile_neighbor") {
                            activeToolPage = ToolPageRoute.NEIGHBORS
                        },
                        ToolTileSpec("SMS", Icons.Default.Sms, Color(0xFF7C3AED), "tools_tile_sms") {
                            activeToolPage = ToolPageRoute.SMS_TOOL
                        },
                        ToolTileSpec("Fetch والملفات", Icons.Default.DownloadForOffline, SysEmerald, "tools_tile_fetch") {
                            activeToolPage = ToolPageRoute.FILES_FETCH
                        }
                    )
                    ToolsGroupCard(
                        title = "أدوات التشخيص (Tools)",
                        count = 10,
                        accentColor = if (isDarkTheme) accentBlue else SysDeepBlue,
                        icon = Icons.Default.Build,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 6. جدار الحماية (6)
                item {
                    val items = listOf(
                        ToolTileSpec("قواعد NAT", Icons.Default.CompareArrows, SysAmber, "tools_tile_fw_nat") {
                            activeToolPage = ToolPageRoute.FIREWALL_NAT
                        },
                        ToolTileSpec("قواعد التصفية", Icons.Default.FilterList, SysCrimson, "tools_tile_fw_filter") {
                            activeToolPage = ToolPageRoute.FIREWALL_FILTER
                        },
                        ToolTileSpec("المواقع المحجوبة", Icons.Default.WebAssetOff, SysBrightBlue, "tools_tile_blocked_sites") {
                            activeToolPage = ToolPageRoute.BLOCKED_SITES
                        },
                        ToolTileSpec("قواعد Mangle", Icons.Default.Code, SysEmerald, "tools_tile_fw_mangle") {
                            activeToolPage = ToolPageRoute.FIREWALL_MANGLE
                        },
                        ToolTileSpec("الاتصالات النشطة", Icons.Default.Link, Color(0xFF0284C7), "tools_tile_fw_conn") {
                            activeToolPage = ToolPageRoute.TORCH
                        },
                        ToolTileSpec("بروتوكولات Layer7", Icons.Default.Layers, Color(0xFF7C3AED), "tools_tile_layer7") {
                            activeToolPage = ToolPageRoute.FIREWALL_LAYER7
                        }
                    )
                    ToolsGroupCard(
                        title = "جدار الحماية (Firewall)",
                        count = 6,
                        accentColor = SysCrimson,
                        icon = Icons.Default.Security,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 7. قوائم الحظر والعبور (2)
                item {
                    val items = listOf(
                        ToolTileSpec("القائمة البيضاء (Whitelist)", Icons.Default.Verified, SysEmerald, "tools_tile_whitelist") {
                            activeToolPage = ToolPageRoute.WHITELIST
                        },
                        ToolTileSpec("القائمة السوداء (Blacklist)", Icons.Default.Block, SysCrimson, "tools_tile_blacklist") {
                            activeToolPage = ToolPageRoute.BLACKLIST
                        }
                    )
                    ToolsGroupCard(
                        title = "قوائم الحظر والعبور",
                        count = 2,
                        accentColor = Color(0xFF7C3AED),
                        icon = Icons.Default.ListAlt,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 8. إدارة النطاق الترددي Queue (1)
                item {
                    val items = listOf(
                        ToolTileSpec("إدارة استهلاك البيانات (Queues)", Icons.Default.Timer, SysBrightBlue, "tools_tile_queues") {
                            activeToolPage = ToolPageRoute.QUEUES
                        }
                    )
                    ToolsGroupCard(
                        title = "إدارة النطاق الترددي (Queue)",
                        count = 1,
                        accentColor = SysAmber,
                        icon = Icons.Default.Speed,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 9. إدارة النظام (System - 6)
                item {
                    val items = listOf(
                        ToolTileSpec("مدير السكربتات", Icons.Default.Terminal, SysAmber, "tools_tile_sys_scripts") {
                            activeToolPage = ToolPageRoute.SCRIPTS_MANAGER
                        },
                        ToolTileSpec("تنصيب اليوزرمانجر", Icons.Default.AdminPanelSettings, Color(0xFF7C3AED), "tools_tile_sys_um_setup") {
                            activeToolPage = ToolPageRoute.UM_MANAGER_PRO
                        },
                        ToolTileSpec("سجلات النظام", Icons.Default.History, Color(0xFF64748B), "tools_tile_sys_logs") {
                            activeToolPage = ToolPageRoute.LOGS
                        },
                        ToolTileSpec("المستخدمون والصلاحيات", Icons.Default.ManageAccounts, SysBrightBlue, "tools_tile_sys_users") {
                            activeToolPage = ToolPageRoute.SYSTEM_USERS
                        },
                        ToolTileSpec("إعادة التشغيل والطاقة", Icons.Default.RestartAlt, SysCrimson, "tools_tile_sys_power") {
                            activeToolPage = ToolPageRoute.BACKUP_POWER
                        },
                        ToolTileSpec("النسخ الاحتياطي", Icons.Default.CloudUpload, SysEmerald, "tools_tile_sys_backup") {
                            activeToolPage = ToolPageRoute.BACKUP_POWER
                        }
                    )
                    ToolsGroupCard(
                        title = "إدارة النظام (System)",
                        count = 6,
                        accentColor = SysAmber,
                        icon = Icons.Default.Settings,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 10. إعدادات الشبكة (IP - 9)
                item {
                    val items = listOf(
                        ToolTileSpec("خادم DHCP", Icons.Default.Dns, SysAmber, "tools_tile_ip_dhcp") {
                            activeToolPage = ToolPageRoute.DHCP_SERVERS
                        },
                        ToolTileSpec("IP Addresses", Icons.Default.Router, SysEmerald, "tools_tile_ip_addr") {
                            activeToolPage = ToolPageRoute.IP_ADDRESSES
                        },
                        ToolTileSpec("DHCP Leases", Icons.Default.FormatListBulleted, Color(0xFFDB2777), "tools_tile_ip_leases") {
                            activeToolPage = ToolPageRoute.DHCP_LEASES
                        },
                        ToolTileSpec("المزود للخدمة DHCP", Icons.Default.Code, Color(0xFF7C3AED), "tools_tile_ip_client") {
                            activeToolPage = ToolPageRoute.DHCP_CLIENT
                        },
                        ToolTileSpec("NAT", Icons.Default.Public, SysCrimson, "tools_tile_ip_nat") {
                            activeToolPage = ToolPageRoute.FIREWALL_NAT
                        },
                        ToolTileSpec("خادم DNS", Icons.Default.Storage, Color(0xFF0284C7), "tools_tile_ip_dns") {
                            activeToolPage = ToolPageRoute.DNS_SETTINGS
                        },
                        ToolTileSpec("مجموعات العناوين", Icons.Default.Pool, Color(0xFF64748B), "tools_tile_ip_pool") {
                            activeToolPage = ToolPageRoute.IP_POOLS
                        },
                        ToolTileSpec("جدار الحماية", Icons.Default.Security, Color(0xFF7C3AED), "tools_tile_ip_fw") {
                            activeToolPage = ToolPageRoute.FIREWALL_FILTER
                        },
                        ToolTileSpec("ARP", Icons.Default.SettingsEthernet, SysBrightBlue, "tools_tile_ip_arp") {
                            activeToolPage = ToolPageRoute.ARP_TABLE
                        }
                    )
                    ToolsGroupCard(
                        title = "إعدادات الشبكة (IP)",
                        count = 9,
                        accentColor = SysEmerald,
                        icon = Icons.Default.Wifi,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        titleColor = titleColor
                    ) {
                        TwoColumnToolGrid(items, innerBg, titleColor)
                    }
                }

                // 11. IP Cloud DDNS, Backup & Power Management Page Entry
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SysBrightBlue.copy(alpha = 0.14f))
                                ) {
                                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = accentBlue)
                                }
                                Column {
                                    Text("السحابة والنسخ الاحتياطي والطاقة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                    Text(
                                        text = activeRouter?.cloudDdnsName?.takeIf { it.isNotBlank() } ?: "صفحة متكاملة للنسخ، استعادة الملفات، Cloud DDNS، والطاقة",
                                        fontSize = 11.sp,
                                        color = subtitleColor
                                    )
                                }
                            }

                            if (!activeRouter?.cloudDdnsName.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(activeRouter!!.cloudDdnsName))
                                        viewModel.snackbarMessage.value = "تم نسخ عنوان الكلاود إلى الحافظة"
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("tools_copy_cloud_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = accentBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(activeRouter!!.cloudDdnsName, color = accentBlue, fontSize = 12.sp)
                                }
                            }

                            Button(
                                onClick = { activeToolPage = ToolPageRoute.BACKUP_POWER },
                                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("tools_open_backup_power_page")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("فتح صفحة النسخ الاحتياطي والسحابة والطاقة", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ToolTileSpec(
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun ToolsGroupCard(
    title: String,
    count: Int,
    accentColor: Color,
    icon: ImageVector,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 22.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor)
                    )
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$count",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun TwoColumnToolGrid(
    items: List<ToolTileSpec>,
    innerBg: Color,
    titleColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    Surface(
                        onClick = item.onClick,
                        shape = RoundedCornerShape(14.dp),
                        color = innerBg,
                        border = BorderStroke(1.dp, item.accentColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 78.dp)
                            .testTag(item.testTag)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(item.accentColor.copy(alpha = 0.16f))
                            ) {
                                Icon(item.icon, contentDescription = item.title, tint = item.accentColor, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FeatureRowBannerCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    icon: ImageVector,
    accentColor: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = innerBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f))
            ) {
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = titleColor)
                Text(subtitle, fontSize = 10.sp, color = subtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.48f))
            ) {
                Text(
                    text = buttonLabel,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
}
