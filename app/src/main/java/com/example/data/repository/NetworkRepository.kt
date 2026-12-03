package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.*
import com.example.data.mikrotik.*
import com.example.data.model.*
import com.example.data.security.CryptoManager
import com.example.data.telegram.AdvancedTelegramManager
import com.example.data.telegram.TelegramManager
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class NetworkRepository(
    private val routerDao: RouterDao,
    private val networkDeviceDao: NetworkDeviceDao,
    private val alertDao: AlertDao,
    private val networkLogDao: NetworkLogDao,
    private val userManagerDao: UserManagerDao,
    private val hotspotDao: HotspotDao,
    private val telegramConfigDao: TelegramConfigDao,
    private val cardTemplateDao: CardTemplateDao,
    private val advancedTelegramBotDao: AdvancedTelegramBotDao,
    val customTelegramButtonDao: CustomTelegramButtonDao,
    private val cardBatchDao: CardBatchDao,
    private val financialDao: FinancialDao,
    private val soundEffectManager: SoundEffectManager,
    private val appContext: Context
) {
    companion object {
        const val LOCAL_USER_ID = "local_user"
        private const val BACKUP_PREFIX = "ABOTALAL_ENC_V1:"
    }

    private val tag = "NetworkRepository"
    val telegramManager = TelegramManager()
    val advancedTelegramManager = AdvancedTelegramManager()

    private val _currentUserId = MutableStateFlow(LOCAL_USER_ID)
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private val _isMonitoring = MutableStateFlow(true)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val lastUmSyncError = MutableStateFlow<String?>(null)

    // Session password cache for routers logged into without "remember password"
    private val sessionPasswords = ConcurrentHashMap<Long, String>()

    private var backgroundJob: Job? = null
    private val repoScope = CoroutineScope(Dispatchers.IO)

    init {
        startBackgroundMonitoring()
    }

    fun setCurrentUserId(userId: String) {
        _currentUserId.value = userId.ifBlank { LOCAL_USER_ID }
    }

    fun getEffectivePassword(router: RouterEntity): String {
        val inMemory = sessionPasswords[router.id]
        if (!inMemory.isNullOrEmpty()) return inMemory
        return if (router.password.isNotBlank()) CryptoManager.decrypt(router.password) else ""
    }

    fun decryptSecret(value: String): String {
        return if (value.isNotBlank()) CryptoManager.decrypt(value) else ""
    }

    private fun encryptIfPlaintext(value: String): String {
        if (value.isBlank()) return ""
        val maybeDecrypted = CryptoManager.decrypt(value)
        return if (maybeDecrypted != value) value else CryptoManager.encrypt(value)
    }

    fun cacheSessionPassword(routerId: Long, plaintextPassword: String) {
        if (routerId > 0 && plaintextPassword.isNotEmpty()) {
            sessionPasswords[routerId] = plaintextPassword
        }
    }

    private fun clientFor(router: RouterEntity): MikroTikApiClient =
        MikroTikApiClient(router.host, router.port, router.username, getEffectivePassword(router))

    // Flows isolated per local workspace
    fun getRoutersForUser(userId: String = _currentUserId.value): Flow<List<RouterEntity>> = routerDao.getRoutersForUser(userId)
    fun getDevicesForUser(userId: String = _currentUserId.value): Flow<List<NetworkDeviceEntity>> = networkDeviceDao.getDevicesForUser(userId)
    fun getAlertsForUser(userId: String = _currentUserId.value): Flow<List<AlertEntity>> = alertDao.getAlertsForUser(userId)
    fun getUnreadAlertsCount(userId: String = _currentUserId.value): Flow<Int> = alertDao.getUnreadAlertsCount(userId)
    fun getRecentLogs(userId: String = _currentUserId.value): Flow<List<NetworkLogEntity>> = networkLogDao.getRecentLogs(userId)

    fun getUserManagerUsers(routerId: Long, userId: String = _currentUserId.value): Flow<List<UserManagerUserEntity>> =
        userManagerDao.getUsersForRouter(routerId, userId)

    fun getUserManagerProfiles(routerId: Long, userId: String = _currentUserId.value): Flow<List<UserManagerProfileEntity>> =
        userManagerDao.getProfilesForRouter(routerId, userId)

    fun getHotspotUsers(routerId: Long, userId: String = _currentUserId.value): Flow<List<HotspotUserEntity>> =
        hotspotDao.getHotspotUsersForRouter(routerId, userId)

    fun getHotspotActiveSessions(routerId: Long, userId: String = _currentUserId.value): Flow<List<HotspotActiveSessionEntity>> =
        hotspotDao.getActiveSessionsForRouter(routerId, userId)

    fun getHotspotProfiles(routerId: Long, userId: String = _currentUserId.value): Flow<List<HotspotProfileEntity>> =
        hotspotDao.getHotspotProfilesForRouter(routerId, userId)

    fun getTelegramConfig(userId: String = _currentUserId.value): Flow<TelegramConfigEntity?> =
        telegramConfigDao.getTelegramConfigForUser(userId)

    fun getAllCardTemplates(userId: String = _currentUserId.value): Flow<List<CardTemplateEntity>> =
        cardTemplateDao.getAllTemplates(userId)

    fun getCardTemplates(systemType: String, userId: String = _currentUserId.value): Flow<List<CardTemplateEntity>> =
        cardTemplateDao.getTemplatesForSystem(userId, systemType)

    fun getCardTemplateForProfile(systemType: String, profileName: String, userId: String = _currentUserId.value): Flow<CardTemplateEntity?> =
        cardTemplateDao.getTemplateForProfile(userId, systemType, profileName)

    suspend fun saveCardTemplate(template: CardTemplateEntity): Long =
        cardTemplateDao.saveTemplate(template.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteCardTemplate(template: CardTemplateEntity) =
        cardTemplateDao.deleteTemplate(template)

    suspend fun deleteCardTemplateById(templateId: Long) =
        cardTemplateDao.deleteTemplateById(templateId)

    fun getFinancialRecords(userId: String = _currentUserId.value): Flow<List<FinancialRecordEntity>> =
        financialDao.getRecordsForUser(userId)

    suspend fun insertFinancialRecord(record: FinancialRecordEntity): Long =
        financialDao.insertRecord(record)

    suspend fun deleteFinancialRecord(record: FinancialRecordEntity) =
        financialDao.deleteRecord(record)

    private val prefs = appContext.getSharedPreferences("abotalal_cards_prefs", Context.MODE_PRIVATE)

    fun getDarkTheme(): Boolean = prefs.getBoolean("dark_theme", false)

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean("dark_theme", enabled).apply()
    }

    fun getLastRouterId(): Long = prefs.getLong("last_router_id", -1L)

    fun setLastRouterId(routerId: Long) {
        prefs.edit().putLong("last_router_id", routerId).apply()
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
                delay(60000)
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

    suspend fun authenticateAndFetchRouterInfo(
        host: String,
        port: Int,
        username: String,
        password: String
    ): RouterSystemInfo {
        val client = MikroTikApiClient(
            host = host,
            port = port,
            username = username,
            password = password
        )
        return client.getSystemInfo()
    }

    suspend fun upsertRouterFromLogin(
        editingId: Long?,
        name: String,
        host: String,
        port: Int,
        username: String,
        rawPassword: String,
        connectionType: ConnectionType,
        rememberPassword: Boolean,
        systemInfo: RouterSystemInfo?
    ): RouterEntity {
        val uid = _currentUserId.value
        val existingList = routerDao.getRoutersListForUser(uid)
        val existing = (if (editingId != null) existingList.find { it.id == editingId } else null)
            ?: existingList.find { it.host.equals(host, ignoreCase = true) && it.port == port }

        val effectiveName = name.ifBlank {
            existing?.name?.takeIf { it.isNotBlank() } ?: host
        }
        val storedPassword = if (rememberPassword && rawPassword.isNotEmpty()) {
            CryptoManager.encrypt(rawPassword)
        } else {
            ""
        }

        val entity = if (existing != null) {
            existing.copy(
                userId = uid,
                name = effectiveName,
                host = host,
                port = port,
                username = username,
                password = storedPassword,
                connectionType = connectionType,
                isOnline = systemInfo?.isOnline ?: existing.isOnline,
                lastChecked = System.currentTimeMillis(),
                pingMs = systemInfo?.pingMs ?: existing.pingMs,
                cpuLoad = systemInfo?.cpuLoad ?: existing.cpuLoad,
                freeMemory = systemInfo?.freeMemory ?: existing.freeMemory,
                totalMemory = systemInfo?.totalMemory ?: existing.totalMemory,
                uptime = systemInfo?.uptime ?: existing.uptime,
                version = systemInfo?.version ?: existing.version,
                boardName = systemInfo?.boardName ?: existing.boardName,
                activeHotspotUsers = systemInfo?.activeHotspotUsers ?: existing.activeHotspotUsers,
                activePppoeUsers = systemInfo?.activePppoeUsers ?: existing.activePppoeUsers,
                cloudDdnsName = systemInfo?.cloudDdnsName?.takeIf { it.isNotBlank() } ?: existing.cloudDdnsName,
                cloudStatus = systemInfo?.cloudStatus ?: existing.cloudStatus,
                temperature = systemInfo?.temperature?.takeIf { it != "-" } ?: existing.temperature,
                lastError = systemInfo?.errorMessage
            )
        } else {
            RouterEntity(
                userId = uid,
                name = effectiveName,
                connectionType = connectionType,
                host = host,
                port = port,
                username = username,
                password = storedPassword,
                isOnline = systemInfo?.isOnline ?: false,
                lastChecked = System.currentTimeMillis(),
                pingMs = systemInfo?.pingMs ?: 0L,
                cpuLoad = systemInfo?.cpuLoad ?: 0,
                freeMemory = systemInfo?.freeMemory ?: "0 MB",
                totalMemory = systemInfo?.totalMemory ?: "0 MB",
                uptime = systemInfo?.uptime ?: "0s",
                version = systemInfo?.version ?: "RouterOS",
                boardName = systemInfo?.boardName ?: "MikroTik",
                activeHotspotUsers = systemInfo?.activeHotspotUsers ?: 0,
                activePppoeUsers = systemInfo?.activePppoeUsers ?: 0,
                cloudDdnsName = systemInfo?.cloudDdnsName ?: "",
                cloudStatus = systemInfo?.cloudStatus ?: "UNKNOWN",
                temperature = systemInfo?.temperature ?: "-",
                lastError = systemInfo?.errorMessage
            )
        }

        val savedId = if (existing != null) {
            routerDao.updateRouter(entity)
            existing.id
        } else {
            routerDao.insertRouter(entity)
        }

        val saved = entity.copy(id = savedId)
        cacheSessionPassword(savedId, rawPassword)
        setLastRouterId(savedId)
        addLog(uid, "اتصال بالراوتر", "تم تسجيل الدخول وحفظ الراوتر [${saved.name}] ($host:$port)")
        return saved
    }

    suspend fun checkSingleRouter(router: RouterEntity): RouterEntity {
        val info = clientFor(router).getSystemInfo()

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
            temperature = if (info.temperature != "-") info.temperature else router.temperature,
            lastError = info.errorMessage
        )
        routerDao.updateRouter(updated)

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
        val newStatus = if (ping.isReachable) DeviceStatus.ONLINE else DeviceStatus.OFFLINE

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

    // ================= ENCRYPTED BACKUP EXPORT & IMPORT =================

    suspend fun exportEncryptedRoutersBackup(): String {
        val uid = _currentUserId.value
        val routers = routerDao.getRoutersListForUser(uid)
        val arr = JSONArray()
        routers.forEach { r ->
            val obj = JSONObject().apply {
                put("name", r.name)
                put("host", r.host)
                put("port", r.port)
                put("username", r.username)
                put("password", getEffectivePassword(r))
                put("connectionType", r.connectionType.name)
                put("location", r.location)
                put("localIpFallback", r.localIpFallback)
                put("localPort", r.localPort)
            }
            arr.put(obj)
        }
        val root = JSONObject().apply {
            put("app", "ABOTALAL CARDS")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("routers", arr)
        }
        return BACKUP_PREFIX + CryptoManager.encrypt(root.toString())
    }

    suspend fun importEncryptedRoutersBackup(rawContent: String): Pair<Int, String?> {
        return try {
            val trimmed = rawContent.trim()
            if (trimmed.isBlank()) {
                return Pair(0, "الملف فارغ ولا يحتوي على بيانات راوترات")
            }

            val decryptedPayload = when {
                trimmed.startsWith(BACKUP_PREFIX) -> {
                    CryptoManager.decrypt(trimmed.removePrefix(BACKUP_PREFIX).trim())
                }
                trimmed.startsWith("{") || trimmed.startsWith("[") -> trimmed
                else -> CryptoManager.decrypt(trimmed)
            }

            val routersArray = when {
                decryptedPayload.trim().startsWith("[") -> JSONArray(decryptedPayload.trim())
                decryptedPayload.trim().startsWith("{") -> {
                    val obj = JSONObject(decryptedPayload.trim())
                    when {
                        obj.has("routers") -> obj.getJSONArray("routers")
                        obj.has("host") -> JSONArray().apply { put(obj) }
                        else -> return Pair(0, "صيغة النسخة المشفرة غير صالحة")
                    }
                }
                else -> return Pair(0, "تعذر فك تشفير النسخة الاحتياطية")
            }

            val uid = _currentUserId.value
            val existingRouters = routerDao.getRoutersListForUser(uid)
            var imported = 0

            for (i in 0 until routersArray.length()) {
                val item = routersArray.optJSONObject(i) ?: continue
                val host = item.optString("host", "").trim()
                if (host.isBlank()) continue
                val port = item.optInt("port", 8728).let { if (it in 1..65535) it else 8728 }
                val username = item.optString("username", "admin").ifBlank { "admin" }
                val rawPass = item.optString("password", "")
                val name = item.optString("name", host).ifBlank { host }
                val typeName = item.optString("connectionType", ConnectionType.PUBLIC_IP.name)
                val connType = ConnectionType.entries.find { it.name == typeName } ?: ConnectionType.PUBLIC_IP

                val match = existingRouters.find { it.host.equals(host, ignoreCase = true) && it.port == port }
                val encryptedPass = if (rawPass.isNotEmpty()) CryptoManager.encrypt(rawPass) else ""

                if (match != null) {
                    val updated = match.copy(
                        name = name,
                        username = username,
                        password = encryptedPass.ifBlank { match.password },
                        connectionType = connType
                    )
                    routerDao.updateRouter(updated)
                    if (rawPass.isNotEmpty()) cacheSessionPassword(match.id, rawPass)
                } else {
                    val insertedId = routerDao.insertRouter(
                        RouterEntity(
                            userId = uid,
                            name = name,
                            connectionType = connType,
                            host = host,
                            port = port,
                            username = username,
                            password = encryptedPass,
                            location = item.optString("location", "15.369,44.191"),
                            localIpFallback = item.optString("localIpFallback", "10.0.0.1"),
                            localPort = item.optInt("localPort", 8728)
                        )
                    )
                    if (rawPass.isNotEmpty()) cacheSessionPassword(insertedId, rawPass)
                }
                imported++
            }

            if (imported > 0) {
                addLog(uid, "استيراد نسخة مشفرة", "تم استيراد $imported راوتر من النسخة المشفرة بنجاح")
                Pair(imported, null)
            } else {
                Pair(0, "لم يتم العثور على راوترات صالحة داخل النسخة")
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to import encrypted backup: ${e.javaClass.simpleName}")
            Pair(0, "فشل استيراد النسخة المشفرة: تأكد من صحة الملف")
        }
    }

    // ================= SPECIAL TOOLS (ONE-CLICK IP CLOUD DDNS) =================

    suspend fun enableRouterCloudDdns(router: RouterEntity): MikroTikResponse {
        val res = clientFor(router).enableCloudDdns()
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
        val res = clientFor(router).rebootRouter()
        addLog(
            userId = router.userId,
            action = "إعادة تشغيل الراوتر",
            details = "تم إرسال أمر إعادة التشغيل للراوتر [${router.name}]"
        )
        return res
    }

    suspend fun backupRouter(router: RouterEntity, name: String): MikroTikResponse {
        val res = clientFor(router).createBackup(name)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "نسخ احتياطي",
                details = "تم إنشاء نسخة احتياطية بنجاح باسم [$name] في الراوتر [${router.name}]"
            )
        }
        return res
    }

    // ================= VLAN & ROUTER LOGS MANAGEMENT =================

    suspend fun getRouterVlans(router: RouterEntity): List<MikrotikVlan> =
        clientFor(router).getVlans()

    suspend fun getRouterLogs(router: RouterEntity, limit: Int = 250): Pair<List<MikrotikLogEntry>, String?> =
        clientFor(router).getRouterLogs(limit)

    suspend fun getRouterInterfacesList(router: RouterEntity): List<String> =
        clientFor(router).getInterfacesList()

    suspend fun addRouterVlan(
        router: RouterEntity,
        name: String,
        vlanId: Int,
        interfaceName: String,
        mtu: Int = 1500,
        arp: String = "enabled",
        comment: String = ""
    ): MikroTikResponse {
        val res = clientFor(router).addVlan(name, vlanId, interfaceName, mtu, arp, comment)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "إضافة فيلان (VLAN)",
                details = "تم إنشاء VLAN [$name] معرف ($vlanId) على المنفذ [$interfaceName] في [${router.name}]"
            )
        }
        return res
    }

    suspend fun updateRouterVlan(
        router: RouterEntity,
        idOrName: String,
        name: String,
        vlanId: Int,
        interfaceName: String,
        mtu: Int = 1500,
        arp: String = "enabled",
        comment: String = ""
    ): MikroTikResponse {
        val res = clientFor(router).updateVlan(idOrName, name, vlanId, interfaceName, mtu, arp, comment)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "تعديل فيلان (VLAN)",
                details = "تم تعديل VLAN [$name] معرف ($vlanId) في راوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun toggleRouterVlan(router: RouterEntity, idOrName: String, enable: Boolean): MikroTikResponse {
        val res = clientFor(router).toggleVlan(idOrName, enable)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = if (enable) "تفعيل فيلان" else "إيقاف فيلان",
                details = "تم ${if (enable) "تفعيل" else "تعطيل"} الفيلان [$idOrName] في راوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun removeRouterVlan(router: RouterEntity, idOrName: String): MikroTikResponse {
        val res = clientFor(router).removeVlan(idOrName)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "حذف فيلان (VLAN)",
                details = "تم حذف الفيلان [$idOrName] من راوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun assignIpToRouterVlan(router: RouterEntity, vlanName: String, ipWithCidr: String): MikroTikResponse {
        val res = clientFor(router).assignIpToVlan(vlanName, ipWithCidr)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "تعيين IP لفيلان",
                details = "تم تعيين العنوان [$ipWithCidr] للفيلان [$vlanName] في راوتر [${router.name}]"
            )
        }
        return res
    }

    // ================= USER MANAGER SYNC & OPS =================

    suspend fun syncUserManager(router: RouterEntity): Boolean {
        return try {
            lastUmSyncError.value = null
            val bundle = clientFor(router).fetchUserManagerSyncBundle()
            if (!bundle.isSuccess) {
                lastUmSyncError.value = bundle.errorMessage
                return false
            }

            userManagerDao.clearUsersForRouter(router.id, router.userId)
            userManagerDao.clearProfilesForRouter(router.id, router.userId)

            val users = bundle.users.mapNotNull { map ->
                val uName = (map["username"] ?: map["name"] ?: "").trim()
                if (uName.isBlank()) return@mapNotNull null
                UserManagerUserEntity(
                    userId = router.userId,
                    routerId = router.id,
                    mikrotikId = map[".id"] ?: "",
                    username = uName,
                    password = map["password"] ?: "••••",
                    profile = (map["actual-profile"]?.takeIf { it.isNotBlank() }
                        ?: map["group"]?.takeIf { it.isNotBlank() }
                        ?: map["profile"]?.takeIf { it.isNotBlank() }
                        ?: "default").trim(),
                    uptime = map["uptime-used"]?.takeIf { it.isNotBlank() } ?: map["uptime"] ?: "0s",
                    downloadBytes = map["download-used"] ?: map["bytes-out"] ?: "0 MB",
                    uploadBytes = map["upload-used"] ?: map["bytes-in"] ?: "0 MB",
                    timeLeft = map["time-left"] ?: "",
                    comment = map["comment"] ?: "",
                    isDisabled = map["disabled"] == "true" || map["disabled"] == "yes"
                )
            }
            userManagerDao.insertUsers(users)

            val profiles = bundle.profiles.mapNotNull { map ->
                val pName = map["name"]?.trim() ?: ""
                if (pName.isBlank()) null else UserManagerProfileEntity(
                    userId = router.userId,
                    routerId = router.id,
                    mikrotikId = map[".id"] ?: "",
                    name = pName,
                    nameForUsers = map["name-for-users"]?.takeIf { it.isNotBlank() } ?: pName,
                    price = map["price"]?.takeIf { it.isNotBlank() } ?: "0",
                    validity = map["validity"]?.takeIf { it.isNotBlank() } ?: "unlimited",
                    startsWhen = map["starts-when"]?.takeIf { it.isNotBlank() } ?: "first-auth",
                    rateLimitRx = map["rate-limit-rx"] ?: "",
                    rateLimitTx = map["rate-limit-tx"] ?: "",
                    rateLimitMinRx = map["rate-limit-min-rx"] ?: "",
                    rateLimitMinTx = map["rate-limit-min-tx"] ?: "",
                    rateLimitBurstRx = map["rate-limit-burst-rx"] ?: "",
                    rateLimitBurstTx = map["rate-limit-burst-tx"] ?: "",
                    rateLimitPriority = map["rate-limit-priority"] ?: "",
                    downloadLimit = map["download-limit"] ?: "",
                    uploadLimit = map["upload-limit"] ?: "",
                    transferLimit = map["transfer-limit"] ?: "",
                    uptimeLimit = map["uptime-limit"] ?: "",
                    limitationName = map["limitation-name"] ?: "",
                    customer = map["customer"] ?: "",
                    sharedUsers = map["shared-users"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                )
            }
            userManagerDao.insertProfiles(profiles)
            true
        } catch (e: Exception) {
            Log.e(tag, "Failed to sync user manager: ${e.javaClass.simpleName}", e)
            lastUmSyncError.value = e.localizedMessage ?: "تعذر سحب بيانات اليوزرمانجر"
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
        val res = clientFor(router).addUserManagerUser(username, passwordVal, profile, comment)
        if (res.isSuccess) {
            userManagerDao.insertUser(
                UserManagerUserEntity(
                    userId = router.userId,
                    routerId = router.id,
                    mikrotikId = res.returnedId ?: "",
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
        val res = clientFor(router).removeUserManagerUser(
            identifier = userEntity.mikrotikId.ifBlank { userEntity.username },
            usernameHint = userEntity.username
        )
        if (res.isSuccess) {
            userManagerDao.deleteUser(userEntity)
            userManagerDao.deleteUserByRouterAndKey(router.id, userEntity.mikrotikId, userEntity.username)
            addLog(
                userId = router.userId,
                action = "حذف كرت يوزرمانجر",
                details = "تم حذف الكرت [${userEntity.username}] من راوتر [${router.name}]"
            )
        } else {
            addLog(
                userId = router.userId,
                action = "حذف كرت يوزرمانجر",
                details = "تعذر حذف الكرت [${userEntity.username}] من [${router.name}]: ${res.errorMessage ?: "خطأ"}",
                isSuccess = false
            )
        }
        return res
    }

    suspend fun editUserManagerCard(
        router: RouterEntity,
        userEntity: UserManagerUserEntity,
        newUsername: String,
        newPassword: String,
        newProfile: String,
        comment: String
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.username
        val res = clientFor(router).editUserManagerUser(targetId, newUsername, newPassword, newProfile, comment)
        if (res.isSuccess) {
            val updated = userEntity.copy(
                username = newUsername,
                password = newPassword,
                profile = newProfile,
                comment = comment
            )
            userManagerDao.updateUser(updated)
            addLog(router.userId, "تعديل كرت يوزرمانجر", "تم تعديل الكرت [$newUsername] في راوتر [${router.name}]")
        }
        return res
    }

    suspend fun toggleUserManagerCard(
        router: RouterEntity,
        userEntity: UserManagerUserEntity,
        enable: Boolean
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.username
        val res = clientFor(router).toggleUserManagerUser(targetId, enable, userEntity.username)
        if (res.isSuccess) {
            val updated = userEntity.copy(isDisabled = !enable)
            userManagerDao.updateUser(updated)
            addLog(router.userId, if (enable) "تفعيل كرت" else "تعطيل كرت", "تم ${if (enable) "تفعيل" else "تعطيل"} كرت اليوزرمانجر [${userEntity.username}]")
        }
        return res
    }

    suspend fun changeUserManagerProfile(
        router: RouterEntity,
        userEntity: UserManagerUserEntity,
        newProfile: String
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.username
        val res = clientFor(router).changeUserManagerProfile(targetId, newProfile, userEntity.username)
        if (res.isSuccess) {
            val updated = userEntity.copy(profile = newProfile)
            userManagerDao.updateUser(updated)
            addLog(router.userId, "تغيير فئة الكرت", "تم تغيير باقة الكرت [${userEntity.username}] إلى [$newProfile]")
        }
        return res
    }

    suspend fun renewUserManagerCard(
        router: RouterEntity,
        userEntity: UserManagerUserEntity,
        newProfile: String
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.username
        val res = clientFor(router).renewUserManagerUser(targetId, userEntity.username, newProfile)
        if (res.isSuccess) {
            val updated = userEntity.copy(
                profile = newProfile,
                isDisabled = false,
                downloadBytes = "0 MB",
                uploadBytes = "0 MB",
                uptime = "0s"
            )
            userManagerDao.updateUser(updated)
            addLog(router.userId, "تجديد كرت يوزرمانجر", "تم تجديد الكرت [${userEntity.username}] بنجاح بباقة [$newProfile]")
        }
        return res
    }

    suspend fun deleteExpiredUserManagerCards(router: RouterEntity): Pair<Int, MikroTikResponse> {
        val (count, res) = clientFor(router).removeExpiredUserManagerUsers()
        if (res.isSuccess) {
            if (count > 0) {
                addLog(
                    userId = router.userId,
                    action = "تنظيف الكروت المنتهية",
                    details = "تم حذف $count كرت منتهي الصلاحية من اليوزرمانجر في [${router.name}]"
                )
            }
            syncUserManager(router)
        }
        return count to res
    }

    suspend fun batchDeleteUserManagerCards(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>
    ): Pair<Int, MikroTikResponse> {
        val targets = cards.map { it.mikrotikId to it.username }
        val (count, res) = clientFor(router).batchRemoveUserManagerUsersWithUsernames(targets)
        if (count > 0 || res.isSuccess) {
            cards.forEach { card ->
                userManagerDao.deleteUser(card)
                userManagerDao.deleteUserByRouterAndKey(router.id, card.mikrotikId, card.username)
            }
            addLog(router.userId, "حذف جماعي للكروت", "تم حذف $count كرت يوزرمانجر من [${router.name}]")
            syncUserManager(router)
        }
        return count to res
    }

    suspend fun batchChangeUserManagerProfile(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        newProfile: String,
        assignAndActivate: Boolean
    ): Pair<Int, MikroTikResponse> {
        val items = cards.map { (it.mikrotikId.ifBlank { it.username }) to it.username }
        val (count, res) = clientFor(router).batchSetUserManagerProfile(items, newProfile, assignAndActivate)
        if (count > 0) {
            cards.forEach { userManagerDao.updateUser(it.copy(profile = newProfile)) }
            val actionTitle = if (assignAndActivate) "إضافة بروفايل للكروت" else "تعديل صنف الكروت"
            addLog(router.userId, actionTitle, "تم تطبيق باقة [$newProfile] على $count كرت في [${router.name}]")
            syncUserManager(router)
        }
        return count to res
    }

    suspend fun batchToggleUserManagerCards(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        enable: Boolean
    ): Pair<Int, MikroTikResponse> {
        val ids = cards.map { it.mikrotikId.ifBlank { it.username } }
        val (count, res) = clientFor(router).batchToggleUserManagerUsers(ids, enable)
        if (count > 0) {
            cards.forEach { userManagerDao.updateUser(it.copy(isDisabled = !enable)) }
            addLog(router.userId, if (enable) "تفعيل كروت" else "تعطيل كروت", "تم ${if (enable) "تفعيل" else "تعطيل"} $count كرت في [${router.name}]")
            syncUserManager(router)
        }
        return count to res
    }

    suspend fun batchRenewUserManagerCards(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        newProfile: String
    ): Pair<Int, MikroTikResponse> {
        val items = cards.map { (it.mikrotikId.ifBlank { it.username }) to it.username }
        val (count, res) = clientFor(router).batchRenewUserManagerUsers(items, newProfile)
        if (count > 0) {
            addLog(router.userId, "تجديد جماعي للكروت", "تم تجديد $count كرت بباقة [$newProfile] في [${router.name}]")
            syncUserManager(router)
        }
        return count to res
    }

    suspend fun batchUpdateCardAffixes(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        stripPrefix: String,
        addPrefix: String,
        stripSuffix: String,
        addSuffix: String,
        updatePasswordToo: Boolean
    ): Pair<Int, MikroTikResponse> {
        val payload = cards.map { c ->
            var base = c.username
            if (stripPrefix.isNotEmpty() && base.startsWith(stripPrefix)) {
                base = base.removePrefix(stripPrefix)
            }
            if (stripSuffix.isNotEmpty() && base.endsWith(stripSuffix)) {
                base = base.removeSuffix(stripSuffix)
            }
            val updatedName = "$addPrefix$base$addSuffix"
            val updatedPass = if (updatePasswordToo) updatedName else c.password
            Triple(c.mikrotikId.ifBlank { c.username }, updatedName, updatedPass)
        }
        val (count, res) = clientFor(router).batchRenameUserManagerAffixes(payload, updatePasswordToo)
        if (count > 0) {
            addLog(router.userId, "تعديل بداية ونهاية الكروت", "تم تحديث اسم/صيغة $count كرت في [${router.name}]")
            syncUserManager(router)
        }
        return count to res
    }

    suspend fun batchUpdateCardValidityNote(
        router: RouterEntity,
        cards: List<UserManagerUserEntity>,
        startDate: String,
        endDate: String,
        resetCounters: Boolean,
        activateProfile: String?
    ): Pair<Int, MikroTikResponse> {
        val ids = cards.map { it.mikrotikId.ifBlank { it.username } }
        val noteParts = mutableListOf<String>()
        if (startDate.isNotBlank()) noteParts.add("من:$startDate")
        if (endDate.isNotBlank()) noteParts.add("إلى:$endDate")
        val note = noteParts.joinToString(" | ")
        val (count, res) = clientFor(router).batchUpdateUserManagerValidityNote(ids, note, resetCounters, activateProfile)
        if (count > 0) {
            addLog(router.userId, "تغيير صلاحية الكروت", "تم تحديث البداية والنهاية لعدد $count كرت في [${router.name}]")
            syncUserManager(router)
        }
        return count to res
    }

    // ================= HOTSPOT SYNC & OPS =================

    suspend fun syncHotspot(router: RouterEntity): Boolean {
        return try {
            val client = clientFor(router)
            val connCheck = client.testConnection()
            if (!connCheck.isSuccess) return false

            val usersRaw = client.getHotspotUsers()
            val activeRaw = client.getHotspotActiveSessions()
            val profilesRaw = client.getHotspotProfiles()

            hotspotDao.clearHotspotUsersForRouter(router.id, router.userId)
            hotspotDao.clearActiveSessions(router.id, router.userId)
            hotspotDao.clearProfilesForRouter(router.id, router.userId)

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

            val profiles = profilesRaw.mapNotNull { map ->
                val pName = map["name"]?.trim() ?: ""
                if (pName.isBlank()) null else HotspotProfileEntity(
                    userId = router.userId,
                    routerId = router.id,
                    name = pName,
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
            Log.e(tag, "Failed to sync hotspot: ${e.javaClass.simpleName}")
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
        val res = clientFor(router).addHotspotUser(name, passwordVal, profile, comment, limitUptime, limitBytes)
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
        val res = clientFor(router).removeHotspotUser(if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.name)
        hotspotDao.deleteHotspotUser(userEntity)
        return res
    }

    suspend fun disconnectHotspotSession(router: RouterEntity, session: HotspotActiveSessionEntity): MikroTikResponse {
        val res = clientFor(router).removeHotspotActiveSession(if (session.mikrotikId.isNotBlank()) session.mikrotikId else session.username)
        syncHotspot(router)
        return res
    }

    suspend fun editHotspotUser(
        router: RouterEntity,
        userEntity: HotspotUserEntity,
        newName: String,
        newPassword: String,
        newProfile: String,
        comment: String,
        limitUptime: String,
        limitBytes: String
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.name
        val res = clientFor(router).editHotspotUser(targetId, newName, newPassword, newProfile, comment, limitUptime, limitBytes)
        if (res.isSuccess) {
            val updated = userEntity.copy(
                name = newName,
                password = newPassword,
                profile = newProfile,
                comment = comment,
                limitUptime = limitUptime,
                limitBytesTotal = limitBytes
            )
            hotspotDao.updateHotspotUser(updated)
            addLog(router.userId, "تعديل مستخدم هوتسبوت", "تم تعديل المستخدم [$newName] في راوتر [${router.name}]")
        }
        return res
    }

    suspend fun toggleHotspotUser(
        router: RouterEntity,
        userEntity: HotspotUserEntity,
        enable: Boolean
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.name
        val res = clientFor(router).toggleHotspotUser(targetId, enable)
        if (res.isSuccess) {
            val updated = userEntity.copy(isDisabled = !enable)
            hotspotDao.updateHotspotUser(updated)
            addLog(router.userId, if (enable) "تفعيل مستخدم" else "تعطيل مستخدم", "تم ${if (enable) "تفعيل" else "تعطيل"} مستخدم الهوتسبوت [${userEntity.name}]")
        }
        return res
    }

    suspend fun changeHotspotProfile(
        router: RouterEntity,
        userEntity: HotspotUserEntity,
        newProfile: String
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.name
        val res = clientFor(router).changeHotspotProfile(targetId, newProfile)
        if (res.isSuccess) {
            val updated = userEntity.copy(profile = newProfile)
            hotspotDao.updateHotspotUser(updated)
            addLog(router.userId, "تغيير فئة الهوتسبوت", "تم تغيير باقة المستخدم [${userEntity.name}] إلى [$newProfile]")
        }
        return res
    }

    suspend fun renewHotspotUser(
        router: RouterEntity,
        userEntity: HotspotUserEntity,
        newProfile: String,
        limitUptime: String = "",
        limitBytes: String = ""
    ): MikroTikResponse {
        val targetId = if (userEntity.mikrotikId.isNotBlank()) userEntity.mikrotikId else userEntity.name
        val res = clientFor(router).renewHotspotUser(targetId, newProfile, limitUptime, limitBytes)
        if (res.isSuccess) {
            val updated = userEntity.copy(
                profile = newProfile,
                isDisabled = false,
                bytesIn = "0",
                bytesOut = "0",
                uptime = "0s",
                limitUptime = limitUptime,
                limitBytesTotal = limitBytes
            )
            hotspotDao.updateHotspotUser(updated)
            addLog(router.userId, "تجديد كرت هوتسبوت", "تم تجديد الكرت [${userEntity.name}] بباقة [$newProfile]")
        }
        return res
    }

    suspend fun batchDeleteHotspotUsers(
        router: RouterEntity,
        users: List<HotspotUserEntity>
    ): Pair<Int, MikroTikResponse> {
        val ids = users.map { it.mikrotikId.ifBlank { it.name } }
        val (count, res) = clientFor(router).batchRemoveHotspotUsers(ids)
        if (count > 0 || res.isSuccess) {
            users.forEach { hotspotDao.deleteHotspotUser(it) }
            addLog(router.userId, "حذف جماعي لكروت الهوتسبوت", "تم حذف $count كرت هوتسبوت من [${router.name}]")
            syncHotspot(router)
        }
        return count to res
    }

    suspend fun batchToggleHotspotUsers(
        router: RouterEntity,
        users: List<HotspotUserEntity>,
        enable: Boolean
    ): Pair<Int, MikroTikResponse> {
        val ids = users.map { it.mikrotikId.ifBlank { it.name } }
        val (count, res) = clientFor(router).batchToggleHotspotUsers(ids, enable)
        if (count > 0) {
            users.forEach { hotspotDao.updateHotspotUser(it.copy(isDisabled = !enable)) }
            addLog(router.userId, if (enable) "تفعيل كروت هوتسبوت" else "تعطيل كروت هوتسبوت", "تم ${if (enable) "تفعيل" else "تعطيل"} $count كرت في [${router.name}]")
            syncHotspot(router)
        }
        return count to res
    }

    suspend fun batchChangeHotspotProfile(
        router: RouterEntity,
        users: List<HotspotUserEntity>,
        newProfile: String
    ): Pair<Int, MikroTikResponse> {
        val ids = users.map { it.mikrotikId.ifBlank { it.name } }
        val (count, res) = clientFor(router).batchChangeHotspotUsersProfile(ids, newProfile)
        if (count > 0) {
            users.forEach { hotspotDao.updateHotspotUser(it.copy(profile = newProfile)) }
            addLog(router.userId, "تغيير بروفايل الهوتسبوت", "تم تغيير بروفايل $count كرت إلى [$newProfile] في [${router.name}]")
            syncHotspot(router)
        }
        return count to res
    }

    suspend fun batchUpdateHotspotLimits(
        router: RouterEntity,
        users: List<HotspotUserEntity>,
        limitUptime: String?,
        limitBytesTotal: String?,
        resetCounters: Boolean
    ): Pair<Int, MikroTikResponse> {
        val ids = users.map { it.mikrotikId.ifBlank { it.name } }
        val (count, res) = clientFor(router).batchUpdateHotspotUsersLimits(ids, limitUptime, limitBytesTotal, resetCounters)
        if (count > 0) {
            addLog(router.userId, "تعديل حدود الاستهلاك", "تم تعديل حدود الاستهلاك لعدد $count كرت هوتسبوت في [${router.name}]")
            syncHotspot(router)
        }
        return count to res
    }

    suspend fun batchResetHotspotCounters(
        router: RouterEntity,
        users: List<HotspotUserEntity>
    ): Pair<Int, MikroTikResponse> {
        val ids = users.map { it.mikrotikId.ifBlank { it.name } }
        val (count, res) = clientFor(router).batchResetHotspotCounters(ids)
        if (count > 0) {
            addLog(router.userId, "تصفير عدادات الهوتسبوت", "تم تصفير عدادات $count كرت في [${router.name}]")
            syncHotspot(router)
        }
        return count to res
    }

    suspend fun batchRenewHotspotUsers(
        router: RouterEntity,
        users: List<HotspotUserEntity>,
        newProfile: String,
        limitUptime: String? = null,
        limitBytesTotal: String? = null
    ): Pair<Int, MikroTikResponse> {
        val ids = users.map { it.mikrotikId.ifBlank { it.name } }
        val (count, res) = clientFor(router).batchRenewHotspotUsers(ids, newProfile, limitUptime, limitBytesTotal)
        if (count > 0) {
            addLog(router.userId, "تجديد جماعي لكروت الهوتسبوت", "تم تجديد $count كرت بباقة [$newProfile] في [${router.name}]")
            syncHotspot(router)
        }
        return count to res
    }

    suspend fun kickActiveUser(router: RouterEntity, activeId: String): MikroTikResponse {
        val res = clientFor(router).removeHotspotActiveSession(activeId)
        syncHotspot(router)
        return res
    }

    suspend fun blockDevice(router: RouterEntity, macAddress: String, ipAddress: String, comment: String): MikroTikResponse {
        val res = clientFor(router).blockHotspotUserMac(macAddress, ipAddress, comment)
        syncHotspot(router)
        addLog(router.userId, "حظر جهاز", "تم حظر الماك [$macAddress] للجهاز [$comment] في راوتر [${router.name}]")
        return res
    }

    suspend fun loadDetailedActiveDevices(router: RouterEntity): List<ActiveDeviceEntity> {
        val raw = clientFor(router).getDetailedConnectedDevices()
        return raw.map { map ->
            val bytesInNum = map["bytes-in"]?.toLongOrNull() ?: 0L
            val bytesOutNum = map["bytes-out"]?.toLongOrNull() ?: 0L
            val consumedTotal = map["bytes_consumed_total"]?.toLongOrNull() ?: (bytesInNum + bytesOutNum)
            val totalMb = consumedTotal / (1024.0 * 1024.0)
            val inMb = bytesInNum / (1024 * 1024)
            val outMb = bytesOutNum / (1024 * 1024)

            val remBytes = map["remaining_bytes"]?.toLongOrNull()
            val limitBytes = map["limit_bytes_total"]?.toLongOrNull()
            val remainingQuota = when {
                remBytes != null && remBytes <= 0L -> "نفذ الرصيد (0 MB)"
                remBytes != null -> {
                    val remMb = remBytes.toDouble() / (1024.0 * 1024.0)
                    if (remMb >= 1024.0) {
                        String.format(java.util.Locale.ENGLISH, "%.2f GB متبقية", remMb / 1024.0)
                    } else {
                        String.format(java.util.Locale.ENGLISH, "%.0f MB متبقية", remMb)
                    }
                }
                limitBytes != null && limitBytes > 0L -> {
                    val remMb = (limitBytes - consumedTotal).coerceAtLeast(0L).toDouble() / (1024.0 * 1024.0)
                    if (remMb >= 1024.0) {
                        String.format(java.util.Locale.ENGLISH, "%.2f GB متبقية", remMb / 1024.0)
                    } else {
                        String.format(java.util.Locale.ENGLISH, "%.0f MB متبقية", remMb)
                    }
                }
                else -> "مفتوح (بلا حد)"
            }

            val remSeconds = map["remaining_seconds"]?.toLongOrNull()
            val limitUptime = map["limit_uptime"] ?: ""
            val uptime = map["uptime"] ?: "0s"
            val remainingTime = when {
                remSeconds != null && remSeconds <= 0L -> "منتهي الوقت"
                remSeconds != null -> formatRemainingSecondsArabic(remSeconds)
                limitUptime.isNotBlank() -> "محدد ($limitUptime)"
                else -> "غير محدد"
            }

            val totalFormatted = if (totalMb >= 1024.0) {
                String.format(java.util.Locale.ENGLISH, "%.2f GB", totalMb / 1024.0)
            } else {
                String.format(java.util.Locale.ENGLISH, "%.1f MB", totalMb)
            }

            ActiveDeviceEntity(
                id = map[".id"] ?: "",
                username = map["user"] ?: "مجهول",
                type = map["connection_type"] ?: "HOTSPOT",
                ipAddress = map["address"] ?: "",
                macAddress = map["mac-address"] ?: "",
                hostName = map["host_name"] ?: "",
                deviceType = map["device_type"] ?: "هاتف ذكي",
                uptime = uptime,
                startTime = map["login-by"] ?: "",
                bytesIn = "$inMb MB",
                bytesOut = "$outMb MB",
                totalBytes = totalFormatted,
                remainingQuota = remainingQuota,
                remainingTime = remainingTime,
                profile = map["profile"] ?: "default"
            )
        }
    }

    private fun formatRemainingSecondsArabic(totalSeconds: Long): String {
        val sec = totalSeconds.coerceAtLeast(0L)
        val days = sec / 86400L
        val hours = (sec % 86400L) / 3600L
        val minutes = (sec % 3600L) / 60L
        val seconds = sec % 60L
        return when {
            days > 0L -> "${days}ي ${hours}س ${minutes}د"
            hours > 0L -> String.format(java.util.Locale.ENGLISH, "%02d:%02d:%02d متبقية", hours, minutes, seconds)
            else -> String.format(java.util.Locale.ENGLISH, "%02d:%02d متبقية", minutes, seconds)
        }
    }

    // ================= TELEGRAM DISPATCH =================

    suspend fun saveTelegramConfig(config: TelegramConfigEntity): Long {
        val encryptedConfig = config.copy(botToken = encryptIfPlaintext(config.botToken))
        return telegramConfigDao.saveTelegramConfig(encryptedConfig)
    }

    private suspend fun dispatchTelegramAlert(userId: String, message: String) {
        val config = telegramConfigDao.getTelegramConfigSync(userId)
        if (config != null && config.isEnabled && config.botToken.isNotBlank() && config.chatId.isNotBlank()) {
            val decryptedToken = decryptSecret(config.botToken)
            telegramManager.sendMessage(decryptedToken, config.chatId, message)
        }
    }

    suspend fun installTelegramScriptToRouter(router: RouterEntity, token: String, chatId: String): MikroTikResponse {
        val res = clientFor(router).pushTelegramScript(decryptSecret(token), chatId)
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
            val neighbors = clientFor(router).getNeighbors()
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
            Log.e(tag, "Failed to import neighbors: ${e.javaClass.simpleName}")
            0
        }
    }

    suspend fun syncNetwatch(router: RouterEntity): Int {
        return try {
            val netwatchList = clientFor(router).getNetwatchList()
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
            Log.e(tag, "Failed to sync Netwatch: ${e.javaClass.simpleName}")
            0
        }
    }

    suspend fun makeArpStatic(router: RouterEntity, device: NetworkDeviceEntity): MikroTikResponse {
        return clientFor(router).executeCommand(
            listOf("/ip/arp/add", "=address=${device.ip}", "=interface=bridge", "=comment=Static-AbotalalCards")
        )
    }

    // ================= CRUD BASIC METHODS =================

    suspend fun insertRouter(router: RouterEntity): Long {
        val encryptedRouter = router.copy(password = encryptIfPlaintext(router.password))
        return routerDao.insertRouter(encryptedRouter)
    }

    suspend fun updateRouter(router: RouterEntity) {
        val encryptedRouter = if (router.password.isNotEmpty() && !router.password.startsWith("••••")) {
            router.copy(password = encryptIfPlaintext(router.password))
        } else router
        routerDao.updateRouter(encryptedRouter)
    }

    suspend fun deleteRouter(router: RouterEntity) {
        sessionPasswords.remove(router.id)
        routerDao.deleteRouter(router)
    }

    suspend fun insertDevice(device: NetworkDeviceEntity): Long {
        val encryptedDevice = if (device.apiPassword.isNotEmpty()) {
            device.copy(apiPassword = encryptIfPlaintext(device.apiPassword))
        } else device
        return networkDeviceDao.insertDevice(encryptedDevice)
    }

    suspend fun insertDevices(devices: List<NetworkDeviceEntity>) {
        val encryptedDevices = devices.map { d ->
            if (d.apiPassword.isNotEmpty()) d.copy(apiPassword = encryptIfPlaintext(d.apiPassword)) else d
        }
        networkDeviceDao.insertDevices(encryptedDevices)
    }

    suspend fun updateDevice(device: NetworkDeviceEntity) {
        val encryptedDevice = if (device.apiPassword.isNotEmpty() && !device.apiPassword.startsWith("••••")) {
            device.copy(apiPassword = encryptIfPlaintext(device.apiPassword))
        } else device
        networkDeviceDao.updateDevice(encryptedDevice)
    }

    suspend fun deleteDevice(device: NetworkDeviceEntity) = networkDeviceDao.deleteDevice(device)

    // ================= PORTS & NETWORK DISTRIBUTION =================

    suspend fun getRouterPorts(router: RouterEntity): List<NetworkPortEntity> {
        return try {
            clientFor(router).getRouterPorts()
        } catch (e: Exception) {
            Log.e(tag, "Failed to get router ports: ${e.javaClass.simpleName}")
            emptyList()
        }
    }

    suspend fun setPortStatus(router: RouterEntity, portIdentifier: String, enable: Boolean): MikroTikResponse =
        clientFor(router).setPortStatus(portIdentifier, enable)

    suspend fun setPortCommentAndName(router: RouterEntity, portIdentifier: String, name: String, comment: String): MikroTikResponse =
        clientFor(router).setPortCommentAndName(portIdentifier, name, comment)

    suspend fun resetPortCounters(router: RouterEntity, portName: String): MikroTikResponse =
        clientFor(router).resetPortCounters(portName)

    suspend fun setPortSpeedLimit(router: RouterEntity, interfaceName: String, maxLimit: String): MikroTikResponse =
        clientFor(router).setPortSpeedLimit(interfaceName, maxLimit)

    suspend fun testPortCable(router: RouterEntity, interfaceName: String): String =
        clientFor(router).testPortCable(interfaceName)

    suspend fun getDistributionUnits(router: RouterEntity, localDevices: List<NetworkDeviceEntity>): List<DistributionDeviceItem> {
        return try {
            clientFor(router).getDistributionUnits(localDevices)
        } catch (e: Exception) {
            Log.e(tag, "Failed to get distribution units: ${e.javaClass.simpleName}")
            emptyList()
        }
    }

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

    suspend fun markAllAlertsRead(userId: String = _currentUserId.value) = alertDao.markAllAsRead(userId)
    suspend fun clearAllAlerts(userId: String = _currentUserId.value) = alertDao.clearAllAlerts(userId)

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

    suspend fun clearLogs(userId: String = _currentUserId.value) = networkLogDao.clearLogs(userId)

    // ================= ADVANCED TELEGRAM BOT & CUSTOM BUTTONS =================

    fun getAdvancedTelegramConfig(userId: String = _currentUserId.value): Flow<AdvancedTelegramBotEntity?> =
        advancedTelegramBotDao.getAdvancedConfigForUser(userId)

    suspend fun getAdvancedTelegramConfigSync(userId: String = _currentUserId.value): AdvancedTelegramBotEntity? =
        advancedTelegramBotDao.getAdvancedConfigSync(userId)

    suspend fun saveAdvancedTelegramConfig(config: AdvancedTelegramBotEntity) {
        val secured = config.copy(botToken = encryptIfPlaintext(config.botToken))
        advancedTelegramBotDao.saveAdvancedConfig(secured)
    }

    suspend fun deleteAdvancedTelegramBot(userId: String = _currentUserId.value, router: RouterEntity?) {
        val cur = advancedTelegramBotDao.getAdvancedConfigSync(userId)
        if (cur != null && cur.botToken.isNotBlank()) {
            advancedTelegramManager.deleteWebhookAndReset(decryptSecret(cur.botToken))
        }
        if (router != null) {
            clientFor(router).removeAdvancedTelegramCloudScript()
        }
        advancedTelegramBotDao.deleteByUserId(userId)
        customTelegramButtonDao.deleteAllForUser(userId)
        addLog(
            userId = userId,
            action = "حذف بوت تليجرام المتقدم",
            details = "تم حذف البوت المتقدم وجميع أزراره والسكربتات المرتبطة من المايكروتيك وتليجرام بنجاح"
        )
    }

    fun getAllCustomButtons(userId: String = _currentUserId.value): Flow<List<TelegramCustomButtonEntity>> =
        customTelegramButtonDao.getAllButtons(userId)

    suspend fun saveCustomButton(button: TelegramCustomButtonEntity) {
        customTelegramButtonDao.saveButton(button)
    }

    suspend fun deleteCustomButton(button: TelegramCustomButtonEntity) {
        customTelegramButtonDao.deleteButton(button)
    }

    suspend fun seedDefaultAdvancedButtonsIfEmpty(userId: String = _currentUserId.value) {
        val existing = customTelegramButtonDao.getAllButtonsSync(userId)
        if (existing.isEmpty()) {
            val defaults = listOf(
                TelegramCustomButtonEntity("btn_menu", userId, "📋 القائمة الرئيسية", "القائمة", "عرض لوحة الأوامر الرئيسية", "TEXT", "", true, true, 1),
                TelegramCustomButtonEntity("btn_status", userId, "🟢 الحالة المباشرة", "الحالة", "فحص المعالج والذاكرة والحرارة", "ROUTER_COMMAND", "", true, true, 2),
                TelegramCustomButtonEntity("btn_cards", userId, "🎫 الكروت", "الكروت", "فتح قائمة إدارة وتوليد والبحث عن الكروت", "SUB_MENU_CARDS", "", true, true, 3),
                TelegramCustomButtonEntity("btn_active", userId, "👥 المتصلين الآن", "المتصلين", "كشف المتصلين بالهوتسبوت وPPPoE", "ROUTER_COMMAND", "", true, true, 4),
                TelegramCustomButtonEntity("btn_suspect", userId, "⚠️ فحص الاشتباه", "فحص الاشتباه", "كشف الكروت المستخدمة في جهازين", "SUSPICIOUS_CHECK", "", true, true, 5),
                TelegramCustomButtonEntity("btn_profiles", userId, "📦 باقات الشبكة", "الباقات", "استعراض باقات وفئات الراوتر", "ROUTER_COMMAND", "", true, true, 6),
                TelegramCustomButtonEntity("btn_dist", userId, "📡 قطع التوزيع", "قطع التوزيع", "مراقبة قطع التوزيع وعدد المتصلين", "ROUTER_COMMAND", "", true, true, 7),
                TelegramCustomButtonEntity("btn_ports", userId, "🔌 منافذ الشبكة", "منافذ الشبكة", "حالة المنافذ المتصلة وغير المتصلة", "ROUTER_COMMAND", "", true, true, 8),
                TelegramCustomButtonEntity("btn_port_traffic", userId, "📊 استهلاك المنافذ", "استهلاك المنافذ", "استهلاك الإنترنت لكل منفذ", "ROUTER_COMMAND", "", true, true, 9),
                TelegramCustomButtonEntity("btn_perf", userId, "📈 ملخص الاداء", "ملخص الاداء", "ضغط المعالج واستقرار البينج", "ROUTER_COMMAND", "", true, true, 10),
                TelegramCustomButtonEntity("btn_backup", userId, "💾 نسخة احتياطية", "نسخة احتياطية", "حفظ وتصدير ملفات الباك اب", "ROUTER_COMMAND", "", true, true, 11),
                TelegramCustomButtonEntity("btn_optimize", userId, "⚡ تحسين الشبكة", "تحسين الشبكة", "تفريغ الكاش وتسريع التصفح", "ROUTER_COMMAND", "", true, true, 12)
            )
            customTelegramButtonDao.insertButtons(defaults)
        }
    }

    suspend fun detectCardSharingSuspects(router: RouterEntity): List<SuspiciousCardSharingAlert> =
        clientFor(router).getCardSharingSuspects(router.name)

    suspend fun batchCreateCards(
        router: RouterEntity,
        system: String,
        profile: String,
        count: Int,
        validityDays: Int?
    ): List<Pair<String, String>> =
        clientFor(router).batchCreateCards(system, profile, count, validityDays)

    suspend fun searchCard(router: RouterEntity, cardQuery: String): Map<String, Any?>? =
        clientFor(router).searchCard(cardQuery)

    suspend fun disableCard(router: RouterEntity, cardQuery: String): MikroTikResponse =
        clientFor(router).disableCard(cardQuery)

    suspend fun enableCard(router: RouterEntity, cardQuery: String): MikroTikResponse =
        clientFor(router).enableCard(cardQuery)

    suspend fun deleteCard(router: RouterEntity, cardQuery: String): MikroTikResponse =
        clientFor(router).deleteCard(cardQuery)

    suspend fun installAdvancedCloudScript(
        router: RouterEntity,
        token: String,
        chatId: String,
        detectSharing: Boolean = true
    ): MikroTikResponse {
        val res = clientFor(router).pushAdvancedTelegramCloudScript(decryptSecret(token), chatId, detectSharing)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "تثبيت سكربت البوت المتقدم التلقائي",
                details = "تم تثبيت وجدولة سكربت البوت السحابي المستقل في راوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun removeAdvancedCloudScript(router: RouterEntity): MikroTikResponse =
        clientFor(router).removeAdvancedTelegramCloudScript()

    fun generateAdvancedRouterScriptText(
        token: String,
        chatId: String,
        routerName: String,
        detectSharing: Boolean = true
    ): String {
        val rawToken = decryptSecret(token)
        val d = "$"
        val suspectBlock = if (detectSharing) {
            """
            :local foundCards ""
            :foreach act in=[/ip hotspot active find] do={
                :local u [/ip hotspot active get ${d}act user]
                :local m [/ip hotspot active get ${d}act mac-address]
                :local count 0
                :local macs ""
                :foreach other in=[/ip hotspot active find user=${d}u] do={
                    :local om [/ip hotspot active get ${d}other mac-address]
                    :set count (${d}count + 1)
                    :set macs (${d}macs . "• " . ${d}om . "%0A")
                }
                :if (${d}count > 1) do={
                    :local alertMsg "⚠️ *اشتباه مشاركة كارت*%0A%0Aالكارت: \`${d}u\`%0Aظهر على ${d}count أجهزة:%0A${d}macs%0Aتقدر توقفه من التطبيق أو من البوت عبر الأمر:%0A/disable_card_${d}u"
                    /tool fetch url="https://api.telegram.org/bot$rawToken/sendMessage?chat_id=$chatId&text=${d}alertMsg&parse_mode=Markdown" keep-result=no
                }
            }
            """.trimIndent()
        } else ""

        return """
            # ========================================================
            # ABOTALAL CARDS - Advanced Cloud Autonomous Router Script
            # For Router: $routerName
            # ========================================================
            :local bot "$rawToken"
            :local chat "$chatId"
            :local rName [/system identity get name]
            :local rCpu [/system resource get cpu-load]
            :local rMem [/system resource get free-memory]
            :local rUp [/system resource get uptime]
            
            $suspectBlock
            
            :if (${d}rCpu > 85) do={
                :local highCpuMsg "⚠️ *تحذير ارتفاع حمل المعالج!*%0A📡 الراوتر: ${d}rName%0A⚡ CPU: ${d}rCpu%%0A⏱ مدة التشغيل: ${d}rUp"
                /tool fetch url="https://api.telegram.org/bot${d}bot/sendMessage?chat_id=${d}chat&text=${d}highCpuMsg&parse_mode=Markdown" keep-result=no
            }
        """.trimIndent()
    }

    // ================= CARD BATCHES MANAGEMENT =================

    fun getCardBatches(userId: String = _currentUserId.value): Flow<List<CardBatchEntity>> =
        cardBatchDao.getBatchesForUser(userId)

    fun getBatchItems(batchId: Long): Flow<List<CardBatchItemEntity>> =
        cardBatchDao.getItemsForBatch(batchId)

    suspend fun getBatchItemsSync(batchId: Long): List<CardBatchItemEntity> =
        cardBatchDao.getItemsForBatchSync(batchId)

    suspend fun saveCardBatchWithItems(
        batch: CardBatchEntity,
        items: List<CardBatchItemEntity>
    ): Long {
        val batchId = cardBatchDao.insertBatch(batch)
        val mapped = items.map { it.copy(batchId = batchId) }
        cardBatchDao.insertBatchItems(mapped)
        return batchId
    }

    suspend fun updateCardBatch(batch: CardBatchEntity) {
        cardBatchDao.updateBatch(batch)
    }

    suspend fun updateBatchItemsDisabled(batchId: Long, disabled: Boolean) {
        cardBatchDao.updateBatchItemsDisabled(batchId, disabled)
    }

    suspend fun updateBatchItemsProfile(batchId: Long, newProfile: String) {
        cardBatchDao.updateBatchItemsProfile(batchId, newProfile)
    }

    suspend fun updateBatchItemDisabled(itemId: Long, disabled: Boolean) {
        cardBatchDao.updateBatchItemDisabled(itemId, disabled)
    }

    suspend fun deleteBatchItem(itemId: Long) {
        cardBatchDao.deleteBatchItem(itemId)
    }

    suspend fun deleteCardBatch(batchId: Long) {
        cardBatchDao.deleteItemsByBatchId(batchId)
        cardBatchDao.deleteBatchById(batchId)
    }

    suspend fun addBatchCardsToRouter(
        router: RouterEntity,
        serverType: String,
        cards: List<Pair<String, String>>,
        profile: String,
        comment: String
    ): Pair<Int, String?> {
        val result = clientFor(router).addBatchCardsOnRouter(serverType, cards, profile, comment)
        if (result.first > 0) {
            addLog(
                userId = router.userId,
                action = "إنشاء دفعة كروت",
                details = "تم إنشاء ${result.first} كرت ($serverType - $profile) في راوتر [${router.name}]",
                isSuccess = true
            )
        } else {
            addLog(
                userId = router.userId,
                action = "فشل رفع دفعة كروت",
                details = "تعذر رفع الدفعة إلى [${router.name}]: ${result.second ?: "غير متصل"}",
                isSuccess = false
            )
        }
        return result
    }

    suspend fun toggleBatchOnRouter(
        router: RouterEntity,
        serverType: String,
        usernames: List<String>,
        enable: Boolean
    ): MikroTikResponse {
        val res = clientFor(router).toggleBatchCardsOnRouter(serverType, usernames, enable)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = if (enable) "تفعيل دفعة كروت" else "إيقاف دفعة كروت",
                details = "تم ${if (enable) "تفعيل" else "تعطيل"} ${usernames.size} كرت في راوتر [${router.name}]"
            )
        }
        return res
    }

    suspend fun changeBatchProfileOnRouter(
        router: RouterEntity,
        serverType: String,
        usernames: List<String>,
        newProfile: String
    ): MikroTikResponse {
        val res = clientFor(router).changeBatchProfileOnRouter(serverType, usernames, newProfile)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "تعديل باقة دفعة كروت",
                details = "تم تغيير باقة ${usernames.size} كرت إلى [$newProfile] في [${router.name}]"
            )
        }
        return res
    }

    suspend fun deleteBatchOnRouter(
        router: RouterEntity,
        serverType: String,
        usernames: List<String>
    ): MikroTikResponse {
        val res = clientFor(router).deleteBatchCardsOnRouter(serverType, usernames)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = "حذف دفعة كروت من الراوتر",
                details = "تم حذف ${usernames.size} كرت نهائياً من راوتر [${router.name}]"
            )
        }
        return res
    }

    // ================= POWER, ARBITRARY CLI, PROFILES & SPECIAL TOOLS =================

    suspend fun shutdownRouter(router: RouterEntity): MikroTikResponse {
        val res = clientFor(router).shutdownRouter()
        addLog(router.userId, "إيقاف تشغيل الراوتر", "تم إرسال أمر إيقاف التشغيل الكامل للراوتر [${router.name}]", res.isSuccess)
        return res
    }

    suspend fun executeArbitraryRouterCommand(router: RouterEntity, rawCommand: String): MikroTikResponse {
        val res = clientFor(router).executeArbitraryCommandLine(rawCommand)
        addLog(
            router.userId,
            "تنفيذ أمر مخصص",
            "الأمر [$rawCommand] على [${router.name}]: ${if (res.isSuccess) "نجاح (${res.results.size} نتيجة)" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun saveUserManagerProfileFull(
        router: RouterEntity,
        request: UserManagerProfileRequest,
        oldName: String? = null
    ): MikroTikResponse {
        val res = clientFor(router).saveOrUpdateUserManagerProfileFull(request, oldName)
        if (res.isSuccess) {
            addLog(
                userId = router.userId,
                action = if (oldName.isNullOrBlank()) "إضافة باقة يوزرمانجر" else "تعديل باقة يوزرمانجر",
                details = "الباقة [${request.name}] في راوتر [${router.name}]"
            )
            syncUserManager(router)
        }
        return res
    }

    suspend fun addUserManagerProfileFull(
        router: RouterEntity,
        name: String,
        validity: String,
        price: String,
        rateLimit: String,
        sharedUsers: Int
    ): MikroTikResponse {
        val parts = rateLimit.split("/").map { it.trim() }
        val rx = parts.getOrNull(0).orEmpty()
        val tx = parts.getOrNull(1) ?: rx
        return saveUserManagerProfileFull(
            router = router,
            request = UserManagerProfileRequest(
                name = name,
                nameForUsers = name,
                validity = validity,
                price = price,
                sharedUsers = sharedUsers,
                rateLimitRx = rx,
                rateLimitTx = tx
            )
        )
    }

    suspend fun editUserManagerProfile(
        router: RouterEntity,
        oldName: String,
        newName: String,
        validity: String,
        price: String,
        sharedUsers: Int
    ): MikroTikResponse {
        return saveUserManagerProfileFull(
            router = router,
            request = UserManagerProfileRequest(
                name = newName,
                nameForUsers = newName,
                validity = validity,
                price = price,
                sharedUsers = sharedUsers
            ),
            oldName = oldName
        )
    }

    suspend fun deleteUserManagerProfile(router: RouterEntity, profileName: String): MikroTikResponse {
        val res = clientFor(router).deleteUserManagerProfile(profileName)
        if (res.isSuccess) {
            addLog(router.userId, "حذف باقة يوزرمانجر", "تم حذف الباقة [$profileName] من [${router.name}]")
            syncUserManager(router)
        }
        return res
    }

    suspend fun addHotspotProfile(
        router: RouterEntity,
        name: String,
        rateLimit: String,
        sharedUsers: Int,
        sessionTimeout: String
    ): MikroTikResponse {
        val res = clientFor(router).addHotspotProfile(name, rateLimit, sharedUsers, sessionTimeout)
        if (res.isSuccess) syncHotspot(router)
        return res
    }

    suspend fun editHotspotProfile(
        router: RouterEntity,
        oldName: String,
        newName: String,
        rateLimit: String,
        sharedUsers: Int,
        sessionTimeout: String
    ): MikroTikResponse {
        val res = clientFor(router).editHotspotProfile(oldName, newName, rateLimit, sharedUsers, sessionTimeout)
        if (res.isSuccess) syncHotspot(router)
        return res
    }

    suspend fun deleteHotspotProfile(router: RouterEntity, profileName: String): MikroTikResponse {
        val res = clientFor(router).deleteHotspotProfile(profileName)
        if (res.isSuccess) syncHotspot(router)
        return res
    }

    suspend fun toggleBluetoothSharingBlock(router: RouterEntity, enableBlock: Boolean): MikroTikResponse {
        val res = clientFor(router).toggleBluetoothSharingBlock(enableBlock)
        addLog(
            router.userId,
            if (enableBlock) "تفعيل منع مشاركة البلوتوث (TTL=1)" else "إلغاء منع مشاركة البلوتوث",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تم التنفيذ بنجاح" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun toggleFreeNetworkMode(router: RouterEntity, enableFree: Boolean): MikroTikResponse {
        val res = clientFor(router).toggleFreeNetworkMode(enableFree)
        addLog(
            router.userId,
            if (enableFree) "تفعيل الشبكة مجاناً" else "إعادة تفعيل تسجيل الدخول بالكروت",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تم بنجاح" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun setHotspotHtmlDirectory(router: RouterEntity, htmlDir: String): MikroTikResponse {
        val res = clientFor(router).setHotspotHtmlDirectory(htmlDir)
        addLog(
            router.userId,
            "تغيير مجلد HTML للهوتسبوت",
            "تم تعيين المجلد إلى [$htmlDir] في [${router.name}]",
            res.isSuccess
        )
        return res
    }

    suspend fun inspectHotspotLoginPageEnv(router: RouterEntity, remoteDirFilter: String = ""): HotspotRouterEnvSnapshot =
        clientFor(router).inspectHotspotLoginPageEnvironment(remoteDirFilter)

    suspend fun enableRouterFtpService(router: RouterEntity, desiredPort: Int? = null): MikroTikResponse {
        val res = clientFor(router).enableFtpServiceForHotspotUpload(desiredPort)
        addLog(
            router.userId,
            "تفعيل خدمة FTP",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تم تفعيل FTP بنجاح" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun removeRouterHotspotFile(router: RouterEntity, fileIdOrName: String): MikroTikResponse {
        val res = clientFor(router).removeRouterHotspotFile(fileIdOrName)
        addLog(
            router.userId,
            "حذف ملف صفحة الدخول",
            "راوتر [${router.name}] - ملف [$fileIdOrName]",
            res.isSuccess
        )
        return res
    }

    suspend fun uploadAndActivateHotspotLoginPage(
        router: RouterEntity,
        localDir: java.io.File,
        remoteHtmlDir: String,
        customFtpPort: Int?,
        activateAfterUpload: Boolean,
        onProgress: (HotspotFtpUploadProgress) -> Unit
    ): HotspotFtpUploadResult {
        val client = clientFor(router)
        val env = client.inspectHotspotLoginPageEnvironment(remoteHtmlDir)
        var targetPort = customFtpPort?.takeIf { it in 1..65535 } ?: env.ftpPort.takeIf { it in 1..65535 } ?: 21

        if (env.isSuccess && !env.ftpEnabled) {
            val enabledRes = client.enableFtpServiceForHotspotUpload(customFtpPort)
            if (!enabledRes.isSuccess) {
                return HotspotFtpUploadResult(
                    isSuccess = false,
                    uploadedCount = 0,
                    totalCount = 0,
                    errorMessage = "خدمة FTP معطلة على الراوتر وتعذر تفعيلها تلقائياً: ${enabledRes.errorMessage ?: ""}"
                )
            }
            if (customFtpPort == null && env.ftpPort in 1..65535) {
                targetPort = env.ftpPort
            }
        }

        val uploadRes = MikroTikFtpUploader.uploadDirectory(
            host = router.host,
            ftpPort = targetPort,
            username = router.username,
            password = getEffectivePassword(router),
            remoteDir = remoteHtmlDir,
            localRootDir = localDir,
            onProgress = onProgress
        )

        if (uploadRes.uploadedCount > 0 && activateAfterUpload) {
            val dirSetRes = client.setHotspotHtmlDirectory(remoteHtmlDir)
            if (!dirSetRes.isSuccess && uploadRes.isSuccess) {
                addLog(
                    router.userId,
                    "رفع صفحة الدخول",
                    "تم رفع ${uploadRes.uploadedCount} ملف إلى [$remoteHtmlDir] ولكن تعذر تعيين المسار تلقائياً",
                    false
                )
                return uploadRes.copy(
                    isSuccess = false,
                    errorMessage = "تم رفع ${uploadRes.uploadedCount} ملف، لكن تعذر تعيين html-directory: ${dirSetRes.errorMessage ?: ""}"
                )
            }
        }

        addLog(
            router.userId,
            "رفع صفحة دخول الهوتسبوت",
            "راوتر [${router.name}] • مسار [$remoteHtmlDir] • مرفوع ${uploadRes.uploadedCount}/${uploadRes.totalCount}",
            uploadRes.isSuccess
        )
        return uploadRes
    }

    suspend fun uploadSpecificPortalFiles(
        router: RouterEntity,
        localDir: java.io.File,
        remoteHtmlDir: String,
        customFtpPort: Int?,
        relativePaths: List<String>,
        onProgress: (HotspotFtpUploadProgress) -> Unit = {}
    ): HotspotFtpUploadResult {
        val client = clientFor(router)
        val env = client.inspectHotspotLoginPageEnvironment(remoteHtmlDir)
        var targetPort = customFtpPort?.takeIf { it in 1..65535 } ?: env.ftpPort.takeIf { it in 1..65535 } ?: 21
        if (env.isSuccess && !env.ftpEnabled) {
            val enabledRes = client.enableFtpServiceForHotspotUpload(customFtpPort)
            if (!enabledRes.isSuccess) {
                return HotspotFtpUploadResult(
                    isSuccess = false,
                    uploadedCount = 0,
                    totalCount = relativePaths.size,
                    errorMessage = "خدمة FTP معطلة وتعذر تفعيلها: ${enabledRes.errorMessage ?: ""}"
                )
            }
        }
        val res = MikroTikFtpUploader.uploadSpecificFiles(
            host = router.host,
            ftpPort = targetPort,
            username = router.username,
            password = getEffectivePassword(router),
            remoteDir = remoteHtmlDir,
            localRootDir = localDir,
            relativePaths = relativePaths,
            onProgress = onProgress
        )
        addLog(
            router.userId,
            "مزامنة فورية للبوابة",
            "راوتر [${router.name}] • ${res.uploadedCount}/${res.totalCount} ملف ($remoteHtmlDir)",
            res.isSuccess
        )
        return res
    }

    suspend fun inspectHotspotPortalAutomation(router: RouterEntity): AlamerRouterScriptSnapshot =
        clientFor(router).inspectHotspotPortalAutomation()

    suspend fun installAlamerV10OnRouter(
        router: RouterEntity,
        speedTiers: List<com.example.ui.screens.PortalSpeedTier>,
        playDomains: List<String>,
        attachProfileNames: List<String>
    ): MikroTikResponse {
        val res = clientFor(router).installAlamerV10OnRouter(speedTiers, playDomains, attachProfileNames)
        addLog(
            router.userId,
            "تثبيت سكربت السرعات وحظر التحديثات",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تم التثبيت والتكامل بنجاح" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun uninstallAlamerV10FromRouter(router: RouterEntity): MikroTikResponse {
        val res = clientFor(router).uninstallAlamerV10FromRouter()
        addLog(
            router.userId,
            "إزالة سكربت السرعات ALAMER V10",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تمت الإزالة" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun setHotspotLiveTvFreeAccess(
        router: RouterEntity,
        enableFree: Boolean,
        hosts: List<String>
    ): MikroTikResponse {
        val res = clientFor(router).setHotspotLiveTvFreeAccess(enableFree, hosts)
        addLog(
            router.userId,
            if (enableFree) "تفعيل البث المباشر مجاناً بدون خصم" else "إرجاع البث المباشر عبر رصيد الكرت",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تم التحديث (${hosts.size} مضيف)" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun setHotspotChatBridgeWalledGarden(
        router: RouterEntity,
        enable: Boolean,
        extraHost: String = ""
    ): MikroTikResponse {
        val res = clientFor(router).setHotspotChatBridgeWalledGarden(enable, extraHost)
        addLog(
            router.userId,
            if (enable) "تفعيل جسر المراسلة المجاني (Walled Garden)" else "إلغاء استثناء المراسلة",
            "راوتر [${router.name}]: ${if (res.isSuccess) "تم التحديث" else res.errorMessage ?: "فشل"}",
            res.isSuccess
        )
        return res
    }

    suspend fun fetchPortalTelegramUpdates(token: String, offset: Long = 0): List<com.example.data.telegram.TelegramIncomingUpdate> =
        telegramManager.getUpdates(token, offset = offset, timeoutSeconds = 2)

    suspend fun sendPortalTelegramMessage(token: String, chatId: String, text: String): Pair<Boolean, String?> =
        telegramManager.sendMessage(token, chatId, text)

    // ================= PRO DIAGNOSTIC TOOLS (UM SETUP, SCRIPTS, LIVE INTERFACES & BTEST) =================

    suspend fun inspectUserManagerEnv(router: RouterEntity): UmDiagnosticSnapshot =
        clientFor(router).inspectUserManagerEnvironment()

    suspend fun autoConfigureUserManager(
        router: RouterEntity,
        sharedSecret: String,
        routerEntryName: String,
        enablePppRadius: Boolean,
        databasePath: String
    ): MikroTikResponse {
        val res = clientFor(router).autoConfigureUserManagerFull(
            sharedSecret = sharedSecret,
            routerEntryName = routerEntryName,
            enablePppRadius = enablePppRadius,
            databasePath = databasePath
        )
        addLog(
            router.userId,
            "تهيئة اليوزرمانجر",
            "راوتر [${router.name}]: ${if (res.isSuccess) res.results.firstOrNull()?.get("summary") ?: "تم الإعداد" else res.errorMessage ?: "تعذر الإعداد"}",
            res.isSuccess
        )
        return res
    }

    suspend fun fetchScriptsSuite(router: RouterEntity): ScriptsSuiteSnapshot =
        clientFor(router).fetchScriptsAndSchedulers()

    suspend fun saveRouterScript(
        router: RouterEntity,
        existingId: String?,
        name: String,
        source: String,
        policy: String,
        comment: String,
        dontRequirePermissions: Boolean
    ): MikroTikResponse {
        val res = clientFor(router).saveOrUpdateRouterScript(
            existingId = existingId,
            name = name,
            source = source,
            policy = policy,
            comment = comment,
            dontRequirePermissions = dontRequirePermissions
        )
        addLog(
            router.userId,
            if (existingId.isNullOrBlank()) "إضافة سكربت" else "تعديل سكربت",
            "السكربت [$name] في [${router.name}]",
            res.isSuccess
        )
        return res
    }

    suspend fun runRouterScript(router: RouterEntity, idOrName: String): MikroTikResponse {
        val res = clientFor(router).runRouterScriptSafe(idOrName)
        addLog(router.userId, "تشغيل سكربت", "تم تنفيذ السكربت [$idOrName] في [${router.name}]", res.isSuccess)
        return res
    }

    suspend fun fetchInterfacesLiveRates(
        router: RouterEntity,
        includeLiveMonitor: Boolean = true
    ): Pair<List<LiveInterfaceMetric>, String?> =
        clientFor(router).fetchInterfacesWithLiveRates(includeLiveMonitor)

    suspend fun runRouterBandwidthTest(
        router: RouterEntity,
        targetAddress: String,
        direction: String,
        protocol: String,
        durationSec: Int,
        btestUser: String,
        btestPass: String
    ): MikroTikResponse =
        clientFor(router).runRouterBandwidthTest(
            targetAddress = targetAddress,
            direction = direction,
            protocol = protocol,
            durationSec = durationSec,
            btestUser = btestUser,
            btestPass = btestPass
        )
}
