package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RouterEntity

val SysDeepBlue = Color(0xFF0A2E8A)
val SysBrightBlue = Color(0xFF1553D6)
val SysRoyalNavy = Color(0xFF071E66)
val SysCrimson = Color(0xFFD90429)
val SysCrimsonSoft = Color(0xFFEF233C)
val SysEmerald = Color(0xFF10B981)
val SysAmber = Color(0xFFD97706)

@Composable
fun SystemModuleBackground(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgTop = if (isDarkTheme) Color(0xFF0A1228) else Color(0xFFEAF1FD)
    val bgMid = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF6F9FF)
    val bgBottom = if (isDarkTheme) Color(0xFF091022) else Color(0xFFEEF4FF)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val bottomRed = Path().apply {
                moveTo(0f, h * 0.92f)
                quadraticTo(w * 0.16f, h * 0.97f, w * 0.40f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = bottomRed,
                brush = Brush.linearGradient(
                    colors = listOf(SysCrimson.copy(alpha = 0.22f), SysCrimsonSoft.copy(alpha = 0.12f)),
                    start = Offset(0f, h * 0.92f),
                    end = Offset(w * 0.40f, h)
                )
            )

            val bottomBlue = Path().apply {
                moveTo(w, h * 0.91f)
                quadraticTo(w * 0.72f, h * 0.96f, w * 0.35f, h)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = bottomBlue,
                brush = Brush.linearGradient(
                    colors = listOf(SysBrightBlue.copy(alpha = 0.20f), SysRoyalNavy.copy(alpha = 0.14f)),
                    start = Offset(w, h * 0.91f),
                    end = Offset(w * 0.35f, h)
                )
            )
        }
        content()
    }
}

@Composable
fun SystemMenuGridTile(
    title: String,
    icon: ImageVector,
    iconBgLight: Color,
    iconBgDark: Color,
    iconTintLight: Color,
    iconTintDark: Color,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    val cardBg = if (isDarkTheme) Color(0xFF142240) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF263B66) else Color(0xFFE1EAF7)
    val labelColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    val iconBg = if (isDarkTheme) iconBgDark else iconBgLight
    val iconTint = if (isDarkTheme) iconTintDark else iconTintLight

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        shadowElevation = if (isDarkTheme) 2.dp else 3.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .height(106.dp)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(bottomEnd = 8.dp, topStart = 14.dp),
                    color = iconTint.copy(alpha = 0.14f),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = iconTint,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconBg,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(9.dp))

                Text(
                    text = title,
                    fontSize = 11.5.sp,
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
fun SystemRouterMiniBar(
    routers: List<RouterEntity>,
    selectedRouter: RouterEntity?,
    isSyncing: Boolean,
    isDarkTheme: Boolean,
    onSelectRouter: (RouterEntity) -> Unit,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDarkTheme) Color(0xFF142240) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF263B66) else Color(0xFFE1EAF7)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { expanded = true }
                            .testTag("system_router_selector")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentBlue.copy(alpha = 0.14f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Router, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedRouter?.name?.ifBlank { selectedRouter.host } ?: "اختر راوتر المايكروتيك",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedRouter?.host ?: "لا يوجد راوتر محدد",
                                fontSize = 10.sp,
                                color = subtitleColor,
                                maxLines = 1
                            )
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "اختيار الراوتر", tint = subtitleColor)
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        routers.forEach { r ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${r.name.ifBlank { r.host }} (${r.host})",
                                        fontWeight = if (r.id == selectedRouter?.id) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSelectRouter(r)
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalIconButton(
                    onClick = onSyncClick,
                    enabled = selectedRouter != null && !isSyncing,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accentBlue.copy(alpha = 0.14f),
                        contentColor = accentBlue
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("system_sync_btn")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accentBlue)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = "مزامنة البيانات", modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (isSyncing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = SysBrightBlue,
                    trackColor = cardBorder
                )
            }
        }
    }
}

@Composable
fun SystemSubViewTopBar(
    title: String,
    subtitle: String,
    isDarkTheme: Boolean,
    isSyncing: Boolean,
    onBackClick: () -> Unit,
    onSyncClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    Surface(
        color = cardBg,
        shadowElevation = 2.dp,
        border = BorderStroke(0.5.dp, cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("subview_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "العودة للقائمة",
                            tint = titleColor
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onSyncClick != null) {
                    IconButton(
                        onClick = onSyncClick,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("subview_sync_btn")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accentBlue)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = "تحديث", tint = accentBlue)
                        }
                    }
                }
            }
            if (isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SysBrightBlue)
            }
        }
    }
}
