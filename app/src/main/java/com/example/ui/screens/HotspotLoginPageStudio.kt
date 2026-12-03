package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.AlamerRouterScriptSnapshot
import com.example.data.mikrotik.HotspotFtpUploadProgress
import com.example.data.mikrotik.HotspotRouterEnvSnapshot
import com.example.data.model.HotspotProfileEntity
import com.example.data.model.RouterEntity
import com.example.data.telegram.TelegramIncomingUpdate
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PortalControlTab(val label: String, val icon: ImageVector, val testTag: String) {
    BRAND("الهوية والباقات", Icons.Default.Palette, "tab_portal_brand"),
    WALLETS_MODALS("المحافظ والنوافذ", Icons.Default.AccountBalanceWallet, "tab_portal_wallets"),
    ERRORS_MAINT("الأخطاء والصيانة", Icons.Default.ReportProblem, "tab_portal_errors"),
    SPEED_SCRIPT("السرعات والسكربت", Icons.Default.Speed, "tab_portal_speed"),
    ADS_LIVETV("البث والإعلانات", Icons.Default.LiveTv, "tab_portal_livetv"),
    CHAT_DEPLOY("المراسلة والرفع", Icons.Default.Chat, "tab_portal_chat_deploy"),
    BUNDLES_CODE("المجلدات والأكواد", Icons.Default.Code, "tab_portal_code")
}

