package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HotspotProfileEntity
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun HotspotPortalBrandTab(
    bundleDir: File,
    config: HotspotPortalConfig,
    routerProfiles: List<HotspotProfileEntity>,
    palette: PortalStudioPalette,
    onConfigChange: (HotspotPortalConfig) -> Unit,
    onSaveAndApply: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotPortalEngine.importPickedImageIntoBundle(context, uri, bundleDir, "images/logo.png")
                }
                res.onSuccess {
                    onConfigChange(config.copy(logoMode = "custom"))
                    onShowMessage("تم تحديث شعار البوابة من الاستوديو بنجاح ✓")
                }.onFailure {
                    onShowMessage("⚠️ تعذر تحميل الشعار: ${it.localizedMessage ?: "خطأ غير متوقع"}")
                }
            }
        }
    }

    var newPriceDialogOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Network Identity & Contacts
        PortalSectionCard(
            palette = palette,
            title = "هوية الشبكة وأرقام التواصل",
            subtitle = "تتحدث تلقائياً في صفحات الدخول والحالة والأسعار والخطأ والبث المباشر"
        ) {
            OutlinedTextField(
                value = config.networkName,
                onValueChange = { onConfigChange(config.copy(networkName = it)) },
                label = { Text("اسم الشبكة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("portal_network_name_input")
            )
            OutlinedTextField(
                value = config.loginTitle,
                onValueChange = { onConfigChange(config.copy(loginTitle = it)) },
                label = { Text("عنوان تبويب صفحة الدخول") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = config.phoneChip,
                    onValueChange = { onConfigChange(config.copy(phoneChip = it)) },
                    label = { Text("الهاتف الأساسي") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.secondaryPhone,
                    onValueChange = { onConfigChange(config.copy(secondaryPhone = it)) },
                    label = { Text("هاتف إضافي") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = config.whatsappNumber,
                    onValueChange = { onConfigChange(config.copy(whatsappNumber = it)) },
                    label = { Text("رقم واتساب (بالمفتاح)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.telegramUrl,
                    onValueChange = { onConfigChange(config.copy(telegramUrl = it)) },
                    label = { Text("رابط قناة تلغرام") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = config.appDownloadUrl,
                onValueChange = { onConfigChange(config.copy(appDownloadUrl = it)) },
                label = { Text("رابط تحميل تطبيق الشبكة (صفحة app.html)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Logo choice
            Text("شعار الشبكة في البوابة:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = palette.titleColor)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = config.logoMode == "bundle",
                    onClick = {
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                HotspotPortalEngine.syncLogoChoiceToBundle(context, bundleDir, "bundle")
                            }
                            onConfigChange(config.copy(logoMode = "bundle"))
                        }
                    },
                    label = { Text("شعار القالب", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = config.logoMode == "app_logo",
                    onClick = {
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                HotspotPortalEngine.syncLogoChoiceToBundle(context, bundleDir, "app_logo")
                            }
                            onConfigChange(config.copy(logoMode = "app_logo"))
                        }
                    },
                    label = { Text("شعار التطبيق", fontSize = 11.sp) }
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }.onFailure { onShowMessage("⚠️ تعذر فتح معرض الصور على هذا الجهاز") }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("portal_pick_logo_btn")
                ) {
                    Icon(Icons.Default.Image, contentDescription = "اختيار شعار من المعرض", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("رفع شعار", fontSize = 11.sp)
                }
            }
        }

        // 2. Ticker, Login Labels & Theme Colors
        PortalSectionCard(
            palette = palette,
            title = "الشريط المتحرك، الحقول، والألوان",
            subtitle = "تخصيص النصوص الرئيسية وثيم الألوان العام للبوابة"
        ) {
            PortalToggleRow("إظهار الشريط المتحرك (Ticker)", config.showTicker, palette) {
                onConfigChange(config.copy(showTicker = it))
            }
            if (config.showTicker) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = config.tickerBadgeText,
                        onValueChange = { onConfigChange(config.copy(tickerBadgeText = it)) },
                        label = { Text("شارة الشريط") },
                        singleLine = true,
                        modifier = Modifier.width(100.dp)
                    )
                    OutlinedTextField(
                        value = config.tickerText,
                        onValueChange = { onConfigChange(config.copy(tickerText = it)) },
                        label = { Text("نص الشريط المتحرك") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            PortalToggleRow("إظهار شارة (ترقبوا) العلوية", config.showUrgentBadge, palette) {
                onConfigChange(config.copy(showUrgentBadge = it))
            }
            if (config.showUrgentBadge) {
                OutlinedTextField(
                    value = config.urgentBadgeText,
                    onValueChange = { onConfigChange(config.copy(urgentBadgeText = it)) },
                    label = { Text("نص الشارة العلوية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.loginLabelText,
                    onValueChange = { onConfigChange(config.copy(loginLabelText = it)) },
                    label = { Text("عنوان حقل الكرت") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.loginButtonText,
                    onValueChange = { onConfigChange(config.copy(loginButtonText = it)) },
                    label = { Text("نص زر الدخول") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("ثيم الألوان:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = palette.titleColor)
            val presets = listOf(
                Triple("أزرق وأحمر (افتراضي)", "#174bb7", "#e21c2a"),
                Triple("أزرق أبو طلال الملكي", "#0A2E8A", "#D90429"),
                Triple("زمردي حديث", "#047857", "#0284c7"),
                Triple("داكن فاخر", "#0f172a", "#3b82f6"),
                Triple("ذهبي كلاسيكي", "#1e293b", "#d97706")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                presets.forEach { (name, pri, acc) ->
                    val swatchColor = runCatching { Color(android.graphics.Color.parseColor(pri)) }.getOrDefault(SysDeepBlue)
                    SuggestionChip(
                        onClick = {
                            onConfigChange(config.copy(primaryHex = pri, secondaryHex = pri, accentHex = acc))
                        },
                        icon = {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(swatchColor))
                        },
                        label = { Text(name, fontSize = 11.sp) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.primaryHex,
                    onValueChange = { onConfigChange(config.copy(primaryHex = it)) },
                    label = { Text("اللون الأساسي HEX") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.accentHex,
                    onValueChange = { onConfigChange(config.copy(accentHex = it)) },
                    label = { Text("لون التمييز HEX") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.footerDeveloper,
                    onValueChange = { onConfigChange(config.copy(footerDeveloper = it)) },
                    label = { Text("اسم المطور بالتذييل") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.footerPhone,
                    onValueChange = { onConfigChange(config.copy(footerPhone = it)) },
                    label = { Text("هاتف التذييل") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Quick Links toggles
        PortalSectionCard(palette = palette, title = "روابط البوابة السريعة (أسفل الصفحة)") {
            config.quickLinks.forEachIndexed { idx, link ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = link.enabled,
                        onCheckedChange = { checked ->
                            val updated = config.quickLinks.toMutableList()
                            updated[idx] = link.copy(enabled = checked)
                            onConfigChange(config.copy(quickLinks = updated))
                        }
                    )
                    OutlinedTextField(
                        value = link.label,
                        onValueChange = { lbl ->
                            val updated = config.quickLinks.toMutableList()
                            updated[idx] = link.copy(label = lbl)
                            onConfigChange(config.copy(quickLinks = updated))
                        },
                        label = { Text(link.href, fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Price Packages table
        PortalSectionCard(
            palette = palette,
            title = "جدول الباقات والأسعار (prices.html + error.html)",
            subtitle = "يمكنك استيراد الباقات مباشرة من المايكروتيك أو تعديلها وإضافة باقات جديدة"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { newPriceDialogOpen = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة باقة", fontSize = 12.sp)
                }
                if (routerProfiles.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val imported = routerProfiles.take(10).mapIndexed { i, p ->
                                PortalPriceItem(
                                    id = "rt_$i",
                                    validity = p.sessionTimeout.ifBlank { "مفتوح" },
                                    dataQuota = p.rateLimit.ifBlank { p.name },
                                    timeLimit = p.sharedUsers.takeIf { it > 0 }?.let { "$it مستخدم" } ?: "مفتوح",
                                    priceLabel = p.name
                                )
                            }
                            onConfigChange(config.copy(pricePackages = imported))
                            onShowMessage("تم استيراد ${imported.size} باقة من بروفايلات الراوتر ✓")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استيراد من الراوتر", fontSize = 11.sp)
                    }
                }
            }

            config.pricePackages.forEachIndexed { idx, pkg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.innerBg,
                    modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pkg.priceLabel} • ${pkg.dataQuota}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.titleColor)
                            Text("الصلاحية: ${pkg.validity} | الوقت: ${pkg.timeLimit}", fontSize = 11.sp, color = palette.subtitleColor)
                        }
                        IconButton(
                            onClick = {
                                val next = config.pricePackages.toMutableList()
                                next.removeAt(idx)
                                onConfigChange(config.copy(pricePackages = next))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الباقة", tint = SysCrimson)
                        }
                    }
                }
            }

            Button(
                onClick = onSaveAndApply,
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("portal_brand_save_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("حفظ وتطبيق الهوية والأسعار على البوابة", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (newPriceDialogOpen) {
        var validity by remember { mutableStateOf("30 يوم") }
        var quota by remember { mutableStateOf("5 جيجا") }
        var timeLimit by remember { mutableStateOf("مفتوح") }
        var price by remember { mutableStateOf("1000 ريال") }
        AlertDialog(
            onDismissRequest = { newPriceDialogOpen = false },
            containerColor = palette.cardBg,
            title = { Text("إضافة باقة للجدول", fontWeight = FontWeight.Bold, color = palette.titleColor) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("السعر (مثال: 500 ريال)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = quota, onValueChange = { quota = it }, label = { Text("الرصيد (مثال: 2 جيجا)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = validity, onValueChange = { validity = it }, label = { Text("الصلاحية (مثال: 30 يوم)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timeLimit, onValueChange = { timeLimit = it }, label = { Text("الوقت (مثال: مفتوح)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = PortalPriceItem("p_${System.currentTimeMillis()}", validity, quota, timeLimit, price)
                        onConfigChange(config.copy(pricePackages = config.pricePackages + added))
                        newPriceDialogOpen = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إضافة", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(onClick = { newPriceDialogOpen = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء", color = palette.titleColor)
                }
            }
        )
    }
}
