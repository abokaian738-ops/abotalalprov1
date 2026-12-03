package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.FinancialRecordEntity
import com.example.data.utils.DeviceUtils
import com.example.ui.ConnectionScreenTab
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.dialogs.BackgroundMonitorControlCard
import com.example.ui.dialogs.BackgroundMonitorSettingsDialog
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SubDeepBlue = Color(0xFF0A2E8A)
private val SubBrightBlue = Color(0xFF1553D6)
private val SubCrimson = Color(0xFFD90429)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesHubScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val textPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val services = listOf(
        Triple("إنشاء وإضافة الكروت", "توليد كروت يوزرمانجر وهوتسبوت وطباعة", ScreenTab.ADD_CARDS) to Icons.Default.AddCard,
        Triple("نظام اليوزرمانجر", "إدارة الكروت والباقات والتوليد", ScreenTab.USER_MANAGER) to Icons.Default.Groups,
        Triple("نظام الهوتسبوت", "المستخدمون والسرعات والتوليد", ScreenTab.HOTSPOT) to Icons.Default.Wifi,
        Triple("المتصلون الآن (Active Users)", "مراقبة وطرد وحظر وتجديد المتصلين", ScreenTab.ACTIVE_USERS) to Icons.Default.Sensors,
        Triple("مصمم وقوالب الكروت", "تخصيص القوالب وطباعة PDF", ScreenTab.CARD_DESIGNER) to Icons.Default.Palette,
        Triple("المنافذ وقطع التوزيع", "استهلاك المنافذ وقطع الشبكة المتصلة", ScreenTab.PORTS_AND_DEVICES) to Icons.Default.SettingsEthernet,
        Triple("الراوترات المسجلة", "حالة الراوترات ومراقبة الأداء", ScreenTab.ROUTERS) to Icons.Default.Dns,
        Triple("أجهزة الشبكة والأبراج", "فحص Ping واستيراد النيبرز", ScreenTab.DEVICES) to Icons.Default.Hub,
        Triple("خريطة الشبكة والتوبولوجي", "تتبع مواقع الأبراج والروابط", ScreenTab.MAP) to Icons.Default.Map,
        Triple("الأدوات المميزة والصيانة", "الباقات، الفيلان، الجدار الناري، الكلاود", ScreenTab.TOOLS) to Icons.Default.Build,
        Triple("ربط وتنبيهات تليجرام", "تنبيهات البوت وسكربت الراوتر", ScreenTab.TELEGRAM) to Icons.Default.Send,
        Triple("بوت تليجرام المتقدم (Pro)", "كلاود تليجرام، الكروت، وكشف المشاركة", ScreenTab.ADVANCED_TELEGRAM) to Icons.Default.AutoAwesome,
        Triple("المساعد الشبكي الذكي", "تشخيص وأوامر المايكروتيك", ScreenTab.ASSISTANT) to Icons.Default.SmartToy,
        Triple("تشخيص ومشاكل الشبكة", "الراوترات والأجهزة المنقطعة", ScreenTab.ISSUES) to Icons.Default.Shield,
        Triple("المصروفات والمالية", "سجل المبيعات والمصروفات", ScreenTab.FINANCE) to Icons.Default.AccountBalanceWallet,
        Triple("الأنشطة الحديثة", "سجل العمليات والتنبيهات", ScreenTab.ACTIVITY) to Icons.Default.History
    )

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp + navBottom),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SubDeepBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(SubDeepBlue, SubBrightBlue)))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "جميع الخدمات والأدوات",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "مركز إدارة أنظمة المايكروتيك والشبكات",
                            fontSize = 11.sp,
                            color = Color(0xFFDBEAFE)
                        )
                    }
                    Surface(
                        onClick = { viewModel.openHotspotActiveSessions() },
                        shape = RoundedCornerShape(12.dp),
                        color = SubCrimson
                    ) {
                        Text(
                            text = "الأكتف والهوست",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        items(services) { (info, icon) ->
            val (title, subtitle, tab) = info
            Surface(
                onClick = {
                    if (tab == ScreenTab.HOTSPOT) {
                        viewModel.requestedHotspotTabIndex.value = 0
                    }
                    viewModel.setTab(tab)
                },
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDarkTheme) Color(0xFF1D3366) else Color(0xFFEFF4FF),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = title, tint = SubBrightBlue, modifier = Modifier.size(21.dp))
                            }
                        }
                        Column {
                            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            Text(subtitle, fontSize = 11.sp, color = textSecondary)
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesAndFinanceScreen(
    viewModel: TalalProViewModel,
    initialFilterType: String = "ALL", // "EXPENSE" or "ALL"
    modifier: Modifier = Modifier
) {
    val records by viewModel.financialRecords.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    var filterType by remember(initialFilterType) { mutableStateOf(initialFilterType) }
    var showAddDialog by remember { mutableStateOf(false) }
    var defaultTypeForDialog by remember { mutableStateOf(if (initialFilterType == "EXPENSE") "EXPENSE" else "INCOME") }

    val totalIncome = remember(records) { records.filter { it.type == "INCOME" }.sumOf { it.amount } }
    val totalExpense = remember(records) { records.filter { it.type == "EXPENSE" }.sumOf { it.amount } }
    val netBalance = totalIncome - totalExpense
    val fmt = remember { DecimalFormat("#,##0.##") }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH) }

    val filtered = remember(records, filterType) {
        when (filterType) {
            "INCOME" -> records.filter { it.type == "INCOME" }
            "EXPENSE" -> records.filter { it.type == "EXPENSE" }
            else -> records
        }
    }

    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val textPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column {
                        Text(
                            text = if (initialFilterType == "EXPENSE") "إدارة المصروفات" else "الحسابات المالية",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = textPrimary
                        )
                        Text(
                            text = "سجل مبيعات الكروت ومصروفات الشبكة",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.setTab(ScreenTab.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = SubDeepBlue)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            defaultTypeForDialog = if (filterType == "EXPENSE") "EXPENSE" else "INCOME"
                            showAddDialog = true
                        },
                        modifier = Modifier.testTag("add_financial_record_button")
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = "إضافة سجل مالي", tint = SubCrimson)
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
                .padding(paddingValues)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SubDeepBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(SubDeepBlue, SubBrightBlue)))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("الملخص المالي الصافي", color = Color(0xFFDBEAFE), fontSize = 12.sp)
                        Text(
                            text = "${fmt.format(netBalance)} ر.ي",
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("إجمالي المبيعات", fontSize = 10.sp, color = Color(0xFFD1FAE5))
                                    Text(fmt.format(totalIncome), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("إجمالي المصروفات", fontSize = 10.sp, color = Color(0xFFFEE2E2))
                                    Text(fmt.format(totalExpense), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "الكل", "INCOME" to "المبيعات", "EXPENSE" to "المصروفات").forEach { (key, label) ->
                        FilterChip(
                            selected = filterType == key,
                            onClick = { filterType = key },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = SubBrightBlue, modifier = Modifier.size(40.dp))
                            Text("لا توجد سجلات مالية بعد", fontWeight = FontWeight.Bold, color = textPrimary)
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SubCrimson)
                            ) {
                                Text("إضافة عملية بيع أو مصروف", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val isIncome = item.type == "INCOME"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isIncome) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isIncome) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                            contentDescription = null,
                                            tint = if (isIncome) Color(0xFF059669) else SubCrimson,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textPrimary)
                                    Text(
                                        "${item.category} • ${dateFmt.format(Date(item.timestamp))}",
                                        fontSize = 10.sp,
                                        color = textSecondary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = (if (isIncome) "+" else "-") + fmt.format(item.amount),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (isIncome) Color(0xFF059669) else SubCrimson
                                )
                                IconButton(onClick = { viewModel.deleteFinancialRecord(item) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddFinancialRecordDialog(
            initialType = defaultTypeForDialog,
            onDismiss = { showAddDialog = false },
            onSave = { type, title, category, amount, notes ->
                viewModel.addFinancialRecord(type, title, category, amount, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddFinancialRecordDialog(
    initialType: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, String) -> Unit
) {
    var recordType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("تسجيل عملية مالية", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SubDeepBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = recordType == "INCOME",
                        onClick = { recordType = "INCOME" },
                        label = { Text("مبيعات / دخل") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = recordType == "EXPENSE",
                        onClick = { recordType = "EXPENSE" },
                        label = { Text("مصروفات") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("البيان / الوصف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("التصنيف (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull() ?: 0.0
                            if (title.isNotBlank() && amount > 0.0) {
                                onSave(recordType, title, category, amount, notes)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SubDeepBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentActivityAndReportsScreen(
    viewModel: TalalProViewModel,
    isReportsMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.recentLogs.collectAsState()
    val alerts by viewModel.allAlerts.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val umUsers by viewModel.userManagerUsers.collectAsState()
    val hsUsers by viewModel.hotspotUsers.collectAsState()
    val records by viewModel.financialRecords.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH) }
    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val textPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column {
                        Text(
                            text = if (isReportsMode) "التقارير والإحصائيات" else "الأنشطة الحديثة",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = textPrimary
                        )
                        Text(
                            text = "ملخص الراوترات، الكروت، وسجل الأحداث",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.setTab(ScreenTab.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = SubDeepBlue)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.markAllAlertsRead() }) {
                        Icon(Icons.Default.DoneAll, contentDescription = "تحديد الكل كمقروء", tint = SubBrightBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cardBg)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        modifier = modifier
    ) { paddingValues ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = if (isReportsMode) 112.dp + navBottom else 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportMiniMetric("الراوترات المتصلة", "${routers.count { it.isOnline }}/${routers.size}", SubDeepBlue, cardBg, textPrimary, Modifier.weight(1f))
                    ReportMiniMetric("كروت يوزرمانجر", "${umUsers.size}", Color(0xFF059669), cardBg, textPrimary, Modifier.weight(1f))
                    ReportMiniMetric("كروت الهوتسبوت", "${hsUsers.size}", SubCrimson, cardBg, textPrimary, Modifier.weight(1f))
                }
            }

            if (isReportsMode) {
                item {
                    val sales = records.filter { it.type == "INCOME" }.sumOf { it.amount }
                    val expenses = records.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تقرير الأداء المالي", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
                            Text("إجمالي المبيعات المسجلة: $sales", fontSize = 12.sp, color = Color(0xFF059669))
                            Text("إجمالي المصروفات المسجلة: $expenses", fontSize = 12.sp, color = SubCrimson)
                            Text("التنبيهات النشطة: ${alerts.count { !it.isRead }}", fontSize = 12.sp, color = textSecondary)
                        }
                    }
                }
            }

            item {
                Text("سجل العمليات الأخيرة (${logs.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
            }

            if (logs.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = cardBg, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "لا توجد أنشطة مسجلة حتى الآن",
                            color = textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(logs.take(40), key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (log.isSuccess) Color(0xFF10B981) else SubCrimson)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.action, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textPrimary)
                                Text(log.details, fontSize = 11.sp, color = textSecondary)
                                Text(dateFmt.format(Date(log.timestamp)), fontSize = 10.sp, color = textSecondary.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMiniMetric(
    title: String,
    value: String,
    accent: Color,
    cardBg: Color,
    textPrimary: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(title, fontSize = 10.sp, color = textPrimary, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileAndHelpScreen(
    viewModel: TalalProViewModel,
    isHelpMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val activeRouter by viewModel.activeRouter.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()

    val fingerprint = remember { DeviceUtils.getDeviceFingerprint(context) }
    val devName = stringResource(R.string.dev_name)
    val devContacts = stringResource(R.string.dev_contacts)
    var showBgMonitorSettings by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val encrypted = viewModel.exportEncryptedBackup()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(encrypted.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.snackbarMessage.value = "تم تصدير النسخة المشفرة بنجاح ✓"
                } catch (e: Exception) {
                    viewModel.snackbarMessage.value = "تعذر تصدير النسخة الاحتياطية"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val content = BufferedReader(InputStreamReader(stream)).readText()
                    viewModel.importEncryptedBackup(content)
                }
            } catch (e: Exception) {
                viewModel.snackbarMessage.value = "تعذر قراءة الملف المحدد"
            }
        }
    }

    val bgColor = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val textPrimary = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = if (isHelpMode) "الإرشاد والمساعدة" else "الملف الشخصي والإعدادات",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.setTab(ScreenTab.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = SubDeepBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cardBg)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isHelpMode) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SubDeepBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(SubDeepBlue, SubBrightBlue)))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = activeRouter?.name?.ifBlank { activeRouter?.host ?: "" } ?: "ABOTALAL CARDS",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = activeRouter?.let { "${it.host}:${it.port} • ${it.username}" } ?: "لا يوجد راوتر متصل حالياً",
                            color = Color(0xFFDBEAFE),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "معرف الجهاز: $fingerprint • الراوترات المسجلة: ${routers.size}",
                            color = Color(0xFFBFDBFE),
                            fontSize = 11.sp
                        )
                    }
                }

                ProfileActionRowCard(
                    title = "نسخ معرف الجهاز ($fingerprint)",
                    icon = Icons.Default.ContentCopy,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = {
                        clipboard.setText(AnnotatedString(fingerprint))
                        viewModel.snackbarMessage.value = "تم نسخ معرف الجهاز"
                    }
                )
                ProfileActionRowCard(
                    title = "تصدير نسخة مشفرة للراوترات",
                    icon = Icons.Default.Download,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = { exportLauncher.launch("abotalal_routers_backup.enc") }
                )
                ProfileActionRowCard(
                    title = "استيراد نسخة مشفرة",
                    icon = Icons.Default.UploadFile,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = { importLauncher.launch(arrayOf("*/*")) }
                )
                ProfileActionRowCard(
                    title = if (isDarkTheme) "تفعيل الوضع الفاتح" else "تفعيل الوضع الليلي",
                    icon = if (isDarkTheme) Icons.Default.WbSunny else Icons.Default.NightsStay,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = { viewModel.toggleDarkTheme() }
                )
                ProfileActionRowCard(
                    title = if (soundEnabled) "إيقاف الأصوات التنبيهية" else "تشغيل الأصوات التنبيهية",
                    icon = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = { viewModel.toggleSound() }
                )
                BackgroundMonitorControlCard(
                    routers = routers,
                    isDarkTheme = isDarkTheme,
                    onOpenSettings = { showBgMonitorSettings = true }
                )
                ProfileActionRowCard(
                    title = "إعدادات بوت تليجرام والتنبيهات",
                    icon = Icons.Default.Send,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = { viewModel.setTab(ScreenTab.TELEGRAM) }
                )
                ProfileActionRowCard(
                    title = "بوت تليجرام المتقدم (Pro Cloud)",
                    icon = Icons.Default.AutoAwesome,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    onClick = { viewModel.setTab(ScreenTab.ADVANCED_TELEGRAM) }
                )
                ProfileActionRowCard(
                    title = "العودة لشاشة الاتصال والراوترات المسجلة",
                    icon = Icons.Default.Router,
                    cardBg = cardBg,
                    textPrimary = SubCrimson,
                    onClick = { viewModel.openConnectionScreen(ConnectionScreenTab.REGISTERED_ROUTERS) }
                )
            } else {
                HelpInfoCard(
                    title = "1. تفعيل واجهة API في راوتر المايكروتيك",
                    body = "تأكد من تفعيل خدمة api على المنفذ 8728 أو api-ssl على المنفذ 8729 من المسار IP -> Services داخل Winbox.",
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
                HelpInfoCard(
                    title = "2. الربط عن بُعد عبر MikroTik Cloud",
                    body = "يمكنك تفعيل IP Cloud من قائمة «النسخ الاحتياطية والأدوات» بنقرة واحدة ثم استخدام رابط الكلاود في شاشة الاتصال.",
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
                HelpInfoCard(
                    title = "3. دعم نظام اليوزرمانجر والهوتسبوت",
                    body = "يدعم التطبيق RouterOS v6 و v7 مع مزامنة الكروت والباقات والاتصالات النشطة وتصميم قوالب طباعة PDF.",
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                ProfileActionRowCard(
                    title = "فتح دليل الربط السريع بالراوتر",
                    icon = Icons.Default.Cloud,
                    cardBg = cardBg,
                    textPrimary = SubBrightBlue,
                    onClick = { viewModel.showCloudGuideDialog.value = true }
                )
                ProfileActionRowCard(
                    title = "التحدث مع المساعد الشبكي الذكي",
                    icon = Icons.Default.SmartToy,
                    cardBg = cardBg,
                    textPrimary = SubDeepBlue,
                    onClick = { viewModel.setTab(ScreenTab.ASSISTANT) }
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("الدعم الفني والتطوير", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
                        Text(devName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SubBrightBlue)
                        Text("أرقام التواصل: $devContacts", fontSize = 12.sp, color = textSecondary)
                    }
                }
            }

            if (!isHelpMode) {
                Spacer(modifier = Modifier.navigationBarsPadding().height(112.dp))
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showBgMonitorSettings) {
        BackgroundMonitorSettingsDialog(
            routers = routers,
            isDarkTheme = isDarkTheme,
            onDismiss = { showBgMonitorSettings = false }
        )
    }
}

@Composable
private fun ProfileActionRowCard(
    title: String,
    icon: ImageVector,
    cardBg: Color,
    textPrimary: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = SubBrightBlue, modifier = Modifier.size(20.dp))
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun HelpInfoCard(
    title: String,
    body: String,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
            Text(body, fontSize = 12.sp, color = textSecondary, lineHeight = 18.sp)
        }
    }
}

@Composable
fun AboutAppDialog(
    onDismiss: () -> Unit
) {
    val devName = stringResource(R.string.dev_name)
    val devContacts = stringResource(R.string.dev_contacts)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, SubBrightBlue.copy(alpha = 0.25f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(84.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo_img),
                        contentDescription = "ABOTALAL CARDS Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }
                Text("ABOTALAL CARDS", fontSize = 19.sp, fontWeight = FontWeight.Black, color = SubDeepBlue)
                Text("الإصدار v3.0 • com.abotalalcardspro.app", fontSize = 11.sp, color = Color(0xFF64748B))
                Text(
                    text = "منظومة احترافية متكاملة لإدارة راوترات المايكروتيك، اليوزرمانجر، الهوتسبوت، وتصميم وطباعة الكروت.",
                    fontSize = 12.sp,
                    color = Color(0xFF334155),
                    textAlign = TextAlign.Center
                )
                HorizontalDivider()
                Text("تطوير: $devName", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SubDeepBlue)
                Text(devContacts, fontSize = 12.sp, color = SubCrimson, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SubDeepBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إغلاق", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun QuickCreateActionSheet(
    viewModel: TalalProViewModel,
    onDismiss: () -> Unit
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val sheetBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val titleColor = if (isDarkTheme) Color.White else SubDeepBlue
    val itemBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFC)
    val itemBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val itemText = if (isDarkTheme) Color.White else Color(0xFF0F1E3D)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = sheetBg,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("إضافة وإجراء سريع", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = titleColor)
                QuickSheetItem("إنشاء وإضافة الكروت (شامل + PDF)", Icons.Default.AddCard, SubBrightBlue, itemBg, itemBorder, itemText) {
                    onDismiss()
                    viewModel.setTab(ScreenTab.ADD_CARDS)
                }
                QuickSheetItem("إنشاء وتوليد كروت يوزرمانجر", Icons.Default.Groups, SubDeepBlue, itemBg, itemBorder, itemText) {
                    onDismiss()
                    viewModel.setTab(ScreenTab.USER_MANAGER)
                }
                QuickSheetItem("إنشاء وتوليد كروت هوتسبوت", Icons.Default.Wifi, SubBrightBlue, itemBg, itemBorder, itemText) {
                    onDismiss()
                    viewModel.requestedHotspotTabIndex.value = 3
                    viewModel.setTab(ScreenTab.HOTSPOT)
                }
                QuickSheetItem("تسجيل عملية بيع أو مصروف", Icons.Default.ReceiptLong, SubCrimson, itemBg, itemBorder, itemText) {
                    onDismiss()
                    viewModel.setTab(ScreenTab.EXPENSES)
                }
                QuickSheetItem("إضافة جهاز أو برج شبكة", Icons.Default.Hub, Color(0xFF059669), itemBg, itemBorder, itemText) {
                    onDismiss()
                    viewModel.showAddDeviceDialog.value = true
                }
                QuickSheetItem("تسجيل الدخول لراوتر آخر", Icons.Default.Router, Color(0xFF7C3AED), itemBg, itemBorder, itemText) {
                    onDismiss()
                    viewModel.openConnectionScreen(ConnectionScreenTab.LOGIN_DETAILS)
                }
            }
        }
    }
}

@Composable
private fun QuickSheetItem(
    title: String,
    icon: ImageVector,
    tint: Color,
    itemBg: Color,
    itemBorder: Color,
    itemText: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = itemBg,
        border = BorderStroke(1.dp, itemBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = itemText)
        }
    }
}
