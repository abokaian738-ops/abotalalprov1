package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import com.example.data.model.CardTemplateEntity
import com.example.data.model.GeneratedCardPrintItem
import com.example.data.model.RouterEntity
import com.example.data.model.UserManagerProfileEntity
import com.example.data.model.UserManagerUserEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.components.SysRoyalNavy
import com.example.ui.utils.CardPdfGenerator

@Composable
fun UmBatchProfileDialog(
    title: String,
    subtitle: String,
    selectedCount: Int,
    profiles: List<UserManagerProfileEntity>,
    isDarkTheme: Boolean,
    allowCreateNewProfile: Boolean,
    onDismiss: () -> Unit,
    onApplyProfile: (profileName: String) -> Unit,
    onCreateProfileAndApply: ((name: String, validity: String, price: String, rateRx: String, rateTx: String) -> Unit)? = null
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var createMode by remember { mutableStateOf(false) }
    var selectedProfile by remember(profiles) { mutableStateOf(profiles.firstOrNull()?.name ?: "") }
    var manualProfile by remember { mutableStateOf("") }

    var newName by remember { mutableStateOf("") }
    var newValidity by remember { mutableStateOf("30d") }
    var newPrice by remember { mutableStateOf("500") }
    var newRate by remember { mutableStateOf("2M/4M") }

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("$subtitle • المحدد: $selectedCount كرت", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                if (allowCreateNewProfile && onCreateProfileAndApply != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = !createMode,
                            onClick = { createMode = false },
                            label = { Text("اختيار بروفايل موجود", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = createMode,
                            onClick = { createMode = true },
                            label = { Text("إنشاء بروفايل جديد", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!createMode) {
                    if (profiles.isEmpty()) {
                        OutlinedTextField(
                            value = manualProfile,
                            onValueChange = { manualProfile = it },
                            label = { Text("اسم البروفايل / الفئة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                            items(profiles) { p ->
                                val isSel = selectedProfile == p.name
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) SysBrightBlue.copy(alpha = 0.14f) else innerBg,
                                    border = BorderStroke(1.dp, if (isSel) SysBrightBlue else cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable { selectedProfile = p.name }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(p.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                            Text("السعر: ${p.price} • الصلاحية: ${p.validity}", fontSize = 10.sp, color = subtitleColor)
                                        }
                                        if (isSel) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = accentBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("إلغاء", color = titleColor)
                        }
                        Button(
                            onClick = {
                                val chosen = if (profiles.isEmpty()) manualProfile.trim() else selectedProfile.trim()
                                if (chosen.isNotBlank()) onApplyProfile(chosen)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("تطبيق على المحدد", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("اسم البروفايل الجديد *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newValidity,
                            onValueChange = { newValidity = it },
                            label = { Text("الصلاحية (مثل 30d)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newPrice,
                            onValueChange = { newPrice = it },
                            label = { Text("السعر") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = newRate,
                        onValueChange = { newRate = it },
                        label = { Text("السرعة Rx/Tx (مثال: 2M/4M)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("إلغاء", color = titleColor)
                        }
                        Button(
                            onClick = {
                                val parts = newRate.split("/")
                                val rx = parts.getOrNull(0)?.trim()?.ifBlank { "2M" } ?: "2M"
                                val tx = parts.getOrNull(1)?.trim()?.ifBlank { "4M" } ?: rx
                                if (newName.isNotBlank()) {
                                    onCreateProfileAndApply?.invoke(newName.trim(), newValidity.trim(), newPrice.trim(), rx, tx)
                                }
                            },
                            enabled = newName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("إنشاء وتفعيل", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UmStartEndDialog(
    selectedCards: List<UserManagerUserEntity>,
    profiles: List<UserManagerProfileEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onApplyAffixes: (stripPrefix: String, addPrefix: String, stripSuffix: String, addSuffix: String, updatePasswordToo: Boolean) -> Unit,
    onApplyValidityWindow: (startDate: String, endDate: String, resetCounters: Boolean, activateProfile: String?) -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var mode by remember { mutableStateOf(0) } // 0 = Prefix/Suffix, 1 = Validity Dates & Activation
    var stripPrefix by remember { mutableStateOf("") }
    var addPrefix by remember { mutableStateOf("") }
    var stripSuffix by remember { mutableStateOf("") }
    var addSuffix by remember { mutableStateOf("") }
    var updatePasswordToo by remember { mutableStateOf(true) }

    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var resetCounters by remember { mutableStateOf(false) }
    var activateProfile by remember(profiles) { mutableStateOf(profiles.firstOrNull()?.name ?: "") }
    var alsoActivate by remember { mutableStateOf(false) }

    val sampleInput = selectedCards.firstOrNull()?.username ?: "1067067722"
    val previewBase = sampleInput
        .let { if (stripPrefix.isNotEmpty() && it.startsWith(stripPrefix)) it.removePrefix(stripPrefix) else it }
        .let { if (stripSuffix.isNotEmpty() && it.endsWith(stripSuffix)) it.removeSuffix(stripSuffix) else it }
    val previewResult = "$addPrefix$previewBase$addSuffix"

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تغيير البداية والنهاية للكرت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("تطبيق على ${selectedCards.size} كرت محدد", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        label = { Text("بداية ونهاية الرقم", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        label = { Text("تاريخ الصلاحية", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (mode == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = addPrefix,
                            onValueChange = { addPrefix = it },
                            label = { Text("إضافة بداية", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = addSuffix,
                            onValueChange = { addSuffix = it },
                            label = { Text("إضافة نهاية", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = stripPrefix,
                            onValueChange = { stripPrefix = it },
                            label = { Text("حذف بداية حالية", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = stripSuffix,
                            onValueChange = { stripSuffix = it },
                            label = { Text("حذف نهاية حالية", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = updatePasswordToo, onCheckedChange = { updatePasswordToo = it })
                        Text("مطابقة كلمة المرور مع رقم الكرت الجديد", fontSize = 12.sp, color = titleColor)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = innerBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "معاينة: $sampleInput  ←  $previewResult",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SysBrightBlue,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("إلغاء", color = titleColor)
                        }
                        Button(
                            onClick = { onApplyAffixes(stripPrefix, addPrefix, stripSuffix, addSuffix, updatePasswordToo) },
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("حفظ التعديل", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("تاريخ البداية (مثال: 2026-12-01)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("تاريخ النهاية (مثال: 2026-12-31)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = resetCounters, onCheckedChange = { resetCounters = it })
                        Text("تصفير الاستهلاك وإعادة بدء الصلاحية", fontSize = 12.sp, color = titleColor)
                    }
                    if (profiles.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = alsoActivate, onCheckedChange = { alsoActivate = it })
                            Text("تفعيل الباقة: $activateProfile", fontSize = 12.sp, color = titleColor)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("إلغاء", color = titleColor)
                        }
                        Button(
                            onClick = {
                                onApplyValidityWindow(
                                    startDate.trim(),
                                    endDate.trim(),
                                    resetCounters,
                                    if (alsoActivate && activateProfile.isNotBlank()) activateProfile else null
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("تطبيق الصلاحية", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UmCardsStatsDialog(
    allUsers: List<UserManagerUserEntity>,
    filteredUsers: List<UserManagerUserEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val enabledCount = remember(filteredUsers) { filteredUsers.count { !it.isDisabled } }
    val disabledCount = remember(filteredUsers) { filteredUsers.count { it.isDisabled } }
    val usedCount = remember(filteredUsers) { filteredUsers.count { it.uptime.isNotBlank() && it.uptime != "0s" && it.uptime != "00:00:00" } }
    val byProfile = remember(filteredUsers) {
        filteredUsers.groupBy { it.profile.ifBlank { "default" } }.entries.sortedByDescending { it.value.size }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("إحصائيات وملخص الكروت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }
                Text("الإجمالي في الراوتر: ${allUsers.size} | المطابق للفلتر: ${filteredUsers.size}", fontSize = 12.sp, color = subtitleColor)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    UmStatChip("مفعلة", "$enabledCount", SysEmerald, cardBorder, Modifier.weight(1f))
                    UmStatChip("معطلة", "$disabledCount", SysCrimson, cardBorder, Modifier.weight(1f))
                    UmStatChip("مستخدمة", "$usedCount", SysBrightBlue, cardBorder, Modifier.weight(1f))
                }
                HorizontalDivider(color = cardBorder)
                Text("التوزيع حسب الباقات:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = titleColor)
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(byProfile) { (name, list) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, fontSize = 12.sp, color = titleColor, fontWeight = FontWeight.SemiBold)
                            Text("${list.size} كرت", fontSize = 12.sp, color = SysBrightBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("إغلاق", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun UmStatChip(label: String, value: String, accent: Color, border: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.1f), border = BorderStroke(1.dp, border), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = accent)
            Text(label, fontSize = 10.sp, color = accent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun UmExportCardsDialog(
    cardsToExport: List<UserManagerUserEntity>,
    templates: List<CardTemplateEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val sb = StringBuilder("Username,Password,Profile,Status,Uptime,Download\n")
                cardsToExport.forEach { c ->
                    sb.append("${c.username},${c.password},${c.profile},${if (c.isDisabled) "Disabled" else "Active"},${c.uptime},${c.downloadBytes}\n")
                }
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(sb.toString().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "تم تصدير ${cardsToExport.size} كرت بنجاح", Toast.LENGTH_SHORT).show()
                onDismiss()
            } catch (_: Exception) {
                Toast.makeText(context, "تعذر حفظ الملف", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("تصدير وطباعة الكروت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("عدد الكروت الجاهزة: ${cardsToExport.size}", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Button(
                    onClick = {
                        val tmpl = templates.firstOrNull() ?: CardTemplateEntity()
                        val printItems = cardsToExport.mapIndexed { idx, u ->
                            GeneratedCardPrintItem(
                                username = u.username,
                                password = u.password,
                                profileName = u.profile,
                                price = u.profile,
                                serial = u.mikrotikId.ifBlank { (idx + 1).toString() }
                            )
                        }
                        val pdf = CardPdfGenerator.generateA4CardsPdf(context, tmpl, printItems)
                        if (pdf != null) {
                            CardPdfGenerator.openPdfOnDevice(context, pdf)
                            onDismiss()
                        } else {
                            Toast.makeText(context, "تعذر إنشاء ملف PDF", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = cardsToExport.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير PDF للطباعة (A4)", fontWeight = FontWeight.Bold, color = Color.White)
                }

                OutlinedButton(
                    onClick = { csvLauncher.launch("ABOTALAL_Cards_${cardsToExport.size}.csv") },
                    enabled = cardsToExport.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.TableView, contentDescription = null, tint = SysBrightBlue)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير ملف جدول CSV", fontWeight = FontWeight.Bold, color = titleColor)
                }

                OutlinedButton(
                    onClick = {
                        val txt = cardsToExport.joinToString("\n") { "${it.username} | ${it.profile}" }
                        clipboard.setText(AnnotatedString(txt))
                        Toast.makeText(context, "تم نسخ ${cardsToExport.size} كرت", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    enabled = cardsToExport.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = SysAmber)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ أرقام الكروت للحافظة", fontWeight = FontWeight.Bold, color = titleColor)
                }
            }
        }
    }
}

@Composable
fun UmRowActionSheet(
    card: UserManagerUserEntity,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onChangeProfile: () -> Unit,
    onRenew: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إجراءات الكرت: ${card.username}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("الباقة: ${card.profile} • الاستهلاك: ${card.downloadBytes}", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }
                HorizontalDivider(color = cardBorder)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(card.username))
                            Toast.makeText(context, "تم نسخ الكرت", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("نسخ", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onPreview() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("قسيمة", fontSize = 11.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onDismiss(); onEdit() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onChangeProfile() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تغيير الفئة", fontSize = 11.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDismiss(); onRenew() },
                        colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تجديد", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onDismiss(); onToggle() },
                        colors = ButtonDefaults.buttonColors(containerColor = if (card.isDisabled) SysEmerald else SysAmber),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(if (card.isDisabled) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (card.isDisabled) "تفعيل" else "تعطيل", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = { onDismiss(); onDelete() },
                    border = BorderStroke(1.dp, SysCrimson.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = SysCrimson, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف الكرت نهائياً", color = SysCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
