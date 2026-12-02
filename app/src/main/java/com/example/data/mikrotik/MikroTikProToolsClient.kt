package com.example.data.mikrotik

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket

data class UmDiagnosticSnapshot(
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val routerOsVersion: String = "",
    val majorVersion: Int = 6,
    val architecture: String = "",
    val boardName: String = "",
    val freeHddBytes: Long = 0L,
    val totalHddBytes: Long = 0L,
    val packageFound: Boolean = false,
    val packageEnabled: Boolean = false,
    val packageId: String = "",
    val packageVersion: String = "",
    val npkFilesOnRouter: List<Map<String, String>> = emptyList(),
    val serviceOperational: Boolean = false,
    val serviceEnabledFlag: Boolean = false,
    val v7UseProfiles: Boolean = false,
    val umSettings: Map<String, String> = emptyMap(),
    val umRouters: List<Map<String, String>> = emptyList(),
    val radiusEntries: List<Map<String, String>> = emptyList(),
    val radiusIncoming: Map<String, String> = emptyMap(),
    val hotspotProfiles: List<Map<String, String>> = emptyList(),
    val customersOrGroups: List<Map<String, String>> = emptyList(),
    val profiles: List<Map<String, String>> = emptyList(),
    val limitations: List<Map<String, String>> = emptyList(),
    val usersCount: Int = 0,
    val activeSessionsCount: Int = 0,
    val dbInfo: Map<String, String> = emptyMap(),
    val backupFiles: List<Map<String, String>> = emptyList()
)

data class ScriptsSuiteSnapshot(
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val scripts: List<Map<String, String>> = emptyList(),
    val runningJobs: List<Map<String, String>> = emptyList(),
    val schedulers: List<Map<String, String>> = emptyList()
)

data class LiveInterfaceMetric(
    val id: String,
    val name: String,
    val type: String,
    val isRunning: Boolean,
    val isDisabled: Boolean,
    val macAddress: String,
    val mtu: String,
    val rxBytes: Long,
    val txBytes: Long,
    val rxPackets: Long,
    val txPackets: Long,
    val linkDowns: Int,
    val rxBps: Long,
    val txBps: Long,
    val rxPps: Long,
    val txPps: Long,
    val comment: String
)

