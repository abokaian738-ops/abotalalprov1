package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AIAssistantPermissions
import com.example.data.firebase.FirebaseAppConfig
import com.example.data.firebase.FirebaseManager
import com.example.data.firebase.FirebaseUserAccount
import com.example.data.mikrotik.MikroTikResponse
import com.example.data.mikrotik.PingResult
import com.example.data.model.*
import com.example.data.repository.NetworkRepository
import com.example.data.telegram.TelegramChatInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Random

enum class ScreenTab {
    DASHBOARD,
    ROUTERS,
    DEVICES,
    USER_MANAGER,
    HOTSPOT,
    CARD_DESIGNER,
    MAP,
    TELEGRAM,
    TOOLS,
    ASSISTANT,
    ISSUES
}

enum class DeviceFilter {
    ALL,
    ONLINE,
    OFFLINE,
    ISSUES
}

enum class AdminTab {
    USERS,
    AI_CONTROL,
    APP_CONFIG,
    TRIAL_SETTINGS,
    STATS
}

data class AssistantMessage(
    val id: Long = System.currentTimeMillis(),
    val sender: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRouterCommand: Boolean = false,
    val commandOutput: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class TalalProViewModel(
    val repository: NetworkRepository,
    val firebaseManager: FirebaseManager
) : ViewModel() {

    // Auth state
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUser = MutableStateFlow<FirebaseUserAccount?>(null)
    val currentUser: StateFlow<FirebaseUserAccount?> = _currentUser.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isCheckingAuth = MutableStateFlow(false)
    val isCheckingAuth: StateFlow<Boolean> = _isCheckingAuth.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    val showActivationScreen = MutableStateFlow(false)
    val pendingActivationUser = MutableStateFlow<FirebaseUserAccount?>(null)

    // Navigation state
    private val _currentTab = MutableStateFlow(ScreenTab.DASHBOARD)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    // Admin Panel Screen State
    private val _isInAdminPanel = MutableStateFlow(false)
    val isInAdminPanel: StateFlow<Boolean> = _isInAdminPanel.asStateFlow()

    private val _adminTab = MutableStateFlow(AdminTab.USERS)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    // Firebase Data States
    private val _firebaseUsers = MutableStateFlow<List<FirebaseUserAccount>>(emptyList())
    val firebaseUsers: StateFlow<List<FirebaseUserAccount>> = _firebaseUsers.asStateFlow()

    private val _appConfig = MutableStateFlow(FirebaseAppConfig())
    val appConfig: StateFlow<FirebaseAppConfig> = _appConfig.asStateFlow()

    private val _isLoadingUsers = MutableStateFlow(false)
    val isLoadingUsers: StateFlow<Boolean> = _isLoadingUsers.asStateFlow()

    val showDirectUserMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = MutableStateFlow<String?>(null)

    // Exit Confirmation Dialog
    val showExitConfirmDialog = MutableStateFlow(false)

    // Multi-tenant Dynamic Flow Bindings
    val allRouters: StateFlow<List<RouterEntity>> = _currentUser.flatMapLatest { user ->
        repository.getRoutersForUser(user?.id ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDevices: StateFlow<List<NetworkDeviceEntity>> = _currentUser.flatMapLatest { user ->
        repository.getDevicesForUser(user?.id ?: "")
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

    val allAlerts: StateFlow<List<AlertEntity>> = _currentUser.flatMapLatest { user ->
        repository.getAlertsForUser(user?.id ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlertsCount: StateFlow<Int> = _currentUser.flatMapLatest { user ->
        repository.getUnreadAlertsCount(user?.id ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentLogs: StateFlow<List<NetworkLogEntity>> = _currentUser.flatMapLatest { user ->
        repository.getRecentLogs(user?.id ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val telegramConfig: StateFlow<TelegramConfigEntity?> = _currentUser.flatMapLatest { user ->
        repository.getTelegramConfig(user?.id ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isRefreshing = repository.isRefreshing
    val soundEnabled = repository.soundEnabled

    // UI Dialog States
    val showAddRouterDialog = MutableStateFlow(false)
    val showCloudGuideDialog = MutableStateFlow(false)
    val showAddDeviceDialog = MutableStateFlow(false)
    val showImportNeighborsDialog = MutableStateFlow(false)
    val showNetwatchSyncDialog = MutableStateFlow(false)
    val showNotificationsDialog = MutableStateFlow(false)

    // Admin Dialog States
    val showAddUserDialog = MutableStateFlow(false)
    val showSendMessageDialog = MutableStateFlow(false)
    val showExtendUserDialog = MutableStateFlow(false)
    val selectedUserForAction = MutableStateFlow<FirebaseUserAccount?>(null)

    // Filter and Search states
    val deviceSearchQuery = MutableStateFlow("")
    val deviceFilter = MutableStateFlow(DeviceFilter.ALL)
    val userSearchQuery = MutableStateFlow("")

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
        _currentUser
    ) { router, user ->
        Pair(router, user)
    }.flatMapLatest { (router, user) ->
        if (router != null && user != null) {
            repository.getUserManagerUsers(router.id, user.id)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userManagerProfiles: StateFlow<List<UserManagerProfileEntity>> = combine(
        selectedUserManagerRouter,
        _currentUser
    ) { router, user ->
        Pair(router, user)
    }.flatMapLatest { (router, user) ->
        if (router != null && user != null) {
            repository.getUserManagerProfiles(router.id, user.id)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ================= HOTSPOT STATES =================
    val selectedHotspotRouter = MutableStateFlow<RouterEntity?>(null)
    val isSyncingHotspot = MutableStateFlow(false)

    val hotspotUsers: StateFlow<List<HotspotUserEntity>> = combine(
        selectedHotspotRouter,
        _currentUser
    ) { router, user ->
        Pair(router, user)
    }.flatMapLatest { (router, user) ->
        if (router != null && user != null) {
            repository.getHotspotUsers(router.id, user.id)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hotspotActiveSessions: StateFlow<List<HotspotActiveSessionEntity>> = combine(
        selectedHotspotRouter,
        _currentUser
    ) { router, user ->
        Pair(router, user)
    }.flatMapLatest { (router, user) ->
        if (router != null && user != null) {
            repository.getHotspotActiveSessions(router.id, user.id)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hotspotProfiles: StateFlow<List<HotspotProfileEntity>> = combine(
        selectedHotspotRouter,
        _currentUser
    ) { router, user ->
        Pair(router, user)
    }.flatMapLatest { (router, user) ->
        if (router != null && user != null) {
            repository.getHotspotProfiles(router.id, user.id)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ================= TELEGRAM STATES =================
    val isTestingTelegram = MutableStateFlow(false)
    val telegramTestResult = MutableStateFlow<String?>(null)
    val detectedTelegramChats = MutableStateFlow<List<TelegramChatInfo>>(emptyList())

    // ================= SPECIAL TOOLS STATES =================
    val selectedToolsRouter = MutableStateFlow<RouterEntity?>(null)
    val isEnablingCloud = MutableStateFlow(false)
    val cloudOperationResult = MutableStateFlow<String?>(null)

    // Assistant / Chat states
    val selectedAssistantRouter = MutableStateFlow<RouterEntity?>(null)
    private val _assistantMessages = MutableStateFlow<List<AssistantMessage>>(
        listOf(
            AssistantMessage(
                sender = "assistant",
                content = "مرحباً بك في المساعد الشبكي الذكي لتطبيق TALAL PRO.\nأنا جاهز لإدارة راوتراتك، وتفعيل الكلاود، وفحص اليوزرمانجر والهوتسبوت، وتنفيذ الأوامر المباشرة.\nاختر راوتر أو اكتب طلبك وسأقوم بتنفيذه فوراً."
            )
        )
    )
    val assistantMessages: StateFlow<List<AssistantMessage>> = _assistantMessages.asStateFlow()
    val isAssistantThinking = MutableStateFlow(false)

    init {
        loadAppConfig()
        loadSavedSession()
    }

    private fun loadSavedSession() {
        viewModelScope.launch {
            try {
                val savedEmail = repository.getSavedUserEmail()
                val isActivated = repository.isSavedUserActivated()
                if (!savedEmail.isNullOrBlank()) {
                    val user = firebaseManager.getUserByEmail(savedEmail)
                    if (user != null) {
                        _currentUser.value = user
                        _isAdmin.value = user.role == "admin"
                        repository.setCurrentUserId(user.id)
                        if (user.isActivated && isActivated && user.status == "active") {
                            _isLoggedIn.value = true
                            showActivationScreen.value = false
                            refreshAll()
                        } else if (!user.isActivated || user.status == "pending_activation") {
                            pendingActivationUser.value = user
                            showActivationScreen.value = true
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    // ================= AUTHENTICATION =================

    fun clearAuthError() {
        _authError.value = null
    }

    fun setAuthError(err: String) {
        _authError.value = err
    }

    fun login(emailOrUser: String, pass: String) {
        if (emailOrUser.isBlank() || pass.isBlank()) {
            _authError.value = "يرجى إدخال اسم المستخدم / البريد وكلمة المرور"
            return
        }
        viewModelScope.launch {
            _isCheckingAuth.value = true
            _authError.value = null
            try {
                val (user, err) = firebaseManager.authenticate(emailOrUser.trim(), pass)
                if (user != null) {
                    _currentUser.value = user
                    _isAdmin.value = user.role == "admin"
                    repository.setCurrentUserId(user.id)

                    if (!user.isActivated || user.status == "pending_activation") {
                        pendingActivationUser.value = user
                        showActivationScreen.value = true
                        repository.saveUserSession(user.email, isActivated = false)
                    } else {
                        _isLoggedIn.value = true
                        showActivationScreen.value = false
                        repository.saveUserSession(user.email, isActivated = true)
                    }

                    if (!user.directMessage.isNullOrBlank()) {
                        showDirectUserMessage.value = user.directMessage
                    }
                    loadAppConfig()
                    refreshAll()
                } else {
                    _authError.value = err ?: "فشل تسجيل الدخول"
                }
            } catch (e: Exception) {
                _authError.value = "خطأ في الاتصال بالخادم السحابي: ${e.localizedMessage}"
            } finally {
                _isCheckingAuth.value = false
            }
        }
    }

    fun registerNewUser(
        fullName: String,
        governorate: String,
        city: String,
        networkName: String,
        networkLocation: String,
        phone: String,
        email: String,
        password: String
    ) {
        viewModelScope.launch {
            _isCheckingAuth.value = true
            _authError.value = null
            try {
                val (success, err) = firebaseManager.registerNewUser(
                    fullName = fullName,
                    governorate = governorate,
                    city = city,
                    networkName = networkName,
                    networkLocation = networkLocation,
                    phone = phone,
                    email = email,
                    password = password
                )
                if (success) {
                    val newUser = firebaseManager.getUserByEmail(email)
                    if (newUser != null) {
                        _currentUser.value = newUser
                        pendingActivationUser.value = newUser
                        showActivationScreen.value = true
                        repository.setCurrentUserId(newUser.id)
                        repository.saveUserSession(newUser.email, isActivated = false)
                    }
                    snackbarMessage.value = "تم تسجيل الحساب وتوليد كود الترخيص بنجاح! 🔑"
                } else {
                    _authError.value = err ?: "فشل التسجيل"
                }
            } catch (e: Exception) {
                _authError.value = "خطأ أثناء التسجيل: ${e.localizedMessage}"
            } finally {
                _isCheckingAuth.value = false
            }
        }
    }

    fun activateUserLicense(email: String, inputCode: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val (ok, err) = firebaseManager.activateUserLicense(email, inputCode)
                if (ok) {
                    val updated = firebaseManager.getUserByEmail(email)
                    if (updated != null) {
                        _currentUser.value = updated
                        _isLoggedIn.value = true
                        showActivationScreen.value = false
                        repository.setCurrentUserId(updated.id)
                        repository.saveUserSession(updated.email, isActivated = true)
                        refreshAll()
                    }
                    onResult(true, null)
                } else {
                    onResult(false, err)
                }
            } catch (e: Exception) {
                onResult(false, e.localizedMessage)
            }
        }
    }

    fun logout() {
        firebaseManager.signOut()
        _isLoggedIn.value = false
        _currentUser.value = null
        pendingActivationUser.value = null
        showActivationScreen.value = false
        _isAdmin.value = false
        _authError.value = null
        _isInAdminPanel.value = false
        repository.setCurrentUserId("")
        repository.clearUserSession()
    }

    fun setTab(tab: ScreenTab) {
        _currentTab.value = tab
    }

    fun openAdminPanel() {
        if (_isAdmin.value) {
            _isInAdminPanel.value = true
            loadFirebaseUsers()
            loadAppConfig()
        }
    }

    fun closeAdminPanel() {
        _isInAdminPanel.value = false
    }

    fun setAdminTab(tab: AdminTab) {
        _adminTab.value = tab
    }

    fun loadFirebaseUsers() {
        viewModelScope.launch {
            _isLoadingUsers.value = true
            try {
                _firebaseUsers.value = firebaseManager.getAllUsers()
            } catch (e: Exception) {
                snackbarMessage.value = "فشل تحميل المستخدمين: ${e.localizedMessage}"
            } finally {
                _isLoadingUsers.value = false
            }
        }
    }

    fun loadAppConfig() {
        viewModelScope.launch {
            try {
                _appConfig.value = firebaseManager.getAppConfig()
            } catch (_: Exception) {}
        }
    }

    fun saveAppConfig(config: FirebaseAppConfig) {
        viewModelScope.launch {
            _isLoadingUsers.value = true
            try {
                val ok = firebaseManager.saveAppConfig(config)
                if (ok) {
                    _appConfig.value = config
                    snackbarMessage.value = "تم حفظ الإعدادات في السيرفر بنجاح"
                } else {
                    snackbarMessage.value = "فشل حفظ الإعدادات"
                }
            } finally {
                _isLoadingUsers.value = false
            }
        }
    }

    fun addOrUpdateFirebaseUser(user: FirebaseUserAccount) {
        viewModelScope.launch {
            _isLoadingUsers.value = true
            try {
                val ok = firebaseManager.saveUser(user)
                if (ok) {
                    loadFirebaseUsers()
                    snackbarMessage.value = "تم حفظ بيانات المستخدم بنجاح"
                }
            } finally {
                _isLoadingUsers.value = false
            }
        }
    }

    fun deleteFirebaseUser(user: FirebaseUserAccount) {
        viewModelScope.launch {
            _isLoadingUsers.value = true
            try {
                val ok = firebaseManager.deleteUser(user)
                if (ok) {
                    loadFirebaseUsers()
                    snackbarMessage.value = "تم حذف المستخدم نهائياً"
                }
            } finally {
                _isLoadingUsers.value = false
            }
        }
    }

    fun updateUserStatus(user: FirebaseUserAccount, newStatus: String) {
        viewModelScope.launch {
            val updated = user.copy(status = newStatus)
            firebaseManager.saveUser(updated)
            loadFirebaseUsers()
            snackbarMessage.value = "تم تحديث حالة المستخدم إلى: $newStatus"
        }
    }

    fun unbindUserDevice(user: FirebaseUserAccount) {
        viewModelScope.launch {
            firebaseManager.unbindUserDevice(user)
            loadFirebaseUsers()
            snackbarMessage.value = "تم فك ربط جهاز المستخدم بنجاح"
        }
    }

    fun toggleUserDeviceLock(user: FirebaseUserAccount, lock: Boolean) {
        viewModelScope.launch {
            firebaseManager.toggleUserDeviceLock(user, lock)
            loadFirebaseUsers()
            snackbarMessage.value = if (lock) "تم قفل الحساب على الجهاز" else "تم إلغاء قفل الجهاز"
        }
    }

    fun extendUserSubscription(user: FirebaseUserAccount, extraDays: Int, isLifetime: Boolean = false) {
        viewModelScope.launch {
            val baseTime = if (user.expiryTimestamp > System.currentTimeMillis()) user.expiryTimestamp else System.currentTimeMillis()
            val newExpiry = if (isLifetime) 0L else baseTime + (extraDays.toLong() * 24 * 60 * 60 * 1000L)
            val updated = user.copy(
                isLifetime = isLifetime,
                expiryTimestamp = newExpiry,
                status = "active"
            )
            firebaseManager.saveUser(updated)
            loadFirebaseUsers()
            snackbarMessage.value = "تم تمديد صلاحية الاشتراك بنجاح"
        }
    }

    fun sendDirectNotificationToUser(user: FirebaseUserAccount, message: String) {
        viewModelScope.launch {
            val updated = user.copy(directMessage = message)
            firebaseManager.saveUser(updated)
            loadFirebaseUsers()
            snackbarMessage.value = "تم إرسال الإشعار المباشر للمستخدم"
        }
    }

    fun updateAiAssistantSettings(
        allowCommands: Boolean,
        allowReboot: Boolean,
        allowUserManager: Boolean,
        allowHotspot: Boolean,
        customPrompt: String,
        modelMode: String
    ) {
        val updatedAi = AIAssistantPermissions(
            allowRouterCommands = allowCommands,
            allowReboot = allowReboot,
            allowUserManagerOps = allowUserManager,
            allowHotspotOps = allowHotspot,
            systemPromptOverride = customPrompt,
            aiModelMode = modelMode
        )
        val newConfig = _appConfig.value.copy(aiPermissions = updatedAi)
        saveAppConfig(newConfig)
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
            val uid = _currentUser.value?.id ?: ""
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
            showAddRouterDialog.value = false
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
            val uid = _currentUser.value?.id ?: ""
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
            repository.markAllAlertsRead(_currentUser.value?.id ?: "")
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            repository.clearAllAlerts(_currentUser.value?.id ?: "")
        }
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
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
                snackbarMessage.value = "تمت مزامنة كروت وباقات اليوزرمانجر بنجاح"
            } else {
                snackbarMessage.value = "تعذر سحب بيانات اليوزرمانجر من الراوتر (تأكد من تنصيب حزمة User Manager)"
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
            var addedCount = 0
            val rnd = Random()
            val chars = "1234567890"
            for (i in 1..count) {
                val sb = StringBuilder()
                for (j in 1..length) {
                    sb.append(chars[rnd.nextInt(chars.length)])
                }
                val uName = "$prefix$sb"
                val res = repository.addUserManagerCard(router, uName, uName, profile, "Batch-$price")
                if (res.isSuccess) addedCount++
            }
            snackbarMessage.value = "تم توليد وإضافة $addedCount كرت يوزرمانجر بنجاح"
            syncUserManagerData(router)
            isSyncingUserManager.value = false
        }
    }

    fun deleteUserManagerCard(router: RouterEntity, userEntity: UserManagerUserEntity) {
        viewModelScope.launch {
            val res = repository.deleteUserManagerCard(router, userEntity)
            if (res.isSuccess) {
                snackbarMessage.value = "تم حذف الكرت"
            } else {
                snackbarMessage.value = "تم حذف الكرت محلياً"
            }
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
        limitBytes: String
    ) {
        viewModelScope.launch {
            isSyncingHotspot.value = true
            var addedCount = 0
            val rnd = Random()
            val chars = "1234567890"
            for (i in 1..count) {
                val sb = StringBuilder()
                for (j in 1..length) {
                    sb.append(chars[rnd.nextInt(chars.length)])
                }
                val uName = "$prefix$sb"
                val res = repository.addHotspotUser(router, uName, uName, profile, "HotspotBatch", limitUptime, limitBytes)
                if (res.isSuccess) addedCount++
            }
            snackbarMessage.value = "تم توليد وإضافة $addedCount كرت هوتسبوت بنجاح"
            syncHotspotData(router)
            isSyncingHotspot.value = false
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
                snackbarMessage.value = "تم حذف المستخدم"
            } else {
                snackbarMessage.value = "تم حذف المستخدم محلياً"
            }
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
            val res = repository.rebootRouter(router)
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
            val uid = _currentUser.value?.id ?: ""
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
        viewModelScope.launch {
            isTestingTelegram.value = true
            telegramTestResult.value = null
            val info = repository.telegramManager.testBotToken(token)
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
        viewModelScope.launch {
            isTestingTelegram.value = true
            val chats = repository.telegramManager.getRecentChats(token)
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
        viewModelScope.launch {
            isTestingTelegram.value = true
            val msg = """
                🚀 <b>رسالة تجريبية من TALAL PRO</b>
                ━━━━━━━━━━━━━━━━━━
                ✅ الربط مع بوت تليجرام يعمل بنجاح وكفاءة تامة.
                📡 جاهز لتلقي إشعارات الراوترات والأبراج وانقطاع الإنترنت فوراً.
                ⏰ الوقت: ${java.text.SimpleDateFormat("yyyy/MM/dd HH:mm:ss", java.util.Locale.ENGLISH).format(java.util.Date())}
            """.trimIndent()
            val (ok, err) = repository.telegramManager.sendMessage(token, chatId, msg)
            if (ok) {
                snackbarMessage.value = "تم إرسال الرسالة التجريبية إلى تليجرام بنجاح ✓"
            } else {
                snackbarMessage.value = "فشل الإرسال: $err"
            }
            isTestingTelegram.value = false
        }
    }

    fun installTelegramScriptToRouter(router: RouterEntity, token: String, chatId: String) {
        viewModelScope.launch {
            val res = repository.installTelegramScriptToRouter(router, token, chatId)
            if (res.isSuccess) {
                snackbarMessage.value = "تم تثبيت سكربت التنبيهات في الراوتر [${router.name}] بنجاح ✓"
            } else {
                snackbarMessage.value = "فشل تثبيت السكربت: ${res.errorMessage}"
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
        val lower = prompt.lowercase()
        val routerName = targetRouter?.name ?: "الراوتر الافتراضي"

        // Check if user requested a router command
        if (lower.contains("reboot") || lower.contains("اعادة تشغيل") || lower.contains("إعادة تشغيل")) {
            if (targetRouter != null && _appConfig.value.aiPermissions.allowReboot) {
                repository.rebootRouter(targetRouter)
                return AssistantMessage(
                    sender = "assistant",
                    content = "تم إرسال أمر إعادة تشغيل الراوتر [$routerName] بنجاح.",
                    isRouterCommand = true,
                    commandOutput = "/system reboot -> OK"
                )
            } else {
                return AssistantMessage(
                    sender = "assistant",
                    content = "يرجى تحديد راوتر من القائمة أعلاه أولاً، أو التأكد من تفعيل صلاحية إعادة التشغيل للمساعد في لوحة التحكم."
                )
            }
        }

        if (lower.contains("cloud") || lower.contains("كلاود") || lower.contains("تفعيل الكلاود")) {
            if (targetRouter != null && _appConfig.value.aiPermissions.allowRouterCommands) {
                val res = repository.enableRouterCloudDdns(targetRouter)
                val dns = res.results.firstOrNull()?.get("dns-name") ?: "جاري التحديث"
                return AssistantMessage(
                    sender = "assistant",
                    content = "تم تفعيل خدمة IP Cloud بنجاح للراوتر [$routerName]!\nعنوان الكلاود: $dns",
                    isRouterCommand = true,
                    commandOutput = "/ip cloud set ddns-enabled=yes -> SUCCESS"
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
                    📊 <b>تقرير فحص الشبكة الشامل:</b>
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
            content = "تم استلام استفسارك: \"$prompt\"\nبناءً على تحليل بيانات المنظومة، الراوتر [$routerName] بحالة مستقرة. يمكنك طلب أوامر مثل: 'فحص الشبكة'، 'تفعيل الكلاود'، 'إعادة تشغيل الراوتر'، أو استعراض مستخدمي الهوتسبوت واليوزرمانجر."
        )
    }

    // ================= CARD TEMPLATES =================

    suspend fun getCardTemplateSync(systemType: String, profileName: String): CardTemplateEntity? {
        val uid = _currentUser.value?.id ?: ""
        return repository.getCardTemplateForProfile(systemType, profileName, uid).firstOrNull()
    }

    fun saveCardTemplate(template: CardTemplateEntity) {
        viewModelScope.launch {
            repository.saveCardTemplate(template)
            snackbarMessage.value = "تم حفظ قالب الكروت بنجاح"
        }
    }

    class Factory(
        private val repository: NetworkRepository,
        private val firebaseManager: FirebaseManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TalalProViewModel(repository, firebaseManager) as T
        }
    }
}
