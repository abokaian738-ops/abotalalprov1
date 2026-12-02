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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CardTemplateEntity
import com.example.data.model.GeneratedCardPrintItem
import com.example.data.model.HotspotProfileEntity
import com.example.data.model.HotspotUserEntity
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.components.SysRoyalNavy
import com.example.ui.utils.CardPdfGenerator
import java.util.Locale

internal fun parseHotspotDurationToSeconds(raw: String): Long? {
    val clean = raw.trim().lowercase(Locale.ENGLISH)
    if (clean.isBlank() || clean == "0" || clean == "0s" || clean == "none" || clean == "unlimited") return null
    if (clean.contains(":")) {
        val parts = clean.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            2 -> parts[0] * 60L + parts[1]
            else -> null
        }
    }
    var total = 0L
    var matched = false
    Regex("""(\d+)([wdhms])""").findAll(clean).forEach { m ->
        matched = true
        val num = m.groupValues[1].toLongOrNull() ?: 0L
        total += when (m.groupValues[2]) {
            "w" -> num * 604800L
            "d" -> num * 86400L
            "h" -> num * 3600L
            "m" -> num * 60L
            else -> num
        }
    }
    if (!matched) {
        val rawSec = clean.toLongOrNull() ?: return null
        return if (rawSec <= 0L) null else rawSec
    }
    return if (total <= 0L) null else total
}

internal fun formatHotspotHms(totalSec: Long): String {
    val safe = totalSec.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return String.format(Locale.ENGLISH, "%02d:%02d:%02d", h, m, s)
}

internal fun formatHotspotLimitUptime(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank() || clean == "0s" || clean == "0" || clean.equals("none", true)) return "مفتوح"
    val sec = parseHotspotDurationToSeconds(clean) ?: return clean
    return formatHotspotHms(sec)
}

internal fun formatHotspotUsedUptime(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank() || clean == "0s" || clean == "0") return "00:00:00"
    val sec = parseHotspotDurationToSeconds(clean) ?: return clean
    return formatHotspotHms(sec)
}

internal fun formatHotspotRemainingTime(limitUptime: String, usedUptime: String): String {
    val cleanLim = limitUptime.trim()
    if (cleanLim.isBlank() || cleanLim == "0s" || cleanLim == "0" || cleanLim.equals("none", true)) return "مفتوح"
    val limSec = parseHotspotDurationToSeconds(cleanLim) ?: return "غير معروف"
    val usedSec = if (usedUptime.isBlank() || usedUptime.trim() == "0s" || usedUptime.trim() == "0") {
        0L
    } else {
        parseHotspotDurationToSeconds(usedUptime) ?: return "غير معروف"
    }
    val rem = (limSec - usedSec).coerceAtLeast(0L)
    return if (rem == 0L) "منتهي (00:00:00)" else formatHotspotHms(rem)
}

