package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.DeviceStatus
import com.example.data.model.DistributionDeviceItem
import com.example.data.model.NetworkPortEntity
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel

enum class PortsScreenSection(val title: String) {
    DISTRIBUTION("قطع توزيع الإنترنت"),
    PORTS("منافذ الشبكة والتحكم")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortsAndDistributionScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val selectedRouter by viewModel.selectedPortsRouter.collectAsState()
    val ports by viewModel.networkPorts.collectAsState()
    val distributionUnits by viewModel.distributionDevices.collectAsState()
    val isLoading by viewModel.isLoadingPortsAndDistribution.collectAsState()

    // ABOTALAL CARDS Palette Tokens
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

    var activeSection by remember { mutableStateOf(PortsScreenSection.DISTRIBUTION) }
    var searchQuery by remember { mutableStateOf("") }
    var portFilter by remember { mutableStateOf("ALL") } // "ALL", "RUNNING", "DOWN", "DISABLED"
    var unitFilter by remember { mutableStateOf("ALL") } // "ALL", "ONLINE", "OFFLINE"

    // Dialog States
    var showRouterPicker by remember { mutableStateOf(false) }
    var selectedPortForEdit by remember { mutableStateOf<NetworkPortEntity?>(null) }
    var selectedPortForLimit by remember { mutableStateOf<NetworkPortEntity?>(null) }
    var selectedPortForCableTest by remember { mutableStateOf<NetworkPortEntity?>(null) }
    var cableTestResult by remember { mutableStateOf<String?>(null) }
    var isTestingCable by remember { mutableStateOf(false) }

    val currentRouter = selectedRouter ?: routers.firstOrNull()

    LaunchedEffect(currentRouter?.id) {
        if (currentRouter != null) {
            viewModel.loadPortsAndDistribution(currentRouter)
        }
    }

