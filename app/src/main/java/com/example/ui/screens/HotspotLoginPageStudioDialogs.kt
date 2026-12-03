package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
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
import com.example.ui.components.SysDeepBlue
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HotspotWebViewPreviewDialog(
    bundle: HotspotPageBundleInfo,
    initialFileName: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val borderClr = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleClr = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    val htmlFiles = remember(bundle.dir) {
        HotspotLoginPageManager.listBundleFiles(bundle.dir)
            .filter { it.extension.lowercase() in listOf("html", "htm") }
            .map { it.relativeTo(bundle.dir).path.replace('\\', '/') }
    }
    var activeFile by remember(initialFileName, htmlFiles) {
        mutableStateOf(
            htmlFiles.firstOrNull { it.equals(initialFileName, true) }
                ?: htmlFiles.firstOrNull { it.equals("login.html", true) }
                ?: htmlFiles.firstOrNull()
                ?: "login.html"
        )
    }
    var mobileViewport by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val previewHtml = remember(bundle.dir, activeFile, reloadNonce) {
        HotspotLoginPageManager.buildWebViewPreviewHtml(bundle.dir, activeFile)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderClr)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("معاينة حية: ${bundle.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleClr)
                        Text("بيانات تجريبية لمحاكاة متغيرات المايكروتيك", fontSize = 11.sp, color = accentBlue)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { mobileViewport = !mobileViewport },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (mobileViewport) Icons.Default.PhoneAndroid else Icons.Default.DesktopWindows,
                                contentDescription = "تبديل حجم الشاشة",
                                tint = accentBlue
                            )
                        }
                        IconButton(
                            onClick = { reloadNonce++ },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "إعادة تحميل المعاينة", tint = accentBlue)
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hs_login_preview_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق المعاينة", tint = titleClr)
                        }
                    }
                }

                if (htmlFiles.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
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

                HorizontalDivider(color = borderClr)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val widthModifier = if (mobileViewport) {
                        Modifier.widthIn(max = 430.dp).fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }
                    AndroidView(
                        modifier = widthModifier,
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewClient = WebViewClient()
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = true
                                settings.allowContentAccess = false
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                            }
                        },
                        update = { webView ->
                            val baseUrl = "file://${bundle.dir.absolutePath}/"
                            webView.loadDataWithBaseURL(baseUrl, previewHtml, "text/html", "UTF-8", null)
                        }
                    )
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
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val titleClr = if (isDarkTheme) Color.White else Color(0xFF071E66)
    var name by remember { mutableStateOf("custom.html") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = { Text("إنشاء ملف جديد", fontWeight = FontWeight.Bold, color = titleClr) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم الملف (مثال: offers.html أو custom.css)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إنشاء", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("إلغاء", color = titleClr)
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
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val titleClr = if (isDarkTheme) Color.White else Color(0xFF071E66)
    var name by remember { mutableStateOf("$sourceName - نسخة") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = { Text("إنشاء نسخة مخصصة", fontWeight = FontWeight.Bold, color = titleClr) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم الصفحة الجديدة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("نسخ وإنشاء", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("إلغاء", color = titleClr)
            }
        }
    )
}
