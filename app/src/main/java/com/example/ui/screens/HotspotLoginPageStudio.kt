package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.HotspotFtpUploadProgress
import com.example.data.mikrotik.HotspotRouterEnvSnapshot
import com.example.data.model.HotspotProfileEntity
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import java.io.File

private enum class LoginStudioTab(val label: String, val icon: ImageVector) {
    TEMPLATES("القوالب والاستيراد", Icons.Default.FolderZip),
    CUSTOMIZE("التخصيص والميزات", Icons.Default.Tune),
    CODE("محرر الأكواد", Icons.Default.Code),
    DEPLOY("الرفع والاعتماد", Icons.Default.CloudUpload)
}

@Composable
fun HotspotLoginPageStudio(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var studioTab by remember { mutableStateOf(LoginStudioTab.TEMPLATES) }
    var bundles by remember { mutableStateOf(HotspotLoginPageManager.listBundles(context)) }
    var selectedBundleId by remember { mutableStateOf(bundles.firstOrNull()?.id ?: "abotalal_royal_pro") }
    val selectedBundle = remember(bundles, selectedBundleId) {
        bundles.firstOrNull { it.id == selectedBundleId } ?: bundles.first()
    }

    var config by remember(selectedBundle.id) { mutableStateOf(HotspotLoginPageManager.loadConfig(selectedBundle.dir)) }
    var bundleFiles by remember(selectedBundle.id) { mutableStateOf(HotspotLoginPageManager.listBundleFiles(selectedBundle.dir)) }
    var selectedFile by remember(selectedBundle.id) {
        mutableStateOf(bundleFiles.firstOrNull { it.name.equals("login.html", true) } ?: bundleFiles.firstOrNull())
    }
    var editorText by remember(selectedFile?.absolutePath) {
        mutableStateOf(
            selectedFile?.takeIf { isEditableTextFile(it) }?.readText(Charsets.UTF_8) ?: ""
        )
    }

    var showPreviewDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }

    var remoteDir by remember { mutableStateOf("flash/hotspot") }
    var ftpPortText by remember { mutableStateOf("21") }
    var activateAfterUpload by remember { mutableStateOf(true) }
    var routerEnv by remember { mutableStateOf<HotspotRouterEnvSnapshot?>(null) }
    var isLoadingEnv by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf<HotspotFtpUploadProgress?>(null) }

    fun reloadBundles(targetId: String? = null) {
        val fresh = HotspotLoginPageManager.listBundles(context)
        bundles = fresh
        val target = fresh.firstOrNull { it.id == (targetId ?: selectedBundleId) } ?: fresh.first()
        selectedBundleId = target.id
        config = HotspotLoginPageManager.loadConfig(target.dir)
        val fList = HotspotLoginPageManager.listBundleFiles(target.dir)
        bundleFiles = fList
        val nextFile = fList.firstOrNull { it.name.equals(selectedFile?.name, true) }
            ?: fList.firstOrNull { it.name.equals("login.html", true) }
            ?: fList.firstOrNull()
        selectedFile = nextFile
        editorText = nextFile?.takeIf { isEditableTextFile(it) }?.readText(Charsets.UTF_8) ?: ""
    }

    fun refreshRouterEnv() {
        if (router == null) return
        isLoadingEnv = true
        viewModel.inspectHotspotLoginPageEnv(router, remoteDir) { snap ->
            routerEnv = snap
            if (snap.isSuccess) {
                if (snap.ftpPort in 1..65535) ftpPortText = snap.ftpPort.toString()
                snap.profiles.firstOrNull()?.get("html-directory")?.takeIf { it.isNotBlank() }?.let {
                    remoteDir = it
                }
            }
            isLoadingEnv = false
        }
    }

    LaunchedEffect(router?.id) { refreshRouterEnv() }

    val zipImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            HotspotLoginPageManager.importZipToHotspotBundle(context, uri)
                .onSuccess { imported ->
                    reloadBundles(imported.id)
                    viewModel.showMessage("تم استيراد مجلد [${imported.name}] (${imported.fileCount} ملف) بنجاح ✓")
                }
                .onFailure { err ->
                    viewModel.showMessage("⚠️ تعذر استيراد ZIP: ${err.localizedMessage}")
                }
        }
    }

    val multiFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            HotspotLoginPageManager.importFilesIntoBundle(context, uris, selectedBundle.dir)
                .onSuccess { count ->
                    reloadBundles(selectedBundle.id)
                    viewModel.showMessage("تمت إضافة $count ملف إلى [${selectedBundle.name}] ✓")
                }
                .onFailure { err ->
                    viewModel.showMessage("⚠️ تعذر استيراد الملفات: ${err.localizedMessage}")
                }
        }
    }

    val zipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            HotspotLoginPageManager.exportBundleToZip(context, selectedBundle.dir, uri)
                .onSuccess { count -> viewModel.showMessage("تم تصدير $count ملف إلى أرشيف ZIP بنجاح ✓") }
                .onFailure { err -> viewModel.showMessage("⚠️ فشل التصدير: ${err.localizedMessage}") }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Active Bundle Header Bar
        Surface(
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = accentBlue.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Web, contentDescription = null, tint = accentBlue)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedBundle.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${bundleFiles.size} ملف • المسار: $remoteDir", fontSize = 11.sp, color = subtitleColor)
                }
                FilledTonalButton(
                    onClick = { showPreviewDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("hs_login_preview_btn")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("معاينة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Studio Sub-Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LoginStudioTab.entries.forEach { tab ->
                val selected = studioTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { studioTab = tab },
                    leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(tab.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SysDeepBlue,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 42.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (studioTab) {
                LoginStudioTab.TEMPLATES -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("استيراد أو تصدير مجلد صفحة الدخول (ZIP)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                Text(
                                    "يمكنك استيراد مجلد صفحات الدخول المضغوط (.zip) مباشرة من جهازك للتعديل والمعاينة والرفع إلى المايكروتيك، أو استخدام أحد القوالب الجاهزة.",
                                    fontSize = 11.sp,
                                    color = subtitleColor
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { zipImportLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("hs_login_import_zip_btn")
                                    ) {
                                        Icon(Icons.Default.FolderZip, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("استيراد ZIP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { multiFileLauncher.launch(arrayOf("*/*")) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.NoteAdd, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("إضافة ملفات", color = titleColor, fontSize = 12.sp)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { zipExportLauncher.launch("${selectedBundle.name}.zip") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = SysEmerald, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تصدير ZIP", color = titleColor, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { showDuplicateDialog = true },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("نسخ القالب", color = titleColor, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    items(bundles, key = { it.id }) { item ->
                        val isActive = item.id == selectedBundle.id
                        Card(
                            onClick = { reloadBundles(item.id) },
                            colors = CardDefaults.cardColors(containerColor = if (isActive) accentBlue.copy(alpha = 0.08f) else cardBg),
                            border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) accentBlue else cardBorder),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Default.CheckCircle else Icons.Default.WebAsset,
                                    contentDescription = null,
                                    tint = if (isActive) accentBlue else subtitleColor
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                    Text("${item.description} • ${item.fileCount} ملف", fontSize = 11.sp, color = subtitleColor)
                                }
                                if (item.isBuiltIn) {
                                    IconButton(
                                        onClick = {
                                            HotspotLoginPageManager.resetBuiltInTemplate(context, item.dir, profiles)
                                            reloadBundles(item.id)
                                            viewModel.showMessage("تمت استعادة القالب الافتراضي ✓")
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.RestartAlt, contentDescription = "إعادة ضبط القالب", tint = subtitleColor)
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            HotspotLoginPageManager.deleteBundle(item.dir)
                                            reloadBundles()
                                            viewModel.showMessage("تم حذف المجلد المخصص")
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الصفحة", tint = SysCrimson)
                                    }
                                }
                            }
                        }
                    }
                }

                LoginStudioTab.CUSTOMIZE -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("تخصيص الهوية والميزات", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                OutlinedTextField(
                                    value = config.networkTitle,
                                    onValueChange = { config = config.copy(networkTitle = it) },
                                    label = { Text("اسم الشبكة في صفحة الدخول") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = config.welcomeSubtitle,
                                    onValueChange = { config = config.copy(welcomeSubtitle = it) },
                                    label = { Text("رسالة الترحيب") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = config.announcementText,
                                    onValueChange = { config = config.copy(announcementText = it) },
                                    label = { Text("شريط الإعلانات / الأخبار") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = config.supportPhone,
                                        onValueChange = { config = config.copy(supportPhone = it) },
                                        label = { Text("هاتف الدعم") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = config.whatsappNumber,
                                        onValueChange = { config = config.copy(whatsappNumber = it) },
                                        label = { Text("رقم واتساب (مع المفتاح)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text("ثيم الألوان:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = titleColor)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    listOf(
                                        Triple("أزرق ملكي", "#0A2E8A", "#D90429"),
                                        Triple("أخضر زمردي", "#047857", "#0EA5E9"),
                                        Triple("كحلي ليلي", "#0F172A", "#3B82F6"),
                                        Triple("ذهبي فاخر", "#1E293B", "#D97706")
                                    ).forEach { (label, pri, acc) ->
                                        SuggestionChip(
                                            onClick = {
                                                config = config.copy(
                                                    primaryHex = pri,
                                                    accentHex = acc,
                                                    isDarkTemplate = label.contains("ليلي")
                                                )
                                            },
                                            label = { Text(label, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                HorizontalDivider(color = cardBorder)
                                FeatureToggleRow("تضمين شعار التطبيق الرسمي (logo.png)", config.includeAppLogo, titleColor) { config = config.copy(includeAppLogo = it) }
                                FeatureToggleRow("إظهار شريط الإعلانات", config.showAnnouncementBar, titleColor) { config = config.copy(showAnnouncementBar = it) }
                                FeatureToggleRow("جدول الباقات والسرعات التلقائي", config.showPackagesTable, titleColor) { config = config.copy(showPackagesTable = it) }
                                FeatureToggleRow("زر التواصل عبر واتساب", config.showWhatsappBtn, titleColor) { config = config.copy(showWhatsappBtn = it) }
                                FeatureToggleRow("زر التجربة المجانية (Trial)", config.showTrialBtn, titleColor) { config = config.copy(showTrialBtn = it) }
                                FeatureToggleRow("حفظ آخر رقم كرت تلقائياً", config.showRememberCard, titleColor) { config = config.copy(showRememberCard = it) }
                                FeatureToggleRow("إظهار رقم خدمة العملاء", config.showSupportPhone, titleColor) { config = config.copy(showSupportPhone = it) }

                                Button(
                                    onClick = {
                                        HotspotLoginPageManager.applyCustomizationToBundle(context, selectedBundle.dir, config, profiles)
                                        reloadBundles(selectedBundle.id)
                                        viewModel.showMessage("تم حفظ وتطبيق التعديلات والميزات على الصفحة ✓")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hs_login_apply_features_btn")
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تطبيق الميزات وحفظ الصفحة", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                LoginStudioTab.CODE -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("ملفات المجلد (${bundleFiles.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                    TextButton(onClick = { showNewFileDialog = true }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("ملف جديد", fontSize = 12.sp)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    bundleFiles.forEach { file ->
                                        val rel = file.relativeTo(selectedBundle.dir).path.replace('\\', '/')
                                        FilterChip(
                                            selected = selectedFile?.absolutePath == file.absolutePath,
                                            onClick = {
                                                selectedFile = file
                                                editorText = if (isEditableTextFile(file)) file.readText(Charsets.UTF_8) else ""
                                            },
                                            label = { Text(rel, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                val activeFile = selectedFile
                                if (activeFile != null && isEditableTextFile(activeFile)) {
                                    OutlinedTextField(
                                        value = editorText,
                                        onValueChange = { editorText = it },
                                        label = { Text("محتوى ${activeFile.name}") },
                                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = titleColor),
                                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = innerBg, unfocusedContainerColor = innerBg),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 380.dp)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                activeFile.writeText(editorText, Charsets.UTF_8)
                                                viewModel.showMessage("تم حفظ الملف [${activeFile.name}] ✓")
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("حفظ التعديل", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                        if (activeFile.extension.lowercase() in listOf("html", "htm")) {
                                            OutlinedButton(
                                                onClick = {
                                                    activeFile.writeText(editorText, Charsets.UTF_8)
                                                    showPreviewDialog = true
                                                },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Text("حفظ ومعاينة", color = accentBlue, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                } else if (activeFile != null) {
                                    Text(
                                        "ملف وسائط/ثنائي: ${activeFile.name} (${activeFile.length() / 1024} KB)",
                                        color = subtitleColor,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                LoginStudioTab.DEPLOY -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("الرفع والاعتماد في راوتر المايكروتيك", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                OutlinedTextField(
                                    value = remoteDir,
                                    onValueChange = { remoteDir = it },
                                    label = { Text("مسار صفحة الهوتسبوت في الراوتر") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("flash/hotspot", "hotspot", "flash/abotalal").forEach { preset ->
                                        SuggestionChip(onClick = { remoteDir = preset }, label = { Text(preset, fontSize = 10.sp) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = ftpPortText,
                                        onValueChange = { ftpPortText = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("منفذ FTP") },
                                        singleLine = true,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (routerEnv?.ftpEnabled == true) SysEmerald.copy(alpha = 0.14f) else SysAmber.copy(alpha = 0.14f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = when {
                                                routerEnv == null -> "اضغط فحص لقراءة حالة FTP"
                                                routerEnv?.ftpEnabled == true -> "FTP مفعل على المنفذ ${routerEnv?.ftpPort}"
                                                else -> "FTP معطل حالياً (سيتم تفعيله)"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (routerEnv?.ftpEnabled == true) SysEmerald else SysAmber,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                FeatureToggleRow("اعتماد المجلد في سيرفر الهوتسبوت تلقائياً", activateAfterUpload, titleColor) {
                                    activateAfterUpload = it
                                }

                                if (isUploading && uploadProgress != null) {
                                    val p = uploadProgress!!
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LinearProgressIndicator(
                                            progress = { (p.currentIndex.toFloat() / p.totalFiles.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text("جاري رفع ${p.currentIndex}/${p.totalFiles}: ${p.currentFileName}", fontSize = 11.sp, color = accentBlue)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { refreshRouterEnv() },
                                        enabled = !isLoadingEnv && !isUploading && router != null,
                                        modifier = Modifier.weight(0.8f).heightIn(min = 48.dp)
                                    ) {
                                        Text("فحص", color = titleColor)
                                    }
                                    Button(
                                        onClick = {
                                            isUploading = true
                                            uploadProgress = null
                                            viewModel.uploadAndActivateHotspotLoginPage(
                                                router = router,
                                                localDir = selectedBundle.dir,
                                                remoteHtmlDir = remoteDir.trim().ifBlank { "flash/hotspot" },
                                                customFtpPort = ftpPortText.toIntOrNull(),
                                                activateAfterUpload = activateAfterUpload,
                                                onProgress = { uploadProgress = it },
                                                onComplete = {
                                                    isUploading = false
                                                    refreshRouterEnv()
                                                }
                                            )
                                        },
                                        enabled = !isUploading && router != null && remoteDir.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("hs_login_upload_btn")
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("رفع واعتماد في المايكروتيك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }

                                if (routerEnv?.ftpEnabled == false) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.enableRouterFtpService(router, ftpPortText.toIntOrNull()) {
                                                refreshRouterEnv()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text("تفعيل خدمة FTP في الراوتر الآن", color = accentBlue, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    val profilesOnRouter = routerEnv?.profiles.orEmpty()
                    if (profilesOnRouter.isNotEmpty()) {
                        item {
                            Text("بروفايلات الهوتسبوت الحالية (${profilesOnRouter.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                        }
                        items(profilesOnRouter) { row ->
                            Card(colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, cardBorder), shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(row["name"] ?: "hsprof", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                    Text("مجلد الصفحة: ${row["html-directory"] ?: "غير محدد"}", fontSize = 11.sp, color = accentBlue)
                                    Text("DNS: ${row["dns-name"] ?: "-"} • IP: ${row["hotspot-address"] ?: "-"}", fontSize = 11.sp, color = subtitleColor)
                                }
                            }
                        }
                    }

                    val remoteFiles = routerEnv?.filesInRouter.orEmpty()
                    if (remoteFiles.isNotEmpty()) {
                        item {
                            Text("الملفات المرفوعة داخل [$remoteDir] (${remoteFiles.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                        }
                        items(remoteFiles) { fRow ->
                            val fName = fRow["name"] ?: ""
                            val fId = fRow[".id"] ?: fName
                            Card(colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, cardBorder), shape = RoundedCornerShape(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fName, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = titleColor)
                                        Text("${fRow["type"] ?: "file"} • ${fRow["size"] ?: "0"} B", fontSize = 10.sp, color = subtitleColor)
                                    }
                                    IconButton(
                                        onClick = { viewModel.removeRouterHotspotFile(router, fId) { refreshRouterEnv() } },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الملف من الراوتر", tint = SysCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPreviewDialog) {
        HotspotWebViewPreviewDialog(
            bundle = selectedBundle,
            initialFileName = selectedFile?.name ?: "login.html",
            isDarkTheme = isDarkTheme,
            onDismiss = { showPreviewDialog = false }
        )
    }

    if (showNewFileDialog) {
        HotspotNewFileDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { showNewFileDialog = false },
            onCreate = { fileName ->
                val clean = fileName.replace("..", "_").trim('/')
                val newFile = File(selectedBundle.dir, clean)
                newFile.parentFile?.mkdirs()
                if (!newFile.exists()) {
                    newFile.writeText("<!-- $clean -->\n", Charsets.UTF_8)
                }
                reloadBundles(selectedBundle.id)
                selectedFile = newFile
                editorText = newFile.readText(Charsets.UTF_8)
                showNewFileDialog = false
            }
        )
    }

    if (showDuplicateDialog) {
        HotspotDuplicateBundleDialog(
            sourceName = selectedBundle.name,
            isDarkTheme = isDarkTheme,
            onDismiss = { showDuplicateDialog = false },
            onConfirm = { newName ->
                val dup = HotspotLoginPageManager.duplicateBundle(context, selectedBundle.dir, newName)
                reloadBundles(dup.id)
                showDuplicateDialog = false
                viewModel.showMessage("تم إنشاء النسخة [${dup.name}] بنجاح ✓")
            }
        )
    }
}

@Composable
private fun FeatureToggleRow(
    label: String,
    checked: Boolean,
    titleColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = titleColor, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun isEditableTextFile(file: File): Boolean =
    file.extension.lowercase() in listOf("html", "htm", "css", "js", "txt", "json", "xml", "svg")
