package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PortalStudioPalette(
    val isDark: Boolean,
    val cardBg: Color,
    val cardBorder: Color,
    val innerBg: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val accentBlue: Color
) {
    companion object {
        fun from(isDarkTheme: Boolean): PortalStudioPalette = PortalStudioPalette(
            isDark = isDarkTheme,
            cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White,
            cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0),
            innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF),
            titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66),
            subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
            accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue
        )
    }
}

@Composable
fun PortalSectionCard(
    palette: PortalStudioPalette,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        border = BorderStroke(1.dp, palette.cardBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!title.isNullOrBlank()) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.titleColor)
            }
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 11.sp, color = palette.subtitleColor)
            }
            content()
        }
    }
}

@Composable
fun PortalToggleRow(
    label: String,
    checked: Boolean,
    palette: PortalStudioPalette,
    subtitle: String? = null,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 10.sp, color = palette.subtitleColor)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
fun TargetPagesRow(
    label: String,
    selectedPages: List<String>,
    palette: PortalStudioPalette,
    onUpdatePages: (List<String>) -> Unit
) {
    var openPicker by remember { mutableStateOf(false) }
    val summary = if (selectedPages.isEmpty() || selectedPages.size >= HotspotPortalDefaults.ALL_PORTAL_PAGES.size) {
        "جميع الصفحات"
    } else {
        selectedPages.joinToString("، ") { it.removeSuffix(".html") }
    }
    OutlinedButton(
        onClick = { openPicker = true },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Icon(Icons.Default.Web, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("$label: $summary", color = palette.titleColor, fontSize = 11.sp, maxLines = 1)
    }
    if (openPicker) {
        TargetPagesSelectorDialog(
            title = label,
            selected = selectedPages,
            palette = palette,
            onDismiss = { openPicker = false },
            onSave = {
                onUpdatePages(it)
                openPicker = false
            }
        )
    }
}

@Composable
fun TargetPagesSelectorDialog(
    title: String,
    selected: List<String>,
    palette: PortalStudioPalette,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var picked by remember(selected) { mutableStateOf(selected.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text(title, fontWeight = FontWeight.Bold, color = palette.titleColor, fontSize = 15.sp) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { picked = HotspotPortalDefaults.ALL_PORTAL_PAGES.toSet() }) {
                        Text("تحديد الكل", fontSize = 12.sp)
                    }
                    TextButton(onClick = { picked = setOf("login.html") }) {
                        Text("الدخول فقط", fontSize = 12.sp)
                    }
                }
                HotspotPortalDefaults.ALL_PORTAL_PAGES.forEach { page ->
                    val checked = picked.contains(page)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isOn ->
                                picked = if (isOn) picked + page else picked - page
                            }
                        )
                        Text(page, color = palette.titleColor, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(picked.toList().ifEmpty { listOf("login.html") }) },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("اعتماد الصفحات", color = Color.White, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("إلغاء", color = palette.titleColor)
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HotspotWebViewPreviewDialog(
    bundle: HotspotPageBundleInfo,
    initialFileName: String,
    initialSimulatedError: String = "",
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val palette = PortalStudioPalette.from(isDarkTheme)
    val htmlFiles by produceState<List<String>>(initialValue = emptyList(), key1 = bundle.dir) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                HotspotLoginPageManager.listBundleFiles(bundle.dir)
                    .filter { it.extension.lowercase() in listOf("html", "htm") }
                    .map { it.relativeTo(bundle.dir).path.replace('\\', '/') }
            }.getOrDefault(emptyList())
        }
    }

    var activeFile by remember(initialFileName, htmlFiles) {
        mutableStateOf(
            htmlFiles.firstOrNull { it.equals(initialFileName, true) }
                ?: htmlFiles.firstOrNull { it.equals("login.html", true) }
                ?: htmlFiles.firstOrNull()
                ?: initialFileName.ifBlank { "login.html" }
        )
    }
    var simulatedError by remember(initialSimulatedError) { mutableStateOf(initialSimulatedError) }
    var mobileViewport by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var webViewInitError by remember { mutableStateOf<String?>(null) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val previewHtml by produceState<String?>(
        initialValue = null,
        bundle.dir,
        activeFile,
        simulatedError,
        reloadNonce
    ) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching {
                HotspotLoginPageManager.buildWebViewPreviewHtml(bundle.dir, activeFile, simulatedError)
            }.getOrElse {
                "<html><body dir='rtl'><h3>تعذر تحميل المعاينة</h3></body></html>"
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewInstance?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    removeAllViews()
                    destroy()
                }
            }
            webViewInstance = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.fillMaxSize().widthIn(max = 900.dp),
                shape = RoundedCornerShape(20.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("معاينة حية: ${bundle.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.titleColor)
                            Text("محاكاة كاملة لمتغيرات المايكروتيك والصفحات", fontSize = 11.sp, color = palette.accentBlue)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { mobileViewport = !mobileViewport }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    if (mobileViewport) Icons.Default.PhoneAndroid else Icons.Default.DesktopWindows,
                                    contentDescription = "تبديل حجم الشاشة",
                                    tint = palette.accentBlue
                                )
                            }
                            IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "إعادة تحميل المعاينة", tint = palette.accentBlue)
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("hs_login_preview_close_btn")) {
                                Icon(Icons.Default.Close, contentDescription = "إغلاق المعاينة", tint = palette.titleColor)
                            }
                        }
                    }

                    if (htmlFiles.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            htmlFiles.forEach { fileName ->
                                FilterChip(
                                    selected = activeFile == fileName,
                                    onClick = { activeFile = fileName },
                                    label = { Text(fileName, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("محاكاة خطأ:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.subtitleColor)
                        listOf(
                            "بدون خطأ" to "",
                            "مستخدم في جهاز آخر" to "user already logged in - simultaneous session limit reached",
                            "كرت منتهي الصلاحية" to "card expired / out of validity",
                            "نفاد الرصيد" to "traffic limit reached / no quota left",
                            "غير موجود" to "invalid username or password"
                        ).forEach { (label, errStr) ->
                            FilterChip(
                                selected = simulatedError == errStr && (errStr.isNotEmpty() || simulatedError.isEmpty()),
                                onClick = { simulatedError = errStr; reloadNonce++ },
                                label = { Text(label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (errStr.isEmpty()) SysEmerald else SysCrimson,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = palette.cardBorder)

                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when {
                            webViewInitError != null -> {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.WebAssetOff, contentDescription = null, tint = SysCrimson, modifier = Modifier.size(40.dp))
                                    Text(
                                        "تعذر فتح محرك المعاينة (Android System WebView) على هذا الجهاز مؤقتاً.",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor
                                    )
                                    Text(webViewInitError ?: "", fontSize = 11.sp, color = palette.subtitleColor)
                                }
                            }
                            previewHtml == null -> {
                                CircularProgressIndicator(color = palette.accentBlue)
                            }
                            else -> {
                                val htmlBody = previewHtml ?: ""
                                val widthMod = if (mobileViewport) Modifier.widthIn(max = 430.dp).fillMaxHeight() else Modifier.fillMaxSize()
                                AndroidView(
                                    modifier = widthMod,
                                    factory = { ctx ->
                                        val created = runCatching {
                                            WebView(ctx).apply {
                                                webViewClient = object : WebViewClient() {
                                                    override fun shouldOverrideUrlLoading(
                                                        view: WebView?,
                                                        request: WebResourceRequest?
                                                    ): Boolean {
                                                        val targetUri = request?.url ?: return false
                                                        val scheme = targetUri.scheme?.lowercase().orEmpty()
                                                        if (scheme == "file" || scheme == "about" || scheme == "data" || scheme == "blob") {
                                                            return false
                                                        }
                                                        if (scheme == "http" || scheme == "https" || scheme == "tel" || scheme == "mailto" || scheme == "sms" || scheme == "whatsapp") {
                                                            runCatching {
                                                                ctx.startActivity(Intent(Intent.ACTION_VIEW, targetUri).apply {
                                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                })
                                                            }
                                                            return true
                                                        }
                                                        if (scheme == "intent") {
                                                            runCatching {
                                                                val intent = Intent.parseUri(targetUri.toString(), Intent.URI_INTENT_SCHEME)
                                                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                ctx.startActivity(intent)
                                                            }
                                                            return true
                                                        }
                                                        return true
                                                    }
                                                }
                                                settings.javaScriptEnabled = true
                                                settings.domStorageEnabled = true
                                                settings.allowFileAccess = true
                                                settings.allowContentAccess = false
                                                settings.useWideViewPort = true
                                                settings.loadWithOverviewMode = true
                                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                            }
                                        }.getOrElse { err ->
                                            webViewInitError = err.localizedMessage ?: "WebView unavailable"
                                            null
                                        }
                                        webViewInstance = created
                                        created ?: android.widget.FrameLayout(ctx)
                                    },
                                    update = { view ->
                                        val wv = view as? WebView ?: return@AndroidView
                                        val prevKey = wv.tag as? Int
                                        val nextKey = (activeFile + "|" + simulatedError + "|" + reloadNonce + "|" + htmlBody.hashCode()).hashCode()
                                        if (prevKey != nextKey) {
                                            wv.tag = nextKey
                                            val baseUrl = Uri.fromFile(bundle.dir).toString().trimEnd('/') + "/"
                                            wv.loadDataWithBaseURL(baseUrl, htmlBody, "text/html", "UTF-8", null)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HotspotNewFileDialog(
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val palette = PortalStudioPalette.from(isDarkTheme)
    var name by remember { mutableStateOf("custom.html") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("إنشاء ملف جديد", fontWeight = FontWeight.Bold, color = palette.titleColor) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الملف (مثال: offers.html)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("إنشاء", color = Color.White, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("إلغاء", color = palette.titleColor)
            }
        }
    )
}

@Composable
fun HotspotDuplicateBundleDialog(
    sourceName: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = PortalStudioPalette.from(isDarkTheme)
    var name by remember { mutableStateOf("$sourceName - نسخة") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("إنشاء نسخة مخصصة", fontWeight = FontWeight.Bold, color = palette.titleColor) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الصفحة الجديدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("نسخ وإنشاء", color = Color.White, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("إلغاء", color = palette.titleColor)
            }
        }
    )
}

