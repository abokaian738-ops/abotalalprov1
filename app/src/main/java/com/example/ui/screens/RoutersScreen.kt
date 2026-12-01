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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConnectionType
import com.example.data.model.RouterEntity
import com.example.ui.ConnectionScreenTab
import com.example.ui.TalalProViewModel

@Composable
fun RoutersScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    var showHelpAccordion by remember { mutableStateOf(false) }

    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val emeraldGreen = Color(0xFF10B981)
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        // 1. Header Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "راوترات MikroTik",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = titleColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "فحص تلقائي كل 60 ثانية — يتصل بالراوترات مباشرة",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(brightBlue.copy(alpha = 0.14f))
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = accentBlue, modifier = Modifier.size(24.dp))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(emeraldGreen.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(emeraldGreen)
                        )
                        Text(
                            text = "${routers.size} راوتر مسجل",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = emeraldGreen
                        )
                    }
                }
            }
        }

        // 2. "شرح الاستخدام" Collapsible Accordion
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
                                text = "• سجّل الدخول إلى الراوتر من شاشة الاتصال عبر عنوان IP أو MikroTik Cloud DDNS.",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                            Text(
                                text = "• تأكد من فتح المنفذ 8728 في /ip firewall filter للراوتر.",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                            Text(
                                text = "• إذا كان لديك IP محلي مثل 10.0.0.1، ضعه كـ IP احتياطي للتبديل التلقائي أثناء الاتصال الداخلي.",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }
                    }
                }
            }
        }

        // 3. Action Buttons Row (Connection Guide & Check All)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.showCloudGuideDialog.value = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("cloud_guide_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("دليل الربط", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Button(
                    onClick = { viewModel.refreshAll() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("check_all_routers_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Text("فحص الكل", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // 4. Router List or Empty State Box
        if (routers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "لا توجد راوترات مسجلة — سجل الدخول من شاشة الاتصال",
                            fontSize = 13.sp,
                            color = subtitleColor
                        )
                        Button(
                            onClick = { viewModel.openConnectionScreen(ConnectionScreenTab.LOGIN_DETAILS) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("فتح شاشة الاتصال", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        } else {
            items(routers) { router ->
                RouterCardItem(
                    router = router,
                    cardBg = cardBg,
                    innerBg = innerBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    accentBlue = accentBlue,
                    emeraldGreen = emeraldGreen,
                    crimsonRed = crimsonRed,
                    onDelete = { viewModel.deleteRouter(router) },
                    onRefresh = { viewModel.refreshAll() },
                    onImportNeighbors = { viewModel.importNeighbors(router) }
                )
            }
        }
    }
}

@Composable
fun RouterCardItem(
    router: RouterEntity,
    cardBg: Color,
    innerBg: Color,
    cardBorder: Color,
    titleColor: Color,
    subtitleColor: Color,
    accentBlue: Color,
    emeraldGreen: Color,
    crimsonRed: Color,
    onDelete: () -> Unit,
    onRefresh: () -> Unit,
    onImportNeighbors: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, if (router.isOnline) emeraldGreen.copy(alpha = 0.5f) else crimsonRed.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (router.isOnline) emeraldGreen else crimsonRed)
                    )
                    Column {
                        Text(
                            text = router.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Text(
                            text = router.host,
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val typeLabel = when (router.connectionType) {
                        ConnectionType.CLOUD -> "كلاود"
                        ConnectionType.PUBLIC_IP -> "IP عام"
                        ConnectionType.SSTP -> "SSTP"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentBlue.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = typeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { expandedMenu = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "خيارات", tint = subtitleColor, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = expandedMenu,
                            onDismissRequest = { expandedMenu = false },
                            modifier = Modifier.background(cardBg)
                        ) {
                            DropdownMenuItem(
                                text = { Text("فحص الآن", color = titleColor) },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = accentBlue) },
                                onClick = {
                                    expandedMenu = false
                                    onRefresh()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("استيراد أجهزة النيبرز", color = titleColor) },
                                leadingIcon = { Icon(Icons.Default.Hub, contentDescription = null, tint = emeraldGreen) },
                                onClick = {
                                    expandedMenu = false
                                    onImportNeighbors()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حذف الراوتر", color = crimsonRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = crimsonRed) },
                                onClick = {
                                    expandedMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(innerBg)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "المعالج", fontSize = 10.sp, color = subtitleColor)
                    Text(
                        text = "${router.cpuLoad}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (router.cpuLoad > 80) crimsonRed else accentBlue
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "الاستجابة", fontSize = 10.sp, color = subtitleColor)
                    Text(text = "${router.pingMs}ms", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = emeraldGreen)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "الذاكرة الحرة", fontSize = 10.sp, color = subtitleColor)
                    Text(text = router.freeMemory, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "المستخدمين", fontSize = 10.sp, color = subtitleColor)
                    Text(
                        text = "${router.activeHotspotUsers + router.activePppoeUsers}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD97706)
                    )
                }
            }

            if (router.lastError != null && !router.isOnline) {
                Text(
                    text = "⚠️ ${router.lastError}",
                    fontSize = 11.sp,
                    color = crimsonRed
                )
            }
        }
    }
}
