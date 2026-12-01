package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelegramBotScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val telegramConfig by viewModel.telegramConfig.collectAsState()
    val isTesting by viewModel.isTestingTelegram.collectAsState()
    val testResult by viewModel.telegramTestResult.collectAsState()
    val detectedChats by viewModel.detectedTelegramChats.collectAsState()
    val isCloudRunning by viewModel.isTelegramCloudRunning.collectAsState()
    val cloudLogs by viewModel.telegramCloudLogs.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    var botToken by remember(telegramConfig) {
        mutableStateOf(viewModel.repository.decryptSecret(telegramConfig?.botToken ?: ""))
    }
    var chatId by remember(telegramConfig) { mutableStateOf(telegramConfig?.chatId ?: "") }
    var channelId by remember(telegramConfig) { mutableStateOf(telegramConfig?.channelId ?: "") }
    var isEnabled by remember(telegramConfig) { mutableStateOf(telegramConfig?.isEnabled ?: true) }
    var alertRouter by remember(telegramConfig) { mutableStateOf(telegramConfig?.alertOnRouterOffline ?: true) }
    var alertCpu by remember(telegramConfig) { mutableStateOf(telegramConfig?.alertOnCpuHigh ?: true) }
    var alertHotspot by remember(telegramConfig) { mutableStateOf(telegramConfig?.alertOnHotspotLogin ?: false) }
    var alertBackup by remember(telegramConfig) { mutableStateOf(telegramConfig?.alertOnBackupDone ?: true) }

    var selectedRouterForScript by remember(routers) { mutableStateOf(routers.firstOrNull()) }
    var showGuideDialog by remember { mutableStateOf(false) }

    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = { viewModel.setTab(ScreenTab.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = titleColor)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "ربط وتكامل بوت تليجرام",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = titleColor
                        )
                        Text(
                            text = "إرسال تنبيهات الراوترات والأبراج وانقطاع الإنترنت إلى تليجرام فوراً",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtitleColor
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.setTab(ScreenTab.ADVANCED_TELEGRAM) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = brightBlue.copy(alpha = 0.14f),
                            contentColor = if (isDarkTheme) Color(0xFF60A5FA) else royalBlue
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("البوت المتقدم ⚡", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { showGuideDialog = true }) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "دليل الاستخدام", tint = brightBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cardBg)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // PROMINENT ADVANCED BOT BANNER & ENTRY
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.clickable { viewModel.setTab(ScreenTab.ADVANCED_TELEGRAM) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(royalBlue, brightBlue)))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("قسم بوت تليجرام المتقدم (Pro Cloud)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(shape = RoundedCornerShape(6.dp), color = crimsonRed) {
                                                Text("مستقل ⚡", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                        Text("كشف اشتباه الكروت في جهازين • إدارة ومولد الكروت • محرر الأزرار", fontSize = 11.sp, color = Color(0xFFDBEAFE))
                                    }
                                }
                            }

                            Text(
                                text = "شاشة مستقلة تماماً تمكنك من إضافة بوت جديد وإدارته بشكل سحابي من الراوتر مباشرة، مع استعلام الكروت وتوليدها وكشف التطفل ومشاركة الأجهزة.",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 16.sp
                            )

                            Button(
                                onClick = { viewModel.setTab(ScreenTab.ADVANCED_TELEGRAM) },
                                colors = ButtonDefaults.buttonColors(containerColor = crimsonRed, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("فتح قسم وشاشة بوت تليجرام المتقدم 🚀", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Main Credentials Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = brightBlue.copy(alpha = 0.12f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = brightBlue, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("إعدادات رمز البوت والمحادثة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                    Text("أدخل التوكن الخاص ببوتك من @BotFather", fontSize = 11.sp, color = subtitleColor)
                                }
                            }

                            Switch(
                                checked = isEnabled,
                                onCheckedChange = { isEnabled = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = brightBlue)
                            )
                        }

                        HorizontalDivider(color = cardBorder)

                        OutlinedTextField(
                            value = botToken,
                            onValueChange = { botToken = it },
                            label = { Text("رمز البوت (Bot Token) *") },
                            placeholder = { Text("123456789:ABCdefGhIJKlmNoPQRsTUVwxyZ") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = brightBlue) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = chatId,
                                onValueChange = { chatId = it },
                                label = { Text("معرف المحادثة (Chat ID) *") },
                                placeholder = { Text("مثال: 123456789") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )

                            Button(
                                onClick = { viewModel.fetchTelegramChatIds(botToken) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("جلب ID", fontSize = 12.sp)
                            }
                        }

                        if (detectedChats.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = innerBg,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("المحادثات المكتشفة من البوت (اضغط لاختيار ID):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = titleColor)
                                    detectedChats.forEach { c ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = cardBg,
                                            border = BorderStroke(1.dp, cardBorder),
                                            modifier = Modifier.fillMaxWidth().clickable { chatId = c.chatId }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${c.titleOrUsername} (${c.type})", fontSize = 12.sp, color = titleColor)
                                                Text(c.chatId, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = brightBlue)
                                            }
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
                                onClick = { viewModel.testTelegramBot(botToken) },
                                enabled = !isTesting,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                } else {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فحص الاتصال", fontSize = 12.sp)
                            }

                            Button(
                                onClick = { viewModel.sendTelegramTestAlert(botToken, chatId) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إرسال تجريبي", fontSize = 12.sp)
                            }
                        }

                        testResult?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (msg.contains("✅")) Color(0xFF10B981).copy(alpha = 0.14f) else crimsonRed.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = msg,
                                    color = if (msg.contains("✅")) Color(0xFF059669) else crimsonRed,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.saveTelegramSettings(botToken, chatId, channelId, isEnabled, alertRouter, alertCpu, alertHotspot, alertBackup)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("حفظ إعدادات بوت تليجرام", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // CLOUD BOT & INTERACTIVE ARABIC BUTTONS
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCloudRunning) Color(0xFF16A34A).copy(alpha = 0.15f) else innerBg,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.CloudSync,
                                            contentDescription = null,
                                            tint = if (isCloudRunning) Color(0xFF16A34A) else subtitleColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "تشغيل البوت السحابي والأزرار التفاعلية",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = if (isCloudRunning) "🟢 البوت متصل بالسحابة وينفذ الأوامر لحظياً في المايكروتك" else "🔴 الاستماع السحابي متوقف",
                                        fontSize = 11.sp,
                                        color = if (isCloudRunning) Color(0xFF16A34A) else crimsonRed,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Text(
                            text = "عند تشغيل البوت السحابي، يتم تفعيل الأزرار العربية داخل تليجرام، وبمجرد ضغطك على أي زر في تليجرام يتم تنفيذ الأمر الحقيقي مباشرة في راوتر المايكروتك بدون كتابة أي أوامر يدوية.",
                            fontSize = 12.sp,
                            color = subtitleColor,
                            lineHeight = 18.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = innerBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "الأزرار التفاعلية المعتمدة داخل تليجرام (15 زر):",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )

                                val buttons = listOf(
                                    Pair("📋 زر القائمة", "عرض قائمة الأزرار والتعليمات"),
                                    Pair("🟢 زر الحالة", "فحص المعالج والذاكرة والحرارة"),
                                    Pair("👥 زر المتصلين", "كشف متصلي الهوتسبوت وPPPoE"),
                                    Pair("📦 زر الباقات", "استعراض باقات وسرعات الراوتر"),
                                    Pair("💾 زر نسخة احتياطية", "حفظ وتصدير ملفات الباك اب"),
                                    Pair("🛡️ زر حماية المواقع", "تفعيل جدار الحماية ضد المواقع"),
                                    Pair("⚡ زر تحسين الشبكة", "تنظيف كاش DNS وسجلات ARP"),
                                    Pair("📊 زر التقرير اليومي", "تقرير شامل لأداء اليوم"),
                                    Pair("💰 زر المبيعات", "تقرير الكروت والمبيعات"),
                                    Pair("📈 زر ملخص الاداء", "ضغط المعالج واستقرار البينج"),
                                    Pair("🌐 زر الاستهلاك اليومي", "ترافيك الرفع والتنزيل MB/GB"),
                                    Pair("📡 زر قطع التوزيع", "مراقبة قطع التوزيع وعدد المتصلين"),
                                    Pair("🔌 زر منافذ الشبكة", "حالة المنافذ المتصلة وغير المتصلة"),
                                    Pair("📊 زر استهلاك المنافذ", "استهلاك الإنترنت لكل منفذ"),
                                    Pair("⚙️ زر تحكم المنافذ", "أوامر وإجراءات التحكم بالمنافذ")
                                )

                                buttons.chunked(2).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { (btnTitle, btnDesc) ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = cardBg,
                                                border = BorderStroke(1.dp, cardBorder),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(btnTitle, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = titleColor)
                                                    Text(btnDesc, fontSize = 9.sp, color = subtitleColor)
                                                }
                                            }
                                        }
                                        if (row.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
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
                                    viewModel.toggleTelegramCloud(selectedRouterForScript)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCloudRunning) crimsonRed else Color(0xFF059669)
                                ),
                                modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    if (isCloudRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isCloudRunning) "إيقاف السحابة" else "تشغيل البوت السحابي",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.sendTelegramInteractiveKeyboard(selectedRouterForScript)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إرسال الأزرار للتليجرام 📲", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Real-time Cloud Logs Console (kept dark for terminal readability)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0F172A),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("سجل تنفيذ الأوامر من تليجرام (Live Console):", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isCloudRunning) Color(0xFF22C55E) else crimsonRed,
                                        modifier = Modifier.size(8.dp)
                                    ) {}
                                }

                                HorizontalDivider(color = Color(0xFF334155))

                                cloudLogs.takeLast(6).forEach { logLine ->
                                    Text(
                                        text = logLine,
                                        color = if (logLine.contains("✅")) Color(0xFF4ADE80) else if (logLine.contains("🚀")) Color(0xFF38BDF8) else Color(0xFFE2E8F0),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Push Script to Router
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("تثبيت سكربت التنبيهات في راوتر MikroTik بنقرة واحدة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                        Text("يقوم التطبيق بإنشاء سكربت داخل الراوتر يقوم بالإرسال التلقائي إلى تليجرام عند حدوث أي طارئ", fontSize = 11.sp, color = subtitleColor)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الراوتر المراد التثبيت فيه:", fontSize = 12.sp, color = subtitleColor)

                            var exp by remember { mutableStateOf(false) }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = innerBg,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.clickable { exp = true }
                                ) {
                                    Text(
                                        text = selectedRouterForScript?.name ?: "اختر راوتر",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                    routers.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r.name) },
                                            onClick = {
                                                selectedRouterForScript = r
                                                exp = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                selectedRouterForScript?.let { r ->
                                    viewModel.installTelegramScriptToRouter(r, botToken, chatId)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تثبيت السكربت في الراوتر الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Notification Rules / Triggers
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("قواعد وأحداث الإرسال التلقائي", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)

                        SwitchRow(title = "تنبيه عند انقطاع أو عودة اتصال الراوتر", checked = alertRouter, onChecked = { alertRouter = it }, titleColor = titleColor, activeColor = brightBlue)
                        HorizontalDivider(color = cardBorder)
                        SwitchRow(title = "تنبيه عند ارتفاع حرارة أو حمل المعالج (CPU > 85%)", checked = alertCpu, onChecked = { alertCpu = it }, titleColor = titleColor, activeColor = brightBlue)
                        HorizontalDivider(color = cardBorder)
                        SwitchRow(title = "تنبيه عند تسجيل دخول مستخدمين جدد في الهوتسبوت", checked = alertHotspot, onChecked = { alertHotspot = it }, titleColor = titleColor, activeColor = brightBlue)
                        HorizontalDivider(color = cardBorder)
                        SwitchRow(title = "تنبيه عند اكتمال النسخ الاحتياطي التلقائي", checked = alertBackup, onChecked = { alertBackup = it }, titleColor = titleColor, activeColor = brightBlue)
                    }
                }
            }
        }
    }

    if (showGuideDialog) {
        TelegramGuideDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { showGuideDialog = false }
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit, titleColor: Color, activeColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 12.sp, color = titleColor, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedTrackColor = activeColor))
    }
}

@Composable
fun TelegramGuideDialog(
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("دليل إعداد بوت تليجرام", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = titleColor)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = titleColor)
                    }
                }

                Text(
                    text = """
                        1️⃣ افتح تطبيق تليجرام وابحث عن @BotFather.
                        2️⃣ أرسل الأمر /newbot ثم اكتب اسم البوت واسم المستخدم.
                        3️⃣ سيظهر لك الرمز (Bot Token)، قم بنسخه ولصقه في التطبيق.
                        4️⃣ افتح البوت الجديد واضغط على Start وأرسل أي رسالة له.
                        5️⃣ اضغط في هذا التطبيق على زر 'جلب ID' وسيتم التعرف على معرفك فوراً!
                    """.trimIndent(),
                    fontSize = 12.sp,
                    color = subtitleColor,
                    lineHeight = 20.sp
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1553D6)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("فهمت، إغلاق")
                }
            }
        }
    }
}
