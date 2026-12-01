package com.example.data.mikrotik

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import javax.net.ssl.SSLSocketFactory

data class MikroTikResponse(
    val isSuccess: Boolean,
    val results: List<Map<String, String>> = emptyList(),
    val errorMessage: String? = null,
    val pingTimeMs: Long = 0L
)

data class RouterSystemInfo(
    val isOnline: Boolean,
    val pingMs: Long,
    val cpuLoad: Int = 0,
    val freeMemory: String = "0 MB",
    val totalMemory: String = "0 MB",
    val uptime: String = "0s",
    val version: String = "RouterOS",
    val boardName: String = "MikroTik",
    val activeHotspotUsers: Int = 0,
    val activePppoeUsers: Int = 0,
    val cloudDdnsName: String = "",
    val cloudStatus: String = "UNKNOWN",
    val errorMessage: String? = null
)

class MikroTikApiClient(
    private val host: String,
    private val port: Int = 8728,
    private val username: String = "admin",
    private val password: String = "",
    private val timeoutMs: Int = 30000 // 30 seconds timeout
) {
    private val tag = "MikroTikApiClient"

    suspend fun testConnection(): MikroTikResponse = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())

            val loginSuccess = performLogin(inStream, outStream)
            val duration = System.currentTimeMillis() - startTime

            if (!loginSuccess.isSuccess) {
                return@withContext MikroTikResponse(
                    isSuccess = false,
                    errorMessage = loginSuccess.errorMessage ?: "فشل تسجيل الدخول للراوتر",
                    pingTimeMs = duration
                )
            }

            val res = executeCommand(inStream, outStream, listOf("/system/resource/print"))
            MikroTikResponse(
                isSuccess = true,
                results = res.results,
                pingTimeMs = duration
            )
        } catch (e: Exception) {
            Log.e(tag, "Connection error to $host:$port", e)
            val duration = System.currentTimeMillis() - startTime
            MikroTikResponse(
                isSuccess = false,
                errorMessage = e.localizedMessage ?: "تعذر الاتصال بالراوتر (تأكد من فتح المنفذ 8728 أو صحة العنوان)",
                pingTimeMs = duration
            )
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun getSystemInfo(): RouterSystemInfo = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())

            val loginRes = performLogin(inStream, outStream)
            val ping = System.currentTimeMillis() - startTime
            if (!loginRes.isSuccess) {
                return@withContext RouterSystemInfo(
                    isOnline = false,
                    pingMs = ping,
                    errorMessage = loginRes.errorMessage
                )
            }

            // 1. System Resource
            val resourceRes = executeCommand(inStream, outStream, listOf("/system/resource/print"))
            val resourceData = resourceRes.results.firstOrNull() ?: emptyMap()

            // 2. Active Hotspot
            val hotspotRes = executeCommand(inStream, outStream, listOf("/ip/hotspot/active/print"))
            // 3. Active PPPoE
            val pppoeRes = executeCommand(inStream, outStream, listOf("/interface/pppoe-server/print"))

            // 4. IP Cloud Status
            val cloudRes = executeCommand(inStream, outStream, listOf("/ip/cloud/print"))
            val cloudData = cloudRes.results.firstOrNull() ?: emptyMap()

            val cpu = resourceData["cpu-load"]?.toIntOrNull() ?: 0
            val freeMemBytes = resourceData["free-memory"]?.toLongOrNull() ?: 0L
            val totalMemBytes = resourceData["total-memory"]?.toLongOrNull() ?: 0L
            val uptime = resourceData["uptime"] ?: "0s"
            val version = resourceData["version"] ?: "RouterOS"
            val boardName = resourceData["board-name"] ?: resourceData["platform"] ?: "MikroTik"
            val cloudDdns = cloudData["dns-name"] ?: ""
            val cloudStatus = cloudData["status"] ?: if (cloudData["ddns-enabled"] == "yes" || cloudData["ddns-enabled"] == "true") "updated" else "disabled"

            val freeMemFormatted = "${freeMemBytes / (1024 * 1024)} MB"
            val totalMemFormatted = "${totalMemBytes / (1024 * 1024)} MB"

            RouterSystemInfo(
                isOnline = true,
                pingMs = ping,
                cpuLoad = cpu,
                freeMemory = freeMemFormatted,
                totalMemory = totalMemFormatted,
                uptime = uptime,
                version = version,
                boardName = boardName,
                activeHotspotUsers = hotspotRes.results.size,
                activePppoeUsers = pppoeRes.results.size,
                cloudDdnsName = cloudDdns,
                cloudStatus = cloudStatus
            )
        } catch (e: Exception) {
            val ping = System.currentTimeMillis() - startTime
            RouterSystemInfo(
                isOnline = false,
                pingMs = ping,
                errorMessage = e.localizedMessage ?: "فشل الاتصال بالراوتر"
            )
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    // ================= IP CLOUD (DDNS) =================

    suspend fun getCloudStatus(): Map<String, String> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyMap()

            val res = executeCommand(inStream, outStream, listOf("/ip/cloud/print"))
            res.results.firstOrNull() ?: emptyMap()
        } catch (e: Exception) {
            Log.e(tag, "Failed to get cloud status", e)
            emptyMap()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun enableCloudDdns(): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            // Set ddns-enabled=yes & update-time=yes
            executeCommand(
                inStream,
                outStream,
                listOf("/ip/cloud/set", "=ddns-enabled=yes", "=update-time=yes")
            )
            // Force update
            executeCommand(inStream, outStream, listOf("/ip/cloud/force-update"))

            // Wait a brief moment and fetch cloud status
            kotlinx.coroutines.delay(1000)
            val printRes = executeCommand(inStream, outStream, listOf("/ip/cloud/print"))
            MikroTikResponse(
                isSuccess = true,
                results = printRes.results
            )
        } catch (e: Exception) {
            Log.e(tag, "Failed to enable cloud DDNS", e)
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    // ================= USER MANAGER (v6 & v7) =================

    suspend fun getUserManagerUsers(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            // Try RouterOS v6 user-manager first
            var res = executeCommand(inStream, outStream, listOf("/tool/user-manager/user/print"))
            if (!res.isSuccess || res.results.isEmpty()) {
                // Try RouterOS v7 user-manager
                res = executeCommand(inStream, outStream, listOf("/user-manager/user/print"))
            }
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get user-manager users", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun addUserManagerUser(
        username: String,
        passwordVal: String,
        profile: String = "default",
        comment: String = ""
    ): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            val wordsV6 = mutableListOf(
                "/tool/user-manager/user/add",
                "=customer=admin",
                "=username=$username",
                "=password=$passwordVal"
            )
            if (profile.isNotBlank() && profile != "default") {
                wordsV6.add("=actual-profile=$profile")
            }
            if (comment.isNotBlank()) wordsV6.add("=comment=$comment")

            val resV6 = executeCommand(inStream, outStream, wordsV6)
            if (resV6.isSuccess) return@withContext resV6

            // Try v7 syntax
            val wordsV7 = mutableListOf(
                "/user-manager/user/add",
                "=name=$username",
                "=password=$passwordVal"
            )
            if (profile.isNotBlank() && profile != "default") {
                wordsV7.add("=group=$profile")
            }
            if (comment.isNotBlank()) wordsV7.add("=comment=$comment")

            executeCommand(inStream, outStream, wordsV7)
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun removeUserManagerUser(identifier: String): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            val resV6 = executeCommand(inStream, outStream, listOf("/tool/user-manager/user/remove", "=.id=$identifier"))
            if (resV6.isSuccess) return@withContext resV6

            executeCommand(inStream, outStream, listOf("/user-manager/user/remove", "=.id=$identifier"))
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun getUserManagerProfiles(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            var res = executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/print"))
            if (!res.isSuccess || res.results.isEmpty()) {
                res = executeCommand(inStream, outStream, listOf("/user-manager/profile/print"))
            }
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get user-manager profiles", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun addUserManagerProfile(
        name: String,
        validity: String = "30d",
        price: String = "0"
    ): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            val resV6 = executeCommand(
                inStream,
                outStream,
                listOf(
                    "/tool/user-manager/profile/add",
                    "=customer=admin",
                    "=name=$name",
                    "=validity=$validity",
                    "=price=$price"
                )
            )
            if (resV6.isSuccess) return@withContext resV6

            executeCommand(
                inStream,
                outStream,
                listOf(
                    "/user-manager/profile/add",
                    "=name=$name",
                    "=validity=$validity",
                    "=price=$price"
                )
            )
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    // ================= HOTSPOT OPERATIONS =================

    suspend fun getHotspotUsers(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            val res = executeCommand(inStream, outStream, listOf("/ip/hotspot/user/print"))
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get hotspot users", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun getHotspotActiveSessions(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            val res = executeCommand(inStream, outStream, listOf("/ip/hotspot/active/print"))
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get hotspot active sessions", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun getHotspotProfiles(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            val res = executeCommand(inStream, outStream, listOf("/ip/hotspot/user/profile/print"))
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get hotspot profiles", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun addHotspotUser(
        name: String,
        passwordVal: String,
        profile: String = "default",
        comment: String = "",
        limitUptime: String = "",
        limitBytesTotal: String = ""
    ): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            val words = mutableListOf(
                "/ip/hotspot/user/add",
                "=name=$name",
                "=password=$passwordVal",
                "=profile=$profile"
            )
            if (comment.isNotBlank()) words.add("=comment=$comment")
            if (limitUptime.isNotBlank()) words.add("=limit-uptime=$limitUptime")
            if (limitBytesTotal.isNotBlank()) words.add("=limit-bytes-total=$limitBytesTotal")

            executeCommand(inStream, outStream, words)
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun removeHotspotUser(identifier: String): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            executeCommand(inStream, outStream, listOf("/ip/hotspot/user/remove", "=.id=$identifier"))
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun removeHotspotActiveSession(identifier: String): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            executeCommand(inStream, outStream, listOf("/ip/hotspot/active/remove", "=.id=$identifier"))
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    // ================= ROUTER MANAGEMENT & SCRIPTS =================

    suspend fun rebootRouter(): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            executeCommand(inStream, outStream, listOf("/system/reboot"))
            MikroTikResponse(isSuccess = true)
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = true) // Socket drop is normal on immediate reboot
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun pushTelegramScript(
        botToken: String,
        chatId: String,
        scriptName: String = "talal_pro_telegram_alert"
    ): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            val d = "$"
            val scriptSource = """
                :local bot "$botToken"
                :local chat "$chatId"
                :local rId [/system identity get name]
                :local msg "⚡ TALAL PRO Alert from Router [${d}rId]: System is Online and Monitored."
                /tool fetch url="https://api.telegram.org/bot${d}bot/sendMessage?chat_id=${d}chat&text=${d}msg" keep-result=no
            """.trimIndent()

            // Remove if existing
            val existing = executeCommand(inStream, outStream, listOf("/system/script/print", "?name=$scriptName"))
            existing.results.firstOrNull()?.get(".id")?.let { id ->
                executeCommand(inStream, outStream, listOf("/system/script/remove", "=.id=$id"))
            }

            // Add script
            executeCommand(
                inStream,
                outStream,
                listOf(
                    "/system/script/add",
                    "=name=$scriptName",
                    "=source=$scriptSource",
                    "=policy=ftp,reboot,read,write,policy,test,password,sniff,sensitive,romon"
                )
            )
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun createBackup(name: String = "TALAL_PRO_BACKUP"): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login

            executeCommand(inStream, outStream, listOf("/system/backup/save", "=name=$name"))
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun getNeighbors(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            val res = executeCommand(inStream, outStream, listOf("/ip/neighbor/print"))
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get neighbors", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun executeCommand(words: List<String>): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) return@withContext login
            executeCommand(inStream, outStream, words)
        } catch (e: Exception) {
            MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun getNetwatchList(): List<Map<String, String>> = getNetwatchEntries()

    suspend fun getNetwatchEntries(): List<Map<String, String>> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext emptyList()

            val res = executeCommand(inStream, outStream, listOf("/tool/netwatch/print"))
            res.results
        } catch (e: Exception) {
            Log.e(tag, "Failed to get netwatch", e)
            emptyList()
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun addNetwatchHost(hostIp: String, interval: String = "10s", comment: String = "TALAL_PRO"): Boolean = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext false

            val res = executeCommand(
                inStream,
                outStream,
                listOf(
                    "/tool/netwatch/add",
                    "=host=$hostIp",
                    "=interval=$interval",
                    "=comment=$comment"
                )
            )
            res.isSuccess
        } catch (e: Exception) {
            Log.e(tag, "Failed to add netwatch host $hostIp", e)
            false
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun makeArpStatic(ip: String, mac: String, interfaceName: String = "bridge"): Boolean = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            if (!performLogin(inStream, outStream).isSuccess) return@withContext false

            val res = executeCommand(
                inStream,
                outStream,
                listOf(
                    "/ip/arp/add",
                    "=address=$ip",
                    "=mac-address=$mac",
                    "=interface=$interfaceName",
                    "=comment=TALAL_PRO_STATIC"
                )
            )
            res.isSuccess
        } catch (e: Exception) {
            Log.e(tag, "Failed to make static ARP", e)
            false
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    suspend fun runRouterCommand(commandWords: List<String>): MikroTikResponse = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        val startTime = System.currentTimeMillis()
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val loginRes = performLogin(inStream, outStream)
            if (!loginRes.isSuccess) {
                return@withContext MikroTikResponse(
                    isSuccess = false,
                    errorMessage = loginRes.errorMessage ?: "فشل تسجيل الدخول",
                    pingTimeMs = System.currentTimeMillis() - startTime
                )
            }

            val res = executeCommand(inStream, outStream, commandWords)
            MikroTikResponse(
                isSuccess = res.isSuccess,
                results = res.results,
                errorMessage = res.errorMessage,
                pingTimeMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            MikroTikResponse(
                isSuccess = false,
                errorMessage = e.localizedMessage ?: "خطأ أثناء تنفيذ الأمر",
                pingTimeMs = System.currentTimeMillis() - startTime
            )
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    // --- Core Binary Protocol Implementation ---

    private fun createSocket(): Socket {
        val socket = if (port == 8729) {
            SSLSocketFactory.getDefault().createSocket()
        } else {
            Socket()
        }
        socket.soTimeout = timeoutMs
        socket.connect(InetSocketAddress(host.trim(), port), timeoutMs)
        return socket
    }

    private fun performLogin(inStream: InputStream, outStream: OutputStream): MikroTikResponse {
        writeSentence(outStream, listOf("/login", "=name=$username", "=password=$password"))
        val response = readSentence(inStream)

        if (response.firstOrNull() == "!done") {
            val challenge = response.firstOrNull { it.startsWith("=ret=") }?.substringAfter("=ret=")
            if (challenge != null && challenge.isNotEmpty()) {
                val md5Response = calculateMd5Challenge(password, challenge)
                writeSentence(outStream, listOf("/login", "=name=$username", "=response=00$md5Response"))
                val challengeResult = readSentence(inStream)
                if (challengeResult.firstOrNull() == "!done") {
                    return MikroTikResponse(isSuccess = true)
                } else {
                    val msg = challengeResult.firstOrNull { it.startsWith("=message=") }?.substringAfter("=message=")
                    return MikroTikResponse(isSuccess = false, errorMessage = msg ?: "فشل المصادقة عبر التحدي")
                }
            }
            return MikroTikResponse(isSuccess = true)
        } else if (response.firstOrNull() == "!trap") {
            val msg = response.firstOrNull { it.startsWith("=message=") }?.substringAfter("=message=")
            return MikroTikResponse(isSuccess = false, errorMessage = msg ?: "بيانات الدخول غير صحيحة")
        }

        return MikroTikResponse(isSuccess = false, errorMessage = "استجابة غير متوقعة من الراوتر")
    }

    private fun executeCommand(inStream: InputStream, outStream: OutputStream, words: List<String>): MikroTikResponse {
        writeSentence(outStream, words)
        val items = mutableListOf<Map<String, String>>()
        var isDone = false
        var errorMessage: String? = null

        while (!isDone) {
            val sentence = readSentence(inStream)
            if (sentence.isEmpty()) break

            val status = sentence.firstOrNull()
            when (status) {
                "!re" -> {
                    val map = mutableMapOf<String, String>()
                    for (word in sentence.drop(1)) {
                        if (word.startsWith("=")) {
                            val eqIdx = word.indexOf('=', 1)
                            if (eqIdx > 1) {
                                val key = word.substring(1, eqIdx)
                                val value = word.substring(eqIdx + 1)
                                map[key] = value
                            }
                        }
                    }
                    items.add(map)
                }
                "!done" -> {
                    isDone = true
                }
                "!trap" -> {
                    errorMessage = sentence.firstOrNull { it.startsWith("=message=") }?.substringAfter("=message=")
                    isDone = true
                }
                "!fatal" -> {
                    errorMessage = sentence.firstOrNull { it.startsWith("=message=") }?.substringAfter("=message=")
                        ?: "تم إنهاء الجلسة بواسطة الراوتر"
                    isDone = true
                }
            }
        }

        return MikroTikResponse(
            isSuccess = errorMessage == null,
            results = items,
            errorMessage = errorMessage
        )
    }

    private fun writeSentence(outStream: OutputStream, words: List<String>) {
        for (word in words) {
            val bytes = word.toByteArray(Charsets.UTF_8)
            writeLength(outStream, bytes.size)
            outStream.write(bytes)
        }
        outStream.write(0)
        outStream.flush()
    }

    private fun writeLength(outStream: OutputStream, len: Int) {
        if (len < 0x80) {
            outStream.write(len)
        } else if (len < 0x4000) {
            outStream.write(0x80 or (len shr 8))
            outStream.write(len and 0xFF)
        } else if (len < 0x200000) {
            outStream.write(0xC0 or (len shr 16))
            outStream.write((len shr 8) and 0xFF)
            outStream.write(len and 0xFF)
        } else if (len < 0x10000000) {
            outStream.write(0xE0 or (len shr 24))
            outStream.write((len shr 16) and 0xFF)
            outStream.write((len shr 8) and 0xFF)
            outStream.write(len and 0xFF)
        } else {
            outStream.write(0xF0)
            outStream.write((len shr 24) and 0xFF)
            outStream.write((len shr 16) and 0xFF)
            outStream.write((len shr 8) and 0xFF)
            outStream.write(len and 0xFF)
        }
    }

    private fun readSentence(inStream: InputStream): List<String> {
        val words = mutableListOf<String>()
        while (true) {
            val len = readLength(inStream)
            if (len == 0) break
            val buffer = ByteArray(len)
            var readTotal = 0
            while (readTotal < len) {
                val read = inStream.read(buffer, readTotal, len - readTotal)
                if (read == -1) break
                readTotal += read
            }
            words.add(String(buffer, 0, readTotal, Charsets.UTF_8))
        }
        return words
    }

    private fun readLength(inStream: InputStream): Int {
        val b1 = inStream.read()
        if (b1 == -1) return 0
        if (b1 < 0x80) return b1
        if ((b1 and 0xC0) == 0x80) {
            val b2 = inStream.read()
            return ((b1 and 0x3F) shl 8) or b2
        }
        if ((b1 and 0xE0) == 0xC0) {
            val b2 = inStream.read()
            val b3 = inStream.read()
            return ((b1 and 0x1F) shl 16) or (b2 shl 8) or b3
        }
        if ((b1 and 0xF0) == 0xE0) {
            val b2 = inStream.read()
            val b3 = inStream.read()
            val b4 = inStream.read()
            return ((b1 and 0x0F) shl 24) or (b2 shl 16) or (b3 shl 8) or b4
        }
        if (b1 == 0xF0) {
            val b2 = inStream.read()
            val b3 = inStream.read()
            val b4 = inStream.read()
            val b5 = inStream.read()
            return (b2 shl 24) or (b3 shl 16) or (b4 shl 8) or b5
        }
        return 0
    }

    private fun calculateMd5Challenge(password: String, challengeHex: String): String {
        val md = MessageDigest.getInstance("MD5")
        md.update(0.toByte())
        md.update(password.toByteArray(Charsets.UTF_8))
        val challengeBytes = hexStringToByteArray(challengeHex)
        md.update(challengeBytes)
        val digest = md.digest()
        return bytesToHexString(digest)
    }

    private fun hexStringToByteArray(s: String): ByteArray {
        val len = s.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    private fun bytesToHexString(bytes: ByteArray): String {
        val hexArray = "0123456789abcdef".toCharArray()
        val hexChars = CharArray(bytes.size * 2)
        for (j in bytes.indices) {
            val v = bytes[j].toInt() and 0xFF
            hexChars[j * 2] = hexArray[v ushr 4]
            hexChars[j * 2 + 1] = hexArray[v and 0x0F]
        }
        return String(hexChars)
    }
}