suspend fun MikroTikApiClient.inspectUserManagerEnvironment(): UmDiagnosticSnapshot = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) {
            return@withContext UmDiagnosticSnapshot(isSuccess = false, errorMessage = login.errorMessage)
        }

        val resMap = executeCommand(inStream, outStream, listOf("/system/resource/print")).results.firstOrNull().orEmpty()
        val versionStr = resMap["version"] ?: ""
        val majorVer = versionStr.trim().substringBefore(".").toIntOrNull() ?: if (versionStr.startsWith("7")) 7 else 6
        val arch = resMap["architecture-name"] ?: resMap["platform"] ?: ""
        val board = resMap["board-name"] ?: resMap["platform"] ?: ""
        val freeHdd = resMap["free-hdd-space"]?.toLongOrNull() ?: 0L
        val totalHdd = resMap["total-hdd-space"]?.toLongOrNull() ?: 0L

        val pkgs = executeCommand(inStream, outStream, listOf("/system/package/print")).results
        val umPkg = pkgs.firstOrNull { (it["name"] ?: "").contains("user-manager", ignoreCase = true) }
        val pkgFound = umPkg != null
        val pkgDisabled = umPkg?.get("disabled") == "true" || umPkg?.get("disabled") == "yes"
        val pkgEnabled = pkgFound && !pkgDisabled

        val files = executeCommand(inStream, outStream, listOf("/file/print")).results
        val npkFiles = files.filter { (it["name"] ?: "").endsWith(".npk", ignoreCase = true) }
        val backupFiles = files.filter {
            val n = it["name"] ?: ""
            n.endsWith(".umb", ignoreCase = true) ||
                n.endsWith(".backup", ignoreCase = true) ||
                n.contains("user-manager", ignoreCase = true)
        }

        val isV7 = majorVer >= 7
        val v7SettingsRes = if (isV7) executeCommand(inStream, outStream, listOf("/user-manager/print")) else MikroTikResponse(false)
        val v6CustRes = if (!isV7) executeCommand(inStream, outStream, listOf("/tool/user-manager/customer/print")) else MikroTikResponse(false)

        val umOperational = if (isV7) v7SettingsRes.isSuccess else v6CustRes.isSuccess
        val v7Settings = v7SettingsRes.results.firstOrNull().orEmpty()
        val v7EnabledFlag = if (isV7) {
            val en = v7Settings["enabled"] ?: "no"
            en == "true" || en == "yes"
        } else {
            v6CustRes.isSuccess
        }

        val customersOrGroups = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/user/group/print")).results
        } else {
            v6CustRes.results
        }

        val routersList = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/router/print")).results
        } else {
            executeCommand(inStream, outStream, listOf("/tool/user-manager/router/print")).results
        }

        val profilesList = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/profile/print")).results
        } else {
            executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/print")).results
        }

        val limsList = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/limitation/print")).results
        } else {
            executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/limitation/print")).results
        }

        val usersCount = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/user/print")).results.size
        } else {
            executeCommand(inStream, outStream, listOf("/tool/user-manager/user/print")).results.size
        }

        val activeSessCount = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/session/print", "?active=true")).results.size
        } else {
            executeCommand(inStream, outStream, listOf("/tool/user-manager/session/print", "?active=true")).results.size
        }

        val dbInfo = if (isV7) {
            executeCommand(inStream, outStream, listOf("/user-manager/database/print")).results.firstOrNull().orEmpty()
        } else {
            executeCommand(inStream, outStream, listOf("/tool/user-manager/database/print")).results.firstOrNull().orEmpty()
        }

        val radiusList = executeCommand(inStream, outStream, listOf("/radius/print")).results
        val radiusIn = executeCommand(inStream, outStream, listOf("/radius/incoming/print")).results.firstOrNull().orEmpty()
        val hsProfs = executeCommand(inStream, outStream, listOf("/ip/hotspot/profile/print")).results

        UmDiagnosticSnapshot(
            isSuccess = true,
            routerOsVersion = versionStr,
            majorVersion = majorVer,
            architecture = arch,
            boardName = board,
            freeHddBytes = freeHdd,
            totalHddBytes = totalHdd,
            packageFound = pkgFound,
            packageEnabled = pkgEnabled,
            packageId = umPkg?.get(".id") ?: "",
            packageVersion = umPkg?.get("version") ?: versionStr,
            npkFilesOnRouter = npkFiles,
            serviceOperational = umOperational,
            serviceEnabledFlag = v7EnabledFlag,
            v7UseProfiles = v7Settings["use-profiles"] == "true" || v7Settings["use-profiles"] == "yes",
            umSettings = v7Settings,
            umRouters = routersList,
            radiusEntries = radiusList,
            radiusIncoming = radiusIn,
            hotspotProfiles = hsProfs,
            customersOrGroups = customersOrGroups,
            profiles = profilesList,
            limitations = limsList,
            usersCount = usersCount,
            activeSessionsCount = activeSessCount,
            dbInfo = dbInfo,
            backupFiles = backupFiles
        )
    } catch (e: Exception) {
        UmDiagnosticSnapshot(isSuccess = false, errorMessage = e.localizedMessage ?: "تعذر فحص اليوزرمانجر")
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.autoConfigureUserManagerFull(
    sharedSecret: String = "abotalal123",
    routerEntryName: String = "ABOTALAL_LOCAL_NAS",
    enablePppRadius: Boolean = true,
    databasePath: String = ""
): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val resMap = executeCommand(inStream, outStream, listOf("/system/resource/print")).results.firstOrNull().orEmpty()
        val versionStr = resMap["version"] ?: ""
        val majorVer = versionStr.trim().substringBefore(".").toIntOrNull() ?: if (versionStr.startsWith("7")) 7 else 6
        val isV7 = majorVer >= 7
        val secret = sharedSecret.trim().ifBlank { "abotalal123" }
        val rName = routerEntryName.trim().ifBlank { "ABOTALAL_LOCAL_NAS" }

        // 1. Check & enable package if present & disabled
        val pkgs = executeCommand(inStream, outStream, listOf("/system/package/print")).results
        val umPkg = pkgs.firstOrNull { (it["name"] ?: "").contains("user-manager", ignoreCase = true) }
        if (umPkg != null && (umPkg["disabled"] == "true" || umPkg["disabled"] == "yes")) {
            umPkg[".id"]?.let { pid ->
                executeCommand(inStream, outStream, listOf("/system/package/enable", "=.id=$pid"))
            }
            return@withContext MikroTikResponse(
                isSuccess = false,
                errorMessage = "تم تفعيل حزمة user-manager ولكن يلزم إعادة تشغيل الراوتر أولاً لإكمال الإعداد."
            )
        }

        val stepsLog = mutableListOf<String>()
        if (isV7) {
            val umRes = executeCommand(inStream, outStream, listOf("/user-manager/print"))
            if (!umRes.isSuccess) {
                return@withContext MikroTikResponse(
                    isSuccess = false,
                    errorMessage = "حزمة user-manager غير مثبتة في النظام (v7). قم بتحميلها من تبويب التثبيت أولاً."
                )
            }
            if (databasePath.isNotBlank()) {
                executeCommand(inStream, outStream, listOf("/user-manager/database/set", "=db-path=${databasePath.trim()}"))
            }
            val enRes = executeCommand(inStream, outStream, listOf("/user-manager/set", "=enabled=yes", "=use-profiles=yes"))
            if (enRes.isSuccess) stepsLog.add("تفعيل خدمة اليوزرمانجر v7")

            // Ensure UM router 127.0.0.1
            val existingUmRouters = executeCommand(inStream, outStream, listOf("/user-manager/router/print")).results
            val localUmRouter = existingUmRouters.firstOrNull { (it["address"] ?: "") == "127.0.0.1" }
            if (localUmRouter != null) {
                executeCommand(
                    inStream,
                    outStream,
                    listOf(
                        "/user-manager/router/set",
                        "=.id=${localUmRouter[".id"]}",
                        "=shared-secret=$secret",
                        "=disabled=no"
                    )
                )
                stepsLog.add("تحديث راوتر UM (127.0.0.1)")
            } else {
                executeCommand(
                    inStream,
                    outStream,
                    listOf(
                        "/user-manager/router/add",
                        "=name=$rName",
                        "=address=127.0.0.1",
                        "=shared-secret=$secret",
                        "=coa-port=3799"
                    )
                )
                stepsLog.add("إضافة راوتر UM محلي")
            }
        } else {
            val custRes = executeCommand(inStream, outStream, listOf("/tool/user-manager/customer/print"))
            if (!custRes.isSuccess) {
                return@withContext MikroTikResponse(
                    isSuccess = false,
                    errorMessage = "حزمة user-manager غير مثبتة أو معطلة في النظام (v6)."
                )
            }
            val customerLogin = custRes.results.firstOrNull()?.get("login")
                ?: custRes.results.firstOrNull()?.get("username")
                ?: run {
                    executeCommand(
                        inStream,
                        outStream,
                        listOf("/tool/user-manager/customer/add", "=login=admin", "=password=$secret", "=permissions=owner")
                    )
                    "admin"
                }

            val existingV6Routers = executeCommand(inStream, outStream, listOf("/tool/user-manager/router/print")).results
            val localV6 = existingV6Routers.firstOrNull { (it["ip-address"] ?: "") == "127.0.0.1" }
            if (localV6 != null) {
                executeCommand(
                    inStream,
                    outStream,
                    listOf(
                        "/tool/user-manager/router/set",
                        "=.id=${localV6[".id"]}",
                        "=shared-secret=$secret",
                        "=coa-port=3799",
                        "=use-coa=yes",
                        "=disabled=no"
                    )
                )
                stepsLog.add("تحديث راوتر UM v6 (127.0.0.1)")
            } else {
                executeCommand(
                    inStream,
                    outStream,
                    listOf(
                        "/tool/user-manager/router/add",
                        "=customer=$customerLogin",
                        "=name=$rName",
                        "=ip-address=127.0.0.1",
                        "=shared-secret=$secret",
                        "=use-coa=yes",
                        "=coa-port=3799"
                    )
                )
                stepsLog.add("إضافة راوتر UM v6")
            }
        }

        // Configure /radius client
        val radServices = if (enablePppRadius) "hotspot,ppp,login" else "hotspot,login"
        val existingRad = executeCommand(inStream, outStream, listOf("/radius/print")).results
        val localRad = existingRad.firstOrNull { (it["address"] ?: "") == "127.0.0.1" }
        if (localRad != null) {
            executeCommand(
                inStream,
                outStream,
                listOf(
                    "/radius/set",
                    "=.id=${localRad[".id"]}",
                    "=service=$radServices",
                    "=secret=$secret",
                    "=disabled=no"
                )
            )
            stepsLog.add("تحديث خادم RADIUS")
        } else {
            executeCommand(
                inStream,
                outStream,
                listOf(
                    "/radius/add",
                    "=service=$radServices",
                    "=address=127.0.0.1",
                    "=secret=$secret",
                    "=comment=ABOTALAL_UM_RADIUS"
                )
            )
            stepsLog.add("إضافة خادم RADIUS")
        }
        executeCommand(inStream, outStream, listOf("/radius/incoming/set", "=accept=yes", "=port=3799"))
        stepsLog.add("تفعيل RADIUS CoA (3799)")

        // Enable use-radius on Hotspot server profiles
        val hsProfs = executeCommand(inStream, outStream, listOf("/ip/hotspot/profile/print")).results
        for (hp in hsProfs) {
            val hid = hp[".id"] ?: continue
            executeCommand(inStream, outStream, listOf("/ip/hotspot/profile/set", "=.id=$hid", "=use-radius=yes"))
        }
        if (hsProfs.isNotEmpty()) stepsLog.add("ربط بروفايلات الهوتسبوت بالراديوس")

        if (enablePppRadius) {
            executeCommand(inStream, outStream, listOf("/ppp/aaa/set", "=use-radius=yes", "=accounting=yes"))
        }

        MikroTikResponse(
            isSuccess = true,
            results = listOf(mapOf("summary" to stepsLog.joinToString(" • ")))
        )
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage ?: "فشل الإعداد التلقائي")
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.fetchScriptsAndSchedulers(): ScriptsSuiteSnapshot = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext ScriptsSuiteSnapshot(isSuccess = false, errorMessage = login.errorMessage)

        val scripts = executeCommand(inStream, outStream, listOf("/system/script/print")).results
        val jobs = executeCommand(inStream, outStream, listOf("/system/script/job/print")).results
        val schedulers = executeCommand(inStream, outStream, listOf("/system/scheduler/print")).results

        ScriptsSuiteSnapshot(
            isSuccess = true,
            scripts = scripts,
            runningJobs = jobs,
            schedulers = schedulers
        )
    } catch (e: Exception) {
        ScriptsSuiteSnapshot(isSuccess = false, errorMessage = e.localizedMessage ?: "تعذر جلب السكربتات")
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.saveOrUpdateRouterScript(
    existingId: String?,
    name: String,
    source: String,
    policy: String,
    comment: String,
    dontRequirePermissions: Boolean = false
): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val cleanName = name.trim()
        val cleanPolicy = policy.trim().ifBlank { "read,write,policy,test" }
        val words = if (existingId.isNullOrBlank()) {
            mutableListOf("/system/script/add", "=name=$cleanName", "=source=$source", "=policy=$cleanPolicy")
        } else {
            mutableListOf("/system/script/set", "=.id=$existingId", "=name=$cleanName", "=source=$source", "=policy=$cleanPolicy")
        }
        if (comment.isNotBlank()) words.add("=comment=${comment.trim()}")
        if (dontRequirePermissions) words.add("=dont-require-permissions=yes")
        executeCommand(inStream, outStream, words)
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.runRouterScriptSafe(scriptIdOrName: String): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val r1 = executeCommand(inStream, outStream, listOf("/system/script/run", "=.id=$scriptIdOrName"))
        if (r1.isSuccess) return@withContext r1
        executeCommand(inStream, outStream, listOf("/system/script/run", "=number=$scriptIdOrName"))
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.fetchInterfacesWithLiveRates(includeLiveMonitor: Boolean = true): Pair<List<LiveInterfaceMetric>, String?> = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext emptyList<LiveInterfaceMetric>() to (login.errorMessage ?: "فشل تسجيل الدخول")

        val ifRes = executeCommand(inStream, outStream, listOf("/interface/print"))
        if (!ifRes.isSuccess) {
            return@withContext emptyList<LiveInterfaceMetric>() to (ifRes.errorMessage ?: "تعذر قراءة المنافذ")
        }

        val metrics = ifRes.results.map { row ->
            val id = row[".id"] ?: ""
            val name = row["name"] ?: "-"
            val disabled = row["disabled"] == "true" || row["disabled"] == "yes"
            val running = row["running"] == "true" || row["running"] == "yes"
            var rxBps = 0L
            var txBps = 0L
            var rxPps = 0L
            var txPps = 0L
            if (includeLiveMonitor && running && !disabled && name.isNotBlank()) {
                val mon = executeCommand(inStream, outStream, listOf("/interface/monitor-traffic", "=interface=$name", "=once="))
                val m = mon.results.firstOrNull()
                if (m != null) {
                    rxBps = m["rx-bits-per-second"]?.toLongOrNull() ?: 0L
                    txBps = m["tx-bits-per-second"]?.toLongOrNull() ?: 0L
                    rxPps = m["rx-packets-per-second"]?.toLongOrNull() ?: 0L
                    txPps = m["tx-packets-per-second"]?.toLongOrNull() ?: 0L
                }
            }
            LiveInterfaceMetric(
                id = id,
                name = name,
                type = row["type"] ?: "ether",
                isRunning = running,
                isDisabled = disabled,
                macAddress = row["mac-address"] ?: "",
                mtu = row["mtu"] ?: "1500",
                rxBytes = row["rx-byte"]?.toLongOrNull() ?: 0L,
                txBytes = row["tx-byte"]?.toLongOrNull() ?: 0L,
                rxPackets = row["rx-packet"]?.toLongOrNull() ?: 0L,
                txPackets = row["tx-packet"]?.toLongOrNull() ?: 0L,
                linkDowns = row["link-downs"]?.toIntOrNull() ?: 0,
                rxBps = rxBps,
                txBps = txBps,
                rxPps = rxPps,
                txPps = txPps,
                comment = row["comment"] ?: ""
            )
        }
        metrics to null
    } catch (e: Exception) {
        emptyList<LiveInterfaceMetric>() to (e.localizedMessage ?: "تعذر الاتصال بالراوتر")
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.runRouterBandwidthTest(
    targetAddress: String,
    direction: String = "both",
    protocol: String = "tcp",
    durationSec: Int = 5,
    btestUser: String = "",
    btestPass: String = ""
): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        socket.soTimeout = ((durationSec + 10) * 1000).coerceAtLeast(15000)
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val words = mutableListOf(
            "/tool/bandwidth-test",
            "=address=${targetAddress.trim()}",
            "=direction=$direction",
            "=protocol=$protocol",
            "=duration=${durationSec.coerceIn(2, 20)}s"
        )
        if (btestUser.isNotBlank()) words.add("=user=${btestUser.trim()}")
        if (btestPass.isNotBlank()) words.add("=password=${btestPass.trim()}")

        executeCommand(inStream, outStream, words)
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage ?: "فشل اختبار النطاق")
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}