internal fun formatHotspotBytesValue(bytes: Long, zeroLabel: String): String {
    if (bytes <= 0L) return zeroLabel
    return when {
        bytes >= 1024L * 1024L * 1024L -> String.format(Locale.ENGLISH, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format(Locale.ENGLISH, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.ENGLISH, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

internal fun formatHotspotLimitBytes(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank() || clean == "0" || clean.equals("none", true)) return "مفتوح"
    val parsed = parseQuotaInputToLong(clean) ?: return clean
    return if (parsed <= 0L) "مفتوح" else formatHotspotBytesValue(parsed, "مفتوح")
}

internal fun formatHotspotUsedTraffic(bytesIn: String, bytesOut: String): String {
    val rx = bytesIn.trim().toLongOrNull() ?: 0L
    val tx = bytesOut.trim().toLongOrNull() ?: 0L
    return formatHotspotBytesValue(rx + tx, "0 B")
}

internal fun parseQuotaInputToLong(input: String): Long? {
    val clean = input.trim().uppercase(Locale.ENGLISH).replace(" ", "")
    if (clean.isBlank() || clean == "0" || clean == "مفتوح") return 0L
    clean.toLongOrNull()?.let { return it }
    val numPart = clean.takeWhile { it.isDigit() || it == '.' }.toDoubleOrNull() ?: return null
    return when {
        clean.endsWith("TB") || clean.endsWith("T") -> (numPart * 1024.0 * 1024.0 * 1024.0 * 1024.0).toLong()
        clean.endsWith("GB") || clean.endsWith("G") -> (numPart * 1024.0 * 1024.0 * 1024.0).toLong()
        clean.endsWith("MB") || clean.endsWith("M") -> (numPart * 1024.0 * 1024.0).toLong()
        clean.endsWith("KB") || clean.endsWith("K") -> (numPart * 1024.0).toLong()
        else -> numPart.toLong()
    }
}

internal fun hotspotSerialOf(user: HotspotUserEntity): String {
    val comment = user.comment.trim()
    return when {
        comment.startsWith("SN:", ignoreCase = true) -> comment.substringAfter(":").trim()
        comment.startsWith("#") -> comment.removePrefix("#").trim()
        user.mikrotikId.isNotBlank() -> user.mikrotikId.removePrefix("*")
        else -> "-"
    }
}

@Composable
fun HotspotBatchProfileDialog(
    selectedCount: Int,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onApplyProfile: (profileName: String) -> Unit,
    onCreateProfileAndApply: (name: String, rateLimit: String, sharedUsers: Int, sessionTimeout: String) -> Unit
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
    var newRateLimit by remember { mutableStateOf("2M/4M") }
    var newShared by remember { mutableStateOf("1") }
    var newTimeout by remember { mutableStateOf("0s") }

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
                        Text("تغيير بروفايل الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("تطبيق على $selectedCount كرت هوتسبوت محدد", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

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
                        label = { Text("إنشاء باقة هوتسبوت", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!createMode) {
                    if (profiles.isEmpty()) {
                        OutlinedTextField(
                            value = manualProfile,
                            onValueChange = { manualProfile = it },
                            label = { Text("اسم بروفايل الهوتسبوت") },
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
                                            Text("السرعة: ${p.rateLimit} • أجهزة: ${p.sharedUsers} • الجلسة: ${p.sessionTimeout}", fontSize = 10.sp, color = subtitleColor)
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("تطبيق البروفايل", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("اسم باقة الهوتسبوت *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newRateLimit,
                        onValueChange = { newRateLimit = it },
                        label = { Text("تحديد السرعة (مثال: 2M/4M)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newShared,
                            onValueChange = { newShared = it.filter { c -> c.isDigit() } },
                            label = { Text("الأجهزة (Shared)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newTimeout,
                            onValueChange = { newTimeout = it },
                            label = { Text("مدة الجلسة (مثال 1d)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("إلغاء", color = titleColor)
                        }
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onCreateProfileAndApply(
                                        newName.trim(),
                                        newRateLimit.trim().ifBlank { "2M/4M" },
                                        newShared.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                        newTimeout.trim().ifBlank { "0s" }
                                    )
                                }
                            },
                            enabled = newName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Text("إنشاء وتطبيق", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HotspotBatchLimitsDialog(
    selectedUsers: List<HotspotUserEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onApplyLimits: (limitUptime: String?, limitBytesTotal: String?, resetCounters: Boolean) -> Unit,
    onResetCountersOnly: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val first = selectedUsers.firstOrNull()
    var updateUptime by remember { mutableStateOf(true) }
    var limitUptime by remember { mutableStateOf(first?.limitUptime?.ifBlank { "8h" } ?: "8h") }

    var updateBytes by remember { mutableStateOf(true) }
    var limitBytesInput by remember {
        mutableStateOf(
            first?.limitBytesTotal?.takeIf { it.isNotBlank() && it != "0" }?.let { raw ->
                val b = raw.toLongOrNull()
                if (b != null && b >= 1024L * 1024L * 1024L) "${b / (1024L * 1024L * 1024L)}G"
                else if (b != null && b >= 1024L * 1024L) "${b / (1024L * 1024L)}M"
                else raw
            } ?: "800M"
        )
    }
    var resetCounters by remember { mutableStateOf(false) }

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
                        Text("تغيير حدود الاستهلاك", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("تطبيق على ${selectedUsers.size} كرت هوتسبوت محدد", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = updateUptime, onCheckedChange = { updateUptime = it })
                    Text("تعديل الوقت المسموح (Limit Uptime)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                }

                if (updateUptime) {
                    OutlinedTextField(
                        value = limitUptime,
                        onValueChange = { limitUptime = it },
                        label = { Text("الوقت المسموح (مثال: 8h، 1d، 0s لمفتوح)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("2h", "8h", "1d", "7d", "0s").forEach { preset ->
                            FilterChip(
                                selected = limitUptime.equals(preset, true),
                                onClick = { limitUptime = preset },
                                label = { Text(if (preset == "0s") "مفتوح" else preset, fontSize = 10.sp) }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = updateBytes, onCheckedChange = { updateBytes = it })
                    Text("تعديل التنزيل المسموح (Limit Bytes)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                }

                if (updateBytes) {
                    OutlinedTextField(
                        value = limitBytesInput,
                        onValueChange = { limitBytesInput = it },
                        label = { Text("التنزيل المسموح (مثال: 800M، 2G، 0 لمفتوح)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("500M", "800M", "1G", "2G", "0").forEach { preset ->
                            FilterChip(
                                selected = limitBytesInput.equals(preset, true),
                                onClick = { limitBytesInput = preset },
                                label = { Text(if (preset == "0") "مفتوح" else preset, fontSize = 10.sp) }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = resetCounters, onCheckedChange = { resetCounters = it })
                    Text("تصفير عداد الوقت والتحميل السابق (Reset Counters)", fontSize = 12.sp, color = titleColor)
                }

                OutlinedButton(
                    onClick = onResetCountersOnly,
                    border = BorderStroke(1.dp, SysBrightBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = SysBrightBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصفير عدادات الاستهلاك للمحدد فقط", color = SysBrightBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("إلغاء", color = titleColor)
                    }
                    Button(
                        onClick = {
                            val upVal = if (updateUptime) limitUptime.trim().ifBlank { "0s" } else null
                            val bytesVal = if (updateBytes) {
                                (parseQuotaInputToLong(limitBytesInput) ?: 0L).toString()
                            } else null
                            onApplyLimits(upVal, bytesVal, resetCounters)
                        },
                        enabled = updateUptime || updateBytes || resetCounters,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                    ) {
                        Text("حفظ الحدود", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun HotspotCardsStatsDialog(
    allUsers: List<HotspotUserEntity>,
    filteredUsers: List<HotspotUserEntity>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val onlineCount = remember(filteredUsers) { filteredUsers.count { it.isOnline } }
    val enabledCount = remember(filteredUsers) { filteredUsers.count { !it.isDisabled } }
    val disabledCount = remember(filteredUsers) { filteredUsers.count { it.isDisabled } }
    val totalTrafficBytes = remember(filteredUsers) {
        filteredUsers.sumOf { (it.bytesIn.toLongOrNull() ?: 0L) + (it.bytesOut.toLongOrNull() ?: 0L) }
    }
    val byProfile = remember(filteredUsers) {
        filteredUsers.groupBy { it.profile.ifBlank { "default" } }.entries.sortedByDescending { it.value.size }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("إحصائيات كروت الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }
                Text("الإجمالي في الراوتر: ${allUsers.size} | المطابق للفلتر: ${filteredUsers.size}", fontSize = 12.sp, color = subtitleColor)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HotspotStatBox("متصل الآن", "$onlineCount", SysBrightBlue, cardBorder, Modifier.weight(1f))
                    HotspotStatBox("مفعلة", "$enabledCount", SysEmerald, cardBorder, Modifier.weight(1f))
                    HotspotStatBox("معطلة", "$disabledCount", SysCrimson, cardBorder, Modifier.weight(1f))
                }
                Text("إجمالي الاستهلاك التراكمي: ${formatHotspotBytesValue(totalTrafficBytes, "0 B")}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SysBrightBlue)
                HorizontalDivider(color = cardBorder)
                Text("التوزيع حسب بروفايلات الهوتسبوت:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = titleColor)
                LazyColumn(modifier = Modifier.heightIn(max = 190.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(byProfile) { (name, list) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, fontSize = 12.sp, color = titleColor, fontWeight = FontWeight.SemiBold)
                            Text("${list.size} كرت", fontSize = 12.sp, color = SysEmerald, fontWeight = FontWeight.Bold)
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
private fun HotspotStatBox(label: String, value: String, accent: Color, border: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.1f), border = BorderStroke(1.dp, border), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = accent)
            Text(label, fontSize = 10.sp, color = accent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun HotspotExportCardsDialog(
    cardsToExport: List<HotspotUserEntity>,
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
                val sb = StringBuilder("Serial,Username,Password,Profile,Status,LimitUptime,LimitBytes,UsedUptime,TrafficBytes,Remaining\n")
                cardsToExport.forEach { u ->
                    val status = when {
                        u.isOnline -> "Online"
                        u.isDisabled -> "Disabled"
                        else -> "Active"
                    }
                    sb.append(
                        "${hotspotSerialOf(u)},${u.name},${u.password},${u.profile},$status,${formatHotspotLimitUptime(u.limitUptime)},${formatHotspotLimitBytes(u.limitBytesTotal)},${formatHotspotUsedUptime(u.uptime)},${formatHotspotUsedTraffic(u.bytesIn, u.bytesOut)},${formatHotspotRemainingTime(u.limitUptime, u.uptime)}\n"
                    )
                }
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(sb.toString().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "تم تصدير ${cardsToExport.size} كرت هوتسبوت ✓", Toast.LENGTH_SHORT).show()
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
                        Text("تصدير كروت الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text("عدد الكروت الجاهزة: ${cardsToExport.size}", fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Button(
                    onClick = {
                        val tmpl = templates.firstOrNull { it.linkedHotspotProfile.isNotBlank() }
                            ?: templates.firstOrNull()
                            ?: CardTemplateEntity()
                        val printItems = cardsToExport.mapIndexed { idx, u ->
                            GeneratedCardPrintItem(
                                username = u.name,
                                password = u.password,
                                profileName = u.profile,
                                price = u.profile,
                                serial = hotspotSerialOf(u).takeIf { it != "-" } ?: (idx + 1).toString()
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
                    onClick = { csvLauncher.launch("ABOTALAL_Hotspot_Cards_${cardsToExport.size}.csv") },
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
                        val txt = cardsToExport.joinToString("\n") { "${it.name} | ${it.password} | ${it.profile}" }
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
fun HotspotRowActionSheet(
    card: HotspotUserEntity,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onChangeProfile: () -> Unit,
    onRenew: () -> Unit,
    onResetCounters: () -> Unit,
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
                        Text("إجراءات كرت الهوتسبوت: ${card.name}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                        Text(
                            "البروفايل: ${card.profile} • الاستهلاك: ${formatHotspotUsedTraffic(card.bytesIn, card.bytesOut)}",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }
                HorizontalDivider(color = cardBorder)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(card.name))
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
                        Text("تغيير البروفايل", fontSize = 11.sp)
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
                    onClick = { onDismiss(); onResetCounters() },
                    border = BorderStroke(1.dp, SysBrightBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = SysBrightBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصفير عداد الاستهلاك والوقت", color = SysBrightBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

@Composable
fun HotspotCardVoucherDialog(
    card: HotspotUserEntity,
    routerName: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = cardBg, border = BorderStroke(1.dp, cardBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("قسيمة كرت الهوتسبوت", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = titleColor)
                        Text(routerName, fontSize = 11.sp, color = subtitleColor)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, SysBrightBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("اسم المستخدم: ${card.name}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, fontFamily = FontFamily.Monospace, color = SysBrightBlue)
                        Text("كلمة المرور: ${card.password}", fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = titleColor)
                        HorizontalDivider(color = cardBorder)
                        VoucherDetailRow("البروفايل", card.profile, titleColor, subtitleColor)
                        VoucherDetailRow("الرقم التسلسلي", hotspotSerialOf(card), titleColor, subtitleColor)
                        VoucherDetailRow("الوقت المسموح", formatHotspotLimitUptime(card.limitUptime), titleColor, subtitleColor)
                        VoucherDetailRow("التنزيل المسموح", formatHotspotLimitBytes(card.limitBytesTotal), titleColor, subtitleColor)
                        VoucherDetailRow("الوقت المستخدم", formatHotspotUsedUptime(card.uptime), titleColor, subtitleColor)
                        VoucherDetailRow("التحميل + الرفع", formatHotspotUsedTraffic(card.bytesIn, card.bytesOut), titleColor, subtitleColor)
                        VoucherDetailRow("الوقت المتبقي", formatHotspotRemainingTime(card.limitUptime, card.uptime), titleColor, subtitleColor)
                        if (card.macAddress.isNotBlank()) {
                            VoucherDetailRow("MAC Address", card.macAddress, titleColor, subtitleColor)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("${card.name}\n${card.password}"))
                            Toast.makeText(context, "تم نسخ بيانات الكرت", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("نسخ البيانات", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val pdf = CardPdfGenerator.generateA4CardsPdf(
                                context,
                                CardTemplateEntity(columnsPerPage = 2, rowsPerPage = 4),
                                listOf(
                                    GeneratedCardPrintItem(
                                        username = card.name,
                                        password = card.password,
                                        profileName = card.profile,
                                        price = card.profile,
                                        serial = hotspotSerialOf(card)
                                    )
                                )
                            )
                            if (pdf != null) CardPdfGenerator.openPdfOnDevice(context, pdf)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("طباعة PDF", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VoucherDetailRow(label: String, value: String, titleColor: Color, subtitleColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 11.sp, color = subtitleColor)
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = titleColor)
    }
}
