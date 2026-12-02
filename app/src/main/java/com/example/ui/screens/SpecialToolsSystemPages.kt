package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.LiveInterfaceMetric
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpecialToolSystemPageRouter(
    route: ToolPageRoute,
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    when (route) {
        ToolPageRoute.PACKAGES -> {
            PackageManagementContent(
                viewModel = viewModel,
                router = router,
                initialMode = "USER_MANAGER",
                lockMode = false,
                isScrollableRoot = false
            )
        }
        ToolPageRoute.VLANS -> VlanManagementSection(viewModel = viewModel, router = router)
        ToolPageRoute.LOGS -> LogManagementSection(viewModel = viewModel, router = router)
        ToolPageRoute.PPPOE -> PppoeFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.HTML_DIR -> HotspotHtmlDirFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.FREE_NET -> FreeNetworkFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.BLUETOOTH_TTL -> BluetoothTtlFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.CPU_RESOURCES -> CpuResourcesFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.TRAFFIC_INTERFACES -> InterfacesMonitorFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.ROUTERBOARD -> RouterBoardFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.ACTIVE_CONNECTIONS -> ActiveConnectionsFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.SYSTEM_HEALTH -> SystemHealthFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.SYSTEM_USERS -> SystemUsersFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        ToolPageRoute.BACKUP_POWER -> BackupAndPowerFullPage(viewModel = viewModel, router = router, isDarkTheme = isDarkTheme)
        else -> Unit
    }
}