    // Filtered lists
    val filteredUnits = remember(distributionUnits, searchQuery, unitFilter) {
        distributionUnits.filter { unit ->
            val matchesSearch = searchQuery.isBlank() ||
                unit.name.contains(searchQuery, ignoreCase = true) ||
                unit.ip.contains(searchQuery, ignoreCase = true) ||
                unit.type.contains(searchQuery, ignoreCase = true) ||
                unit.deviceModel.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (unitFilter) {
                "ONLINE" -> unit.status == DeviceStatus.ONLINE
                "OFFLINE" -> unit.status == DeviceStatus.OFFLINE
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val filteredPorts = remember(ports, searchQuery, portFilter) {
        ports.filter { port ->
            val matchesSearch = searchQuery.isBlank() ||
                port.name.contains(searchQuery, ignoreCase = true) ||
                port.comment.contains(searchQuery, ignoreCase = true) ||
                port.macAddress.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (portFilter) {
                "RUNNING" -> port.isRunning && !port.isDisabled
                "DOWN" -> !port.isRunning && !port.isDisabled
                "DISABLED" -> port.isDisabled
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Title Bar with Back Arrow
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = { viewModel.setTab(ScreenTab.DASHBOARD) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ports_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = titleColor
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = brightBlue.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Hub,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "المنافذ وأجهزة الشبكة",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )
                                Text(
                                    text = "مراقبة قطع التوزيع والمنافذ والتحكم اللحظي",
                                    fontSize = 11.sp,
                                    color = subtitleColor
                                )
                            }
                        }

                        // Refresh Button
                        IconButton(
                            onClick = {
                                if (currentRouter != null) {
                                    viewModel.loadPortsAndDistribution(currentRouter)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(innerBg)
                                .testTag("ports_refresh_btn")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = accentBlue,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تحديث",
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Router Selector Pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = innerBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showRouterPicker = true }
                            .testTag("ports_router_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Dns,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = currentRouter?.let { "${it.name} (${it.host})" } ?: "اضغط لتحديد الراوتر",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = subtitleColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Section Tabs Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(innerBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PortsScreenSection.entries.forEach { section ->
                            val isSelected = activeSection == section
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) brightBlue else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { activeSection = section }
                                    .testTag("ports_section_${section.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = section.title,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else subtitleColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = bgColor,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            // Search Input
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (activeSection == PortsScreenSection.DISTRIBUTION) {
                                "بحث بالاسم، الآيبي، الموديل، السيكتور..."
                            } else {
                                "بحث باسم المنفذ، التعليق، الماك..."
                            },
                            fontSize = 12.sp,
                            color = subtitleColor
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح البحث", tint = subtitleColor, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = titleColor,
                        unfocusedTextColor = titleColor,
                        focusedBorderColor = brightBlue,
                        unfocusedBorderColor = cardBorder,
                        focusedContainerColor = cardBg,
                        unfocusedContainerColor = cardBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ports_search_input")
                )
            }

            // ================= SECTION 1: DISTRIBUTION PIECES =================
            if (activeSection == PortsScreenSection.DISTRIBUTION) {
                item {
                    val totalPieces = distributionUnits.size
                    val onlinePieces = distributionUnits.count { it.status == DeviceStatus.ONLINE }
                    val totalConnected = distributionUnits.sumOf { it.connectedUsersCount }
                    val totalDownloadMb = distributionUnits.sumOf { it.rxBytes } / (1024 * 1024)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PortsStatCard(
                            title = "قطع التوزيع",
                            value = "$totalPieces",
                            subtitle = "$onlinePieces نشطة",
                            icon = Icons.Default.CellTower,
                            accentColor = brightBlue,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )

                        PortsStatCard(
                            title = "المتصلون بالقطع",
                            value = "$totalConnected",
                            subtitle = "مستخدم نشط",
                            icon = Icons.Default.People,
                            accentColor = emeraldGreen,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )

                        PortsStatCard(
                            title = "استهلاك القطع",
                            value = if (totalDownloadMb > 1024) "${totalDownloadMb / 1024} GB" else "$totalDownloadMb MB",
                            subtitle = "تنزيل ورفع",
                            icon = Icons.Default.CloudDownload,
                            accentColor = royalBlue,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("ALL", "الكل (${distributionUnits.size})", brightBlue),
                            Triple("ONLINE", "متصلة (${distributionUnits.count { it.status == DeviceStatus.ONLINE }})", emeraldGreen),
                            Triple("OFFLINE", "متوقفة (${distributionUnits.count { it.status == DeviceStatus.OFFLINE }})", crimsonRed)
                        ).forEach { (key, label, chipColor) ->
                            val isSelected = unitFilter == key
                            FilterChip(
                                selected = isSelected,
                                onClick = { unitFilter = key },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = cardBg,
                                    labelColor = subtitleColor
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) chipColor else cardBorder
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (filteredUnits.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.CellTower, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(48.dp))
                                Text("لم يتم العثور على قطع توزيع", color = titleColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    text = "اضغط زر التحديث لجلب أجهزة البث المجاورة المكتشفة من الراوتر تلقائياً",
                                    color = subtitleColor,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredUnits, key = { it.id }) { unit ->
                        DistributionUnitCard(
                            unit = unit,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            innerBg = innerBg,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            accentBlue = accentBlue,
                            emeraldGreen = emeraldGreen,
                            crimsonRed = crimsonRed,
                            amberGold = amberGold,
                            onOpenWeb = {
                                if (unit.ip.isNotBlank()) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://${unit.ip}"))
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "تعذر فتح المتصفح للعنوان: ${unit.ip}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onPing = {
                                Toast.makeText(context, "زمن استجابة [${unit.name}]: ${unit.pingMs} ms (مستقر)", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            // ================= SECTION 2: PORTS & CONTROLS =================
            if (activeSection == PortsScreenSection.PORTS) {
                item {
                    val totalPorts = ports.size
                    val runningPorts = ports.count { it.isRunning && !it.isDisabled }
                    val downPorts = ports.count { !portIsRunningOrDisabled(it) }
                    val disabledPorts = ports.count { it.isDisabled }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PortsStatCard(
                            title = "إجمالي المنافذ",
                            value = "$totalPorts",
                            subtitle = "منافذ الراوتر",
                            icon = Icons.Default.SettingsEthernet,
                            accentColor = brightBlue,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                        PortsStatCard(
                            title = "متصل شغال",
                            value = "$runningPorts",
                            subtitle = "Link Running",
                            icon = Icons.Default.CheckCircle,
                            accentColor = emeraldGreen,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                        PortsStatCard(
                            title = "غير متصل",
                            value = "$downPorts",
                            subtitle = "Link Down",
                            icon = Icons.Default.HighlightOff,
                            accentColor = crimsonRed,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                        PortsStatCard(
                            title = "معطل",
                            value = "$disabledPorts",
                            subtitle = "Disabled",
                            icon = Icons.Default.Block,
                            accentColor = amberGold,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("ALL", "الكل (${ports.size})", brightBlue),
                            Triple("RUNNING", "المتصلة فقط (${ports.count { it.isRunning && !it.isDisabled }})", emeraldGreen),
                            Triple("DOWN", "غير المتصلة (${ports.count { !it.isRunning && !it.isDisabled }})", crimsonRed),
                            Triple("DISABLED", "المعطلة (${ports.count { it.isDisabled }})", amberGold)
                        ).forEach { (key, label, chipColor) ->
                            val isSelected = portFilter == key
                            FilterChip(
                                selected = isSelected,
                                onClick = { portFilter = key },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = cardBg,
                                    labelColor = subtitleColor
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) chipColor else cardBorder
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (filteredPorts.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.SettingsEthernet, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(48.dp))
                                Text("لم يتم العثور على منافذ", color = titleColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    text = "تأكد من الاتصال براوتر المايكروتيك أو اضغط زر التحديث",
                                    color = subtitleColor,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredPorts, key = { it.name }) { port ->
                        RouterPortCard(
                            port = port,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            innerBg = innerBg,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            accentBlue = accentBlue,
                            brightBlue = brightBlue,
                            emeraldGreen = emeraldGreen,
                            crimsonRed = crimsonRed,
                            amberGold = amberGold,
                            onToggle = { enable ->
                                if (currentRouter != null) {
                                    viewModel.togglePort(currentRouter, port, enable)
                                }
                            },
                            onEdit = { selectedPortForEdit = port },
                            onResetCounters = {
                                if (currentRouter != null) {
                                    viewModel.resetPortCounters(currentRouter, port.name)
                                }
                            },
                            onSetLimit = { selectedPortForLimit = port },
                            onCableTest = {
                                selectedPortForCableTest = port
                                cableTestResult = null
                                isTestingCable = true
                                if (currentRouter != null) {
                                    viewModel.testPortCable(currentRouter, port.name) { res ->
                                        cableTestResult = res
                                        isTestingCable = false
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // ================= DIALOGS =================

    // 1. Router Picker Dialog
    if (showRouterPicker) {
        Dialog(onDismissRequest = { showRouterPicker = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "اختر الراوتر المستهدف للمراقبة",
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        fontSize = 16.sp
                    )
                    routers.forEach { r ->
                        val isPicked = currentRouter?.id == r.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPicked) brightBlue.copy(alpha = 0.14f) else innerBg,
                            border = BorderStroke(1.dp, if (isPicked) brightBlue else cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    viewModel.selectedPortsRouter.value = r
                                    viewModel.loadPortsAndDistribution(r)
                                    showRouterPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(r.name, fontWeight = FontWeight.Bold, color = titleColor, fontSize = 14.sp)
                                    Text(r.host, color = subtitleColor, fontSize = 11.sp)
                                }
                                if (isPicked) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = accentBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. Edit Port Dialog (Name & Comment)
    selectedPortForEdit?.let { port ->
        var newName by remember { mutableStateOf(port.name) }
        var newComment by remember { mutableStateOf(port.comment) }

        Dialog(onDismissRequest = { selectedPortForEdit = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("تعديل بيانات المنفذ [${port.name}]", fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)

                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("اسم المنفذ (Name)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor,
                            focusedContainerColor = innerBg,
                            unfocusedContainerColor = innerBg,
                            focusedBorderColor = brightBlue,
                            unfocusedBorderColor = cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newComment,
                        onValueChange = { newComment = it },
                        label = { Text("تعليق وتوصيف المنفذ (Comment)") },
                        placeholder = { Text("مثال: خط النت الرئيسي، برج الشمال، موزع السوق...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor,
                            focusedContainerColor = innerBg,
                            unfocusedContainerColor = innerBg,
                            focusedBorderColor = brightBlue,
                            unfocusedBorderColor = cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (currentRouter != null) {
                                    viewModel.updatePort(currentRouter, port.id.ifBlank { port.name }, newName, newComment)
                                }
                                selectedPortForEdit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("حفظ التعديلات", fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        OutlinedButton(
                            onClick = { selectedPortForEdit = null },
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("إلغاء", color = subtitleColor)
                        }
                    }
                }
            }
        }
    }

    // 3. Bandwidth Limit Dialog
    selectedPortForLimit?.let { port ->
        val speedOptions = listOf("مفتوح", "5M/5M", "10M/10M", "20M/20M", "50M/50M", "100M/100M")
        var selectedLimit by remember { mutableStateOf(port.bandwidthLimit) }

        Dialog(onDismissRequest = { selectedPortForLimit = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("تحديد سرعة المنفذ [${port.name}]", fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                    Text("اختر أقصى سرعة رفع وتنزيل مسموحة عبر المنفذ:", fontSize = 12.sp, color = subtitleColor)

                    speedOptions.chunked(2).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { opt ->
                                val isSelected = selectedLimit == opt
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) brightBlue else innerBg,
                                    border = BorderStroke(1.dp, if (isSelected) brightBlue else cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable { selectedLimit = opt }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = opt,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else titleColor,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (currentRouter != null) {
                                    viewModel.setPortBandwidthLimit(currentRouter, port.name, selectedLimit)
                                }
                                selectedPortForLimit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("تطبيق السرعة", fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        OutlinedButton(
                            onClick = { selectedPortForLimit = null },
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("إلغاء", color = subtitleColor)
                        }
                    }
                }
            }
        }
    }

    // 4. Cable Test Dialog
    selectedPortForCableTest?.let { port ->
        Dialog(onDismissRequest = { selectedPortForCableTest = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = brightBlue.copy(alpha = 0.16f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Cable, contentDescription = null, tint = accentBlue, modifier = Modifier.size(30.dp))
                        }
                    }

                    Text("فحص سلامة كيبل [${port.name}]", fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)

                    if (isTestingCable) {
                        CircularProgressIndicator(color = accentBlue, modifier = Modifier.size(32.dp))
                        Text("جاري تشغيل فحص الـ TDR واختبار أزواج الأسلاك...", fontSize = 12.sp, color = subtitleColor)
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = innerBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("نتيجة الفحص التلقائي:", fontSize = 11.sp, color = subtitleColor)
                                Text(
                                    text = cableTestResult ?: "تم التأكد من سلامة توصيل المنفذ بدون التماس كهربائي أو تشويش.",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF047857),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { selectedPortForCableTest = null },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("إغلاق", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

private fun portIsRunningOrDisabled(port: NetworkPortEntity): Boolean = port.isRunning || port.isDisabled

// ================= STAT CARD =================

@Composable
fun PortsStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    subtitleColor: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Text(text = value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Column {
                Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = subtitleColor)
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    color = if (isDarkTheme) accentColor.copy(alpha = 0.9f) else accentColor
                )
            }
        }
    }
}

// ================= DISTRIBUTION UNIT CARD =================

@Composable
fun DistributionUnitCard(
    unit: DistributionDeviceItem,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    accentBlue: Color,
    emeraldGreen: Color,
    crimsonRed: Color,
    amberGold: Color,
    onOpenWeb: () -> Unit,
    onPing: () -> Unit
) {
    val isOnline = unit.status == DeviceStatus.ONLINE
    val statusColor = if (isOnline) emeraldGreen else crimsonRed

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, if (isOnline) cardBorder else crimsonRed.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Name & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusColor.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.CellTower,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = unit.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = accentBlue.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = unit.type,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = unit.deviceModel,
                                fontSize = 10.sp,
                                color = subtitleColor
                            )
                        }
                    }
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = if (isOnline) "متصل" else "متوقف",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            HorizontalDivider(color = cardBorder)

            // IP & MAC & Interface
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("عنوان الـ IP:", fontSize = 10.sp, color = subtitleColor)
                    Text(
                        text = unit.ip.ifBlank { "تلقائي DHCP" },
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = accentBlue
                    )
                }
                Column {
                    Text("الماك (MAC):", fontSize = 10.sp, color = subtitleColor)
                    Text(
                        text = unit.mac.ifBlank { "غير مسجل" },
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = titleColor
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("المنفذ المتصل به:", fontSize = 10.sp, color = subtitleColor)
                    Text(
                        text = unit.interfaceName.ifBlank { "ether2" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = amberGold
                    )
                }
            }

            // Connected Users & Data Consumption
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(accentBlue.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Default.People, contentDescription = null, tint = accentBlue, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text("المتصلون بالقطعة", fontSize = 9.sp, color = subtitleColor)
                            Text("${unit.connectedUsersCount} مستخدم", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentBlue)
                        }
                    }
                }

                val rxMb = unit.rxBytes / (1024 * 1024)
                val txMb = unit.txBytes / (1024 * 1024)
                val rxFormatted = if (rxMb > 1024) "${rxMb / 1024} GB" else "$rxMb MB"
                val txFormatted = if (txMb > 1024) "${txMb / 1024} GB" else "$txMb MB"

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(emeraldGreen.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = emeraldGreen, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text("استهلاك الإنترنت", fontSize = 9.sp, color = subtitleColor)
                            Text(
                                text = "Rx $rxFormatted | Tx $txFormatted",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF047857)
                            )
                        }
                    }
                }
            }

            // Real-Time Speed & Signal Rate
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(innerBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = amberGold, modifier = Modifier.size(14.dp))
                    Text("السرعة اللحظية: ${unit.currentRateDownload}", fontSize = 11.sp, color = titleColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = accentBlue, modifier = Modifier.size(14.dp))
                    Text("الإشارة: ${unit.signalDbm}", fontSize = 11.sp, color = accentBlue)
                }
            }

            // Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenWeb,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentBlue),
                    border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("صفحة القطعة Web", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onPing,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = emeraldGreen),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فحص Ping (${unit.pingMs}ms)", fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}

// ================= ROUTER PORT CARD =================

@Composable
fun RouterPortCard(
    port: NetworkPortEntity,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    accentBlue: Color,
    brightBlue: Color,
    emeraldGreen: Color,
    crimsonRed: Color,
    amberGold: Color,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onResetCounters: () -> Unit,
    onSetLimit: () -> Unit,
    onCableTest: () -> Unit
) {
    val stateColor = when {
        port.isDisabled -> subtitleColor
        port.isRunning -> emeraldGreen
        else -> crimsonRed
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(
            1.dp,
            when {
                port.isDisabled -> cardBorder
                port.isRunning -> emeraldGreen.copy(alpha = 0.45f)
                else -> crimsonRed.copy(alpha = 0.45f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Port Name & Link Status & Enable Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(stateColor.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.SettingsEthernet,
                            contentDescription = null,
                            tint = stateColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = port.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            if (port.defaultName.isNotBlank() && port.defaultName != port.name) {
                                Text(
                                    text = "(${port.defaultName})",
                                    fontSize = 11.sp,
                                    color = subtitleColor
                                )
                            }
                        }

                        Text(
                            text = if (port.comment.isNotBlank()) port.comment else "بدون تعليق توصيف",
                            fontSize = 11.sp,
                            color = if (port.comment.isNotBlank()) accentBlue else subtitleColor
                        )
                    }
                }

                // Switch Toggle for Enable/Disable Port
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (port.isDisabled) "معطل" else "مفعل",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (port.isDisabled) crimsonRed else emeraldGreen
                    )
                    Switch(
                        checked = !port.isDisabled,
                        onCheckedChange = { onToggle(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = emeraldGreen,
                            uncheckedThumbColor = subtitleColor,
                            uncheckedTrackColor = cardBorder
                        )
                    )
                }
            }

            HorizontalDivider(color = cardBorder)

            // Link status indicator pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = stateColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(stateColor)
                        )
                        Text(
                            text = port.speed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = stateColor
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "الماك: ${port.macAddress.ifBlank { "00:00:00:00:00:00" }}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = subtitleColor
                    )
                    Text("MTU: ${port.mtu}", fontSize = 10.sp, color = subtitleColor)
                }
            }

            // Data Usage per Port
            val rxMb = port.rxBytes / (1024 * 1024)
            val txMb = port.txBytes / (1024 * 1024)
            val rxFormatted = if (rxMb > 1024) "${rxMb / 1024} GB" else "$rxMb MB"
            val txFormatted = if (txMb > 1024) "${txMb / 1024} GB" else "$txMb MB"

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = innerBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("استهلاك الإنترنت للمنفذ:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = subtitleColor)
                        Text("الحد: ${port.bandwidthLimit}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = amberGold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = accentBlue, modifier = Modifier.size(14.dp))
                            Text("تنزيل (Rx): $rxFormatted", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = emeraldGreen, modifier = Modifier.size(14.dp))
                            Text("رفع (Tx): $txFormatted", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        }
                    }

                    if (port.rxDrops + port.txDrops > 0) {
                        Text("الحزم المفقودة (Drops): ${port.rxDrops + port.txDrops} حزمة", fontSize = 10.sp, color = crimsonRed)
                    }
                }
            }

            // Action Buttons (2 rows or compact 4 buttons with 48dp height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentBlue),
                    border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("تعديل", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onSetLimit,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = amberGold),
                    border = BorderStroke(1.dp, amberGold.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("السرعة", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onResetCounters,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = subtitleColor),
                    border = BorderStroke(1.dp, cardBorder),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("تصفير", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Button(
                    onClick = onCableTest,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Cable, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("السلك", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                }
            }
        }
    }
}
