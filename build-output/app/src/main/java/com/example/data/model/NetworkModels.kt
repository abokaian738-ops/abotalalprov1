package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ConnectionType {
    CLOUD,
    PUBLIC_IP,
    SSTP
}

enum class DeviceType {
    MAIN_TOWER, // برج رئيسي
    ROUTER,     // راوتر
    AP,         // نقطة بث AP
    MODEM       // مودم
}

enum class DeviceStatus {
    ONLINE,      // متصل
    OFFLINE,     // غير متصل / طافية
    MAINTENANCE  // صيانة / تحذير
}

enum class AlertSeverity {
    INFO,
    WARNING,
    ERROR
}

@Entity(tableName = "routers")
data class RouterEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "", // Multi-tenant user isolation
    val name: String,
    val connectionType: ConnectionType = ConnectionType.CLOUD,
    val host: String, // Cloud DNS or Public IP or VPN Host
    val port: Int = 8728,
    val username: String = "admin",
    val password: String = "",
    val location: String = "15.369,44.191",
    val localIpFallback: String = "10.0.0.1",
    val localPort: Int = 8728,
    val isOnline: Boolean = false,
    val lastChecked: Long = 0L,
    val pingMs: Long = 0L,
    val cpuLoad: Int = 0,
    val freeMemory: String = "0 MB",
    val totalMemory: String = "0 MB",
    val uptime: String = "0s",
    val version: String = "RouterOS v7.x",
    val boardName: String = "MikroTik",
    val activeHotspotUsers: Int = 0,
    val activePppoeUsers: Int = 0,
    val lastError: String? = null,
    val cloudDdnsName: String = "",
    val cloudStatus: String = "UNKNOWN"
)

@Entity(tableName = "network_devices")
data class NetworkDeviceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "", // Multi-tenant user isolation
    val name: String,
    val ip: String,
    val manager: String = "",
    val location: String = "15.369,44.191",
    val notes: String = "",
    val routerId: Long? = null,
    val parentDeviceId: Long? = null,
    val parentDeviceName: String = "",
    val type: DeviceType = DeviceType.MAIN_TOWER,
    val status: DeviceStatus = DeviceStatus.ONLINE,
    val pingMs: Long = 0L,
    val lastSeen: Long = System.currentTimeMillis(),
    val isMonitored: Boolean = true,
    val hasIssue: Boolean = false,
    val issueReason: String = "",
    val isNetwatchSynced: Boolean = false,
    val apiUsername: String = "admin",
    val apiPassword: String = ""
)

@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val title: String,
    val message: String,
    val severity: AlertSeverity = AlertSeverity.INFO,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val routerId: Long? = null,
    val deviceId: Long? = null
)

@Entity(tableName = "network_logs")
data class NetworkLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val action: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSuccess: Boolean = true
)

// ================= USER MANAGER MODELS =================

@Entity(tableName = "user_manager_users")
data class UserManagerUserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val routerId: Long = 0,
    val mikrotikId: String = "",
    val username: String = "",
    val password: String = "",
    val profile: String = "default",
    val uptime: String = "0s",
    val downloadBytes: String = "0 MB",
    val uploadBytes: String = "0 MB",
    val timeLeft: String = "",
    val comment: String = "",
    val isDisabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_manager_profiles")
data class UserManagerProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val routerId: Long = 0,
    val name: String = "",
    val nameForUsers: String = "",
    val price: String = "0",
    val validity: String = "30d",
    val rateLimitRx: String = "2M",
    val rateLimitTx: String = "4M",
    val sharedUsers: Int = 1
)

// ================= HOTSPOT MODELS =================

@Entity(tableName = "hotspot_users")
data class HotspotUserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val routerId: Long = 0,
    val mikrotikId: String = "",
    val name: String = "",
    val password: String = "",
    val profile: String = "default",
    val uptime: String = "0s",
    val bytesIn: String = "0 MB",
    val bytesOut: String = "0 MB",
    val limitUptime: String = "",
    val limitBytesTotal: String = "",
    val macAddress: String = "",
    val comment: String = "",
    val isDisabled: Boolean = false,
    val isOnline: Boolean = false
)

@Entity(tableName = "hotspot_profiles")
data class HotspotProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val routerId: Long = 0,
    val name: String = "",
    val rateLimit: String = "2M/4M",
    val sharedUsers: Int = 1,
    val sessionTimeout: String = "0s",
    val keepaliveTimeout: String = "2m",
    val statusAutorefresh: String = "1m"
)

@Entity(tableName = "hotspot_active_sessions")
data class HotspotActiveSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val routerId: Long = 0,
    val mikrotikId: String = "",
    val username: String = "",
    val ipAddress: String = "",
    val macAddress: String = "",
    val uptime: String = "0s",
    val bytesIn: String = "0 MB",
    val bytesOut: String = "0 MB",
    val loginBy: String = "cookie"
)

// ================= TELEGRAM CONFIG =================

@Entity(tableName = "telegram_config")
data class TelegramConfigEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val botToken: String = "",
    val chatId: String = "",
    val channelId: String = "",
    val isEnabled: Boolean = false,
    val alertOnRouterOffline: Boolean = true,
    val alertOnCpuHigh: Boolean = true,
    val alertOnHotspotLogin: Boolean = false,
    val alertOnBackupDone: Boolean = true,
    val customBotName: String = "TALAL PRO Bot",
    val lastTestTimestamp: Long = 0L,
    val lastTestStatus: String = "Not Tested"
)

// ================= CARD TEMPLATES DESIGNER (VOUCHER PRINT TEMPLATE) =================

@Entity(tableName = "card_templates")
data class CardTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val systemType: String = "USER_MANAGER", // "USER_MANAGER" or "HOTSPOT"
    val profileName: String = "default",
    val templateName: String = "قالب كروت افتراضي",
    val bgImageUri: String = "",
    val pinXPercent: Float = 50f, // 0..100 horizontal %
    val pinYPercent: Float = 60f, // 0..100 vertical %
    val pinFontSize: Int = 16,
    val pinColorHex: String = "#000000",
    val userXPercent: Float = 50f,
    val userYPercent: Float = 40f,
    val userFontSize: Int = 14,
    val userColorHex: String = "#1E3A8A",
    val showUsername: Boolean = true,
    val showPasswordOnly: Boolean = false, // Single PIN voucher
    val qrXPercent: Float = 18f,
    val qrYPercent: Float = 50f,
    val showQrCode: Boolean = true,
    val qrSizeDp: Float = 42f,
    val priceXPercent: Float = 82f,
    val priceYPercent: Float = 85f,
    val showPrice: Boolean = true,
    val priceTagText: String = "",
    val columnsPerPage: Int = 2, // A4 layout columns
    val rowsPerPage: Int = 5,   // A4 layout rows (total 10 cards/page)
    val networkTitle: String = "TALAL PRO NETWORK",
    val instructionText: String = "أدخل كود الكرت في صفحة تسجيل الدخول"
)
