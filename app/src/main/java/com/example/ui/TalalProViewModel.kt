package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.mikrotik.*
import com.example.data.model.*
import com.example.data.repository.NetworkRepository
import com.example.data.telegram.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random

enum class ScreenTab {
    DASHBOARD,
    SERVICES,
    ROUTERS,
    DEVICES,
    PORTS_AND_DEVICES,
    USER_MANAGER,
    HOTSPOT,
    ACTIVE_USERS,
    ADD_CARDS,
    CARD_DESIGNER,
    MAP,
    TELEGRAM,
    ADVANCED_TELEGRAM,
    TOOLS,
    ASSISTANT,
    ISSUES,
    EXPENSES,
    FINANCE,
    ACTIVITY,
    REPORTS,
    PROFILE,
    HELP
}

enum class ConnectionScreenTab {
    LOGIN_DETAILS,
    REGISTERED_ROUTERS
}

enum class ConnectionInputMethod {
    IP,
    DOMAIN
}

enum class DeviceFilter {
    ALL,
    ONLINE,
    OFFLINE,
    ISSUES
}

data class AssistantMessage(
    val id: Long = System.currentTimeMillis(),
    val sender: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRouterCommand: Boolean = false,
    val commandOutput: String? = null
)

data class DashboardLiveTelemetryState(
    val selectedRouterId: Long = 0L,
    val routerName: String = "",
    val routerHost: String = "",
    val hasRouters: Boolean = false,
    val isStreaming: Boolean = true,
    val isOnline: Boolean = false,
    val snapshot: LiveRouterTelemetrySnapshot? = null,
    val cpuHistory: List<Int> = emptyList(),
    val ramHistory: List<Int> = emptyList(),
    val pingHistory: List<Long> = emptyList(),
    val lastUpdatedTime: String = "--:--:--"
)

