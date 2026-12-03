package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SysAmber
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald

@Composable
fun HotspotPortalErrorsMaintenanceTab(
    config: HotspotPortalConfig,
    palette: PortalStudioPalette,
    onConfigChange: (HotspotPortalConfig) -> Unit,
    onSaveAndApply: () -> Unit,
    onSyncLiveNow: () -> Unit,
    onPreviewError: (String) -> Unit
) {
    var editingRuleIdx by remember { mutableStateOf<Int?>(null) }
    var showAddRuleDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Popup Error Notifications (Hotspot + User Manager / RADIUS)
        PortalSectionCard(
            palette = palette,
            title = "إشعارات الأخطاء المنبثقة (الهوتسبوت واليوزرمانجر)",
            subtitle = "تظهر فوراً كنافذة منبثقة واضحة للمشترك عند فشل الدخول بسبب انتهاء الصلاحية، استخدام الكرت في جهاز آخر، نفاد الرصيد، أو خطأ في الرقم"
        ) {
            PortalToggleRow(
                label = "تفعيل النافذة المنبثقة للأخطاء تلقائياً",
                checked = config.errorPopup.popupEnabled,
                palette = palette,
                testTag = "portal_error_popup_toggle"
            ) { on ->
                onConfigChange(config.copy(errorPopup = config.errorPopup.copy(popupEnabled = on)))
            }
            PortalToggleRow(
                label = "إبقاء صندوق الخطأ المضمن فوق حقل الكرت",
                checked = config.errorPopup.showInlineBox,
                palette = palette
            ) { on ->
                onConfigChange(config.copy(errorPopup = config.errorPopup.copy(showInlineBox = on)))
            }
            PortalToggleRow(
                label = "إظهار زر التواصل مع الإدارة (واتساب) داخل تنبيه الخطأ",
                checked = config.errorPopup.showSupportCta,
                palette = palette
            ) { on ->
                onConfigChange(config.copy(errorPopup = config.errorPopup.copy(showSupportCta = on)))
            }
            OutlinedTextField(
                value = config.errorPopup.popupTitle,
                onValueChange = { onConfigChange(config.copy(errorPopup = config.errorPopup.copy(popupTitle = it))) },
                label = { Text("العنوان الافتراضي لنافذة الخطأ") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.errorPopup.fallbackMessage,
                onValueChange = { onConfigChange(config.copy(errorPopup = config.errorPopup.copy(fallbackMessage = it))) },
                label = { Text("الرسالة البديلة لأي خطأ غير معروف") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showAddRuleDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة قاعدة خطأ", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onPreviewError("user already logged in - simultaneous session limit reached") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("portal_test_error_popup_btn")
                ) {
                    Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp), tint = SysCrimson)
                    Spacer(Modifier.width(4.dp))
                    Text("معاينة النافذة", fontSize = 12.sp, color = SysCrimson)
                }
            }

            config.errorPopup.rules.forEachIndexed { idx, rule ->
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
                            checked = rule.enabled,
                            onCheckedChange = { on ->
                                val next = config.errorPopup.rules.toMutableList()
                                next[idx] = rule.copy(enabled = on)
                                onConfigChange(config.copy(errorPopup = config.errorPopup.copy(rules = next)))
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rule.title} (${rule.badge})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                            Text(rule.arabicMessage, fontSize = 11.sp, color = palette.subtitleColor, maxLines = 2)
                        }
                        IconButton(
                            onClick = {
                                val sample = rule.pattern.split('|').firstOrNull()?.replace(".*", " ") ?: rule.title
                                onPreviewError(sample)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "تجربة الإشعار", tint = SysAmber)
                        }
                        IconButton(
                            onClick = { editingRuleIdx = idx },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل نص الخطأ", tint = palette.accentBlue)
                        }
                    }
                }
            }
        }

        // 2. Maintenance Mode
        PortalSectionCard(
            palette = palette,
            title = "وضع الصيانة والتوقف المؤقت للشبكة",
            subtitle = "يحجب صفحة الدخول مؤقتاً برسالة أنيقة مع خيار السماح بالبث المباشر أو الواتساب"
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (config.maintenance.enabled) SysAmber.copy(alpha = 0.14f) else palette.innerBg,
                modifier = Modifier.fillMaxWidth().border(1.dp, if (config.maintenance.enabled) SysAmber else palette.cardBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (config.maintenance.enabled) "🛠️ وضع الصيانة مفعّل حالياً" else "وضع الصيانة متوقف (البوابة تعمل)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (config.maintenance.enabled) SysAmber else palette.titleColor
                    )
                    Switch(
                        checked = config.maintenance.enabled,
                        onCheckedChange = { onConfigChange(config.copy(maintenance = config.maintenance.copy(enabled = it))) },
                        modifier = Modifier.testTag("portal_maintenance_toggle")
                    )
                }
            }
            OutlinedTextField(
                value = config.maintenance.title,
                onValueChange = { onConfigChange(config.copy(maintenance = config.maintenance.copy(title = it))) },
                label = { Text("عنوان شاشة الصيانة") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.maintenance.subtitle,
                onValueChange = { onConfigChange(config.copy(maintenance = config.maintenance.copy(subtitle = it))) },
                label = { Text("تفاصيل سبب الصيانة") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.maintenance.etaText,
                onValueChange = { onConfigChange(config.copy(maintenance = config.maintenance.copy(etaText = it))) },
                label = { Text("الوقت المتوقع للعودة") },
                modifier = Modifier.fillMaxWidth()
            )
            PortalToggleRow("السماح بفتح البث المباشر أثناء الصيانة", config.maintenance.allowLiveTv, palette) {
                onConfigChange(config.copy(maintenance = config.maintenance.copy(allowLiveTv = it)))
            }
            PortalToggleRow("إظهار زر واتساب الإدارة في شاشة الصيانة", config.maintenance.allowWhatsapp, palette) {
                onConfigChange(config.copy(maintenance = config.maintenance.copy(allowWhatsapp = it)))
            }
            TargetPagesRow("الصفحات المشمولة بوضع الصيانة", config.maintenance.targetPages, palette) { pages ->
                onConfigChange(config.copy(maintenance = config.maintenance.copy(targetPages = pages)))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveAndApply,
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("حفظ محلياً", color = Color.White, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = onSyncLiveNow,
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("portal_maintenance_sync_btn")
                ) { Text("تطبيق فوري على الراوتر", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }

    editingRuleIdx?.let { idx ->
        if (idx in config.errorPopup.rules.indices) {
            val r = config.errorPopup.rules[idx]
            var rTitle by remember(r.id) { mutableStateOf(r.title) }
            var rBadge by remember(r.id) { mutableStateOf(r.badge) }
            var rPat by remember(r.id) { mutableStateOf(r.pattern) }
            var rMsg by remember(r.id) { mutableStateOf(r.arabicMessage) }
            AlertDialog(
                onDismissRequest = { editingRuleIdx = null },
                containerColor = palette.cardBg,
                title = { Text("تعديل رسالة خطأ المايكروتيك", fontWeight = FontWeight.Bold, color = palette.titleColor) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("العنوان المنبثق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = rBadge, onValueChange = { rBadge = it }, label = { Text("الشارة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = rMsg, onValueChange = { rMsg = it }, label = { Text("النص العربي للمشترك") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = rPat, onValueChange = { rPat = it }, label = { Text("كلمات المطابقة (Regex)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val next = config.errorPopup.rules.toMutableList()
                            next[idx] = r.copy(title = rTitle, badge = rBadge, pattern = rPat, arabicMessage = rMsg)
                            onConfigChange(config.copy(errorPopup = config.errorPopup.copy(rules = next)))
                            editingRuleIdx = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    OutlinedButton(onClick = { editingRuleIdx = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("إلغاء", color = palette.titleColor)
                    }
                }
            )
        }
    }

    if (showAddRuleDialog) {
        var rTitle by remember { mutableStateOf("انتهى رصيد الكرت") }
        var rBadge by remember { mutableStateOf("تنبيه") }
        var rPat by remember { mutableStateOf("credit|balance|empty") }
        var rMsg by remember { mutableStateOf("عفواً، رصيد هذا الكرت منتهي. يرجى تعبئة كرت جديد.") }
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            containerColor = palette.cardBg,
            title = { Text("إضافة قاعدة خطأ جديدة", fontWeight = FontWeight.Bold, color = palette.titleColor) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rBadge, onValueChange = { rBadge = it }, label = { Text("الشارة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rMsg, onValueChange = { rMsg = it }, label = { Text("الرسالة الظاهرة للمشترك") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rPat, onValueChange = { rPat = it }, label = { Text("كلمات خطأ الراوتر/RADIUS") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = PortalErrorRule("custom_${System.currentTimeMillis()}", rTitle, rBadge, rPat, rMsg, true)
                        onConfigChange(config.copy(errorPopup = config.errorPopup.copy(rules = config.errorPopup.rules + added)))
                        showAddRuleDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إضافة", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddRuleDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء", color = palette.titleColor)
                }
            }
        )
    }
}
