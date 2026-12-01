package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceStatus
import com.example.data.model.DeviceType
import com.example.data.model.NetworkDeviceEntity
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DeviceMapScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val devices by viewModel.allDevices.collectAsState()
    val onlineDevices by viewModel.onlineDevicesCount.collectAsState()
    val offlineDevices by viewModel.offlineDevicesCount.collectAsState()
    val maintenanceDevices by viewModel.maintenanceDevicesCount.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<DeviceType?>(null) }
    var showLinks by remember { mutableStateOf(true) }
    var isSatelliteMode by remember { mutableStateOf(true) }
    var selectedNodeName by remember { mutableStateOf<String?>(null) }
    var showHelpAccordion by remember { mutableStateOf(false) }

    val filteredDevices = devices.filter { d ->
        (selectedTypeFilter == null || d.type == selectedTypeFilter) &&
            (searchQuery.isBlank() || d.name.contains(searchQuery, ignoreCase = true) || d.ip.contains(searchQuery))
    }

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
        // 1. "شرح الاستخدام" Accordion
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
                        Text(
                            text = "خريطة تفاعلية تعرض توبولوجي شبكة الأبراج والراوترات ونقاط البث مع روابط الاتصال وحالات الأجهزة في الوقت الحقيقي.",
                            fontSize = 11.sp,
                            color = subtitleColor,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // 2. Search Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(royalBlue)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White)
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("بحث عن جهاز أو IP...", color = subtitleColor, fontSize = 12.sp) },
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
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Map Mode & Filters Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { isSatelliteMode = !isSatelliteMode },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSatelliteMode) royalBlue else cardBg,
                    border = BorderStroke(1.dp, if (isSatelliteMode) brightBlue else cardBorder),
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isSatelliteMode) "🛰️ القمر الصناعي" else "✨ خريطة النيون",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSatelliteMode) Color.White else titleColor
                        )
                    }
                }

                Surface(
                    onClick = { showLinks = !showLinks },
                    shape = RoundedCornerShape(20.dp),
                    color = if (showLinks) emeraldGreen else cardBg,
                    border = BorderStroke(1.dp, if (showLinks) emeraldGreen else cardBorder),
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "خطوط الربط ✓",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showLinks) Color.White else titleColor
                        )
                    }
                }
            }
        }

        // 4. Device Type Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TypeFilterChip(
                    title = "الكل",
                    isSelected = selectedTypeFilter == null,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    selectedColor = royalBlue,
                    onClick = { selectedTypeFilter = null },
                    modifier = Modifier.weight(1f)
                )
                TypeFilterChip(
                    title = "راوتر",
                    isSelected = selectedTypeFilter == DeviceType.ROUTER,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    selectedColor = royalBlue,
                    onClick = { selectedTypeFilter = DeviceType.ROUTER },
                    modifier = Modifier.weight(1f)
                )
                TypeFilterChip(
                    title = "برج",
                    isSelected = selectedTypeFilter == DeviceType.MAIN_TOWER,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    selectedColor = royalBlue,
                    onClick = { selectedTypeFilter = DeviceType.MAIN_TOWER },
                    modifier = Modifier.weight(1f)
                )
                TypeFilterChip(
                    title = "AP",
                    isSelected = selectedTypeFilter == DeviceType.AP,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    selectedColor = royalBlue,
                    onClick = { selectedTypeFilter = DeviceType.AP },
                    modifier = Modifier.weight(1f)
                )
                TypeFilterChip(
                    title = "مودم",
                    isSelected = selectedTypeFilter == DeviceType.MODEM,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    selectedColor = royalBlue,
                    onClick = { selectedTypeFilter = DeviceType.MODEM },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Status Badges Summary Bar
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "حالة الشبكة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LegendStatusDot(text = "متصل: $onlineDevices", color = emeraldGreen, textColor = subtitleColor)
                            LegendStatusDot(text = "منقطع: $offlineDevices", color = crimsonRed, textColor = subtitleColor)
                            LegendStatusDot(text = "تحذير: $maintenanceDevices", color = amberGold, textColor = subtitleColor)
                        }
                    }
                    Text(text = "يتم تحديث البيانات تلقائياً", fontSize = 9.sp, color = subtitleColor)
                }
            }
        }

        // 6. Interactive Network Canvas (kept high-contrast radar map)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1128)),
                border = BorderStroke(1.dp, Color(0xFF1E3A5F)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    NetworkTopologyCanvas(
                        routers = routers,
                        devices = filteredDevices,
                        showLinks = showLinks,
                        isSatellite = isSatelliteMode,
                        onNodeClick = { name -> selectedNodeName = name }
                    )

                    if (selectedNodeName != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "📍 تم اختيار: $selectedNodeName",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF60A5FA),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 7. Device Type Icons Legend Bar
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        TypeIconLegendItem(name = "برج", icon = Icons.Default.CellTower, color = emeraldGreen, textColor = titleColor)
                        TypeIconLegendItem(name = "راوتر", icon = Icons.Default.Dns, color = Color(0xFF7C3AED), textColor = titleColor)
                        TypeIconLegendItem(name = "AP", icon = Icons.Default.Wifi, color = brightBlue, textColor = titleColor)
                        TypeIconLegendItem(name = "مودم", icon = Icons.Default.Router, color = amberGold, textColor = titleColor)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text(text = "— — متصل", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = emeraldGreen)
                        Text(text = "— — ضعيف", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = amberGold)
                        Text(text = "— — منقطع", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = crimsonRed)
                    }
                }
            }
        }

        // 8. Help Guides for Setting Coordinates
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "📍 تحديد المواقع الجغرافية",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )

                    Surface(
                        color = innerBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "📱 للأجهزة: صفحة أجهزة الشبكة ← زر 📍 على الجهاز ← اختر الموقع",
                            fontSize = 11.sp,
                            color = accentBlue,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Surface(
                        color = innerBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "📡 للراوترات: صفحة راوترات MikroTik ← حقل الموقع ← 15.369,44.191",
                            fontSize = 11.sp,
                            color = emeraldGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TypeFilterChip(
    title: String,
    isSelected: Boolean,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) selectedColor else cardBg,
        border = if (isSelected) null else BorderStroke(1.dp, cardBorder),
        modifier = modifier.heightIn(min = 42.dp)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color.White else titleColor
            )
        }
    }
}

