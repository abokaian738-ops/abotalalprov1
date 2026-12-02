package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.mikrotik.ScriptsSuiteSnapshot
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald

private data class ScriptPreset(
    val title: String,
    val name: String,
    val policy: String,
    val source: String,
    val comment: String
)

private val BUILT_IN_SCRIPT_PRESETS = listOf(
    ScriptPreset(
        title = "تنظيف كروت الهوتسبوت المنتهية",
        name = "clean_expired_hotspot",
        policy = "read,write,policy,test",
        source = ":foreach u in=[/ip hotspot user find] do={ :local lim [/ip hotspot user get \$u limit-uptime]; :local up [/ip hotspot user get \$u uptime]; :if ([:len \$lim] > 0 && \$up >= \$lim) do={ /ip hotspot user remove \$u } }",
        comment = "حذف كروت الهوتسبوت التي استنفدت كامل وقتها المسموح تلقائياً"
    ),
    ScriptPreset(
        title = "تصفير كاش DNS",
        name = "flush_dns_cache",
        policy = "read,write,test",
        source = "/ip dns cache flush\n:log info \"DNS Cache Flushed by ABOTALAL\"",
        comment = "تفريغ ذاكرة DNS المؤقتة لتسريع التصفح وحل مشاكل المواقع"
    ),
    ScriptPreset(
        title = "نسخ احتياطي يومي",
        name = "daily_auto_backup",
        policy = "read,write,policy,sensitive,test",
        source = "/system backup save name=abotalal_daily\n/export file=abotalal_daily\n:log info \"Daily Backup Completed\"",
        comment = "إنشاء نسخة system.backup وملف تصدير .rsc تلقائياً"
    ),
    ScriptPreset(
        title = "تفعيل حماية TTL=1",
        name = "enable_ttl_block",
        policy = "read,write,policy,test",
        source = "/ip firewall mangle add chain=postrouting action=change-ttl new-ttl=set:1 passthrough=yes comment=\"TTL_Block\"",
        comment = "إضافة قاعدة منع مشاركة الإنترنت عبر نقطة الاتصال والبلوتوث"
    )
)

private fun analyzeMikrotikScriptArabic(name: String, source: String): Pair<String, List<String>> {
    val combined = "$name\n$source".lowercase()
    val functions = mutableListOf<String>()

    if (combined.contains("hotspot")) functions.add("يدير كروت أو جلسات أو بروفايلات الهوتسبوت (/ip hotspot)")
    if (combined.contains("user-manager") || combined.contains("user manager")) functions.add("يتحكم في حسابات أو قاعدة بيانات اليوزرمانجر (User Manager)")
    if (combined.contains("backup") || combined.contains("/export")) functions.add("ينشئ نسخاً احتياطية أو يصدّر إعدادات الراوتر (.backup / .rsc)")
    if (combined.contains("telegram") || combined.contains("/tool fetch") || combined.contains("fetch")) functions.add("يتصل بخدمة خارجية أو يرسل تنبيهات/يجلب ملفات عبر HTTP/Telegram")
    if (combined.contains("dns") && combined.contains("flush")) functions.add("يفرّغ كاش خادم DNS لتسريع الاستجابة")
    if (combined.contains("queue")) functions.add("يعدّل حدود السرعات والنطاق الترددي (Queues)")
    if (combined.contains("firewall") || combined.contains("mangle") || combined.contains("address-list")) functions.add("يتحكم بقواعد جدار الحماية / قوائم الحظر والمرور")
    if (combined.contains("ppp") || combined.contains("pppoe")) functions.add("يدير مشتركين أو جلسات PPPoE / PPP")
    if (combined.contains("ping") || combined.contains("netwatch") || combined.contains("/ip route")) functions.add("يفحص استجابة الشبكة والانقطاع أو مسارات البوابة البديلة (Failover)")
    if (combined.contains("dhcp")) functions.add("يفحص أو يجدد عناوين وخوادم DHCP")
    if (combined.contains("reboot") || combined.contains("shutdown")) functions.add("ينفذ إعادة تشغيل أو إيقاف تلقائي للراوتر عند تحقق الشرط")
    if (combined.contains("e-mail") || combined.contains("sms")) functions.add("يرسل إشعارات أو تقارير عبر البريد الإلكتروني أو رسائل SMS")

    val category = when {
        combined.contains("telegram") -> "تنبيهات وربط خارجي"
        combined.contains("backup") || combined.contains("/export") -> "نسخ احتياطي وأرشفة"
        combined.contains("hotspot") || combined.contains("user-manager") -> "إدارة الكروت والمشتركين"
        combined.contains("firewall") || combined.contains("mangle") -> "حماية وأمان الشبكة"
        combined.contains("ping") || combined.contains("/ip route") -> "مراقبة الاتصال والمسارات"
        combined.contains("queue") -> "تنظيم السرعات"
        functions.isNotEmpty() -> "أتمتة وصيانة النظام"
        else -> "سكربت أوامر مخصص"
    }

    if (functions.isEmpty()) {
        functions.add("ينفذ أوامر RouterOS مخصصة مباشرة عند التشغيل اليدوي أو المجدول.")
    }
    return category to functions
}

