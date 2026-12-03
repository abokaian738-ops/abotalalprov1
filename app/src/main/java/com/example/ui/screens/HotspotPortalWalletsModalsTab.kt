package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun HotspotPortalWalletsModalsTab(
    bundleDir: File,
    config: HotspotPortalConfig,
    palette: PortalStudioPalette,
    onConfigChange: (HotspotPortalConfig) -> Unit,
    onSaveAndApply: () -> Unit,
    onSyncLiveNow: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var pendingWalletIndex by remember { mutableStateOf<Int?>(null) }
    var editingWalletIdx by remember { mutableStateOf<Int?>(null) }
    var showAddModalDialog by remember { mutableStateOf(false) }

    val walletImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val idx = pendingWalletIndex
        pendingWalletIndex = null
        if (uri != null && idx != null && idx in config.wallets.indices) {
            val w = config.wallets[idx]
            val relPath = "images/wallets/${w.id.ifBlank { "w_$idx" }}_${System.currentTimeMillis() % 1000}.jpg"
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotPortalEngine.importPickedImageIntoBundle(context, uri, bundleDir, relPath)
                }
                res.onSuccess { savedRel ->
                    val next = config.wallets.toMutableList()
                    if (idx in next.indices) {
                        next[idx] = next[idx].copy(imageRelPath = savedRel)
                        onConfigChange(config.copy(wallets = next))
                        onShowMessage("تم تحديث صورة محفظة [${w.name}] ✓")
                    }
                }.onFailure {
                    onShowMessage("⚠️ تعذر تحميل الصورة: ${it.localizedMessage ?: "خطأ غير متوقع"}")
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Electronic Wallets Control
        PortalSectionCard(
            palette = palette,
            title = "قسم المحافظ الإلكترونية والدفع",
            subtitle = "التحكم الكامل بصور المحافظ، رقم التحويل، التعليمات، وإيقاف أو تشغيل أي محفظة"
        ) {
            PortalToggleRow("إظهار قسم المحافظ في صفحة الدخول", config.showWalletsCard, palette, testTag = "portal_wallets_toggle") {
                onConfigChange(config.copy(showWalletsCard = it))
            }
            PortalToggleRow("تفعيل نافذة تعليمات المحفظة عند الضغط", config.walletModalEnabled, palette) {
                onConfigChange(config.copy(walletModalEnabled = it))
            }
            OutlinedTextField(
                value = config.walletNumber,
                onValueChange = { onConfigChange(config.copy(walletNumber = it)) },
                label = { Text("رقم التحويل الموحد الظاهر للمشتركين") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.walletSectionTitle,
                onValueChange = { onConfigChange(config.copy(walletSectionTitle = it)) },
                label = { Text("عنوان بطاقة المحافظ") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.walletNoticeStrip,
                onValueChange = { onConfigChange(config.copy(walletNoticeStrip = it)) },
                label = { Text("شريط التنبيه أسفل العنوان") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.walletModalWarning,
                onValueChange = { onConfigChange(config.copy(walletModalWarning = it)) },
                label = { Text("تنبيه داخل نافذة التعليمات") },
                modifier = Modifier.fillMaxWidth()
            )

            config.wallets.forEachIndexed { idx, w ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.innerBg,
                    modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Switch(
                            checked = w.enabled,
                            onCheckedChange = { on ->
                                val next = config.wallets.toMutableList()
                                next[idx] = w.copy(enabled = on)
                                onConfigChange(config.copy(wallets = next))
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.titleColor)
                            Text(w.imageRelPath, fontSize = 10.sp, color = palette.subtitleColor)
                        }
                        IconButton(
                            onClick = {
                                pendingWalletIndex = idx
                                runCatching {
                                    walletImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }.onFailure {
                                    pendingWalletIndex = null
                                    onShowMessage("⚠️ تعذر فتح معرض الصور على هذا الجهاز")
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "تغيير صورة المحفظة", tint = palette.accentBlue)
                        }
                        IconButton(
                            onClick = { editingWalletIdx = idx },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل تعليمات المحفظة", tint = SysDeepBlue)
                        }
                    }
                }
            }
        }

        // 2. Welcome Notice Modal Control
        PortalSectionCard(
            palette = palette,
            title = "النافذة الترحيبية المنبثقة (Welcome Modal)",
            subtitle = "يمكنك إيقافها بالكامل أو تعديل نصوصها ومؤقت الإغلاق وتحديد الصفحات"
        ) {
            PortalToggleRow("تشغيل النافذة الترحيبية تلقائياً", config.welcomeModalEnabled, palette, testTag = "portal_welcome_toggle") {
                onConfigChange(config.copy(welcomeModalEnabled = it))
            }
            if (config.welcomeModalEnabled) {
                OutlinedTextField(
                    value = config.welcomeTitle,
                    onValueChange = { onConfigChange(config.copy(welcomeTitle = it)) },
                    label = { Text("العنوان الرئيسي") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = config.welcomeLiveText,
                        onValueChange = { onConfigChange(config.copy(welcomeLiveText = it)) },
                        label = { Text("شارة الترحيب العلوية") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = config.welcomeGreeting,
                        onValueChange = { onConfigChange(config.copy(welcomeGreeting = it)) },
                        label = { Text("عبارة الترحيب") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = config.welcomeNoteHeading,
                    onValueChange = { onConfigChange(config.copy(welcomeNoteHeading = it)) },
                    label = { Text("عنوان التنويه") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = config.welcomeNoteBody1,
                    onValueChange = { onConfigChange(config.copy(welcomeNoteBody1 = it)) },
                    label = { Text("نص التنويه (الفقرة 1)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = config.welcomeThanksText,
                    onValueChange = { onConfigChange(config.copy(welcomeThanksText = it)) },
                    label = { Text("رسالة الشكر الختامية") },
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("الإغلاق التلقائي: ${config.welcomeCountdownSeconds} ثانية", fontSize = 12.sp, color = palette.titleColor)
                    Slider(
                        value = config.welcomeCountdownSeconds.toFloat(),
                        onValueChange = { onConfigChange(config.copy(welcomeCountdownSeconds = it.toInt().coerceIn(3, 60))) },
                        valueRange = 3f..60f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                PortalToggleRow("إظهار التاريخ الميلادي والهجري والوقت", config.welcomeShowDateBoxes, palette) {
                    onConfigChange(config.copy(welcomeShowDateBoxes = it))
                }
                TargetPagesRow("صفحات عرض الترحيب", config.welcomeModalPages, palette) { pages ->
                    onConfigChange(config.copy(welcomeModalPages = pages))
                }
            }
        }

        // 3. Custom Luxury Modals
        PortalSectionCard(
            palette = palette,
            title = "نوافذ منبثقة مخصصة وفخمة (${config.customModals.size})",
            subtitle = "أضف نوافذ تنبيه أو عروض مخصصة تظهر في صفحات معينة وبتوقيت تختاره"
        ) {
            OutlinedButton(
                onClick = { showAddModalDialog = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("portal_add_custom_modal_btn")
            ) {
                Icon(Icons.Default.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إنشاء نافذة منبثقة جديدة", fontWeight = FontWeight.Bold)
            }

            config.customModals.forEachIndexed { idx, modal ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.innerBg,
                    modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = modal.enabled,
                            onCheckedChange = { on ->
                                val next = config.customModals.toMutableList()
                                next[idx] = modal.copy(enabled = on)
                                onConfigChange(config.copy(customModals = next))
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(modal.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.titleColor)
                            Text(
                                "${modal.badge} • ${modal.targetPages.size} صفحة",
                                fontSize = 10.sp,
                                color = palette.subtitleColor
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = config.customModals.toMutableList()
                                next.removeAt(idx)
                                onConfigChange(config.copy(customModals = next))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف النافذة", tint = SysCrimson)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveAndApply,
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("حفظ وتطبيق محلياً", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                Button(
                    onClick = onSyncLiveNow,
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("مزامنة فورية للراوتر", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }
    }

    editingWalletIdx?.let { idx ->
        if (idx in config.wallets.indices) {
            val w = config.wallets[idx]
            var wName by remember(w.id) { mutableStateOf(w.name) }
            var wBadge by remember(w.id) { mutableStateOf(w.badgeText) }
            var wInst by remember(w.id) { mutableStateOf(w.instructions) }
            AlertDialog(
                onDismissRequest = { editingWalletIdx = null },
                containerColor = palette.cardBg,
                title = { Text("تعديل محفظة ${w.name}", fontWeight = FontWeight.Bold, color = palette.titleColor) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = wName, onValueChange = { wName = it }, label = { Text("اسم المحفظة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = wBadge, onValueChange = { wBadge = it }, label = { Text("النص الفرعي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = wInst, onValueChange = { wInst = it }, label = { Text("تعليمات التحويل") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val next = config.wallets.toMutableList()
                            next[idx] = w.copy(name = wName, badgeText = wBadge, instructions = wInst)
                            onConfigChange(config.copy(wallets = next))
                            editingWalletIdx = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    OutlinedButton(onClick = { editingWalletIdx = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("إلغاء", color = palette.titleColor)
                    }
                }
            )
        }
    }

    if (showAddModalDialog) {
        var title by remember { mutableStateOf("عرض مميز من الشبكة") }
        var badge by remember { mutableStateOf("عرض حصري") }
        var body by remember { mutableStateOf("تمت إضافة رصيد وسرعات جديدة لجميع المشتركين.") }
        var ctaText by remember { mutableStateOf("استعراض الباقات") }
        var ctaUrl by remember { mutableStateOf("prices.html") }
        var pages by remember { mutableStateOf(listOf("login.html", "status.html")) }
        AlertDialog(
            onDismissRequest = { showAddModalDialog = false },
            containerColor = palette.cardBg,
            title = { Text("إضافة نافذة منبثقة", fontWeight = FontWeight.Bold, color = palette.titleColor) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("الشارة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("المحتوى") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ctaText, onValueChange = { ctaText = it }, label = { Text("نص الزر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ctaUrl, onValueChange = { ctaUrl = it }, label = { Text("الرابط عند الضغط (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TargetPagesRow("صفحات الظهور", pages, palette) { pages = it }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newModal = PortalCustomModal(
                            id = "cm_${System.currentTimeMillis()}",
                            enabled = true,
                            badge = badge,
                            title = title,
                            body = body,
                            ctaText = ctaText,
                            ctaUrl = ctaUrl,
                            targetPages = pages
                        )
                        onConfigChange(config.copy(customModals = config.customModals + newModal))
                        showAddModalDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إضافة", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddModalDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء", color = palette.titleColor)
                }
            }
        )
    }
}
