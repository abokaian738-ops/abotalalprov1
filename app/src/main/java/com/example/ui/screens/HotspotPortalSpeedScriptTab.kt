package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.AlamerRouterScriptSnapshot
import com.example.data.model.RouterEntity
import com.example.ui.components.SysAmber
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun HotspotPortalSpeedScriptTab(
    bundleDir: File,
    router: RouterEntity?,
    config: HotspotPortalConfig,
    snapshot: AlamerRouterScriptSnapshot?,
    isBusy: Boolean,
    palette: PortalStudioPalette,
    onConfigChange: (HotspotPortalConfig) -> Unit,
    onSaveAndApply: () -> Unit,
    onInspectScript: () -> Unit,
    onInstallScript: (List<String>) -> Unit,
    onUninstallScript: () -> Unit
) {
    var selectedProfiles by remember(snapshot) {
        mutableStateOf(
            snapshot?.hotspotUserProfiles
                ?.filter { it["_hasAlamerHook"] == "true" }
                ?.mapNotNull { it["name"] }
                ?.toSet()
                ?: emptySet()
        )
    }
    val coroutineScope = rememberCoroutineScope()
    var rscDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var newDomainInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Speed Tiers & Play Updates Block Config
        PortalSectionCard(
            palette = palette,
            title = "قسم السرعات وحظر تحديثات متجر بلاي",
            subtitle = "تعديل سرعات الرفع/التحميل وأسماء الأزرار في صفحتي login.html و status.html وتوليد سكربت المايكروتيك تلقائياً"
        ) {
            PortalToggleRow("إظهار بطاقة اختيار السرعات للمشترك", config.showSpeedCard, palette) {
                onConfigChange(config.copy(showSpeedCard = it))
            }
            PortalToggleRow("إظهار زر إيقاف تحديثات متجر بلاي", config.playToggleEnabled, palette) {
                onConfigChange(config.copy(playToggleEnabled = it))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.speedSectionTitle,
                    onValueChange = { onConfigChange(config.copy(speedSectionTitle = it)) },
                    label = { Text("عنوان البطاقة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.speedSectionSubtitle,
                    onValueChange = { onConfigChange(config.copy(speedSectionSubtitle = it)) },
                    label = { Text("الوصف المختصر") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            config.speedTiers.forEachIndexed { idx, tier ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.innerBg,
                    modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Switch(
                                    checked = tier.enabled,
                                    onCheckedChange = { on ->
                                        val next = config.speedTiers.toMutableList()
                                        next[idx] = tier.copy(enabled = on)
                                        onConfigChange(config.copy(speedTiers = next))
                                    }
                                )
                                Text("المعرف: ${tier.key}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                            }
                            FilterChip(
                                selected = tier.isGaming,
                                onClick = {
                                    val next = config.speedTiers.toMutableList()
                                    next[idx] = tier.copy(isGaming = !tier.isGaming)
                                    onConfigChange(config.copy(speedTiers = next))
                                },
                                label = { Text("ألعاب", fontSize = 10.sp) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = tier.label,
                                onValueChange = { lbl ->
                                    val next = config.speedTiers.toMutableList()
                                    next[idx] = tier.copy(label = lbl)
                                    onConfigChange(config.copy(speedTiers = next))
                                },
                                label = { Text("التسمية") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                            if (tier.key != "default") {
                                OutlinedTextField(
                                    value = tier.upLimit,
                                    onValueChange = { up ->
                                        val next = config.speedTiers.toMutableList()
                                        next[idx] = tier.copy(upLimit = up)
                                        onConfigChange(config.copy(speedTiers = next))
                                    },
                                    label = { Text("رفع") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                                OutlinedTextField(
                                    value = tier.downLimit,
                                    onValueChange = { dn ->
                                        val next = config.speedTiers.toMutableList()
                                        next[idx] = tier.copy(downLimit = dn)
                                        onConfigChange(config.copy(speedTiers = next))
                                    },
                                    label = { Text("تحميل") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }
                    }
                }
            }

            Text("نطاقات تحديث متجر بلاي المحظورة:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = palette.titleColor)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                config.playDomains.forEach { d ->
                    InputChip(
                        selected = true,
                        onClick = {
                            onConfigChange(config.copy(playDomains = config.playDomains.filterNot { it == d }))
                        },
                        label = { Text(d, fontSize = 11.sp) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "حذف النطاق", modifier = Modifier.size(14.dp)) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newDomainInput,
                    onValueChange = { newDomainInput = it },
                    label = { Text("إضافة نطاق (مثال: gvt1.com)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        val clean = newDomainInput.trim()
                        if (clean.isNotBlank() && clean !in config.playDomains) {
                            onConfigChange(config.copy(playDomains = config.playDomains + clean))
                            newDomainInput = ""
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إضافة") }
            }

            Button(
                onClick = onSaveAndApply,
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("حفظ السرعات وتحديث ALAMER-V10.rsc", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // 2. Live Router Diagnostics & Installer (RouterOS 6 & 7)
        PortalSectionCard(
            palette = palette,
            title = "ربط وتثبيت السكربت في المايكروتيك (RouterOS 6 & 7)",
            subtitle = "تثبيت تلقائي لقواعد الجدار الناري، صف السرعة SPEED، بروفايل ALAMER-V10، و split-user-domain"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onInspectScript,
                    enabled = router != null && !isBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("portal_inspect_script_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فحص حالة الراوتر", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val txt = withContext(Dispatchers.IO) {
                                val rsc = File(bundleDir, "ALAMER-V10.rsc")
                                runCatching {
                                    if (rsc.exists()) rsc.readText(Charsets.UTF_8) else HotspotPortalRuntimeBuilder.buildAlamerRsc(config)
                                }.getOrElse { HotspotPortalRuntimeBuilder.buildAlamerRsc(config) }
                            }
                            rscDialogContent = "سكربت ALAMER-V10.rsc" to txt
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("عرض السكربت", fontSize = 12.sp)
                }
            }

            if (snapshot != null && snapshot.isSuccess) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DiagnosticRow("قائمة نطاقات متجر بلاي (ALAMER-PLAY-DOMAINS)", snapshot.hasPlayDomains, palette)
                    DiagnosticRow("قاعدة حظر التحديثات في Firewall Filter", snapshot.hasFilterRule, palette)
                    DiagnosticRow("صف الترتيب المرجعي SPEED في Simple Queues", snapshot.hasSpeedAnchor, palette)
                    DiagnosticRow("بروفايل ALAMER-V10 الجاهز", snapshot.hasAlamerProfile, palette)
                    DiagnosticRow("تفعيل split-user-domain=yes في بروفايلات الهوتسبوت", snapshot.splitUserDomainAllEnabled, palette)
                    Text(
                        "جلسات السرعات النشطة: ${snapshot.activeAlamerQueues} • المحظورين من المتجر: ${snapshot.playBlockedCount}",
                        fontSize = 11.sp,
                        color = palette.accentBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (snapshot.fasttrackActiveCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SysAmber.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().border(1.dp, SysAmber, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                "⚠️ تنبيه: يوجد ${snapshot.fasttrackActiveCount} قاعدة FastTrack نشطة في الراوتر. قد تتجاوز FastTrack طوابير السرعات Simple Queues ما لم تستثنِ شبكة الهوتسبوت.",
                                fontSize = 11.sp,
                                color = SysAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                val otherProfiles = snapshot.hotspotUserProfiles.filter {
                    val nm = it["name"] ?: ""
                    nm.isNotBlank() && !nm.equals("ALAMER-V10", true)
                }
                if (otherProfiles.isNotEmpty()) {
                    Text(
                        "دمج هوك السرعات بأمان داخل بروفايلات الكروت الموجودة (دون مسح سكربتاتك السابقة):",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = palette.titleColor
                    )
                    otherProfiles.forEach { prof ->
                        val name = prof["name"] ?: return@forEach
                        val checked = selectedProfiles.contains(name)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isOn ->
                                    selectedProfiles = if (isOn) selectedProfiles + name else selectedProfiles - name
                                }
                            )
                            Text(
                                text = name + if (prof["_hasAlamerHook"] == "true") " (مثبت مسبقاً ✓)" else "",
                                fontSize = 12.sp,
                                color = palette.titleColor
                            )
                        }
                    }
                }
            } else if (snapshot != null && !snapshot.isSuccess) {
                Text("⚠️ ${snapshot.errorMessage ?: "تعذر فحص الراوتر"}", fontSize = 11.sp, color = SysCrimson)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onInstallScript(selectedProfiles.toList()) },
                    enabled = router != null && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("portal_install_script_btn")
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تثبيت/تحديث بالمايكروتيك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onUninstallScript,
                    enabled = router != null && !isBusy,
                    modifier = Modifier.weight(0.7f).heightIn(min = 48.dp)
                ) {
                    Text("إزالة", color = SysCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            TextButton(
                onClick = {
                    coroutineScope.launch {
                        val txt = withContext(Dispatchers.IO) {
                            val guide = File(bundleDir, "INSTALL-AR.txt")
                            runCatching { if (guide.exists()) guide.readText(Charsets.UTF_8) else null }.getOrNull()
                        }
                        if (!txt.isNullOrBlank()) {
                            rscDialogContent = "دليل التثبيت INSTALL-AR.txt" to txt
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("قراءة تعليمات INSTALL-AR.txt الكاملة", fontSize = 12.sp, color = palette.accentBlue)
            }
        }
    }

    rscDialogContent?.let { (title, content) ->
        AlertDialog(
            onDismissRequest = { rscDialogContent = null },
            containerColor = palette.cardBg,
            title = { Text(title, fontWeight = FontWeight.Bold, color = palette.titleColor, fontSize = 14.sp) },
            text = {
                Box(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(content, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = palette.titleColor)
                }
            },
            confirmButton = {
                Button(onClick = { rscDialogContent = null }, colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue)) {
                    Text("إغلاق", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, ok: Boolean, palette: PortalStudioPalette) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Cancel,
            contentDescription = null,
            tint = if (ok) SysEmerald else SysCrimson,
            modifier = Modifier.size(16.dp)
        )
        Text(label, fontSize = 11.sp, color = palette.titleColor)
    }
}
