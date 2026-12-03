package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.RouterEntity
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.theme.*

@Composable
fun SideDrawerContent(
    viewModel: TalalProViewModel,
    onNavigate: (ScreenTab) -> Unit,
    onOpenConnectionScreen: () -> Unit,
    onOpenBackgroundMonitor: () -> Unit = {},
    onCloseDrawer: () -> Unit
) {
    val activeRouter by viewModel.activeRouter.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val devices by viewModel.allDevices.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val drawerBg = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    ModalDrawerSheet(
        drawerContainerColor = drawerBg,
        drawerContentColor = titleColor,
        modifier = Modifier.width(320.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(royalBlue, brightBlue)))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.size(48.dp)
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
                        Column {
                            Text(
                                text = "ABOTALAL CARDS",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "الإصدار v3.0 - نظام إدارة المايكروتيك",
                                fontSize = 11.sp,
                                color = Color(0xFFDBEAFE)
                            )
                        }
                    }

                    ActiveRouterDrawerCard(
                        activeRouter = activeRouter,
                        routerCount = routers.size,
                        deviceCount = devices.size
                    )
                }
            }

            Text(
                text = "الأقسام الرئيسية والخدمات",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = subtitleColor,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            DrawerNavTabItem(
                icon = Icons.Default.GridView,
                title = "لوحة القيادة المباشرة",
                isSelected = currentTab == ScreenTab.DASHBOARD,
                badge = "${routers.size} راوتر",
                badgeColor = accentBlue,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_dashboard",
                onClick = { onNavigate(ScreenTab.DASHBOARD); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Dns,
                title = "راوترات MikroTik",
                isSelected = currentTab == ScreenTab.ROUTERS,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_routers",
                onClick = { onNavigate(ScreenTab.ROUTERS); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.AddCard,
                title = "إنشاء وإضافة الكروت",
                isSelected = currentTab == ScreenTab.ADD_CARDS,
                badge = "توليد وطباعة",
                badgeColor = crimsonRed,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_add_cards",
                onClick = { onNavigate(ScreenTab.ADD_CARDS); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.CreditCard,
                title = "قسم اليوزر مانجر (User Manager)",
                isSelected = currentTab == ScreenTab.USER_MANAGER,
                badge = "كروت وباقات",
                badgeColor = accentBlue,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_um",
                onClick = { onNavigate(ScreenTab.USER_MANAGER); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.WifiTethering,
                title = "قسم الهوت سبوت (Hotspot)",
                isSelected = currentTab == ScreenTab.HOTSPOT,
                badge = "مستخدمين وجلسات",
                badgeColor = Color(0xFFD97706),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_hotspot",
                onClick = { onNavigate(ScreenTab.HOTSPOT); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Sensors,
                title = "المتصلون الآن (Active Users)",
                isSelected = currentTab == ScreenTab.ACTIVE_USERS,
                badge = "بث مباشر",
                badgeColor = Color(0xFF10B981),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_active_users",
                onClick = { onNavigate(ScreenTab.ACTIVE_USERS); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Style,
                title = "مصمم وقوالب الكروت",
                isSelected = currentTab == ScreenTab.CARD_DESIGNER,
                badge = "طباعة PDF",
                badgeColor = Color(0xFF7C3AED),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_designer",
                onClick = { onNavigate(ScreenTab.CARD_DESIGNER); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.SettingsEthernet,
                title = "المنافذ وقطع التوزيع",
                isSelected = currentTab == ScreenTab.PORTS_AND_DEVICES,
                badge = "مراقبة الترافيك",
                badgeColor = Color(0xFF0284C7),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_ports",
                onClick = { onNavigate(ScreenTab.PORTS_AND_DEVICES); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Hub,
                title = "أجهزة الشبكة والأبراج",
                isSelected = currentTab == ScreenTab.DEVICES,
                badge = "${devices.size} جهاز",
                badgeColor = accentBlue,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_devices",
                onClick = { onNavigate(ScreenTab.DEVICES); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Map,
                title = "خريطة الشبكة والتوبولوجي",
                isSelected = currentTab == ScreenTab.MAP,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_map",
                onClick = { onNavigate(ScreenTab.MAP); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Build,
                title = "أدوات خاصة وصيانة (Tools)",
                isSelected = currentTab == ScreenTab.TOOLS,
                badge = "الشاملة",
                badgeColor = Color(0xFF10B981),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_tools",
                onClick = { onNavigate(ScreenTab.TOOLS); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Send,
                title = "ربط وتنبيهات تليجرام",
                isSelected = currentTab == ScreenTab.TELEGRAM,
                badge = "بوت وتنبيهات",
                badgeColor = Color(0xFF0284C7),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_telegram",
                onClick = { onNavigate(ScreenTab.TELEGRAM); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.AutoAwesome,
                title = "بوت تليجرام المتقدم (Pro)",
                isSelected = currentTab == ScreenTab.ADVANCED_TELEGRAM,
                badge = "Pro Cloud",
                badgeColor = Color(0xFF7C3AED),
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_adv_telegram",
                onClick = { onNavigate(ScreenTab.ADVANCED_TELEGRAM); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.SmartToy,
                title = "المساعد الشبكي الذكي",
                isSelected = currentTab == ScreenTab.ASSISTANT,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_assistant",
                onClick = { onNavigate(ScreenTab.ASSISTANT); onCloseDrawer() }
            )

            DrawerNavTabItem(
                icon = Icons.Default.Shield,
                title = "تشخيص ومشاكل الشبكة",
                isSelected = currentTab == ScreenTab.ISSUES,
                titleColor = titleColor,
                accentColor = accentBlue,
                testTag = "drawer_nav_issues",
                onClick = { onNavigate(ScreenTab.ISSUES); onCloseDrawer() }
            )

            HorizontalDivider(color = cardBorder, modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "إجراءات سريعة",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = subtitleColor,
                modifier = Modifier.padding(start = 4.dp)
            )

            DrawerActionItem(
                icon = Icons.Default.NotificationsActive,
                title = "المراقبة بالخلفية وإشعار الحالة",
                color = accentBlue,
                iconTint = accentBlue,
                testTag = "drawer_action_bg_monitor",
                onClick = {
                    onCloseDrawer()
                    onOpenBackgroundMonitor()
                }
            )

            DrawerActionItem(
                icon = Icons.Default.Notifications,
                title = "سجل التنبيهات وإعدادات الصوت",
                color = titleColor,
                iconTint = accentBlue,
                testTag = "drawer_action_notifications",
                onClick = {
                    onCloseDrawer()
                    viewModel.showNotificationsDialog.value = true
                }
            )

            DrawerActionItem(
                icon = Icons.Default.Cloud,
                title = "دليل ربط MikroTik Cloud",
                color = titleColor,
                iconTint = accentBlue,
                testTag = "drawer_action_cloud_guide",
                onClick = {
                    onCloseDrawer()
                    viewModel.showCloudGuideDialog.value = true
                }
            )

            DrawerActionItem(
                icon = Icons.Default.AddCircleOutline,
                title = "إضافة برج أو جهاز",
                color = titleColor,
                iconTint = accentBlue,
                testTag = "drawer_action_add_device",
                onClick = {
                    onCloseDrawer()
                    viewModel.showAddDeviceDialog.value = true
                }
            )

            DrawerActionItem(
                icon = Icons.Default.Sync,
                title = "فحص ومزامنة الشبكة الآن",
                color = titleColor,
                iconTint = accentBlue,
                testTag = "drawer_action_sync",
                onClick = {
                    onCloseDrawer()
                    viewModel.refreshAll()
                }
            )

            DrawerActionItem(
                icon = Icons.Default.Router,
                title = "شاشة الاتصال والراوترات المسجلة",
                color = crimsonRed,
                iconTint = crimsonRed,
                testTag = "drawer_action_connection",
                onClick = {
                    onCloseDrawer()
                    onOpenConnectionScreen()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Developer Info Card
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "إعداد وتصميم وتطوير المنظومة:",
                        fontSize = 10.sp,
                        color = subtitleColor
                    )
                    Text(
                        text = "عبدالحميد داوؤد",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = accentBlue, modifier = Modifier.size(13.dp))
                        Text(
                            text = "778215553 - 700897775",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ActiveRouterDrawerCard(
    activeRouter: RouterEntity?,
    routerCount: Int,
    deviceCount: Int
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.28f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Dns, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        text = activeRouter?.name?.ifBlank { activeRouter.host } ?: "وضع التصفح المحلي",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (activeRouter?.isOnline == true) Color(0xFF10B981) else Color(0xFF3B82F6)
                ) {
                    Text(
                        text = if (activeRouter?.isOnline == true) "متصل" else "جاهز",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            if (activeRouter != null) {
                Text(
                    text = "${activeRouter.host}:${activeRouter.port} • ${activeRouter.username}",
                    fontSize = 10.sp,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📡 $routerCount راوتر مسجل",
                    fontSize = 9.sp,
                    color = Color(0xFFE2E8F0)
                )
                Text(
                    text = "•",
                    fontSize = 9.sp,
                    color = Color(0xFF94A3B8)
                )
                Text(
                    text = "🏢 $deviceCount برج وجهاز",
                    fontSize = 9.sp,
                    color = Color(0xFFE2E8F0)
                )
            }
        }
    }
}

@Composable
private fun DrawerNavTabItem(
    icon: ImageVector,
    title: String,
    isSelected: Boolean,
    badge: String? = null,
    badgeColor: Color = Color(0xFF1553D6),
    titleColor: Color = Color(0xFF071E66),
    accentColor: Color = Color(0xFF1553D6),
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) accentColor else titleColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) accentColor else titleColor,
                modifier = Modifier.weight(1f)
            )
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerActionItem(
    icon: ImageVector,
    title: String,
    color: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
    }
}
