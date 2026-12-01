package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecialToolsScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val selectedRouter by viewModel.selectedToolsRouter.collectAsState()
    val isEnablingCloud by viewModel.isEnablingCloud.collectAsState()
    val cloudResult by viewModel.cloudOperationResult.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    val activeRouter = selectedRouter ?: routers.firstOrNull()

    LaunchedEffect(routers, selectedRouter) {
        if (selectedRouter == null && routers.isNotEmpty()) {
            viewModel.selectedToolsRouter.value = routers.first()
        }
    }

    // ABOTALAL CARDS Light/Dark Palette
    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val emeraldGreen = Color(0xFF10B981)
    val amberGold = Color(0xFFD97706)

    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    // Expandable inline sections
    var showPackagesSection by remember { mutableStateOf(false) }
    var showVlanSection by remember { mutableStateOf(false) }
    var showLogSection by remember { mutableStateOf(false) }

    // Interactive Tool Dialogs
    var activeQuerySpec by remember { mutableStateOf<SpecialToolQuerySpec?>(null) }
    var showPppoeDialog by remember { mutableStateOf(false) }
    var showHtmlDirDialog by remember { mutableStateOf(false) }
    var showFreeNetDialog by remember { mutableStateOf(false) }
    var showBluetoothBlockDialog by remember { mutableStateOf(false) }
    var showPingDialog by remember { mutableStateOf(false) }
    var addressListSpec by remember { mutableStateOf<Triple<String, String, Color>?>(null) }
    var confirmReboot by remember { mutableStateOf(false) }
    var confirmShutdown by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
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
                                        tint = royalBlue.takeIf { !isDarkTheme } ?: Color.White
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
                                        text = "التحكم الكامل بالباقات، الفيلانات، الجدار الناري، التشخيص، والشبكة",
                                        fontSize = 11.sp,
                                        color = subtitleColor
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brightBlue.copy(alpha = 0.14f),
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
                                                .background(if (activeRouter?.isOnline == true) emeraldGreen else amberGold)
                                        )
                                        Text(
                                            text = activeRouter?.let { "الراوتر: ${it.name} (${it.host})" } ?: "اختر راوتر للتنفيذ...",
                                            color = titleColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = accentBlue)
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

            // 2. إدارة الباقات (يوزرمانجر & هوتسبوت)
            item {
                ExpandableInlineCard(
                    title = "إدارة الباقات الشاملة (يوزرمانجر و هوتسبوت)",
                    subtitle = "إضافة، تعديل، تحديث، استيراد، وحذف الباقات مباشرة من الراوتر",
                    icon = Icons.Default.TableView,
                    accentColor = brightBlue,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    expanded = showPackagesSection,
                    onToggle = { showPackagesSection = !showPackagesSection },
                    testTag = "tools_expand_packages"
                ) {
                    PackageManagementContent(
                        viewModel = viewModel,
                        router = activeRouter,
                        initialMode = "USER_MANAGER",
                        isScrollableRoot = false
                    )
                }
            }

            // 3. إدارة الفيلانات (VLANs)
            item {
                ExpandableInlineCard(
                    title = "إدارة الفيلانات المتكاملة (VLANs)",
                    subtitle = "عرض، إضافة، تعديل، وتعيين عناوين IP للفيلانات",
                    icon = Icons.Default.Lan,
                    accentColor = royalBlue.takeIf { !isDarkTheme } ?: Color(0xFF818CF8),
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    expanded = showVlanSection,
                    onToggle = { showVlanSection = !showVlanSection },
                    testTag = "tools_expand_vlans"
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = innerBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.heightIn(max = 520.dp)) {
                            VlanManagementSection(viewModel = viewModel, router = activeRouter)
                        }
                    }
                }
            }

            // 4. سجل النظام والمشاكل بالعربية (Log)
            item {
                ExpandableInlineCard(
                    title = "سجل النظام والمشاكل بالعربية (Log)",
                    subtitle = "ترجمة ومراقبة جميع تنبيهات الراوتر وسجلات التطبيق",
                    icon = Icons.Default.Article,
                    accentColor = emeraldGreen,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    expanded = showLogSection,
                    onToggle = { showLogSection = !showLogSection },
                    testTag = "tools_expand_log"
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = innerBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.heightIn(max = 520.dp)) {
                            LogManagementSection(viewModel = viewModel, router = activeRouter)
                        }
                    }
                }
            }

            // 5. الربط والمميزات المتقدمة السريعة (6 بطاقات)
            item {
                ToolsGroupCard(
                    title = "الربط والمميزات المتقدمة السريعة",
                    count = 6,
                    accentColor = brightBlue,
                    icon = Icons.Default.Bolt,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureRowBannerCard(
                            title = "حسابات البروبانـد (PPPoE)",
                            subtitle = "إدارة مستخدمي PPPoE وحسابات البروبانـد",
                            buttonLabel = "دخول للإدارة",
                            icon = Icons.Default.Assessment,
                            accentColor = amberGold,
                            innerBg = innerBg,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            testTag = "tools_pppoe_btn",
                            onClick = { showPppoeDialog = true }
                        )
                        FeatureRowBannerCard(
                            title = "تغيير مجلد HTML للـ Hotspot",
                            subtitle = "تغيير مسار صفحة تسجيل الدخول للعملاء",
                            buttonLabel = "تغيير المجلد",
                            icon = Icons.Default.FolderOpen,
                            accentColor = emeraldGreen,
                            innerBg = innerBg,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            testTag = "tools_html_dir_btn",
                            onClick = { showHtmlDirDialog = true }
                        )
                        FeatureRowBannerCard(
                            title = "تفعيل الشبكة مجاناً (Free)",
                            subtitle = "تشغيل / إيقاف بوابة الكروت وفتح الشبكة مجاناً",
                            buttonLabel = "تحكم الآن",
                            icon = Icons.Default.Wifi,
                            accentColor = Color(0xFF7C3AED),
                            innerBg = innerBg,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            testTag = "tools_free_net_btn",
                            onClick = { showFreeNetDialog = true }
                        )
                        FeatureRowBannerCard(
                            title = "إيقاف مشاركة الإنترنت (بلوتوث)",
                            subtitle = "تفعيل / إلغاء منع المشاركة عبر الجوال (TTL=1)",
                            buttonLabel = "تطبيق TTL=1",
                            icon = Icons.Default.BluetoothDisabled,
                            accentColor = crimsonRed,
                            innerBg = innerBg,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            testTag = "tools_ttl_block_btn",
                            onClick = { showBluetoothBlockDialog = true }
                        )
                        FeatureRowBannerCard(
                            title = "عرض المنافذ واستهلاك الإنترنت",
                            subtitle = "مراقبة حركة المرور واستخدام البيانات لكل منفذ",
                            buttonLabel = "عرض المنافذ",
                            icon = Icons.Default.Speed,
                            accentColor = brightBlue,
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
                            border = BorderStroke(1.dp, brightBlue.copy(alpha = 0.35f)),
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
                                            .background(brightBlue.copy(alpha = 0.14f))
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
                                        colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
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

            // 6. مراقبة الأداء (6)
            item {
                val items = listOf(
                    ToolTileSpec("CPU / ذاكرة", Icons.Default.Memory, amberGold) {
                        activeQuerySpec = SpecialToolQuerySpec("المعالج والذاكرة (CPU / RAM)", "موارد النظام الفورية", "/system/resource/print", amberGold)
                    },
                    ToolTileSpec("مراقبة المرور", Icons.Default.Traffic, brightBlue) {
                        activeQuerySpec = SpecialToolQuerySpec("مراقبة حركة المرور والمنافذ", "حالة المنافذ والترافيك", "/interface/print", brightBlue)
                    },
                    ToolTileSpec("RouterBOARD", Icons.Default.DeveloperBoard, royalBlue.takeIf { !isDarkTheme } ?: Color(0xFF60A5FA)) {
                        activeQuerySpec = SpecialToolQuerySpec("معلومات عتاد RouterBOARD", "الموديل والسيريال والفيرموير", "/system/routerboard/print", brightBlue)
                    },
                    ToolTileSpec("اتصالات نشطة", Icons.Default.Link, Color(0xFF7C3AED)) {
                        activeQuerySpec = SpecialToolQuerySpec("الاتصالات النشطة حالياً", "Active Hotspot & Connections", "/ip/hotspot/active/print", Color(0xFF7C3AED))
                    },
                    ToolTileSpec("صحة الجهاز", Icons.Default.HealthAndSafety, Color(0xFF0F766E)) {
                        activeQuerySpec = SpecialToolQuerySpec("صحة الراوتر والحرارة والجهد", "درجة الحرارة والفولتية", "/system/health/print", Color(0xFF0F766E))
                    },
                    ToolTileSpec("الموارد", Icons.Default.SettingsInputComponent, emeraldGreen) {
                        activeQuerySpec = SpecialToolQuerySpec("تقرير الموارد والتخزين", "الأقراص ومدة التشغيل", "/system/resource/print", emeraldGreen)
                    }
                )
                ToolsGroupCard(
                    title = "مراقبة الأداء",
                    count = 6,
                    accentColor = brightBlue,
                    icon = Icons.Default.BarChart,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    TwoColumnToolGrid(items, innerBg, titleColor)
                }
            }

            // 7. أدوات التشخيص (10)
            item {
                val items = listOf(
                    ToolTileSpec("اختبار النطاق", Icons.Default.Speed, amberGold) {
                        activeQuerySpec = SpecialToolQuerySpec("منافذ وسرعات النطاق", "Interface Traffic Stats", "/interface/print stats", amberGold)
                    },
                    ToolTileSpec("Ping", Icons.Default.NetworkPing, brightBlue) {
                        showPingDialog = true
                    },
                    ToolTileSpec("تنقيط الحزم", Icons.Default.TrackChanges, Color(0xFFDB2777)) {
                        activeQuerySpec = SpecialToolQuerySpec("طوابير الحزم (Queues)", "Packet & Rate Control", "/queue/simple/print", Color(0xFFDB2777))
                    },
                    ToolTileSpec("Torch", Icons.Default.FlashOn, Color(0xFF7C3AED)) {
                        activeQuerySpec = SpecialToolQuerySpec("مراقب الاتصال الحية (Connections)", "Live Firewall Connections", "/ip/firewall/connection/print", Color(0xFF7C3AED))
                    },
                    ToolTileSpec("مراقبة الشبكة", Icons.Default.Visibility, crimsonRed) {
                        activeQuerySpec = SpecialToolQuerySpec("أداة Netwatch لمراقبة العقد", "فحص استجابة الخوادم", "/tool/netwatch/print", crimsonRed)
                    },
                    ToolTileSpec("الرسوم البيانية", Icons.Default.Timeline, Color(0xFF0284C7)) {
                        activeQuerySpec = SpecialToolQuerySpec("الرسوم البيانية لحركة الشبكة", "Tool Graphing Interfaces", "/tool/graphing/interface/print", Color(0xFF0284C7))
                    },
                    ToolTileSpec("بريد إلكتروني", Icons.Default.Email, Color(0xFF64748B)) {
                        activeQuerySpec = SpecialToolQuerySpec("إعدادات البريد الإلكتروني (E-mail)", "SMTP Router Configuration", "/tool/e-mail/print", Color(0xFF64748B))
                    },
                    ToolTileSpec("أجهزة البث (Neighbor)", Icons.Default.Sensors, crimsonRed) {
                        activeQuerySpec = SpecialToolQuerySpec("الأجهزة المجاورة والمبثوثة (MNDP/CDP)", "Discovered Neighbors", "/ip/neighbor/print", crimsonRed)
                    },
                    ToolTileSpec("SMS", Icons.Default.Sms, Color(0xFF7C3AED)) {
                        activeQuerySpec = SpecialToolQuerySpec("رسائل وإعدادات SMS", "RouterOS SMS Tool", "/tool/sms/print", Color(0xFF7C3AED))
                    },
                    ToolTileSpec("Fetch", Icons.Default.DownloadForOffline, emeraldGreen) {
                        activeQuerySpec = SpecialToolQuerySpec("جلب الملفات والأوامر (Fetch & Files)", "قائمة ملفات الراوتر", "/file/print", emeraldGreen)
                    }
                )
                ToolsGroupCard(
                    title = "أدوات التشخيص (Tools)",
                    count = 10,
                    accentColor = royalBlue.takeIf { !isDarkTheme } ?: accentBlue,
                    icon = Icons.Default.Build,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    TwoColumnToolGrid(items, innerBg, titleColor)
                }
            }

            // 8. جدار الحماية (6)
            item {
                val items = listOf(
                    ToolTileSpec("قواعد NAT", Icons.Default.CompareArrows, amberGold) {
                        activeQuerySpec = SpecialToolQuerySpec("قواعد NAT والتوجيه", "/ip/firewall/nat", "/ip/firewall/nat/print", amberGold)
                    },
                    ToolTileSpec("قواعد التصفية", Icons.Default.FilterList, crimsonRed) {
                        activeQuerySpec = SpecialToolQuerySpec("قواعد التصفية (Filter Rules)", "/ip/firewall/filter", "/ip/firewall/filter/print", crimsonRed)
                    },
                    ToolTileSpec("المواقع المحجوبة", Icons.Default.WebAssetOff, brightBlue) {
                        activeQuerySpec = SpecialToolQuerySpec("المواقع والنطاقات المحجوبة (DNS Static)", "/ip/dns/static", "/ip/dns/static/print", brightBlue)
                    },
                    ToolTileSpec("قواعد Mangle", Icons.Default.Code, emeraldGreen) {
                        activeQuerySpec = SpecialToolQuerySpec("قواعد Mangle وتعديل الحزم", "/ip/firewall/mangle", "/ip/firewall/mangle/print", emeraldGreen)
                    },
                    ToolTileSpec("الاتصالات النشطة", Icons.Default.Link, Color(0xFF0284C7)) {
                        activeQuerySpec = SpecialToolQuerySpec("تتبع الاتصالات (Firewall Connections)", "Top Connections", "/ip/firewall/connection/print", Color(0xFF0284C7))
                    },
                    ToolTileSpec("بروتوكولات Layer7", Icons.Default.Layers, Color(0xFF7C3AED)) {
                        activeQuerySpec = SpecialToolQuerySpec("تصفية التطبيقات (Layer7 Protocol)", "/ip/firewall/layer7-protocol", "/ip/firewall/layer7-protocol/print", Color(0xFF7C3AED))
                    }
                )
                ToolsGroupCard(
                    title = "جدار الحماية (Firewall)",
                    count = 6,
                    accentColor = crimsonRed,
                    icon = Icons.Default.Security,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    TwoColumnToolGrid(items, innerBg, titleColor)
                }
            }

            // 9. قوائم الحظر والعبور (2)
            item {
                val items = listOf(
                    ToolTileSpec("القائمة البيضاء (Whitelist)", Icons.Default.Verified, emeraldGreen) {
                        addressListSpec = Triple("whitelist", "إدارة القائمة البيضاء (Whitelist)", emeraldGreen)
                    },
                    ToolTileSpec("القائمة السوداء (Blacklist)", Icons.Default.Block, crimsonRed) {
                        addressListSpec = Triple("blacklist", "إدارة القائمة السوداء (Blacklist)", crimsonRed)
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

            // 10. إدارة النطاق الترددي Queue (1)
            item {
                val items = listOf(
                    ToolTileSpec("إدارة استهلاك البيانات (Queues)", Icons.Default.Timer, brightBlue) {
                        activeQuerySpec = SpecialToolQuerySpec("تحديد السرعات (Simple Queues)", "مراقبة الاستهلاك والسرعات", "/queue/simple/print", brightBlue)
                    }
                )
                ToolsGroupCard(
                    title = "إدارة النطاق الترددي (Queue)",
                    count = 1,
                    accentColor = amberGold,
                    icon = Icons.Default.Speed,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    TwoColumnToolGrid(items, innerBg, titleColor)
                }
            }

            // 11. إدارة النظام (System - 4)
            item {
                val items = listOf(
                    ToolTileSpec("سجلات النظام", Icons.Default.History, Color(0xFF64748B)) {
                        showLogSection = true
                        viewModel.loadRouterLogs(activeRouter)
                    },
                    ToolTileSpec("المستخدمون والصلاحيات", Icons.Default.ManageAccounts, brightBlue) {
                        activeQuerySpec = SpecialToolQuerySpec("مستخدمو وصلاحيات النظام", "/user/print", "/user/print", brightBlue)
                    },
                    ToolTileSpec("إعادة تشغيل", Icons.Default.RestartAlt, crimsonRed) {
                        confirmReboot = true
                    },
                    ToolTileSpec("نسخ احتياطي", Icons.Default.CloudUpload, emeraldGreen) {
                        activeRouter?.let { r ->
                            viewModel.backupRouter(r, "ABOTALAL_CARDS_${System.currentTimeMillis()}")
                        }
                    }
                )
                ToolsGroupCard(
                    title = "إدارة النظام (System)",
                    count = 4,
                    accentColor = amberGold,
                    icon = Icons.Default.Settings,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    TwoColumnToolGrid(items, innerBg, titleColor)
                }
            }

            // 12. إعدادات الشبكة (IP - 9)
            item {
                val items = listOf(
                    ToolTileSpec("خادم DHCP", Icons.Default.Dns, amberGold) {
                        activeQuerySpec = SpecialToolQuerySpec("خوادم DHCP Server", "/ip/dhcp-server/print", "/ip/dhcp-server/print", amberGold)
                    },
                    ToolTileSpec("IP Addresses", Icons.Default.Router, emeraldGreen) {
                        activeQuerySpec = SpecialToolQuerySpec("عناوين الآيبي على المنافذ", "/ip/address/print", "/ip/address/print", emeraldGreen)
                    },
                    ToolTileSpec("DHCP Leases", Icons.Default.FormatListBulleted, Color(0xFFDB2777)) {
                        activeQuerySpec = SpecialToolQuerySpec("الأجهزة الموزع لها IP (DHCP Leases)", "/ip/dhcp-server/lease/print", "/ip/dhcp-server/lease/print", Color(0xFFDB2777))
                    },
                    ToolTileSpec("المزود للخدمة DHCP", Icons.Default.Code, Color(0xFF7C3AED)) {
                        activeQuerySpec = SpecialToolQuerySpec("عميل المزود (DHCP Client)", "/ip/dhcp-client/print", "/ip/dhcp-client/print", Color(0xFF7C3AED))
                    },
                    ToolTileSpec("NAT", Icons.Default.Public, crimsonRed) {
                        activeQuerySpec = SpecialToolQuerySpec("جدار NAT والمشاركة", "/ip/firewall/nat/print", "/ip/firewall/nat/print", crimsonRed)
                    },
                    ToolTileSpec("خادم DNS", Icons.Default.Storage, Color(0xFF0284C7)) {
                        activeQuerySpec = SpecialToolQuerySpec("إعدادات خادم DNS", "/ip/dns/print", "/ip/dns/print", Color(0xFF0284C7))
                    },
                    ToolTileSpec("مجموعات العناوين", Icons.Default.Pool, Color(0xFF64748B)) {
                        activeQuerySpec = SpecialToolQuerySpec("نطاقات توزيع الآيبي (IP Pool)", "/ip/pool/print", "/ip/pool/print", Color(0xFF64748B))
                    },
                    ToolTileSpec("جدار الحماية", Icons.Default.Security, Color(0xFF7C3AED)) {
                        activeQuerySpec = SpecialToolQuerySpec("ملخص جدار الحماية (Filter)", "/ip/firewall/filter/print", "/ip/firewall/filter/print", Color(0xFF7C3AED))
                    },
                    ToolTileSpec("ARP", Icons.Default.SettingsEthernet, brightBlue) {
                        activeQuerySpec = SpecialToolQuerySpec("جدول العناوين الفيزيائية (ARP Table)", "/ip/arp/print", "/ip/arp/print", brightBlue)
                    }
                )
                ToolsGroupCard(
                    title = "إعدادات الشبكة (IP)",
                    count = 9,
                    accentColor = emeraldGreen,
                    icon = Icons.Default.Wifi,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor
                ) {
                    TwoColumnToolGrid(items, innerBg, titleColor)
                }
            }

            // 13. IP Cloud DDNS & Shutdown Card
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
                                    .background(brightBlue.copy(alpha = 0.14f))
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, tint = accentBlue)
                            }
                            Column {
                                Text("تفعيل سحابة MikroTik Cloud DDNS", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                Text(
                                    text = activeRouter?.cloudDdnsName?.takeIf { it.isNotBlank() } ?: "ربط الراوتر عن بُعد بنقرة واحدة",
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

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { activeRouter?.let { viewModel.enableCloudDdns(it) } },
                                enabled = !isEnablingCloud && activeRouter != null,
                                colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tools_enable_cloud_btn")
                            ) {
                                Text(if (isEnablingCloud) "جاري التفعيل..." else "تفعيل الكلاود", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            }

                            Button(
                                onClick = { confirmShutdown = true },
                                enabled = activeRouter != null,
                                colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tools_shutdown_btn")
                            ) {
                                Text("إيقاف تشغيل الراوتر", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            }
                        }

                        cloudResult?.let { msg ->
                            Text(text = msg, color = emeraldGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    activeQuerySpec?.let { spec ->
        LiveRouterCommandViewerDialog(
            viewModel = viewModel,
            router = activeRouter,
            spec = spec,
            isDarkTheme = isDarkTheme,
            onDismiss = { activeQuerySpec = null }
        )
    }

    if (showPppoeDialog) {
        PppoeBroadbandDialog(
            viewModel = viewModel,
            router = activeRouter,
            isDarkTheme = isDarkTheme,
            onDismiss = { showPppoeDialog = false }
        )
    }

    if (showHtmlDirDialog) {
        HotspotHtmlDirDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { showHtmlDirDialog = false },
            onApply = { dir ->
                viewModel.setHotspotHtmlDirectory(activeRouter, dir)
                showHtmlDirDialog = false
            }
        )
    }

    if (showFreeNetDialog) {
        FreeNetworkControlDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { showFreeNetDialog = false },
            onToggleFree = { enable ->
                viewModel.toggleFreeNetworkMode(activeRouter, enable)
                showFreeNetDialog = false
            }
        )
    }

    if (showBluetoothBlockDialog) {
        BluetoothSharingControlDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { showBluetoothBlockDialog = false },
            onToggleBlock = { block ->
                viewModel.toggleBluetoothSharingBlock(activeRouter, block)
                showBluetoothBlockDialog = false
            }
        )
    }

    if (showPingDialog) {
        PingToolDialog(
            viewModel = viewModel,
            router = activeRouter,
            isDarkTheme = isDarkTheme,
            onDismiss = { showPingDialog = false }
        )
    }

    addressListSpec?.let { (listName, title, color) ->
        AddressListManagerDialog(
            viewModel = viewModel,
            router = activeRouter,
            listName = listName,
            title = title,
            accentColor = color,
            isDarkTheme = isDarkTheme,
            onDismiss = { addressListSpec = null }
        )
    }

    if (confirmReboot && activeRouter != null) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            containerColor = cardBg,
            titleContentColor = titleColor,
            textContentColor = subtitleColor,
            title = { Text("إعادة تشغيل [${activeRouter.name}]") },
            text = { Text("هل تريد إرسال أمر إعادة التشغيل الفوري إلى الراوتر؟") },
            confirmButton = {
                Button(
                    onClick = { viewModel.rebootRouter(activeRouter); confirmReboot = false },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إعادة تشغيل الآن", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { confirmReboot = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إلغاء", color = titleColor) }
            }
        )
    }

    if (confirmShutdown && activeRouter != null) {
        AlertDialog(
            onDismissRequest = { confirmShutdown = false },
            containerColor = cardBg,
            titleContentColor = titleColor,
            textContentColor = subtitleColor,
            title = { Text("⚠️ إيقاف تشغيل [${activeRouter.name}]") },
            text = { Text("تحذير: سيؤدي هذا الأمر إلى إيقاف تشغيل الراوتر بالكامل (/system/shutdown).") },
            confirmButton = {
                Button(
                    onClick = { viewModel.shutdownRouter(activeRouter); confirmShutdown = false },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إيقاف تشغيل الآن", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { confirmShutdown = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إلغاء", color = titleColor) }
            }
        )
    }
}

private data class ToolTileSpec(
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

@Composable
private fun ExpandableInlineCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    subtitleColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (expanded) accentColor.copy(alpha = 0.6f) else cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggle)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.14f))
                    ) {
                        Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        Text(subtitle, fontSize = 11.sp, color = subtitleColor)
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "طي القسم" else "فتح القسم",
                    tint = accentColor
                )
            }

            AnimatedVisibility(visible = expanded) {
                content()
            }
        }
    }
}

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
