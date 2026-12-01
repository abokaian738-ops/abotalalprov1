package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceStatus
import com.example.data.model.DeviceType
import com.example.data.model.NetworkDeviceEntity
import com.example.ui.DeviceFilter
import com.example.ui.TalalProViewModel

@Composable
fun NetworkDevicesScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val allDevices by viewModel.allDevices.collectAsState()
    val filteredDevices by viewModel.filteredDevices.collectAsState()
    val totalDevices by viewModel.totalDevicesCount.collectAsState()
    val onlineDevices by viewModel.onlineDevicesCount.collectAsState()
    val offlineDevices by viewModel.offlineDevicesCount.collectAsState()
    val maintenanceDevices by viewModel.maintenanceDevicesCount.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val searchQuery by viewModel.deviceSearchQuery.collectAsState()
    val activeFilter by viewModel.deviceFilter.collectAsState()

    var showHelpAccordion by remember { mutableStateOf(false) }

    val issuesCount = offlineDevices + maintenanceDevices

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أجهزة الشبكة",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = titleColor
                    )
                    Text(
                        text = "عرض وإدارة جميع الأبراج والمودمات والأجهزة المكتشفة",
                        fontSize = 11.sp,
                        color = subtitleColor
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brightBlue.copy(alpha = 0.14f))
                ) {
                    Icon(Icons.Default.DesktopWindows, contentDescription = null, tint = accentBlue, modifier = Modifier.size(20.dp))
                }
            }
        }

        // 2. 4 Top Stat Boxes
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeviceMetricBox(
                    title = "مشاكل الشبكة",
                    count = "$issuesCount",
                    unit = "جهاز",
                    color = amberGold,
                    icon = Icons.Default.Warning,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    modifier = Modifier.weight(1f)
                )
                DeviceMetricBox(
                    title = "غير متصلة",
                    count = "$offlineDevices",
                    unit = "جهاز",
                    color = crimsonRed,
                    icon = Icons.Default.Circle,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    modifier = Modifier.weight(1f)
                )
                DeviceMetricBox(
                    title = "متصلة",
                    count = "$onlineDevices",
                    unit = "جهاز",
                    color = emeraldGreen,
                    icon = Icons.Default.Circle,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    modifier = Modifier.weight(1f)
                )
                DeviceMetricBox(
                    title = "إجمالي الأجهزة",
                    count = "$totalDevices",
                    unit = "جهاز",
                    color = accentBlue,
                    icon = Icons.Default.DesktopWindows,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. "شرح الاستخدام" Accordion
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showHelpAccordion = !showHelpAccordion }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.HelpOutline, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                            Text(
                                text = "شرح الاستخدام",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue
                            )
                        }
                        Icon(
                            imageVector = if (showHelpAccordion) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = subtitleColor
                        )
                    }

                    AnimatedVisibility(visible = showHelpAccordion) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "• زر «كشف» / «استيراد النيبرز»: يقوم بجلب الأجهزة المجاورة من راوتر المايكروتيك مباشرة.",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                            Text(
                                text = "• زر «تفعيل Netwatch»: يرسل الأجهزة المختارة كأهداف مراقبة حية داخل نظام RouterOS.",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                            Text(
                                text = "• زر «تثبيت ARP»: يجعل عناوين الـ IP و MAC ثابتة في جدول ARP لمنع تعارض العناوين.",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }
                    }
                }
            }
        }

        // 4. Action Buttons Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActionPillButton(
                        text = "كشف",
                        icon = Icons.Default.Search,
                        bgColor = Color(0xFF059669),
                        onClick = { viewModel.showImportNeighborsDialog.value = true },
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        text = "+ إضافة جهاز",
                        bgColor = royalBlue,
                        onClick = { viewModel.showAddDeviceDialog.value = true },
                        modifier = Modifier.weight(1.2f)
                    )
                    ActionPillButton(
                        text = "تحديث Netwatch",
                        icon = Icons.Default.Sync,
                        bgColor = brightBlue,
                        onClick = { viewModel.showNetwatchSyncDialog.value = true },
                        modifier = Modifier.weight(1.4f)
                    )
                    ActionPillButton(
                        text = "تفعيل Netwatch",
                        icon = Icons.Default.Sensors,
                        bgColor = Color(0xFF1E3A8A),
                        onClick = { viewModel.showNetwatchSyncDialog.value = true },
                        modifier = Modifier.weight(1.4f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActionPillButton(
                        text = "مراقبة",
                        icon = Icons.Default.NotificationsActive,
                        bgColor = Color(0xFF334155),
                        onClick = { viewModel.refreshAll() },
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        text = "تحديث",
                        icon = Icons.Default.Sync,
                        bgColor = Color(0xFF0284C7),
                        onClick = { viewModel.refreshAll() },
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        text = "تثبيت ARP",
                        icon = Icons.Default.Lock,
                        bgColor = Color(0xFF0F766E),
                        onClick = {
                            val r = routers.firstOrNull()
                            val d = allDevices.firstOrNull()
                            if (r != null && d != null) {
                                viewModel.makeArpStatic(r, d)
                            }
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                    ActionPillButton(
                        text = "استيراد النيبرز",
                        icon = Icons.Default.Hub,
                        bgColor = Color(0xFF7C3AED),
                        onClick = { viewModel.showImportNeighborsDialog.value = true },
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }

        // 5. Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.deviceSearchQuery.value = it },
                placeholder = { Text("بحث بالاسم / IP / المسؤول / الراوتر...", color = subtitleColor, fontSize = 12.sp) },
                trailingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subtitleColor) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = titleColor,
                    unfocusedTextColor = titleColor,
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedBorderColor = brightBlue,
                    unfocusedBorderColor = cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("device_search_input")
            )
        }

        // 6. Filter Chips Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DeviceFilterChip(
                    label = "الكل ($totalDevices)",
                    isSelected = activeFilter == DeviceFilter.ALL,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    subtitleColor = subtitleColor,
                    selectedColor = royalBlue,
                    onClick = { viewModel.deviceFilter.value = DeviceFilter.ALL },
                    modifier = Modifier.weight(1f)
                )
                DeviceFilterChip(
                    label = "متصلة ($onlineDevices)",
                    icon = Icons.Default.Check,
                    isSelected = activeFilter == DeviceFilter.ONLINE,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    subtitleColor = subtitleColor,
                    selectedColor = emeraldGreen,
                    onClick = { viewModel.deviceFilter.value = DeviceFilter.ONLINE },
                    modifier = Modifier.weight(1.1f)
                )
                DeviceFilterChip(
                    label = "طافية ($offlineDevices)",
                    icon = Icons.Default.Close,
                    isSelected = activeFilter == DeviceFilter.OFFLINE,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    subtitleColor = subtitleColor,
                    selectedColor = crimsonRed,
                    onClick = { viewModel.deviceFilter.value = DeviceFilter.OFFLINE },
                    modifier = Modifier.weight(1.1f)
                )
                DeviceFilterChip(
                    label = "مشاكل ($issuesCount)",
                    icon = Icons.Default.Warning,
                    isSelected = activeFilter == DeviceFilter.ISSUES,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    subtitleColor = subtitleColor,
                    selectedColor = amberGold,
                    onClick = { viewModel.deviceFilter.value = DeviceFilter.ISSUES },
                    modifier = Modifier.weight(1.1f)
                )
            }
        }

        // 7. Device List or Empty State Box
        if (filteredDevices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا توجد أجهزة",
                            fontSize = 14.sp,
                            color = subtitleColor
                        )
                    }
                }
            }
        } else {
            items(filteredDevices) { device ->
                DeviceCardItem(
                    device = device,
                    cardBg = cardBg,
                    innerBg = innerBg,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    accentBlue = accentBlue,
                    emeraldGreen = emeraldGreen,
                    crimsonRed = crimsonRed,
                    onPing = { viewModel.pingDevice(device) },
                    onDelete = { viewModel.deleteDevice(device) }
                )
            }
        }
    }
}