@Composable
fun LegendStatusDot(text: String, color: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = text, fontSize = 10.sp, color = textColor)
    }
}

@Composable
fun TypeIconLegendItem(
    name: String,
    icon: ImageVector,
    color: Color,
    textColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f))
                .border(1.dp, color, CircleShape)
        ) {
            Icon(imageVector = icon, contentDescription = name, tint = color, modifier = Modifier.size(18.dp))
        }
        Text(text = name, fontSize = 11.sp, color = textColor)
    }
}

@Composable
fun NetworkTopologyCanvas(
    routers: List<RouterEntity>,
    devices: List<NetworkDeviceEntity>,
    showLinks: Boolean,
    isSatellite: Boolean,
    onNodeClick: (String) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(routers, devices) {
                detectTapGestures { _ ->
                    onNodeClick("جهاز شبكة نشط")
                }
            }
    ) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val radius = size.minDimension * 0.38f

        val ringColor = if (isSatellite) Color(0xFF1E3A5F) else Color(0xFF134E4A)
        drawCircle(color = ringColor.copy(alpha = 0.4f), radius = radius, center = Offset(centerX, centerY), style = Stroke(width = 1.5f))
        drawCircle(color = ringColor.copy(alpha = 0.3f), radius = radius * 0.66f, center = Offset(centerX, centerY), style = Stroke(width = 1f))
        drawCircle(color = ringColor.copy(alpha = 0.2f), radius = radius * 0.33f, center = Offset(centerX, centerY), style = Stroke(width = 1f))

        val centerColor = Color(0xFF38BDF8)
        drawCircle(color = centerColor.copy(alpha = 0.25f), radius = 24f, center = Offset(centerX, centerY))
        drawCircle(color = centerColor, radius = 10f, center = Offset(centerX, centerY))

        val totalNodes = if (devices.isNotEmpty()) devices.size else if (routers.isNotEmpty()) routers.size else 4
        for (i in 0 until totalNodes) {
            val angle = (2 * Math.PI * i / totalNodes).toFloat()
            val nodeRadius = radius * (0.7f + (i % 3) * 0.12f)
            val nx = centerX + nodeRadius * cos(angle)
            val ny = centerY + nodeRadius * sin(angle)

            val device = devices.getOrNull(i)
            val isOnline = device?.status == DeviceStatus.ONLINE || (device == null && i % 2 == 0)
            val nodeColor = if (isOnline) Color(0xFF10B981) else Color(0xFFEF4444)

            if (showLinks) {
                drawLine(
                    color = if (isOnline) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFEF4444).copy(alpha = 0.4f),
                    start = Offset(centerX, centerY),
                    end = Offset(nx, ny),
                    strokeWidth = 2f,
                    pathEffect = if (!isOnline) PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) else null
                )
            }

            drawCircle(color = nodeColor.copy(alpha = 0.3f), radius = 16f, center = Offset(nx, ny))
            drawCircle(color = nodeColor, radius = 8f, center = Offset(nx, ny))
        }
    }
}