@Composable
private fun PppoeFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var secrets by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var activePppoe by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var pppProfiles by remember { mutableStateOf<List<String>>(listOf("default")) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var newName by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var newProfile by remember { mutableStateOf("default") }
    var profileMenu by remember { mutableStateOf(false) }

    fun loadAll() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ppp/secret/print") { secRes ->
            if (secRes.isSuccess) {
                secrets = secRes.results
                errorMsg = null
            } else {
                errorMsg = secRes.errorMessage
            }
            viewModel.executeSpecialToolCommand(router, "/ppp/active/print") { actRes ->
                if (actRes.isSuccess) activePppoe = actRes.results
                viewModel.executeSpecialToolCommand(router, "/ppp/profile/print") { profRes ->
                    if (profRes.isSuccess && profRes.results.isNotEmpty()) {
                        pppProfiles = profRes.results.mapNotNull { it["name"] }.ifEmpty { listOf("default") }
                        if (newProfile !in pppProfiles) newProfile = pppProfiles.first()
                    }
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(router?.id) { loadAll() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "إدارة البروبانـد (PPPoE)",
            subtitle = "المشتركون: ${secrets.size} • المتصلون الآن: ${activePppoe.size}",
            icon = Icons.Default.Assessment,
            accent = SysAmber,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { loadAll() }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("حسابات PPPoE (${secrets.size})", fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("المتصلون الآن (${activePppoe.size})", fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            )
        }

        if (selectedTab == 0) {
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Text("إضافة مشترك PPPoE جديد", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SysAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("اسم المستخدم", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pppoe_new_name")
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("كلمة المرور", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pppoe_new_pass")
                    )
                }
                Box {
                    OutlinedCard(
                        onClick = { profileMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, toolCardBorder(isDarkTheme)),
                        colors = CardDefaults.outlinedCardColors(containerColor = toolInnerBg(isDarkTheme)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الباقة: $newProfile", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = toolTitleColor(isDarkTheme))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = profileMenu, onDismissRequest = { profileMenu = false }) {
                        pppProfiles.forEach { p ->
                            DropdownMenuItem(text = { Text(p) }, onClick = { newProfile = p; profileMenu = false })
                        }
                    }
                }
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            val cmd = "/ppp/secret/add =name=${newName.trim()} =password=${newPass.ifBlank { newName.trim() }} =service=pppoe =profile=$newProfile"
                            viewModel.executeSpecialToolCommand(router, cmd) { res ->
                                viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة المشترك [${newName.trim()}] ✓" else "⚠️ ${res.errorMessage}"
                                newName = ""
                                newPass = ""
                                loadAll()
                            }
                        }
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pppoe_add_btn")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة مشترك PPPoE", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            when {
                isLoading -> ToolLoadingCard(SysAmber, isDarkTheme)
                errorMsg != null -> ToolErrorCard(errorMsg!!, isDarkTheme) { loadAll() }
                secrets.isEmpty() -> ToolEmptyCard("لا توجد حسابات PPPoE مسجلة على هذا الراوتر.", isDarkTheme)
                else -> secrets.forEach { sec ->
                    val sid = sec[".id"] ?: ""
                    val uname = sec["name"] ?: ""
                    val disabled = sec["disabled"] == "true"
                    ToolSectionCard(isDarkTheme = isDarkTheme, borderColor = if (disabled) SysCrimson.copy(alpha = 0.4f) else null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(uname, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                                Text(
                                    text = "الباقة: ${sec["profile"] ?: "default"} • الخدمة: ${sec["service"] ?: "any"}",
                                    fontSize = 11.sp,
                                    color = toolSubtitleColor(isDarkTheme)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ToolStatusBadge(if (disabled) "معطل" else "نشط", if (disabled) SysCrimson else SysEmerald)
                                IconButton(
                                    onClick = {
                                        val act = if (disabled) "enable" else "disable"
                                        viewModel.executeSpecialToolCommand(router, "/ppp/secret/$act =.id=$sid") { loadAll() }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        if (disabled) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = "تبديل الحالة",
                                        tint = if (disabled) SysEmerald else SysAmber
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.executeSpecialToolCommand(router, "/ppp/secret/remove =.id=$sid") { loadAll() }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = SysCrimson)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when {
                isLoading -> ToolLoadingCard(SysAmber, isDarkTheme)
                activePppoe.isEmpty() -> ToolEmptyCard("لا يوجد متصلو PPPoE نشطون حالياً.", isDarkTheme)
                else -> activePppoe.forEach { act ->
                    val aid = act[".id"] ?: ""
                    ToolSectionCard(isDarkTheme = isDarkTheme) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(act["name"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                                Text("IP: ${act["address"] ?: "-"} • مدة الاتصال: ${act["uptime"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.executeSpecialToolCommand(router, "/ppp/active/remove =.id=$aid") { loadAll() }
                                },
                                border = BorderStroke(1.dp, SysCrimson),
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text("فصل", color = SysCrimson, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotHtmlDirFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var profiles by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedProfileId by remember { mutableStateOf("") }
    var selectedProfileName by remember { mutableStateOf("") }
    var htmlDir by remember { mutableStateOf("flash/hotspot") }

    fun loadProfiles() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/hotspot/profile/print") { res ->
            isLoading = false
            if (res.isSuccess) {
                profiles = res.results
                val first = res.results.firstOrNull { (it["name"] ?: "") != "default" } ?: res.results.firstOrNull()
                if (first != null && selectedProfileId.isBlank()) {
                    selectedProfileId = first[".id"] ?: ""
                    selectedProfileName = first["name"] ?: ""
                    htmlDir = first["html-directory"] ?: "flash/hotspot"
                }
            }
        }
    }

    LaunchedEffect(router?.id) { loadProfiles() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "إعدادات مجلد HTML للهوتسبوت",
            subtitle = "تخصيص مسار صفحة الدخول لكل بروفايل سيرفر هوتسبوت",
            icon = Icons.Default.FolderOpen,
            accent = SysEmerald,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { loadProfiles() }
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("اختر بروفايل السيرفر ثم حدد مسار مجلد HTML:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme))
            profiles.forEach { p ->
                val pid = p[".id"] ?: ""
                val pname = p["name"] ?: "-"
                val active = pid == selectedProfileId
                Surface(
                    onClick = {
                        selectedProfileId = pid
                        selectedProfileName = pname
                        htmlDir = p["html-directory"] ?: "flash/hotspot"
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) SysEmerald.copy(alpha = 0.14f) else toolInnerBg(isDarkTheme),
                    border = BorderStroke(1.dp, if (active) SysEmerald else toolCardBorder(isDarkTheme)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(pname, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                            Text("المسار الحالي: ${p["html-directory"] ?: "-"} • الدخول: ${p["login-by"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                        }
                        if (active) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SysEmerald)
                    }
                }
            }

            OutlinedTextField(
                value = htmlDir,
                onValueChange = { htmlDir = it },
                label = { Text("مسار مجلد HTML الجديد") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("html_dir_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("flash/hotspot", "hotspot", "flash/login").forEach { preset ->
                    AssistChip(
                        onClick = { htmlDir = preset },
                        label = { Text(preset, fontSize = 11.sp) }
                    )
                }
            }

            Button(
                onClick = {
                    if (selectedProfileId.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/ip/hotspot/profile/set =.id=$selectedProfileId =html-directory=${htmlDir.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم تحديث مجلد HTML للبروفايل [$selectedProfileName] ✓" else "⚠️ ${res.errorMessage}"
                            loadProfiles()
                        }
                    } else {
                        viewModel.setHotspotHtmlDirectory(router, htmlDir.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("html_dir_apply_btn")
            ) {
                Text("حفظ وتطبيق مجلد HTML", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun FreeNetworkFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var servers by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    fun loadServers() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/hotspot/print") { res ->
            isLoading = false
            if (res.isSuccess) servers = res.results
        }
    }

    LaunchedEffect(router?.id) { loadServers() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "التحكم بالشبكة المجانية (Free Hotspot)",
            subtitle = "تشغيل أو إيقاف بوابة الكروت لجميع السيرفرات أو لسيرفر محدد",
            icon = Icons.Default.Wifi,
            accent = Color(0xFF7C3AED),
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { loadServers() }
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Button(
                onClick = {
                    viewModel.toggleFreeNetworkMode(router, true)
                    loadServers()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("free_net_enable_btn")
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("فتح الشبكة مجاناً للجميع الآن", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Button(
                onClick = {
                    viewModel.toggleFreeNetworkMode(router, false)
                    loadServers()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("free_net_disable_btn")
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إغلاق الوضع المجاني وإعادة بوابة الكروت", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        if (isLoading) ToolLoadingCard(Color(0xFF7C3AED), isDarkTheme)
        else servers.forEach { srv ->
            val sid = srv[".id"] ?: ""
            val disabled = srv["disabled"] == "true"
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(srv["name"] ?: "Hotspot", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                        Text("المنفذ: ${srv["interface"] ?: "-"} • ${if (disabled) "الوضع المجاني (معطل)" else "بوابة الكروت فعالة"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    Switch(
                        checked = !disabled,
                        onCheckedChange = { enableServer ->
                            val act = if (enableServer) "enable" else "disable"
                            viewModel.executeSpecialToolCommand(router, "/ip/hotspot/$act =.id=$sid") { loadServers() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BluetoothTtlFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var ttlRules by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    fun loadRules() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/firewall/mangle/print") { res ->
            isLoading = false
            if (res.isSuccess) {
                ttlRules = res.results.filter {
                    (it["action"] ?: "").contains("ttl", ignoreCase = true) ||
                        (it["comment"] ?: "").contains("ttl", ignoreCase = true) ||
                        (it["comment"] ?: "").contains("bluetooth", ignoreCase = true) ||
                        (it["new-ttl"] ?: "").isNotBlank()
                }
            }
        }
    }

    LaunchedEffect(router?.id) { loadRules() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "إيقاف مشاركة الإنترنت (بلوتوث / Hotspot TTL=1)",
            subtitle = "التحكم بقواعد Mangle لمنع إعادة بث الإنترنت من أجهزة المشتركين",
            icon = Icons.Default.BluetoothDisabled,
            accent = SysCrimson,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { loadRules() }
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Button(
                onClick = {
                    viewModel.toggleBluetoothSharingBlock(router, true)
                    loadRules()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("ttl_block_enable_btn")
            ) {
                Text("🛡️ تفعيل منع مشاركة الإنترنت (TTL=1)", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Button(
                onClick = {
                    viewModel.toggleBluetoothSharingBlock(router, false)
                    loadRules()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("ttl_block_disable_btn")
            ) {
                Text("🔓 إلغاء جميع قواعد حظر المشاركة", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        if (isLoading) ToolLoadingCard(SysCrimson, isDarkTheme)
        else if (ttlRules.isEmpty()) ToolEmptyCard("لا توجد قواعد TTL=1 مفعلة حالياً في Mangle.", isDarkTheme)
        else ttlRules.forEach { rule ->
            val id = rule[".id"] ?: ""
            val disabled = rule["disabled"] == "true"
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule["comment"] ?: "قاعدة TTL", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                        Text("Chain: ${rule["chain"] ?: "-"} • New TTL: ${rule["new-ttl"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    Row {
                        IconButton(
                            onClick = {
                                val act = if (disabled) "enable" else "disable"
                                viewModel.executeSpecialToolCommand(router, "/ip/firewall/mangle/$act =.id=$id") { loadRules() }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(if (disabled) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "تبديل", tint = SysAmber)
                        }
                        IconButton(
                            onClick = {
                                viewModel.executeSpecialToolCommand(router, "/ip/firewall/mangle/remove =.id=$id") { loadRules() }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = SysCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CpuResourcesFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var resource by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/system/resource/print") { res ->
            isLoading = false
            if (res.isSuccess) {
                resource = res.results.firstOrNull() ?: emptyMap()
                errorMsg = null
            } else {
                errorMsg = res.errorMessage
            }
        }
    }

    LaunchedEffect(router?.id) { load() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "مراقبة المعالج والذاكرة والتخزين",
            subtitle = "قراءة فورية لموارد النظام على الراوتر",
            icon = Icons.Default.Memory,
            accent = SysAmber,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        when {
            isLoading -> ToolLoadingCard(SysAmber, isDarkTheme)
            errorMsg != null -> ToolErrorCard(errorMsg!!, isDarkTheme) { load() }
            resource.isEmpty() -> ToolEmptyCard("لم يتم استلام بيانات الموارد.", isDarkTheme)
            else -> {
                val cpuLoad = (resource["cpu-load"]?.toIntOrNull() ?: 0).coerceIn(0, 100)
                val freeMem = resource["free-memory"]?.toLongOrNull() ?: 0L
                val totalMem = (resource["total-memory"]?.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                val memRatio = ((totalMem - freeMem).toFloat() / totalMem).coerceIn(0f, 1f)
                val freeHdd = resource["free-hdd-space"]?.toLongOrNull() ?: 0L
                val totalHdd = (resource["total-hdd-space"]?.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                val hddRatio = ((totalHdd - freeHdd).toFloat() / totalHdd).coerceIn(0f, 1f)

                ToolSectionCard(isDarkTheme = isDarkTheme) {
                    Text("استهلاك المعالج (CPU): $cpuLoad%", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                    LinearProgressIndicator(progress = { cpuLoad / 100f }, color = if (cpuLoad > 80) SysCrimson else SysAmber, modifier = Modifier.fillMaxWidth().height(8.dp))

                    Text("استهلاك الذاكرة (RAM): ${(memRatio * 100).toInt()}% (المتوفر ${formatBytesReadable(freeMem.toString())} / ${formatBytesReadable(totalMem.toString())})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                    LinearProgressIndicator(progress = { memRatio }, color = SysBrightBlue, modifier = Modifier.fillMaxWidth().height(8.dp))

                    Text("استهلاك التخزين: ${(hddRatio * 100).toInt()}% (المتوفر ${formatBytesReadable(freeHdd.toString())} / ${formatBytesReadable(totalHdd.toString())})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                    LinearProgressIndicator(progress = { hddRatio }, color = SysEmerald, modifier = Modifier.fillMaxWidth().height(8.dp))
                }

                ToolSectionCard(isDarkTheme = isDarkTheme) {
                    ToolKeyValueLine("الموديل (Board)", resource["board-name"] ?: "-", isDarkTheme)
                    ToolKeyValueLine("الإصدار (Version)", resource["version"] ?: "-", isDarkTheme)
                    ToolKeyValueLine("المعمارية (Arch)", resource["architecture-name"] ?: "-", isDarkTheme)
                    ToolKeyValueLine("المعالج (CPU)", "${resource["cpu"] ?: "-"} (${resource["cpu-count"] ?: "1"} Cores @ ${resource["cpu-frequency"] ?: "-"} MHz)", isDarkTheme)
                    ToolKeyValueLine("مدة التشغيل (Uptime)", resource["uptime"] ?: "-", isDarkTheme)
                }
            }
        }
    }
}

@Composable
private fun InterfacesMonitorFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var interfaces by remember { mutableStateOf<List<LiveInterfaceMetric>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var autoRefresh by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var editingIface by remember { mutableStateOf<LiveInterfaceMetric?>(null) }
    var editCommentText by remember { mutableStateOf("") }

    fun load(silent: Boolean = false) {
        if (!silent) isLoading = true
        viewModel.fetchInterfacesLiveRates(router, includeLiveMonitor = true) { list, err ->
            isLoading = false
            if (err == null) {
                interfaces = list
                errorMsg = null
            } else {
                errorMsg = err
            }
        }
    }

    LaunchedEffect(router?.id) { load() }

    LaunchedEffect(router?.id, autoRefresh) {
        if (autoRefresh) {
            while (true) {
                delay(3000L)
                load(silent = true)
            }
        }
    }

    val filtered = remember(interfaces, filterQuery) {
        if (filterQuery.isBlank()) interfaces
        else interfaces.filter {
            it.name.contains(filterQuery, true) ||
                it.type.contains(filterQuery, true) ||
                it.comment.contains(filterQuery, true)
        }
    }

    val totalRxBps = remember(interfaces) { interfaces.sumOf { it.rxBps } }
    val totalTxBps = remember(interfaces) { interfaces.sumOf { it.txBps } }
    val runningCount = remember(interfaces) { interfaces.count { it.isRunning && !it.isDisabled } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "مراقبة المرور والمنافذ الحية",
            subtitle = "المنافذ: ${interfaces.size} • متصل: $runningCount • تحديث فوري عبر API v6/v7",
            icon = Icons.Default.Traffic,
            accent = SysBrightBlue,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إجمالي السرعة الحالية للمنافذ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                    Text(
                        "↓ ${formatBpsReadable(totalRxBps)}   |   ↑ ${formatBpsReadable(totalTxBps)}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = SysBrightBlue
                    )
                }
                FilterChip(
                    selected = autoRefresh,
                    onClick = { autoRefresh = !autoRefresh },
                    label = { Text(if (autoRefresh) "حي (3ث)" else "تحديث يدوي", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (autoRefresh) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("بحث باسم المنفذ أو النوع أو الوصف...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        when {
            isLoading && interfaces.isEmpty() -> ToolLoadingCard(SysBrightBlue, isDarkTheme)
            errorMsg != null && interfaces.isEmpty() -> ToolErrorCard(errorMsg!!, isDarkTheme) { load() }
            filtered.isEmpty() -> ToolEmptyCard("لم يتم العثور على منافذ مطابقة.", isDarkTheme)
            else -> filtered.forEach { iface ->
                val statusColor = when {
                    iface.isDisabled -> SysCrimson
                    iface.isRunning -> SysEmerald
                    else -> SysAmber
                }
                val statusLabel = when {
                    iface.isDisabled -> "معطل"
                    iface.isRunning -> "متصل (Running)"
                    else -> "غير متصل"
                }
                ToolSectionCard(
                    isDarkTheme = isDarkTheme,
                    borderColor = if (iface.isDisabled) SysCrimson.copy(alpha = 0.4f) else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(iface.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                                ToolStatusBadge(statusLabel, statusColor)
                            }
                            Text(
                                "النوع: ${iface.type} • MTU: ${iface.mtu}${if (iface.macAddress.isNotBlank()) " • ${iface.macAddress}" else ""}",
                                fontSize = 11.sp,
                                color = toolSubtitleColor(isDarkTheme)
                            )
                            if (iface.comment.isNotBlank()) {
                                Text("الوصف: ${iface.comment}", fontSize = 11.sp, color = SysBrightBlue)
                            }
                        }
                        Switch(
                            checked = !iface.isDisabled,
                            onCheckedChange = { en ->
                                val act = if (en) "enable" else "disable"
                                viewModel.executeSpecialToolCommand(router, "/interface/$act =.id=${iface.id}") { load() }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SysEmerald.copy(alpha = 0.1f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("↓ تنزيل حي (RX)", fontSize = 10.sp, color = SysEmerald, fontWeight = FontWeight.Bold)
                                Text(formatBpsReadable(iface.rxBps), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = toolTitleColor(isDarkTheme))
                                Text("${iface.rxPps} pkt/s", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SysBrightBlue.copy(alpha = 0.1f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("↑ رفع حي (TX)", fontSize = 10.sp, color = SysBrightBlue, fontWeight = FontWeight.Bold)
                                Text(formatBpsReadable(iface.txBps), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = toolTitleColor(isDarkTheme))
                                Text("${iface.txPps} pkt/s", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                            }
                        }
                    }

                    ToolKeyValueLine("إجمالي التنزيل (RX)", formatBytesReadable(iface.rxBytes.toString()), isDarkTheme, mono = true)
                    ToolKeyValueLine("إجمالي الرفع (TX)", formatBytesReadable(iface.txBytes.toString()), isDarkTheme, mono = true)
                    ToolKeyValueLine("حالات الانقطاع (Link Downs)", iface.linkDowns.toString(), isDarkTheme, mono = true)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.executeSpecialToolCommand(router, "/interface/reset-counters =numbers=${iface.name}") { res ->
                                    viewModel.snackbarMessage.value = if (res.isSuccess) "تم تصفير عدادات ${iface.name} ✓" else "⚠️ ${res.errorMessage}"
                                    load()
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تصفير العداد", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                editingIface = iface
                                editCommentText = iface.comment
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تعديل الوصف", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    editingIface?.let { iface ->
        AlertDialog(
            onDismissRequest = { editingIface = null },
            containerColor = toolCardBg(isDarkTheme),
            title = { Text("وصف المنفذ: ${iface.name}", fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme)) },
            text = {
                OutlinedTextField(
                    value = editCommentText,
                    onValueChange = { editCommentText = it },
                    label = { Text("التعليق / الوصف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.executeSpecialToolCommand(router, "/interface/set =.id=${iface.id} =comment=${editCommentText.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم تحديث وصف المنفذ ✓" else "⚠️ ${res.errorMessage}"
                            editingIface = null
                            load()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue)
                ) {
                    Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingIface = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun RouterBoardFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var boardInfo by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/system/routerboard/print") { res ->
            isLoading = false
            if (res.isSuccess) boardInfo = res.results.firstOrNull() ?: emptyMap()
        }
    }

    LaunchedEffect(router?.id) { load() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "معلومات عتاد RouterBOARD",
            subtitle = "الرقم التسلسلي، الموديل، وتحديث البوت لودر",
            icon = Icons.Default.DeveloperBoard,
            accent = SysDeepBlue,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )
        if (isLoading) ToolLoadingCard(SysDeepBlue, isDarkTheme)
        else if (boardInfo.isEmpty()) ToolEmptyCard("لا تتوفر بيانات RouterBOARD (قد يكون النظام CHR / x86).", isDarkTheme)
        else {
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                boardInfo.entries.filter { it.key != ".id" && it.value.isNotBlank() }.forEach { (k, v) ->
                    ToolKeyValueLine(k, v, isDarkTheme, mono = true)
                }
                Button(
                    onClick = {
                        viewModel.executeSpecialToolCommand(router, "/system/routerboard/upgrade") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم إرسال أمر ترقية الفيرموير (يتطلب إعادة تشغيل) ✓" else "⚠️ ${res.errorMessage}"
                            load()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("تحديث RouterBOOT Firmware", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ActiveConnectionsFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var activeHotspot by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/hotspot/active/print") { res ->
            isLoading = false
            if (res.isSuccess) activeHotspot = res.results
        }
    }

    LaunchedEffect(router?.id) { load() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "الاتصالات والجلسات النشطة",
            subtitle = "متصلو الهوتسبوت النشطون حالياً: ${activeHotspot.size}",
            icon = Icons.Default.Link,
            accent = Color(0xFF7C3AED),
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        if (isLoading) ToolLoadingCard(Color(0xFF7C3AED), isDarkTheme)
        else if (activeHotspot.isEmpty()) ToolEmptyCard("لا توجد جلسات هوتسبوت نشطة حالياً.", isDarkTheme)
        else activeHotspot.forEach { sess ->
            val sid = sess[".id"] ?: ""
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sess["user"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                        Text("IP: ${sess["address"] ?: "-"} • MAC: ${sess["mac-address"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                        Text("المدة: ${sess["uptime"] ?: "-"} • ↓ ${formatBytesReadable(sess["bytes-in"])} ↑ ${formatBytesReadable(sess["bytes-out"])}", fontSize = 11.sp, color = SysBrightBlue)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.executeSpecialToolCommand(router, "/ip/hotspot/active/remove =.id=$sid") { load() }
                        },
                        border = BorderStroke(1.dp, SysCrimson),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("فصل", color = SysCrimson, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemHealthFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "صحة الراوتر والحرارة والجهد",
        subtitle = "قراءة مستشعرات الحرارة والفولتية والمراوح",
        icon = Icons.Default.HealthAndSafety,
        accent = Color(0xFF0F766E),
        printCommand = "/system/health/print",
        isDarkTheme = isDarkTheme
    )
}

@Composable
private fun SystemUsersFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var name by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("full") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "مستخدمو وصلاحيات النظام",
        subtitle = "إدارة مدراء الراوتر ومجموعات الصلاحيات",
        icon = Icons.Default.ManageAccounts,
        accent = SysBrightBlue,
        printCommand = "/user/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/user",
        removeBasePath = "/user"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("إضافة مستخدم نظام جديد", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysBrightBlue)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المستخدم", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("كلمة المرور", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("full", "write", "read").forEach { g ->
                    FilterChip(selected = group == g, onClick = { group = g }, label = { Text(g, fontSize = 11.sp) })
                }
            }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/user/add =name=${name.trim()} =password=${pass.trim()} =group=$group") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة المستخدم [${name.trim()}] ✓" else "⚠️ ${res.errorMessage}"
                            name = ""
                            pass = ""
                            onRefresh()
                        }
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة مدير للراوتر", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun BackupAndPowerFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    val isEnablingCloud by viewModel.isEnablingCloud.collectAsState()
    val cloudResult by viewModel.cloudOperationResult.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var backupName by remember {
        mutableStateOf("ABOTALAL_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH).format(Date())}")
    }
    var backups by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var confirmReboot by remember { mutableStateOf(false) }
    var confirmShutdown by remember { mutableStateOf(false) }

    fun loadBackups() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/file/print") { res ->
            isLoading = false
            if (res.isSuccess) {
                backups = res.results.filter {
                    val n = it["name"] ?: ""
                    n.endsWith(".backup", ignoreCase = true) || n.endsWith(".rsc", ignoreCase = true)
                }
            }
        }
    }

    LaunchedEffect(router?.id) { loadBackups() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "النسخ الاحتياطي والطاقة والسحابة",
            subtitle = "إنشاء وإدارة النسخ الاحتياطية، Cloud DDNS، وإعادة التشغيل",
            icon = Icons.Default.CloudUpload,
            accent = SysDeepBlue,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { loadBackups() }
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("إنشاء نسخة احتياطية جديدة على الراوتر", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysEmerald)
            OutlinedTextField(
                value = backupName,
                onValueChange = { backupName = it },
                label = { Text("اسم ملف النسخة الاحتياطية") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        router?.let {
                            viewModel.backupRouter(it, backupName.trim().ifBlank { "ABOTALAL_Backup" })
                            loadBackups()
                        }
                    },
                    enabled = router != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("حفظ Backup", fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                    onClick = {
                        viewModel.executeSpecialToolCommand(router, "/export =file=${backupName.trim().ifBlank { "ABOTALAL_Export" }}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم تصدير ملف السكربت (.rsc) ✓" else "⚠️ ${res.errorMessage}"
                            loadBackups()
                        }
                    },
                    enabled = router != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("تصدير .rsc", fontWeight = FontWeight.Bold)
                }
            }
        }

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("سحابة MikroTik Cloud DDNS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysBrightBlue)
            if (!router?.cloudDdnsName.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(router!!.cloudDdnsName))
                        viewModel.snackbarMessage.value = "تم نسخ عنوان الكلاود إلى الحافظة"
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(router!!.cloudDdnsName, fontSize = 12.sp)
                }
            }
            Button(
                onClick = { router?.let { viewModel.enableCloudDdns(it) } },
                enabled = !isEnablingCloud && router != null,
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (isEnablingCloud) "جاري تفعيل الكلاود..." else "تفعيل وتحديث Cloud DDNS", fontWeight = FontWeight.Bold, color = Color.White)
            }
            cloudResult?.let { Text(it, fontSize = 11.sp, color = SysEmerald, fontWeight = FontWeight.SemiBold) }
        }

        ToolSectionCard(isDarkTheme = isDarkTheme, borderColor = SysCrimson.copy(alpha = 0.45f)) {
            Text("إدارة طاقة الراوتر", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysCrimson)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { confirmReboot = true },
                    enabled = router != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SysAmber),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("إعادة تشغيل", fontWeight = FontWeight.Bold, color = Color.White)
                }
                Button(
                    onClick = { confirmShutdown = true },
                    enabled = router != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SysCrimson),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("إيقاف التشغيل", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        if (backups.isNotEmpty()) {
            Text("النسخ الاحتياطية المحفوظة على الراوتر (${backups.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
            backups.forEach { file ->
                val fid = file[".id"] ?: ""
                ToolSectionCard(isDarkTheme = isDarkTheme) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file["name"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                            Text("${formatBytesReadable(file["size"])} • ${file["creation-time"] ?: ""}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                        }
                        IconButton(
                            onClick = { viewModel.executeSpecialToolCommand(router, "/file/remove =.id=$fid") { loadBackups() } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الملف", tint = SysCrimson)
                        }
                    }
                }
            }
        }
    }

    if (confirmReboot && router != null) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            title = { Text("إعادة تشغيل [${router.name}]") },
            text = { Text("هل تريد إرسال أمر إعادة التشغيل الفوري إلى الراوتر؟") },
            confirmButton = {
                Button(onClick = { viewModel.rebootRouter(router); confirmReboot = false }, colors = ButtonDefaults.buttonColors(containerColor = SysCrimson)) {
                    Text("تأكيد", color = Color.White)
                }
            },
            dismissButton = { OutlinedButton(onClick = { confirmReboot = false }) { Text("إلغاء") } }
        )
    }

    if (confirmShutdown && router != null) {
        AlertDialog(
            onDismissRequest = { confirmShutdown = false },
            title = { Text("⚠️ إيقاف تشغيل [${router.name}]") },
            text = { Text("سيؤدي هذا إلى إيقاف تشغيل الراوتر بالكامل (/system/shutdown).") },
            confirmButton = {
                Button(onClick = { viewModel.shutdownRouter(router); confirmShutdown = false }, colors = ButtonDefaults.buttonColors(containerColor = SysCrimson)) {
                    Text("إيقاف الآن", color = Color.White)
                }
            },
            dismissButton = { OutlinedButton(onClick = { confirmShutdown = false }) { Text("إلغاء") } }
        )
    }
}