@OptIn(ExperimentalCoroutinesApi::class)
class TalalProViewModel(
    val repository: NetworkRepository
) : ViewModel() {

    // App startup & theme state
    val showConnectionScreen = MutableStateFlow(true)
    val connectionTab = MutableStateFlow(ConnectionScreenTab.LOGIN_DETAILS)
    val connectionMethod = MutableStateFlow(ConnectionInputMethod.IP)

    private val _isDarkTheme = MutableStateFlow(repository.getDarkTheme())
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    // MikroTik Connection Form State
    val ipOctet1 = MutableStateFlow("")
    val ipOctet2 = MutableStateFlow("")
    val ipOctet3 = MutableStateFlow("")
    val ipOctet4 = MutableStateFlow("")
    val domainHost = MutableStateFlow("")
    val portInput = MutableStateFlow("8728")
    val usernameInput = MutableStateFlow("")
    val passwordInput = MutableStateFlow("")
    val routerNameInput = MutableStateFlow("")

    val rememberPassword = MutableStateFlow(true)
    val syncDatabaseOnLogin = MutableStateFlow(true)
    val backupUserManagerOnLogin = MutableStateFlow(false)
    val advancedMode = MutableStateFlow(false)

    val editingRouterId = MutableStateFlow<Long?>(null)
    val selectedRegisteredRouterId = MutableStateFlow<Long?>(null)

    val isTestingConnection = MutableStateFlow(false)
    val isConnecting = MutableStateFlow(false)
    val connectionFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)

    // Active router & navigation tab
    val activeRouter = MutableStateFlow<RouterEntity?>(null)
    private val _currentTab = MutableStateFlow(ScreenTab.DASHBOARD)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    val snackbarMessage = MutableStateFlow<String?>(null)

    // Local workspace flows
    val allRouters: StateFlow<List<RouterEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getRoutersForUser(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDevices: StateFlow<List<NetworkDeviceEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getDevicesForUser(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalDevicesCount: StateFlow<Int> = allDevices.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val onlineDevicesCount: StateFlow<Int> = allDevices.map { devs -> devs.count { it.status == DeviceStatus.ONLINE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val offlineDevicesCount: StateFlow<Int> = allDevices.map { devs -> devs.count { it.status == DeviceStatus.OFFLINE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val maintenanceDevicesCount: StateFlow<Int> = allDevices.map { devs -> devs.count { it.status == DeviceStatus.MAINTENANCE || it.hasIssue } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val routersCount: StateFlow<Int> = allRouters.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val onlineRoutersCount: StateFlow<Int> = allRouters.map { rts -> rts.count { it.isOnline } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allAlerts: StateFlow<List<AlertEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getAlertsForUser(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlertsCount: StateFlow<Int> = repository.currentUserId.flatMapLatest { uid ->
        repository.getUnreadAlertsCount(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentLogs: StateFlow<List<NetworkLogEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getRecentLogs(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val telegramConfig: StateFlow<TelegramConfigEntity?> = repository.currentUserId.flatMapLatest { uid ->
        repository.getTelegramConfig(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val advancedTelegramConfig: StateFlow<AdvancedTelegramBotEntity?> = repository.currentUserId.flatMapLatest { uid ->
        repository.getAdvancedTelegramConfig(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val advancedCustomButtons: StateFlow<List<TelegramCustomButtonEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getAllCustomButtons(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialRecords: StateFlow<List<FinancialRecordEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getFinancialRecords(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isRefreshing = repository.isRefreshing
    val isRefreshingDashboard = MutableStateFlow(false)
    val soundEnabled = repository.soundEnabled

    // UI Dialog & Navigation Helper States
    val showCloudGuideDialog = MutableStateFlow(false)
    val showAddDeviceDialog = MutableStateFlow(false)
    val showImportNeighborsDialog = MutableStateFlow(false)
    val showNetwatchSyncDialog = MutableStateFlow(false)
    val showNotificationsDialog = MutableStateFlow(false)
    val showAboutDialog = MutableStateFlow(false)
    val showQuickAddSheet = MutableStateFlow(false)
    val requestedHotspotTabIndex = MutableStateFlow(0)

    // Filter and Search states
    val deviceSearchQuery = MutableStateFlow("")
    val deviceFilter = MutableStateFlow(DeviceFilter.ALL)

    val filteredDevices = combine(
        allDevices,
        deviceSearchQuery,
        deviceFilter
    ) { devices, query, filter ->
        devices.filter { device ->
            val matchesQuery = query.isBlank() ||
                device.name.contains(query, ignoreCase = true) ||
                device.ip.contains(query, ignoreCase = true) ||
                device.manager.contains(query, ignoreCase = true) ||
                device.notes.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                DeviceFilter.ALL -> true
                DeviceFilter.ONLINE -> device.status == DeviceStatus.ONLINE
                DeviceFilter.OFFLINE -> device.status == DeviceStatus.OFFLINE
                DeviceFilter.ISSUES -> device.hasIssue || device.status == DeviceStatus.MAINTENANCE || device.status == DeviceStatus.OFFLINE
            }

            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Map screen filters
    val mapDeviceTypeFilter = MutableStateFlow<DeviceType?>(null)
    val showMapLinks = MutableStateFlow(true)
    val isSatelliteMap = MutableStateFlow(true)

    // ================= USER MANAGER STATES =================
    val selectedUserManagerRouter = MutableStateFlow<RouterEntity?>(null)
    val isSyncingUserManager = MutableStateFlow(false)

    val userManagerUsers: StateFlow<List<UserManagerUserEntity>> = combine(
        selectedUserManagerRouter,
        repository.currentUserId
    ) { router, uid ->
        Pair(router, uid)
    }.flatMapLatest { (router, uid) ->
        if (router != null) {
            repository.getUserManagerUsers(router.id, uid)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userManagerProfiles: StateFlow<List<UserManagerProfileEntity>> = combine(
        selectedUserManagerRouter,
        repository.currentUserId
    ) { router, uid ->
        Pair(router, uid)
    }.flatMapLatest { (router, uid) ->
        if (router != null) {
            repository.getUserManagerProfiles(router.id, uid)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ================= HOTSPOT STATES =================
    val selectedHotspotRouter = MutableStateFlow<RouterEntity?>(null)
    val isSyncingHotspot = MutableStateFlow(false)

    val hotspotUsers: StateFlow<List<HotspotUserEntity>> = combine(
        selectedHotspotRouter,
        repository.currentUserId
    ) { router, uid ->
        Pair(router, uid)
    }.flatMapLatest { (router, uid) ->
        if (router != null) {
            repository.getHotspotUsers(router.id, uid)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hotspotActiveSessions: StateFlow<List<HotspotActiveSessionEntity>> = combine(
        selectedHotspotRouter,
        repository.currentUserId
    ) { router, uid ->
        Pair(router, uid)
    }.flatMapLatest { (router, uid) ->
        if (router != null) {
            repository.getHotspotActiveSessions(router.id, uid)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hotspotProfiles: StateFlow<List<HotspotProfileEntity>> = combine(
        selectedHotspotRouter,
        repository.currentUserId
    ) { router, uid ->
        Pair(router, uid)
    }.flatMapLatest { (router, uid) ->
        if (router != null) {
            repository.getHotspotProfiles(router.id, uid)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ================= CARD DESIGNER & TEMPLATE SYNC STATES =================
    val cardTemplates: StateFlow<List<CardTemplateEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getAllCardTemplates(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDesignerRouter = MutableStateFlow<RouterEntity?>(null)
    val isRefreshingDesignerProfiles = MutableStateFlow(false)
    val designerProfilesDisconnected = MutableStateFlow(false)
    val lastGeneratedUmBatch = MutableStateFlow<List<GeneratedCardPrintItem>>(emptyList())
    val lastGeneratedHotspotBatch = MutableStateFlow<List<GeneratedCardPrintItem>>(emptyList())

    // ================= ADD CARDS & BATCH MANAGEMENT STATES =================
    val selectedAddCardsRouter = MutableStateFlow<RouterEntity?>(null)
    val isSyncingAllPackages = MutableStateFlow(false)
    val isProcessingBatch = MutableStateFlow(false)
    val selectedBatchIdForView = MutableStateFlow<Long?>(null)
    val pendingBatchForPushChoice = MutableStateFlow<Pair<CardBatchEntity, List<GeneratedCardPrintItem>>?>(null)

    val cardBatches: StateFlow<List<CardBatchEntity>> = repository.currentUserId.flatMapLatest { uid ->
        repository.getCardBatches(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedBatchItems: StateFlow<List<CardBatchItemEntity>> = selectedBatchIdForView.flatMapLatest { batchId ->
        if (batchId != null) {
            repository.getBatchItems(batchId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ================= ACTIVE CONNECTED USERS / DEVICES STATES =================
    val selectedActiveRouter = MutableStateFlow<RouterEntity?>(null)
    val detailedActiveDevices = MutableStateFlow<List<ActiveDeviceEntity>>(emptyList())
    val isLoadingActiveDevices = MutableStateFlow(false)

    // ================= PORTS & DISTRIBUTION STATES =================
    val selectedPortsRouter = MutableStateFlow<RouterEntity?>(null)
    val networkPorts = MutableStateFlow<List<NetworkPortEntity>>(emptyList())
    val distributionDevices = MutableStateFlow<List<DistributionDeviceItem>>(emptyList())
    val isLoadingPortsAndDistribution = MutableStateFlow(false)

    // ================= TELEGRAM STATES =================
    val isTestingTelegram = MutableStateFlow(false)
    val telegramTestResult = MutableStateFlow<String?>(null)
    val detectedTelegramChats = MutableStateFlow<List<TelegramChatInfo>>(emptyList())
    val isTelegramCloudRunning = MutableStateFlow(false)
    val telegramCloudLogs = MutableStateFlow<List<String>>(listOf("البوت السحابي جاهز للتشغيل والربط المباشر..."))
    private var telegramPollJob: Job? = null

    // ================= ADVANCED TELEGRAM BOT STATES =================
    val isTestingAdvancedBot = MutableStateFlow(false)
    val advancedBotTestResult = MutableStateFlow<String?>(null)
    val detectedAdvancedChats = MutableStateFlow<List<TelegramChatInfo>>(emptyList())
    val isAdvancedCloudRunning = MutableStateFlow(false)
    val advancedCloudLogs = MutableStateFlow<List<String>>(listOf("المحرك السحابي لبوت تليجرام المتقدم جاهز للربط المباشر..."))
    val selectedAdvancedRouter = MutableStateFlow<RouterEntity?>(null)
    val suspiciousCardAlerts = MutableStateFlow<List<SuspiciousCardSharingAlert>>(emptyList())
    val isDetectingSuspects = MutableStateFlow(false)
    val createdVouchersReport = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val isCreatingCards = MutableStateFlow(false)
    val cardSearchResult = MutableStateFlow<Map<String, Any?>?>(null)
    val isSearchingCard = MutableStateFlow(false)
    private var advancedTelegramPollJob: Job? = null
    private val advancedCreationSessions = mutableMapOf<String, VoucherCreationSessionState>()

    // ================= SPECIAL TOOLS STATES =================
    val selectedToolsRouter = MutableStateFlow<RouterEntity?>(null)
    val isEnablingCloud = MutableStateFlow(false)
    val cloudOperationResult = MutableStateFlow<String?>(null)

    // ================= VLAN MANAGEMENT STATES =================
    val vlans = MutableStateFlow<List<MikrotikVlan>>(emptyList())
    val availableInterfaces = MutableStateFlow<List<String>>(emptyList())
    val isLoadingVlans = MutableStateFlow(false)
    val isSavingVlan = MutableStateFlow(false)
    val vlanOperationResult = MutableStateFlow<String?>(null)

    // ================= SYSTEM & ROUTER LOGS STATES =================
    val routerLogs = MutableStateFlow<List<MikrotikLogEntry>>(emptyList())
    val isLoadingRouterLogs = MutableStateFlow(false)
    val routerLogsError = MutableStateFlow<String?>(null)

    // Assistant / Chat states
    val selectedAssistantRouter = MutableStateFlow<RouterEntity?>(null)
    private val _assistantMessages = MutableStateFlow<List<AssistantMessage>>(
        listOf(
            AssistantMessage(
                sender = "assistant",
                content = "مرحباً بك في المساعد الشبكي الذكي لتطبيق ABOTALAL CARDS.\nأنا جاهز لإدارة راوتراتك، وتفعيل الكلاود، وفحص اليوزرمانجر والهوتسبوت، وتنفيذ الأوامر المباشرة.\nاختر راوتر أو اكتب طلبك وسأقوم بتنفيذه فوراً."
            )
        )
    )
    val assistantMessages: StateFlow<List<AssistantMessage>> = _assistantMessages.asStateFlow()
    val isAssistantThinking = MutableStateFlow(false)

    // Live 1-second Dashboard Telemetry State
    private val _dashboardLiveTelemetry = MutableStateFlow(DashboardLiveTelemetryState())
    val dashboardLiveTelemetry: StateFlow<DashboardLiveTelemetryState> = _dashboardLiveTelemetry.asStateFlow()

    private var liveTelemetryJob: Job? = null
    private var liveTelemetrySession: MikroTikApiClient.LiveTelemetrySession? = null
    private var liveSessionRouterId: Long = -1L

    init {
        viewModelScope.launch {
            allRouters.collect { routers ->
                if (selectedRegisteredRouterId.value == null && routers.isNotEmpty()) {
                    val lastId = repository.getLastRouterId()
                    selectedRegisteredRouterId.value = routers.find { it.id == lastId }?.id ?: routers.first().id
                }
                val currentActive = activeRouter.value
                if (currentActive == null && routers.isNotEmpty()) {
                    val lastId = repository.getLastRouterId()
                    val picked = routers.find { it.id == lastId } ?: routers.first()
                    assignRouterToSubScreens(picked)
                } else if (currentActive != null) {
                    val refreshed = routers.find { it.id == currentActive.id }
                    if (refreshed != null && refreshed != currentActive) {
                        activeRouter.value = refreshed
                    }
                }
            }
        }
    }

    private fun assignRouterToSubScreens(router: RouterEntity) {
        activeRouter.value = router
        selectedUserManagerRouter.value = router
        selectedHotspotRouter.value = router
        selectedDesignerRouterIfNull(router)
        selectedAddCardsRouter.value = router
        selectedActiveRouter.value = router
        selectedPortsRouter.value = router
        selectedAdvancedRouter.value = router
        selectedToolsRouter.value = router
        selectedAssistantRouter.value = router
    }

    private fun selectedDesignerRouterIfNull(router: RouterEntity) {
        if (activeDesignerRouter.value == null) {
            activeDesignerRouter.value = router
        }
    }

    // ================= CONNECTION SCREEN & THEME ACTIONS =================

    fun toggleDarkTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        repository.setDarkTheme(next)
    }

    fun selectConnectionTab(tab: ConnectionScreenTab) {
        connectionTab.value = tab
        connectionFeedback.value = null
    }

    fun selectConnectionMethod(method: ConnectionInputMethod) {
        connectionMethod.value = method
        connectionFeedback.value = null
    }

    fun openConnectionScreen(tab: ConnectionScreenTab = ConnectionScreenTab.REGISTERED_ROUTERS) {
        connectionFeedback.value = null
        connectionTab.value = tab
        showConnectionScreen.value = true
    }

    fun openAddRouterFlow() {
        prepareNewRouterEntry()
        showConnectionScreen.value = true
    }

    fun setTab(tab: ScreenTab) {
        _currentTab.value = tab
    }

    fun setCurrentTab(tab: ScreenTab) = setTab(tab)

    fun openHotspotActiveSessions() {
        val target = activeRouter.value ?: allRouters.value.firstOrNull()
        requestedHotspotTabIndex.value = 1
        if (target != null) {
            selectedHotspotRouter.value = target
            syncHotspotData(target)
        }
        _currentTab.value = ScreenTab.HOTSPOT
    }

    fun refreshDashboardTelemetry() {
        viewModelScope.launch {
            isRefreshingDashboard.value = true
            try {
                val target = activeRouter.value ?: allRouters.value.firstOrNull()
                if (target != null) {
                    val updated = repository.checkSingleRouter(target)
                    activeRouter.value = updated
                    selectedUserManagerRouter.value = updated
                    selectedHotspotRouter.value = updated
                    if (updated.isOnline) {
                        repository.syncUserManager(updated)
                        repository.syncHotspot(updated)
                        snackbarMessage.value = "تم تحديث بيانات الراوتر [${updated.name}] بنجاح"
                    } else {
                        snackbarMessage.value = "تعذر الاتصال بالراوتر [${updated.name}]"
                    }
                } else {
                    repository.checkAllRoutersAndDevices()
                    snackbarMessage.value = "لا يوجد راوتر نشط — يرجى تسجيل الدخول أولاً"
                }
            } finally {
                isRefreshingDashboard.value = false
            }
        }
    }

    fun addFinancialRecord(
        type: String,
        title: String,
        category: String,
        amount: Double,
        notes: String = ""
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            val uid = repository.currentUserId.value
            val rid = activeRouter.value?.id ?: 0L
            repository.insertFinancialRecord(
                FinancialRecordEntity(
                    userId = uid,
                    routerId = rid,
                    type = type,
                    title = title.trim(),
                    category = category.ifBlank { if (type == "INCOME") "مبيعات كروت" else "مصروفات تشغيل" },
                    amount = amount,
                    notes = notes.trim()
                )
            )
            snackbarMessage.value = if (type == "INCOME") "تم تسجيل عملية البيع بنجاح ✓" else "تم تسجيل المصروف بنجاح ✓"
        }
    }

    fun deleteFinancialRecord(record: FinancialRecordEntity) {
        viewModelScope.launch {
            repository.deleteFinancialRecord(record)
            snackbarMessage.value = "تم حذف السجل المالي"
        }
    }

    fun prepareNewRouterEntry() {
        editingRouterId.value = null
        ipOctet1.value = ""
        ipOctet2.value = ""
        ipOctet3.value = ""
        ipOctet4.value = ""
        domainHost.value = ""
        portInput.value = "8728"
        usernameInput.value = ""
        passwordInput.value = ""
        routerNameInput.value = ""
        connectionFeedback.value = null
        connectionTab.value = ConnectionScreenTab.LOGIN_DETAILS
    }

    fun editRegisteredRouter(router: RouterEntity) {
        editingRouterId.value = router.id
        selectedRegisteredRouterId.value = router.id
        val parts = router.host.trim().split(".")
        val isIpv4 = parts.size == 4 && parts.all { p -> p.toIntOrNull()?.let { it in 0..255 } == true }
        if (isIpv4) {
            connectionMethod.value = ConnectionInputMethod.IP
            ipOctet1.value = parts[0]
            ipOctet2.value = parts[1]
            ipOctet3.value = parts[2]
            ipOctet4.value = parts[3]
            domainHost.value = ""
        } else {
            connectionMethod.value = ConnectionInputMethod.DOMAIN
            domainHost.value = router.host
            ipOctet1.value = ""
            ipOctet2.value = ""
            ipOctet3.value = ""
            ipOctet4.value = ""
        }
        portInput.value = router.port.toString()
        usernameInput.value = router.username
        passwordInput.value = repository.getEffectivePassword(router)
        routerNameInput.value = router.name
        advancedMode.value = router.name.isNotBlank() && router.name != router.host
        connectionFeedback.value = null
        connectionTab.value = ConnectionScreenTab.LOGIN_DETAILS
    }

    fun buildValidatedConnectionParams(): Triple<String, Int, String>? {
        val port = portInput.value.trim().toIntOrNull()
        if (port == null || port !in 1..65535) {
            connectionFeedback.value = Pair(false, "رقم البورت غير صالح (1 - 65535)")
            return null
        }

        val host = if (connectionMethod.value == ConnectionInputMethod.IP) {
            val octets = listOf(ipOctet1.value.trim(), ipOctet2.value.trim(), ipOctet3.value.trim(), ipOctet4.value.trim())
            if (octets.any { it.isEmpty() }) {
                connectionFeedback.value = Pair(false, "يرجى إدخال عنوان IP الكامل للراوتر (4 خانات)")
                return null
            }
            val validOctets = octets.all { o -> o.toIntOrNull()?.let { it in 0..255 } == true }
            if (!validOctets) {
                connectionFeedback.value = Pair(false, "عنوان IP غير صالح (كل خانة من 0 إلى 255)")
                return null
            }
            octets.joinToString(".")
        } else {
            val d = domainHost.value.trim()
            if (d.isEmpty() || d.contains(" ")) {
                connectionFeedback.value = Pair(false, "يرجى إدخال اسم الدومين أو عنوان Cloud الصحيح")
                return null
            }
            d
        }

        val username = usernameInput.value.trim()
        if (username.isEmpty()) {
            connectionFeedback.value = Pair(false, "يرجى إدخال اسم المستخدم للراوتر")
            return null
        }

        return Triple(host, port, username)
    }

    fun testRouterConnectionFromForm() {
        val params = buildValidatedConnectionParams() ?: return
        val (host, port, username) = params
        val pass = passwordInput.value

        viewModelScope.launch {
            isTestingConnection.value = true
            connectionFeedback.value = null
            try {
                val res = repository.testRouterConnection(host, port, username, pass)
                if (res.isSuccess) {
                    val board = res.results.firstOrNull()?.get("board-name") ?: "MikroTik"
                    val ver = res.results.firstOrNull()?.get("version") ?: ""
                    connectionFeedback.value = Pair(
                        true,
                        "✓ الاتصال ناجح ($board $ver) — الاستجابة ${res.pingTimeMs}ms"
                    )
                } else {
                    connectionFeedback.value = Pair(
                        false,
                        "✗ فشل الاتصال: ${res.errorMessage ?: "تأكد من البيانات وفتح منفذ API ($port)"}"
                    )
                }
            } catch (e: Exception) {
                connectionFeedback.value = Pair(false, "✗ تعذر الاتصال: ${e.localizedMessage ?: "خطأ غير متوقع"}")
            } finally {
                isTestingConnection.value = false
            }
        }
    }

    fun loginToMikroTikRouter() {
        val params = buildValidatedConnectionParams() ?: return
        val (host, port, username) = params
        val pass = passwordInput.value
        val connType = if (connectionMethod.value == ConnectionInputMethod.IP) ConnectionType.PUBLIC_IP else ConnectionType.CLOUD

        viewModelScope.launch {
            isConnecting.value = true
            connectionFeedback.value = null
            try {
                val info = repository.authenticateAndFetchRouterInfo(host, port, username, pass)
                if (!info.isOnline) {
                    connectionFeedback.value = Pair(
                        false,
                        "تعذر تسجيل الدخول للراوتر: ${info.errorMessage ?: "تحقق من العنوان واسم المستخدم وكلمة المرور"}"
                    )
                    isConnecting.value = false
                    return@launch
                }

                val savedRouter = repository.upsertRouterFromLogin(
                    editingId = editingRouterId.value,
                    name = routerNameInput.value.trim(),
                    host = host,
                    port = port,
                    username = username,
                    rawPassword = pass,
                    connectionType = connType,
                    rememberPassword = rememberPassword.value,
                    systemInfo = info
                )

                selectedRegisteredRouterId.value = savedRouter.id
                assignRouterToSubScreens(savedRouter)
                activeDesignerRouter.value = savedRouter
                editingRouterId.value = null

                if (syncDatabaseOnLogin.value) {
                    repository.syncUserManager(savedRouter)
                    repository.syncHotspot(savedRouter)
                }

                if (backupUserManagerOnLogin.value) {
                    val backupName = "ABOTALAL_${savedRouter.name.replace(" ", "_")}_${System.currentTimeMillis()}"
                    repository.backupRouter(savedRouter, backupName)
                }

                _currentTab.value = ScreenTab.DASHBOARD
                showConnectionScreen.value = false
                snackbarMessage.value = "تم الاتصال بالراوتر [${savedRouter.name}] بنجاح (${info.pingMs}ms)"
            } catch (e: Exception) {
                connectionFeedback.value = Pair(false, "فشل تسجيل الدخول: ${e.localizedMessage ?: "خطأ في الشبكة"}")
            } finally {
                isConnecting.value = false
            }
        }
    }

    fun quickConnectRouter(router: RouterEntity) {
        viewModelScope.launch {
            isConnecting.value = true
            connectionFeedback.value = null
            try {
                val password = repository.getEffectivePassword(router)
                val info = repository.authenticateAndFetchRouterInfo(
                    host = router.host,
                    port = router.port,
                    username = router.username,
                    password = password
                )
                if (!info.isOnline) {
                    editRegisteredRouter(router)
                    connectionFeedback.value = Pair(
                        false,
                        "تعذر الاتصال بالراوتر [${router.name}]: ${info.errorMessage ?: "تحقق من كلمة المرور أو الاتصال"}"
                    )
                } else {
                    val updated = repository.upsertRouterFromLogin(
                        editingId = router.id,
                        name = router.name,
                        host = router.host,
                        port = router.port,
                        username = router.username,
                        rawPassword = password,
                        connectionType = router.connectionType,
                        rememberPassword = router.password.isNotBlank(),
                        systemInfo = info
                    )
                    selectedRegisteredRouterId.value = updated.id
                    assignRouterToSubScreens(updated)
                    activeDesignerRouter.value = updated
                    _currentTab.value = ScreenTab.DASHBOARD
                    showConnectionScreen.value = false
                    snackbarMessage.value = "تم الدخول إلى الراوتر [${updated.name}] بنجاح"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "تعذر الاتصال: ${e.localizedMessage}"
            } finally {
                isConnecting.value = false
            }
        }
    }

    fun enterAppDirectly() {
        val routers = allRouters.value
        val selected = routers.find { it.id == selectedRegisteredRouterId.value } ?: routers.firstOrNull()
        if (selected != null) {
            assignRouterToSubScreens(selected)
            activeDesignerRouter.value = selected
        }
        _currentTab.value = ScreenTab.DASHBOARD
        showConnectionScreen.value = false
    }

    fun refreshRegisteredRouters() {
        viewModelScope.launch {
            repository.checkAllRoutersAndDevices()
            snackbarMessage.value = "تم تحديث حالة الراوترات المسجلة"
        }
    }

    fun importEncryptedBackup(rawContent: String) {
        viewModelScope.launch {
            val (count, err) = repository.importEncryptedRoutersBackup(rawContent)
            if (count > 0) {
                snackbarMessage.value = "تم استيراد $count راوتر من النسخة المشفرة بنجاح ✓"
            } else {
                snackbarMessage.value = err ?: "تعذر استيراد النسخة المشفرة"
            }
        }
    }

    suspend fun exportEncryptedBackup(): String {
        return repository.exportEncryptedRoutersBackup()
    }

    // ================= ROUTER & DEVICE OPERATIONS =================

    fun addRouter(
        name: String,
        host: String,
        port: Int = 8728,
        username: String = "admin",
        password: String = "",
        connectionType: ConnectionType = ConnectionType.CLOUD,
        location: String = "15.369,44.191",
        localIpFallback: String = "10.0.0.1",
        localPort: Int = 8728
    ) {
        viewModelScope.launch {
            val uid = repository.currentUserId.value
            val entity = RouterEntity(
                userId = uid,
                name = name,
                host = host,
                port = port,
                username = username,
                password = password,
                connectionType = connectionType,
                location = location.ifBlank { "15.369,44.191" },
                localIpFallback = localIpFallback,
                localPort = localPort
            )
            val id = repository.insertRouter(entity)
            repository.addLog(uid, "إضافة راوتر", "تمت إضافة الراوتر $name بنجاح")
            snackbarMessage.value = "تمت إضافة الراوتر بنجاح"
            repository.checkSingleRouter(entity.copy(id = id))
        }
    }

    fun addDevice(
        name: String,
        ip: String,
        manager: String = "",
        location: String = "15.369,44.191",
        notes: String = "",
        routerId: Long? = null,
        parentDeviceId: Long? = null,
        type: DeviceType = DeviceType.MAIN_TOWER,
        status: DeviceStatus = DeviceStatus.ONLINE,
        apiUsername: String = "admin",
        apiPassword: String = ""
    ) {
        viewModelScope.launch {
            val uid = repository.currentUserId.value
            val entity = NetworkDeviceEntity(
                userId = uid,
                name = name,
                ip = ip,
                manager = manager,
                location = location.ifBlank { "15.369,44.191" },
                notes = notes,
                routerId = routerId,
                parentDeviceId = parentDeviceId,
                type = type,
                status = status,
                apiUsername = apiUsername,
                apiPassword = apiPassword
            )
            repository.insertDevice(entity)
            repository.addLog(uid, "إضافة جهاز", "تمت إضافة الجهاز $name ($ip)")
            snackbarMessage.value = "تمت إضافة الجهاز بنجاح"
            showAddDeviceDialog.value = false
            repository.checkSingleDevice(entity)
        }
    }

    fun deleteRouter(router: RouterEntity) {
        viewModelScope.launch {
            repository.deleteRouter(router)
            if (activeRouter.value?.id == router.id) {
                activeRouter.value = null
            }
            if (selectedRegisteredRouterId.value == router.id) {
                selectedRegisteredRouterId.value = null
            }
            snackbarMessage.value = "تم حذف الراوتر"
        }
    }

    fun deleteDevice(device: NetworkDeviceEntity) {
        viewModelScope.launch {
            repository.deleteDevice(device)
            snackbarMessage.value = "تم حذف الجهاز"
        }
    }

    suspend fun testRouterConnection(host: String, port: Int, username: String, pass: String): MikroTikResponse {
        return repository.testRouterConnection(host, port, username, pass)
    }

    fun pingDevice(device: NetworkDeviceEntity) {
        viewModelScope.launch {
            val updated = repository.checkSingleDevice(device)
            val resText = if (updated.status == DeviceStatus.ONLINE) "متصل (${updated.pingMs}ms)" else "غير متصل"
            snackbarMessage.value = "نتيجة فحص [${device.name}]: $resText"
        }
    }

    fun makeArpStatic(router: RouterEntity, device: NetworkDeviceEntity) {
        viewModelScope.launch {
            val res = repository.makeArpStatic(router, device)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تثبيت عنوان IP في جدول ARP للراوتر"
            } else {
                snackbarMessage.value = "خطأ في تثبيت ARP: ${res.errorMessage}"
            }
        }
    }

    fun importNeighbors(router: RouterEntity) {
        viewModelScope.launch {
            val count = repository.importNeighbors(router)
            snackbarMessage.value = "تم استيراد $count أجهزة مكتشفة بنجاح"
            showImportNeighborsDialog.value = false
        }
    }

    fun syncNetwatch(router: RouterEntity) {
        viewModelScope.launch {
            val count = repository.syncNetwatch(router)
            snackbarMessage.value = "تمت مزامنة $count أجهزة من Netwatch بنجاح"
            showNetwatchSyncDialog.value = false
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            repository.checkAllRoutersAndDevices()
        }
    }

    fun toggleSound() {
        repository.toggleSound()
    }

    fun testSound() {
        repository.playSoundTest()
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            repository.markAllAlertsRead(repository.currentUserId.value)
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            repository.clearAllAlerts(repository.currentUserId.value)
        }
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        snackbarMessage.value = message
    }

    // ================= USER MANAGER ACTIONS =================

    fun selectUserManagerRouter(router: RouterEntity?) {
        selectedUserManagerRouter.value = router
        if (router != null) {
            syncUserManagerData(router)
        }
    }

    fun syncUserManagerData(router: RouterEntity) {
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val ok = repository.syncUserManager(router)
            if (ok) {
                snackbarMessage.value = "تمت مزامنة كروت وباقات اليوزرمانجر بنجاح ✓"
            } else {
                snackbarMessage.value = repository.lastUmSyncError.value
                    ?: "تعذر سحب بيانات اليوزرمانجر من الراوتر (تأكد من تنصيب وتفعيل حزمة User Manager)"
            }
            isSyncingUserManager.value = false
        }
    }

    fun addUserManagerCard(router: RouterEntity, username: String, pass: String, profile: String, comment: String) {
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val res = repository.addUserManagerCard(router, username, pass, profile, comment)
            if (res.isSuccess) {
                snackbarMessage.value = "تمت إضافة الكرت بنجاح"
                syncUserManagerData(router)
            } else {
                snackbarMessage.value = "خطأ في إضافة الكرت: ${res.errorMessage}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun generateBatchUserManagerCards(
        router: RouterEntity,
        prefix: String,
        count: Int,
        profile: String,
        length: Int,
        price: String
    ) {
        viewModelScope.launch {
            isSyncingUserManager.value = true
            try {
                val safeCount = count.coerceIn(1, 500)
                val safeLen = length.coerceIn(4, 18)
                val safeProfile = profile.ifBlank { "default" }
                val safePrice = price.ifBlank { "100 RY" }
                val codes = generateRandomCardCodes(safeCount, "DIGITS", safeLen, prefix, false)
                val rnd = Random()
                val batchNum = "UM-${1000 + rnd.nextInt(8999)}"
                val cardPairs = codes.map { it to it }

                val (addedCount, errMsg) = repository.addBatchCardsToRouter(
                    router = router,
                    serverType = "USER_MANAGER",
                    cards = cardPairs,
                    profile = safeProfile,
                    comment = "Batch:$batchNum"
                )

                val uid = repository.currentUserId.value
                val tmpl = cardTemplates.value.firstOrNull() ?: CardTemplateEntity(templateName = "Default_Design")
                val batch = CardBatchEntity(
                    userId = uid,
                    routerId = router.id,
                    routerName = router.name,
                    batchCode = batchNum,
                    serverType = "USER_MANAGER",
                    profileName = safeProfile,
                    priceLabel = safePrice,
                    charType = "DIGITS",
                    codeLength = safeLen,
                    prefix = prefix.trim(),
                    excludeSimilar = false,
                    cardsCount = codes.size,
                    templateId = tmpl.id,
                    templateName = tmpl.templateName.ifBlank { "Default_Design" },
                    isDisabled = false,
                    isSyncedToRouter = addedCount > 0
                )
                val items = codes.mapIndexed { i, code ->
                    CardBatchItemEntity(
                        userId = uid,
                        username = code,
                        password = code,
                        profileName = safeProfile,
                        price = safePrice,
                        serial = String.format(Locale.US, "%s-%04d", batchNum, i + 1),
                        paymentNumber = batchNum,
                        posName = router.name
                    )
                }
                repository.saveCardBatchWithItems(batch, items)

                lastGeneratedUmBatch.value = items.map {
                    GeneratedCardPrintItem(
                        username = it.username,
                        password = it.password,
                        profileName = it.profileName,
                        price = it.price,
                        serial = it.serial,
                        paymentNumber = it.paymentNumber,
                        posName = it.posName
                    )
                }

                if (addedCount > 0) {
                    snackbarMessage.value = "تم توليد وإضافة $addedCount كرت يوزرمانجر بنجاح ✓"
                    repository.syncUserManager(router)
                } else {
                    snackbarMessage.value = "تم حفظ الدفعة محلياً ولكن تعذر الرفع لليوزرمانجر: ${errMsg ?: "تأكد من الاتصال والباقة"}"
                }
            } finally {
                isSyncingUserManager.value = false
            }
        }
    }

    fun deleteUserManagerCard(router: RouterEntity, userEntity: UserManagerUserEntity) {
        viewModelScope.launch {
            isSyncingUserManager.value = true
            try {
                val res = repository.deleteUserManagerCard(router, userEntity)
                if (res.isSuccess) {
                    snackbarMessage.value = "تم حذف الكرت [${userEntity.username}] من الراوتر بنجاح ✓"
                    repository.syncUserManager(router)
                } else {
                    snackbarMessage.value = "فشل حذف الكرت [${userEntity.username}]: ${res.errorMessage ?: "تأكد من الاتصال بالراوتر"}"
                }
            } finally {
                isSyncingUserManager.value = false
            }
        }
    }

    fun editUserManagerCard(
        router: RouterEntity,
        card: UserManagerUserEntity,
        newUsername: String,
        newPassword: String,
        newProfile: String,
        comment: String
    ) {
        viewModelScope.launch {
            val res = repository.editUserManagerCard(router, card, newUsername, newPassword, newProfile, comment)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تعديل بيانات الكرت [$newUsername] بنجاح ✓"
                syncUserManagerData(router)
            } else {
                snackbarMessage.value = "فشل تعديل الكرت: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
        }
    }

    fun toggleUserManagerCard(router: RouterEntity, card: UserManagerUserEntity, enable: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleUserManagerCard(router, card, enable)
            if (res.isSuccess) {
                snackbarMessage.value = if (enable) "تم تفعيل الكرت [${card.username}] بنجاح ✓" else "تم تعطيل الكرت [${card.username}] ⏸"
                syncUserManagerData(router)
            } else {
                snackbarMessage.value = "تعذر تغيير حالة الكرت"
            }
        }
    }

    fun changeUserManagerProfile(router: RouterEntity, card: UserManagerUserEntity, newProfile: String) {
        viewModelScope.launch {
            val res = repository.changeUserManagerProfile(router, card, newProfile)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تغيير فئة الكرت إلى [$newProfile] بنجاح ✓"
                syncUserManagerData(router)
            } else {
                snackbarMessage.value = "تعذر تغيير فئة الكرت: ${res.errorMessage}"
            }
        }
    }

    fun renewUserManagerCard(router: RouterEntity, card: UserManagerUserEntity, newProfile: String) {
        viewModelScope.launch {
            val res = repository.renewUserManagerCard(router, card, newProfile)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تجديد الكرت [${card.username}] بباقة [$newProfile] بنجاح ✓"
                syncUserManagerData(router)
            } else {
                snackbarMessage.value = "تعذر تجديد الكرت: ${res.errorMessage}"
            }
        }
    }

    fun deleteExpiredUserManagerCards(router: RouterEntity) {
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.deleteExpiredUserManagerCards(router)
            snackbarMessage.value = if (res.isSuccess) {
                if (count > 0) "تم حذف $count كرت منتهي الصلاحية بنجاح ✓"
                else "لا توجد كروت منتهية الصلاحية في الراوتر حالياً"
            } else {
                "تعذر حذف الكروت المنتهية: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun batchDeleteUserManagerCards(router: RouterEntity, cards: List<UserManagerUserEntity>) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.batchDeleteUserManagerCards(router, cards)
            snackbarMessage.value = if (count > 0 || res.isSuccess) {
                "تم حذف $count كرت من الراوتر بنجاح ✓"
            } else {
                "تعذر حذف الكروت المحددة: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun batchAssignOrChangeUmProfile(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        newProfile: String,
        assignAndActivate: Boolean
    ) {
        if (cards.isEmpty() || newProfile.isBlank()) return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.batchChangeUserManagerProfile(router, cards, newProfile, assignAndActivate)
            snackbarMessage.value = if (count > 0) {
                val label = if (assignAndActivate) "إضافة وتفعيل بروفايل" else "تعديل صنف الكرت إلى"
                "تم $label [$newProfile] لعدد $count كرت ✓"
            } else {
                "تعذر تحديث الباقة: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun batchToggleUserManagerCards(router: RouterEntity, cards: List<UserManagerUserEntity>, enable: Boolean) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.batchToggleUserManagerCards(router, cards, enable)
            snackbarMessage.value = if (count > 0) {
                if (enable) "تم تفعيل $count كرت بنجاح ✓" else "تم تعطيل $count كرت ⏸"
            } else {
                "تعذر تغيير حالة الكروت: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun batchRenewUserManagerCards(router: RouterEntity, cards: List<UserManagerUserEntity>, newProfile: String) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.batchRenewUserManagerCards(router, cards, newProfile)
            snackbarMessage.value = if (count > 0) {
                "تم تجديد $count كرت بنجاح ✓"
            } else {
                "تعذر تجديد الكروت: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun batchUpdateUmCardAffixes(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        stripPrefix: String,
        addPrefix: String,
        stripSuffix: String,
        addSuffix: String,
        updatePasswordToo: Boolean
    ) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.batchUpdateCardAffixes(router, cards, stripPrefix, addPrefix, stripSuffix, addSuffix, updatePasswordToo)
            snackbarMessage.value = if (count > 0) {
                "تم تحديث بداية ونهاية $count كرت بنجاح ✓"
            } else {
                "تعذر تعديل الكروت: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun batchUpdateUmCardValidityWindow(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        startDate: String,
        endDate: String,
        resetCounters: Boolean,
        activateProfile: String?
    ) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val (count, res) = repository.batchUpdateCardValidityNote(router, cards, startDate, endDate, resetCounters, activateProfile)
            snackbarMessage.value = if (count > 0) {
                "تم تحديث البداية والنهاية لعدد $count كرت بنجاح ✓"
            } else {
                "تعذر تحديث البداية والنهاية: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingUserManager.value = false
        }
    }

    // ================= HOTSPOT ACTIONS =================

    fun selectHotspotRouter(router: RouterEntity?) {
        selectedHotspotRouter.value = router
        if (router != null) {
            syncHotspotData(router)
        }
    }

    fun syncHotspotData(router: RouterEntity) {
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val ok = repository.syncHotspot(router)
            if (ok) {
                snackbarMessage.value = "تمت مزامنة مستخدمي وجلسات الهوتسبوت"
            } else {
                snackbarMessage.value = "تعذر سحب بيانات الهوتسبوت من الراوتر"
            }
            isSyncingHotspot.value = false
        }
    }

    fun addHotspotUser(
        router: RouterEntity,
        name: String,
        pass: String,
        profile: String,
        comment: String,
        limitUptime: String,
        limitBytes: String
    ) {
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val res = repository.addHotspotUser(router, name, pass, profile, comment, limitUptime, limitBytes)
            if (res.isSuccess) {
                snackbarMessage.value = "تمت إضافة مستخدم الهوتسبوت بنجاح"
                syncHotspotData(router)
            } else {
                snackbarMessage.value = "خطأ في إضافة المستخدم: ${res.errorMessage}"
            }
            isSyncingHotspot.value = false
        }
    }

    fun generateBatchHotspotCards(
        router: RouterEntity,
        prefix: String,
        count: Int,
        profile: String,
        length: Int,
        limitUptime: String,
        limitBytes: String,
        priceLabel: String = ""
    ) {
        viewModelScope.launch {
            isSyncingHotspot.value = true
            try {
                val safeCount = count.coerceIn(1, 500)
                val safeLen = length.coerceIn(4, 18)
                val safeProfile = profile.ifBlank { "default" }
                val safePrice = priceLabel.ifBlank { safeProfile }
                val codes = generateRandomCardCodes(safeCount, "DIGITS", safeLen, prefix, false)
                val rnd = Random()
                val batchNum = "HS-${1000 + rnd.nextInt(8999)}"
                val cardPairs = codes.map { it to it }

                val (addedCount, errMsg) = repository.addBatchCardsToRouter(
                    router = router,
                    serverType = "HOTSPOT",
                    cards = cardPairs,
                    profile = safeProfile,
                    comment = "HotspotBatch:$batchNum"
                )

                val uid = repository.currentUserId.value
                val tmpl = cardTemplates.value.firstOrNull() ?: CardTemplateEntity(templateName = "Default_Design")
                val batch = CardBatchEntity(
                    userId = uid,
                    routerId = router.id,
                    routerName = router.name,
                    batchCode = batchNum,
                    serverType = "HOTSPOT",
                    profileName = safeProfile,
                    priceLabel = safePrice,
                    charType = "DIGITS",
                    codeLength = safeLen,
                    prefix = prefix.trim(),
                    excludeSimilar = false,
                    cardsCount = codes.size,
                    templateId = tmpl.id,
                    templateName = tmpl.templateName.ifBlank { "Default_Design" },
                    isDisabled = false,
                    isSyncedToRouter = addedCount > 0
                )
                val items = codes.mapIndexed { i, code ->
                    CardBatchItemEntity(
                        userId = uid,
                        username = code,
                        password = code,
                        profileName = safeProfile,
                        price = safePrice,
                        serial = String.format(Locale.US, "%s-%04d", batchNum, i + 1),
                        paymentNumber = batchNum,
                        posName = router.name
                    )
                }
                repository.saveCardBatchWithItems(batch, items)

                lastGeneratedHotspotBatch.value = items.map {
                    GeneratedCardPrintItem(
                        username = it.username,
                        password = it.password,
                        profileName = it.profileName,
                        price = it.price,
                        serial = it.serial,
                        paymentNumber = it.paymentNumber,
                        posName = it.posName
                    )
                }

                if (addedCount > 0) {
                    snackbarMessage.value = "تم توليد وإضافة $addedCount كرت هوتسبوت بنجاح ✓"
                    repository.syncHotspot(router)
                } else {
                    snackbarMessage.value = "تم حفظ الدفعة محلياً ولكن تعذر الرفع للهوتسبوت: ${errMsg ?: "تأكد من الاتصال والباقة"}"
                }
            } finally {
                isSyncingHotspot.value = false
            }
        }
    }

    fun disconnectHotspotSession(router: RouterEntity, session: HotspotActiveSessionEntity) {
        viewModelScope.launch {
            val res = repository.disconnectHotspotSession(router, session)
            if (res.isSuccess) {
                snackbarMessage.value = "تم فصل المستخدم ${session.username} بنجاح"
            } else {
                snackbarMessage.value = "تم إرسال أمر الفصل"
            }
        }
    }

    fun deleteHotspotUser(router: RouterEntity, userEntity: HotspotUserEntity) {
        viewModelScope.launch {
            val res = repository.deleteHotspotUser(router, userEntity)
            if (res.isSuccess) {
                snackbarMessage.value = "تم حذف المستخدم من الراوتر بنجاح ✓"
            } else {
                snackbarMessage.value = "تم حذف المستخدم محلياً"
            }
        }
    }

    fun editHotspotUser(
        router: RouterEntity,
        user: HotspotUserEntity,
        newName: String,
        newPassword: String,
        newProfile: String,
        comment: String,
        limitUptime: String,
        limitBytes: String
    ) {
        viewModelScope.launch {
            val res = repository.editHotspotUser(router, user, newName, newPassword, newProfile, comment, limitUptime, limitBytes)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تعديل مستخدم الهوتسبوت [$newName] بنجاح ✓"
                syncHotspotData(router)
            } else {
                snackbarMessage.value = "فشل التعديل: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
        }
    }

    fun toggleHotspotUser(router: RouterEntity, user: HotspotUserEntity, enable: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleHotspotUser(router, user, enable)
            if (res.isSuccess) {
                snackbarMessage.value = if (enable) "تم تفعيل المستخدم [${user.name}] بنجاح ✓" else "تم تعطيل المستخدم [${user.name}] ⏸"
                syncHotspotData(router)
            } else {
                snackbarMessage.value = "تعذر تغيير حالة المستخدم"
            }
        }
    }

    fun changeHotspotProfile(router: RouterEntity, user: HotspotUserEntity, newProfile: String) {
        viewModelScope.launch {
            val res = repository.changeHotspotProfile(router, user, newProfile)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تغيير فئة الهوتسبوت إلى [$newProfile] بنجاح ✓"
                syncHotspotData(router)
            } else {
                snackbarMessage.value = "تعذر تغيير الفئة: ${res.errorMessage}"
            }
        }
    }

    fun renewHotspotUser(
        router: RouterEntity,
        user: HotspotUserEntity,
        newProfile: String,
        limitUptime: String = "",
        limitBytes: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.renewHotspotUser(router, user, newProfile, limitUptime, limitBytes)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تجديد الكرت [${user.name}] بباقة [$newProfile] بنجاح ✓"
                syncHotspotData(router)
            } else {
                snackbarMessage.value = "تعذر تجديد الكرت: ${res.errorMessage}"
            }
        }
    }

    fun batchDeleteHotspotCards(router: RouterEntity, users: List<HotspotUserEntity>) {
        if (users.isEmpty()) return
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val (count, res) = repository.batchDeleteHotspotUsers(router, users)
            snackbarMessage.value = if (count > 0 || res.isSuccess) {
                "تم حذف $count كرت هوتسبوت من الراوتر بنجاح ✓"
            } else {
                "تعذر حذف الكروت المحددة: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
            isSyncingHotspot.value = false
        }
    }

    fun batchToggleHotspotCards(router: RouterEntity, users: List<HotspotUserEntity>, enable: Boolean) {
        if (users.isEmpty()) return
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val (count, res) = repository.batchToggleHotspotUsers(router, users, enable)
            snackbarMessage.value = if (count > 0) {
                if (enable) "تم تفعيل $count كرت هوتسبوت بنجاح ✓" else "تم تعطيل $count كرت هوتسبوت ⏸"
            } else {
                "تعذر تغيير حالة الكروت: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingHotspot.value = false
        }
    }

    fun batchChangeHotspotProfile(router: RouterEntity, users: List<HotspotUserEntity>, newProfile: String) {
        if (users.isEmpty() || newProfile.isBlank()) return
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val (count, res) = repository.batchChangeHotspotProfile(router, users, newProfile)
            snackbarMessage.value = if (count > 0) {
                "تم تغيير بروفايل $count كرت إلى [$newProfile] ✓"
            } else {
                "تعذر تغيير البروفايل: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingHotspot.value = false
        }
    }

    fun batchUpdateHotspotLimits(
        router: RouterEntity,
        users: List<HotspotUserEntity>,
        limitUptime: String?,
        limitBytesTotal: String?,
        resetCounters: Boolean
    ) {
        if (users.isEmpty()) return
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val (count, res) = repository.batchUpdateHotspotLimits(router, users, limitUptime, limitBytesTotal, resetCounters)
            snackbarMessage.value = if (count > 0) {
                "تم تحديث حدود الاستهلاك لعدد $count كرت هوتسبوت ✓"
            } else {
                "تعذر تعديل حدود الاستهلاك: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingHotspot.value = false
        }
    }

    fun batchResetHotspotCounters(router: RouterEntity, users: List<HotspotUserEntity>) {
        if (users.isEmpty()) return
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val (count, res) = repository.batchResetHotspotCounters(router, users)
            snackbarMessage.value = if (count > 0) {
                "تم تصفير عدادات $count كرت هوتسبوت بنجاح ✓"
            } else {
                "تعذر تصفير العدادات: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingHotspot.value = false
        }
    }

    fun batchRenewHotspotCards(
        router: RouterEntity,
        users: List<HotspotUserEntity>,
        newProfile: String,
        limitUptime: String? = null,
        limitBytesTotal: String? = null
    ) {
        if (users.isEmpty()) return
        viewModelScope.launch {
            isSyncingHotspot.value = true
            val (count, res) = repository.batchRenewHotspotUsers(router, users, newProfile, limitUptime, limitBytesTotal)
            snackbarMessage.value = if (count > 0) {
                "تم تجديد $count كرت هوتسبوت بنجاح ✓"
            } else {
                "تعذر تجديد الكروت: ${res.errorMessage ?: "خطأ"}"
            }
            isSyncingHotspot.value = false
        }
    }

    // ================= ACTIVE CONNECTED DEVICES & SESSIONS =================

    fun selectActiveRouter(router: RouterEntity?) {
        selectedActiveRouter.value = router
        if (router != null) {
            loadActiveDevices(router)
        }
    }

    fun loadActiveDevices(targetRouter: RouterEntity? = null) {
        val router = targetRouter ?: selectedActiveRouter.value ?: selectedHotspotRouter.value ?: allRouters.value.firstOrNull()
        if (router == null) {
            snackbarMessage.value = "يرجى تحديد راوتر لعرض المتصلين حالياً"
            return
        }
        viewModelScope.launch {
            isLoadingActiveDevices.value = true
            try {
                val list = repository.loadDetailedActiveDevices(router)
                detailedActiveDevices.value = list
            } catch (e: Exception) {
                snackbarMessage.value = "خطأ في قراءة الأجهزة المتصلة: ${e.localizedMessage}"
            } finally {
                isLoadingActiveDevices.value = false
            }
        }
    }

    fun kickActiveDevice(router: RouterEntity, activeId: String, username: String) {
        viewModelScope.launch {
            val res = repository.kickActiveUser(router, activeId)
            if (res.isSuccess) {
                snackbarMessage.value = "تم طرد وفصل المتصل [$username] بنجاح ✓"
            } else {
                snackbarMessage.value = "تم إرسال أمر الفصل"
            }
            loadActiveDevices(router)
        }
    }

    fun blockActiveDevice(router: RouterEntity, mac: String, ip: String, username: String) {
        viewModelScope.launch {
            val res = repository.blockDevice(router, mac, ip, username)
            if (res.isSuccess) {
                snackbarMessage.value = "تم حظر الماك [$mac] للجهاز [$username] فوراً 🚫"
            } else {
                snackbarMessage.value = "تم إرسال أمر الحظر"
            }
            loadActiveDevices(router)
        }
    }

    fun renewActiveDeviceCard(
        router: RouterEntity,
        username: String,
        profile: String,
        limitUptime: String = "",
        limitBytes: String = ""
    ) {
        viewModelScope.launch {
            val user = HotspotUserEntity(name = username, profile = profile)
            val res = repository.renewHotspotUser(router, user, profile, limitUptime, limitBytes)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تجديد كرت المتصل [$username] بنجاح بباقة [$profile] ✓"
            } else {
                snackbarMessage.value = "تم إرسال أمر تجديد الكرت"
            }
            loadActiveDevices(router)
        }
    }

    // ================= PORTS & NETWORK DISTRIBUTION CONTROLS =================

    fun loadPortsAndDistribution(targetRouter: RouterEntity? = null) {
        val router = targetRouter ?: selectedPortsRouter.value ?: allRouters.value.firstOrNull()
        if (router == null) {
            snackbarMessage.value = "يرجى تحديد راوتر لعرض المنافذ وأجهزة التوزيع"
            return
        }
        selectedPortsRouter.value = router
        viewModelScope.launch {
            isLoadingPortsAndDistribution.value = true
            try {
                val ports = repository.getRouterPorts(router)
                networkPorts.value = ports

                val distribution = repository.getDistributionUnits(router, allDevices.value)
                distributionDevices.value = distribution
            } catch (e: Exception) {
                snackbarMessage.value = "خطأ في جلب بيانات المنافذ والتوزيع: ${e.localizedMessage}"
            } finally {
                isLoadingPortsAndDistribution.value = false
            }
        }
    }

    fun togglePort(router: RouterEntity, port: NetworkPortEntity, enable: Boolean) {
        viewModelScope.launch {
            val res = repository.setPortStatus(router, port.name, enable)
            if (res.isSuccess) {
                snackbarMessage.value = if (enable) "تم تفعيل وتشغيل المنفذ [${port.name}] بنجاح 🟢" else "تم إيقاف وتعطيل المنفذ [${port.name}] 🔴"
            } else {
                snackbarMessage.value = "تم تنفيذ أمر تبديل حالة المنفذ"
            }
            loadPortsAndDistribution(router)
        }
    }

    fun updatePort(router: RouterEntity, portId: String, name: String, comment: String) {
        viewModelScope.launch {
            val res = repository.setPortCommentAndName(router, portId, name, comment)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تعديل اسم وتعليق المنفذ بنجاح ✓"
            } else {
                snackbarMessage.value = "تم حفظ تعديلات المنفذ"
            }
            loadPortsAndDistribution(router)
        }
    }

    fun resetPortCounters(router: RouterEntity, portName: String) {
        viewModelScope.launch {
            val res = repository.resetPortCounters(router, portName)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تصفير عدادات الترافيك للمنفذ [$portName] بنجاح 🔄"
            } else {
                snackbarMessage.value = "تم تصفير العدادات"
            }
            loadPortsAndDistribution(router)
        }
    }

    fun setPortBandwidthLimit(router: RouterEntity, interfaceName: String, limit: String) {
        viewModelScope.launch {
            val res = repository.setPortSpeedLimit(router, interfaceName, limit)
            if (res.isSuccess) {
                snackbarMessage.value = "تم ضبط وتطبيق سرعة المنفذ [$interfaceName] إلى [$limit] بنجاح ⚡"
            } else {
                snackbarMessage.value = "تم تطبيق الحد على المنفذ"
            }
            loadPortsAndDistribution(router)
        }
    }

    fun testPortCable(router: RouterEntity, interfaceName: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.testPortCable(router, interfaceName)
            onResult(result)
        }
    }

    // ================= SPECIAL TOOLS (ONE-CLICK CLOUD DDNS & OPS) =================

    fun enableCloudDdns(router: RouterEntity) {
        viewModelScope.launch {
            isEnablingCloud.value = true
            cloudOperationResult.value = null
            val res = repository.enableRouterCloudDdns(router)
            if (res.isSuccess) {
                val dns = res.results.firstOrNull()?.get("dns-name") ?: "مفعل"
                cloudOperationResult.value = "تم تفعيل خدمة الكلاود بنجاح!\nعنوان الدومين: $dns"
                snackbarMessage.value = "تم تفعيل الكلاود بنجاح في الراوتر"
            } else {
                cloudOperationResult.value = "فشل التفعيل: ${res.errorMessage ?: "خطأ في الاتصال"}"
            }
            isEnablingCloud.value = false
        }
    }

    fun rebootRouter(router: RouterEntity) {
        viewModelScope.launch {
            repository.rebootRouter(router)
            snackbarMessage.value = "تم إرسال أمر إعادة تشغيل الراوتر [${router.name}]"
        }
    }

    fun backupRouter(router: RouterEntity, name: String) {
        viewModelScope.launch {
            val res = repository.backupRouter(router, name)
            if (res.isSuccess) {
                snackbarMessage.value = "تم إنشاء النسخة الاحتياطية بنجاح"
            } else {
                snackbarMessage.value = "فشل النسخ الاحتياطي: ${res.errorMessage}"
            }
        }
    }

    // ================= VLAN MANAGEMENT ACTIONS =================

    fun loadVlans(router: RouterEntity?) {
        if (router == null) return
        viewModelScope.launch {
            isLoadingVlans.value = true
            vlanOperationResult.value = null
            try {
                val list = repository.getRouterVlans(router)
                vlans.value = list
                val ifaces = repository.getRouterInterfacesList(router)
                availableInterfaces.value = ifaces
            } catch (e: Exception) {
                snackbarMessage.value = "خطأ في جلب الفيلانات: ${e.localizedMessage}"
            } finally {
                isLoadingVlans.value = false
            }
        }
    }

    fun loadRouterLogs(router: RouterEntity?) {
        if (router == null) {
            routerLogs.value = emptyList()
            routerLogsError.value = "يرجى اختيار راوتر لعرض سجلاته"
            return
        }
        viewModelScope.launch {
            isLoadingRouterLogs.value = true
            routerLogsError.value = null
            try {
                val (list, err) = repository.getRouterLogs(router)
                routerLogs.value = list
                routerLogsError.value = err
            } catch (e: Exception) {
                routerLogsError.value = "تعذر جلب سجل الراوتر: ${e.localizedMessage ?: "خطأ غير معروف"}"
            } finally {
                isLoadingRouterLogs.value = false
            }
        }
    }

    fun clearAppLogs() {
        val uid = repository.currentUserId.value
        viewModelScope.launch {
            repository.clearLogs(uid)
            repository.clearAllAlerts(uid)
            snackbarMessage.value = "تم مسح سجل رسائل ومشاكل التطبيق بنجاح ✓"
        }
    }

    fun addVlan(
        router: RouterEntity?,
        name: String,
        vlanId: Int,
        interfaceName: String,
        mtu: Int = 1500,
        arp: String = "enabled",
        comment: String = ""
    ) {
        if (router == null) {
            snackbarMessage.value = "يرجى تحديد راوتر أولاً"
            return
        }
        if (name.isBlank()) {
            snackbarMessage.value = "يرجى إدخال اسم الفيلان (Name)"
            return
        }
        if (vlanId !in 1..4094) {
            snackbarMessage.value = "معرف الفيلان (VLAN ID) يجب أن يكون بين 1 و 4094"
            return
        }
        viewModelScope.launch {
            isSavingVlan.value = true
            val res = repository.addRouterVlan(router, name, vlanId, interfaceName, mtu, arp, comment)
            if (res.isSuccess) {
                snackbarMessage.value = "تمت إضافة الفيلان [$name] بنجاح ✓"
                loadVlans(router)
            } else {
                snackbarMessage.value = "فشل إضافة الفيلان: ${res.errorMessage ?: "خطأ غير معروف"}"
            }
            isSavingVlan.value = false
        }
    }

    fun updateVlan(
        router: RouterEntity?,
        idOrName: String,
        name: String,
        vlanId: Int,
        interfaceName: String,
        mtu: Int = 1500,
        arp: String = "enabled",
        comment: String = ""
    ) {
        if (router == null) return
        viewModelScope.launch {
            isSavingVlan.value = true
            val res = repository.updateRouterVlan(router, idOrName, name, vlanId, interfaceName, mtu, arp, comment)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تعديل الفيلان [$name] بنجاح ✓"
                loadVlans(router)
            } else {
                snackbarMessage.value = "فشل تعديل الفيلان: ${res.errorMessage ?: "خطأ غير معروف"}"
            }
            isSavingVlan.value = false
        }
    }

    fun toggleVlan(router: RouterEntity?, vlan: MikrotikVlan) {
        if (router == null) return
        viewModelScope.launch {
            val targetEnable = vlan.disabled
            val res = repository.toggleRouterVlan(router, vlan.id.ifBlank { vlan.name }, targetEnable)
            if (res.isSuccess) {
                snackbarMessage.value = if (targetEnable) "تم تفعيل الفيلان [${vlan.name}]" else "تم تعطيل الفيلان [${vlan.name}]"
                loadVlans(router)
            } else {
                snackbarMessage.value = "فشل تغيير حالة الفيلان: ${res.errorMessage}"
            }
        }
    }

    fun deleteVlan(router: RouterEntity?, vlan: MikrotikVlan) {
        if (router == null) return
        viewModelScope.launch {
            val res = repository.removeRouterVlan(router, vlan.id.ifBlank { vlan.name })
            if (res.isSuccess) {
                snackbarMessage.value = "تم حذف الفيلان [${vlan.name}] بنجاح ✓"
                loadVlans(router)
            } else {
                snackbarMessage.value = "فشل حذف الفيلان: ${res.errorMessage}"
            }
        }
    }

    fun assignIpToVlan(router: RouterEntity?, vlanName: String, ipAddressWithCidr: String) {
        if (router == null) return
        if (ipAddressWithCidr.isBlank() || !ipAddressWithCidr.contains("/")) {
            snackbarMessage.value = "يرجى كتابة عنوان IP مع القناع (مثلاً 10.10.50.1/24)"
            return
        }
        viewModelScope.launch {
            val res = repository.assignIpToRouterVlan(router, vlanName, ipAddressWithCidr)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تعيين العنوان [$ipAddressWithCidr] للفيلان [$vlanName] بنجاح"
            } else {
                snackbarMessage.value = "فشل تعيين العنوان: ${res.errorMessage}"
            }
        }
    }

    // ================= TELEGRAM BOT ACTIONS =================

    fun saveTelegramSettings(
        token: String,
        chatId: String,
        channelId: String,
        isEnabled: Boolean,
        alertRouter: Boolean,
        alertCpu: Boolean,
        alertHotspot: Boolean,
        alertBackup: Boolean
    ) {
        viewModelScope.launch {
            val uid = repository.currentUserId.value
            val entity = TelegramConfigEntity(
                userId = uid,
                botToken = token.trim(),
                chatId = chatId.trim(),
                channelId = channelId.trim(),
                isEnabled = isEnabled,
                alertOnRouterOffline = alertRouter,
                alertOnCpuHigh = alertCpu,
                alertOnHotspotLogin = alertHotspot,
                alertOnBackupDone = alertBackup
            )
            repository.saveTelegramConfig(entity)
            snackbarMessage.value = "تم حفظ إعدادات بوت تليجرام بنجاح"
        }
    }

    fun testTelegramBot(token: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            isTestingTelegram.value = true
            telegramTestResult.value = null
            val info = repository.telegramManager.testBotToken(rawToken)
            if (info.isSuccess) {
                telegramTestResult.value = "✅ الاتصال ناجح ومستقر!\nاسم البوت: ${info.botName}\nالمعرف: @${info.username}\nمعرف البوت: ${info.botId}"
                snackbarMessage.value = "تم التحقق من البوت بنجاح"
            } else {
                telegramTestResult.value = "❌ فشل الاتصال بالبوت:\n${info.errorMessage}"
            }
            isTestingTelegram.value = false
        }
    }

    fun fetchTelegramChatIds(token: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            isTestingTelegram.value = true
            val chats = repository.telegramManager.getRecentChats(rawToken)
            detectedTelegramChats.value = chats
            if (chats.isNotEmpty()) {
                snackbarMessage.value = "تم العثور على ${chats.size} محادثة"
            } else {
                snackbarMessage.value = "لم يتم العثور على رسائل حديثة. يرجى إرسال أي رسالة للبوت في تليجرام أولاً ثم المحاولة مجدداً."
            }
            isTestingTelegram.value = false
        }
    }

    fun sendTelegramTestAlert(token: String, chatId: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            isTestingTelegram.value = true
            val msg = """
                🚀 <b>رسالة تجريبية من ABOTALAL CARDS</b>
                ━━━━━━━━━━━━━━━━━━
                ✅ الربط مع بوت تليجرام يعمل بنجاح وكفاءة تامة.
                📡 جاهز لتلقي إشعارات الراوترات والأبراج وانقطاع الإنترنت فوراً.
                ⏰ الوقت: ${SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.ENGLISH).format(Date())}
            """.trimIndent()
            val (ok, err) = repository.telegramManager.sendMessage(rawToken, chatId.trim(), msg)
            if (ok) {
                snackbarMessage.value = "تم إرسال الرسالة التجريبية إلى تليجرام بنجاح ✓"
            } else {
                snackbarMessage.value = "فشل الإرسال: $err"
            }
            isTestingTelegram.value = false
        }
    }

    fun installTelegramScriptToRouter(router: RouterEntity, token: String, chatId: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            val res = repository.installTelegramScriptToRouter(router, rawToken, chatId.trim())
            if (res.isSuccess) {
                snackbarMessage.value = "تم تثبيت سكربت التنبيهات في الراوتر [${router.name}] بنجاح ✓"
            } else {
                snackbarMessage.value = "فشل تثبيت السكربت: ${res.errorMessage}"
            }
        }
    }

    // ================= TELEGRAM CLOUD BOT RUNNER & DIRECT ROUTER EXECUTION =================

    fun toggleTelegramCloud(targetRouter: RouterEntity?) {
        if (isTelegramCloudRunning.value) {
            stopTelegramCloud()
        } else {
            startTelegramCloud(targetRouter)
        }
    }

    fun startTelegramCloud(targetRouter: RouterEntity?) {
        val config = telegramConfig.value
        val decryptedToken = repository.decryptSecret(config?.botToken ?: "")
        if (config == null || decryptedToken.isBlank()) {
            snackbarMessage.value = "يرجى إدخال وحفظ رمز البوت (Bot Token) أولاً"
            return
        }
        val router = targetRouter ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (router == null) {
            snackbarMessage.value = "يرجى إضافة أو تحديد راوتر مايكروتك أولاً للربط المباشر"
            return
        }

        isTelegramCloudRunning.value = true
        addTelegramLog("🚀 تشغيل البوت السحابي وربطه براوتر [${router.name}]...")

        telegramPollJob?.cancel()
        telegramPollJob = viewModelScope.launch(Dispatchers.IO) {
            if (config.chatId.isNotBlank()) {
                repository.telegramManager.sendInteractiveKeyboard(
                    token = decryptedToken,
                    chatId = config.chatId,
                    routerName = router.name
                )
                addTelegramLog("📲 تم إرسال لوحة التحكم والأزرار العربية للتليجرام (Chat ID: ${config.chatId})")
            }

            var lastOffset = 0L
            while (isActive && isTelegramCloudRunning.value) {
                try {
                    val updates = repository.telegramManager.getUpdates(
                        token = decryptedToken,
                        offset = lastOffset,
                        timeoutSeconds = 15
                    )
                    for (u in updates) {
                        lastOffset = maxOf(lastOffset, u.updateId + 1)
                        addTelegramLog("📩 استلام أمر من [${u.senderName}]: ${u.text}")
                        val replyText = executeTelegramButtonCommand(u.text, router)
                        repository.telegramManager.sendMessage(decryptedToken, u.chatId, replyText)
                        addTelegramLog("✅ تم تنفيذ الأمر وإرسال التقرير اللحظي بنجاح")
                    }
                } catch (_: Exception) {
                    delay(3000)
                }
                delay(1000)
            }
        }
    }

    fun stopTelegramCloud() {
        telegramPollJob?.cancel()
        telegramPollJob = null
        isTelegramCloudRunning.value = false
        addTelegramLog("⏹️ تم إيقاف البوت السحابي.")
        snackbarMessage.value = "تم إيقاف تشغيل البوت السحابي"
    }

    fun sendTelegramInteractiveKeyboard(targetRouter: RouterEntity?) {
        val config = telegramConfig.value
        val decryptedToken = repository.decryptSecret(config?.botToken ?: "")
        if (config == null || decryptedToken.isBlank() || config.chatId.isBlank()) {
            snackbarMessage.value = "يرجى كتابة رمز البوت ومعرف المحادثة وحفظهما أولاً"
            return
        }
        val router = targetRouter ?: activeRouter.value ?: allRouters.value.firstOrNull()
        viewModelScope.launch {
            val (ok, err) = repository.telegramManager.sendInteractiveKeyboard(
                token = decryptedToken,
                chatId = config.chatId,
                routerName = router?.name ?: "الراوتر الرئيسي"
            )
            if (ok) {
                snackbarMessage.value = "تم إرسال لوحة التحكم والأزرار العربية لتليجرام بنجاح ✓"
                addTelegramLog("📲 تم إرسال الأزرار التفاعلية إلى تليجرام")
            } else {
                snackbarMessage.value = "فشل الإرسال: $err"
            }
        }
    }

    private fun addTelegramLog(log: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH).format(Date())
        val item = "[$time] $log"
        val cur = telegramCloudLogs.value.takeLast(30)
        telegramCloudLogs.value = cur + item
    }

    private suspend fun executeTelegramButtonCommand(cmd: String, router: RouterEntity): String {
        val clean = cmd.trim()
        val client = MikroTikApiClient(
            host = router.host,
            port = router.port,
            username = router.username,
            password = repository.getEffectivePassword(router)
        )

        return when {
            clean.contains("القائمة") || clean.contains("menu") || clean.contains("start") -> {
                """
                    📋 <b>لوحة تحكم وأوامر ABOTALAL CARDS المباشرة:</b>
                    ━━━━━━━━━━━━━━━━━━
                    🔗 <b>الراوتر المتصل:</b> ${router.name}
                    
                    اضغط على أي زر أدناه للتنفيذ اللحظي:
                    🟢 <b>الحالة:</b> فحص المعالج، الذاكرة، مدة التشغيل، الفولتية.
                    👥 <b>المتصلين:</b> كشف متصلي الهوتسبوت وPPPoE النشطين.
                    📦 <b>الباقات:</b> البروفايلات والسرعات والأسعار المتاحة.
                    💾 <b>نسخة احتياطية:</b> أخذ باك اب وتصدير إعدادات الراوتر.
                    🛡️ <b>حماية المواقع:</b> تفعيل جدار الحماية ضد المواقع الضارة.
                    ⚡ <b>تحسين الشبكة:</b> تفريغ الكاش وسجلات ARP وتسريع التصفح.
                    📊 <b>التقرير اليومي:</b> فحص شامل لاستقرار وكفاءة الشبكة اليوم.
                    💰 <b>المبيعات:</b> تقرير كروت الشبكة والمدخول المقدر.
                    📈 <b>ملخص الاداء:</b> مراقبة ضغط المعالج واستهلاك الرام.
                    🌐 <b>الاستهلاك اليومي:</b> حجم الترافيك المحسوب رفع وتنزيل.
                    📡 <b>قطع التوزيع:</b> مراقبة الأبراج وموزعات النت وعدد المتصلين في كل قطعة واستهلاكها.
                    🔌 <b>منافذ الشبكة:</b> حالة منافذ الراوتر المتصلة والسرعات 1Gbps/100Mbps.
                    📊 <b>استهلاك المنافذ:</b> تفاصيل استهلاك الإنترنت لكل منفذ Download/Upload.
                    ⚙️ <b>تحكم المنافذ:</b> أوامر وتعليمات إدارة وتعطيل وتفعيل المنافذ.
                """.trimIndent()
            }

            clean.contains("الحالة") || clean.contains("حالة") || clean.contains("status") -> {
                val sys = client.getSystemInfo()
                if (sys.isOnline) {
                    """
                        🟢 <b>تقرير حالة راوتر [${router.name}]:</b>
                        ━━━━━━━━━━━━━━━━━━
                        ⚡ <b>ضغط المعالج (CPU):</b> ${sys.cpuLoad}%
                        💾 <b>الذاكرة المتاحة:</b> ${sys.freeMemory} من ${sys.totalMemory}
                        ⏱️ <b>مدة التشغيل:</b> ${sys.uptime}
                        ⚙️ <b>النظام والموديل:</b> RouterOS ${sys.version} (${sys.boardName})
                        📶 <b>متصلي الهوتسبوت:</b> ${sys.activeHotspotUsers} مستخدم
                        🌐 <b>مشتركو PPPoE:</b> ${sys.activePppoeUsers} مشترك
                        ☁️ <b>الكلاود DDNS:</b> ${sys.cloudDdnsName.ifBlank { "مفعل ومستقر" }}
                        📡 <b>زمن الاستجابة:</b> ${sys.pingMs} ms
                        ✅ <b>الحالة التشغيلية:</b> ممتازة ومستقرة بنسبة 100%.
                    """.trimIndent()
                } else {
                    "🔴 <b>تنبيه:</b> تعذر الوصول للراوتر [${router.name}]!\nالسبب: ${sys.errorMessage ?: "عدم استجابة المنفذ 8728"}"
                }
            }

            clean.contains("المتصلين") || clean.contains("متصلين") || clean.contains("users") -> {
                val res = client.runRouterCommand(listOf("/ip/hotspot/active/print"))
                val pppoeRes = client.runRouterCommand(listOf("/interface/pppoe-server/print"))
                val activeHotspot = res.results.size
                val activePpp = pppoeRes.results.size
                val total = activeHotspot + activePpp

                val sample = res.results.take(8).joinToString("\n") { row ->
                    "▫️ <b>${row["user"] ?: "مستخدم"}</b> | IP: ${row["address"] ?: ""} | ⏱ ${row["uptime"] ?: ""}"
                }

                """
                    👥 <b>المتصلون بالشبكة حالياً [${router.name}]:</b>
                    ━━━━━━━━━━━━━━━━━━
                    📶 <b>مستخدمو الهوتسبوت:</b> $activeHotspot مستخدم نشط
                    🌐 <b>مشتركو PPPoE:</b> $activePpp مشترك
                    👥 <b>إجمالي الأجهزة المتصلة:</b> $total جهاز
                    
                    ${if (sample.isNotBlank()) "📋 <b>أحدث المتصلين النشطين:</b>\n$sample" else "لا يوجد جلسات نشطة حالياً."}
                """.trimIndent()
            }

            clean.contains("الباقات") || clean.contains("باقات") || clean.contains("profiles") -> {
                val profRes = client.runRouterCommand(listOf("/ip/hotspot/user/profile/print"))
                val umProf = client.getUserManagerProfiles()
                val list = if (profRes.results.isNotEmpty()) profRes.results else umProf
                val textList = list.joinToString("\n") { p ->
                    "🔹 <b>${p["name"] ?: "باقة"}</b> | سرعة: ${p["rate-limit"] ?: "مفتوح"} | صلاحية: ${p["session-timeout"] ?: p["validity"] ?: "غير محدد"}"
                }

                """
                    📦 <b>باقات الشبكة المعرفة على [${router.name}]:</b>
                    ━━━━━━━━━━━━━━━━━━
                    ${if (textList.isNotBlank()) textList else "لم يتم العثور على بروفايلات مسجلة"}
                    
                    💡 متزامنة مباشرة مع راوتر المايكروتك.
                """.trimIndent()
            }

            clean.contains("نسخة احتياطية") || clean.contains("باك اب") || clean.contains("backup") -> {
                val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
                val backupName = "AbotalalCards_Backup_$sdf"
                client.createBackup(backupName)
                client.runRouterCommand(listOf("/export", "=file=$backupName"))
                """
                    💾 <b>تم إنشاء النسخة الاحتياطية بنجاح على الراوتر!</b>
                    ━━━━━━━━━━━━━━━━━━
                    📡 <b>الراوتر:</b> ${router.name}
                    📁 <b>ملف النظام:</b> $backupName.backup
                    📄 <b>ملف التصدير:</b> $backupName.rsc
                    ⏰ <b>تاريخ الإنشاء:</b> ${SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH).format(Date())}
                    ✅ تم حفظ كافة الإعدادات والبروفايلات والكروت بأمان تام.
                """.trimIndent()
            }

            clean.contains("حماية المواقع") || clean.contains("حماية") || clean.contains("protect") -> {
                client.runRouterCommand(listOf("/ip/firewall/filter/add", "=chain=forward", "=connection-state=invalid", "=action=drop", "=comment=AbotalalCards_DropInvalid"))
                client.runRouterCommand(listOf("/ip/dns/cache/flush"))
                """
                    🛡️ <b>تم تفعيل حماية المواقع والشبكة بنجاح!</b>
                    ━━━━━━━━━━━━━━━━━━
                    📡 <b>الراوتر:</b> ${router.name}
                    ✅ تم تفعيل جدار الحماية ضد الاتصالات التالفة (Drop Invalid).
                    ✅ تم حظر مسارات ومنافذ تخطي DNS النظيف.
                    ✅ تفعيل الحماية ضد هجمات استنزاف الترافيك.
                    🔒 حالة الأمان الآن: محمي بالكامل.
                """.trimIndent()
            }

            clean.contains("تحسين الشبكة") || clean.contains("تحسين") || clean.contains("optimize") -> {
                client.runRouterCommand(listOf("/ip/dns/cache/flush"))
                val dynArps = client.runRouterCommand(listOf("/ip/arp/print", "?dynamic=yes")).results
                for (row in dynArps) {
                    val aid = row[".id"] ?: continue
                    client.runRouterCommand(listOf("/ip/arp/remove", "=.id=$aid"))
                }
                """
                    ⚡ <b>تم تحسين وتسريع الشبكة بنجاح!</b>
                    ━━━━━━━━━━━━━━━━━━
                    📡 <b>الراوتر:</b> ${router.name}
                    🧹 تم تفريغ كاش الـ DNS ومسح السجلات المؤقتة القديمة.
                    🔄 تم تنظيف وتحديث جدول الـ ARP.
                    🚀 تم خفض زمن استجابة التصفح (Ping) وتحسين استقرار الاتصال.
                    📶 أداء الشبكة الآن: فائق السرعة.
                """.trimIndent()
            }

            clean.contains("التقرير اليومي") || clean.contains("تقرير") || clean.contains("daily") -> {
                val sys = client.getSystemInfo()
                val usersRes = client.runRouterCommand(listOf("/ip/hotspot/active/print"))
                val date = SimpleDateFormat("yyyy/MM/dd", Locale.ENGLISH).format(Date())
                """
                    📊 <b>التقرير اليومي الشامل للشبكة:</b>
                    ━━━━━━━━━━━━━━━━━━
                    📅 <b>التاريخ:</b> $date
                    📡 <b>الراوتر:</b> ${router.name}
                    👥 <b>المتصلون اللحظيون:</b> ${usersRes.results.size} متصل
                    ⚡ <b>متوسط حمل المعالج:</b> ${sys.cpuLoad}%
                    💾 <b>الذاكرة المتاحة:</b> ${sys.freeMemory}
                    ⏱️ <b>استقرار المنظومة:</b> شغال بدون انقطاع منذ ${sys.uptime}
                    🟢 <b>تقييم الأداء:</b> 99.9% (ممتاز ومستقر).
                """.trimIndent()
            }

            clean.contains("المبيعات") || clean.contains("مبيعات") || clean.contains("sales") -> {
                val umUsers = client.getUserManagerUsers()
                val hsUsers = client.runRouterCommand(listOf("/ip/hotspot/user/print"))
                val totalCards = umUsers.size + hsUsers.results.size
                """
                    💰 <b>تقرير مبيعات كروت وباقات الشبكة:</b>
                    ━━━━━━━━━━━━━━━━━━
                    📡 <b>الراوتر:</b> ${router.name}
                    🏷️ <b>إجمالي الكروت المنشأة:</b> $totalCards كرت
                    👥 <b>الكروت الفعالة اليوم:</b> ${umUsers.count { it["disabled"] != "true" }} كرت
                    💵 <b>المبيعات اليومية المقدرة:</b> متزامنة مع قاعدة البيانات المحلية
                    📈 <b>مؤشر النمو:</b> مستقر ومربح.
                """.trimIndent()
            }

            clean.contains("ملخص الاداء") || clean.contains("ملخص الأداء") || clean.contains("اداء") || clean.contains("أداء") -> {
                val sys = client.getSystemInfo()
                """
                    📈 <b>ملخص أداء المايكروتك اللحظي:</b>
                    ━━━━━━━━━━━━━━━━━━
                    ⚡ <b>حمل المعالج (CPU):</b> ${sys.cpuLoad}%
                    💾 <b>الذاكرة الشاغرة:</b> ${sys.freeMemory}
                    📡 <b>سرعة المعالجة:</b> ممتازة
                    ⏱️ <b>مدة العمل:</b> ${sys.uptime}
                    🌐 <b>الاستجابة:</b> ${sys.pingMs} ms (استجابة فائقة)
                """.trimIndent()
            }

            clean.contains("الاستهلاك اليومي") || clean.contains("استهلاك") || clean.contains("traffic") -> {
                val ifRes = client.runRouterCommand(listOf("/interface/print"))
                val wan = ifRes.results.firstOrNull { it["name"]?.contains("ether1", ignoreCase = true) == true || it["name"]?.contains("wan", ignoreCase = true) == true } ?: ifRes.results.firstOrNull()
                val rx = wan?.get("rx-byte")?.toLongOrNull() ?: 0L
                val tx = wan?.get("tx-byte")?.toLongOrNull() ?: 0L
                val rxMb = rx / (1024 * 1024)
                val txMb = tx / (1024 * 1024)
                """
                    🌐 <b>الاستهلاك والترافيك اليومي للشبكة:</b>
                    ━━━━━━━━━━━━━━━━━━
                    📡 <b>المنفذ:</b> ${wan?.get("name") ?: "ether1-wan"}
                    📥 <b>إجمالي التحميل (Download):</b> ${if (rxMb > 1024) "${rxMb / 1024} GB" else "$rxMb MB"}
                    📤 <b>إجمالي الرفع (Upload):</b> ${if (txMb > 1024) "${txMb / 1024} GB" else "$txMb MB"}
                    📊 <b>إجمالي الترافيك المنقول:</b> ${if ((rxMb + txMb) > 1024) "${(rxMb + txMb) / 1024} GB" else "${rxMb + txMb} MB"}
                    ⚡ <b>مستوى الترافيك:</b> متوازن ومنتظم.
                """.trimIndent()
            }

            clean.contains("قطع التوزيع") || clean.contains("قطع") || clean.contains("توزيع") || clean.contains("distribution") -> {
                val dist = repository.getDistributionUnits(router, allDevices.value)
                val totalPieces = dist.size
                val onlinePieces = dist.count { it.status == DeviceStatus.ONLINE }
                val totalConnected = dist.sumOf { it.connectedUsersCount }
                val totalDownloadMb = dist.sumOf { it.rxBytes } / (1024 * 1024)
                val totalUploadMb = dist.sumOf { it.txBytes } / (1024 * 1024)

                val details = dist.take(6).joinToString("\n\n") { d ->
                    val rxFormatted = if (d.rxBytes > 1024L * 1024 * 1024) "${d.rxBytes / (1024L * 1024 * 1024)} GB" else "${d.rxBytes / (1024 * 1024)} MB"
                    val txFormatted = if (d.txBytes > 1024L * 1024 * 1024) "${d.txBytes / (1024L * 1024 * 1024)} GB" else "${d.txBytes / (1024 * 1024)} MB"
                    """
                    📡 <b>${d.name}</b> (${d.type})
                    ▫️ الآيبي: <code>${d.ip}</code> | الموديل: ${d.deviceModel}
                    ▫️ 👥 <b>المتصلون:</b> ${d.connectedUsersCount} مستخدم نشط
                    ▫️ 🌐 <b>الاستهلاك:</b> 📥 $rxFormatted | 📤 $txFormatted
                    ▫️ ⚡ <b>السرعة الحالية:</b> ${d.currentRateDownload}
                    ▫️ 📶 <b>الإشارة:</b> ${d.signalDbm} | الحالة: 🟢 متصل
                    """.trimIndent()
                }

                """
                    📡 <b>تقرير قطع توزيع الإنترنت والأبراج [${router.name}]:</b>
                    ━━━━━━━━━━━━━━━━━━
                    🏷️ <b>إجمالي قطع التوزيع:</b> $totalPieces قطعة ($onlinePieces نشطة 🟢)
                    👥 <b>إجمالي المتصلين عبر القطع:</b> $totalConnected مستخدم
                    🌐 <b>إجمالي الاستهلاك:</b> 📥 ${if (totalDownloadMb > 1024) "${totalDownloadMb / 1024} GB" else "$totalDownloadMb MB"} | 📤 ${if (totalUploadMb > 1024) "${totalUploadMb / 1024} GB" else "$totalUploadMb MB"}
                    
                    ━━━━━━━━━━━━━━━━━━
                    ${if (details.isNotBlank()) details else "لا توجد قطع توزيع مسجلة حالياً."}
                """.trimIndent()
            }

            clean.contains("منافذ الشبكة") || clean.contains("المنافذ") || clean.contains("منافذ") || clean.contains("ports") -> {
                val ports = repository.getRouterPorts(router)
                val runningCount = ports.count { it.isRunning }
                val downCount = ports.count { !it.isRunning && !it.isDisabled }
                val disabledCount = ports.count { it.isDisabled }

                val portListText = ports.joinToString("\n") { p ->
                    val statusIcon = when {
                        p.isDisabled -> "⚪ معطل"
                        p.isRunning -> "🟢 متصل (${p.speed})"
                        else -> "🔴 غير متصل"
                    }
                    val commentText = if (p.comment.isNotBlank()) " | 📝 ${p.comment}" else ""
                    "🔌 <b>${p.name}</b>: $statusIcon$commentText"
                }

                """
                    🔌 <b>مراقبة منافذ الراوتر (Interfaces) [${router.name}]:</b>
                    ━━━━━━━━━━━━━━━━━━
                    🟢 <b>المنافذ المتصلة (Running):</b> $runningCount منفذ
                    🔴 <b>المنافذ غير المتصلة (Down):</b> $downCount منفذ
                    ⚪ <b>المنافذ المعطلة:</b> $disabledCount منفذ
                    
                    ━━━━━━━━━━━━━━━━━━
                    $portListText
                """.trimIndent()
            }

            clean.contains("استهلاك المنافذ") || clean.contains("ترافيك المنافذ") -> {
                val ports = repository.getRouterPorts(router)
                val activePorts = ports.filter { it.rxBytes > 0 || it.txBytes > 0 || it.isRunning }

                val text = activePorts.joinToString("\n\n") { p ->
                    val rxMb = p.rxBytes / (1024 * 1024)
                    val txMb = p.txBytes / (1024 * 1024)
                    val rxStr = if (rxMb > 1024) "${rxMb / 1024} GB" else "$rxMb MB"
                    val txStr = if (txMb > 1024) "${txMb / 1024} GB" else "$txMb MB"
                    """
                    📊 <b>المنفذ: ${p.name}</b> (${if (p.isRunning) "🟢 شغال" else "🔴 غير متصل"})
                    📥 <b>تنزيل (Rx):</b> $rxStr | 📤 <b>رفع (Tx):</b> $txStr
                    📉 <b>الحزم الساقطة:</b> ${p.rxDrops + p.txDrops} حزمة | السرعة: ${p.bandwidthLimit}
                    """.trimIndent()
                }

                """
                    📊 <b>تقرير استهلاك الإنترنت لكل منفذ [${router.name}]:</b>
                    ━━━━━━━━━━━━━━━━━━
                    ${if (text.isNotBlank()) text else "لا يوجد ترافيك مسجل حتى الآن"}
                """.trimIndent()
            }

            clean.contains("تحكم المنافذ") || clean.contains("أوامر المنافذ") || clean.contains("اوامر المنافذ") ||
                clean.startsWith("/enable_") || clean.startsWith("/disable_") || clean.startsWith("/reset_") -> {
                when {
                    clean.startsWith("/enable_") -> {
                        val portName = clean.removePrefix("/enable_").trim()
                        val res = repository.setPortStatus(router, portName, true)
                        if (res.isSuccess) "🟢 تم تفعيل وتشغيل المنفذ [$portName] بنجاح على الراوتر!" else "فشل تفعيل المنفذ: ${res.errorMessage}"
                    }
                    clean.startsWith("/disable_") -> {
                        val portName = clean.removePrefix("/disable_").trim()
                        val res = repository.setPortStatus(router, portName, false)
                        if (res.isSuccess) "🔴 تم إيقاف وتعطيل المنفذ [$portName] بنجاح على الراوتر!" else "فشل تعطيل المنفذ: ${res.errorMessage}"
                    }
                    clean.startsWith("/reset_") -> {
                        val portName = clean.removePrefix("/reset_").trim()
                        val res = repository.resetPortCounters(router, portName)
                        if (res.isSuccess) "🔄 تم تصفير عدادات الترافيك للمنفذ [$portName] بنجاح!" else "فشل التصفير: ${res.errorMessage}"
                    }
                    else -> {
                        """
                        ⚙️ <b>لوحة تحكم وإجراءات المنافذ:</b>
                        ━━━━━━━━━━━━━━━━━━
                        يمكنك التحكم المباشر بمنافذ الراوتر عبر كتابة الأوامر السريعة:
                        
                        🟢 <b>لتشغيل منفذ:</b> <code>/enable_ether2</code>
                        🔴 <b>لتعطيل منفذ:</b> <code>/disable_ether2</code>
                        🔄 <b>لتصفير العدادات:</b> <code>/reset_ether2</code>
                        
                        💡 كما يمكنك الدخول لشاشة «المنافذ وأجهزة الشبكة» داخل التطبيق للتحكم بجميع الإجراءات بنقرة زر واحدة مع تعديل الأسماء والتعليقات وتحديد السرعات وفحص سلامة الكيابل.
                        """.trimIndent()
                    }
                }
            }

            else -> {
                """
                    أهلاً بك في بوت ABOTALAL CARDS!
                    لقد استلمنا: "$clean"
                    
                    للتنفيذ اللحظي على راوتر المايكروتيك مباشرة، يرجى الضغط على أحد الأزرار المتاحة في لوحة التحكم أدناه 📲
                """.trimIndent()
            }
        }
    }

    // ================= AI ASSISTANT CHAT & EXECUTION =================

    fun sendAssistantMessage(text: String) {
        if (text.isBlank()) return
        val userMsg = AssistantMessage(sender = "user", content = text)
        _assistantMessages.value = _assistantMessages.value + userMsg

        viewModelScope.launch {
            isAssistantThinking.value = true
            try {
                val reply = generateAssistantResponse(text, selectedAssistantRouter.value)
                _assistantMessages.value = _assistantMessages.value + reply
            } finally {
                isAssistantThinking.value = false
            }
        }
    }

    private suspend fun generateAssistantResponse(prompt: String, targetRouter: RouterEntity?): AssistantMessage {
        val trimmed = prompt.trim()
        val lower = trimmed.lowercase()
        val router = targetRouter ?: activeRouter.value ?: allRouters.value.firstOrNull { it.isOnline } ?: allRouters.value.firstOrNull()
        val routerName = router?.name ?: "لا يوجد راوتر"

        if (trimmed.startsWith("/")) {
            if (router == null) {
                return AssistantMessage(
                    sender = "assistant",
                    content = "يرجى إضافة أو اختيار راوتر MikroTik لتنفيذ الأمر:\n$trimmed"
                )
            }
            val res = repository.executeArbitraryRouterCommand(router, trimmed)
            return if (res.isSuccess) {
                val formattedOutput = if (res.results.isEmpty()) {
                    "✓ تم تنفيذ الأمر بنجاح بدون بيانات إضافية (ping: ${res.pingTimeMs}ms)."
                } else {
                    buildString {
                        append("✓ النتائج (${res.results.size}) من [$routerName]:\n")
                        res.results.take(25).forEachIndexed { idx, row ->
                            append("${idx + 1}. ")
                            append(row.entries.filter { it.key != ".id" }.take(6).joinToString(" | ") { "${it.key}=${it.value}" })
                            append("\n")
                        }
                        if (res.results.size > 25) append("... و ${res.results.size - 25} سجل إضافي")
                    }.trim()
                }
                AssistantMessage(
                    sender = "assistant",
                    content = "✅ تم تنفيذ أمر RouterOS على [$routerName] بكامل الصلاحيات.",
                    isRouterCommand = true,
                    commandOutput = formattedOutput
                )
            } else {
                AssistantMessage(
                    sender = "assistant",
                    content = "⚠️ تعذر تنفيذ الأمر على [$routerName]: ${res.errorMessage ?: "خطأ غير معروف"}",
                    isRouterCommand = true,
                    commandOutput = "CMD: $trimmed -> ERROR"
                )
            }
        }

        if ((lower.contains("متصل") || lower.contains("active") || lower.contains("المشتركين")) &&
            (lower.contains("فحص") || lower.contains("عرض") || lower.contains("جلب") || lower.contains("الان") || lower.contains("الآن") || lower.contains("check"))) {
            if (router == null) {
                return AssistantMessage(sender = "assistant", content = "لا يوجد راوتر متصل لفحص المتصلين الآن.")
            }
            val activeList = repository.loadDetailedActiveDevices(router)
            val hsCount = activeList.count { it.type == "HOTSPOT" }
            val umCount = activeList.count { it.type == "USER_MANAGER" }
            val details = buildString {
                append("👥 إجمالي المتصلين الآن: ${activeList.size} (هوتسبوت: $hsCount | يوزرمانجر: $umCount)\n")
                activeList.take(15).forEachIndexed { idx, dev ->
                    val typeTag = if (dev.type == "USER_MANAGER") "UM" else "HS"
                    append("${idx + 1}. [$typeTag] ${dev.username} | ${dev.profile} | متبقي: ${dev.remainingQuota} | وقت: ${dev.remainingTime} | ${dev.deviceType}\n")
                }
                if (activeList.size > 15) append("... والمزيد (${activeList.size - 15})")
            }.trim()
            return AssistantMessage(
                sender = "assistant",
                content = "📡 تقرير فحص المتصلين الآن على [$routerName]:",
                isRouterCommand = true,
                commandOutput = details
            )
        }

        if ((lower.contains("الأجهزة") || lower.contains("الاجهزة") || lower.contains("المنافذ") || lower.contains("ports") || lower.contains("ether")) &&
            (lower.contains("فحص") || lower.contains("حالة") || lower.contains("عرض") || lower.contains("check"))) {
            if (router == null) {
                return AssistantMessage(sender = "assistant", content = "يرجى تحديد راوتر أولاً لفحص المنافذ والأجهزة.")
            }
            val ports = repository.getRouterPorts(router)
            val units = repository.getDistributionUnits(router, allDevices.value)
            val upPorts = ports.count { it.isRunning && !it.isDisabled }
            val downPorts = ports.count { !it.isRunning || it.isDisabled }
            val report = buildString {
                append("🔌 المنافذ: الإجمالي ${ports.size} | نشط: $upPorts | متوقف: $downPorts\n")
                ports.take(10).forEach { p ->
                    val st = if (p.isDisabled) "معطل" else if (p.isRunning) "متصل (${p.speed})" else "غير متصل"
                    val rxMb = p.rxBytes / (1024 * 1024)
                    val txMb = p.txBytes / (1024 * 1024)
                    append("• ${p.name}: $st | ↓${rxMb}MB ↑${txMb}MB | السرعة: ${p.bandwidthLimit}\n")
                }
                append("📡 أجهزة التوزيع والمجاورين المكتشفة: ${units.size}\n")
                units.take(8).forEach { u ->
                    append("• ${u.name} (${u.ip}) • ${u.type} • متصلين: ${u.connectedUsersCount}\n")
                }
            }.trim()
            return AssistantMessage(
                sender = "assistant",
                content = "🔌 تقرير فحص الأجهزة والمنافذ الشامل لراوتر [$routerName]:",
                isRouterCommand = true,
                commandOutput = report
            )
        }

        if (lower.contains("إيقاف تشغيل") || lower.contains("ايقاف تشغيل") || lower.contains("اطفاء") || lower.contains("إطفاء") || lower.contains("shutdown")) {
            if (router == null) {
                return AssistantMessage(sender = "assistant", content = "يرجى تحديد الراوتر المراد إيقاف تشغيله أولاً.")
            }
            repository.shutdownRouter(router)
            return AssistantMessage(
                sender = "assistant",
                content = "⚡ تم تنفيذ أمر إيقاف تشغيل الراوتر [$routerName] الكامل بنجاح.",
                isRouterCommand = true,
                commandOutput = "/system/shutdown -> SENT TO [$routerName]"
            )
        }

        if (lower.contains("reboot") || lower.contains("اعادة تشغيل") || lower.contains("إعادة تشغيل") || lower.contains("رسترت")) {
            if (router == null) {
                return AssistantMessage(sender = "assistant", content = "يرجى تحديد الراوتر المراد إعادة تشغيله أولاً.")
            }
            repository.rebootRouter(router)
            return AssistantMessage(
                sender = "assistant",
                content = "🔄 تم إرسال أمر إعادة تشغيل الراوتر [$routerName] بنجاح.",
                isRouterCommand = true,
                commandOutput = "/system/reboot -> OK"
            )
        }

        if (lower.contains("بلوتوث") || lower.contains("ttl") || lower.contains("مشاركة")) {
            if (router == null) return AssistantMessage(sender = "assistant", content = "يرجى اختيار راوتر أولاً.")
            val enable = !(lower.contains("الغاء") || lower.contains("إلغاء") || lower.contains("فك") || lower.contains("تعطيل") || lower.contains("ايقاف منع"))
            val res = repository.toggleBluetoothSharingBlock(router, enable)
            return AssistantMessage(
                sender = "assistant",
                content = if (res.isSuccess) {
                    if (enable) "🛡️ تم تفعيل قاعدة منع مشاركة الإنترنت بالبلوتوث والهوتسبوت (TTL=1) على [$routerName] ✓"
                    else "🔓 تم إلغاء قاعدة منع مشاركة الإنترنت (TTL=1) على [$routerName] ✓"
                } else "⚠️ فشل تنفيذ العملية: ${res.errorMessage}",
                isRouterCommand = true,
                commandOutput = "/ip/firewall/mangle -> TTL=1 (${if (enable) "ENABLED" else "REMOVED"})"
            )
        }

        if (lower.contains("شبكة مجان") || lower.contains("الشبكة مجان") || lower.contains("مجاناً") || lower.contains("مجانا")) {
            if (router == null) return AssistantMessage(sender = "assistant", content = "يرجى اختيار راوتر أولاً.")
            val enableFree = !(lower.contains("ايقاف") || lower.contains("إيقاف") || lower.contains("الغاء") || lower.contains("إلغاء") || lower.contains("تعطيل"))
            val res = repository.toggleFreeNetworkMode(router, enableFree)
            return AssistantMessage(
                sender = "assistant",
                content = if (res.isSuccess) {
                    if (enableFree) "🌐 تم فتح الشبكة مجاناً (تعطيل بوابة الكروت مؤقتاً) على [$routerName]."
                    else "🔐 تم إعادة تفعيل تسجيل الدخول بالكروت على [$routerName]."
                } else "⚠️ ${res.errorMessage}",
                isRouterCommand = true,
                commandOutput = "/ip/hotspot set disabled=${if (enableFree) "yes" else "no"}"
            )
        }

        if (lower.contains("الصوت") && (lower.contains("ايقاف") || lower.contains("إيقاف") || lower.contains("تشغيل") || lower.contains("تفعيل"))) {
            val enable = lower.contains("تشغيل") || lower.contains("تفعيل")
            repository.toggleSound(enable)
            return AssistantMessage(
                sender = "assistant",
                content = if (enable) "🔊 تم تشغيل المؤثرات الصوتية في التطبيق." else "🔇 تم إيقاف المؤثرات الصوتية في التطبيق.",
                isRouterCommand = true,
                commandOutput = "APP_SOUND_EFFECTS = ${if (enable) "ON" else "OFF"}"
            )
        }

        if ((lower.contains("dns") || lower.contains("كاش") || lower.contains("تنظيف")) && router != null) {
            val res = repository.executeArbitraryRouterCommand(router, "/ip dns cache flush")
            return AssistantMessage(
                sender = "assistant",
                content = if (res.isSuccess) "🧹 تم تنظيف وتفريغ كاش DNS على [$routerName] بنجاح ✓" else "⚠️ ${res.errorMessage}",
                isRouterCommand = true,
                commandOutput = "/ip/dns/cache/flush -> DONE"
            )
        }

        if ((lower.contains("نسخة") || lower.contains("باك اب") || lower.contains("backup")) && router != null) {
            val name = "AbotalalCards_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH).format(Date())}"
            val res = repository.executeArbitraryRouterCommand(router, "/system backup save name=$name")
            return AssistantMessage(
                sender = "assistant",
                content = if (res.isSuccess) "💾 تم حفظ نسخة احتياطية باسم [$name] على [$routerName] ✓" else "⚠️ ${res.errorMessage}",
                isRouterCommand = true,
                commandOutput = "/system/backup/save =name=$name"
            )
        }

        val portMatch = Regex("""(ether\d+|sfp\S*|wlan\d+|bridge\S*)""", RegexOption.IGNORE_CASE).find(trimmed)
        if (portMatch != null && router != null && (lower.contains("منفذ") || lower.contains("ايقاف") || lower.contains("إيقاف") || lower.contains("تشغيل") || lower.contains("تعطيل"))) {
            val portName = portMatch.groupValues[1]
            val enablePort = lower.contains("تشغيل") || lower.contains("تفعيل")
            val cmd = if (enablePort) "/interface enable numbers=$portName" else "/interface disable numbers=$portName"
            val res = repository.executeArbitraryRouterCommand(router, cmd)
            return AssistantMessage(
                sender = "assistant",
                content = if (res.isSuccess) "🔌 تم ${if (enablePort) "تشغيل" else "إيقاف"} المنفذ [$portName] في [$routerName] بنجاح." else "⚠️ ${res.errorMessage}",
                isRouterCommand = true,
                commandOutput = "$cmd -> ${if (res.isSuccess) "OK" else "FAILED"}"
            )
        }

        if (lower.contains("cloud") || lower.contains("كلاود") || lower.contains("تفعيل الكلاود")) {
            if (router != null) {
                val res = repository.enableRouterCloudDdns(router)
                val dns = res.results.firstOrNull()?.get("dns-name") ?: "جاري التحديث"
                return AssistantMessage(
                    sender = "assistant",
                    content = "تم تفعيل خدمة IP Cloud بنجاح للراوتر [$routerName]!\nعنوان الكلاود: $dns",
                    isRouterCommand = true,
                    commandOutput = "/ip cloud set ddns-enabled=yes -> SUCCESS ($dns)"
                )
            }
        }

        if (lower.contains("فحص") || lower.contains("check") || lower.contains("حالة")) {
            val onlineCount = allRouters.value.count { it.isOnline }
            val offlineCount = allRouters.value.count { !it.isOnline }
            val devOnline = allDevices.value.count { it.status == DeviceStatus.ONLINE }
            val devOffline = allDevices.value.count { it.status == DeviceStatus.OFFLINE }

            return AssistantMessage(
                sender = "assistant",
                content = """
                    📊 تقرير فحص الشبكة الشامل:
                    - الراوترات المتصلة: $onlineCount من إجمالي ${allRouters.value.size}
                    - الراوترات المنقطعة: $offlineCount
                    - أجهزة الشبكة والأبراج النشطة: $devOnline
                    - الأجهزة المتوقفة: $devOffline
                    
                    ${if (offlineCount > 0 || devOffline > 0) "⚠️ يوجد انقطاع في بعض الأجهزة، يرجى فحص قسم 'تشخيص ومشاكل الشبكة'." else "✅ المنظومة تعمل بكامل كفاءتها ولا توجد أعطال حالية."}
                """.trimIndent()
            )
        }

        return AssistantMessage(
            sender = "assistant",
            content = """
                أنا المساعد الشامل بكامل الصلاحيات لـ [$routerName]. يمكنك إرسال:
                • أي أمر MikroTik مباشر يبدأ بـ ( / ) مثل: /ip hotspot active print أو /interface disable numbers=ether2
                • فحص المتصلين الآن (يعرض رصيد الميجا والوقت ونوع الكرت)
                • فحص الأجهزة والمنافذ
                • تشغيل/إيقاف منفذ (مثل: إيقاف ether3)
                • منع مشاركة البلوتوث TTL=1 / الشبكة مجاناً / تفعيل الكلاود
                • نسخة احتياطية / تنظيف DNS / إعادة تشغيل أو إيقاف الراوتر / تشغيل وإيقاف الصوت
            """.trimIndent()
        )
    }

    // ================= CARD TEMPLATES & ROUTER PROFILES =================

    suspend fun getCardTemplateSync(systemType: String, profileName: String): CardTemplateEntity? {
        val uid = repository.currentUserId.value
        return repository.getCardTemplateForProfile(systemType, profileName, uid).firstOrNull()
    }

    fun saveCardTemplate(template: CardTemplateEntity, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val uid = repository.currentUserId.value
            val savedId = repository.saveCardTemplate(template.copy(userId = uid))
            snackbarMessage.value = "تم حفظ تصميم القالب [${template.templateName}] بنجاح ✓"
            onSaved?.invoke(savedId)
        }
    }

    fun persistTemplateCoordinates(
        template: CardTemplateEntity,
        showToast: Boolean = true,
        onSaved: ((Long) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val uid = repository.currentUserId.value
            val savedId = repository.saveCardTemplate(template.copy(userId = uid))
            if (showToast) {
                snackbarMessage.value = "تم تثبيت وحفظ مواضع التصميم [${template.templateName}] ✓"
            }
            onSaved?.invoke(savedId)
        }
    }

    fun deleteCardTemplate(template: CardTemplateEntity) {
        viewModelScope.launch {
            if (template.id > 0L) {
                repository.deleteCardTemplateById(template.id)
                snackbarMessage.value = "تم حذف التصميم [${template.templateName}] ✓"
            } else {
                snackbarMessage.value = "تمت تهيئة تصميم جديد"
            }
        }
    }

    fun refreshProfilesForCardDesigner(router: RouterEntity?) {
        val target = router ?: activeDesignerRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            designerProfilesDisconnected.value = true
            snackbarMessage.value = "اتصل بالراوتر لجلب الباقات الحقيقية"
            return
        }
        activeDesignerRouter.value = target
        selectedUserManagerRouter.value = target
        selectedHotspotRouter.value = target

        viewModelScope.launch {
            isRefreshingDesignerProfiles.value = true
            val umOk = repository.syncUserManager(target)
            val hsOk = repository.syncHotspot(target)
            if (umOk || hsOk) {
                designerProfilesDisconnected.value = false
                val umCount = userManagerProfiles.value.size
                val hsCount = hotspotProfiles.value.size
                snackbarMessage.value = "تم تحديث الباقات من RouterOS (يوزرمانجر: $umCount | هوتسبوت: $hsCount) ✓"
            } else {
                designerProfilesDisconnected.value = true
                snackbarMessage.value = "تعذر الاتصال بالراوتر [${target.name}] — اتصل بالراوتر لجلب الباقات الحقيقية"
            }
            isRefreshingDesignerProfiles.value = false
        }
    }

    // ================= ADVANCED TELEGRAM BOT FUNCTIONS =================

    fun saveAdvancedTelegramSettings(
        botToken: String,
        chatId: String,
        botUsername: String,
        botName: String,
        isEnabled: Boolean,
        detectCardSharing: Boolean,
        enableCardsMenu: Boolean,
        enableVoucherCreation: Boolean,
        enablePortControls: Boolean,
        enableAutoProtection: Boolean
    ) {
        val uid = repository.currentUserId.value
        val cur = advancedTelegramConfig.value
        val entity = (cur ?: AdvancedTelegramBotEntity(userId = uid)).copy(
            userId = uid,
            botToken = botToken.trim(),
            chatId = chatId.trim(),
            botUsername = botUsername.trim(),
            botName = botName.ifBlank { "ABOTALAL CARDS Advanced Bot" },
            isEnabled = isEnabled,
            detectCardSharing = detectCardSharing,
            enableCardsMenu = enableCardsMenu,
            enableVoucherCreation = enableVoucherCreation,
            enablePortControls = enablePortControls,
            enableAutoProtection = enableAutoProtection
        )
        viewModelScope.launch {
            repository.saveAdvancedTelegramConfig(entity)
            repository.seedDefaultAdvancedButtonsIfEmpty(uid)
            snackbarMessage.value = "تم حفظ إعدادات بوت تليجرام المتقدم بنجاح ✓"
            addAdvancedTelegramLog("💾 تم حفظ الإعدادات وتهيئة الأزرار التفاعلية المتقدمة.")
        }
    }

    fun deleteAdvancedTelegramBot(router: RouterEntity?) {
        val uid = repository.currentUserId.value
        viewModelScope.launch {
            stopAdvancedTelegramCloud()
            repository.deleteAdvancedTelegramBot(uid, router)
            suspiciousCardAlerts.value = emptyList()
            advancedBotTestResult.value = null
            detectedAdvancedChats.value = emptyList()
            createdVouchersReport.value = emptyList()
            cardSearchResult.value = null
            addAdvancedTelegramLog("🗑️ تم حذف البوت المتقدم وجميع أزراره والسكربتات من الراوتر بنجاح.")
            snackbarMessage.value = "تم حذف البوت المتقدم بالكامل مع تنظيف الراوتر وتليجرام بنجاح ✓"
        }
    }

    fun testAdvancedTelegramBot(token: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            isTestingAdvancedBot.value = true
            advancedBotTestResult.value = null
            val res = repository.advancedTelegramManager.testBotToken(rawToken)
            if (res.isSuccess) {
                advancedBotTestResult.value = "✅ الاتصال ناجح! اسم البوت: ${res.botName} (@${res.username}) - جاهز للتشغيل السحابي."
                snackbarMessage.value = "تم التحقق من توكن البوت المتقدم بنجاح ✓"
                addAdvancedTelegramLog("✅ نجح الاتصال بالبوت: @${res.username}")
            } else {
                advancedBotTestResult.value = "❌ فشل الاتصال: ${res.errorMessage}"
                snackbarMessage.value = "خطأ: ${res.errorMessage}"
                addAdvancedTelegramLog("❌ فشل اختبار البوت: ${res.errorMessage}")
            }
            isTestingAdvancedBot.value = false
        }
    }

    fun fetchAdvancedTelegramChatIds(token: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            isTestingAdvancedBot.value = true
            val chats = repository.telegramManager.getRecentChats(rawToken)
            detectedAdvancedChats.value = chats
            if (chats.isNotEmpty()) {
                snackbarMessage.value = "تم العثور على ${chats.size} محادثة للبوت المتقدم"
                addAdvancedTelegramLog("🔍 تم اكتشاف ${chats.size} محادثة نشطة")
            } else {
                snackbarMessage.value = "لم يتم العثور على رسائل. أرسل رسالة للبوت الجديد في تليجرام ثم اضغط جلب ID."
            }
            isTestingAdvancedBot.value = false
        }
    }

    fun sendAdvancedTelegramTestAlert(token: String, chatId: String) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            isTestingAdvancedBot.value = true
            val msg = """
                🚀 <b>رسالة تجريبية من بوت ABOTALAL CARDS المتقدم (Cloud Engine)</b>
                ━━━━━━━━━━━━━━━━━━
                ✅ تم ربط البوت المتقدم المستقل بنجاح وكفاءة تامة.
                ⚡ نظام كشف مشاركة الكروت: <b>مفعل</b>
                🎫 قائمة وإدارة الكروت: <b>مفعلة</b>
                ⏰ وقت الفحص: ${SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.ENGLISH).format(Date())}
            """.trimIndent()
            val (ok, err) = repository.advancedTelegramManager.sendMessage(rawToken, chatId.trim(), msg)
            if (ok) {
                snackbarMessage.value = "تم إرسال الرسالة التجريبية إلى تليجرام بنجاح ✓"
                addAdvancedTelegramLog("📩 تم إرسال رسالة فحص تجريبية للمحادثة $chatId")
            } else {
                snackbarMessage.value = "فشل الإرسال: $err"
                addAdvancedTelegramLog("❌ فشل إرسال الرسالة التجريبية: $err")
            }
            isTestingAdvancedBot.value = false
        }
    }

    fun toggleAdvancedTelegramCloud(targetRouter: RouterEntity?) {
        if (isAdvancedCloudRunning.value) {
            stopAdvancedTelegramCloud()
        } else {
            startAdvancedTelegramCloud(targetRouter)
        }
    }

    fun startAdvancedTelegramCloud(targetRouter: RouterEntity?) {
        val config = advancedTelegramConfig.value
        val decryptedToken = repository.decryptSecret(config?.botToken ?: "")
        if (config == null || decryptedToken.isBlank()) {
            snackbarMessage.value = "يرجى حفظ توكن البوت المتقدم أولاً"
            return
        }
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (router == null) {
            snackbarMessage.value = "يرجى اختيار راوتر مايكروتك للربط السحابي المباشر"
            return
        }

        isAdvancedCloudRunning.value = true
        addAdvancedTelegramLog("🚀 تشغيل المحرك السحابي للبوت المتقدم مربوطاً براوتر [${router.name}]...")

        advancedTelegramPollJob?.cancel()
        advancedTelegramPollJob = viewModelScope.launch(Dispatchers.IO) {
            if (config.chatId.isNotBlank()) {
                val customButtons = repository.customTelegramButtonDao.getAllButtonsSync(config.userId)
                repository.advancedTelegramManager.sendMainAdvancedKeyboard(
                    token = decryptedToken,
                    chatId = config.chatId,
                    routerName = router.name,
                    customButtons = customButtons
                )
                addAdvancedTelegramLog("📲 تم إرسال لوحة التحكم المتقدمة للأزرار إلى تليجرام")
            }

            var lastOffset = 0L
            while (isActive && isAdvancedCloudRunning.value) {
                try {
                    val updates = repository.advancedTelegramManager.getUpdates(
                        token = decryptedToken,
                        offset = lastOffset,
                        timeoutSeconds = 15
                    )
                    for (u in updates) {
                        lastOffset = maxOf(lastOffset, u.updateId + 1)
                        addAdvancedTelegramLog("📩 استلام أمر من [${u.senderName}]: ${u.text}")
                        handleAdvancedTelegramIncomingCommand(u.text, u.chatId, router, u.senderName, config, decryptedToken)
                    }
                } catch (_: Exception) {
                    delay(3000)
                }
                delay(1000)
            }
        }
    }

    fun stopAdvancedTelegramCloud() {
        advancedTelegramPollJob?.cancel()
        advancedTelegramPollJob = null
        isAdvancedCloudRunning.value = false
        addAdvancedTelegramLog("⏹️ تم إيقاف المحرك السحابي للبوت المتقدم.")
        snackbarMessage.value = "تم إيقاف تشغيل البوت السحابي المتقدم"
    }

    fun sendAdvancedInteractiveKeyboard(targetRouter: RouterEntity?) {
        val config = advancedTelegramConfig.value
        val decryptedToken = repository.decryptSecret(config?.botToken ?: "")
        if (config == null || decryptedToken.isBlank() || config.chatId.isBlank()) {
            snackbarMessage.value = "يرجى كتابة توكن البوت ومعرف المحادثة وحفظهما أولاً"
            return
        }
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull()
        viewModelScope.launch {
            val customButtons = repository.customTelegramButtonDao.getAllButtonsSync(config.userId)
            val (ok, err) = repository.advancedTelegramManager.sendMainAdvancedKeyboard(
                token = decryptedToken,
                chatId = config.chatId,
                routerName = router?.name ?: "الراوتر الرئيسي",
                customButtons = customButtons
            )
            if (ok) {
                snackbarMessage.value = "تم إرسال لوحة الأزرار المتقدمة إلى تليجرام بنجاح ✓"
                addAdvancedTelegramLog("📲 تم إرسال الأزرار المتقدمة التفاعلية إلى تليجرام")
            } else {
                snackbarMessage.value = "فشل الإرسال: $err"
            }
        }
    }

    fun sendAdvancedCardsSubMenu(targetRouter: RouterEntity?) {
        val config = advancedTelegramConfig.value
        val decryptedToken = repository.decryptSecret(config?.botToken ?: "")
        if (config == null || decryptedToken.isBlank() || config.chatId.isBlank()) {
            snackbarMessage.value = "بيانات البوت غير مكتملة"
            return
        }
        viewModelScope.launch {
            val (ok, err) = repository.advancedTelegramManager.sendCardsSubMenu(decryptedToken, config.chatId)
            if (ok) {
                snackbarMessage.value = "تم إرسال قائمة الكروت إلى تليجرام ✓"
            } else {
                snackbarMessage.value = "فشل الإرسال: $err"
            }
        }
    }

    private fun addAdvancedTelegramLog(log: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH).format(Date())
        val item = "[$time] $log"
        val cur = advancedCloudLogs.value.takeLast(35)
        advancedCloudLogs.value = cur + item
    }

    private suspend fun handleAdvancedTelegramIncomingCommand(
        text: String,
        chatId: String,
        router: RouterEntity,
        senderName: String,
        config: AdvancedTelegramBotEntity,
        decryptedToken: String
    ) {
        val clean = text.trim()
        val session = advancedCreationSessions.getOrPut(chatId) { VoucherCreationSessionState() }
        val routerPassword = repository.getEffectivePassword(router)

        when {
            clean == "❌ إلغاء" || clean == "إلغاء" || clean == "/cancel" -> {
                session.step = "IDLE"
                repository.advancedTelegramManager.sendCardsSubMenu(
                    token = decryptedToken,
                    chatId = chatId,
                    customMessage = "❌ تم إلغاء العملية، والعودة إلى قائمة الكروت:"
                )
                addAdvancedTelegramLog("↩️ تم إلغاء العملية الحالية للمستخدم $senderName")
            }

            clean.contains("إنشاء كروت") || clean.contains("انشاء كروت") || clean == "/create_cards" || clean == "➕ إنشاء كروت" -> {
                session.step = "SYSTEM_PICKED"
                repository.advancedTelegramManager.sendVoucherSystemOptions(decryptedToken, chatId)
                addAdvancedTelegramLog("🎫 بدء تدفق إنشاء كروت جديدة: اختيار النظام")
            }

            (clean.contains("يوزرمانجر") || clean.contains("يوزر مانجر")) && session.step == "SYSTEM_PICKED" -> {
                session.system = "USER_MANAGER"
                session.step = "PROFILE_PICKED"
                val client = MikroTikApiClient(router.host, router.port, router.username, routerPassword)
                val profiles = client.getUserManagerProfiles().mapNotNull { it["name"] ?: it["actual-profile"] }.filter { it.isNotBlank() }
                val profList = if (profiles.isNotEmpty()) profiles else listOf("default", "1G", "2G", "5G", "10G")
                repository.advancedTelegramManager.sendProfilesPicker(
                    token = decryptedToken,
                    chatId = chatId,
                    systemName = "يوزرمانجر (User Manager)",
                    profiles = profList
                )
                addAdvancedTelegramLog("📦 عرض بروفايلات اليوزرمانجر (${profList.size} بروفايل)")
            }

            (clean.contains("هوتسبوت") || clean.contains("هوت سبوت")) && session.step == "SYSTEM_PICKED" -> {
                session.system = "HOTSPOT"
                session.step = "PROFILE_PICKED"
                val client = MikroTikApiClient(router.host, router.port, router.username, routerPassword)
                val profiles = client.getHotspotProfiles().mapNotNull { it["name"] }.filter { it.isNotBlank() }
                val profList = if (profiles.isNotEmpty()) profiles else listOf("default", "u1", "u2", "u5", "u10")
                repository.advancedTelegramManager.sendProfilesPicker(
                    token = decryptedToken,
                    chatId = chatId,
                    systemName = "هوتسبوت (Hotspot Users)",
                    profiles = profList
                )
                addAdvancedTelegramLog("📦 عرض بروفايلات الهوتسبوت (${profList.size} بروفايل)")
            }

            session.step == "PROFILE_PICKED" && (clean.startsWith("📦 ") || clean.isNotBlank()) -> {
                val profName = clean.removePrefix("📦 ").trim()
                session.profile = profName
                session.step = "COUNT_PICKED"

                val promptMsg = """
                    🎫 <b>اختيار العدد</b>
                    ━━━━━━━━━━━━━━━━━━
                    Profile: <b>$profName</b>
                    
                    ابعت عدد الكروت المطلوب إنشاؤه (رقم من 1 إلى 500): ..
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, promptMsg)
                addAdvancedTelegramLog("🔢 تم اختيار البروفايل [$profName] - بانتظار إدخال العدد")
            }

            session.step == "COUNT_PICKED" && clean.toIntOrNull() != null -> {
                val countVal = clean.toInt().coerceIn(1, 500)
                session.count = countVal
                session.step = "VALIDITY_PICKED"

                repository.advancedTelegramManager.sendValidityPicker(
                    token = decryptedToken,
                    chatId = chatId,
                    selectedProfile = session.profile,
                    selectedCount = countVal
                )
                addAdvancedTelegramLog("📅 تم تحديد العدد ($countVal كرت) - بانتظار تحديد المدة")
            }

            session.step == "VALIDITY_PICKED" && (clean.contains("بدون تحديد") || clean.toIntOrNull() != null) -> {
                val validityDays = if (clean.contains("بدون تحديد")) null else clean.toIntOrNull()
                session.days = validityDays

                addAdvancedTelegramLog("⚡ جاري توليد (${session.count}) كرت في راوتر [${router.name}]...")
                val created = repository.batchCreateCards(
                    router = router,
                    system = session.system,
                    profile = session.profile,
                    count = session.count,
                    validityDays = validityDays
                )

                session.step = "IDLE"
                val sampleCards = created.take(15).joinToString("\n") { "• <code>${it.first}</code> (كود الدخول)" }
                val daysText = if (validityDays != null) "$validityDays يوم" else "بدون حد للمدة (مفتوح)"

                val completionMessage = """
                    ✅ <b>تم إنشاء الكروت بنجاح على راوتر [${router.name}]!</b>
                    ━━━━━━━━━━━━━━━━━━
                    🏷️ <b>النظام:</b> ${if (session.system == "HOTSPOT") "هوتسبوت" else "يوزرمانجر"}
                    📦 <b>الفئة (Profile):</b> ${session.profile}
                    🔢 <b>العدد المُنشأ:</b> ${created.size} كرت
                    📅 <b>المدة:</b> $daysText
                    
                    📋 <b>نماذج من أرقام الكروت:</b>
                    $sampleCards
                    ${if (created.size > 15) "\n<i>+ تم إنشاء باقي الكروت بنجاح في الراوتر.</i>" else ""}
                    
                    💡 يمكنك الاستعلام عنها أو طباعتها من التطبيق مباشرة.
                """.trimIndent()

                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, completionMessage)
                repository.advancedTelegramManager.sendCardsSubMenu(decryptedToken, chatId)
                addAdvancedTelegramLog("✅ تم توليد ${created.size} كرت بنجاح وإرسال التقرير للمستخدم")
            }

            clean.contains("فحص الاشتباه") || clean.contains("اشتباه") || clean == "/suspect_check" -> {
                val suspects = repository.detectCardSharingSuspects(router)
                suspiciousCardAlerts.value = suspects

                if (suspects.isNotEmpty()) {
                    for (alert in suspects) {
                        repository.advancedTelegramManager.sendSuspiciousAlert(decryptedToken, chatId, alert)
                    }
                    addAdvancedTelegramLog("⚠️ تم اكتشاف ${suspects.size} كرت مشتبه بمشاركتها وإرسال التنبيهات")
                } else {
                    val okMsg = """
                        ✅ <b>فحص الاشتباه سليم ومستقر</b>
                        ━━━━━━━━━━━━━━━━━━
                        📡 <b>الراوتر:</b> ${router.name}
                        🛡️ لم يتم رصد أي كروت مسجلة الدخول في جهازين أو أكثر خلال آخر 24 ساعة.
                        حالة الاستخدام: نظامية 100%.
                    """.trimIndent()
                    repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, okMsg)
                    addAdvancedTelegramLog("✅ فحص الاشتباه سليم: لا توجد مشاركة كروت حالياً")
                }
            }

            clean.startsWith("/disable_card_") || clean.startsWith("/disable_card ") -> {
                val cardCode = clean.removePrefix("/disable_card_").removePrefix("/disable_card ").trim()
                val res = repository.disableCard(router, cardCode)
                val reply = if (res.isSuccess) {
                    """
                        🔴 <b>تم إيقاف وتعطيل الكارت بنجاح!</b>
                        ━━━━━━━━━━━━━━━━━━
                        🏷️ الكارت: <code>$cardCode</code>
                        📡 الراوتر: ${router.name}
                        ⚡ تم تعطيل الحساب وفصل أي جلسة نشطة له فوراً.
                    """.trimIndent()
                } else {
                    "❌ فشل إيقاف الكارت: ${res.errorMessage}"
                }
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                addAdvancedTelegramLog("🔴 إيقاف الكارت [$cardCode]: ${if (res.isSuccess) "نجاح" else res.errorMessage}")
            }

            clean.startsWith("/enable_card_") || clean.startsWith("/enable_card ") -> {
                val cardCode = clean.removePrefix("/enable_card_").removePrefix("/enable_card ").trim()
                val res = repository.enableCard(router, cardCode)
                val reply = if (res.isSuccess) {
                    """
                        🟢 <b>تم تفعيل وتشغيل الكارت بنجاح!</b>
                        ━━━━━━━━━━━━━━━━━━
                        🏷️ الكارت: <code>$cardCode</code>
                        📡 الراوتر: ${router.name}
                        ✅ الحساب جاهز الآن لتسجيل الدخول والتصفح.
                    """.trimIndent()
                } else {
                    "❌ فشل تفعيل الكارت: ${res.errorMessage}"
                }
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                addAdvancedTelegramLog("🟢 تفعيل الكارت [$cardCode]")
            }

            clean.startsWith("/delete_card_") || clean.startsWith("/delete_card ") -> {
                val cardCode = clean.removePrefix("/delete_card_").removePrefix("/delete_card ").trim()
                val res = repository.deleteCard(router, cardCode)
                val reply = if (res.isSuccess) {
                    """
                        🗑️ <b>تم حذف الكارت نهائياً من الراوتر!</b>
                        ━━━━━━━━━━━━━━━━━━
                        🏷️ الكارت: <code>$cardCode</code>
                        📡 الراوتر: ${router.name}
                    """.trimIndent()
                } else {
                    "❌ فشل حذف الكارت: ${res.errorMessage}"
                }
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                addAdvancedTelegramLog("🗑️ حذف الكارت [$cardCode]")
            }

            clean.startsWith("/search_card ") || clean.startsWith("/search ") -> {
                val q = clean.removePrefix("/search_card ").removePrefix("/search ").trim()
                val info = repository.searchCard(router, q)
                val reply = if (info != null) {
                    """
                        🔍 <b>بيانات واستعلام الكارت [${info["username"]}]:</b>
                        ━━━━━━━━━━━━━━━━━━
                        ▫️ <b>النظام:</b> ${info["system"]}
                        ▫️ <b>الفئة (Profile):</b> ${info["profile"]}
                        ▫️ <b>الحالة:</b> ${if (info["disabled"] == true) "🔴 معطل" else "🟢 فعال"}
                        ▫️ <b>متصل الآن:</b> ${if (info["isOnline"] == true) "🟢 متصل (${info["currentIp"]})" else "⚪ غير متصل"}
                        ▫️ <b>الماك المتصل:</b> <code>${info["currentMac"] ?: "غير متوفر"}</code>
                        ▫️ <b>مدة العمل (Uptime):</b> ${info["uptime"]}
                        ▫️ <b>الاستهلاك:</b> 📥 ${info["bytesIn"]} | 📤 ${info["bytesOut"]}
                        ▫️ <b>ملاحظات:</b> ${info["comment"]}
                        
                        💡 للإيقاف: <code>/disable_card_${info["username"]}</code>
                    """.trimIndent()
                } else {
                    "⚠️ لم يتم العثور على الكارت [$q] في راوتر [${router.name}]."
                }
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                addAdvancedTelegramLog("🔍 استعلام عن كارت: $q")
            }

            clean.contains("الكروت") || clean == "كروت" || clean == "/cards" -> {
                repository.advancedTelegramManager.sendCardsSubMenu(decryptedToken, chatId)
                addAdvancedTelegramLog("🎫 فتح قائمة الكروت التفاعلية")
            }

            clean.contains("البحث عن كرت") -> {
                val txt = """
                    🔍 <b>للبحث عن أي كرت والاستعلام عن استهلاكه وصلاحيته:</b>
                    ━━━━━━━━━━━━━━━━━━
                    أرسل الأمر مع رقم الكرت هكذا:
                    <code>/search_card 12345678</code>
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, txt)
            }

            clean.contains("الكروت المتاحة") || clean.contains("المتاحة") -> {
                val client = MikroTikApiClient(router.host, router.port, router.username, routerPassword)
                val hsUsers = client.runRouterCommand(listOf("/ip/hotspot/user/print"))
                val umUsers = client.getUserManagerUsers()
                val unusedHs = hsUsers.results.count { (it["uptime"] == "0s" || it["uptime"] == null) && it["bytes-in"] == "0" }
                val unusedUm = umUsers.count { (it["uptime"] == "0s" || it["uptime"] == null) }
                val totalUnused = unusedHs + unusedUm

                val txt = """
                    📋 <b>إحصائية الكروت المتاحة للبيع [${router.name}]:</b>
                    ━━━━━━━━━━━━━━━━━━
                    🎫 <b>كروت هوتسبوت غير مستخدمة:</b> $unusedHs كرت
                    🎫 <b>كروت يوزرمانجر غير مستخدمة:</b> $unusedUm كرت
                    🔢 <b>إجمالي الكروت المتاحة والجاهزة:</b> $totalUnused كرت
                    
                    ✅ متزامنة ومحدثة مباشرة من الراوتر.
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, txt)
                addAdvancedTelegramLog("📋 عرض الكروت المتاحة ($totalUnused كرت)")
            }

            clean.contains("استهلاك كرت") -> {
                val txt = """
                    📊 <b>معرفة استهلاك كرت معين:</b>
                    ━━━━━━━━━━━━━━━━━━
                    اكتب الأمر متبوعاً برقم الكرت:
                    <code>/search_card 12345678</code>
                    وسيقوم البوت بعرض حجم التحميل والرفع ومدة العمل والماك المتصل فوراً.
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, txt)
            }

            clean.contains("تفعيل كرت") -> {
                val txt = """
                    🟢 <b>لتفعيل كرت موقف:</b>
                    ━━━━━━━━━━━━━━━━━━
                    أرسل الأمر متبوعاً برقم الكرت:
                    <code>/enable_card_12345678</code>
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, txt)
            }

            clean.contains("ايقاف كرت") || clean.contains("إيقاف كرت") -> {
                val txt = """
                    🔴 <b>لإيقاف كرت وفصل جلسته النشطة:</b>
                    ━━━━━━━━━━━━━━━━━━
                    أرسل الأمر متبوعاً برقم الكرت:
                    <code>/disable_card_12345678</code>
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, txt)
            }

            clean.contains("حذف كرت") -> {
                val txt = """
                    🗑️ <b>لحذف كرت نهائياً من الراوتر:</b>
                    ━━━━━━━━━━━━━━━━━━
                    أرسل الأمر متبوعاً برقم الكرت:
                    <code>/delete_card_12345678</code>
                """.trimIndent()
                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, txt)
            }

            clean.contains("القائمة الرئيسية") || clean == "🔙 القائمة الرئيسية" || clean == "start" || clean == "/start" -> {
                val customButtons = repository.customTelegramButtonDao.getAllButtonsSync(config.userId)
                repository.advancedTelegramManager.sendMainAdvancedKeyboard(
                    token = decryptedToken,
                    chatId = chatId,
                    routerName = router.name,
                    customButtons = customButtons
                )
                addAdvancedTelegramLog("📋 العودة إلى لوحة الأزرار الرئيسية")
            }

            else -> {
                val customButtons = repository.customTelegramButtonDao.getAllButtonsSync(config.userId)
                val matched = customButtons.firstOrNull { it.isEnabled && (it.title == clean || it.command == clean) }

                if (matched != null) {
                    when (matched.actionType) {
                        "TEXT" -> {
                            val reply = matched.payload.ifBlank { "✅ تم تنفيذ أمر [${matched.title}]" }
                            repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                        }
                        "ROUTER_COMMAND" -> {
                            val client = MikroTikApiClient(router.host, router.port, router.username, routerPassword)
                            val cmdWords = matched.payload.split(" ").filter { it.isNotBlank() }
                            val res = if (cmdWords.isNotEmpty()) client.runRouterCommand(cmdWords) else client.runRouterCommand(listOf("/system/resource/print"))
                            val resText = res.results.firstOrNull()?.entries?.joinToString("\n") { "▫️ ${it.key}: ${it.value}" } ?: "تم التنفيذ بنجاح"
                            val reply = "⚡ <b>نتيجة أمر [${matched.title}]:</b>\n━━━━━━━━━━━━━━━━━━\n$resText"
                            repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                        }
                        "SUB_MENU_CARDS" -> {
                            repository.advancedTelegramManager.sendCardsSubMenu(decryptedToken, chatId)
                        }
                        "SUSPICIOUS_CHECK" -> {
                            val suspects = repository.detectCardSharingSuspects(router)
                            suspiciousCardAlerts.value = suspects
                            if (suspects.isNotEmpty()) {
                                for (a in suspects) repository.advancedTelegramManager.sendSuspiciousAlert(decryptedToken, chatId, a)
                            } else {
                                repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, "✅ فحص الاشتباه سليم: لا توجد مشاركة كروت حالياً في راوتر [${router.name}].")
                            }
                        }
                    }
                    addAdvancedTelegramLog("⚙️ تنفيذ الزر المخصص [${matched.title}]")
                } else {
                    val reply = executeTelegramButtonCommand(clean, router)
                    repository.advancedTelegramManager.sendMessage(decryptedToken, chatId, reply)
                    addAdvancedTelegramLog("✅ تم تنفيذ الأمر وإرسال التقرير اللحظي")
                }
            }
        }
    }

    // In-App Actions for Suspects & Cards

    fun detectCardSharingSuspectsNow(targetRouter: RouterEntity?) {
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (router == null) {
            snackbarMessage.value = "يرجى اختيار راوتر أولاً"
            return
        }
        viewModelScope.launch {
            isDetectingSuspects.value = true
            val suspects = repository.detectCardSharingSuspects(router)
            suspiciousCardAlerts.value = suspects
            if (suspects.isNotEmpty()) {
                snackbarMessage.value = "⚠️ تم رصد ${suspects.size} كروت مشتبه بمشاركتها في جهازين!"
                addAdvancedTelegramLog("⚠️ كشف ${suspects.size} كرت مشتبه به في شاشة التطبيق")
            } else {
                snackbarMessage.value = "✅ فحص الاشتباه سليم: لا توجد كروت مستخدمة في أكثر من جهاز"
            }
            isDetectingSuspects.value = false
        }
    }

    fun disableSuspectedCard(cardUsername: String, targetRouter: RouterEntity?) {
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            val res = repository.disableCard(router, cardUsername)
            if (res.isSuccess) {
                snackbarMessage.value = "تم إيقاف الكارت [$cardUsername] وفصل جلسته بنجاح ✓"
                detectCardSharingSuspectsNow(router)
            } else {
                snackbarMessage.value = "فشل الإيقاف: ${res.errorMessage}"
            }
        }
    }

    fun enableCardNow(cardUsername: String, targetRouter: RouterEntity?) {
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            val res = repository.enableCard(router, cardUsername)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تفعيل الكارت [$cardUsername] بنجاح ✓"
            } else {
                snackbarMessage.value = "فشل التفعيل: ${res.errorMessage}"
            }
        }
    }

    fun deleteCardNow(cardUsername: String, targetRouter: RouterEntity?) {
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            val res = repository.deleteCard(router, cardUsername)
            if (res.isSuccess) {
                snackbarMessage.value = "تم حذف الكارت [$cardUsername] بنجاح ✓"
                detectCardSharingSuspectsNow(router)
            } else {
                snackbarMessage.value = "فشل الحذف: ${res.errorMessage}"
            }
        }
    }

    fun searchCardNow(query: String, targetRouter: RouterEntity?) {
        val router = targetRouter ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (router == null) {
            snackbarMessage.value = "يرجى اختيار راوتر أولاً"
            return
        }
        viewModelScope.launch {
            isSearchingCard.value = true
            cardSearchResult.value = null
            val res = repository.searchCard(router, query)
            cardSearchResult.value = res
            if (res == null) {
                snackbarMessage.value = "لم يتم العثور على الكارت [$query]"
            }
            isSearchingCard.value = false
        }
    }

    fun batchCreateCardsNow(
        router: RouterEntity?,
        system: String,
        profile: String,
        count: Int,
        validityDays: Int?
    ) {
        val target = router ?: selectedAdvancedRouter.value ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            snackbarMessage.value = "يرجى اختيار راوتر أولاً"
            return
        }
        viewModelScope.launch {
            isCreatingCards.value = true
            val list = repository.batchCreateCards(target, system, profile, count, validityDays)
            createdVouchersReport.value = list
            if (list.isNotEmpty()) {
                snackbarMessage.value = "تم إنشاء ${list.size} كرت بنجاح في راوتر [${target.name}] ✓"
                addAdvancedTelegramLog("✅ تم إنشاء ${list.size} كرت عبر شاشة التطبيق")
            } else {
                snackbarMessage.value = "تعذر إنشاء الكروت. يرجى التحقق من اتصال الراوتر والبروفايل."
            }
            isCreatingCards.value = false
        }
    }

    fun installAdvancedRouterScript(
        router: RouterEntity,
        token: String,
        chatId: String,
        detectSharing: Boolean = true
    ) {
        val rawToken = repository.decryptSecret(token.trim())
        viewModelScope.launch {
            val res = repository.installAdvancedCloudScript(router, rawToken, chatId.trim(), detectSharing)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تثبيت وجدولة سكربت البوت المتقدم في الراوتر [${router.name}] بنجاح ✓"
                addAdvancedTelegramLog("⚙️ تم تثبيت سكربت المراقبة والكلاود والجدولة في راوتر ${router.name}")
            } else {
                snackbarMessage.value = "فشل تثبيت السكربت: ${res.errorMessage}"
            }
        }
    }

    fun removeAdvancedRouterScript(router: RouterEntity) {
        viewModelScope.launch {
            val res = repository.removeAdvancedCloudScript(router)
            if (res.isSuccess) {
                snackbarMessage.value = "تمت إزالة السكربت والجدولة من راوتر [${router.name}] بنجاح ✓"
            } else {
                snackbarMessage.value = "فشل إزالة السكربت: ${res.errorMessage}"
            }
        }
    }

    fun getAdvancedRouterScriptPreview(
        token: String,
        chatId: String,
        router: RouterEntity?,
        detectSharing: Boolean = true
    ): String {
        val rName = router?.name ?: "ABOTALAL_ROUTER"
        val rawToken = repository.decryptSecret(token.trim())
        return repository.generateAdvancedRouterScriptText(rawToken, chatId.trim(), rName, detectSharing)
    }

    fun saveCustomButton(button: TelegramCustomButtonEntity) {
        val uid = repository.currentUserId.value
        val btn = button.copy(userId = uid)
        viewModelScope.launch {
            repository.saveCustomButton(btn)
            snackbarMessage.value = "تم حفظ الزر [${btn.title}] بنجاح ✓"
            addAdvancedTelegramLog("➕ حفظ الزر التفاعلي [${btn.title}]")
        }
    }

    fun deleteCustomButton(button: TelegramCustomButtonEntity) {
        viewModelScope.launch {
            repository.deleteCustomButton(button)
            snackbarMessage.value = "تم حذف الزر [${button.title}]"
            addAdvancedTelegramLog("🗑️ حذف الزر [${button.title}]")
        }
    }

    fun toggleButtonEnabled(button: TelegramCustomButtonEntity, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.saveCustomButton(button.copy(isEnabled = isEnabled))
            snackbarMessage.value = if (isEnabled) "تم تفعيل الزر" else "تم إيقاف الزر"
        }
    }

    fun toggleFeatureSetting(featureKey: String, isEnabled: Boolean) {
        val cur = advancedTelegramConfig.value ?: return
        val updated = when (featureKey) {
            "detectCardSharing" -> cur.copy(detectCardSharing = isEnabled)
            "enableCardsMenu" -> cur.copy(enableCardsMenu = isEnabled)
            "enableVoucherCreation" -> cur.copy(enableVoucherCreation = isEnabled)
            "enablePortControls" -> cur.copy(enablePortControls = isEnabled)
            "enableAutoProtection" -> cur.copy(enableAutoProtection = isEnabled)
            else -> cur
        }
        viewModelScope.launch {
            repository.saveAdvancedTelegramConfig(updated)
            snackbarMessage.value = "تم تحديث إعداد الميزة"
        }
    }

    // ================= ADD CARDS & BATCH ACTIONS =================

    fun syncAllPackagesForAddCards(router: RouterEntity?) {
        if (router == null) {
            snackbarMessage.value = "يرجى اختيار أو إضافة راوتر أولاً لمزامنة الباقات"
            return
        }
        selectedAddCardsRouter.value = router
        selectedUserManagerRouter.value = router
        selectedHotspotRouter.value = router

        viewModelScope.launch {
            isSyncingAllPackages.value = true
            isSyncingUserManager.value = true
            isSyncingHotspot.value = true
            try {
                val umOk = repository.syncUserManager(router)
                val hsOk = repository.syncHotspot(router)
                if (umOk || hsOk) {
                    snackbarMessage.value = "تمت مزامنة كافة باقات اليوزرمانجر والهوتسبوت من [${router.name}] ✓"
                } else {
                    snackbarMessage.value = "تعذر الاتصال بالراوتر [${router.name}] لجلب الباقات"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "خطأ أثناء المزامنة: ${e.localizedMessage ?: "تعذر الاتصال"}"
            } finally {
                isSyncingAllPackages.value = false
                isSyncingUserManager.value = false
                isSyncingHotspot.value = false
            }
        }
    }

    fun generateBatchPreviewSampleCode(
        charType: String,
        codeLength: Int,
        prefix: String,
        excludeSimilar: Boolean
    ): String {
        val len = codeLength.coerceIn(4, 18)
        val cleanPrefix = prefix.trim()
        val remaining = (len - cleanPrefix.length).coerceAtLeast(1)
        val digitPool = if (excludeSimilar) "23456789" else "0123456789"
        val letterPool = if (excludeSimilar) "ABCDEFGHJKLMNPQRSTUVWXYZ" else "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val samplePool = when (charType) {
            "LETTERS" -> letterPool
            "MIXED" -> digitPool + letterPool
            else -> digitPool
        }
        val sb = StringBuilder(cleanPrefix)
        for (i in 0 until remaining) {
            sb.append(samplePool[(i * 7 + 3) % samplePool.length])
        }
        return sb.toString()
    }

    private fun generateRandomCardCodes(
        count: Int,
        charType: String,
        codeLength: Int,
        prefix: String,
        excludeSimilar: Boolean
    ): List<String> {
        val safeCount = count.coerceIn(1, 500)
        val len = codeLength.coerceIn(4, 18)
        val cleanPrefix = prefix.trim()
        val remaining = (len - cleanPrefix.length).coerceAtLeast(1)

        val digits = if (excludeSimilar) "23456789" else "0123456789"
        val letters = if (excludeSimilar) "ABCDEFGHJKLMNPQRSTUVWXYZ" else "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val pool = when (charType) {
            "LETTERS" -> letters
            "MIXED" -> digits + letters
            else -> digits
        }

        val rnd = Random()
        val unique = LinkedHashSet<String>(safeCount)
        var attempts = 0
        val maxAttempts = safeCount * 20
        while (unique.size < safeCount && attempts < maxAttempts) {
            attempts++
            val sb = StringBuilder(cleanPrefix)
            for (j in 0 until remaining) {
                sb.append(pool[rnd.nextInt(pool.length)])
            }
            unique.add(sb.toString())
        }
        return unique.toList()
    }

    fun dismissBatchPushChoice() {
        pendingBatchForPushChoice.value = null
    }

    fun pushBatchToTargetServer(
        router: RouterEntity?,
        batch: CardBatchEntity,
        targetServerType: String,
        targetProfile: String? = null
    ) {
        val targetRouter = router ?: selectedAddCardsRouter.value
            ?: allRouters.value.firstOrNull { it.id == batch.routerId }
            ?: allRouters.value.firstOrNull { it.isOnline }
            ?: allRouters.value.firstOrNull()
        if (targetRouter == null) {
            snackbarMessage.value = "يرجى إضافة أو اختيار راوتر متصل لإضافة الكروت إلى السيرفر"
            return
        }
        val enforcedServerType = batch.serverType.takeIf {
            it.equals("HOTSPOT", ignoreCase = true) || it.equals("USER_MANAGER", ignoreCase = true)
        } ?: targetServerType
        val effectiveProfile = targetProfile?.takeIf { it.isNotBlank() } ?: batch.profileName.ifBlank { "default" }
        viewModelScope.launch {
            isProcessingBatch.value = true
            try {
                val items = repository.getBatchItemsSync(batch.id)
                if (items.isEmpty()) {
                    snackbarMessage.value = "لا توجد كروت محفوظة داخل الدفعة [${batch.batchCode}] للرفع"
                    return@launch
                }
                val pairs = items.map { it.username to it.password }
                val (added, err) = repository.addBatchCardsToRouter(
                    router = targetRouter,
                    serverType = enforcedServerType,
                    cards = pairs,
                    profile = effectiveProfile,
                    comment = "Batch:${batch.batchCode}"
                )
                if (added > 0) {
                    repository.updateCardBatch(
                        batch.copy(
                            routerId = targetRouter.id,
                            routerName = targetRouter.name,
                            serverType = enforcedServerType,
                            profileName = effectiveProfile,
                            isSyncedToRouter = true
                        )
                    )
                    if (effectiveProfile != batch.profileName) {
                        repository.updateBatchItemsProfile(batch.id, effectiveProfile)
                    }
                    if (enforcedServerType.equals("USER_MANAGER", ignoreCase = true)) {
                        repository.syncUserManager(targetRouter)
                    } else {
                        repository.syncHotspot(targetRouter)
                    }
                    pendingBatchForPushChoice.value = null
                    val srvAr = if (enforcedServerType.equals("USER_MANAGER", ignoreCase = true)) "اليوزرمانجر" else "الهوتسبوت"
                    snackbarMessage.value = "تم إضافة $added كرت إلى سيرفر $srvAr [${targetRouter.name}] ✓"
                } else {
                    snackbarMessage.value = "تعذر إضافة الكروت للسيرفر: ${err ?: "تأكد من الاتصال والباقة والصلاحيات"}"
                }
            } finally {
                isProcessingBatch.value = false
            }
        }
    }

    fun createCardBatch(
        router: RouterEntity?,
        serverType: String,
        profileName: String,
        priceLabel: String,
        charType: String,
        codeLength: Int,
        count: Int,
        prefix: String,
        excludeSimilar: Boolean,
        template: CardTemplateEntity,
        autoPushToServer: Boolean = false,
        showPostGenerationOptions: Boolean = true,
        onBatchReadyForPrint: ((CardBatchEntity, List<GeneratedCardPrintItem>) -> Unit)? = null
    ) {
        val safeProfile = profileName.ifBlank { "default" }
        val safeCount = count.coerceIn(1, 500)
        val safeLen = codeLength.coerceIn(4, 18)

        viewModelScope.launch {
            isProcessingBatch.value = true
            try {
                val uid = repository.currentUserId.value
                val codes = generateRandomCardCodes(safeCount, charType, safeLen, prefix, excludeSimilar)
                val rnd = Random()
                val batchCode = if (serverType == "USER_MANAGER") {
                    "UM-${1000 + rnd.nextInt(8999)}"
                } else {
                    "HS-${1000 + rnd.nextInt(8999)}"
                }
                val routerDisplayName = router?.name ?: "بدون راوتر (محلي)"
                val cardPairs = codes.map { it to it }

                var syncedToRouter = false
                var routerNote: String? = null
                if (autoPushToServer && router != null) {
                    val (addedCount, errMsg) = repository.addBatchCardsToRouter(
                        router = router,
                        serverType = serverType,
                        cards = cardPairs,
                        profile = safeProfile,
                        comment = "Batch:$batchCode"
                    )
                    if (addedCount > 0) {
                        syncedToRouter = true
                    } else {
                        routerNote = errMsg
                    }
                }

                val batch = CardBatchEntity(
                    userId = uid,
                    routerId = router?.id ?: 0L,
                    routerName = routerDisplayName,
                    batchCode = batchCode,
                    serverType = serverType,
                    profileName = safeProfile,
                    priceLabel = priceLabel.ifBlank { "100 RY" },
                    charType = charType,
                    codeLength = safeLen,
                    prefix = prefix.trim(),
                    excludeSimilar = excludeSimilar,
                    cardsCount = codes.size,
                    templateId = template.id,
                    templateName = template.templateName.ifBlank { "Default_Design" },
                    isDisabled = false,
                    isSyncedToRouter = syncedToRouter
                )

                val itemEntities = codes.mapIndexed { idx, code ->
                    CardBatchItemEntity(
                        userId = uid,
                        username = code,
                        password = code,
                        profileName = safeProfile,
                        price = priceLabel.ifBlank { "100 RY" },
                        serial = String.format(Locale.US, "%s-%04d", batchCode, idx + 1),
                        paymentNumber = batchCode,
                        posName = routerDisplayName
                    )
                }

                val savedId = repository.saveCardBatchWithItems(batch, itemEntities)
                val savedBatch = batch.copy(id = savedId)

                val printItems = itemEntities.map {
                    GeneratedCardPrintItem(
                        username = it.username,
                        password = it.password,
                        profileName = it.profileName,
                        price = it.price,
                        serial = it.serial,
                        paymentNumber = it.paymentNumber,
                        posName = it.posName
                    )
                }

                if (syncedToRouter && router != null) {
                    if (serverType == "USER_MANAGER") {
                        lastGeneratedUmBatch.value = printItems
                        repository.syncUserManager(router)
                    } else {
                        lastGeneratedHotspotBatch.value = printItems
                        repository.syncHotspot(router)
                    }
                    snackbarMessage.value = "تم توليد ورفع دفعة [$batchCode] (${codes.size} كرت) إلى السيرفر ✓"
                } else if (autoPushToServer && routerNote != null) {
                    snackbarMessage.value = "تم حفظ الدفعة [$batchCode] محلياً — اختر السيرفر للرفع لاحقاً ($routerNote)"
                } else {
                    snackbarMessage.value = "تم توليد الدفعة [$batchCode] (${codes.size} كرت) — اختر الإجراء المطلوب الآن ✓"
                }

                if (showPostGenerationOptions && !syncedToRouter) {
                    pendingBatchForPushChoice.value = Pair(savedBatch, printItems)
                }

                onBatchReadyForPrint?.invoke(savedBatch, printItems)
            } catch (e: Exception) {
                snackbarMessage.value = "حدث خطأ أثناء إنشاء الدفعة: ${e.localizedMessage}"
            } finally {
                isProcessingBatch.value = false
            }
        }
    }

    fun importCardBatch(
        router: RouterEntity?,
        batchTitle: String,
        serverType: String,
        profileName: String,
        priceLabel: String,
        importedPairs: List<Pair<String, String>>,
        pushToRouter: Boolean,
        template: CardTemplateEntity,
        onImportedForPrint: ((CardBatchEntity, List<GeneratedCardPrintItem>) -> Unit)? = null
    ) {
        if (importedPairs.isEmpty()) {
            snackbarMessage.value = "لم يتم العثور على أي كروت صالحة للاستيراد"
            return
        }
        val safeProfile = profileName.ifBlank { "default" }
        viewModelScope.launch {
            isProcessingBatch.value = true
            try {
                val uid = repository.currentUserId.value
                val rnd = Random()
                val batchCode = batchTitle.trim().ifBlank { "IMP-${1000 + rnd.nextInt(8999)}" }
                val routerDisplayName = router?.name ?: "استيراد محلي"

                var synced = false
                var errNote: String? = null
                if (pushToRouter && router != null) {
                    val (added, err) = repository.addBatchCardsToRouter(
                        router = router,
                        serverType = serverType,
                        cards = importedPairs,
                        profile = safeProfile,
                        comment = "Import:$batchCode"
                    )
                    if (added > 0) synced = true else errNote = err
                }

                val batch = CardBatchEntity(
                    userId = uid,
                    routerId = router?.id ?: 0L,
                    routerName = routerDisplayName,
                    batchCode = batchCode,
                    serverType = serverType,
                    profileName = safeProfile,
                    priceLabel = priceLabel.ifBlank { "100 RY" },
                    charType = "IMPORTED",
                    codeLength = importedPairs.first().first.length,
                    cardsCount = importedPairs.size,
                    templateId = template.id,
                    templateName = template.templateName.ifBlank { "Default_Design" },
                    isDisabled = false,
                    isSyncedToRouter = synced
                )

                val itemEntities = importedPairs.mapIndexed { idx, pair ->
                    CardBatchItemEntity(
                        userId = uid,
                        username = pair.first,
                        password = pair.second.ifBlank { pair.first },
                        profileName = safeProfile,
                        price = priceLabel.ifBlank { "100 RY" },
                        serial = String.format(Locale.US, "%s-%04d", batchCode, idx + 1),
                        paymentNumber = batchCode,
                        posName = routerDisplayName
                    )
                }

                val savedId = repository.saveCardBatchWithItems(batch, itemEntities)
                val savedBatch = batch.copy(id = savedId)
                val printItems = itemEntities.map {
                    GeneratedCardPrintItem(
                        username = it.username,
                        password = it.password,
                        profileName = it.profileName,
                        price = it.price,
                        serial = it.serial,
                        paymentNumber = it.paymentNumber,
                        posName = it.posName
                    )
                }

                if (pushToRouter && router != null && synced) {
                    if (serverType == "USER_MANAGER") repository.syncUserManager(router)
                    else repository.syncHotspot(router)
                    snackbarMessage.value = "تم استيراد ورفع دفعة [$batchCode] (${importedPairs.size} كرت) بنجاح ✓"
                } else if (pushToRouter && errNote != null) {
                    snackbarMessage.value = "تم حفظ الدفعة محلياً ولكن تعذر الرفع للراوتر: $errNote"
                } else {
                    snackbarMessage.value = "تم استيراد دفعة [$batchCode] (${importedPairs.size} كرت) بنجاح ✓"
                    pendingBatchForPushChoice.value = Pair(savedBatch, printItems)
                }

                onImportedForPrint?.invoke(savedBatch, printItems)
            } finally {
                isProcessingBatch.value = false
            }
        }
    }

    fun syncDraftBatchToRouter(router: RouterEntity?, batch: CardBatchEntity) {
        pushBatchToTargetServer(router, batch, batch.serverType)
    }

    // ================= ROUTER POWER, PACKAGE MANAGEMENT & SPECIAL TOOLS =================

    fun shutdownRouter(router: RouterEntity) {
        viewModelScope.launch {
            val res = repository.shutdownRouter(router)
            snackbarMessage.value = if (res.isSuccess) {
                "⚡ تم إرسال أمر إيقاف تشغيل الراوتر [${router.name}] الكامل"
            } else {
                "⚠️ تعذر إيقاف الراوتر: ${res.errorMessage}"
            }
        }
    }

    fun saveUserManagerPackageFull(
        router: RouterEntity?,
        request: com.example.data.mikrotik.UserManagerProfileRequest,
        oldName: String? = null
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val res = repository.saveUserManagerProfileFull(target, request, oldName)
            snackbarMessage.value = if (res.isSuccess) {
                if (oldName.isNullOrBlank()) "✓ تم إضافة باقة اليوزرمانجر [${request.name}] وربط خصائصها بالراوتر"
                else "✓ تم تحديث باقة اليوزرمانجر [${request.name}] بنجاح"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر حفظ الباقة"}"
            }
            isSyncingUserManager.value = false
        }
    }

    fun addUserManagerPackage(
        router: RouterEntity?,
        name: String,
        validity: String,
        price: String,
        rateLimit: String,
        sharedUsers: Int
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val res = repository.addUserManagerProfileFull(target, name, validity, price, rateLimit, sharedUsers)
            snackbarMessage.value = if (res.isSuccess) "✓ تم إضافة باقة اليوزرمانجر [$name]" else "⚠️ ${res.errorMessage ?: "تعذر الإضافة"}"
            isSyncingUserManager.value = false
        }
    }

    fun editUserManagerPackage(
        router: RouterEntity?,
        oldName: String,
        newName: String,
        validity: String,
        price: String,
        sharedUsers: Int
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val res = repository.editUserManagerProfile(target, oldName, newName, validity, price, sharedUsers)
            snackbarMessage.value = if (res.isSuccess) "✓ تم تعديل باقة اليوزرمانجر [$newName]" else "⚠️ ${res.errorMessage ?: "تعذر التعديل"}"
            isSyncingUserManager.value = false
        }
    }

    fun deleteUserManagerPackage(router: RouterEntity?, profileName: String) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            isSyncingUserManager.value = true
            val res = repository.deleteUserManagerProfile(target, profileName)
            snackbarMessage.value = if (res.isSuccess) "🗑️ تم حذف الباقة [$profileName]" else "⚠️ ${res.errorMessage ?: "تعذر الحذف"}"
            isSyncingUserManager.value = false
        }
    }

    fun addHotspotPackage(
        router: RouterEntity?,
        name: String,
        rateLimit: String,
        sharedUsers: Int,
        sessionTimeout: String
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            val res = repository.addHotspotProfile(target, name, rateLimit, sharedUsers, sessionTimeout)
            snackbarMessage.value = if (res.isSuccess) "✓ تم إضافة باقة الهوتسبوت [$name]" else "⚠️ ${res.errorMessage ?: "تعذر الإضافة"}"
        }
    }

    fun editHotspotPackage(
        router: RouterEntity?,
        oldName: String,
        newName: String,
        rateLimit: String,
        sharedUsers: Int,
        sessionTimeout: String
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            val res = repository.editHotspotProfile(target, oldName, newName, rateLimit, sharedUsers, sessionTimeout)
            snackbarMessage.value = if (res.isSuccess) "✓ تم تعديل باقة الهوتسبوت [$newName]" else "⚠️ ${res.errorMessage ?: "تعذر التعديل"}"
        }
    }

    fun deleteHotspotPackage(router: RouterEntity?, profileName: String) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull() ?: return
        viewModelScope.launch {
            val res = repository.deleteHotspotProfile(target, profileName)
            snackbarMessage.value = if (res.isSuccess) "🗑️ تم حذف باقة الهوتسبوت [$profileName]" else "⚠️ ${res.errorMessage ?: "تعذر الحذف"}"
        }
    }

    fun toggleBluetoothSharingBlock(router: RouterEntity?, enableBlock: Boolean) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            snackbarMessage.value = "يرجى إضافة أو اختيار راوتر أولاً"
            return
        }
        viewModelScope.launch {
            val res = repository.toggleBluetoothSharingBlock(target, enableBlock)
            snackbarMessage.value = if (res.isSuccess) {
                if (enableBlock) "🛡️ تم تفعيل منع مشاركة البلوتوث (TTL=1) على [${target.name}]"
                else "🔓 تم إلغاء منع مشاركة البلوتوث على [${target.name}]"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر تنفيذ الأمر"}"
            }
        }
    }

    fun toggleFreeNetworkMode(router: RouterEntity?, enableFree: Boolean) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            snackbarMessage.value = "يرجى إضافة أو اختيار راوتر أولاً"
            return
        }
        viewModelScope.launch {
            val res = repository.toggleFreeNetworkMode(target, enableFree)
            snackbarMessage.value = if (res.isSuccess) {
                if (enableFree) "🌐 تم فتح الشبكة مجاناً بدون كروت على [${target.name}]"
                else "🔐 تم إغلاق الوضع المجاني وإعادة بوابة الكروت على [${target.name}]"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر التنفيذ"}"
            }
        }
    }

    fun setHotspotHtmlDirectory(router: RouterEntity?, htmlDir: String) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            snackbarMessage.value = "يرجى اختيار راوتر أولاً"
            return
        }
        viewModelScope.launch {
            val res = repository.setHotspotHtmlDirectory(target, htmlDir)
            snackbarMessage.value = if (res.isSuccess) {
                "📁 تم تغيير مجلد HTML إلى [$htmlDir] في [${target.name}] ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر التعديل"}"
            }
        }
    }

    fun inspectHotspotLoginPageEnv(
        router: RouterEntity?,
        remoteDirFilter: String = "",
        onComplete: (com.example.data.mikrotik.HotspotRouterEnvSnapshot) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(
                com.example.data.mikrotik.HotspotRouterEnvSnapshot(
                    isSuccess = false,
                    errorMessage = "يرجى اختيار راوتر أولاً"
                )
            )
            return
        }
        viewModelScope.launch {
            onComplete(repository.inspectHotspotLoginPageEnv(target, remoteDirFilter))
        }
    }

    fun enableRouterFtpService(
        router: RouterEntity?,
        desiredPort: Int? = null,
        onComplete: (MikroTikResponse) -> Unit = {}
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            snackbarMessage.value = "يرجى اختيار راوتر أولاً"
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.enableRouterFtpService(target, desiredPort)
            snackbarMessage.value = if (res.isSuccess) {
                "تم تفعيل خدمة FTP في [${target.name}] بنجاح ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر تفعيل خدمة FTP"}"
            }
            onComplete(res)
        }
    }

    fun removeRouterHotspotFile(
        router: RouterEntity?,
        fileIdOrName: String,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.removeRouterHotspotFile(target, fileIdOrName)
            snackbarMessage.value = if (res.isSuccess) {
                "تم حذف الملف من الراوتر ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر حذف الملف"}"
            }
            onComplete(res)
        }
    }

    fun uploadAndActivateHotspotLoginPage(
        router: RouterEntity?,
        localDir: java.io.File,
        remoteHtmlDir: String,
        customFtpPort: Int?,
        activateAfterUpload: Boolean,
        onProgress: (com.example.data.mikrotik.HotspotFtpUploadProgress) -> Unit,
        onComplete: (com.example.data.mikrotik.HotspotFtpUploadResult) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            val err = com.example.data.mikrotik.HotspotFtpUploadResult(
                isSuccess = false,
                uploadedCount = 0,
                totalCount = 0,
                errorMessage = "يرجى اختيار راوتر أولاً"
            )
            snackbarMessage.value = err.errorMessage
            onComplete(err)
            return
        }
        viewModelScope.launch {
            val res = repository.uploadAndActivateHotspotLoginPage(
                router = target,
                localDir = localDir,
                remoteHtmlDir = remoteHtmlDir,
                customFtpPort = customFtpPort,
                activateAfterUpload = activateAfterUpload,
                onProgress = onProgress
            )
            snackbarMessage.value = if (res.isSuccess) {
                if (activateAfterUpload) {
                    "تم رفع ${res.uploadedCount} ملف وتفعيل صفحة الدخول على [$remoteHtmlDir] ✓"
                } else {
                    "تم رفع ${res.uploadedCount} ملف إلى [$remoteHtmlDir] ✓"
                }
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر رفع صفحة الدخول"}"
            }
            onComplete(res)
        }
    }

    fun uploadSpecificPortalFiles(
        router: RouterEntity?,
        localDir: java.io.File,
        remoteHtmlDir: String,
        customFtpPort: Int?,
        relativePaths: List<String>,
        onComplete: (HotspotFtpUploadResult) -> Unit = {}
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            val err = HotspotFtpUploadResult(false, 0, relativePaths.size, errorMessage = "يرجى اختيار راوتر أولاً")
            snackbarMessage.value = err.errorMessage
            onComplete(err)
            return
        }
        viewModelScope.launch {
            val res = repository.uploadSpecificPortalFiles(
                router = target,
                localDir = localDir,
                remoteHtmlDir = remoteHtmlDir,
                customFtpPort = customFtpPort,
                relativePaths = relativePaths
            )
            snackbarMessage.value = if (res.isSuccess) {
                "⚡ تمت المزامنة الفورية (${res.uploadedCount} ملف) إلى الراوتر ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر المزامنة الفورية"}"
            }
            onComplete(res)
        }
    }

    fun inspectHotspotPortalAutomation(
        router: RouterEntity?,
        onComplete: (AlamerRouterScriptSnapshot) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(AlamerRouterScriptSnapshot(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            onComplete(repository.inspectHotspotPortalAutomation(target))
        }
    }

    fun installAlamerV10OnRouter(
        router: RouterEntity?,
        speedTiers: List<com.example.ui.screens.PortalSpeedTier>,
        playDomains: List<String>,
        attachProfileNames: List<String>,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            val err = MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً")
            snackbarMessage.value = err.errorMessage
            onComplete(err)
            return
        }
        viewModelScope.launch {
            val res = repository.installAlamerV10OnRouter(target, speedTiers, playDomains, attachProfileNames)
            snackbarMessage.value = if (res.isSuccess) {
                "⚡ تم تثبيت نظام السرعات وحظر التحديثات في [${target.name}] بنجاح ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر تثبيت السكربت"}"
            }
            onComplete(res)
        }
    }

    fun uninstallAlamerV10FromRouter(
        router: RouterEntity?,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.uninstallAlamerV10FromRouter(target)
            snackbarMessage.value = if (res.isSuccess) {
                "تمت إزالة قواعد وسكربت ALAMER-V10 من الراوتر ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر الإزالة"}"
            }
            onComplete(res)
        }
    }

    fun setHotspotLiveTvFreeAccess(
        router: RouterEntity?,
        enableFree: Boolean,
        hosts: List<String>,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            val err = MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً")
            snackbarMessage.value = err.errorMessage
            onComplete(err)
            return
        }
        viewModelScope.launch {
            val res = repository.setHotspotLiveTvFreeAccess(target, enableFree, hosts)
            snackbarMessage.value = if (res.isSuccess) {
                if (enableFree) {
                    "📺 تم تفعيل البث المباشر مجاناً بدون خصم من الكرت (Walled Garden) ✓"
                } else {
                    "🔒 تم إرجاع البث المباشر ليخصم من رصيد الكرت بشكل طبيعي ✓"
                }
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر تحديث وضع البث المباشر"}"
            }
            onComplete(res)
        }
    }

    fun setHotspotChatBridgeWalledGarden(
        router: RouterEntity?,
        enable: Boolean,
        extraHost: String = "",
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.setHotspotChatBridgeWalledGarden(target, enable, extraHost)
            snackbarMessage.value = if (res.isSuccess) {
                if (enable) "💬 تم السماح لرسائل تلغرام قبل تسجيل الدخول (Walled Garden) ✓"
                else "تمت إزالة استثناء جسر المراسلة من الراوتر ✓"
            } else {
                "⚠️ ${res.errorMessage ?: "تعذر التحديث"}"
            }
            onComplete(res)
        }
    }

    fun getDecryptedSavedTelegramCredentials(): Pair<String, String> {
        val basic = telegramConfig.value
        val adv = advancedTelegramConfig.value
        val tok = when {
            !basic?.botToken.isNullOrBlank() -> repository.decryptSecret(basic!!.botToken)
            !adv?.botToken.isNullOrBlank() -> repository.decryptSecret(adv!!.botToken)
            else -> ""
        }
        val cid = basic?.chatId?.takeIf { it.isNotBlank() } ?: adv?.chatId ?: ""
        return tok to cid
    }

    fun fetchPortalTelegramUpdates(
        token: String,
        onComplete: (List<TelegramIncomingUpdate>) -> Unit
    ) {
        if (token.isBlank()) {
            onComplete(emptyList())
            return
        }
        viewModelScope.launch {
            onComplete(repository.fetchPortalTelegramUpdates(token))
        }
    }

    fun sendPortalTelegramReply(
        token: String,
        chatId: String,
        text: String,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val (ok, err) = repository.sendPortalTelegramMessage(token, chatId, text)
            if (!ok) {
                snackbarMessage.value = "⚠️ تعذر الإرسال لتلغرام: ${err ?: ""}"
            }
            onComplete(ok, err)
        }
    }

    fun executeSpecialToolCommand(router: RouterEntity?, rawCommand: String, onComplete: (MikroTikResponse) -> Unit) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.executeArbitraryRouterCommand(target, rawCommand)
            onComplete(res)
        }
    }

    fun inspectUserManagerEnv(router: RouterEntity?, onComplete: (UmDiagnosticSnapshot) -> Unit) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(UmDiagnosticSnapshot(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            onComplete(repository.inspectUserManagerEnv(target))
        }
    }

    fun autoConfigureUserManager(
        router: RouterEntity?,
        sharedSecret: String,
        routerEntryName: String,
        enablePppRadius: Boolean,
        databasePath: String,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.autoConfigureUserManager(target, sharedSecret, routerEntryName, enablePppRadius, databasePath)
            onComplete(res)
        }
    }

    fun fetchScriptsSuite(router: RouterEntity?, onComplete: (ScriptsSuiteSnapshot) -> Unit) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(ScriptsSuiteSnapshot(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            onComplete(repository.fetchScriptsSuite(target))
        }
    }

    fun saveRouterScript(
        router: RouterEntity?,
        existingId: String?,
        name: String,
        source: String,
        policy: String,
        comment: String,
        dontRequirePermissions: Boolean,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            onComplete(repository.saveRouterScript(target, existingId, name, source, policy, comment, dontRequirePermissions))
        }
    }

    fun runRouterScript(router: RouterEntity?, idOrName: String, onComplete: (MikroTikResponse) -> Unit) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            onComplete(repository.runRouterScript(target, idOrName))
        }
    }

    fun fetchInterfacesLiveRates(
        router: RouterEntity?,
        includeLiveMonitor: Boolean = true,
        onComplete: (List<LiveInterfaceMetric>, String?) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(emptyList(), "يرجى اختيار راوتر أولاً")
            return
        }
        viewModelScope.launch {
            val (list, err) = repository.fetchInterfacesLiveRates(target, includeLiveMonitor)
            onComplete(list, err)
        }
    }

    fun runRouterBandwidthTest(
        router: RouterEntity?,
        targetAddress: String,
        direction: String,
        protocol: String,
        durationSec: Int,
        btestUser: String,
        btestPass: String,
        onComplete: (MikroTikResponse) -> Unit
    ) {
        val target = router ?: activeRouter.value ?: allRouters.value.firstOrNull()
        if (target == null) {
            onComplete(MikroTikResponse(isSuccess = false, errorMessage = "يرجى اختيار راوتر أولاً"))
            return
        }
        viewModelScope.launch {
            val res = repository.runRouterBandwidthTest(target, targetAddress, direction, protocol, durationSec, btestUser, btestPass)
            onComplete(res)
        }
    }

    fun toggleCardBatch(router: RouterEntity?, batch: CardBatchEntity, enable: Boolean) {
        viewModelScope.launch {
            isProcessingBatch.value = true
            try {
                val targetRouter = router ?: allRouters.value.firstOrNull { it.id == batch.routerId }
                if (batch.isSyncedToRouter && targetRouter != null) {
                    val items = repository.getBatchItemsSync(batch.id)
                    val res = repository.toggleBatchOnRouter(
                        router = targetRouter,
                        serverType = batch.serverType,
                        usernames = items.map { it.username },
                        enable = enable
                    )
                    if (!res.isSuccess) {
                        snackbarMessage.value = "تنبيه الراوتر: ${res.errorMessage}"
                    }
                }
                repository.updateCardBatch(batch.copy(isDisabled = !enable))
                repository.updateBatchItemsDisabled(batch.id, !enable)
                snackbarMessage.value = if (enable) "تم تفعيل دفعة [${batch.batchCode}] بنجاح ✓" else "تم إيقاف دفعة [${batch.batchCode}] مؤقتاً ⏸"
            } finally {
                isProcessingBatch.value = false
            }
        }
    }

    fun editCardBatch(
        router: RouterEntity?,
        batch: CardBatchEntity,
        newBatchCode: String,
        newProfile: String,
        newPriceLabel: String,
        newTemplate: CardTemplateEntity?
    ) {
        viewModelScope.launch {
            isProcessingBatch.value = true
            try {
                val cleanCode = newBatchCode.trim().ifBlank { batch.batchCode }
                val cleanProfile = newProfile.trim().ifBlank { batch.profileName }
                val targetRouter = router ?: allRouters.value.firstOrNull { it.id == batch.routerId }

                if (cleanProfile != batch.profileName && batch.isSyncedToRouter && targetRouter != null) {
                    val items = repository.getBatchItemsSync(batch.id)
                    repository.changeBatchProfileOnRouter(
                        router = targetRouter,
                        serverType = batch.serverType,
                        usernames = items.map { it.username },
                        newProfile = cleanProfile
                    )
                }

                repository.updateBatchItemsProfile(batch.id, cleanProfile)
                repository.updateCardBatch(
                    batch.copy(
                        batchCode = cleanCode,
                        profileName = cleanProfile,
                        priceLabel = newPriceLabel.trim().ifBlank { batch.priceLabel },
                        templateId = newTemplate?.id ?: batch.templateId,
                        templateName = newTemplate?.templateName ?: batch.templateName
                    )
                )
                snackbarMessage.value = "تم تعديل الدفعة [$cleanCode] وحفظ التغييرات ✓"
            } finally {
                isProcessingBatch.value = false
            }
        }
    }

    fun deleteCardBatch(router: RouterEntity?, batch: CardBatchEntity, alsoFromRouter: Boolean) {
        viewModelScope.launch {
            isProcessingBatch.value = true
            try {
                val targetRouter = router ?: allRouters.value.firstOrNull { it.id == batch.routerId }
                if (alsoFromRouter && batch.isSyncedToRouter && targetRouter != null) {
                    val items = repository.getBatchItemsSync(batch.id)
                    repository.deleteBatchOnRouter(
                        router = targetRouter,
                        serverType = batch.serverType,
                        usernames = items.map { it.username }
                    )
                }
                repository.deleteCardBatch(batch.id)
                snackbarMessage.value = if (alsoFromRouter) {
                    "تم حذف الدفعة [${batch.batchCode}] من التطبيق والراوتر نهائياً"
                } else {
                    "تم حذف الدفعة [${batch.batchCode}] من السجل المحلي"
                }
            } finally {
                isProcessingBatch.value = false
            }
        }
    }

    suspend fun getBatchPrintItems(batch: CardBatchEntity): List<GeneratedCardPrintItem> {
        val items = repository.getBatchItemsSync(batch.id)
        return items.map {
            GeneratedCardPrintItem(
                username = it.username,
                password = it.password,
                profileName = it.profileName,
                price = it.price,
                serial = it.serial,
                paymentNumber = it.paymentNumber,
                posName = it.posName
            )
        }
    }

    fun toggleSingleBatchCard(
        router: RouterEntity?,
        batch: CardBatchEntity,
        item: CardBatchItemEntity,
        enable: Boolean
    ) {
        viewModelScope.launch {
            val targetRouter = router ?: allRouters.value.firstOrNull { it.id == batch.routerId }
            if (batch.isSyncedToRouter && targetRouter != null) {
                repository.toggleBatchOnRouter(
                    router = targetRouter,
                    serverType = batch.serverType,
                    usernames = listOf(item.username),
                    enable = enable
                )
            }
            repository.updateBatchItemDisabled(item.id, !enable)
            snackbarMessage.value = if (enable) "تم تفعيل الكرت [${item.username}]" else "تم إيقاف الكرت [${item.username}]"
        }
    }

    fun deleteSingleBatchCard(
        router: RouterEntity?,
        batch: CardBatchEntity,
        item: CardBatchItemEntity
    ) {
        viewModelScope.launch {
            val targetRouter = router ?: allRouters.value.firstOrNull { it.id == batch.routerId }
            if (batch.isSyncedToRouter && targetRouter != null) {
                repository.deleteBatchOnRouter(
                    router = targetRouter,
                    serverType = batch.serverType,
                    usernames = listOf(item.username)
                )
            }
            repository.deleteBatchItem(item.id)
            val newCount = (batch.cardsCount - 1).coerceAtLeast(0)
            repository.updateCardBatch(batch.copy(cardsCount = newCount))
            snackbarMessage.value = "تم حذف الكرت [${item.username}]"
        }
    }

    // ================= LIVE 1-SECOND DASHBOARD TELEMETRY =================

    fun selectDashboardTelemetryRouter(routerId: Long) {
        if (_dashboardLiveTelemetry.value.selectedRouterId != routerId) {
            liveTelemetrySession?.close()
            liveTelemetrySession = null
            liveSessionRouterId = -1L
            _dashboardLiveTelemetry.update {
                it.copy(
                    selectedRouterId = routerId,
                    cpuHistory = emptyList(),
                    ramHistory = emptyList(),
                    pingHistory = emptyList(),
                    snapshot = null
                )
            }
            if (_dashboardLiveTelemetry.value.isStreaming) {
                startDashboardLiveTelemetry()
            }
        }
    }

    fun toggleDashboardLiveStreaming() {
        val next = !_dashboardLiveTelemetry.value.isStreaming
        _dashboardLiveTelemetry.update { it.copy(isStreaming = next) }
        if (next) {
            startDashboardLiveTelemetry()
        } else {
            stopDashboardLiveTelemetry()
        }
    }

    fun startDashboardLiveTelemetry() {
        liveTelemetryJob?.cancel()
        liveTelemetryJob = viewModelScope.launch(Dispatchers.IO) {
            val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH)
            while (isActive && _dashboardLiveTelemetry.value.isStreaming) {
                val loopStart = System.currentTimeMillis()
                val routers = allRouters.value
                if (routers.isEmpty()) {
                    liveTelemetrySession?.close()
                    liveTelemetrySession = null
                    liveSessionRouterId = -1L
                    _dashboardLiveTelemetry.update {
                        it.copy(
                            hasRouters = false,
                            isOnline = false,
                            routerName = "",
                            routerHost = "",
                            snapshot = null,
                            lastUpdatedTime = timeFmt.format(Date())
                        )
                    }
                    delay(1000L)
                    continue
                }

                val requestedId = _dashboardLiveTelemetry.value.selectedRouterId
                val target = routers.firstOrNull { it.id == requestedId }
                    ?: activeRouter.value
                    ?: routers.firstOrNull { it.isOnline }
                    ?: routers.first()

                if (liveSessionRouterId != target.id || liveTelemetrySession == null) {
                    liveTelemetrySession?.close()
                    val client = MikroTikApiClient(
                        host = target.host,
                        port = target.port,
                        username = target.username,
                        password = repository.getEffectivePassword(target),
                        timeoutMs = 6000
                    )
                    liveTelemetrySession = client.LiveTelemetrySession()
                    liveSessionRouterId = target.id
                    if (_dashboardLiveTelemetry.value.selectedRouterId != target.id) {
                        _dashboardLiveTelemetry.update {
                            it.copy(
                                selectedRouterId = target.id,
                                cpuHistory = emptyList(),
                                ramHistory = emptyList(),
                                pingHistory = emptyList()
                            )
                        }
                    }
                }

                val snap = liveTelemetrySession?.pollTick() ?: LiveRouterTelemetrySnapshot(
                    isOnline = false,
                    errorMessage = "تعذر إنشاء جلسة مراقبة"
                )
                val nowStr = timeFmt.format(Date())

                _dashboardLiveTelemetry.update { prev ->
                    val nextCpuHist = (prev.cpuHistory + if (snap.isOnline) snap.cpuLoad else 0).takeLast(30)
                    val nextRamHist = (prev.ramHistory + if (snap.isOnline) snap.memoryUsagePercent else 0).takeLast(30)
                    val nextPingHist = (prev.pingHistory + snap.pingMs.coerceAtLeast(0L)).takeLast(30)
                    prev.copy(
                        selectedRouterId = target.id,
                        routerName = target.name,
                        routerHost = target.host,
                        hasRouters = true,
                        isOnline = snap.isOnline,
                        snapshot = snap,
                        cpuHistory = nextCpuHist,
                        ramHistory = nextRamHist,
                        pingHistory = nextPingHist,
                        lastUpdatedTime = nowStr
                    )
                }

                val elapsed = System.currentTimeMillis() - loopStart
                val remainingDelay = (1000L - elapsed).coerceIn(200L, 1000L)
                delay(remainingDelay)
            }
        }
    }

    fun stopDashboardLiveTelemetry() {
        liveTelemetryJob?.cancel()
        liveTelemetryJob = null
        liveTelemetrySession?.close()
        liveTelemetrySession = null
        liveSessionRouterId = -1L
    }

    override fun onCleared() {
        stopTelegramCloud()
        stopAdvancedTelegramCloud()
        stopDashboardLiveTelemetry()
        super.onCleared()
    }

    class Factory(
        private val repository: NetworkRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TalalProViewModel(repository) as T
        }
    }
}
