package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.data.model.DeviceStatus
import com.example.ui.TalalProViewModel

@Composable
fun NetworkIssuesScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val devices by viewModel.allDevices.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val offlineDevices = devices.filter { it.status == DeviceStatus.OFFLINE || it.hasIssue }
    val offlineRouters = routers.filter { !it.isOnline }

    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val emeraldGreen = Color(0xFF10B981)
    val amberGold = Color(0xFFD97706)

    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        // Header Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مركز تشخيص ومشاكل الشبكة",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = titleColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "تحليل فوري للانقطاعات وحالات عدم الاستجابة",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(crimsonRed.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = crimsonRed, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }

        // Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (offlineRouters.isNotEmpty()) crimsonRed.copy(alpha = 0.12f) else emeraldGreen.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(1.dp, if (offlineRouters.isNotEmpty()) crimsonRed.copy(alpha = 0.45f) else emeraldGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("الراوترات المنقطعة", fontSize = 11.sp, color = subtitleColor)
                        Text(
                            "${offlineRouters.size}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (offlineRouters.isNotEmpty()) crimsonRed else emeraldGreen
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (offlineDevices.isNotEmpty()) amberGold.copy(alpha = 0.12f) else emeraldGreen.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(1.dp, if (offlineDevices.isNotEmpty()) amberGold.copy(alpha = 0.45f) else emeraldGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("الأجهزة الطافية", fontSize = 11.sp, color = subtitleColor)
                        Text(
                            "${offlineDevices.size}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (offlineDevices.isNotEmpty()) amberGold else emeraldGreen
                        )
                    }
                }
            }
        }

        // Action Button: Recheck All
        item {
            Button(
                onClick = { viewModel.refreshAll() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("issues_recheck_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                    Text("إعادة فحص كل الأجهزة والراوترات الآن", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // List of issues
        if (offlineRouters.isEmpty() && offlineDevices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, emeraldGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = emeraldGreen, modifier = Modifier.size(40.dp))
                        Text("الشبكة مستقرة تماماً", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        Text("جميع الراوترات والأجهزة والأبراج متصلة وتعمل بصورة ممتازة.", fontSize = 12.sp, color = subtitleColor)
                    }
                }
            }
        } else {
            if (offlineRouters.isNotEmpty()) {
                item {
                    Text("انقطاعات الراوترات:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = crimsonRed)
                }
                items(offlineRouters) { r ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, crimsonRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(r.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleColor)
                                Text("انقطاع الاتصال", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = crimsonRed)
                            }
                            Text(r.host, fontSize = 11.sp, color = subtitleColor)
                            if (r.lastError != null) {
                                Text("السبب: ${r.lastError}", fontSize = 10.sp, color = crimsonRed)
                            }
                        }
                    }
                }
            }

            if (offlineDevices.isNotEmpty()) {
                item {
                    Text("الأجهزة والأبراج المتوقفة:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = amberGold)
                }
                items(offlineDevices) { d ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, amberGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                Text(d.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleColor)
                                Text("IP: ${d.ip}", fontSize = 11.sp, color = brightBlue)
                                if (d.issueReason.isNotBlank()) {
                                    Text(d.issueReason, fontSize = 10.sp, color = amberGold)
                                }
                            }
                            Button(
                                onClick = { viewModel.pingDevice(d) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = emeraldGreen),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("فحص Ping", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
