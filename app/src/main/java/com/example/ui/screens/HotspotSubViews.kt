package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.*
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.utils.CardPdfGenerator
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HotspotReportsSubView(
    router: RouterEntity?,
    users: List<HotspotUserEntity>,
    activeSessions: List<HotspotActiveSessionEntity>,
    profiles: List<HotspotProfileEntity>,
    batches: List<CardBatchEntity>,
    isDarkTheme: Boolean,
    onSync: () -> Unit,
    onOpenActive: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    val hsBatches = remember(batches, router?.id) {
        batches.filter {
            it.serverType.equals("HOTSPOT", ignoreCase = true) &&
                (router == null || it.routerId == router.id)
        }
    }
    val disabledCount = remember(users) { users.count { it.isDisabled } }
    val onlineUsersCount = remember(users, activeSessions) { maxOf(users.count { it.isOnline }, activeSessions.size) }
    val profileDistribution = remember(users) {
        users.groupBy { it.profile.ifBlank { "default" } }
            .entries
            .sortedByDescending { it.value.size }
    }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HotspotReportStatCard("إجمالي الكروت", "${users.size}", accentBlue, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
                HotspotReportStatCard("المتصلون الآن", "$onlineUsersCount", SysEmerald, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
                HotspotReportStatCard("المعطلة", "$disabledCount", SysCrimson, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HotspotReportStatCard("الباقات", "${profiles.size}", SysAmber, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
                HotspotReportStatCard("دفعات الهوتسبوت", "${hsBatches.size}", SysDeepBlue, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("توزيع الكروت حسب الباقة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = onOpenActive, modifier = Modifier.heightIn(min = 40.dp)) {
                                Text("عرض المتصلين", fontSize = 11.sp, color = SysEmerald, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onSync, modifier = Modifier.heightIn(min = 40.dp)) {
                                Text("تحديث", fontSize = 11.sp, color = accentBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (profileDistribution.isEmpty()) {
                        Text("لا توجد بيانات كروت هوتسبوت مسجلة بعد", fontSize = 12.sp, color = subtitleColor)
                    } else {
                        profileDistribution.forEach { (profName, list) ->
                            val ratio = (list.size.toFloat() / users.size.coerceAtLeast(1)).coerceIn(0.04f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(profName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
                                    Text("${list.size} كرت", fontSize = 11.sp, color = accentBlue, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = accentBlue,
                                    trackColor = innerBg,
                                    modifier = Modifier.fillMaxWidth().height(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("أحدث دفعات الهوتسبوت (${hsBatches.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
        }

        if (hsBatches.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "لا توجد دفعات هوتسبوت مولدة حالياً.",
                        fontSize = 12.sp,
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(20.dp)
                    )
                }
            }
        } else {
            items(hsBatches.take(20), key = { it.id }) { batch ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("دفعة #${batch.batchCode} (${batch.profileName})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                            Text("العدد: ${batch.cardsCount} • الفئة: ${batch.priceLabel} • ${dateFmt.format(Date(batch.createdAt))}", fontSize = 11.sp, color = subtitleColor)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (batch.isDisabled) SysCrimson.copy(alpha = 0.14f) else SysEmerald.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (batch.isDisabled) "معطلة" else "نشطة",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (batch.isDisabled) SysCrimson else SysEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotReportStatCard(
    title: String,
    value: String,
    accent: Color,
    cardBg: Color,
    cardBorder: Color,
    subtitleColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(title, fontSize = 10.sp, color = subtitleColor, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun HotspotAccountsSubView(
    viewModel: TalalProViewModel,
    isDarkTheme: Boolean,
    onOpenFullFinance: () -> Unit
) {
    val records by viewModel.financialRecords.collectAsState()
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val fmt = remember { DecimalFormat("#,##0.##") }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH) }

    val totalIncome = remember(records) { records.filter { it.type == "INCOME" }.sumOf { it.amount } }
    val totalExpense = remember(records) { records.filter { it.type == "EXPENSE" }.sumOf { it.amount } }
    val net = totalIncome - totalExpense

    var showQuickAddRecord by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ملخص حسابات ومبيعات الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HotspotReportStatCard("المبيعات / الدخل", fmt.format(totalIncome), SysEmerald, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
                        HotspotReportStatCard("المصروفات", fmt.format(totalExpense), SysCrimson, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
                        HotspotReportStatCard("الصافي", fmt.format(net), SysBrightBlue, cardBg, cardBorder, subtitleColor, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showQuickAddRecord = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة قيد مالي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenFullFinance,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("السجل المالي الكامل", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        }
                    }
                }
            }
        }

        if (records.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, cardBorder), shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "لا توجد قيود مالية مسجلة حتى الآن.",
                        fontSize = 12.sp,
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    )
                }
            }
        } else {
            items(records.take(30), key = { it.id }) { rec ->
                val isInc = rec.type == "INCOME"
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                            if (rec.notes.isNotBlank()) {
                                Text(rec.notes, fontSize = 11.sp, color = subtitleColor)
                            }
                            Text(dateFmt.format(Date(rec.timestamp)), fontSize = 10.sp, color = subtitleColor)
                        }
                        Text(
                            text = "${if (isInc) "+" else "-"}${fmt.format(rec.amount)}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = if (isInc) SysEmerald else SysCrimson
                        )
                    }
                }
            }
        }
    }

    if (showQuickAddRecord) {
        var title by remember { mutableStateOf("مبيعات كروت هوتسبوت") }
        var amountText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var isIncome by remember { mutableStateOf(true) }

        Dialog(onDismissRequest = { showQuickAddRecord = false }) {
            Surface(shape = RoundedCornerShape(18.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("إضافة سجل مالي للهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("دخل / مبيعات") }, modifier = Modifier.weight(1f))
                        FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("مصروف") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("البيان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("المبلغ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showQuickAddRecord = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                if (title.isNotBlank() && amt > 0.0) {
                                    viewModel.addFinancialRecord(
                                        type = if (isIncome) "INCOME" else "EXPENSE",
                                        title = title,
                                        category = "هوتسبوت",
                                        amount = amt,
                                        notes = notes
                                    )
                                    showQuickAddRecord = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("حفظ", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HotspotLoginPageSubView(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var htmlDir by remember { mutableStateOf("flash/hotspot") }
    var hotspotProfilesRaw by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoadingProfiles by remember { mutableStateOf(false) }

    fun refreshHotspotServerProfiles() {
        if (router == null) return
        isLoadingProfiles = true
        viewModel.executeSpecialToolCommand(router, "/ip/hotspot/profile/print") { res ->
            if (res.isSuccess) {
                hotspotProfilesRaw = res.results
                res.results.firstOrNull()?.get("html-directory")?.takeIf { it.isNotBlank() }?.let {
                    htmlDir = it
                }
            }
            isLoadingProfiles = false
        }
    }

    LaunchedEffect(router?.id) {
        refreshHotspotServerProfiles()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = accentBlue.copy(alpha = 0.14f), modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Web, contentDescription = null, tint = accentBlue)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إعدادات صفحة الدخول (Login HTML)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                            Text("تحديد مجلد ملفات صفحة الدخول في سيرفرات الهوتسبوت", fontSize = 11.sp, color = subtitleColor)
                        }
                    }

                    OutlinedTextField(
                        value = htmlDir,
                        onValueChange = { htmlDir = it },
                        label = { Text("مسار مجلد HTML (مثال: flash/hotspot)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("hotspot", "flash/hotspot", "flash/login").forEach { preset ->
                            SuggestionChip(
                                onClick = { htmlDir = preset },
                                label = { Text(preset, fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 40.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { refreshHotspotServerProfiles() },
                            enabled = !isLoadingProfiles && router != null,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("قراءة من الراوتر", fontSize = 12.sp, color = titleColor)
                        }
                        Button(
                            onClick = { viewModel.setHotspotHtmlDirectory(router, htmlDir) },
                            enabled = router != null && htmlDir.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("تطبيق المسار الآن", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Text("بروفايلات سيرفر الهوتسبوت الحالية (${hotspotProfilesRaw.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
        }

        if (isLoadingProfiles) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accentBlue)
                }
            }
        } else if (hotspotProfilesRaw.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, cardBorder), shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "اضغط 'قراءة من الراوتر' لعرض مسارات صفحات الدخول الحالية على المايكروتيك.",
                        fontSize = 12.sp,
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(20.dp)
                    )
                }
            }
        } else {
            items(hotspotProfilesRaw) { row ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(row["name"] ?: "hsprof", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                        Text("مجلد الصفحة: ${row["html-directory"] ?: "غير محدد"}", fontSize = 11.sp, color = accentBlue)
                        Text("عنوان DNS: ${row["dns-name"] ?: "-"} • IP: ${row["hotspot-address"] ?: "-"}", fontSize = 11.sp, color = subtitleColor)
                    }
                }
            }
        }
    }
}

@Composable
fun UrgentHotspotCardsDialog(
    router: RouterEntity?,
    profiles: List<HotspotProfileEntity>,
    lastGeneratedBatch: List<GeneratedCardPrintItem>,
    cardTemplates: List<CardTemplateEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onGenerateUrgent: (prefix: String, count: Int, profile: String, length: Int, uptime: String, bytes: String, priceLabel: String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var selectedProfile by remember(profiles) { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var count by remember { mutableStateOf(3) }
    var length by remember { mutableStateOf(8) }
    var prefix by remember { mutableStateOf("") }
    var triggered by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = CircleShape, color = SysAmber.copy(alpha = 0.16f), modifier = Modifier.size(36.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = SysAmber)
                            }
                        }
                        Column {
                            Text("⚡ كروت مستعجلة (هوتسبوت) ⚡", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                            Text("توليد فوري ونسخ أو طباعة بنقرة واحدة", fontSize = 10.sp, color = subtitleColor)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                if (profiles.isNotEmpty()) {
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("الباقة: $selectedProfile", modifier = Modifier.weight(1f), color = titleColor)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            profiles.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.name} (${p.rateLimit})") },
                                    onClick = { selectedProfile = p.name; menuOpen = false }
                                )
                            }
                        }
                    }
                }

                Text("العدد السريع:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1, 3, 5, 10).forEach { c ->
                        FilterChip(
                            selected = count == c,
                            onClick = { count = c },
                            label = { Text("$c", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { prefix = it },
                        label = { Text("بادئة", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = length.toString(),
                        onValueChange = { length = it.toIntOrNull()?.coerceIn(4, 14) ?: 8 },
                        label = { Text("طول الرقم", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        if (router != null) {
                            triggered = true
                            onGenerateUrgent(prefix, count, selectedProfile, length, "", "", selectedProfile)
                        }
                    },
                    enabled = router != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SysAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hs_urgent_generate_btn")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("توليد $count كرت مستعجل الآن", fontWeight = FontWeight.Bold, color = Color.White)
                }

                if (triggered && lastGeneratedBatch.isNotEmpty()) {
                    HorizontalDivider(color = cardBorder)
                    val previewText = lastGeneratedBatch.take(10).joinToString("\n") { it.username }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(previewText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor, modifier = Modifier.padding(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(lastGeneratedBatch.joinToString("\n") { it.username })) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("نسخ", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                val tmpl = (cardTemplates.firstOrNull() ?: CardTemplateEntity()).copy(usernameDigits = length)
                                val pdf = CardPdfGenerator.generateA4CardsPdf(context, tmpl, lastGeneratedBatch)
                                if (pdf != null) CardPdfGenerator.openPdfOnDevice(context, pdf)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HotspotQuickServiceDialog(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onOpenToolsScreen: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var macOrHost by remember { mutableStateOf("") }
    var serviceComment by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(0) } // 0 = IP Binding Bypass, 1 = Walled Garden Allow

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إضافة خدمة هوتسبوت سريعة", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        label = { Text("تجاوز جهاز (Bypass)", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        label = { Text("موقع مجاني (Walled)", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = macOrHost,
                    onValueChange = { macOrHost = it },
                    label = { Text(if (mode == 0) "MAC أو IP الجهاز" else "اسم النطاق (مثال: *.whatsapp.net)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serviceComment,
                    onValueChange = { serviceComment = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (router != null && macOrHost.isNotBlank()) {
                            val cleanTarget = macOrHost.trim()
                            val cleanNote = serviceComment.trim().ifBlank { "ABOTALAL_SERVICE" }
                            val cmd = if (mode == 0) {
                                if (cleanTarget.contains(":")) {
                                    "/ip/hotspot/ip-binding/add =mac-address=$cleanTarget =type=bypassed =comment=$cleanNote"
                                } else {
                                    "/ip/hotspot/ip-binding/add =address=$cleanTarget =type=bypassed =comment=$cleanNote"
                                }
                            } else {
                                "/ip/hotspot/walled-garden/add =dst-host=$cleanTarget =action=allow =comment=$cleanNote"
                            }
                            viewModel.executeSpecialToolCommand(router, cmd) { res ->
                                viewModel.snackbarMessage.value = if (res.isSuccess) {
                                    "تمت إضافة خدمة الهوتسبوت بنجاح ✓"
                                } else {
                                    "تعذر تنفيذ الخدمة: ${res.errorMessage ?: "خطأ"}"
                                }
                                onDismiss()
                            }
                        }
                    },
                    enabled = router != null && macOrHost.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("تطبيق الخدمة في الراوتر", fontWeight = FontWeight.Bold, color = Color.White)
                }

                HorizontalDivider(color = cardBorder)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { viewModel.toggleFreeNetworkMode(router, true) },
                        enabled = router != null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("فتح الشبكة مجاناً", fontSize = 11.sp, color = SysEmerald, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.toggleFreeNetworkMode(router, false) },
                        enabled = router != null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("إعادة بوابة الكروت", fontSize = 11.sp, color = SysCrimson, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenToolsScreen()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text("فتح جميع الأدوات المتقدمة", fontSize = 12.sp, color = SysBrightBlue, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
