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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

private data class LoadedBundleSnapshot(
    val bundles: List<HotspotPageBundleInfo>,
    val activeBundle: HotspotPageBundleInfo?,
    val config: HotspotPortalConfig,
    val files: List<File>,
    val selectedFile: File?,
    val editorText: String
)

@Composable
fun HotspotLoginPageStudio(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val palette = PortalStudioPalette.from(isDarkTheme)

    var activeTab by remember { mutableStateOf(PortalControlTab.BRAND) }
    var bundles by remember { mutableStateOf<List<HotspotPageBundleInfo>>(emptyList()) }
    var selectedBundleId by remember { mutableStateOf(HotspotLoginPageManager.PRIMARY_PORTAL_ID) }
    val selectedBundle = remember(bundles, selectedBundleId) {
        bundles.firstOrNull { it.id == selectedBundleId } ?: bundles.firstOrNull()
    }

    var isInitializing by remember { mutableStateOf(true) }
    var isSavingLocal by remember { mutableStateOf(false) }
    var initErrorMsg by remember { mutableStateOf<String?>(null) }

    var portalConfig by remember { mutableStateOf(HotspotPortalConfig()) }
    var bundleFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var editorText by remember { mutableStateOf("") }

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

    suspend fun loadSnapshotOnIo(targetId: String?, preferredFileName: String?): LoadedBundleSnapshot =
        withContext(Dispatchers.IO) {
            val fresh = HotspotLoginPageManager.listBundles(context)
            val target = fresh.firstOrNull { it.id == targetId }
                ?: fresh.firstOrNull { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }
                ?: fresh.firstOrNull()
            val cfg = if (target != null) HotspotPortalEngine.loadPortalConfig(target.dir) else HotspotPortalConfig()
            val fList = if (target != null) HotspotLoginPageManager.listBundleFiles(target.dir) else emptyList()
            val nextFile = fList.firstOrNull { it.name.equals(preferredFileName, true) }
                ?: fList.firstOrNull { it.name.equals("login.html", true) }
                ?: fList.firstOrNull()
            val txt = runCatching {
                nextFile?.takeIf { isEditablePortalFile(it) }?.readText(Charsets.UTF_8) ?: ""
            }.getOrDefault("")
            LoadedBundleSnapshot(fresh, target, cfg, fList, nextFile, txt)
        }

    fun applySnapshotToState(snap: LoadedBundleSnapshot) {
        bundles = snap.bundles
        snap.activeBundle?.let { selectedBundleId = it.id }
        portalConfig = snap.config
        bundleFiles = snap.files
        selectedFile = snap.selectedFile
        editorText = snap.editorText
        initErrorMsg = null
    }

    fun reloadBundleFilesAsync(targetId: String? = null, preferredFileName: String? = selectedFile?.name) {
        coroutineScope.launch {
            runCatching {
                loadSnapshotOnIo(targetId ?: selectedBundleId, preferredFileName)
            }.onSuccess { snap ->
                applySnapshotToState(snap)
            }.onFailure { err ->
                viewModel.showMessage("⚠️ تعذر تحميل بيانات البوابة: ${err.localizedMessage ?: "خطأ غير متوقع"}")
            }
        }
    }

    LaunchedEffect(Unit) {
        isInitializing = true
        runCatching {
            loadSnapshotOnIo(HotspotLoginPageManager.PRIMARY_PORTAL_ID, "login.html")
        }.onSuccess { snap ->
            applySnapshotToState(snap)
        }.onFailure { err ->
            initErrorMsg = err.localizedMessage ?: "تعذر تهيئة ملفات صفحة الدخول"
        }
        isInitializing = false
    }

    fun writePortalBundleSync(bundle: HotspotPageBundleInfo, cfg: HotspotPortalConfig) {
        if (HotspotLoginPageManager.isAlamerBundle(bundle.dir)) {
            HotspotPortalEngine.applyConfigToAlamerBundle(context, bundle.dir, cfg, profiles)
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
            HotspotLoginPageManager.applyCustomizationToBundle(context, bundle.dir, legacy, profiles)
        }
    }

    fun applyLocalPortalChanges(
        cfg: HotspotPortalConfig = portalConfig,
        notify: Boolean = true,
        onApplied: (() -> Unit)? = null
    ) {
        val current = selectedBundle ?: return
        coroutineScope.launch {
            isSavingLocal = true
            runCatching {
                withContext(Dispatchers.IO) {
                    writePortalBundleSync(current, cfg)
                }
                loadSnapshotOnIo(current.id, selectedFile?.name)
            }.onSuccess { snap ->
                applySnapshotToState(snap)
                if (notify) viewModel.showMessage("تم حفظ وتطبيق التعديلات على البوابة ✓")
                onApplied?.invoke()
            }.onFailure { err ->
                viewModel.showMessage("⚠️ تعذر حفظ التعديلات: ${err.localizedMessage ?: "خطأ غير متوقع"}")
            }
            isSavingLocal = false
        }
    }

    fun syncLiveJsonToRouter(cfg: HotspotPortalConfig = portalConfig) {
        val current = selectedBundle ?: return
        coroutineScope.launch {
            isSavingLocal = true
            val writeRes = runCatching {
                withContext(Dispatchers.IO) {
                    writePortalBundleSync(current, cfg)
                }
            }
            isSavingLocal = false
            writeRes.onFailure { err ->
                viewModel.showMessage("⚠️ تعذر تجهيز ملفات المزامنة: ${err.localizedMessage ?: "خطأ غير متوقع"}")
                return@launch
            }
            isUploading = true
            val fastFiles = buildList {
                add("portal_live.json")
                add("portal_runtime.js")
                add("portal_extra.css")
                cfg.promoAds.filter { it.imageRelPath.isNotBlank() }.forEach { add(it.imageRelPath) }
            }.distinct()
            viewModel.uploadSpecificPortalFiles(
                router = router,
                localDir = current.dir,
                remoteHtmlDir = remoteDir.trim().ifBlank { "flash/hotspot" },
                customFtpPort = ftpPortText.toIntOrNull(),
                relativePaths = fastFiles
            ) {
                isUploading = false
            }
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
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotLoginPageManager.importZipToHotspotBundle(context, uri)
                }
                res.onSuccess { imported ->
                    val snap = runCatching { loadSnapshotOnIo(imported.id, "login.html") }.getOrNull()
                    if (snap != null) applySnapshotToState(snap)
                    viewModel.showMessage("تم استيراد [${imported.name}] (${imported.fileCount} ملف) ✓")
                }.onFailure {
                    viewModel.showMessage("⚠️ تعذر استيراد ZIP: ${it.localizedMessage ?: "ملف غير صالح"}")
                }
            }
        }
    }
    val multiFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val current = selectedBundle ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotLoginPageManager.importFilesIntoBundle(context, uris, current.dir)
                }
                res.onSuccess { c ->
                    reloadBundleFilesAsync(current.id)
                    viewModel.showMessage("تمت إضافة $c ملف ✓")
                }.onFailure {
                    viewModel.showMessage("⚠️ ${it.localizedMessage ?: "تعذر إضافة الملفات"}")
                }
            }
        }
    }
    val zipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val current = selectedBundle ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotLoginPageManager.exportBundleToZip(context, current.dir, uri)
                }
                res.onSuccess { c -> viewModel.showMessage("تم تصدير $c ملف إلى ZIP ✓") }
                    .onFailure { viewModel.showMessage("⚠️ ${it.localizedMessage ?: "تعذر التصدير"}") }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (isInitializing && selectedBundle == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = palette.accentBlue)
                Spacer(Modifier.height(12.dp))
                Text(
                    "جاري تجهيز ملفات بوابة الدخول والبث المباشر...",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor
                )
            }
            return@Box
        }

        val currentBundle = selectedBundle
        if (currentBundle == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = SysCrimson, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(8.dp))
                Text(initErrorMsg ?: "تعذر العثور على قوالب صفحة الدخول", color = palette.titleColor, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { reloadBundleFilesAsync(HotspotLoginPageManager.PRIMARY_PORTAL_ID, "login.html") }) {
                    Text("إعادة المحاولة")
                }
            }
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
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
                        Text(currentBundle.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (isSavingLocal) "جاري حفظ وتحديث الصفحات..." else "${bundleFiles.size} ملف • $remoteDir",
                            fontSize = 10.sp,
                            color = if (isSavingLocal) palette.accentBlue else palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            applyLocalPortalChanges(notify = false) {
                                previewSimulatedError = ""
                                showPreviewDialog = true
                            }
                        },
                        enabled = !isSavingLocal,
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
                            bundleDir = currentBundle.dir,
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
                            bundleDir = currentBundle.dir,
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
                                applyLocalPortalChanges(notify = false) {
                                    previewSimulatedError = sample
                                    showPreviewDialog = true
                                }
                            }
                        )
                    }

                    PortalControlTab.SPEED_SCRIPT -> item {
                        HotspotPortalSpeedScriptTab(
                            bundleDir = currentBundle.dir,
                            router = router,
                            config = portalConfig,
                            snapshot = scriptSnapshot,
                            isBusy = isBusyScript || isSavingLocal,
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
                                applyLocalPortalChanges(notify = false) {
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
                            bundleDir = currentBundle.dir,
                            router = router,
                            config = portalConfig,
                            snapshot = scriptSnapshot,
                            isBusy = isBusyScript || isUploading || isSavingLocal,
                            palette = palette,
                            onConfigChange = { portalConfig = it },
                            onSaveAndApply = { applyLocalPortalChanges() },
                            onSyncLiveNow = { syncLiveJsonToRouter() },
                            onApplyLiveTvFreeMode = { enableFree, hosts ->
                                val updatedCfg = portalConfig.copy(liveTv = portalConfig.liveTv.copy(freeLiveTvEnabled = enableFree))
                                portalConfig = updatedCfg
                                applyLocalPortalChanges(updatedCfg, notify = false) {
                                    isBusyScript = true
                                    viewModel.setHotspotLiveTvFreeAccess(router, enableFree, hosts) {
                                        isBusyScript = false
                                        viewModel.inspectHotspotPortalAutomation(router) { scriptSnapshot = it }
                                    }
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
                            isUploading = isUploading || isSavingLocal,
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
                                applyLocalPortalChanges(notify = false) {
                                    isUploading = true
                                    uploadProgress = null
                                    viewModel.uploadAndActivateHotspotLoginPage(
                                        router = router,
                                        localDir = currentBundle.dir,
                                        remoteHtmlDir = remoteDir.trim().ifBlank { "flash/hotspot" },
                                        customFtpPort = ftpPortText.toIntOrNull(),
                                        activateAfterUpload = activateAfterUpload,
                                        onProgress = { uploadProgress = it },
                                        onComplete = {
                                            isUploading = false
                                            refreshRouterState()
                                        }
                                    )
                                }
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
                                        onClick = {
                                            runCatching {
                                                zipImportLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                                            }.onFailure { viewModel.showMessage("⚠️ تعذر فتح منتقي الملفات") }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("استيراد ZIP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { multiFileLauncher.launch(arrayOf("*/*")) }
                                                .onFailure { viewModel.showMessage("⚠️ تعذر فتح منتقي الملفات") }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("إضافة ملفات", color = palette.titleColor, fontSize = 12.sp)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            val safeZipName = currentBundle.name
                                                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                                                .trim()
                                                .ifBlank { "hotspot_portal" } + ".zip"
                                            runCatching { zipExportLauncher.launch(safeZipName) }
                                                .onFailure { viewModel.showMessage("⚠️ تعذر فتح شاشة الحفظ") }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("تصدير ZIP", color = palette.titleColor, fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = { showDuplicateDialog = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("نسخ القالب", color = palette.titleColor, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        items(bundles, key = { it.id }) { item ->
                            val isActive = item.id == currentBundle.id
                            Card(
                                onClick = { reloadBundleFilesAsync(item.id, "login.html") },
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
                                            coroutineScope.launch {
                                                runCatching {
                                                    withContext(Dispatchers.IO) {
                                                        HotspotLoginPageManager.resetBuiltInTemplate(context, item.dir, profiles)
                                                    }
                                                }.onSuccess {
                                                    reloadBundleFilesAsync(item.id, "login.html")
                                                    viewModel.showMessage("تمت استعادة البوابة الافتراضية ✓")
                                                }.onFailure {
                                                    viewModel.showMessage("⚠️ تعذر استعادة القالب")
                                                }
                                            }
                                        }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.RestartAlt, contentDescription = "استعادة الافتراضي", tint = palette.subtitleColor)
                                        }
                                    } else {
                                        IconButton(onClick = {
                                            coroutineScope.launch {
                                                runCatching {
                                                    withContext(Dispatchers.IO) {
                                                        HotspotLoginPageManager.deleteBundle(item.dir)
                                                    }
                                                }.onSuccess {
                                                    reloadBundleFilesAsync(HotspotLoginPageManager.PRIMARY_PORTAL_ID, "login.html")
                                                }
                                            }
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
                                        val rel = file.relativeTo(currentBundle.dir).path.replace('\\', '/')
                                        FilterChip(
                                            selected = selectedFile?.absolutePath == file.absolutePath,
                                            onClick = {
                                                selectedFile = file
                                                coroutineScope.launch {
                                                    editorText = if (isEditablePortalFile(file)) {
                                                        withContext(Dispatchers.IO) { runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("") }
                                                    } else ""
                                                }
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
                                            val textToSave = editorText
                                            coroutineScope.launch {
                                                runCatching {
                                                    withContext(Dispatchers.IO) { activeFile.writeText(textToSave, Charsets.UTF_8) }
                                                }.onSuccess {
                                                    viewModel.showMessage("تم حفظ الملف [${activeFile.name}] ✓")
                                                }.onFailure {
                                                    viewModel.showMessage("⚠️ تعذر حفظ الملف")
                                                }
                                            }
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
    }

    if (showPreviewDialog && selectedBundle != null) {
        HotspotWebViewPreviewDialog(
            bundle = selectedBundle,
            initialFileName = selectedFile?.name ?: "login.html",
            initialSimulatedError = previewSimulatedError,
            isDarkTheme = isDarkTheme,
            onDismiss = { showPreviewDialog = false; previewSimulatedError = "" }
        )
    }
    if (showNewFileDialog && selectedBundle != null) {
        HotspotNewFileDialog(isDarkTheme = isDarkTheme, onDismiss = { showNewFileDialog = false }) { fileName ->
            val current = selectedBundle
            coroutineScope.launch {
                val safeRel = fileName.replace("..", "_").trim('/')
                val newFile = withContext(Dispatchers.IO) {
                    File(current.dir, safeRel).apply {
                        parentFile?.mkdirs()
                        if (!exists()) writeText("<!-- $name -->\n", Charsets.UTF_8)
                    }
                }
                showNewFileDialog = false
                reloadBundleFilesAsync(current.id, newFile.name)
            }
        }
    }
    if (showDuplicateDialog && selectedBundle != null) {
        HotspotDuplicateBundleDialog(selectedBundle.name, isDarkTheme, onDismiss = { showDuplicateDialog = false }) { newName ->
            val current = selectedBundle
            coroutineScope.launch {
                val dup = runCatching {
                    withContext(Dispatchers.IO) {
                        HotspotLoginPageManager.duplicateBundle(context, current.dir, newName)
                    }
                }
                dup.onSuccess { created ->
                    showDuplicateDialog = false
                    reloadBundleFilesAsync(created.id, "login.html")
                    viewModel.showMessage("تم إنشاء النسخة [${created.name}] ✓")
                }.onFailure {
                    showDuplicateDialog = false
                    viewModel.showMessage("⚠️ تعذر نسخ القالب")
                }
            }
        }
    }
}

private fun isEditablePortalFile(file: File): Boolean =
    file.extension.lowercase() in listOf("html", "htm", "css", "js", "txt", "json", "rsc", "xml", "svg")

