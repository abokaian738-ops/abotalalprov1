package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.SuspiciousCardSharingAlert
import com.example.data.model.TelegramCustomButtonEntity
import com.example.ui.TalalProViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedTelegramBotScreen(
    viewModel: TalalProViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val advancedConfig by viewModel.advancedTelegramConfig.collectAsState()
    val customButtons by viewModel.advancedCustomButtons.collectAsState()
    val isTesting by viewModel.isTestingAdvancedBot.collectAsState()
    val testResult by viewModel.advancedBotTestResult.collectAsState()
    val detectedChats by viewModel.detectedAdvancedChats.collectAsState()
    val isCloudRunning by viewModel.isAdvancedCloudRunning.collectAsState()
    val cloudLogs by viewModel.advancedCloudLogs.collectAsState()
    val suspiciousAlerts by viewModel.suspiciousCardAlerts.collectAsState()
    val isDetectingSuspects by viewModel.isDetectingSuspects.collectAsState()
    val createdCards by viewModel.createdVouchersReport.collectAsState()
    val isCreatingCards by viewModel.isCreatingCards.collectAsState()
    val cardSearchResult by viewModel.cardSearchResult.collectAsState()

    val clipboardManager = LocalClipboardManager.current

    // ABOTALAL CARDS Palette Tokens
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

    var selectedRouter by remember(routers) { mutableStateOf(routers.firstOrNull()) }
    var selectedSection by remember { mutableIntStateOf(0) }

    // Dialogs state
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showScriptDialog by remember { mutableStateOf(false) }
    var showAddButtonDialog by remember { mutableStateOf(false) }
    var editingButton by remember { mutableStateOf<TelegramCustomButtonEntity?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }

    // Inputs initialized from saved entity (decrypt sensitive bot token via KeyStore)
    var botToken by remember(advancedConfig) {
        mutableStateOf(
            advancedConfig?.botToken?.takeIf { it.isNotBlank() }?.let {
                viewModel.repository.decryptSecret(it)
            } ?: ""
        )
    }
    var chatId by remember(advancedConfig) { mutableStateOf(advancedConfig?.chatId ?: "") }
    var botUsername by remember(advancedConfig) { mutableStateOf(advancedConfig?.botUsername ?: "") }
    var botName by remember(advancedConfig) {
        mutableStateOf(advancedConfig?.botName ?: "ABOTALAL CARDS Advanced Bot")
    }
    var isEnabled by remember(advancedConfig) { mutableStateOf(advancedConfig?.isEnabled ?: true) }
    var detectSharing by remember(advancedConfig) { mutableStateOf(advancedConfig?.detectCardSharing ?: true) }
    var enableCardsMenu by remember(advancedConfig) { mutableStateOf(advancedConfig?.enableCardsMenu ?: true) }
    var enableVouchers by remember(advancedConfig) { mutableStateOf(advancedConfig?.enableVoucherCreation ?: true) }
    var enablePorts by remember(advancedConfig) { mutableStateOf(advancedConfig?.enablePortControls ?: true) }
    var enableAutoProtection by remember(advancedConfig) { mutableStateOf(advancedConfig?.enableAutoProtection ?: true) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = titleColor,
        unfocusedTextColor = titleColor,
        disabledTextColor = subtitleColor,
        focusedContainerColor = innerBg,
        unfocusedContainerColor = innerBg,
        disabledContainerColor = innerBg.copy(alpha = 0.6f),
        focusedBorderColor = brightBlue,
        unfocusedBorderColor = cardBorder,
        focusedLabelColor = accentBlue,
        unfocusedLabelColor = subtitleColor
    )

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "بوت تليجرام المتقدم (Pro Cloud)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = titleColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = emeraldGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "مستقل",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF047857),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "محرك سحابي مستقل، كشف مشاركة الكروت، وتوليد وتحكم تلقائي",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtitleColor
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("adv_telegram_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = titleColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showGuideDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("adv_telegram_guide_btn")
                    ) {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = "دليل الاستخدام",
                            tint = accentBlue
                        )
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
            // Header: Selected Router & Cloud Status Pill
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCloudRunning) {
                                        emeraldGreen.copy(alpha = 0.16f)
                                    } else {
                                        crimsonRed.copy(alpha = 0.14f)
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.CloudSync,
                                            contentDescription = null,
                                            tint = if (isCloudRunning) emeraldGreen else crimsonRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "حالة المحرك السحابي للبوت المتقدم",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = if (isCloudRunning) {
                                            "البوت متصل وينفذ الأوامر لحظياً في المايكروتك"
                                        } else {
                                            "الاستماع السحابي متوقف"
                                        },
                                        fontSize = 11.sp,
                                        color = if (isCloudRunning) {
                                            if (isDarkTheme) Color(0xFF34D399) else Color(0xFF047857)
                                        } else {
                                            if (isDarkTheme) Color(0xFFFCA5A5) else crimsonRed
                                        },
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Router selection menu
                            var exp by remember { mutableStateOf(false) }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = innerBg,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { exp = true }
                                        .testTag("adv_telegram_router_picker")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Router,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = accentBlue
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = selectedRouter?.name ?: "اختر راوتر",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = subtitleColor
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = exp,
                                    onDismissRequest = { exp = false },
                                    modifier = Modifier
                                ) {
                                    routers.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r.name) },
                                            onClick = {
                                                selectedRouter = r
                                                viewModel.selectedAdvancedRouter.value = r
                                                exp = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Independent Bot Notice Banner
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brightBlue.copy(alpha = if (isDarkTheme) 0.16f else 0.08f),
                            border = BorderStroke(1.dp, brightBlue.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "هذا التبويب مستقل تماماً عن البوت السابق، يمكنك إنشاء بوت تليجرام جديد أو ربط بوت خاص بالعمليات المتقدمة، مع خيار حذف البوت وتنظيف الراوتر وتليجرام بنقرة واحدة.",
                                    fontSize = 11.sp,
                                    color = if (isDarkTheme) Color(0xFFBFDBFE) else royalBlue,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            // Navigation Tabs
            item {
                val tabs = listOf(
                    "إعدادات البوت",
                    "المحرك والسكربت",
                    "مراقبة الاشتباه",
                    "إدارة الكروت",
                    "محرر الأزرار"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(tabs.indices.toList()) { index ->
                        val isSelected = selectedSection == index
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSection = index },
                            label = {
                                Text(
                                    text = tabs[index],
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brightBlue,
                                selectedLabelColor = Color.White,
                                containerColor = cardBg,
                                labelColor = titleColor
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) brightBlue else cardBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("adv_telegram_tab_$index")
                        )
                    }
                }
            }

            // SECTION 0: Bot Credentials & Deletion
            if (selectedSection == 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "بيانات واعتماد بوت تليجرام المستقل",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = "أدخل التوكن الخاص بالبوت المتقدم من @BotFather",
                                        fontSize = 11.sp,
                                        color = subtitleColor
                                    )
                                }
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { isEnabled = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = brightBlue
                                    ),
                                    modifier = Modifier.testTag("adv_telegram_enabled_switch")
                                )
                            }

                            HorizontalDivider(color = cardBorder)

                            OutlinedTextField(
                                value = botName,
                                onValueChange = { botName = it },
                                label = { Text("اسم البوت المتقدم") },
                                placeholder = { Text("مثال: بوت أبو طلال الذكي") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adv_bot_name_input"),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                colors = textFieldColors,
                                leadingIcon = {
                                    Icon(Icons.Default.Badge, contentDescription = null, tint = accentBlue)
                                }
                            )

                            OutlinedTextField(
                                value = botToken,
                                onValueChange = { botToken = it },
                                label = { Text("رمز البوت (Bot Token) *") },
                                placeholder = { Text("123456789:ABCdefGhIJKlmNoPQRsTUVwxyZ") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adv_bot_token_input"),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                colors = textFieldColors,
                                leadingIcon = {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = accentBlue)
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = chatId,
                                    onValueChange = { chatId = it },
                                    label = { Text("معرف المحادثة (Chat ID) *") },
                                    placeholder = { Text("مثال: 123456789") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("adv_chat_id_input"),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true,
                                    colors = textFieldColors
                                )

                                Button(
                                    onClick = { viewModel.fetchAdvancedTelegramChatIds(botToken) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_fetch_chat_id_btn")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("جلب ID", fontSize = 12.sp, color = Color.White)
                                }
                            }

                            // Detected Chats
                            if (detectedChats.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = innerBg,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "المحادثات المكتشفة من البوت (اضغط لاختيار ID):",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        detectedChats.forEach { c ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = cardBg,
                                                border = BorderStroke(1.dp, cardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { chatId = c.chatId }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${c.titleOrUsername} (${c.type})",
                                                        fontSize = 12.sp,
                                                        color = titleColor
                                                    )
                                                    Text(
                                                        text = c.chatId,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentBlue
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Action Buttons: Test Connection & Send Test Alert
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.testAdvancedTelegramBot(botToken) },
                                    enabled = !isTesting,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_test_bot_btn")
                                ) {
                                    if (isTesting) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فحص الاتصال", fontSize = 12.sp, color = Color.White)
                                }

                                Button(
                                    onClick = { viewModel.sendAdvancedTelegramTestAlert(botToken, chatId) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = emeraldGreen),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_send_test_alert_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إرسال تجريبي", fontSize = 12.sp, color = Color.White)
                                }
                            }

                            testResult?.let { msg ->
                                val isOk = msg.contains("✓") || msg.contains("✅") || msg.contains("بنجاح")
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isOk) emeraldGreen.copy(alpha = 0.14f) else crimsonRed.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, if (isOk) emeraldGreen.copy(alpha = 0.35f) else crimsonRed.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        color = if (isOk) {
                                            if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF047857)
                                        } else {
                                            if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                                        },
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            // Save Button
                            Button(
                                onClick = {
                                    viewModel.saveAdvancedTelegramSettings(
                                        botToken = botToken,
                                        chatId = chatId,
                                        botUsername = botUsername,
                                        botName = botName,
                                        isEnabled = isEnabled,
                                        detectCardSharing = detectSharing,
                                        enableCardsMenu = enableCardsMenu,
                                        enableVoucherCreation = enableVouchers,
                                        enablePortControls = enablePorts,
                                        enableAutoProtection = enableAutoProtection
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("adv_save_bot_btn")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("حفظ إعدادات البوت المتقدم", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            // COMPLETE BOT DELETION BUTTON
                            OutlinedButton(
                                onClick = { showDeleteConfirmDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = crimsonRed),
                                border = BorderStroke(1.dp, crimsonRed.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("adv_delete_bot_btn")
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("حذف البوت المتقدم بالكامل وتنظيف الراوتر وتليجرام", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // SECTION 1: Cloud Engine & Autonomous Router Script
            if (selectedSection == 1) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "تشغيل المحرك السحابي والتلقائي (Cloud Autonomous Engine)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = titleColor
                            )
                            Text(
                                text = "يمكن للبوت العمل عبر الكلاود باستمرار حتى لو كان التطبيق مغلقاً؛ حيث يتم تثبيت سكربت وجدولة داخل راوتر MikroTik ليقوم الراوتر نفسه بمراقبة الكروت والأجهزة وإرسال التنبيهات والأوامر مباشرة لتليجرام.",
                                fontSize = 12.sp,
                                color = subtitleColor,
                                lineHeight = 18.sp
                            )

                            // Start/Stop Cloud & Send Interactive Keypad
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.toggleAdvancedTelegramCloud(selectedRouter) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCloudRunning) crimsonRed else emeraldGreen
                                    ),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_toggle_cloud_btn")
                                ) {
                                    Icon(
                                        if (isCloudRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isCloudRunning) "إيقاف السحابة" else "تشغيل السحابة",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Button(
                                    onClick = { viewModel.sendAdvancedInteractiveKeyboard(selectedRouter) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_send_keyboard_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "إرسال الأزرار للتليجرام",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            HorizontalDivider(color = cardBorder)

                            // Router Script Installation Actions
                            Text(
                                text = "تثبيت السكربت التلقائي في راوتر MikroTik:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = titleColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        selectedRouter?.let { r ->
                                            viewModel.installAdvancedRouterScript(r, botToken, chatId, detectSharing)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_install_script_btn")
                                ) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تثبيت بالراوتر", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }

                                OutlinedButton(
                                    onClick = { showScriptDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_view_script_btn")
                                ) {
                                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentBlue)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("عرض ونسخ السكربت", fontSize = 11.sp, color = titleColor)
                                }
                            }

                            // Live Cloud Console (intentionally dark terminal style)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0F172A),
                                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سجل أحداث وتنفيذ البوت المتقدم (Live Cloud Console):",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isCloudRunning) Color(0xFF22C55E) else crimsonRed,
                                            modifier = Modifier.size(8.dp)
                                        ) {}
                                    }

                                    HorizontalDivider(color = Color(0xFF334155))

                                    cloudLogs.takeLast(7).forEach { logLine ->
                                        Text(
                                            text = logLine,
                                            color = when {
                                                logLine.contains("✓") || logLine.contains("✅") -> Color(0xFF4ADE80)
                                                logLine.contains("🚀") -> Color(0xFF38BDF8)
                                                else -> Color(0xFFE2E8F0)
                                            },
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: Suspicious Card Sharing Detection
            if (selectedSection == 2) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مراقبة اشتباه مشاركة الكارت (Multi-Device Suspect)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = "كشف الكروت المسجلة في جهازين مختلفين (MACs) خلال 24 ساعة",
                                        fontSize = 11.sp,
                                        color = subtitleColor
                                    )
                                }
                                Switch(
                                    checked = detectSharing,
                                    onCheckedChange = {
                                        detectSharing = it
                                        viewModel.toggleFeatureSetting("detectCardSharing", it)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = brightBlue
                                    )
                                )
                            }

                            // Trigger manual suspect detection scan
                            Button(
                                onClick = { viewModel.detectCardSharingSuspectsNow(selectedRouter) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("adv_scan_suspects_btn"),
                                enabled = !isDetectingSuspects
                            ) {
                                if (isDetectingSuspects) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color.White)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("فحص الكروت المشتبه بها الآن في الراوتر", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            // List of Detected Suspect Cards
                            if (suspiciousAlerts.isNotEmpty()) {
                                Text(
                                    text = "الكروت المرصودة حالياً (${suspiciousAlerts.size} كرت):",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isDarkTheme) Color(0xFFFCA5A5) else crimsonRed
                                )
                                suspiciousAlerts.forEach { alert: SuspiciousCardSharingAlert ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = crimsonRed.copy(alpha = if (isDarkTheme) 0.14f else 0.06f),
                                        border = BorderStroke(1.dp, crimsonRed.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.Warning,
                                                        contentDescription = null,
                                                        tint = crimsonRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "اشتباه مشاركة كارت",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color(0xFFFECDD3) else Color(0xFF9F1239)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = crimsonRed.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "${alert.macAddresses.size} أجهزة",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isDarkTheme) Color(0xFFFECDD3) else Color(0xFF9F1239),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "الكارت: ${alert.cardUsername}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = titleColor
                                            )
                                            Text(
                                                text = "ظهر على ${alert.macAddresses.size} أجهزة خلال آخر 24 ساعة:",
                                                fontSize = 11.sp,
                                                color = subtitleColor
                                            )
                                            alert.macAddresses.forEach { mac ->
                                                Text(
                                                    text = "• $mac",
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = accentBlue,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { viewModel.disableSuspectedCard(alert.cardUsername, selectedRouter) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("إيقاف وفصل الجلسة", fontSize = 11.sp, color = Color.White)
                                                }

                                                OutlinedButton(
                                                    onClick = { viewModel.deleteCardNow(alert.cardUsername, selectedRouter) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, cardBorder),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = subtitleColor),
                                                    modifier = Modifier
                                                        .weight(0.7f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Text("حذف الكرت", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = innerBg,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لا توجد أي كروت مشتبه بمشاركتها عبر أجهزة متعددة حالياً في راوتر [${selectedRouter?.name ?: "الرئيسي"}].",
                                        fontSize = 12.sp,
                                        color = subtitleColor,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 3: Cards Management Hub (Create & Search)
            if (selectedSection == 3) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "إدارة ومولد الكروت التفاعلي (Cards Hub)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = titleColor
                            )

                            // Quick Search Card
                            var cardSearchText by remember { mutableStateOf("") }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = cardSearchText,
                                    onValueChange = { cardSearchText = it },
                                    label = { Text("بحث واستعلام عن كرت معين") },
                                    placeholder = { Text("أدخل رقم الكرت...") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("adv_card_search_input"),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true,
                                    colors = textFieldColors
                                )
                                Button(
                                    onClick = { viewModel.searchCardNow(cardSearchText, selectedRouter) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_card_search_btn")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "بحث عن الكرت", tint = Color.White)
                                }
                            }

                            // Card search result display
                            cardSearchResult?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = emeraldGreen.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                                    border = BorderStroke(1.dp, emeraldGreen.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "نتيجة الاستعلام عن الكرت [${res["username"]}]:",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF166534)
                                        )
                                        Text(
                                            text = "النظام: ${res["system"]} | الفئة: ${res["profile"]} | الحالة: ${if (res["disabled"] == true) "معطل" else "فعال"}",
                                            fontSize = 11.sp,
                                            color = titleColor
                                        )
                                        Text(
                                            text = "مدة العمل: ${res["uptime"]} | التحميل: ${res["bytesIn"]} | الرفع: ${res["bytesOut"]}",
                                            fontSize = 11.sp,
                                            color = subtitleColor
                                        )
                                        if (res["isOnline"] == true) {
                                            Text(
                                                text = "متصل الآن بالراوتر! الماك: ${res["currentMac"]}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = emeraldGreen
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.disableSuspectedCard(res["username"].toString(), selectedRouter) },
                                                colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("إيقاف الكرت", fontSize = 11.sp, color = Color.White)
                                            }
                                            Button(
                                                onClick = { viewModel.enableCardNow(res["username"].toString(), selectedRouter) },
                                                colors = ButtonDefaults.buttonColors(containerColor = emeraldGreen),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("تفعيل الكرت", fontSize = 11.sp, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cardBorder)

                            // Interactive In-App Card Generator Flow
                            Text(
                                text = "توليد كروت جديدة في الراوتر بنقرة واحدة:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = titleColor
                            )

                            var selectedSystem by remember { mutableStateOf("HOTSPOT") }
                            var selectedProfile by remember { mutableStateOf("default") }
                            var countText by remember { mutableStateOf("50") }
                            var validityDaysText by remember { mutableStateOf("") }
                            var isUnlimitedDays by remember { mutableStateOf(true) }

                            // System selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedSystem == "HOTSPOT",
                                    onClick = { selectedSystem = "HOTSPOT" },
                                    label = { Text("هوتسبوت (Hotspot)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brightBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = innerBg,
                                        labelColor = titleColor
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = selectedSystem == "USER_MANAGER",
                                    onClick = { selectedSystem = "USER_MANAGER" },
                                    label = { Text("يوزرمانجر (User Manager)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brightBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = innerBg,
                                        labelColor = titleColor
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                            }

                            OutlinedTextField(
                                value = selectedProfile,
                                onValueChange = { selectedProfile = it },
                                label = { Text("اسم البروفايل (Profile) الفعلي بالراوتر *") },
                                placeholder = { Text("مثال: 200RY أو 1G") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                colors = textFieldColors
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = countText,
                                    onValueChange = { countText = it },
                                    label = { Text("العدد (1 - 500) *") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true,
                                    colors = textFieldColors
                                )

                                OutlinedTextField(
                                    value = if (isUnlimitedDays) "بدون تحديد" else validityDaysText,
                                    onValueChange = {
                                        validityDaysText = it
                                        isUnlimitedDays = false
                                    },
                                    label = { Text("صلاحية الأيام") },
                                    enabled = !isUnlimitedDays,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true,
                                    colors = textFieldColors
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { isUnlimitedDays = !isUnlimitedDays }
                            ) {
                                Checkbox(
                                    checked = isUnlimitedDays,
                                    onCheckedChange = { isUnlimitedDays = it },
                                    colors = CheckboxDefaults.colors(checkedColor = brightBlue)
                                )
                                Text("بدون حد للمدة (صلاحية مفتوحة)", fontSize = 12.sp, color = titleColor)
                            }

                            Button(
                                onClick = {
                                    val count = countText.toIntOrNull() ?: 10
                                    val days = if (isUnlimitedDays) null else validityDaysText.toIntOrNull()
                                    viewModel.batchCreateCardsNow(selectedRouter, selectedSystem, selectedProfile, count, days)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("adv_batch_create_cards_btn"),
                                enabled = !isCreatingCards
                            ) {
                                if (isCreatingCards) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.AddCard, contentDescription = null, tint = Color.White)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("إنشاء الكروت في الراوتر الآن", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            // Created cards report
                            if (createdCards.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = brightBlue.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                                    border = BorderStroke(1.dp, brightBlue.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "تم إنشاء ${createdCards.size} كرت بنجاح في راوتر [${selectedRouter?.name ?: "الرئيسي"}]:",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = accentBlue
                                        )
                                        createdCards.take(8).forEach { (code, pin) ->
                                            Text(
                                                text = "• كود: $code | PIN: $pin",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = titleColor
                                            )
                                        }
                                        if (createdCards.size > 8) {
                                            Text(
                                                text = "+ تم إنشاء باقي الكروت بنجاح.",
                                                fontSize = 10.sp,
                                                color = subtitleColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 4: Custom Buttons Editor & Feature Toggles
            if (selectedSection == 4) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "محرر الأزرار المتقدمة وتخصيصها",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = "إضافة أزرار جديدة، تعديل الأوامر، وتفعيل أو إيقاف أي ميزة",
                                        fontSize = 11.sp,
                                        color = subtitleColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { showAddButtonDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("adv_add_custom_button_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("زر جديد", fontSize = 11.sp, color = Color.White)
                                }
                            }

                            HorizontalDivider(color = cardBorder)

                            // Features Switches
                            Text(
                                text = "مفاتيح تشغيل وإيقاف الخصائص:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = titleColor
                            )
                            SwitchRowItem(
                                title = "كشف مشاركة الكروت في جهازين (Suspect Detection)",
                                checked = detectSharing,
                                titleColor = titleColor,
                                trackColor = brightBlue,
                                onChecked = {
                                    detectSharing = it
                                    viewModel.toggleFeatureSetting("detectCardSharing", it)
                                }
                            )
                            SwitchRowItem(
                                title = "قائمة وخيارات الكروت (Cards Menu Hub)",
                                checked = enableCardsMenu,
                                titleColor = titleColor,
                                trackColor = brightBlue,
                                onChecked = {
                                    enableCardsMenu = it
                                    viewModel.toggleFeatureSetting("enableCardsMenu", it)
                                }
                            )
                            SwitchRowItem(
                                title = "توليد الكروت التفاعلي (Voucher Creation Flow)",
                                checked = enableVouchers,
                                titleColor = titleColor,
                                trackColor = brightBlue,
                                onChecked = {
                                    enableVouchers = it
                                    viewModel.toggleFeatureSetting("enableVoucherCreation", it)
                                }
                            )
                            SwitchRowItem(
                                title = "أوامر تحكم المنافذ (Port Controls)",
                                checked = enablePorts,
                                titleColor = titleColor,
                                trackColor = brightBlue,
                                onChecked = {
                                    enablePorts = it
                                    viewModel.toggleFeatureSetting("enablePortControls", it)
                                }
                            )

                            HorizontalDivider(color = cardBorder)

                            // Buttons List
                            Text(
                                text = "الأزرار التفاعلية المعتمدة في البوت المتقدم (${customButtons.size} زر):",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = titleColor
                            )

                            customButtons.forEach { btn ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (btn.isEnabled) cardBg else innerBg,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = btn.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (btn.isEnabled) titleColor else subtitleColor
                                                )
                                                if (btn.isBuiltIn) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = brightBlue.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = "أساسي",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = accentBlue,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "الأمر: ${btn.command} • ${btn.description}",
                                                fontSize = 11.sp,
                                                color = subtitleColor
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { editingButton = btn },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "تعديل",
                                                    tint = accentBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (!btn.isBuiltIn) {
                                                IconButton(
                                                    onClick = { viewModel.deleteCustomButton(btn) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "حذف",
                                                        tint = crimsonRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = btn.isEnabled,
                                                onCheckedChange = { viewModel.toggleButtonEnabled(btn, it) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = brightBlue
                                                )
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

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = cardBg,
            titleContentColor = titleColor,
            textContentColor = subtitleColor,
            title = { Text("حذف بوت تليجرام المتقدم بالكامل؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "سيتم حذف البوت المتقدم المستقل وجميع إعداداته وأزراره المخصصة، وإلغاء الـ Webhook من تليجرام، وإزالة السكربت والجدولة من راوتر المايكروتك تماماً.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAdvancedTelegramBot(selectedRouter)
                        showDeleteConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("نعم، احذف البوت ونظف كل شيء", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء", color = titleColor)
                }
            }
        )
    }

    // Script Preview Dialog
    if (showScriptDialog) {
        val scriptText = viewModel.getAdvancedRouterScriptPreview(botToken, chatId, selectedRouter, detectSharing)
        Dialog(onDismissRequest = { showScriptDialog = false }) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سكربت المايكروتك السحابي التلقائي",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = titleColor
                        )
                        IconButton(
                            onClick = { showScriptDialog = false },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                        }
                    }

                    Text(
                        text = "انسخ هذا الكود والصقه في Terminal الراوتر للتثبيت اليدوي، أو اضغط زر التثبيت المباشر بالراوتر.",
                        fontSize = 11.sp,
                        color = subtitleColor
                    )

                    // Intentionally dark code container
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF0F172A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        LazyColumn(modifier = Modifier.padding(10.dp)) {
                            item {
                                Text(
                                    text = scriptText,
                                    color = Color(0xFF38BDF8),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(scriptText))
                            viewModel.snackbarMessage.value = "تم نسخ السكربت للحافظة بنجاح ✓"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("نسخ السكربت للحافظة", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }

    // Add / Edit Button Dialog
    if (showAddButtonDialog || editingButton != null) {
        AddEditCustomButtonDialog(
            existing = editingButton,
            isDarkTheme = isDarkTheme,
            onDismiss = {
                showAddButtonDialog = false
                editingButton = null
            },
            onSave = { btn ->
                viewModel.saveCustomButton(btn)
                showAddButtonDialog = false
                editingButton = null
            }
        )
    }

    // Guide Dialog
    if (showGuideDialog) {
        TelegramGuideDialog(onDismiss = { showGuideDialog = false })
    }
}

@Composable
private fun SwitchRowItem(
    title: String,
    checked: Boolean,
    titleColor: Color,
    trackColor: Color,
    onChecked: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 12.sp, color = titleColor, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = trackColor
            )
        )
    }
}

@Composable
fun AddEditCustomButtonDialog(
    existing: TelegramCustomButtonEntity?,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (TelegramCustomButtonEntity) -> Unit
) {
    val brightBlue = Color(0xFF1553D6)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = titleColor,
        unfocusedTextColor = titleColor,
        focusedContainerColor = innerBg,
        unfocusedContainerColor = innerBg,
        focusedBorderColor = brightBlue,
        unfocusedBorderColor = cardBorder,
        focusedLabelColor = accentBlue,
        unfocusedLabelColor = subtitleColor
    )

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var command by remember { mutableStateOf(existing?.command ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var actionType by remember { mutableStateOf(existing?.actionType ?: "TEXT") }
    var payload by remember { mutableStateOf(existing?.payload ?: "") }
    var isEnabled by remember { mutableStateOf(existing?.isEnabled ?: true) }

    Dialog(onDismissRequest = onDismiss) {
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (existing == null) "إضافة زر تفاعلي جديد" else "تعديل الزر التفاعلي",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = titleColor
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الزر الذي يظهر في تليجرام *") },
                    placeholder = { Text("مثال: ريستارت الراوتر") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("نص الأمر أو الأمر البرمجي *") },
                    placeholder = { Text("مثال: ريستارت أو /reboot") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                Text(
                    text = "نوع الإجراء المرتبط بالزر:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = actionType == "TEXT",
                        onClick = { actionType = "TEXT" },
                        label = { Text("رد نصي", fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brightBlue,
                            selectedLabelColor = Color.White,
                            containerColor = innerBg,
                            labelColor = titleColor
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = actionType == "ROUTER_COMMAND",
                        onClick = { actionType = "ROUTER_COMMAND" },
                        label = { Text("أمر راوتر", fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brightBlue,
                            selectedLabelColor = Color.White,
                            containerColor = innerBg,
                            labelColor = titleColor
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = actionType == "SUB_MENU_CARDS",
                        onClick = { actionType = "SUB_MENU_CARDS" },
                        label = { Text("قائمة كروت", fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brightBlue,
                            selectedLabelColor = Color.White,
                            containerColor = innerBg,
                            labelColor = titleColor
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text("محتوى الرد أو أمر الراوتر (Payload)") },
                    placeholder = { Text(if (actionType == "TEXT") "اكتب نص الرد..." else "مثال: /system reboot") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    minLines = 2,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف مختصر للزر") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("إلغاء", color = titleColor)
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank() && command.isNotBlank()) {
                                onSave(
                                    TelegramCustomButtonEntity(
                                        id = existing?.id ?: "btn_${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        command = command.trim(),
                                        description = description.trim(),
                                        actionType = actionType,
                                        payload = payload.trim(),
                                        isEnabled = isEnabled,
                                        isBuiltIn = existing?.isBuiltIn ?: false,
                                        sortOrder = existing?.sortOrder ?: 99
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("حفظ الزر", color = Color.White)
                    }
                }
            }
        }
    }
}
