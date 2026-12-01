package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.ui.TalalProViewModel
import com.example.ui.components.*
import com.example.ui.utils.CardPdfGenerator
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UmBatchReportsSubView(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean,
    onOpenAddCardsScreen: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val batches by viewModel.cardBatches.collectAsState()
    val templates by viewModel.cardTemplates.collectAsState()
    val selectedBatchItems by viewModel.selectedBatchItems.collectAsState()

    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var onlyUserManager by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }
    var viewingBatch by remember { mutableStateOf<CardBatchEntity?>(null) }
    var a4PreviewCards by remember { mutableStateOf<List<GeneratedCardPrintItem>>(emptyList()) }
    var a4PreviewTemplate by remember { mutableStateOf<CardTemplateEntity?>(null) }

    val filteredBatches = remember(batches, onlyUserManager, search, router?.id) {
        batches.filter { b ->
            val matchType = !onlyUserManager || b.serverType.equals("USER_MANAGER", ignoreCase = true)
            val matchSearch = search.isBlank() ||
                b.batchCode.contains(search, ignoreCase = true) ||
                b.profileName.contains(search, ignoreCase = true) ||
                b.routerName.contains(search, ignoreCase = true)
            matchType && matchSearch
        }
    }
    val totalCardsInBatches = remember(filteredBatches) { filteredBatches.sumOf { it.cardsCount } }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH) }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("تقارير الدفعات المولدة", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                            Text("عدد الدفعات: ${filteredBatches.size} • إجمالي الكروت: $totalCardsInBatches", fontSize = 11.sp, color = subtitleColor)
                        }
                        TextButton(onClick = onOpenAddCardsScreen) {
                            Text("صفحة الدفعات", fontSize = 11.sp, color = accentBlue, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = onlyUserManager,
                            onClick = { onlyUserManager = true },
                            label = { Text("يوزرمانجر فقط", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = !onlyUserManager,
                            onClick = { onlyUserManager = false },
                            label = { Text("كل الدفعات", fontSize = 11.sp) }
                        )
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("بحث برمز الدفعة أو الباقة...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subtitleColor) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (filteredBatches.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, cardBorder), shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "لا توجد دفعات مسجلة في هذا التصنيف حالياً.",
                        color = subtitleColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    )
                }
            }
        } else {
            items(filteredBatches, key = { it.id }) { batch ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text("دفعة #${batch.batchCode} • ${batch.profileName}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                Text(
                                    text = "${batch.cardsCount} كرت • الفئة: ${batch.priceLabel} • ${dateFmt.format(Date(batch.createdAt))}",
                                    fontSize = 11.sp,
                                    color = subtitleColor
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (batch.isDisabled) SysCrimson.copy(alpha = 0.14f) else SysEmerald.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (batch.isDisabled) "معطلة" else "فعالة",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (batch.isDisabled) SysCrimson else SysEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.selectedBatchIdForView.value = batch.id
                                    viewingBatch = batch
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("عرض الكروت", fontSize = 11.sp, color = titleColor)
                            }
                            OutlinedButton(
                                onClick = {
                                    val tmpl = templates.firstOrNull { it.id == batch.templateId }
                                        ?: templates.firstOrNull()
                                        ?: CardTemplateEntity()
                                    scope.launch {
                                        val items = viewModel.getBatchPrintItems(batch)
                                        a4PreviewTemplate = tmpl
                                        a4PreviewCards = items
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("معاينة A4", fontSize = 11.sp, color = accentBlue, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    val tmpl = templates.firstOrNull { it.id == batch.templateId }
                                        ?: templates.firstOrNull()
                                        ?: CardTemplateEntity()
                                    scope.launch {
                                        val items = viewModel.getBatchPrintItems(batch)
                                        val pdf = CardPdfGenerator.generateA4CardsPdf(context, tmpl, items)
                                        if (pdf != null) CardPdfGenerator.openPdfOnDevice(context, pdf)
                                        else Toast.makeText(context, "تعذر إنشاء PDF", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("PDF", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    viewingBatch?.let { batch ->
        Dialog(onDismissRequest = { viewingBatch = null }) {
            Surface(shape = RoundedCornerShape(18.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("كروت الدفعة #${batch.batchCode}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        IconButton(onClick = { viewingBatch = null }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }
                    HorizontalDivider(color = cardBorder)
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectedBatchItems, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF),
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.username, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = titleColor)
                                    Text(item.profileName, fontSize = 11.sp, color = accentBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    a4PreviewTemplate?.let { tmpl ->
        val bgBmp = remember(tmpl.bgImageUri, tmpl.enableBackground) {
            if (tmpl.enableBackground && tmpl.bgImageUri.isNotBlank()) CardPdfGenerator.loadBitmapFromPathOrUri(context, tmpl.bgImageUri) else null
        }
        val logoBmp = remember(tmpl.logoImageUri, tmpl.enableLogo) {
            if (tmpl.enableLogo && tmpl.logoImageUri.isNotBlank()) CardPdfGenerator.loadBitmapFromPathOrUri(context, tmpl.logoImageUri) else null
        }
        A4SheetPreviewDialog(
            template = tmpl,
            bgBitmap = bgBmp,
            logoBitmap = logoBmp,
            cards = a4PreviewCards,
            onDismiss = { a4PreviewTemplate = null },
            onExportAndOpenPdf = {
                val pdf = CardPdfGenerator.generateA4CardsPdf(context, tmpl, a4PreviewCards)
                a4PreviewTemplate = null
                if (pdf != null) CardPdfGenerator.openPdfOnDevice(context, pdf)
            }
        )
    }
}

@Composable
fun UmAdvancedSubView(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean,
    onOpenCardDesigner: () -> Unit,
    onOpenSpecialTools: () -> Unit,
    onOpenDeleteExpired: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var commandOutput by remember { mutableStateOf<String?>(null) }
    var isRunningCmd by remember { mutableStateOf(false) }

    fun runUmQuery(cmd: String, label: String) {
        if (router == null) return
        isRunningCmd = true
        viewModel.executeSpecialToolCommand(router, cmd) { res ->
            isRunningCmd = false
            commandOutput = if (res.isSuccess) {
                if (res.results.isEmpty()) "$label: لا توجد سجلات."
                else "$label (${res.results.size}):\n" + res.results.take(15).joinToString("\n") { row ->
                    row.entries.take(4).joinToString(" | ") { "${it.key}=${it.value}" }
                }
            } else {
                "تعذر تنفيذ الاستعلام: ${res.errorMessage ?: "خطأ"}"
            }
        }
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
                    Text("أدوات اليوزرمانجر المتقدمة", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    Text("فحص الجلسات، تصاميم الطباعة، وتنظيف قاعدة اليوزرمانجر على الراوتر", fontSize = 11.sp, color = subtitleColor)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { runUmQuery("/tool/user-manager/session/print ?active=true", "جلسات UM v6 النشطة") },
                            enabled = router != null && !isRunningCmd,
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("فحص جلسات v6", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { runUmQuery("/user-manager/session/print ?active=true", "جلسات UM v7 النشطة") },
                            enabled = router != null && !isRunningCmd,
                            colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("فحص جلسات v7", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenCardDesigner,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مصمم القوالب", fontSize = 11.sp, color = titleColor)
                        }
                        OutlinedButton(
                            onClick = onOpenSpecialTools,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الأدوات الشاملة", fontSize = 11.sp, color = titleColor)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenDeleteExpired,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SysCrimson.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = SysCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنظيف وحذف الكروت المنتهية من الراوتر", fontSize = 12.sp, color = SysCrimson, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (isRunningCmd) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accentBlue)
                }
            }
        }

        commandOutput?.let { out ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(out, fontSize = 11.sp, color = titleColor, modifier = Modifier.padding(14.dp))
                }
            }
        }
    }
}

@Composable
fun UmBackupDialog(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var backupName by remember { mutableStateOf("ABOTALAL_UM_${System.currentTimeMillis() / 1000}") }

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
                    viewModel.snackbarMessage.value = "تم تصدير النسخة الاحتياطية المشفرة بنجاح ✓"
                    onDismiss()
                } catch (_: Exception) {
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
                    onDismiss()
                }
            } catch (_: Exception) {
                viewModel.snackbarMessage.value = "تعذر قراءة ملف النسخة الاحتياطية"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("النسخ الاحتياطية واليوزرمانجر", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                OutlinedTextField(
                    value = backupName,
                    onValueChange = { backupName = it },
                    label = { Text("اسم النسخة على الراوتر (.backup)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (router != null && backupName.isNotBlank()) {
                            viewModel.backupRouter(router, backupName.trim())
                            onDismiss()
                        }
                    },
                    enabled = router != null && backupName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إنشاء نسخة احتياطية على الراوتر", fontWeight = FontWeight.Bold, color = Color.White)
                }

                HorizontalDivider(color = cardBorder)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("ABOTALAL_CARDS_Backup.abk") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("تصدير ملف مشفر", fontSize = 11.sp, color = titleColor, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("استيراد نسخة", fontSize = 11.sp, color = SysBrightBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun UrgentUmCardsDialog(
    router: RouterEntity?,
    profiles: List<UserManagerProfileEntity>,
    lastGeneratedBatch: List<GeneratedCardPrintItem>,
    cardTemplates: List<CardTemplateEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onGenerateUrgent: (prefix: String, count: Int, profile: String, length: Int, price: String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var selectedProfile by remember(profiles) { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var count by remember { mutableStateOf(3) }
    var length by remember { mutableStateOf(9) }
    var prefix by remember { mutableStateOf("7") }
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
                            Text("⚡ كروت مستعجلة (يوزرمانجر) ⚡", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                            Text("توليد فوري ونسخ أو طباعة PDF", fontSize = 10.sp, color = subtitleColor)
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
                                    text = { Text("${p.name} (${p.price})") },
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
                        onValueChange = { length = it.toIntOrNull()?.coerceIn(4, 14) ?: 9 },
                        label = { Text("طول الرقم", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        if (router != null) {
                            triggered = true
                            val profPrice = profiles.firstOrNull { it.name == selectedProfile }?.price ?: "500"
                            onGenerateUrgent(prefix, count, selectedProfile, length, profPrice)
                        }
                    },
                    enabled = router != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SysAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("um_urgent_generate_btn")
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