@Composable
fun HotspotLoginPageStudio(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val palette = PortalStudioPalette.from(isDarkTheme)

    var activeTab by remember { mutableStateOf(PortalControlTab.BRAND) }
    var bundles by remember { mutableStateOf(HotspotLoginPageManager.listBundles(context)) }
    var selectedBundleId by remember {
        mutableStateOf(
            bundles.firstOrNull { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }?.id
                ?: bundles.firstOrNull()?.id
                ?: HotspotLoginPageManager.PRIMARY_PORTAL_ID
        )
    }
    val selectedBundle = remember(bundles, selectedBundleId) {
        bundles.firstOrNull { it.id == selectedBundleId } ?: bundles.first()
    }

    var portalConfig by remember(selectedBundle.id) {
        mutableStateOf(HotspotPortalEngine.loadPortalConfig(selectedBundle.dir))
    }
    var bundleFiles by remember(selectedBundle.id) {
        mutableStateOf(HotspotLoginPageManager.listBundleFiles(selectedBundle.dir))
    }
    var selectedFile by remember(selectedBundle.id) {
        mutableStateOf(bundleFiles.firstOrNull { it.name.equals("login.html", true) } ?: bundleFiles.firstOrNull())
    }
    var editorText by remember(selectedFile?.absolutePath) {
        mutableStateOf(selectedFile?.takeIf { isEditablePortalFile(it) }?.readText(Charsets.UTF_8) ?: "")
    }

    var showPreviewDialog by remember { mutableStateOf(false) }
    var previewSimulatedError by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }

    var remoteDir by remember { mutableStateOf("flash/hotspot") }
    var ftpPortText by remember { mutableStateOf("21") }
    var activateAfterUpload by remember { mutableStateOf(true) }
    var routerEnv by remember { mutableStateOf<HotspotRouterEnvSnapshot?>(null) }
    var scriptSnapshot by remember { mutableStateOf<AlamerRouterScriptSnapshot?>(null) }
    var isLoadingEnv by remember { mutableStateOf(false) }
    var isBusyScript by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf<HotspotFtpUploadProgress?>(null) }
    var incomingTelegramMsgs by remember { mutableStateOf<List<TelegramIncomingUpdate>>(emptyList()) }

    fun reloadBundleFiles(targetId: String? = null) {
        val fresh = HotspotLoginPageManager.listBundles(context)
        bundles = fresh
        val target = fresh.firstOrNull { it.id == (targetId ?: selectedBundleId) } ?: fresh.first()
        selectedBundleId = target.id
        portalConfig = HotspotPortalEngine.loadPortalConfig(target.dir)
        val fList = HotspotLoginPageManager.listBundleFiles(target.dir)
        bundleFiles = fList
        val nextFile = fList.firstOrNull { it.name.equals(selectedFile?.name, true) }
            ?: fList.firstOrNull { it.name.equals("login.html", true) }
            ?: fList.firstOrNull()
        selectedFile = nextFile
        editorText = nextFile?.takeIf { isEditablePortalFile(it) }?.readText(Charsets.UTF_8) ?: ""
    }

    fun applyLocalPortalChanges(cfg: HotspotPortalConfig = portalConfig, notify: Boolean = true) {
        if (HotspotLoginPageManager.isAlamerBundle(selectedBundle.dir)) {
            HotspotPortalEngine.applyConfigToAlamerBundle(context, selectedBundle.dir, cfg, profiles)
        } else {
            val legacy = HotspotLoginCustomizationConfig(
                networkTitle = cfg.networkName,
                supportPhone = cfg.phoneChip,
                whatsappNumber = cfg.whatsappNumber,
                announcementText = cfg.tickerText,
                primaryHex = cfg.primaryHex,
                accentHex = cfg.accentHex,
                includeAppLogo = cfg.logoMode != "none"
            )
            HotspotLoginPageManager.applyCustomizationToBundle(context, selectedBundle.dir, legacy, profiles)
        }
        reloadBundleFiles(selectedBundle.id)
        if (notify) viewModel.showMessage("تم حفظ وتطبيق التعديلات على البوابة ✓")
    }

    fun syncLiveJsonToRouter(cfg: HotspotPortalConfig = portalConfig) {
        HotspotPortalEngine.applyConfigToAlamerBundle(context, selectedBundle.dir, cfg, profiles)
        isUploading = true
        val fastFiles = buildList {
            add("portal_live.json")
            add("portal_runtime.js")
            add("portal_extra.css")
            cfg.promoAds.filter { it.imageRelPath.isNotBlank() }.forEach { add(it.imageRelPath) }
        }.distinct()
        viewModel.uploadSpecificPortalFiles(
            router = router,
            localDir = selectedBundle.dir,
            remoteHtmlDir = remoteDir.trim().ifBlank { "flash/hotspot" },
            customFtpPort = ftpPortText.toIntOrNull(),
            relativePaths = fastFiles
        ) {
            isUploading = false
        }
    }

    fun refreshRouterState() {
        if (router == null) return
        isLoadingEnv = true
        viewModel.inspectHotspotLoginPageEnv(router, remoteDir) { snap ->
            routerEnv = snap
            if (snap.isSuccess) {
                if (snap.ftpPort in 1..65535) ftpPortText = snap.ftpPort.toString()
                snap.profiles.firstOrNull()?.get("html-directory")?.takeIf { it.isNotBlank() }?.let { remoteDir = it }
            }
            isLoadingEnv = false
        }
        viewModel.inspectHotspotPortalAutomation(router) { scriptSnapshot = it }
    }

    LaunchedEffect(router?.id) { refreshRouterState() }

    val zipImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            HotspotLoginPageManager.importZipToHotspotBundle(context, uri)
                .onSuccess { imported ->
                    reloadBundleFiles(imported.id)
                    viewModel.showMessage("تم استيراد [${imported.name}] (${imported.fileCount} ملف) ✓")
                }
                .onFailure { viewModel.showMessage("⚠️ تعذر استيراد ZIP: ${it.localizedMessage}") }
        }
    }
    val multiFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            HotspotLoginPageManager.importFilesIntoBundle(context, uris, selectedBundle.dir)
                .onSuccess { c -> reloadBundleFiles(selectedBundle.id); viewModel.showMessage("تمت إضافة $c ملف ✓") }
                .onFailure { viewModel.showMessage("⚠️ ${it.localizedMessage}") }
        }
    }
    val zipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            HotspotLoginPageManager.exportBundleToZip(context, selectedBundle.dir, uri)
                .onSuccess { c -> viewModel.showMessage("تم تصدير $c ملف إلى ZIP ✓") }
                .onFailure { viewModel.showMessage("⚠️ ${it.localizedMessage}") }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Unified Control Header Card
        Surface(
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = palette.accentBlue.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Web, contentDescription = null, tint = palette.accentBlue) }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedBundle.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${bundleFiles.size} ملف • $remoteDir", fontSize = 10.sp, color = palette.subtitleColor)
                }
                FilledTonalButton(
                    onClick = { previewSimulatedError = ""; showPreviewDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("hs_login_preview_btn")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("معاينة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Scrollable 7 Control Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PortalControlTab.entries.forEach { tab ->
                val selected = activeTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { activeTab = tab },
                    leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(tab.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SysDeepBlue,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 42.dp).testTag(tab.testTag)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                PortalControlTab.BRAND -> item {
                    HotspotPortalBrandTab(
                        bundleDir = selectedBundle.dir,
                        config = portalConfig,
                        routerProfiles = profiles,
                        palette = palette,
                        onConfigChange = { portalConfig = it },
                        onSaveAndApply = { applyLocalPortalChanges() },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }

                PortalControlTab.WALLETS_MODALS -> item {
                    HotspotPortalWalletsModalsTab(
                        bundleDir = selectedBundle.dir,
                        config = portalConfig,
                        palette = palette,
                        onConfigChange = { portalConfig = it },
                        onSaveAndApply = { applyLocalPortalChanges() },
                        onSyncLiveNow = { syncLiveJsonToRouter() },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }

                PortalControlTab.ERRORS_MAINT -> item {
                    HotspotPortalErrorsMaintenanceTab(
                        config = portalConfig,
                        palette = palette,
                        onConfigChange = { portalConfig = it },
                        onSaveAndApply = { applyLocalPortalChanges() },
                        onSyncLiveNow = { syncLiveJsonToRouter() },
                        onPreviewError = { sample ->
                            applyLocalPortalChanges(notify = false)
                            previewSimulatedError = sample
                            showPreviewDialog = true
                        }
                    )
                }

                PortalControlTab.SPEED_SCRIPT -> item {
                    HotspotPortalSpeedScriptTab(
                        bundleDir = selectedBundle.dir,
                        router = router,
                        config = portalConfig,
                        snapshot = scriptSnapshot,
                        isBusy = isBusyScript,
                        palette = palette,
                        onConfigChange = { portalConfig = it },
                        onSaveAndApply = { applyLocalPortalChanges() },
                        onInspectScript = {
                            isBusyScript = true
                            viewModel.inspectHotspotPortalAutomation(router) {
                                scriptSnapshot = it
                                isBusyScript = false
                            }
                        },
                        onInstallScript = { attachProfiles ->
                            applyLocalPortalChanges(notify = false)
                            isBusyScript = true
                            viewModel.installAlamerV10OnRouter(
                                router = router,
                                speedTiers = portalConfig.speedTiers,
                                playDomains = portalConfig.playDomains,
                                attachProfileNames = attachProfiles
                            ) {
                                isBusyScript = false
                                viewModel.inspectHotspotPortalAutomation(router) { scriptSnapshot = it }
                            }
                        },
                        onUninstallScript = {
                            isBusyScript = true
                            viewModel.uninstallAlamerV10FromRouter(router) {
                                isBusyScript = false
                                viewModel.inspectHotspotPortalAutomation(router) { scriptSnapshot = it }
                            }
                        }
                    )
                }

                PortalControlTab.ADS_LIVETV -> item {
                    HotspotPortalAdsLiveTvTab(
                        bundleDir = selectedBundle.dir,
                        router = router,
                        config = portalConfig,
                        snapshot = scriptSnapshot,
                        isBusy = isBusyScript || isUploading,
                        palette = palette,
                        onConfigChange = { portalConfig = it },
                        onSaveAndApply = { applyLocalPortalChanges() },
                        onSyncLiveNow = { syncLiveJsonToRouter() },
                        onApplyLiveTvFreeMode = { enableFree, hosts ->
                            val updatedCfg = portalConfig.copy(liveTv = portalConfig.liveTv.copy(freeLiveTvEnabled = enableFree))
                            portalConfig = updatedCfg
                            applyLocalPortalChanges(updatedCfg, notify = false)
                            isBusyScript = true
                            viewModel.setHotspotLiveTvFreeAccess(router, enableFree, hosts) {
                                isBusyScript = false
                                viewModel.inspectHotspotPortalAutomation(router) { scriptSnapshot = it }
                            }
                        },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }

                PortalControlTab.CHAT_DEPLOY -> item {
                    HotspotPortalChatDeployTab(
                        router = router,
                        config = portalConfig,
                        scriptSnapshot = scriptSnapshot,
                        routerEnv = routerEnv,
                        remoteDir = remoteDir,
                        ftpPortText = ftpPortText,
                        activateAfterUpload = activateAfterUpload,
                        isLoadingEnv = isLoadingEnv,
                        isUploading = isUploading,
                        uploadProgress = uploadProgress,
                        incomingTelegramMsgs = incomingTelegramMsgs,
                        palette = palette,
                        onConfigChange = { portalConfig = it },
                        onFillSavedTelegram = {
                            val (tok, cid) = viewModel.getDecryptedSavedTelegramCredentials()
                            if (tok.isBlank()) {
                                viewModel.showMessage("⚠️ لا يوجد توكن بوت تلغرام محفوظ في قسم التلغرام")
                            } else {
                                portalConfig = portalConfig.copy(chat = portalConfig.chat.copy(telegramBotToken = tok, telegramChatId = cid))
                                viewModel.showMessage("تم جلب بيانات بوت التلغرام بنجاح ✓")
                            }
                        },
                        onToggleChatWalledGarden = { enable, extraHost ->
                            viewModel.setHotspotChatBridgeWalledGarden(router, enable, extraHost) {
                                viewModel.inspectHotspotPortalAutomation(router) { scriptSnapshot = it }
                            }
                        },
                        onSendAdminReply = { targetCard, msg, alsoTg ->
                            val ts = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            val rep = PortalChatReplyItem("rep_${System.currentTimeMillis()}", "الإدارة", targetCard, msg, ts)
                            val updated = portalConfig.copy(chat = portalConfig.chat.copy(adminReplies = listOf(rep) + portalConfig.chat.adminReplies))
                            portalConfig = updated
                            syncLiveJsonToRouter(updated)
                            if (alsoTg && updated.chat.telegramBotToken.isNotBlank() && updated.chat.telegramChatId.isNotBlank()) {
                                viewModel.sendPortalTelegramReply(updated.chat.telegramBotToken, updated.chat.telegramChatId, "📢 رد الإدارة (${targetCard.ifBlank { "عام" }}):\n$msg")
                            }
                        },
                        onRefreshTelegramInbox = {
                            viewModel.fetchPortalTelegramUpdates(portalConfig.chat.telegramBotToken) {
                                incomingTelegramMsgs = it
                            }
                        },
                        onRemoteDirChange = { remoteDir = it },
                        onFtpPortChange = { ftpPortText = it },
                        onActivateAfterUploadChange = { activateAfterUpload = it },
                        onInspectRouterEnv = { refreshRouterState() },
                        onEnableFtp = {
                            viewModel.enableRouterFtpService(router, ftpPortText.toIntOrNull()) { refreshRouterState() }
                        },
                        onFullUploadAndActivate = {
                            applyLocalPortalChanges(notify = false)
                            isUploading = true
                            uploadProgress = null
                            viewModel.uploadAndActivateHotspotLoginPage(
                                router = router,
                                localDir = selectedBundle.dir,
                                remoteHtmlDir = remoteDir.trim().ifBlank { "flash/hotspot" },
                                customFtpPort = ftpPortText.toIntOrNull(),
                                activateAfterUpload = activateAfterUpload,
                                onProgress = { uploadProgress = it },
                                onComplete = {
                                    isUploading = false
                                    refreshRouterState()
                                }
                            )
                        },
                        onSyncLiveOnly = { syncLiveJsonToRouter() },
                        onRemoveRemoteFile = { fId ->
                            viewModel.removeRouterHotspotFile(router, fId) { refreshRouterState() }
                        }
                    )
                }

                PortalControlTab.BUNDLES_CODE -> {
                    item {
                        PortalSectionCard(palette = palette, title = "إدارة البوابات وملفات ZIP") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { zipImportLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("استيراد ZIP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                OutlinedButton(onClick = { multiFileLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("إضافة ملفات", color = palette.titleColor, fontSize = 12.sp)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { zipExportLauncher.launch("${selectedBundle.name}.zip") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("تصدير ZIP", color = palette.titleColor, fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = { showDuplicateDialog = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("نسخ القالب", color = palette.titleColor, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    items(bundles, key = { it.id }) { item ->
                        val isActive = item.id == selectedBundle.id
                        Card(
                            onClick = { reloadBundleFiles(item.id) },
                            colors = CardDefaults.cardColors(containerColor = if (isActive) palette.accentBlue.copy(alpha = 0.09f) else palette.cardBg),
                            border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) palette.accentBlue else palette.cardBorder),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(if (isActive) Icons.Default.CheckCircle else Icons.Default.WebAsset, contentDescription = null, tint = if (isActive) palette.accentBlue else palette.subtitleColor)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.titleColor)
                                    Text("${item.description} • ${item.fileCount} ملف", fontSize = 10.sp, color = palette.subtitleColor)
                                }
                                if (item.isBuiltIn) {
                                    IconButton(onClick = {
                                        HotspotLoginPageManager.resetBuiltInTemplate(context, item.dir, profiles)
                                        reloadBundleFiles(item.id)
                                        viewModel.showMessage("تمت استعادة البوابة الافتراضية ✓")
                                    }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.RestartAlt, contentDescription = "استعادة الافتراضي", tint = palette.subtitleColor)
                                    }
                                } else {
                                    IconButton(onClick = {
                                        HotspotLoginPageManager.deleteBundle(item.dir)
                                        reloadBundleFiles()
                                    }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = SysCrimson)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        PortalSectionCard(palette = palette, title = "محرر الأكواد المباشر (${bundleFiles.size} ملف)") {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { showNewFileDialog = true }) { Text("+ ملف جديد", fontSize = 12.sp) }
                            }
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                bundleFiles.forEach { file ->
                                    val rel = file.relativeTo(selectedBundle.dir).path.replace('\\', '/')
                                    FilterChip(
                                        selected = selectedFile?.absolutePath == file.absolutePath,
                                        onClick = {
                                            selectedFile = file
                                            editorText = if (isEditablePortalFile(file)) file.readText(Charsets.UTF_8) else ""
                                        },
                                        label = { Text(rel, fontSize = 11.sp) }
                                    )
                                }
                            }
                            val activeFile = selectedFile
                            if (activeFile != null && isEditablePortalFile(activeFile)) {
                                OutlinedTextField(
                                    value = editorText,
                                    onValueChange = { editorText = it },
                                    label = { Text(activeFile.name) },
                                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = palette.titleColor),
                                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = palette.innerBg, unfocusedContainerColor = palette.innerBg),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 360.dp)
                                )
                                Button(
                                    onClick = {
                                        activeFile.writeText(editorText, Charsets.UTF_8)
                                        viewModel.showMessage("تم حفظ الملف [${activeFile.name}] ✓")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("حفظ تعديل الكود", color = Color.White, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPreviewDialog) {
        HotspotWebViewPreviewDialog(
            bundle = selectedBundle,
            initialFileName = selectedFile?.name ?: "login.html",
            initialSimulatedError = previewSimulatedError,
            isDarkTheme = isDarkTheme,
            onDismiss = { showPreviewDialog = false; previewSimulatedError = "" }
        )
    }
    if (showNewFileDialog) {
        HotspotNewFileDialog(isDarkTheme = isDarkTheme, onDismiss = { showNewFileDialog = false }) { fileName ->
            val newFile = File(selectedBundle.dir, fileName.replace("..", "_").trim('/')).apply {
                parentFile?.mkdirs()
                if (!exists()) writeText("<!-- $name -->\n", Charsets.UTF_8)
            }
            reloadBundleFiles(selectedBundle.id)
            selectedFile = newFile
            editorText = newFile.readText(Charsets.UTF_8)
            showNewFileDialog = false
        }
    }
    if (showDuplicateDialog) {
        HotspotDuplicateBundleDialog(selectedBundle.name, isDarkTheme, onDismiss = { showDuplicateDialog = false }) { newName ->
            val dup = HotspotLoginPageManager.duplicateBundle(context, selectedBundle.dir, newName)
            reloadBundleFiles(dup.id)
            showDuplicateDialog = false
            viewModel.showMessage("تم إنشاء النسخة [${dup.name}] ✓")
        }
    }
}

private fun isEditablePortalFile(file: File): Boolean =
    file.extension.lowercase() in listOf("html", "htm", "css", "js", "txt", "json", "rsc", "xml", "svg")
