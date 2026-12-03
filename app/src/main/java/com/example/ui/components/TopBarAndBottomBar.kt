package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.ui.ScreenTab
import com.example.ui.theme.*

private val HeaderDeepBlue = Color(0xFF0A2E8A)
private val HeaderBrightBlue = Color(0xFF1553D6)
private val HeaderRoyalNavy = Color(0xFF071E66)
private val HeaderCrimson = Color(0xFFD90429)
private val HeaderCrimsonSoft = Color(0xFFEF233C)

@Composable
fun UnifiedAppTopBrandBar(
    isOnline: Boolean,
    networkName: String,
    isDarkTheme: Boolean,
    onRebootClick: () -> Unit,
    onSwitchRouterClick: () -> Unit,
    onToggleThemeClick: () -> Unit,
    onGlobeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgTop = if (isDarkTheme) Color(0xFF0A1228) else Color(0xFFEAF1FD)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bgTop)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            val topLeftRed = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.38f, 0f)
                quadraticTo(w * 0.16f, h * 0.50f, 0f, h * 0.98f)
                close()
            }
            drawPath(
                path = topLeftRed,
                brush = Brush.linearGradient(
                    colors = listOf(HeaderCrimson, HeaderCrimsonSoft),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.3f, h)
                )
            )

            val topLeftBlue = Path().apply {
                moveTo(0f, h * 0.48f)
                quadraticTo(w * 0.19f, h * 0.36f, w * 0.42f, 0f)
                lineTo(w * 0.28f, 0f)
                quadraticTo(w * 0.12f, h * 0.28f, 0f, h * 0.74f)
                close()
            }
            drawPath(
                path = topLeftBlue,
                brush = Brush.linearGradient(
                    colors = listOf(HeaderBrightBlue, HeaderDeepBlue),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.42f, h * 0.6f)
                )
            )

            val topRightBlue = Path().apply {
                moveTo(w, 0f)
                lineTo(w * 0.65f, 0f)
                quadraticTo(w * 0.85f, h * 0.35f, w, h * 0.70f)
                close()
            }
            drawPath(
                path = topRightBlue,
                brush = Brush.linearGradient(
                    colors = listOf(HeaderBrightBlue.copy(alpha = 0.22f), HeaderDeepBlue.copy(alpha = 0.35f)),
                    start = Offset(w * 0.65f, 0f),
                    end = Offset(w, h * 0.7f)
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Right in RTL: Online status pill + Network name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isOnline) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                    border = BorderStroke(
                        1.dp,
                        if (isOnline) Color(0xFF34D399) else Color(0xFFF87171)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isOnline) "متصل" else "غير متصل",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOnline) Color(0xFF065F46) else Color(0xFF991B1B)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) Color(0xFF10B981) else HeaderCrimson)
                        )
                    }
                }

                Text(
                    text = networkName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDarkTheme) Color.White else HeaderRoyalNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_network_name")
                )
            }

            // Center: Crown/Wing Logo + ABOTALAL CARDS
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White,
                        border = BorderStroke(0.8.dp, HeaderBrightBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo_img),
                            contentDescription = "ABOTALAL CARDS",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.5.dp)
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = if (isDarkTheme) Color(0xFF93C5FD) else HeaderDeepBlue,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("ABOTALAL ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = HeaderCrimson,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("CARDS")
                                }
                            },
                            fontSize = 11.sp,
                            maxLines = 1,
                            modifier = Modifier.testTag("home_brand_title")
                        )
                    }
                }
            }

            // Left in RTL: 4 Circular Action Buttons (Power, Exit/Switch, Theme Moon, Globe/Drawer)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                UnifiedHeaderCircleIconButton(
                    icon = Icons.Default.PowerSettingsNew,
                    contentDescription = "إعادة تشغيل الراوتر",
                    tint = HeaderCrimson,
                    isFilledBlue = false,
                    isDarkTheme = isDarkTheme,
                    onClick = onRebootClick,
                    testTag = "home_power_button"
                )
                UnifiedHeaderCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "تبديل الراوتر",
                    tint = HeaderCrimson,
                    isFilledBlue = false,
                    isDarkTheme = isDarkTheme,
                    onClick = onSwitchRouterClick,
                    testTag = "home_switch_router_button"
                )
                UnifiedHeaderCircleIconButton(
                    icon = if (isDarkTheme) Icons.Default.WbSunny else Icons.Default.NightsStay,
                    contentDescription = "تبديل المظهر",
                    tint = if (isDarkTheme) Color(0xFFFBBF24) else HeaderDeepBlue,
                    isFilledBlue = false,
                    isDarkTheme = isDarkTheme,
                    onClick = onToggleThemeClick,
                    testTag = "home_theme_button"
                )
                UnifiedHeaderCircleIconButton(
                    icon = Icons.Default.Language,
                    contentDescription = "القائمة والشبكة",
                    tint = Color.White,
                    isFilledBlue = true,
                    isDarkTheme = isDarkTheme,
                    onClick = onGlobeClick,
                    testTag = "home_menu_globe_button"
                )
            }
        }
    }
}

