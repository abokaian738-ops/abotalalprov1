package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.ConnectionScreenTab
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel

private enum class CatalogCategory(val label: String) {
    ALL("الكل"),
    SYSTEMS("الأنظمة والشبكة"),
    FINANCE("المالية والتقارير"),
    ACTIONS("إجراءات سريعة")
}

private data class FeaturedCatalogEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val category: CatalogCategory,
    val badge: String? = null,
    val testTag: String,
    val onSelect: () -> Unit
)

@Composable
fun FeaturedToolsCatalogDialog(
    viewModel: TalalProViewModel,
    routersCount: Int,
    devicesCount: Int,
    isDarkTheme: Boolean,
    onOpenBackgroundMonitor: () -> Unit,
    onDismiss: () -> Unit
) {
    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val borderCol = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CatalogCategory.ALL) }

    val entries = remember(routersCount, devicesCount, isDarkTheme) {
        listOf(
            // الأقسام الرئيسية والأنظمة الموجودة في التطبيق والقائمة الجانبية
            FeaturedCatalogEntry(
                id = "dashboard",
                title = "لوحة القيادة المباشرة",
                subtitle = "المراقبة الفورية ومؤشرات أداء الراوتر والشبكة",
                icon = Icons.Default.GridView,
                accent = brightBlue,
                category = CatalogCategory.SYSTEMS,
                badge = "$routersCount راوتر",
                testTag = "featured_item_dashboard",
                onSelect = { viewModel.setTab(ScreenTab.DASHBOARD); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "services",
                title = "مركز الخدمات الشامل",
                subtitle = "دليل كافة خدمات الأنظمة وإدارة المايكروتيك",
                icon = Icons.Default.Apps,
                accent = royalBlue,
                category = CatalogCategory.SYSTEMS,
                testTag = "featured_item_services",
                onSelect = { viewModel.setTab(ScreenTab.SERVICES); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "routers",
                title = "راوترات MikroTik",
                subtitle = "عرض وإدارة حالة الراوترات المسجلة ومراقبة الأداء",
                icon = Icons.Default.Dns,
                accent = brightBlue,
                category = CatalogCategory.SYSTEMS,
                badge = "$routersCount مسجل",
                testTag = "featured_item_routers",
                onSelect = { viewModel.setTab(ScreenTab.ROUTERS); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "add_cards",
                title = "إنشاء وإضافة الكروت",
                subtitle = "توليد دفعات الكروت وإضافتها للسيرفر وطباعتها PDF",
                icon = Icons.Default.AddCard,
                accent = crimsonRed,
                category = CatalogCategory.SYSTEMS,
                badge = "توليد وطباعة",
                testTag = "featured_item_add_cards",
                onSelect = { viewModel.setTab(ScreenTab.ADD_CARDS); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "user_manager",
                title = "قسم اليوزرمانجر (User Manager)",
                subtitle = "إدارة كروت وباقات وحدود اليوزرمانجر على v6 و v7",
                icon = Icons.Default.CreditCard,
                accent = brightBlue,
                category = CatalogCategory.SYSTEMS,
                badge = "v6 & v7",
                testTag = "featured_item_user_manager",
                onSelect = { viewModel.setTab(ScreenTab.USER_MANAGER); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "hotspot",
                title = "قسم الهوتسبوت (Hotspot)",
                subtitle = "المستخدمون، البروفايلات، الجلسات النشطة وصفحة الدخول",
                icon = Icons.Default.WifiTethering,
                accent = Color(0xFFD97706),
                category = CatalogCategory.SYSTEMS,
                badge = "مستخدمون وجلسات",
                testTag = "featured_item_hotspot",
                onSelect = {
                    viewModel.requestedHotspotTabIndex.value = 0
                    viewModel.setTab(ScreenTab.HOTSPOT)
                    onDismiss()
                }
            ),
            FeaturedCatalogEntry(
                id = "active_users",
                title = "المتصلون الآن (Active Users)",
                subtitle = "مراقبة الجلسات الحية وطرد وحظر وتجديد المتصلين",
                icon = Icons.Default.Sensors,
                accent = Color(0xFF10B981),
                category = CatalogCategory.SYSTEMS,
                badge = "بث مباشر",
                testTag = "featured_item_active_users",
                onSelect = { viewModel.setTab(ScreenTab.ACTIVE_USERS); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "card_designer",
                title = "مصمم وقوالب الكروت",
                subtitle = "تصميم قوالب الكروت الاحترافية وتصدير أوراق PDF A4",
                icon = Icons.Default.Style,
                accent = Color(0xFF7C3AED),
                category = CatalogCategory.SYSTEMS,
                badge = "طباعة PDF",
                testTag = "featured_item_card_designer",
                onSelect = { viewModel.setTab(ScreenTab.CARD_DESIGNER); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "ports_devices",
                title = "المنافذ وقطع التوزيع",
                subtitle = "مراقبة الترافيك اللحظي للمنافذ وقطع التوزيع المتصلة",
                icon = Icons.Default.SettingsEthernet,
                accent = Color(0xFF0284C7),
                category = CatalogCategory.SYSTEMS,
                badge = "مراقبة الترافيك",
                testTag = "featured_item_ports",
                onSelect = { viewModel.setTab(ScreenTab.PORTS_AND_DEVICES); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "devices",
                title = "أجهزة الشبكة والأبراج",
                subtitle = "مراقبة الأبراج، فحص Ping واستيراد أجهزة Neighbors",
                icon = Icons.Default.Hub,
                accent = brightBlue,
                category = CatalogCategory.SYSTEMS,
                badge = "$devicesCount جهاز",
                testTag = "featured_item_devices",
                onSelect = { viewModel.setTab(ScreenTab.DEVICES); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "map",
                title = "خريطة الشبكة والتوبولوجي",
                subtitle = "تتبع مواقع الأبراج، مسارات الربط ومخطط الشبكة",
                icon = Icons.Default.Map,
                accent = Color(0xFF0D9488),
                category = CatalogCategory.SYSTEMS,
                testTag = "featured_item_map",
                onSelect = { viewModel.setTab(ScreenTab.MAP); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "tools",
                title = "أدوات خاصة وصيانة (Tools)",
                subtitle = "السكربتات، تنصيب اليوزرمانجر، الفيلان، قياس السرعة والنسخ",
                icon = Icons.Default.Build,
                accent = Color(0xFF10B981),
                category = CatalogCategory.SYSTEMS,
                badge = "الشاملة",
                testTag = "featured_item_tools",
                onSelect = { viewModel.setTab(ScreenTab.TOOLS); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "telegram",
                title = "ربط وتنبيهات تليجرام",
                subtitle = "إعداد تنبيهات البوت وسكربت إشعارات الراوتر الفورية",
                icon = Icons.Default.Send,
                accent = Color(0xFF0284C7),
                category = CatalogCategory.SYSTEMS,
                badge = "بوت وتنبيهات",
                testTag = "featured_item_telegram",
                onSelect = { viewModel.setTab(ScreenTab.TELEGRAM); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "adv_telegram",
                title = "بوت تليجرام المتقدم (Pro)",
                subtitle = "كلاود تليجرام، بيع الكروت الآلي وكشف المشاركة",
                icon = Icons.Default.AutoAwesome,
                accent = Color(0xFF7C3AED),
                category = CatalogCategory.SYSTEMS,
                badge = "Pro Cloud",
                testTag = "featured_item_adv_telegram",
                onSelect = { viewModel.setTab(ScreenTab.ADVANCED_TELEGRAM); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "assistant",
                title = "المساعد الشبكي الذكي",
                subtitle = "تحليل أعطال المايكروتيك، أوامر التيرمنال والاستشارات",
                icon = Icons.Default.SmartToy,
                accent = royalBlue,
                category = CatalogCategory.SYSTEMS,
                testTag = "featured_item_assistant",
                onSelect = { viewModel.setTab(ScreenTab.ASSISTANT); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "issues",
                title = "تشخيص ومشاكل الشبكة",
                subtitle = "مراقبة الانقطاعات وأخطاء الراوترات والأجهزة",
                icon = Icons.Default.Shield,
                accent = crimsonRed,
                category = CatalogCategory.SYSTEMS,
                testTag = "featured_item_issues",
                onSelect = { viewModel.setTab(ScreenTab.ISSUES); onDismiss() }
            ),

            // المالية والتقارير والإعدادات
            FeaturedCatalogEntry(
                id = "expenses",
                title = "المصروفات",
                subtitle = "تقييد ومراجعة مصروفات الشبكة والصيانة اليومية",
                icon = Icons.Default.ReceiptLong,
                accent = crimsonRed,
                category = CatalogCategory.FINANCE,
                testTag = "featured_item_expenses",
                onSelect = { viewModel.setTab(ScreenTab.EXPENSES); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "finance",
                title = "الحسابات المالية",
                subtitle = "صافي الأرباح وسجل المبيعات والمصروفات الشامل",
                icon = Icons.Default.AccountBalanceWallet,
                accent = Color(0xFF059669),
                category = CatalogCategory.FINANCE,
                testTag = "featured_item_finance",
                onSelect = { viewModel.setTab(ScreenTab.FINANCE); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "activity",
                title = "الأنشطة الحديثة",
                subtitle = "سجل كافة العمليات والتعديلات المنفذة على الراوترات",
                icon = Icons.Default.History,
                accent = brightBlue,
                category = CatalogCategory.FINANCE,
                testTag = "featured_item_activity",
                onSelect = { viewModel.setTab(ScreenTab.ACTIVITY); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "reports",
                title = "التقارير والإحصائيات",
                subtitle = "ملخص الراوترات والكروت والأداء المالي العام",
                icon = Icons.Default.Assessment,
                accent = Color(0xFF0284C7),
                category = CatalogCategory.FINANCE,
                testTag = "featured_item_reports",
                onSelect = { viewModel.setTab(ScreenTab.REPORTS); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "profile",
                title = "الملف الشخصي والإعدادات",
                subtitle = "المظهر الليلي، النسخ المشفرة، معرف الجهاز والأصوات",
                icon = Icons.Default.Person,
                accent = royalBlue,
                category = CatalogCategory.FINANCE,
                testTag = "featured_item_profile",
                onSelect = { viewModel.setTab(ScreenTab.PROFILE); onDismiss() }
            ),
            FeaturedCatalogEntry(
                id = "help",
                title = "الإرشاد والمساعدة",
                subtitle = "دليل تفعيل API والكلاود والتوافق مع v6 و v7",
                icon = Icons.Default.SupportAgent,
                accent = crimsonRed,
                category = CatalogCategory.FINANCE,
                testTag = "featured_item_help",
                onSelect = { viewModel.setTab(ScreenTab.HELP); onDismiss() }
            ),

            // إجراءات سريعة من القائمة الجانبية
            FeaturedCatalogEntry(
                id = "action_bg_monitor",
                title = "المراقبة بالخلفية وإشعار الحالة",
                subtitle = "تفعيل المراقبة الدائمة وإشعار شريط الحالة للأبراج",
                icon = Icons.Default.NotificationsActive,
                accent = brightBlue,
                category = CatalogCategory.ACTIONS,
                testTag = "featured_action_bg_monitor",
                onSelect = { onDismiss(); onOpenBackgroundMonitor() }
            ),
            FeaturedCatalogEntry(
                id = "action_notifications",
                title = "سجل التنبيهات وإعدادات الصوت",
                subtitle = "مراجعة التنبيهات غير المقروءة واختبار نغمة الإنذار",
                icon = Icons.Default.Notifications,
                accent = Color(0xFFD97706),
                category = CatalogCategory.ACTIONS,
                testTag = "featured_action_notifications",
                onSelect = { onDismiss(); viewModel.showNotificationsDialog.value = true }
            ),
            FeaturedCatalogEntry(
                id = "action_cloud_guide",
                title = "دليل ربط MikroTik Cloud",
                subtitle = "خطوات الربط البعيد وإعدادات DDNS للوصول السريع",
                icon = Icons.Default.Cloud,
                accent = Color(0xFF0284C7),
                category = CatalogCategory.ACTIONS,
                testTag = "featured_action_cloud_guide",
                onSelect = { onDismiss(); viewModel.showCloudGuideDialog.value = true }
            ),
            FeaturedCatalogEntry(
                id = "action_add_device",
                title = "إضافة برج أو جهاز",
                subtitle = "إضافة نقطة وصول أو سويتش للمراقبة بالشبكة",
                icon = Icons.Default.AddCircleOutline,
                accent = Color(0xFF10B981),
                category = CatalogCategory.ACTIONS,
                testTag = "featured_action_add_device",
                onSelect = { onDismiss(); viewModel.showAddDeviceDialog.value = true }
            ),
            FeaturedCatalogEntry(
                id = "action_sync",
                title = "فحص ومزامنة الشبكة الآن",
                subtitle = "تحديث فوري لكافة بيانات الراوتر والكروت والأجهزة",
                icon = Icons.Default.Sync,
                accent = brightBlue,
                category = CatalogCategory.ACTIONS,
                testTag = "featured_action_sync",
                onSelect = { onDismiss(); viewModel.refreshAll() }
            ),
            FeaturedCatalogEntry(
                id = "action_connection",
                title = "شاشة الاتصال والراوترات المسجلة",
                subtitle = "التبديل بين الراوترات المحفوظة أو إدخال راوتر جديد",
                icon = Icons.Default.Router,
                accent = crimsonRed,
                category = CatalogCategory.ACTIONS,
                testTag = "featured_action_connection",
                onSelect = {
                    onDismiss()
                    viewModel.openConnectionScreen(ConnectionScreenTab.REGISTERED_ROUTERS)
                }
            )
        )
    }

    val filteredEntries = remember(entries, searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val catMatch = selectedCategory == CatalogCategory.ALL || entry.category == selectedCategory
            val qMatch = q.isEmpty() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.subtitle.contains(q, ignoreCase = true) ||
                (entry.badge?.contains(q, ignoreCase = true) == true)
            catMatch && qMatch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = bgColor,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.88f)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Royal Blue Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(royalBlue, brightBlue)))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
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
                                    color = Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesomeMosaic,
                                            contentDescription = "الأدوات المميزة",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "الأدوات المميزة",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "جميع أقسام وأدوات وإجراءات تطبيق ABOTALAL CARDS (${entries.size})",
                                        fontSize = 11.sp,
                                        color = Color(0xFFDBEAFE),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("featured_catalog_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إغلاق",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث عن أي قسم أو أداة أو إجراء...", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = brightBlue)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = cardBg,
                                unfocusedContainerColor = cardBg,
                                focusedBorderColor = brightBlue,
                                unfocusedBorderColor = borderCol
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("featured_catalog_search")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CatalogCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = {
                                        Text(
                                            text = cat.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier.testTag("featured_cat_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredEntries.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, borderCol),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SearchOff,
                                            contentDescription = null,
                                            tint = subtitleColor,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "لا توجد أقسام مطابقة لبحثك",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredEntries, key = { it.id }) { item ->
                                Surface(
                                    onClick = item.onSelect,
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, borderCol),
                                    shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag(item.testTag)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = item.accent.copy(alpha = if (isDarkTheme) 0.22f else 0.12f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = item.title,
                                                    tint = if (isDarkTheme) item.accent.copy(alpha = 0.9f) else item.accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = item.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (item.badge != null) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = item.accent.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = item.badge,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = item.accent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = item.subtitle,
                                                fontSize = 11.sp,
                                                color = subtitleColor,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "فتح",
                                            tint = subtitleColor,
                                            modifier = Modifier.size(18.dp)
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
}
