package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.*
import com.example.data.mikrotik.MikroTikApiClient
import com.example.data.mikrotik.MikroTikResponse
import com.example.data.mikrotik.PingResult
import com.example.data.mikrotik.PingUtility
import com.example.data.model.*
import com.example.data.telegram.TelegramManager
import com.example.notifications.NotificationHelper
import com.example.sound.SoundEffectManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class NetworkRepository(
    private val routerDao: RouterDao,
    private val networkDeviceDao: NetworkDeviceDao,
    private val alertDao: AlertDao,
    private val networkLogDao: NetworkLogDao,
    private val userManagerDao: UserManagerDao,
    private val hotspotDao: HotspotDao,
    private val telegramConfigDao: TelegramConfigDao,
    private val cardTemplateDao: CardTemplateDao,
    private val soundEffectManager: SoundEffectManager,
    private val appContext: Context
) {
    private val tag = "NetworkRepository"
    val telegramManager = TelegramManager()

    private val _currentUserId = MutableStateFlow("")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private val _isMonitoring = MutableStateFlow(true)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var backgroundJob: Job? = null
    private val repoScope = CoroutineScope(Dispatchers.IO)

    init {
        startBackgroundMonitoring()
    }

    fun setCurrentUserId(userId: String) {
        _currentUserId.value = userId
    }

    // Flows isolated per current user
    fun getRoutersForUser(userId: String): Flow<List<RouterEntity>> = routerDao.getRoutersForUser(userId)
    fun getDevicesForUser(userId: String): Flow<List<NetworkDeviceEntity>> = networkDeviceDao.getDevicesForUser(userId)
    fun getAlertsForUser(userId: String): Flow<List<AlertEntity>> = alertDao.getAlertsForUser(userId)
    fun getUnreadAlertsCount(userId: String): Flow<Int> = alertDao.getUnreadAlertsCount(userId)
    fun getRecentLogs(userId: String): Flow<List<NetworkLogEntity>> = networkLogDao.getRecentLogs(userId)

    fun getUserManagerUsers(routerId: Long, userId: String): Flow<List<UserManagerUserEntity>> =
        userManagerDao.getUsersForRouter(routerId, userId)

    fun getUserManagerProfiles(routerId: Long, userId: String): Flow<List<UserManagerProfileEntity>> =
        userManagerDao.getProfilesForRouter(routerId, userId)

    fun getHotspotUsers(routerId: Long, userId: String): Flow<List<HotspotUserEntity>> =
        hotspotDao.getHotspotUsersForRouter(routerId, userId)

    fun getHotspotActiveSessions(routerId: Long, userId: String): Flow<List<HotspotActiveSessionEntity>> =
        hotspotDao.getActiveSessionsForRouter(routerId, userId)

    fun getHotspotProfiles(routerId: Long, userId: String): Flow<List<HotspotProfileEntity>> =
        hotspotDao.getHotspotProfilesForRouter(routerId, userId)

    fun getTelegramConfig(userId: String): Flow<TelegramConfigEntity?> =
        telegramConfigDao.getTelegramConfigForUser(userId)

    fun getCardTemplates(systemType: String, userId: String): Flow<List<CardTemplateEntity>> =
        cardTemplateDao.getTemplatesForSystem(userId, systemType)

    fun getCardTemplateForProfile(systemType: String, profileName: String, userId: String): Flow<CardTemplateEntity?> =
        cardTemplateDao.getTemplateForProfile(userId, systemType, profileName)

    suspend fun saveCardTemplate(template: CardTemplateEntity): Long =
        cardTemplateDao.saveTemplate(template)

    suspend fun deleteCardTemplate(template: CardTemplateEntity) =
        cardTemplateDao.deleteTemplate(template)

    private val prefs = appContext.getSharedPreferences("talal_pro_prefs", Context.MODE_PRIVATE)

    fun saveUserSession(email: String, isActivated: Boolean) {
        prefs.edit()
            .putString("saved_email", email.trim().lowercase())
            .putBoolean("is_activated", isActivated)
            .putLong("last_login_time", System.currentTimeMillis())
            .apply()
    }

    fun getSavedUserEmail(): String? {
        return prefs.getString("saved_email", null)
    }

    fun isSavedUserActivated(): Boolean {
        return prefs.getBoolean("is_activated", false)
    }

    fun clearUserSession() {
        prefs.edit()
            .remove("saved_email")
            .remove("is_activated")
            .remove("last_login_time")
            .apply()
    }

    fun toggleSound(enabled: Boolean? = null) {
        val newState = enabled ?: !_soundEnabled.value
        _soundEnabled.value = newState
        if (newState) {
            soundEffectManager.playSuccessBeep()
        }
    }

    fun playSoundTest() {
        soundEffectManager.testSound()
    }

    private fun startBackgroundMonitoring() {
        backgroundJob?.cancel()
        backgroundJob = repoScope.launch {
            while (isActive) {
                if (_isMonitoring.value) {
                    checkAllRoutersAndDevices()
                }
                delay(60000) // 60s
            }
        }
    }

    suspend fun checkAllRoutersAndDevices() {
        _isRefreshing.value = true
        try {
            val uid = _currentUserId.value
            val routers = routerDao.getRoutersListForUser(uid)
            for (router in routers) {
                checkSingleRouter(router)
            }

            val devices = networkDeviceDao.getDevicesListForUser(uid)
            for (device in devices) {
                checkSingleDevice(device)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error in checkAllRoutersAndDevices", e)
        } finally {
            _isRefreshing.value = false
        }
    }

    suspend fun checkSingleRouter(router: RouterEntity): RouterEntity {
        val client = MikroTikApiClient(
            host = router.host,
            port = router.port,
            username = router.username,
            password = router.password
        )
        val info = client.getSystemInfo()

        val wasOffline = !router.isOnline
        val isNowOnline = info.isOnline

        val updated = router.copy(
            isOnline = isNowOnline,
            lastChecked = System.currentTimeMillis(),
            pingMs = info.pingMs,
            cpuLoad = info.cpuLoad,
            freeMemory = info.freeMemory,
            totalMemory = info.totalMemory,
            uptime = info.uptime,
            version = info.version,
            boardName = info.boardName,
            activeHotspotUsers = info.activeHotspotUsers,
            activePppoeUsers = info.activePppoeUsers,
            cloudDdnsName = if (info.cloudDdnsName.isNotBlank()) info.cloudDdnsName else router.cloudDdnsName,
            cloudStatus = info.cloudStatus,
            lastError = info.errorMessage
        )
        routerDao.updateRouter(updated)

        // Alerts & Sound effects
        if (wasOffline && isNowOnline) {
            if (_soundEnabled.value) soundEffectManager.playSuccessBeep()
            addAlert(
                userId = router.userId,
                title = "عودة اتصال الراوتر",
                message = "تمت استعادة الاتصال بنجاح مع الراوتر [${router.name}].",
                severity = AlertSeverity.INFO,
                routerId = router.id
            )
            dispatchTelegramAlert(router.userId, "🟢 <b>عودة اتصال راوتر:</b> ${router.name} أصبح متصلاً الآن بنجاح.")
        } else if (!wasOffline && !isNowOnline && router.lastChecked > 0) {
            if (_soundEnabled.value) soundEffectManager.playCriticalAlertBeep()
            addAlert(
                userId = router.userId,
                title = "انقطاع اتصال الراوتر ⚠️",
                message = "تعذر الاتصال بالراوتر [${router.name}]. السبب: ${info.errorMessage ?: "انقطاع الاتصال"}",
                severity = AlertSeverity.ERROR,
                routerId = router.id
            )
            dispatchTelegramAlert(router.userId, "🔴 <b>تحذير هام:</b> انقطع الاتصال بالراوتر ${router.name}!\nالسبب: ${info.errorMessage ?: "عدم استجابة"}")
        }

        return updated
    }

    suspend fun checkSingleDevice(device: NetworkDeviceEntity): NetworkDeviceEntity {
        val ping = PingUtility.pingHost(device.ip, timeoutMs = 3000)
        val newStatus = when {
            ping.isReachable -> DeviceStatus.ONLINE
            else -> DeviceStatus.OFFLINE
        }

        val wasOffline = device.status == DeviceStatus.OFFLINE
        val isNowOffline = newStatus == DeviceStatus.OFFLINE

        val updated = device.copy(
            status = newStatus,
            pingMs = ping.latencyMs,
            lastSeen = if (ping.isReachable) System.currentTimeMillis() else device.lastSeen,
            hasIssue = isNowOffline,
            issueReason = if (isNowOffline) "الجهاز لا يستجيب لطلبات ICMP Ping" else ""
        )
        networkDeviceDao.updateDevice(updated)

        if (wasOffline && !isNowOffline) {
            if (_soundEnabled.value) soundEffectManager.playBeep()
            addAlert(
                userId = device.userId,
                title = "عودة جهاز للعمل",
                message = "الجهاز/البرج [${device.name}] يعمل الآن (${device.ip})",
                severity = AlertSeverity.INFO,
                deviceId = device.id
            )
        } else if (!wasOffline && isNowOffline) {
            if (_soundEnabled.value) soundEffectManager.playCriticalAlertBeep()
            addAlert(
                userId = device.userId,
                title = "توقف جهاز أو برج ⚠️",
                message = "الجهاز [${device.name}] ذو العنوان (${device.ip}) توقف عن العمل!",
                severity = AlertSeverity.ERROR,
                deviceId = device.id
            )
        }

        return updated
    }

    // ================= SPECIAL TOOLS (ONE-CLICK IP CLOUD DDNS) =================

    suspend fun enableRouterCloudDdns(router: RouterEntity): MikroTikResponse {
        val client = MikroTikApiClient(
            host = router.host,
            port = router.port,
            username = router.username,
            password = router.password
        )
        val res = client.enableCloudDdns()
        if (res.isSuccess) {
            checkSingleRouter(router)
            addLog(
                userId = router.userId,
                action = "تفعيل IP Cloud DDNS",
                details = "تم تفعيل خدمة الكلاود بنجاح في الراوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun rebootRouter(router: RouterEntity): MikroTikResponse {
        val client = MikroTikApiClient(
            host = router.host,
            port = router.port,
            username = router.username,
            password = router.password
        )
        val res = client.rebootRouter()
        addLog(
            userId = router.userId,
            action = "إعادة تشغيل الراوتر",
            details = "تم إرسال أمر إعادة التشغيل للراوتر [${router.name}]"
        )
        return res
    }

    suspend fun backupRouter(router: RouterEntity, name: String): MikroTikResponse {
        val client = MikroTikApiClient(
            host = router.host,
            port = router.port,
            username = router.username,
            password = router.password
        )
        val res = client.createBackup(name)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "نسخ احتياطي",
                details = "تم إنشاء نسخة احتياطية بنجاح باسم [$name] في الراوتر [${router.name}]"
            )
        }
        return res
    }

    // ================= USER MANAGER SYNC & OPS =================

    suspend fun syncUserManager(router: RouterEntity): Boolean {
        return try {
            val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
            val usersRaw = client.getUserManagerUsers()
            val profilesRaw = client.getUserManagerProfiles()

            userManagerDao.clearUsersForRouter(router.id, router.userId)

            val users = usersRaw.map { map ->
                UserManagerUserEntity(
                    userId = router.userId,
                    routerId = router.id,
                    mikrotikId = map[".id"] ?: "",
                    username = map["name"] ?: map["username"] ?: "user",
                    password = map["password"] ?: "••••",
                    profile = map["actual-profile"] ?: map["group"] ?: map["profile"] ?: "default",
                    uptime = map["uptime"] ?: "0s",
                    downloadBytes = map["download-used"] ?: map["bytes-out"] ?: "0 MB",
                    uploadBytes = map["upload-used"] ?: map["bytes-in"] ?: "0 MB",
                    timeLeft = map["time-left"] ?: "",
                    comment = map["comment"] ?: "",
                    isDisabled = map["disabled"] == "true" || map["disabled"] == "yes"
                )
            }
            userManagerDao.insertUsers(users)

            val profiles = profilesRaw.map { map ->
                UserManagerProfileEntity(
                    userId = router.userId,
                    routerId = router.id,
                    name = map["name"] ?: "profile",
                    nameForUsers = map["name-for-users"] ?: map["name"] ?: "",
                    price = map["price"] ?: "0",
                    validity = map["validity"] ?: "30d",
                    rateLimitRx = map["rate-limit-rx"] ?: "2M",
                    rateLimitTx = map["rate-limit-tx"] ?: "4M",
                    sharedUsers = map["shared-users"]?.toIntOrNull() ?: 1
                )
            }
            userManagerDao.insertProfiles(profiles)
            true
        } catch (e: Exception) {
            Log.e(tag, "Failed to sync user manager", e)
            false
        }
    }

    suspend fun addUserManagerCard(
        router: RouterEntity,
        username: String,
        passwordVal: String,
        profile: String,
        comment: String
    ): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        val res = client.addUserManagerUser(username, passwordVal, profile, comment)
        if (res.isSuccess) {
            userManagerDao.insertUser(
                UserManagerUserEntity(
                    userId = router.userId,
                    routerId = router.id,
                    username = username,
                    password = passwordVal,
                    profile = profile,
                    comment = comment
                )
            )
            addLog(
                userId = router.userId,
                action = "إضافة كرت يوزرمانجر",
                details = "تمت إضافة الكرت [$username] في الراوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun deleteUserManagerCard(router: RouterEntity, userEntity: UserManagerUserEntity): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        val res = client.removeUserManagerUser(if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.username)
        userManagerDao.deleteUser(userEntity)
        return res
    }

    // ================= HOTSPOT SYNC & OPS =================

    suspend fun syncHotspot(router: RouterEntity): Boolean {
        return try {
            val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
            val usersRaw = client.getHotspotUsers()
            val activeRaw = client.getHotspotActiveSessions()
            val profilesRaw = client.getHotspotProfiles()

            hotspotDao.clearHotspotUsersForRouter(router.id, router.userId)
            hotspotDao.clearActiveSessions(router.id, router.userId)

            val activeUsersSet = activeRaw.mapNotNull { it["user"] }.toSet()

            val users = usersRaw.map { map ->
                val uName = map["name"] ?: ""
                HotspotUserEntity(
                    userId = router.userId,
                    routerId = router.id,
                    mikrotikId = map[".id"] ?: "",
                    name = uName,
                    password = map["password"] ?: "••••",
                    profile = map["profile"] ?: "default",
                    uptime = map["uptime"] ?: "0s",
                    bytesIn = map["bytes-in"] ?: "0",
                    bytesOut = map["bytes-out"] ?: "0",
                    limitUptime = map["limit-uptime"] ?: "",
                    limitBytesTotal = map["limit-bytes-total"] ?: "",
                    macAddress = map["mac-address"] ?: "",
                    comment = map["comment"] ?: "",
                    isDisabled = map["disabled"] == "true" || map["disabled"] == "yes",
                    isOnline = activeUsersSet.contains(uName)
                )
            }
            hotspotDao.insertHotspotUsers(users)

            val sessions = activeRaw.map { map ->
                HotspotActiveSessionEntity(
                    userId = router.userId,
                    routerId = router.id,
                    mikrotikId = map[".id"] ?: "",
                    username = map["user"] ?: "",
                    ipAddress = map["address"] ?: "",
                    macAddress = map["mac-address"] ?: "",
                    uptime = map["uptime"] ?: "0s",
                    bytesIn = map["bytes-in"] ?: "0",
                    bytesOut = map["bytes-out"] ?: "0",
                    loginBy = map["login-by"] ?: "http"
                )
            }
            hotspotDao.insertActiveSessions(sessions)

            val profiles = profilesRaw.map { map ->
                HotspotProfileEntity(
                    userId = router.userId,
                    routerId = router.id,
                    name = map["name"] ?: "default",
                    rateLimit = map["rate-limit"] ?: "2M/4M",
                    sharedUsers = map["shared-users"]?.toIntOrNull() ?: 1,
                    sessionTimeout = map["session-timeout"] ?: "0s",
                    keepaliveTimeout = map["keepalive-timeout"] ?: "2m",
                    statusAutorefresh = map["status-autorefresh"] ?: "1m"
                )
            }
            hotspotDao.insertHotspotProfiles(profiles)
            true
        } catch (e: Exception) {
            Log.e(tag, "Failed to sync hotspot", e)
            false
        }
    }

    suspend fun addHotspotUser(
        router: RouterEntity,
        name: String,
        passwordVal: String,
        profile: String,
        comment: String,
        limitUptime: String,
        limitBytes: String
    ): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        val res = client.addHotspotUser(name, passwordVal, profile, comment, limitUptime, limitBytes)
        if (res.isSuccess) {
            hotspotDao.insertHotspotUser(
                HotspotUserEntity(
                    userId = router.userId,
                    routerId = router.id,
                    name = name,
                    password = passwordVal,
                    profile = profile,
                    comment = comment,
                    limitUptime = limitUptime,
                    limitBytesTotal = limitBytes
                )
            )
            addLog(
                userId = router.userId,
                action = "إضافة مستخدم هوتسبوت",
                details = "تمت إضافة المستخدم [$name] للراوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun deleteHotspotUser(router: RouterEntity, userEntity: HotspotUserEntity): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        val res = client.removeHotspotUser(if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.name)
        hotspotDao.deleteHotspotUser(userEntity)
        return res
    }

    suspend fun disconnectHotspotSession(router: RouterEntity, session: HotspotActiveSessionEntity): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        val res = client.removeHotspotActiveSession(if (session.mikrotikId.isNotBlank()) session.mikrotikId else session.username)
        syncHotspot(router)
        return res
    }

    // ================= TELEGRAM DISPATCH =================

    suspend fun saveTelegramConfig(config: TelegramConfigEntity): Long {
        return telegramConfigDao.saveTelegramConfig(config)
    }

    private suspend fun dispatchTelegramAlert(userId: String, message: String) {
        val config = telegramConfigDao.getTelegramConfigSync(userId)
        if (config != null && config.isEnabled && config.botToken.isNotBlank() && config.chatId.isNotBlank()) {
            telegramManager.sendMessage(config.botToken, config.chatId, message)
        }
    }

    suspend fun installTelegramScriptToRouter(router: RouterEntity, token: String, chatId: String): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        val res = client.pushTelegramScript(token, chatId)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "تثبيت سكربت التليجرام",
                details = "تم تثبيت سكربت التنبيهات في الراوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun testRouterConnection(host: String, port: Int, username: String, pass: String): MikroTikResponse {
        val client = MikroTikApiClient(host, port, username, pass)
        return client.testConnection()
    }

    suspend fun importNeighbors(router: RouterEntity): Int {
        return try {
            val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
            val neighbors = client.getNeighbors()
            val newDevices = neighbors.mapNotNull { n ->
                val ip = n["address"] ?: n["ipv4-address"] ?: return@mapNotNull null
                val name = n["identity"] ?: n["interface"] ?: "جهاز مكتشف"
                NetworkDeviceEntity(
                    userId = router.userId,
                    routerId = router.id,
                    name = name,
                    ip = ip,
                    type = DeviceType.MODEM,
                    status = DeviceStatus.ONLINE,
                    notes = "مستورد من راوتر ${router.name}"
                )
            }
            if (newDevices.isNotEmpty()) {
                networkDeviceDao.insertDevices(newDevices)
            }
            newDevices.size
        } catch (e: Exception) {
            Log.e(tag, "Failed to import neighbors", e)
            0
        }
    }

    suspend fun syncNetwatch(router: RouterEntity): Int {
        return try {
            val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
            val netwatchList = client.getNetwatchList()
            val devices = netwatchList.mapNotNull { nw ->
                val host = nw["host"] ?: return@mapNotNull null
                val comment = nw["comment"] ?: "Netwatch Host"
                val status = if (nw["status"] == "up") DeviceStatus.ONLINE else DeviceStatus.OFFLINE
                NetworkDeviceEntity(
                    userId = router.userId,
                    routerId = router.id,
                    name = comment,
                    ip = host,
                    type = DeviceType.MAIN_TOWER,
                    status = status,
                    isNetwatchSynced = true,
                    notes = "مستورد من Netwatch"
                )
            }
            if (devices.isNotEmpty()) {
                networkDeviceDao.insertDevices(devices)
            }
            devices.size
        } catch (e: Exception) {
            Log.e(tag, "Failed to sync Netwatch", e)
            0
        }
    }

    suspend fun makeArpStatic(router: RouterEntity, device: NetworkDeviceEntity): MikroTikResponse {
        val client = MikroTikApiClient(router.host, router.port, router.username, router.password)
        return client.executeCommand(listOf("/ip/arp/add", "=address=${device.ip}", "=interface=bridge", "=comment=Static-TalalPro"))
    }

    // ================= CRUD BASIC METHODS =================

    suspend fun insertRouter(router: RouterEntity): Long = routerDao.insertRouter(router)
    suspend fun updateRouter(router: RouterEntity) = routerDao.updateRouter(router)
    suspend fun deleteRouter(router: RouterEntity) = routerDao.deleteRouter(router)

    suspend fun insertDevice(device: NetworkDeviceEntity): Long = networkDeviceDao.insertDevice(device)
    suspend fun insertDevices(devices: List<NetworkDeviceEntity>) = networkDeviceDao.insertDevices(devices)
    suspend fun updateDevice(device: NetworkDeviceEntity) = networkDeviceDao.updateDevice(device)
    suspend fun deleteDevice(device: NetworkDeviceEntity) = networkDeviceDao.deleteDevice(device)

    suspend fun addAlert(
        userId: String,
        title: String,
        message: String,
        severity: AlertSeverity = AlertSeverity.INFO,
        routerId: Long? = null,
        deviceId: Long? = null
    ): Long {
        return alertDao.insertAlert(
            AlertEntity(
                userId = userId,
                title = title,
                message = message,
                severity = severity,
                routerId = routerId,
                deviceId = deviceId
            )
        )
    }

    suspend fun markAllAlertsRead(userId: String) = alertDao.markAllAsRead(userId)
    suspend fun clearAllAlerts(userId: String) = alertDao.clearAllAlerts(userId)

    suspend fun addLog(userId: String, action: String, details: String, isSuccess: Boolean = true): Long {
        return networkLogDao.insertLog(
            NetworkLogEntity(
                userId = userId,
                action = action,
                details = details,
                isSuccess = isSuccess
            )
        )
    }

    suspend fun clearLogs(userId: String) = networkLogDao.clearLogs(userId)
}