@Composable
fun DeviceMetricBox(
    title: String,
    count: String,
    unit: String,
    color: Color,
    icon: ImageVector,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    subtitleColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(10.dp))
                Text(text = title, fontSize = 9.sp, color = color, maxLines = 1)
            }
            Text(text = count, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(text = unit, fontSize = 9.sp, color = subtitleColor)
        }
    }
}

@Composable
fun ActionPillButton(
    text: String,
    icon: ImageVector? = null,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DeviceFilterChip(
    label: String,
    icon: ImageVector? = null,
    isSelected: Boolean,
    cardBg: Color,
    cardBorder: Color,
    subtitleColor: Color,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) selectedColor else cardBg,
        border = if (isSelected) null else BorderStroke(1.dp, cardBorder),
        modifier = modifier.heightIn(min = 42.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else subtitleColor,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color.White else subtitleColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DeviceCardItem(
    device: NetworkDeviceEntity,
    cardBg: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    accentBlue: Color,
    emeraldGreen: Color,
    crimsonRed: Color,
    onPing: () -> Unit,
    onDelete: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(
            1.dp,
            if (device.status == DeviceStatus.ONLINE) emeraldGreen.copy(alpha = 0.5f) else crimsonRed.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (device.status) {
                                    DeviceStatus.ONLINE -> emeraldGreen
                                    DeviceStatus.OFFLINE -> crimsonRed
                                    else -> Color(0xFFD97706)
                                }
                            )
                    )
                    Column {
                        Text(
                            text = device.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Text(
                            text = "IP: ${device.ip}",
                            fontSize = 11.sp,
                            color = accentBlue
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val typeLabel = when (device.type) {
                        DeviceType.MAIN_TOWER -> "برج رئيسي"
                        DeviceType.ROUTER -> "راوتر"
                        DeviceType.AP -> "نقطة AP"
                        DeviceType.MODEM -> "مودم"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = innerBg
                    ) {
                        Text(
                            text = typeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = emeraldGreen,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    IconButton(onClick = onPing, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Refresh, contentDescription = "فحص Ping", tint = accentBlue, modifier = Modifier.size(18.dp))
                    }

                    Box {
                        IconButton(onClick = { expandedMenu = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.MoreVert, contentDescription = "خيارات", tint = subtitleColor, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = expandedMenu,
                            onDismissRequest = { expandedMenu = false },
                            modifier = Modifier.background(cardBg)
                        ) {
                            DropdownMenuItem(
                                text = { Text("فحص الاستجابة الآن", color = titleColor) },
                                onClick = {
                                    expandedMenu = false
                                    onPing()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حذف الجهاز", color = crimsonRed) },
                                onClick = {
                                    expandedMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (device.notes.isNotBlank() || device.manager.isNotBlank() || (device.pingMs > 0 && device.status == DeviceStatus.ONLINE)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (device.manager.isNotBlank()) {
                        Text(text = "المسؤول: ${device.manager}", fontSize = 10.sp, color = subtitleColor)
                    }
                    if (device.pingMs > 0 && device.status == DeviceStatus.ONLINE) {
                        Text(text = "الاستجابة: ${device.pingMs}ms", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = emeraldGreen)
                    }
                }
            }
        }
    }
}
