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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.mikrotik.UmDiagnosticSnapshot
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald

@Composable
fun UserManagerProSetupFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    var snapshot by remember { mutableStateOf<UmDiagnosticSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isBusyAction by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) } // 0=فحص وتنصيب, 1=تهيئة وربط, 2=مدراء وسرعات, 3=قاعدة البيانات

    // Tab 0 Install State
    var customNpkUrl by remember { mutableStateOf("") }

    // Tab 1 Setup State
    var nasName by remember { mutableStateOf("ABOTALAL_LOCAL_NAS") }
    var sharedSecret by remember { mutableStateOf("abotalal123") }
    var enablePppRadius by remember { mutableStateOf(true) }
    var dbPathInput by remember { mutableStateOf("") }
    var showAddUmRouterDialog by remember { mutableStateOf(false) }

    // Tab 2 Dialogs State
    var showAddManagerDialog by remember { mutableStateOf(false) }
    var showAddLimitDialog by remember { mutableStateOf(false) }

    // Tab 3 Database State
    var backupNameInput by remember { mutableStateOf("um_backup") }

    fun load() {
        isLoading = true
        viewModel.inspectUserManagerEnv(router) { res ->
            isLoading = false
            snapshot = res
            if (res.isSuccess && customNpkUrl.isBlank() && res.routerOsVersion.isNotBlank() && res.architecture.isNotBlank()) {
                val verClean = res.routerOsVersion.substringBefore(" ").trim()
                val archClean = res.architecture.trim()
                customNpkUrl = "https://download.mikrotik.com/routeros/$verClean/user-manager-$verClean-$archClean.npk"
            }
            if (res.isSuccess && dbPathInput.isBlank()) {
                dbPathInput = res.dbInfo["db-path"] ?: ""
            }
        }
    }

    LaunchedEffect(router?.id) { load() }

    val accent = Color(0xFF0F766E)
    val snap = snapshot
    val isV7 = (snap?.majorVersion ?: 6) >= 7
    val umPrefix = if (isV7) "/user-manager" else "/tool/user-manager"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "تثبيت وتهيئة اليوزرمانجر الشامل",
            subtitle = snap?.let {
                "RouterOS ${it.routerOsVersion.ifBlank { "v${it.majorVersion}" }} (${it.architecture.ifBlank { it.boardName }}) • v6 & v7"
            } ?: "فحص، تنصيب، إعداد RADIUS، وإدارة قاعدة البيانات من الصفر",
            icon = Icons.Default.AdminPanelSettings,
            accent = accent,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading || isBusyAction,
            onRefresh = { load() }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                0 to "الفحص والتنصيب",
                1 to "التهيئة والربط",
                2 to if (isV7) "المجموعات والسرعات" else "المدراء والسرعات",
                3 to "قاعدة البيانات"
            ).forEach { (idx, lbl) ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(lbl, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when {
            isLoading && snap == null -> ToolLoadingCard(accent, isDarkTheme, "جاري فحص حزمة وقاعدة اليوزرمانجر على الراوتر...")
            snap == null || !snap.isSuccess -> ToolErrorCard(snap?.errorMessage ?: "تعذر الاتصال بالراوتر", isDarkTheme) { load() }
            else -> {
                when (selectedTab) {
                    0 -> UmInstallInspectTab(
                        snap = snap,
                        isV7 = isV7,
                        customNpkUrl = customNpkUrl,
                        onUrlChange = { customNpkUrl = it },
                        isDarkTheme = isDarkTheme,
                        isBusy = isBusyAction,
                        onTogglePackage = { enable ->
                            if (snap.packageId.isNotBlank()) {
                                isBusyAction = true
                                val act = if (enable) "enable" else "disable"
                                viewModel.executeSpecialToolCommand(router, "/system/package/$act =.id=${snap.packageId}") { res ->
                                    isBusyAction = false
                                    viewModel.snackbarMessage.value = if (res.isSuccess) {
                                        "تم إرسال أمر ${if (enable) "تفعيل" else "تعطيل"} الحزمة (أعد تشغيل الراوتر للتطبيق) ✓"
                                    } else "⚠️ ${res.errorMessage}"
                                    load()
                                }
                            }
                        },
                        onFetchNpk = { url ->
                            isBusyAction = true
                            val dst = url.substringAfterLast("/").ifBlank { "user-manager.npk" }
                            viewModel.executeSpecialToolCommand(router, "/tool/fetch =url=${url.trim()} =dst-path=$dst") { res ->
                                isBusyAction = false
                                viewModel.snackbarMessage.value = if (res.isSuccess) {
                                    "تم تحميل الحزمة [$dst] على الراوتر — أعد التشغيل الآن للتثبيت ✓"
                                } else "⚠️ تعذر التحميل: ${res.errorMessage}"
                                load()
                            }
                        },
                        onDeleteFile = { fid ->
                            isBusyAction = true
                            viewModel.executeSpecialToolCommand(router, "/file/remove =.id=$fid") {
                                isBusyAction = false
                                load()
                            }
                        },
                        onRebootRouter = {
                            viewModel.executeSpecialToolCommand(router, "/system/reboot") { res ->
                                viewModel.snackbarMessage.value = if (res.isSuccess) "تم إرسال أمر إعادة تشغيل الراوتر ⚡" else "⚠️ ${res.errorMessage}"
                            }
                        }
                    )

                    1 -> UmSetupAndRadiusTab(
                        snap = snap,
                        isV7 = isV7,
                        umPrefix = umPrefix,
                        nasName = nasName,
                        onNasNameChange = { nasName = it },
                        sharedSecret = sharedSecret,
                        onSecretChange = { sharedSecret = it },
                        enablePppRadius = enablePppRadius,
                        onEnablePppChange = { enablePppRadius = it },
                        dbPath = dbPathInput,
                        onDbPathChange = { dbPathInput = it },
                        isDarkTheme = isDarkTheme,
                        isBusy = isBusyAction,
                        onAutoConfigure = {
                            isBusyAction = true
                            viewModel.autoConfigureUserManager(router, sharedSecret, nasName, enablePppRadius, dbPathInput) { res ->
                                isBusyAction = false
                                viewModel.snackbarMessage.value = if (res.isSuccess) {
                                    "تم تجهيز اليوزرمانجر و RADIUS بنجاح ✓"
                                } else "⚠️ ${res.errorMessage}"
                                load()
                            }
                        },
                        onToggleV7Service = { en ->
                            isBusyAction = true
                            val flag = if (en) "yes" else "no"
                            viewModel.executeSpecialToolCommand(router, "/user-manager/set =enabled=$flag =use-profiles=yes") { res ->
                                isBusyAction = false
                                viewModel.snackbarMessage.value = if (res.isSuccess) "تم تحديث حالة خدمة اليوزرمانجر ✓" else "⚠️ ${res.errorMessage}"
                                load()
                            }
                        },
                        onAddUmRouterClick = { showAddUmRouterDialog = true },
                        onDeleteUmRouter = { rid ->
                            viewModel.executeSpecialToolCommand(router, "$umPrefix/router/remove =.id=$rid") { load() }
                        },
                        onDeleteRadius = { radId ->
                            viewModel.executeSpecialToolCommand(router, "/radius/remove =.id=$radId") { load() }
                        },
                        onToggleHotspotRadius = { profId, enable ->
                            viewModel.executeSpecialToolCommand(router, "/ip/hotspot/profile/set =.id=$profId =use-radius=${if (enable) "yes" else "no"}") { load() }
                        }
                    )

                    2 -> UmManagersAndLimitsTab(
                        snap = snap,
                        isV7 = isV7,
                        umPrefix = umPrefix,
                        isDarkTheme = isDarkTheme,
                        onAddManagerClick = { showAddManagerDialog = true },
                        onDeleteManager = { mid ->
                            val path = if (isV7) "/user-manager/user/group/remove" else "/tool/user-manager/customer/remove"
                            viewModel.executeSpecialToolCommand(router, "$path =.id=$mid") { load() }
                        },
                        onAddLimitClick = { showAddLimitDialog = true },
                        onDeleteLimit = { lid ->
                            viewModel.executeSpecialToolCommand(router, "$umPrefix/limitation/remove =.id=$lid") { load() }
                        },
                        onDeleteProfile = { pid ->
                            viewModel.executeSpecialToolCommand(router, "$umPrefix/profile/remove =.id=$pid") { load() }
                        }
                    )

                    3 -> UmDatabaseTab(
                        snap = snap,
                        isV7 = isV7,
                        umPrefix = umPrefix,
                        backupNameInput = backupNameInput,
                        onBackupNameChange = { backupNameInput = it },
                        dbPathInput = dbPathInput,
                        onDbPathChange = { dbPathInput = it },
                        isDarkTheme = isDarkTheme,
                        isBusy = isBusyAction,
                        onRunCommand = { cmd, msg ->
                            isBusyAction = true
                            viewModel.executeSpecialToolCommand(router, cmd) { res ->
                                isBusyAction = false
                                viewModel.snackbarMessage.value = if (res.isSuccess) "$msg ✓" else "⚠️ ${res.errorMessage}"
                                load()
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddUmRouterDialog) {
        var rName by remember { mutableStateOf("NAS_Router") }
        var rAddr by remember { mutableStateOf("127.0.0.1") }
        var rSecret by remember { mutableStateOf(sharedSecret) }
        val custDefault = snap?.customersOrGroups?.firstOrNull()?.get("login") ?: "admin"
        AlertDialog(
            onDismissRequest = { showAddUmRouterDialog = false },
            containerColor = toolCardBg(isDarkTheme),
            title = { Text("إضافة راوتر UM جديد", fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rName, onValueChange = { rName = it }, label = { Text("الاسم") }, singleLine = true)
                    OutlinedTextField(value = rAddr, onValueChange = { rAddr = it }, label = { Text("عنوان IP") }, singleLine = true)
                    OutlinedTextField(value = rSecret, onValueChange = { rSecret = it }, label = { Text("Shared Secret") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cmd = if (isV7) {
                            "/user-manager/router/add =name=${rName.trim()} =address=${rAddr.trim()} =shared-secret=${rSecret.trim()} =coa-port=3799"
                        } else {
                            "/tool/user-manager/router/add =customer=$custDefault =name=${rName.trim()} =ip-address=${rAddr.trim()} =shared-secret=${rSecret.trim()} =use-coa=yes =coa-port=3799"
                        }
                        viewModel.executeSpecialToolCommand(router, cmd) { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة الراوتر في اليوزرمانجر ✓" else "⚠️ ${res.errorMessage}"
                            showAddUmRouterDialog = false
                            load()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) { Text("إضافة", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddUmRouterDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddManagerDialog) {
        var mName by remember { mutableStateOf("") }
        var mPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddManagerDialog = false },
            containerColor = toolCardBg(isDarkTheme),
            title = { Text(if (isV7) "إضافة مجموعة مستخدمين (v7)" else "إضافة مدير يوزرمانجر (Customer v6)", fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mName, onValueChange = { mName = it }, label = { Text(if (isV7) "اسم المجموعة" else "اسم الدخول (Login)") }, singleLine = true)
                    if (!isV7) {
                        OutlinedTextField(value = mPass, onValueChange = { mPass = it }, label = { Text("كلمة المرور") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (mName.isNotBlank()) {
                            val cmd = if (isV7) {
                                "/user-manager/user/group/add =name=${mName.trim()}"
                            } else {
                                "/tool/user-manager/customer/add =login=${mName.trim()} =password=${mPass.trim().ifBlank { "123456" }} =permissions=owner"
                            }
                            viewModel.executeSpecialToolCommand(router, cmd) { res ->
                                viewModel.snackbarMessage.value = if (res.isSuccess) "تمت الإضافة بنجاح ✓" else "⚠️ ${res.errorMessage}"
                                showAddManagerDialog = false
                                load()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) { Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddManagerDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddLimitDialog) {
        var lName by remember { mutableStateOf("") }
        var lRx by remember { mutableStateOf("2M") }
        var lTx by remember { mutableStateOf("4M") }
        var lUptime by remember { mutableStateOf("0s") }
        var lTransfer by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddLimitDialog = false },
            containerColor = toolCardBg(isDarkTheme),
            title = { Text("إضافة قيد سرعة واستهلاك (Limitation)", fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lName, onValueChange = { lName = it }, label = { Text("اسم القيد *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = lRx, onValueChange = { lRx = it }, label = { Text("رفع RX") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = lTx, onValueChange = { lTx = it }, label = { Text("تنزيل TX") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = lUptime, onValueChange = { lUptime = it }, label = { Text("الوقت") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = lTransfer, onValueChange = { lTransfer = it }, label = { Text("البيانات") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (lName.isNotBlank()) {
                            val parts = mutableListOf("$umPrefix/limitation/add", "=name=${lName.trim()}")
                            if (lRx.isNotBlank()) parts.add("=rate-limit-rx=${lRx.trim()}")
                            if (lTx.isNotBlank()) parts.add("=rate-limit-tx=${lTx.trim()}")
                            if (lUptime.isNotBlank() && lUptime != "0s") parts.add("=uptime-limit=${lUptime.trim()}")
                            if (lTransfer.isNotBlank() && lTransfer != "0") parts.add("=transfer-limit=${lTransfer.trim()}")
                            viewModel.executeSpecialToolCommand(router, parts.joinToString(" ")) { res ->
                                viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة القيد ✓" else "⚠️ ${res.errorMessage}"
                                showAddLimitDialog = false
                                load()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) { Text("حفظ", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddLimitDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun UmInstallInspectTab(
    snap: UmDiagnosticSnapshot,
    isV7: Boolean,
    customNpkUrl: String,
    onUrlChange: (String) -> Unit,
    isDarkTheme: Boolean,
    isBusy: Boolean,
    onTogglePackage: (Boolean) -> Unit,
    onFetchNpk: (String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onRebootRouter: () -> Unit
) {
    val accent = Color(0xFF0F766E)
    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text("نتيجة الفحص والاكتشاف التلقائي للراوتر", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accent)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ToolStatusBadge(
                label = if (!snap.packageFound) "الحزمة غير مثبتة" else if (snap.packageEnabled) "الحزمة مفعلة ✓" else "الحزمة معطلة",
                color = if (snap.packageEnabled) SysEmerald else if (snap.packageFound) SysAmber else SysCrimson
            )
            ToolStatusBadge(
                label = if (snap.serviceOperational) "الخدمة تستجيب ✓" else "الخدمة غير جاهزة",
                color = if (snap.serviceOperational) SysEmerald else SysCrimson
            )
        }
        ToolKeyValueLine("إصدار النظام (RouterOS)", snap.routerOsVersion, isDarkTheme, mono = true)
        ToolKeyValueLine("المعمارية / اللوحة", "${snap.architecture} • ${snap.boardName}", isDarkTheme, mono = true)
        ToolKeyValueLine("المساحة الحرة بالتخزين", "${formatBytesReadable(snap.freeHddBytes.toString())} / ${formatBytesReadable(snap.totalHddBytes.toString())}", isDarkTheme, mono = true)
        ToolKeyValueLine("مسار API المستخدم", if (isV7) "/user-manager (RouterOS v7)" else "/tool/user-manager (RouterOS v6)", isDarkTheme, mono = true)
        ToolKeyValueLine("عدد الكروت / الباقات", "${snap.usersCount} كرت • ${snap.profiles.size} باقة • ${snap.activeSessionsCount} جلسة", isDarkTheme)

        if (snap.packageFound) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onTogglePackage(!snap.packageEnabled) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = if (snap.packageEnabled) SysAmber else SysEmerald),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (snap.packageEnabled) "تعطيل الحزمة" else "تفعيل الحزمة", fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                    onClick = onRebootRouter,
                    border = BorderStroke(1.dp, SysCrimson.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("إعادة تشغيل الراوتر", color = SysCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text("تنزيل وتنصيب حزمة User Manager (.npk)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysBrightBlue)
        Text(
            if (isV7) "في RouterOS v7 تأتي حزمة user-manager بشكل مستقل (npk). يمكنك تنزيلها مباشرة للراوتر ثم إعادة التشغيل."
            else "في RouterOS v6 تأكد من وجود حزمة user-manager أو حمل حزمة extra-packages الموافقة للمعمارية [${snap.architecture}].",
            fontSize = 11.sp,
            color = toolSubtitleColor(isDarkTheme)
        )
        OutlinedTextField(
            value = customNpkUrl,
            onValueChange = onUrlChange,
            label = { Text("رابط حزمة user-manager (.npk)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { if (customNpkUrl.isNotBlank()) onFetchNpk(customNpkUrl) },
                enabled = !isBusy && customNpkUrl.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("جلب للراوتر (Fetch)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onRebootRouter,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("تثبيت بالريبوت", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }

    if (snap.npkFilesOnRouter.isNotEmpty()) {
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("ملفات الحزم الموجودة على الراوتر (${snap.npkFilesOnRouter.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
            snap.npkFilesOnRouter.forEach { file ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file["name"] ?: "-", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                        Text("الحجم: ${formatBytesReadable(file["size"])}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    file[".id"]?.let { fid ->
                        IconButton(onClick = { onDeleteFile(fid) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الملف", tint = SysCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UmSetupAndRadiusTab(
    snap: UmDiagnosticSnapshot,
    isV7: Boolean,
    umPrefix: String,
    nasName: String,
    onNasNameChange: (String) -> Unit,
    sharedSecret: String,
    onSecretChange: (String) -> Unit,
    enablePppRadius: Boolean,
    onEnablePppChange: (Boolean) -> Unit,
    dbPath: String,
    onDbPathChange: (String) -> Unit,
    isDarkTheme: Boolean,
    isBusy: Boolean,
    onAutoConfigure: () -> Unit,
    onToggleV7Service: (Boolean) -> Unit,
    onAddUmRouterClick: () -> Unit,
    onDeleteUmRouter: (String) -> Unit,
    onDeleteRadius: (String) -> Unit,
    onToggleHotspotRadius: (String, Boolean) -> Unit
) {
    val accent = Color(0xFF0F766E)
    ToolSectionCard(isDarkTheme = isDarkTheme, borderColor = accent.copy(alpha = 0.5f)) {
        Text("التجهيز الشامل من الصفر بضغطة واحدة ⚡", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accent)
        Text(
            "يقوم بتفعيل الخدمة، إضافة راوتر NAS محلي، إعداد خادم RADIUS و CoA (3799)، وتفعيل Use RADIUS في بروفايلات الهوتسبوت والـ PPP.",
            fontSize = 11.sp,
            color = toolSubtitleColor(isDarkTheme)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = nasName, onValueChange = onNasNameChange, label = { Text("اسم NAS") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = sharedSecret, onValueChange = onSecretChange, label = { Text("Shared Secret") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        if (isV7) {
            OutlinedTextField(value = dbPath, onValueChange = onDbPathChange, label = { Text("مسار القاعدة db-path (اختياري مثل usb1/um5)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = enablePppRadius, onCheckedChange = onEnablePppChange)
            Text("ربط PPPoE / PPP AAA بالـ RADIUS أيضاً", fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
        }
        Button(
            onClick = onAutoConfigure,
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = accent),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("um_pro_auto_setup_btn")
        ) {
            if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            else Text("تجهيز وتشغيل اليوزرمانجر بالكامل الآن ✓", fontWeight = FontWeight.Bold, color = Color.White)
        }
    }

    if (isV7 && snap.serviceOperational) {
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("حالة تشغيل خدمة اليوزرمانجر v7", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                    Text("Use Profiles: ${if (snap.v7UseProfiles) "مفعل" else "معطل"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                }
                Switch(checked = snap.serviceEnabledFlag, onCheckedChange = onToggleV7Service)
            }
        }
    }

    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("راوترات اليوزرمانجر (${snap.umRouters.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
            TextButton(onClick = onAddUmRouterClick) { Text("+ إضافة راوتر") }
        }
        if (snap.umRouters.isEmpty()) {
            Text("لا يوجد راوترات مضافة في اليوزرمانجر بعد.", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
        } else {
            snap.umRouters.forEach { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r["name"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                        Text("IP: ${r["address"] ?: r["ip-address"] ?: "-"} • CoA: ${r["coa-port"] ?: "3799"}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    r[".id"]?.let { id ->
                        IconButton(onClick = { onDeleteUmRouter(id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف راوتر UM", tint = SysCrimson)
                        }
                    }
                }
            }
        }
    }

    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text("عملاء RADIUS (${snap.radiusEntries.size}) • CoA Incoming: ${snap.radiusIncoming["accept"] ?: "no"}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
        snap.radiusEntries.forEach { rad ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Address: ${rad["address"] ?: "-"}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                    Text("Services: ${rad["service"] ?: "-"}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                }
                rad[".id"]?.let { id ->
                    IconButton(onClick = { onDeleteRadius(id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف RADIUS", tint = SysCrimson)
                    }
                }
            }
        }
        HorizontalDivider()
        Text("ربط سيرفرات الهوتسبوت بـ RADIUS:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
        snap.hotspotProfiles.forEach { hp ->
            val useRad = hp["use-radius"] == "true" || hp["use-radius"] == "yes"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(hp["name"] ?: "default", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = toolTitleColor(isDarkTheme))
                Switch(checked = useRad, onCheckedChange = { en -> hp[".id"]?.let { id -> onToggleHotspotRadius(id, en) } })
            }
        }
    }
}

@Composable
private fun UmManagersAndLimitsTab(
    snap: UmDiagnosticSnapshot,
    isV7: Boolean,
    umPrefix: String,
    isDarkTheme: Boolean,
    onAddManagerClick: () -> Unit,
    onDeleteManager: (String) -> Unit,
    onAddLimitClick: () -> Unit,
    onDeleteLimit: (String) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (isV7) "مجموعات المستخدمين (${snap.customersOrGroups.size})" else "مدراء اليوزرمانجر Customers (${snap.customersOrGroups.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
            TextButton(onClick = onAddManagerClick) { Text("+ إضافة") }
        }
        snap.customersOrGroups.forEach { item ->
            val title = item["name"] ?: item["login"] ?: item["username"] ?: "-"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                    Text(if (isV7) "Auth: ${item["outer-auths"] ?: "default"}" else "صلاحيات: ${item["permissions"] ?: "owner"}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                }
                item[".id"]?.let { id ->
                    IconButton(onClick = { onDeleteManager(id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = SysCrimson)
                    }
                }
            }
        }
    }

    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("قيود السرعة والاستهلاك Limitations (${snap.limitations.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
            TextButton(onClick = onAddLimitClick) { Text("+ قيد جديد") }
        }
        if (snap.limitations.isEmpty()) {
            Text("لا توجد قيود مسجلة حالياً.", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
        } else {
            snap.limitations.forEach { lim ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lim["name"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                        Text(
                            "RX/TX: ${lim["rate-limit-rx"] ?: "-"}/${lim["rate-limit-tx"] ?: "-"} • الوقت: ${lim["uptime-limit"] ?: "مفتوح"}",
                            fontSize = 10.sp,
                            color = toolSubtitleColor(isDarkTheme)
                        )
                    }
                    lim[".id"]?.let { id ->
                        IconButton(onClick = { onDeleteLimit(id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف القيد", tint = SysCrimson)
                        }
                    }
                }
            }
        }
    }

    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text("الباقات المعرفة في اليوزرمانجر (${snap.profiles.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
        snap.profiles.forEach { p ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(p["name"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                    Text("الصلاحية: ${p["validity"] ?: "-"} • السعر: ${p["price"] ?: "0"}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                }
                p[".id"]?.let { id ->
                    IconButton(onClick = { onDeleteProfile(id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف الباقة", tint = SysCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun UmDatabaseTab(
    snap: UmDiagnosticSnapshot,
    isV7: Boolean,
    umPrefix: String,
    backupNameInput: String,
    onBackupNameChange: (String) -> Unit,
    dbPathInput: String,
    onDbPathChange: (String) -> Unit,
    isDarkTheme: Boolean,
    isBusy: Boolean,
    onRunCommand: (command: String, successMsg: String) -> Unit
) {
    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text("معلومات وصيانة قاعدة بيانات اليوزرمانجر", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SysBrightBlue)
        ToolKeyValueLine("عدد المستخدمين (الكروت)", snap.usersCount.toString(), isDarkTheme, mono = true)
        ToolKeyValueLine("الجلسات النشطة حالياً", snap.activeSessionsCount.toString(), isDarkTheme, mono = true)
        snap.dbInfo.entries.filter { it.key != ".id" && it.value.isNotBlank() }.forEach { (k, v) ->
            ToolKeyValueLine(k, v, isDarkTheme, mono = true)
        }
        if (isV7) {
            OutlinedTextField(value = dbPathInput, onValueChange = onDbPathChange, label = { Text("مسار قاعدة البيانات db-path") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { if (dbPathInput.isNotBlank()) onRunCommand("/user-manager/database/set =db-path=${dbPathInput.trim()}", "تم تحديث مسار قاعدة البيانات") },
                enabled = !isBusy && dbPathInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("تعيين مسار قاعدة البيانات", color = Color.White, fontWeight = FontWeight.Bold) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onRunCommand("$umPrefix/database/clear-log", "تم تنظيف سجل قاعدة البيانات") },
                enabled = !isBusy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("تنظيف السجل", fontSize = 11.sp, fontWeight = FontWeight.Bold) }

            OutlinedButton(
                onClick = {
                    val cmd = if (isV7) "/user-manager/session/remove =.id=*" else "/tool/user-manager/database/rebuild"
                    onRunCommand(cmd, if (isV7) "تم إرسال أمر تنظيف الجلسات" else "تم إرسال أمر إعادة بناء القاعدة")
                },
                enabled = !isBusy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text(if (isV7) "تنظيف الجلسات" else "إصلاح وبناء القاعدة", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
    }

    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text("نسخ احتياطي واستعادة قاعدة اليوزرمانجر", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysEmerald)
        OutlinedTextField(value = backupNameInput, onValueChange = onBackupNameChange, label = { Text("اسم ملف النسخة (.umb)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                val clean = backupNameInput.trim().ifBlank { "um_backup" }
                onRunCommand("$umPrefix/database/save =name=$clean", "تم حفظ نسخة قاعدة اليوزرمانجر [$clean]")
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.Backup, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("حفظ نسخة قاعدة البيانات الآن", color = Color.White, fontWeight = FontWeight.Bold)
        }

        if (snap.backupFiles.isNotEmpty()) {
            HorizontalDivider()
            Text("ملفات النسخ الموجودة (${snap.backupFiles.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
            snap.backupFiles.forEach { bf ->
                val fName = bf["name"] ?: ""
                val fid = bf[".id"] ?: ""
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fName, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                        Text(formatBytesReadable(bf["size"]), fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    Row {
                        if (fName.endsWith(".umb", true)) {
                            TextButton(onClick = { onRunCommand("$umPrefix/database/load =name=$fName", "تمت استعادة قاعدة اليوزرمانجر من [$fName]") }) {
                                Text("استعادة", color = SysBrightBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (fid.isNotBlank()) {
                            IconButton(onClick = { onRunCommand("/file/remove =.id=$fid", "تم حذف الملف") }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف النسخة", tint = SysCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