@Composable
private fun UnifiedHeaderCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    isFilledBlue: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(34.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isFilledBlue) {
                        Brush.verticalGradient(listOf(HeaderBrightBlue, HeaderDeepBlue))
                    } else {
                        SolidColor(if (isDarkTheme) Color(0xFF1A294D) else Color.White)
                    }
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
fun UnifiedRebootConfirmDialog(
    router: RouterEntity,
    onDismiss: () -> Unit,
    onConfirmReboot: () -> Unit,
    onSwitchRouter: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFEE2E2),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = HeaderCrimson,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = "إدارة الطاقة والراوتر",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = HeaderRoyalNavy
                )
                Text(
                    text = "الراوتر النشط: ${router.name.ifBlank { router.host }} (${router.host})\nهل تريد إعادة تشغيل الراوتر أو العودة لشاشة الاتصال؟",
                    fontSize = 12.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSwitchRouter,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("شاشة الاتصال", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onConfirmReboot,
                        colors = ButtonDefaults.buttonColors(containerColor = HeaderCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("إعادة التشغيل", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("إلغاء", color = Color(0xFF64748B))
                }
            }
        }
    }
}

@Composable
fun TalalProTopBar(
    soundEnabled: Boolean,
    unreadAlertsCount: Int,
    isDarkTheme: Boolean = false,
    onToggleDrawer: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenConnectionScreen: () -> Unit,
    onBackToDashboard: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val barBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val barContent = if (isDarkTheme) Color.White else TextPrimaryLight
    val pillBg = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF3F7FF)
    val iconTint = if (isDarkTheme) Color.White else Color(0xFF0A2E8A)
    val mutedText = if (isDarkTheme) Color(0xFF94A3B8) else TextSecondaryLight

    Surface(
        color = barBg,
        contentColor = barContent,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onBackToDashboard != null) {
                    IconButton(
                        onClick = onBackToDashboard,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBg)
                            .testTag("topbar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع للرئيسية",
                            tint = iconTint
                        )
                    }
                }
                // Menu Icon
                IconButton(
                    onClick = onToggleDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pillBg)
                        .testTag("drawer_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "القائمة",
                        tint = iconTint
                    )
                }
            }

            // Center group: Sound toggle + Notifications
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Sound Toggle Button
                Surface(
                    onClick = onToggleSound,
                    shape = RoundedCornerShape(20.dp),
                    color = if (soundEnabled) {
                        if (isDarkTheme) Color(0xFF3B0764) else Color(0xFFEDE9FE)
                    } else pillBg,
                    border = borderIf(soundEnabled, Color(0xFF8B5CF6), 1.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("toggle_sound_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "الصوت",
                            tint = if (soundEnabled) Color(0xFF8B5CF6) else mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (soundEnabled) "صوت مفعّل" else "صوت صامت",
                            color = if (soundEnabled) {
                                if (isDarkTheme) Color(0xFFDDD6FE) else Color(0xFF6D28D9)
                            } else mutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Notifications Button
                Surface(
                    onClick = onOpenNotifications,
                    shape = RoundedCornerShape(20.dp),
                    color = if (unreadAlertsCount > 0) {
                        if (isDarkTheme) Color(0xFF064E3B) else Color(0xFFDCFCE7)
                    } else pillBg,
                    border = borderIf(unreadAlertsCount > 0, Color(0xFF10B981), 1.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("notifications_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadAlertsCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFFD90429),
                                        contentColor = Color.White
                                    ) {
                                        Text(text = "$unreadAlertsCount", fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "التنبيهات",
                                tint = if (unreadAlertsCount > 0) Color(0xFF10B981) else mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "التنبيهات",
                            color = if (unreadAlertsCount > 0) {
                                if (isDarkTheme) Color(0xFFA7F3D0) else Color(0xFF047857)
                            } else mutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Switch / Return to Router Connection Screen Pill
            Surface(
                onClick = onOpenConnectionScreen,
                shape = RoundedCornerShape(20.dp),
                color = if (isDarkTheme) Color(0xFF1D3366) else Color(0xFFDBEAFE),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("switch_router_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Router,
                        contentDescription = "تبديل الراوتر",
                        tint = if (isDarkTheme) Color(0xFF60A5FA) else Color(0xFF1553D6),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "الاتصال",
                        color = if (isDarkTheme) Color.White else Color(0xFF0A2E8A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun HomeFloatingBottomBar(
    currentTab: ScreenTab,
    isDarkTheme: Boolean,
    onTabSelected: (ScreenTab) -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barBg = if (isDarkTheme) Color(0xFF142240) else Color.White
    val barBorder = if (isDarkTheme) Color(0xFF263B66) else Color(0xFFE2E8F0)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // White Rounded Floating Bar
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = barBg,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, barBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FloatingBottomNavItem(
                    icon = Icons.Default.Home,
                    label = "الرئيسية",
                    isSelected = currentTab == ScreenTab.DASHBOARD,
                    isDarkTheme = isDarkTheme,
                    onClick = { onTabSelected(ScreenTab.DASHBOARD) },
                    testTag = "bottom_tab_home",
                    modifier = Modifier.weight(1f)
                )

                FloatingBottomNavItem(
                    icon = Icons.Default.Wifi,
                    label = "الخدمات",
                    isSelected = currentTab == ScreenTab.SERVICES,
                    isDarkTheme = isDarkTheme,
                    onClick = { onTabSelected(ScreenTab.SERVICES) },
                    testTag = "bottom_tab_services",
                    modifier = Modifier.weight(1f)
                )

                // Center Spacer reserved for protruding crimson + FAB
                Spacer(modifier = Modifier.width(66.dp))

                FloatingBottomNavItem(
                    icon = Icons.Default.Assessment,
                    label = "التقارير",
                    isSelected = currentTab == ScreenTab.REPORTS,
                    isDarkTheme = isDarkTheme,
                    onClick = { onTabSelected(ScreenTab.REPORTS) },
                    testTag = "bottom_tab_reports",
                    modifier = Modifier.weight(1f)
                )

                FloatingBottomNavItem(
                    icon = Icons.Default.Person,
                    label = "الملف",
                    isSelected = currentTab == ScreenTab.PROFILE,
                    isDarkTheme = isDarkTheme,
                    onClick = { onTabSelected(ScreenTab.PROFILE) },
                    testTag = "bottom_tab_profile",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Protruding Center Crimson '+' FAB
        Surface(
            onClick = onQuickAddClick,
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 10.dp,
            border = BorderStroke(3.dp, if (isDarkTheme) Color(0xFF0F172A) else Color.White),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-16).dp)
                .size(58.dp)
                .testTag("bottom_fab_add")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFEF233C), Color(0xFFB91C1C))
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "إضافة سريعة",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeBg = Brush.verticalGradient(listOf(Color(0xFFD90429), Color(0xFF9F1239)))
    val inactiveTint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF0A2E8A)
    val inactiveText = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF1E293B)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 5.dp, horizontal = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isSelected) {
                    Modifier.background(activeBg)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) Color.White else inactiveTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) Color.White else inactiveText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TalalProBottomBar(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        contentColor = TextPrimaryLight,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItemLight(
                icon = Icons.Default.GridView,
                label = "لوحة القيادة",
                isSelected = currentTab == ScreenTab.DASHBOARD,
                onClick = { onTabSelected(ScreenTab.DASHBOARD) },
                testTag = "tab_dashboard"
            )

            BottomNavItemLight(
                icon = Icons.Default.Dns,
                label = "الراوترات",
                isSelected = currentTab == ScreenTab.ROUTERS,
                onClick = { onTabSelected(ScreenTab.ROUTERS) },
                testTag = "tab_routers"
            )

            BottomNavItemLight(
                icon = Icons.Default.Hub,
                label = "أجهزة الشبكة",
                isSelected = currentTab == ScreenTab.DEVICES,
                onClick = { onTabSelected(ScreenTab.DEVICES) },
                testTag = "tab_devices"
            )

            BottomNavItemLight(
                icon = Icons.Default.Map,
                label = "الخريطة",
                isSelected = currentTab == ScreenTab.MAP,
                onClick = { onTabSelected(ScreenTab.MAP) },
                testTag = "tab_map"
            )

            BottomNavItemLight(
                icon = Icons.Default.SmartToy,
                label = "المساعد",
                isSelected = currentTab == ScreenTab.ASSISTANT,
                onClick = { onTabSelected(ScreenTab.ASSISTANT) },
                testTag = "tab_assistant"
            )

            BottomNavItemLight(
                icon = Icons.Default.Shield,
                label = "المشاكل",
                isSelected = currentTab == ScreenTab.ISSUES,
                onClick = { onTabSelected(ScreenTab.ISSUES) },
                testTag = "tab_issues"
            )
        }
    }
}

@Composable
private fun BottomNavItemLight(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimaryBlue.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) PrimaryBlue else TextMutedLight,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) PrimaryBlue else TextSecondaryLight,
            maxLines = 1
        )
    }
}

private fun borderIf(condition: Boolean, color: Color, width: androidx.compose.ui.unit.Dp): androidx.compose.foundation.BorderStroke? {
    return if (condition) androidx.compose.foundation.BorderStroke(width, color) else null
}