@Composable
fun ScriptsManagerFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    val clipboard = LocalClipboardManager.current
    var snapshot by remember { mutableStateOf<ScriptsSuiteSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(0) } // 0=Scripts & Jobs, 1=Scheduler
    var search by remember { mutableStateOf("") }
    var expandedScriptIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Script Editor Dialog state
    var showScriptDialog by remember { mutableStateOf(false) }
    var editingScriptId by remember { mutableStateOf<String?>(null) }
    var scriptName by remember { mutableStateOf("") }
    var scriptSource by remember { mutableStateOf("") }
    var scriptPolicy by remember { mutableStateOf("read,write,policy,test") }
    var scriptComment by remember { mutableStateOf("") }
    var scriptDontRequire by remember { mutableStateOf(false) }

    // Scheduler Editor Dialog state
    var showAddSchedulerDialog by remember { mutableStateOf(false) }
    var schName by remember { mutableStateOf("") }
    var schInterval by remember { mutableStateOf("01:00:00") }
    var schOnEvent by remember { mutableStateOf("") }
    var schStartTime by remember { mutableStateOf("startup") }

    val accent = Color(0xFF7C3AED)

    fun load() {
        isLoading = true
        viewModel.fetchScriptsSuite(router) { res ->
            isLoading = false
            snapshot = res
        }
    }

    LaunchedEffect(router?.id) { load() }

    val snap = snapshot
    val filteredScripts = remember(snap?.scripts, search) {
        val list = snap?.scripts.orEmpty()
        if (search.isBlank()) list
        else list.filter {
            (it["name"] ?: "").contains(search, true) ||
                (it["source"] ?: "").contains(search, true) ||
                (it["comment"] ?: "").contains(search, true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "مدير السكربتات والمهام (Scripts)",
            subtitle = "السكربتات: ${snap?.scripts?.size ?: 0} • المهام الجارية: ${snap?.runningJobs?.size ?: 0} • المجدولة: ${snap?.schedulers?.size ?: 0}",
            icon = Icons.Default.Code,
            accent = accent,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("السكربتات والمهام (${snap?.scripts?.size ?: 0})", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("الجدولة التلقائية (${snap?.schedulers?.size ?: 0})", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f)
            )
        }

        when {
            isLoading && snap == null -> ToolLoadingCard(accent, isDarkTheme, "جاري قراءة السكربتات والجدولة من الراوتر...")
            snap == null || !snap.isSuccess -> ToolErrorCard(snap?.errorMessage ?: "تعذر قراءة السكربتات", isDarkTheme) { load() }
            selectedTab == 0 -> {
                // Action bar + Presets
                ToolSectionCard(isDarkTheme = isDarkTheme) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("بحث بالاسم أو الكود...", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                editingScriptId = null
                                scriptName = ""
                                scriptSource = ""
                                scriptPolicy = "read,write,policy,test"
                                scriptComment = ""
                                scriptDontRequire = false
                                showScriptDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 52.dp).testTag("scripts_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Text("قوالب سكربتات جاهزة للتثبيت السريع:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = toolSubtitleColor(isDarkTheme))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BUILT_IN_SCRIPT_PRESETS.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    editingScriptId = null
                                    scriptName = preset.name
                                    scriptSource = preset.source
                                    scriptPolicy = preset.policy
                                    scriptComment = preset.comment
                                    scriptDontRequire = false
                                    showScriptDialog = true
                                },
                                label = { Text(preset.title, fontSize = 10.sp) }
                            )
                        }
                    }
                }

                // Running Jobs
                if (snap.runningJobs.isNotEmpty()) {
                    ToolSectionCard(isDarkTheme = isDarkTheme, borderColor = SysAmber.copy(alpha = 0.5f)) {
                        Text("مهام تعمل حالياً (${snap.runningJobs.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysAmber)
                        snap.runningJobs.forEach { job ->
                            val jid = job[".id"] ?: ""
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job["script"] ?: "مهمة جارية", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                                    Text("المالك: ${job["owner"] ?: "-"} • بدأ: ${job["started"] ?: "-"}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                                }
                                if (jid.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.executeSpecialToolCommand(router, "/system/script/job/remove =.id=$jid") { load() }
                                        },
                                        border = BorderStroke(1.dp, SysCrimson)
                                    ) { Text("إيقاف", color = SysCrimson, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }

                if (filteredScripts.isEmpty()) {
                    ToolEmptyCard("لا توجد سكربتات مسجلة على الراوتر.", isDarkTheme)
                } else {
                    filteredScripts.forEach { sc ->
                        val id = sc[".id"] ?: ""
                        val name = sc["name"] ?: "-"
                        val src = sc["source"] ?: ""
                        val policy = sc["policy"] ?: ""
                        val comment = sc["comment"] ?: ""
                        val runCount = sc["run-count"] ?: "0"
                        val lastStarted = sc["last-started"] ?: "لم يشتغل بعد"
                        val (category, explainedFunctions) = remember(name, src) {
                            analyzeMikrotikScriptArabic(name, src)
                        }
                        val isExpanded = expandedScriptIds.contains(id)

                        ToolSectionCard(isDarkTheme = isDarkTheme) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                                        ToolStatusBadge(category, accent)
                                    }
                                    Text("مرات التشغيل: $runCount • آخر تشغيل: $lastStarted", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                                    if (comment.isNotBlank()) {
                                        Text("الوصف: $comment", fontSize = 11.sp, color = SysBrightBlue)
                                    }
                                }
                            }

                            // Automatic Function Breakdown
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = toolInnerBg(isDarkTheme),
                                border = BorderStroke(1.dp, toolCardBorder(isDarkTheme)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("وظيفة السكربت:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = accent)
                                    explainedFunctions.forEach { fn ->
                                        Text("• $fn", fontSize = 11.sp, color = toolTitleColor(isDarkTheme))
                                    }
                                }
                            }

                            if (isExpanded && src.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDarkTheme) Color(0xFF0A1226) else Color(0xFFF1F5F9),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = src,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = toolTitleColor(isDarkTheme),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.runRouterScript(router, id.ifBlank { name }) { res ->
                                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم تشغيل السكربت [$name] بنجاح ▶" else "⚠️ ${res.errorMessage}"
                                            load()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("تشغيل", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }

                                OutlinedButton(
                                    onClick = {
                                        editingScriptId = id
                                        scriptName = name
                                        scriptSource = src
                                        scriptPolicy = policy.ifBlank { "read,write,policy,test" }
                                        scriptComment = comment
                                        scriptDontRequire = sc["dont-require-permissions"] == "true"
                                        showScriptDialog = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("تعديل", fontSize = 11.sp)
                                }

                                IconButton(
                                    onClick = {
                                        expandedScriptIds = if (isExpanded) expandedScriptIds - id else expandedScriptIds + id
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(if (isExpanded) Icons.Default.VisibilityOff else Icons.Default.Code, contentDescription = "عرض الكود")
                                }

                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(src))
                                        viewModel.snackbarMessage.value = "تم نسخ كود السكربت"
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الكود", tint = SysBrightBlue)
                                }

                                IconButton(
                                    onClick = {
                                        viewModel.executeSpecialToolCommand(router, "/system/script/remove =.id=$id") { res ->
                                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم حذف السكربت [$name]" else "⚠️ ${res.errorMessage}"
                                            load()
                                        }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف السكربت", tint = SysCrimson)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Tab 1: Scheduler
                ToolSectionCard(isDarkTheme = isDarkTheme) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المهام المجدولة تلقائياً (/system/scheduler)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                            Text("تشغيل السكربتات بشكل دوري أو عند إقلاع الراوتر", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                        }
                        Button(
                            onClick = {
                                schName = ""
                                schInterval = "01:00:00"
                                schOnEvent = snap.scripts.firstOrNull()?.get("name") ?: ""
                                schStartTime = "startup"
                                showAddSchedulerDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.AddAlarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("جدولة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                if (snap.schedulers.isEmpty()) {
                    ToolEmptyCard("لا توجد مهام مجدولة حالياً.", isDarkTheme)
                } else {
                    snap.schedulers.forEach { sch ->
                        val sid = sch[".id"] ?: ""
                        val disabled = sch["disabled"] == "true" || sch["disabled"] == "yes"
                        ToolSectionCard(isDarkTheme = isDarkTheme, borderColor = if (disabled) SysCrimson.copy(alpha = 0.4f) else null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(sch["name"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                                        ToolStatusBadge(if (disabled) "معطل" else "مفعل", if (disabled) SysCrimson else SysEmerald)
                                    }
                                    Text("كل: ${sch["interval"] ?: "-"} • القادم: ${sch["next-run"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = !disabled,
                                        onCheckedChange = { en ->
                                            val act = if (en) "enable" else "disable"
                                            viewModel.executeSpecialToolCommand(router, "/system/scheduler/$act =.id=$sid") { load() }
                                        }
                                    )
                                    IconButton(onClick = {
                                        viewModel.executeSpecialToolCommand(router, "/system/scheduler/remove =.id=$sid") { load() }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف الجدولة", tint = SysCrimson)
                                    }
                                }
                            }
                            ToolKeyValueLine("الأمر / السكربت (on-event)", sch["on-event"] ?: "-", isDarkTheme, mono = true)
                            ToolKeyValueLine("مرات التنفيذ", sch["run-count"] ?: "0", isDarkTheme, mono = true)
                        }
                    }
                }
            }
        }
    }

    if (showScriptDialog) {
        Dialog(onDismissRequest = { showScriptDialog = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = toolCardBg(isDarkTheme), border = BorderStroke(1.dp, toolCardBorder(isDarkTheme))) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (editingScriptId == null) "إضافة سكربت جديد" else "تعديل السكربت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = toolTitleColor(isDarkTheme))
                    OutlinedTextField(value = scriptName, onValueChange = { scriptName = it }, label = { Text("اسم السكربت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = scriptPolicy, onValueChange = { scriptPolicy = it }, label = { Text("الصلاحيات (Policy)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = scriptComment, onValueChange = { scriptComment = it }, label = { Text("الوصف / التعليق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = scriptSource,
                        onValueChange = { scriptSource = it },
                        label = { Text("كود السكربت (Source) *") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = scriptDontRequire, onCheckedChange = { scriptDontRequire = it })
                        Text("عدم التحقق الصارم من الصلاحيات (dont-require-permissions)", fontSize = 11.sp, color = toolTitleColor(isDarkTheme))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showScriptDialog = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("إلغاء") }
                        Button(
                            onClick = {
                                if (scriptName.isNotBlank() && scriptSource.isNotBlank()) {
                                    viewModel.saveRouterScript(router, editingScriptId, scriptName, scriptSource, scriptPolicy, scriptComment, scriptDontRequire) { res ->
                                        viewModel.snackbarMessage.value = if (res.isSuccess) "تم حفظ السكربت بنجاح ✓" else "⚠️ ${res.errorMessage}"
                                        showScriptDialog = false
                                        load()
                                    }
                                }
                            },
                            enabled = scriptName.isNotBlank() && scriptSource.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) { Text("حفظ بالراوتر", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (showAddSchedulerDialog) {
        AlertDialog(
            onDismissRequest = { showAddSchedulerDialog = false },
            containerColor = toolCardBg(isDarkTheme),
            title = { Text("إضافة مهمة مجدولة", fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = schName, onValueChange = { schName = it }, label = { Text("اسم المهمة *") }, singleLine = true)
                    OutlinedTextField(value = schInterval, onValueChange = { schInterval = it }, label = { Text("الفترة الزمنية (مثال 00:30:00 أو 1d)") }, singleLine = true)
                    OutlinedTextField(value = schStartTime, onValueChange = { schStartTime = it }, label = { Text("وقت البدء (startup أو 00:00:00)") }, singleLine = true)
                    OutlinedTextField(value = schOnEvent, onValueChange = { schOnEvent = it }, label = { Text("اسم السكربت أو الأمر (on-event) *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (schName.isNotBlank() && schOnEvent.isNotBlank()) {
                            val cmd = "/system/scheduler/add =name=${schName.trim()} =interval=${schInterval.trim().ifBlank { "01:00:00" }} =start-time=${schStartTime.trim().ifBlank { "startup" }} =on-event=${schOnEvent.trim()}"
                            viewModel.executeSpecialToolCommand(router, cmd) { res ->
                                viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة الجدولة بنجاح ✓" else "⚠️ ${res.errorMessage}"
                                showAddSchedulerDialog = false
                                load()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) { Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddSchedulerDialog = false }) { Text("إلغاء") } }
        )
    }
}
