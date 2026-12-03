package com.example.data.mikrotik

import android.util.Log
import com.example.ui.utils.ArabicLogTranslator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.Socket
import java.util.Locale

data class UserManagerProfileRequest(
    val name: String,
    val nameForUsers: String = "",
    val validity: String = "30d",
    val price: String = "0",
    val startsWhen: String = "first-auth", // "first-auth" | "assigned"
    val sharedUsers: Int = 1,
    val rateLimitRx: String = "",
    val rateLimitTx: String = "",
    val rateLimitMinRx: String = "",
    val rateLimitMinTx: String = "",
    val rateLimitBurstRx: String = "",
    val rateLimitBurstTx: String = "",
    val rateLimitPriority: String = "",
    val downloadLimit: String = "",
    val uploadLimit: String = "",
    val transferLimit: String = "",
    val uptimeLimit: String = ""
)

data class UserManagerSyncBundle(
    val isSuccess: Boolean,
    val isRouterOsV7: Boolean = false,
    val isPackageAvailable: Boolean = true,
    val users: List<Map<String, String>> = emptyList(),
    val profiles: List<Map<String, String>> = emptyList(),
    val errorMessage: String? = null
)

internal enum class UmEngineMode {
    V6_LEGACY,
    V7_MODERN,
    UNAVAILABLE
}

internal data class UmEngineDetection(
    val mode: UmEngineMode,
    val majorVersion: Int,
    val rawVersion: String,
    val v6ProfilesRes: MikroTikResponse = MikroTikResponse(false),
    val v7ProfilesRes: MikroTikResponse = MikroTikResponse(false),
    val errorReason: String? = null
)

internal fun MikroTikApiClient.detectUmEngine(
    inStream: InputStream,
    outStream: OutputStream
): UmEngineDetection {
    val resMap = executeCommand(inStream, outStream, listOf("/system/resource/print")).results.firstOrNull().orEmpty()
    val rawVer = resMap["version"] ?: ""
    val major = rawVer.trim().substringBefore(".").toIntOrNull()
        ?: if (rawVer.trim().startsWith("7")) 7 else 6

    if (major >= 7) {
        val v7Prof = executeCommand(inStream, outStream, listOf("/user-manager/profile/print"))
        if (v7Prof.isSuccess) {
            return UmEngineDetection(UmEngineMode.V7_MODERN, major, rawVer, v7ProfilesRes = v7Prof)
        }
        val v7Settings = executeCommand(inStream, outStream, listOf("/user-manager/print"))
        if (v7Settings.isSuccess) {
            return UmEngineDetection(UmEngineMode.V7_MODERN, major, rawVer, v7ProfilesRes = v7Prof)
        }
        val v7Users = executeCommand(inStream, outStream, listOf("/user-manager/user/print"))
        if (v7Users.isSuccess) {
            return UmEngineDetection(UmEngineMode.V7_MODERN, major, rawVer, v7ProfilesRes = v7Prof)
        }
        val v6Fallback = executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/print"))
        if (v6Fallback.isSuccess) {
            return UmEngineDetection(UmEngineMode.V6_LEGACY, major, rawVer, v6ProfilesRes = v6Fallback)
        }
    } else {
        val v6Prof = executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/print"))
        if (v6Prof.isSuccess) {
            return UmEngineDetection(UmEngineMode.V6_LEGACY, major, rawVer, v6ProfilesRes = v6Prof)
        }
        val v6Users = executeCommand(inStream, outStream, listOf("/tool/user-manager/user/print"))
        if (v6Users.isSuccess) {
            return UmEngineDetection(UmEngineMode.V6_LEGACY, major, rawVer, v6ProfilesRes = v6Prof)
        }
        val v7Fallback = executeCommand(inStream, outStream, listOf("/user-manager/profile/print"))
        if (v7Fallback.isSuccess) {
            return UmEngineDetection(UmEngineMode.V7_MODERN, major, rawVer, v7ProfilesRes = v7Fallback)
        }
    }

    // Check package state to produce accurate diagnostic message
    val pkgs = executeCommand(inStream, outStream, listOf("/system/package/print")).results
    val umPkg = pkgs.firstOrNull { (it["name"] ?: "").contains("user-manager", ignoreCase = true) }
    val err = when {
        umPkg == null -> "حزمة User Manager غير مثبتة على راوتر MikroTik (الإصدار ${rawVer.ifBlank { major.toString() }}) — يمكنك تثبيتها من قسم الأدوات"
        umPkg["disabled"] == "true" || umPkg["disabled"] == "yes" ->
            "حزمة User Manager موجودة ولكنها معطلة — قم بتفعيلها وإعادة تشغيل الراوتر"
        else -> "تعذر الوصول إلى قائمة User Manager — تحقق من صلاحيات المستخدم في الراوتر"
    }
    return UmEngineDetection(
        mode = UmEngineMode.UNAVAILABLE,
        majorVersion = major,
        rawVersion = rawVer,
        errorReason = err
    )
}

internal fun MikroTikApiClient.resolveV6CustomerCompat(
    inStream: InputStream,
    outStream: OutputStream
): String {
    val custRes = executeCommand(inStream, outStream, listOf("/tool/user-manager/customer/print"))
    val matched = custRes.results.firstOrNull { row ->
        val loginName = row["login"] ?: row["username"] ?: ""
        loginName.equals(username, ignoreCase = true)
    } ?: custRes.results.firstOrNull()
    val found = matched?.get("login")?.takeIf { it.isNotBlank() }
        ?: matched?.get("username")?.takeIf { it.isNotBlank() }
    if (!found.isNullOrBlank()) return found

    // Try ensuring default customer exists on v6 if customer table is empty
    val fallbackLogin = username.ifBlank { "admin" }
    executeCommand(
        inStream,
        outStream,
        listOf(
            "/tool/user-manager/customer/add",
            "=login=$fallbackLogin",
            "=password=$password",
            "=permissions=owner"
        )
    )
    return fallbackLogin
}

private fun formatRateDisplay(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank() || clean == "0" || clean == "unlimited") return ""
    val num = clean.toLongOrNull() ?: return clean
    return when {
        num >= 1_000_000_000L && num % 1_000_000_000L == 0L -> "${num / 1_000_000_000L}G"
        num >= 1_000_000L && num % 1_000_000L == 0L -> "${num / 1_000_000L}M"
        num >= 1_000L && num % 1_000L == 0L -> "${num / 1_000L}k"
        num >= 1_048_576L && num % 1_048_576L == 0L -> "${num / 1_048_576L}M"
        num >= 1024L && num % 1024L == 0L -> "${num / 1024L}k"
        num >= 1_000_000L -> String.format(Locale.US, "%.1fM", num / 1_000_000.0)
        num >= 1_000L -> "${num / 1000L}k"
        else -> clean
    }
}

private fun formatQuotaDisplay(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank() || clean == "0" || clean == "unlimited") return ""
    val num = clean.toLongOrNull() ?: return clean
    return when {
        num >= 1024L * 1024L * 1024L -> {
            val gb = num / (1024.0 * 1024.0 * 1024.0)
            if (gb % 1.0 == 0.0) "${gb.toInt()}G" else String.format(Locale.US, "%.1fG", gb)
        }
        num >= 1024L * 1024L -> {
            val mb = num / (1024.0 * 1024.0)
            if (mb % 1.0 == 0.0) "${mb.toInt()}M" else String.format(Locale.US, "%.1fM", mb)
        }
        num >= 1024L -> "${num / 1024L}k"
        else -> "${num}B"
    }
}

private fun parseRateToBpsString(raw: String): String? {
    val clean = raw.trim().lowercase(Locale.US)
    if (clean.isBlank() || clean == "0") return null
    clean.toLongOrNull()?.let { return it.toString() }
    val match = Regex("""^(\d+(?:\.\d+)?)\s*([kmg])?(?:bps|b)?$""").find(clean) ?: return null
    val num = match.groupValues[1].toDoubleOrNull() ?: return null
    val mult = when (match.groupValues[2]) {
        "g" -> 1_000_000_000.0
        "m" -> 1_000_000.0
        "k" -> 1_000.0
        else -> 1.0
    }
    return (num * mult).toLong().coerceAtLeast(1L).toString()
}

private fun parseQuotaToBytesString(raw: String): String? {
    val clean = raw.trim().lowercase(Locale.US)
    if (clean.isBlank() || clean == "0") return null
    clean.toLongOrNull()?.let { return it.toString() }
    val match = Regex("""^(\d+(?:\.\d+)?)\s*(gb|gib|g|mb|mib|m|kb|kib|k|b)?$""").find(clean) ?: return null
    val num = match.groupValues[1].toDoubleOrNull() ?: return null
    val unit = match.groupValues[2]
    val mult = when {
        unit.startsWith("g") -> 1024.0 * 1024.0 * 1024.0
        unit.startsWith("m") -> 1024.0 * 1024.0
        unit.startsWith("k") -> 1024.0
        else -> 1.0
    }
    return (num * mult).toLong().coerceAtLeast(1L).toString()
}

private fun formatUmBytesCounter(raw: String?, client: MikroTikApiClient): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank() || clean == "0") return "0 MB"
    val parsed = client.parseMikrotikBytes(clean)
    return if (parsed != null) client.formatBytesQuick(parsed) else clean
}

suspend fun MikroTikApiClient.fetchUserManagerSyncBundle(): UserManagerSyncBundle = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) {
            return@withContext UserManagerSyncBundle(
                isSuccess = false,
                errorMessage = login.errorMessage ?: "فشل تسجيل الدخول للراوتر"
            )
        }

        val engine = detectUmEngine(inStream, outStream)
        if (engine.mode == UmEngineMode.UNAVAILABLE) {
            return@withContext UserManagerSyncBundle(
                isSuccess = false,
                isRouterOsV7 = engine.majorVersion >= 7,
                isPackageAvailable = false,
                errorMessage = engine.errorReason
            )
        }

        if (engine.mode == UmEngineMode.V6_LEGACY) {
            val usersRes = executeCommand(inStream, outStream, listOf("/tool/user-manager/user/print"))
            val profilesRaw = if (engine.v6ProfilesRes.isSuccess) {
                engine.v6ProfilesRes.results
            } else {
                executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/print")).results
            }
            val limsRaw = executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/limitation/print")).results
            val profLimsRaw = executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/profile-limitation/print")).results

            val limByKey = mutableMapOf<String, Map<String, String>>()
            for (l in limsRaw) {
                l["name"]?.trim()?.takeIf { it.isNotBlank() }?.let { limByKey[it] = l }
                l[".id"]?.trim()?.takeIf { it.isNotBlank() }?.let { limByKey[it] = l }
            }

            val limsForProfile = mutableMapOf<String, MutableList<Map<String, String>>>()
            for (pl in profLimsRaw) {
                val pKey = pl["profile"]?.trim().orEmpty()
                val lKey = pl["limitation"]?.trim().orEmpty()
                val lim = limByKey[lKey] ?: continue
                if (pKey.isNotBlank()) {
                    limsForProfile.getOrPut(pKey) { mutableListOf() }.add(lim)
                }
            }

            val enrichedProfiles = profilesRaw.map { p ->
                val out = p.toMutableMap()
                val pName = p["name"]?.trim().orEmpty()
                val pId = p[".id"]?.trim().orEmpty()
                val matchedLim = limsForProfile[pName]?.firstOrNull()
                    ?: limsForProfile[pId]?.firstOrNull()
                    ?: limByKey[pName]
                    ?: limByKey["Lim_$pName"]
                if (matchedLim != null) {
                    out["limitation-name"] = matchedLim["name"] ?: ""
                    out["rate-limit-rx"] = formatRateDisplay(matchedLim["rate-limit-rx"])
                    out["rate-limit-tx"] = formatRateDisplay(matchedLim["rate-limit-tx"])
                    out["rate-limit-min-rx"] = formatRateDisplay(matchedLim["rate-limit-min-rx"])
                    out["rate-limit-min-tx"] = formatRateDisplay(matchedLim["rate-limit-min-tx"])
                    out["rate-limit-burst-rx"] = formatRateDisplay(matchedLim["rate-limit-burst-rx"])
                    out["rate-limit-burst-tx"] = formatRateDisplay(matchedLim["rate-limit-burst-tx"])
                    out["rate-limit-priority"] = matchedLim["rate-limit-priority"] ?: ""
                    out["download-limit"] = formatQuotaDisplay(matchedLim["download-limit"])
                    out["upload-limit"] = formatQuotaDisplay(matchedLim["upload-limit"])
                    out["transfer-limit"] = formatQuotaDisplay(matchedLim["transfer-limit"])
                    out["uptime-limit"] = matchedLim["uptime-limit"] ?: ""
                }
                val startsAt = p["starts-at"] ?: p["starts-when"] ?: "logon"
                out["starts-when"] = if (startsAt.equals("immediately", true) || startsAt.equals("assigned", true)) {
                    "assigned"
                } else {
                    "first-auth"
                }
                val rawShared = p["override-shared-users"] ?: p["shared-users"] ?: "1"
                out["shared-users"] = when (rawShared.lowercase(Locale.US)) {
                    "", "off", "disabled" -> "1"
                    "unlimited" -> "99"
                    else -> rawShared.toIntOrNull()?.coerceAtLeast(1)?.toString() ?: "1"
                }
                out["customer"] = p["owner"] ?: p["customer"] ?: ""
                out
            }

            val enrichedUsers = usersRes.results.map { row ->
                val out = row.toMutableMap()
                val uName = (row["username"] ?: row["name"] ?: "").trim()
                out["username"] = uName
                out["name"] = uName
                val prof = (row["actual-profile"]?.takeIf { it.isNotBlank() }
                    ?: row["profile"]?.takeIf { it.isNotBlank() }
                    ?: "default").trim()
                out["actual-profile"] = prof
                out["download-used"] = formatUmBytesCounter(row["download-used"] ?: row["bytes-out"], this@fetchUserManagerSyncBundle)
                out["upload-used"] = formatUmBytesCounter(row["upload-used"] ?: row["bytes-in"], this@fetchUserManagerSyncBundle)
                val upUsed = row["uptime-used"]?.takeIf { it.isNotBlank() }
                    ?: row["uptime"]?.takeIf { it.isNotBlank() }
                    ?: "0s"
                out["uptime-used"] = upUsed
                out["uptime"] = upUsed
                out
            }

            return@withContext UserManagerSyncBundle(
                isSuccess = true,
                isRouterOsV7 = false,
                isPackageAvailable = true,
                users = enrichedUsers,
                profiles = enrichedProfiles
            )
        } else {
            // RouterOS v7
            val usersRaw = executeCommand(inStream, outStream, listOf("/user-manager/user/print")).results
            val userProfilesRaw = executeCommand(inStream, outStream, listOf("/user-manager/user-profile/print")).results
            val sessionsRaw = executeCommand(inStream, outStream, listOf("/user-manager/session/print")).results
            val profilesRaw = if (engine.v7ProfilesRes.isSuccess) {
                engine.v7ProfilesRes.results
            } else {
                executeCommand(inStream, outStream, listOf("/user-manager/profile/print")).results
            }
            val limsRaw = executeCommand(inStream, outStream, listOf("/user-manager/limitation/print")).results
            val profLimsRaw = executeCommand(inStream, outStream, listOf("/user-manager/profile-limitation/print")).results
            val groupsRaw = executeCommand(inStream, outStream, listOf("/user-manager/user/group/print")).results

            val limByKey = mutableMapOf<String, Map<String, String>>()
            for (l in limsRaw) {
                l["name"]?.trim()?.takeIf { it.isNotBlank() }?.let { limByKey[it] = l }
                l[".id"]?.trim()?.takeIf { it.isNotBlank() }?.let { limByKey[it] = l }
            }
            val limsForProfile = mutableMapOf<String, MutableList<Map<String, String>>>()
            for (pl in profLimsRaw) {
                val pKey = pl["profile"]?.trim().orEmpty()
                val lKey = pl["limitation"]?.trim().orEmpty()
                val lim = limByKey[lKey] ?: continue
                if (pKey.isNotBlank()) {
                    limsForProfile.getOrPut(pKey) { mutableListOf() }.add(lim)
                }
            }
            val groupSharedMap = mutableMapOf<String, Int>()
            for (g in groupsRaw) {
                val gName = g["name"]?.trim().orEmpty()
                val gShared = g["shared-users"]?.toIntOrNull() ?: 1
                if (gName.isNotBlank()) groupSharedMap[gName] = gShared
            }

            val enrichedProfiles = profilesRaw.map { p ->
                val out = p.toMutableMap()
                val pName = p["name"]?.trim().orEmpty()
                val pId = p[".id"]?.trim().orEmpty()
                val matchedLim = limsForProfile[pName]?.firstOrNull()
                    ?: limsForProfile[pId]?.firstOrNull()
                    ?: limByKey[pName]
                    ?: limByKey["Lim_$pName"]
                if (matchedLim != null) {
                    out["limitation-name"] = matchedLim["name"] ?: ""
                    out["rate-limit-rx"] = formatRateDisplay(matchedLim["rate-limit-rx"])
                    out["rate-limit-tx"] = formatRateDisplay(matchedLim["rate-limit-tx"])
                    out["rate-limit-min-rx"] = formatRateDisplay(matchedLim["rate-limit-min-rx"])
                    out["rate-limit-min-tx"] = formatRateDisplay(matchedLim["rate-limit-min-tx"])
                    out["rate-limit-burst-rx"] = formatRateDisplay(matchedLim["rate-limit-burst-rx"])
                    out["rate-limit-burst-tx"] = formatRateDisplay(matchedLim["rate-limit-burst-tx"])
                    out["rate-limit-priority"] = matchedLim["rate-limit-priority"] ?: ""
                    out["download-limit"] = formatQuotaDisplay(matchedLim["download-limit"])
                    out["upload-limit"] = formatQuotaDisplay(matchedLim["upload-limit"])
                    out["transfer-limit"] = formatQuotaDisplay(matchedLim["transfer-limit"])
                    out["uptime-limit"] = matchedLim["uptime-limit"] ?: ""
                }
                val rawStarts = p["starts-when"] ?: "first-auth"
                out["starts-when"] = if (rawStarts.equals("assigned", true)) "assigned" else "first-auth"
                val rawShared = p["override-shared-users"] ?: "off"
                out["shared-users"] = when (rawShared.lowercase(Locale.US)) {
                    "", "off", "disabled" -> (groupSharedMap[pName] ?: 1).toString()
                    "unlimited" -> "99"
                    else -> rawShared.toIntOrNull()?.coerceAtLeast(1)?.toString() ?: "1"
                }
                out
            }.toMutableList()

            // Include user-groups if profiles list is empty (e.g. use-profiles=no mode on v7)
            val existingProfileNames = enrichedProfiles.mapNotNull { it["name"]?.lowercase(Locale.US) }.toSet()
            if (enrichedProfiles.isEmpty()) {
                for (g in groupsRaw) {
                    val gName = g["name"]?.trim().orEmpty()
                    if (gName.isNotBlank() && !existingProfileNames.contains(gName.lowercase(Locale.US))) {
                        enrichedProfiles.add(
                            mutableMapOf(
                                ".id" to (g[".id"] ?: ""),
                                "name" to gName,
                                "name-for-users" to gName,
                                "price" to "0",
                                "validity" to "مفتوح (مجموعة)",
                                "starts-when" to "first-auth",
                                "shared-users" to (g["shared-users"] ?: "1")
                            )
                        )
                    }
                }
            }

            // Enrich v7 users with user-profile & session usage
            val activeProfileByUser = mutableMapOf<String, String>()
            val timeLeftByUser = mutableMapOf<String, String>()
            for (up in userProfilesRaw) {
                val u = up["user"]?.trim() ?: continue
                val p = up["profile"]?.trim() ?: continue
                val st = up["state"]?.trim() ?: ""
                val endTime = up["end-time"]?.trim() ?: ""
                val priorityState = st == "running-active" || st == "running"
                if (priorityState || (!activeProfileByUser.containsKey(u) && st != "used") || !activeProfileByUser.containsKey(u)) {
                    activeProfileByUser[u] = p
                    timeLeftByUser[u] = when {
                        endTime.isNotBlank() && endTime != "1970-01-01 00:00:00" -> endTime
                        st == "waiting" -> "جديد (لم يبدأ)"
                        st == "running-active" -> "نشط الآن"
                        st == "used" -> "منتهي"
                        else -> st
                    }
                }
            }

            val downByUser = mutableMapOf<String, Long>()
            val upByUser = mutableMapOf<String, Long>()
            val uptimeSecByUser = mutableMapOf<String, Long>()
            for (s in sessionsRaw) {
                val u = (s["user"] ?: s["username"] ?: "").trim()
                if (u.isBlank()) continue
                downByUser[u] = (downByUser[u] ?: 0L) + (parseMikrotikBytes(s["download"]) ?: 0L)
                upByUser[u] = (upByUser[u] ?: 0L) + (parseMikrotikBytes(s["upload"]) ?: 0L)
                uptimeSecByUser[u] = (uptimeSecByUser[u] ?: 0L) + (parseMikrotikDurationToSeconds(s["uptime"]) ?: 0L)
            }

            val enrichedUsers = usersRaw.map { row ->
                val uName = (row["name"] ?: row["username"] ?: "").trim()
                val enriched = row.toMutableMap()
                enriched["username"] = uName
                enriched["name"] = uName
                val resolvedProf = activeProfileByUser[uName]?.takeIf { it.isNotBlank() }
                    ?: row["group"]?.takeIf { it.isNotBlank() }
                    ?: "default"
                enriched["actual-profile"] = resolvedProf
                val d = downByUser[uName] ?: 0L
                val u = upByUser[uName] ?: 0L
                val sec = uptimeSecByUser[uName] ?: 0L
                enriched["download-used"] = formatBytesQuick(d)
                enriched["upload-used"] = formatBytesQuick(u)
                val upFormatted = if (sec > 0L) formatDurationSeconds(sec) else (row["uptime"] ?: "0s")
                enriched["uptime-used"] = upFormatted
                enriched["uptime"] = upFormatted
                if (enriched["time-left"].isNullOrBlank()) {
                    enriched["time-left"] = timeLeftByUser[uName] ?: ""
                }
                enriched
            }

            return@withContext UserManagerSyncBundle(
                isSuccess = true,
                isRouterOsV7 = true,
                isPackageAvailable = true,
                users = enrichedUsers,
                profiles = enrichedProfiles
            )
        }
    } catch (e: Exception) {
        Log.e("MikroTikUmCompat", "fetchUserManagerSyncBundle error", e)
        UserManagerSyncBundle(
            isSuccess = false,
            errorMessage = ArabicLogTranslator.translateAppErrorToArabic(e.localizedMessage ?: "تعذر الاتصال بالراوتر")
        )
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

private fun formatDurationSeconds(totalSec: Long): String {
    if (totalSec <= 0L) return "0s"
    val d = totalSec / 86400
    val h = (totalSec % 86400) / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return buildString {
        if (d > 0) append("${d}d")
        if (h > 0) append("${h}h")
        if (m > 0) append("${m}m")
        if (s > 0 || isEmpty()) append("${s}s")
    }
}

suspend fun MikroTikApiClient.saveOrUpdateUserManagerProfileFull(
    request: UserManagerProfileRequest,
    oldName: String? = null
): MikroTikResponse = withContext(Dispatchers.IO) {
    val cleanName = request.name.trim()
    if (cleanName.isBlank()) {
        return@withContext MikroTikResponse(isSuccess = false, errorMessage = "اسم الباقة مطلوب")
    }
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val engine = detectUmEngine(inStream, outStream)
        if (engine.mode == UmEngineMode.UNAVAILABLE) {
            return@withContext MikroTikResponse(isSuccess = false, errorMessage = engine.errorReason)
        }

        val isV7 = engine.mode == UmEngineMode.V7_MODERN
        val cleanDisplayName = request.nameForUsers.trim().ifBlank { cleanName }
        val cleanValidity = request.validity.trim().ifBlank { "unlimited" }
        val cleanPrice = request.price.trim().ifBlank { "0" }
        val sharedVal = if (request.sharedUsers <= 0) "unlimited" else if (request.sharedUsers == 1) "1" else request.sharedUsers.toString()

        if (!isV7) {
            // RouterOS v6 Profile + Limitation + Profile-Limitation
            val owner = resolveV6CustomerCompat(inStream, outStream)
            val startsAtV6 = if (request.startsWhen == "assigned" || request.startsWhen == "immediately") {
                "immediately"
            } else {
                "logon"
            }
            val lookupName = (oldName?.trim()?.takeIf { it.isNotBlank() } ?: cleanName)
            val existing = executeCommand(inStream, outStream, listOf("/tool/user-manager/profile/print", "?name=$lookupName")).results.firstOrNull()
            val existingId = existing?.get(".id")

            val profileRes = if (existingId.isNullOrBlank()) {
                val words = mutableListOf(
                    "/tool/user-manager/profile/add",
                    "=owner=$owner",
                    "=name=$cleanName",
                    "=name-for-users=$cleanDisplayName",
                    "=validity=$cleanValidity",
                    "=price=$cleanPrice",
                    "=starts-at=$startsAtV6",
                    "=override-shared-users=$sharedVal"
                )
                var r = executeCommand(inStream, outStream, words)
                if (!r.isSuccess) {
                    // Some v6 builds only accept "off" or "unlimited" on override-shared-users
                    val fallbackShared = if (request.sharedUsers <= 1) "off" else "unlimited"
                    r = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/tool/user-manager/profile/add",
                            "=owner=$owner",
                            "=name=$cleanName",
                            "=name-for-users=$cleanDisplayName",
                            "=validity=$cleanValidity",
                            "=price=$cleanPrice",
                            "=starts-at=$startsAtV6",
                            "=override-shared-users=$fallbackShared"
                        )
                    )
                }
                if (!r.isSuccess) {
                    r = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/tool/user-manager/profile/add",
                            "=owner=$owner",
                            "=name=$cleanName",
                            "=validity=$cleanValidity",
                            "=price=$cleanPrice"
                        )
                    )
                }
                r
            } else {
                val words = mutableListOf(
                    "/tool/user-manager/profile/set",
                    "=.id=$existingId",
                    "=name=$cleanName",
                    "=name-for-users=$cleanDisplayName",
                    "=validity=$cleanValidity",
                    "=price=$cleanPrice",
                    "=starts-at=$startsAtV6",
                    "=override-shared-users=$sharedVal"
                )
                var r = executeCommand(inStream, outStream, words)
                if (!r.isSuccess) {
                    r = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/tool/user-manager/profile/set",
                            "=.id=$existingId",
                            "=name=$cleanName",
                            "=validity=$cleanValidity",
                            "=price=$cleanPrice"
                        )
                    )
                }
                r
            }

            if (!profileRes.isSuccess) {
                return@withContext MikroTikResponse(
                    isSuccess = false,
                    errorMessage = ArabicLogTranslator.translateAppErrorToArabic(profileRes.errorMessage ?: "تعذر حفظ الباقة في v6")
                )
            }

            applyLimitationCompat(
                inStream = inStream,
                outStream = outStream,
                isV7 = false,
                owner = owner,
                profileName = cleanName,
                oldProfileName = oldName,
                request = request
            )
            return@withContext MikroTikResponse(isSuccess = true)
        } else {
            // RouterOS v7 Profile + Limitation + Profile-Limitation
            // Ensure profile mode is enabled if creating profiles
            executeCommand(inStream, outStream, listOf("/user-manager/set", "=enabled=yes", "=use-profiles=yes"))

            val startsWhenV7 = if (request.startsWhen == "assigned" || request.startsWhen == "immediately") {
                "assigned"
            } else {
                "first-auth"
            }
            val lookupName = (oldName?.trim()?.takeIf { it.isNotBlank() } ?: cleanName)
            val existing = executeCommand(inStream, outStream, listOf("/user-manager/profile/print", "?name=$lookupName")).results.firstOrNull()
            val existingId = existing?.get(".id")

            val profileRes = if (existingId.isNullOrBlank()) {
                val words = mutableListOf(
                    "/user-manager/profile/add",
                    "=name=$cleanName",
                    "=name-for-users=$cleanDisplayName",
                    "=validity=$cleanValidity",
                    "=price=$cleanPrice",
                    "=starts-when=$startsWhenV7",
                    "=override-shared-users=$sharedVal"
                )
                var r = executeCommand(inStream, outStream, words)
                if (!r.isSuccess) {
                    val fallbackShared = if (request.sharedUsers <= 1) "off" else "unlimited"
                    r = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/user-manager/profile/add",
                            "=name=$cleanName",
                            "=name-for-users=$cleanDisplayName",
                            "=validity=$cleanValidity",
                            "=price=$cleanPrice",
                            "=starts-when=$startsWhenV7",
                            "=override-shared-users=$fallbackShared"
                        )
                    )
                }
                if (!r.isSuccess) {
                    r = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/user-manager/profile/add",
                            "=name=$cleanName",
                            "=validity=$cleanValidity",
                            "=price=$cleanPrice"
                        )
                    )
                }
                r
            } else {
                val words = mutableListOf(
                    "/user-manager/profile/set",
                    "=.id=$existingId",
                    "=name=$cleanName",
                    "=name-for-users=$cleanDisplayName",
                    "=validity=$cleanValidity",
                    "=price=$cleanPrice",
                    "=starts-when=$startsWhenV7",
                    "=override-shared-users=$sharedVal"
                )
                var r = executeCommand(inStream, outStream, words)
                if (!r.isSuccess) {
                    r = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/user-manager/profile/set",
                            "=.id=$existingId",
                            "=name=$cleanName",
                            "=validity=$cleanValidity",
                            "=price=$cleanPrice"
                        )
                    )
                }
                r
            }

            if (!profileRes.isSuccess) {
                return@withContext MikroTikResponse(
                    isSuccess = false,
                    errorMessage = ArabicLogTranslator.translateAppErrorToArabic(profileRes.errorMessage ?: "تعذر حفظ الباقة في v7")
                )
            }

            applyLimitationCompat(
                inStream = inStream,
                outStream = outStream,
                isV7 = true,
                owner = "",
                profileName = cleanName,
                oldProfileName = oldName,
                request = request
            )
            return@withContext MikroTikResponse(isSuccess = true)
        }
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = ArabicLogTranslator.translateAppErrorToArabic(e.localizedMessage ?: "خطأ غير متوقع"))
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

private fun MikroTikApiClient.applyLimitationCompat(
    inStream: InputStream,
    outStream: OutputStream,
    isV7: Boolean,
    owner: String,
    profileName: String,
    oldProfileName: String?,
    request: UserManagerProfileRequest
) {
    val hasAnyLim = listOf(
        request.rateLimitRx, request.rateLimitTx,
        request.rateLimitMinRx, request.rateLimitMinTx,
        request.rateLimitBurstRx, request.rateLimitBurstTx,
        request.rateLimitPriority,
        request.downloadLimit, request.uploadLimit,
        request.transferLimit, request.uptimeLimit
    ).any { it.isNotBlank() }
    if (!hasAnyLim) return

    val limPrefix = if (isV7) "/user-manager/limitation" else "/tool/user-manager/profile/limitation"
    val linkPrefix = if (isV7) "/user-manager/profile-limitation" else "/tool/user-manager/profile/profile-limitation"

    val existingLinks = executeCommand(inStream, outStream, listOf("$linkPrefix/print")).results
    val linkedLimName = existingLinks.firstOrNull { row ->
        val p = row["profile"]?.trim().orEmpty()
        p.equals(profileName, true) || (!oldProfileName.isNullOrBlank() && p.equals(oldProfileName.trim(), true))
    }?.get("limitation")?.trim()

    val limName = linkedLimName?.takeIf { it.isNotBlank() } ?: "Lim_$profileName"
    val existingLim = executeCommand(inStream, outStream, listOf("$limPrefix/print", "?name=$limName")).results.firstOrNull()
    val limId = existingLim?.get(".id")

    fun buildLimWords(usePureNumbers: Boolean, action: String): MutableList<String> {
        val w = mutableListOf("$limPrefix/$action")
        if (action == "set" && !limId.isNullOrBlank()) w.add("=.id=$limId") else {
            if (!isV7 && owner.isNotBlank()) w.add("=owner=$owner")
            w.add("=name=$limName")
        }

        fun mapRate(raw: String): String? {
            val c = raw.trim()
            if (c.isBlank()) return null
            return if (usePureNumbers) (parseRateToBpsString(c) ?: c) else c
        }

        fun mapQuota(raw: String): String? {
            val c = raw.trim()
            if (c.isBlank()) return null
            return if (usePureNumbers) (parseQuotaToBytesString(c) ?: c) else c
        }

        mapRate(request.rateLimitRx)?.let { w.add("=rate-limit-rx=$it") }
        mapRate(request.rateLimitTx)?.let { w.add("=rate-limit-tx=$it") }
        mapRate(request.rateLimitMinRx)?.let { w.add("=rate-limit-min-rx=$it") }
        mapRate(request.rateLimitMinTx)?.let { w.add("=rate-limit-min-tx=$it") }
        mapRate(request.rateLimitBurstRx)?.let { w.add("=rate-limit-burst-rx=$it") }
        mapRate(request.rateLimitBurstTx)?.let { w.add("=rate-limit-burst-tx=$it") }
        request.rateLimitPriority.trim().toIntOrNull()?.coerceIn(1, 8)?.let { w.add("=rate-limit-priority=$it") }
        mapQuota(request.downloadLimit)?.let { w.add("=download-limit=$it") }
        mapQuota(request.uploadLimit)?.let { w.add("=upload-limit=$it") }
        mapQuota(request.transferLimit)?.let { w.add("=transfer-limit=$it") }
        request.uptimeLimit.trim().takeIf { it.isNotBlank() }?.let { w.add("=uptime-limit=$it") }
        return w
    }

    val action = if (limId.isNullOrBlank()) "add" else "set"
    var limRes = executeCommand(inStream, outStream, buildLimWords(usePureNumbers = true, action = action))
    if (!limRes.isSuccess) {
        limRes = executeCommand(inStream, outStream, buildLimWords(usePureNumbers = false, action = action))
    }

    if (limRes.isSuccess) {
        val alreadyLinked = existingLinks.any { row ->
            row["profile"]?.equals(profileName, true) == true &&
                row["limitation"]?.equals(limName, true) == true
        }
        if (!alreadyLinked) {
            executeCommand(
                inStream,
                outStream,
                listOf("$linkPrefix/add", "=profile=$profileName", "=limitation=$limName")
            )
        }
    }
}

suspend fun MikroTikApiClient.deleteUserManagerProfileCompat(profileName: String): MikroTikResponse = withContext(Dispatchers.IO) {
    val clean = profileName.trim()
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val engine = detectUmEngine(inStream, outStream)
        val isV7 = engine.mode == UmEngineMode.V7_MODERN
        val profPrefix = if (isV7) "/user-manager/profile" else "/tool/user-manager/profile"
        val linkPrefix = if (isV7) "/user-manager/profile-limitation" else "/tool/user-manager/profile/profile-limitation"

        // Unlink profile-limitations first
        val links = executeCommand(inStream, outStream, listOf("$linkPrefix/print")).results
        for (l in links) {
            if (l["profile"]?.equals(clean, true) == true) {
                l[".id"]?.let { lid ->
                    executeCommand(inStream, outStream, listOf("$linkPrefix/remove", "=.id=$lid"))
                }
            }
        }

        val found = executeCommand(inStream, outStream, listOf("$profPrefix/print", "?name=$clean")).results.firstOrNull()
        val id = found?.get(".id")
        if (!id.isNullOrBlank()) {
            return@withContext executeCommand(inStream, outStream, listOf("$profPrefix/remove", "=.id=$id"))
        }

        // Fallback group delete on v7
        if (isV7) {
            val grp = executeCommand(inStream, outStream, listOf("/user-manager/user/group/print", "?name=$clean")).results.firstOrNull()
            val gId = grp?.get(".id")
            if (!gId.isNullOrBlank()) {
                return@withContext executeCommand(inStream, outStream, listOf("/user-manager/user/group/remove", "=.id=$gId"))
            }
        }

        MikroTikResponse(isSuccess = false, errorMessage = "لم يتم العثور على الباقة [$clean] في اليوزرمانجر")
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

internal fun MikroTikApiClient.pushUserManagerBatchOnConnectedSocket(
    inStream: InputStream,
    outStream: OutputStream,
    cards: List<Pair<String, String>>,
    profile: String,
    comment: String
): Pair<Int, String?> {
    val engine = detectUmEngine(inStream, outStream)
    if (engine.mode == UmEngineMode.UNAVAILABLE) {
        return Pair(0, engine.errorReason ?: "خدمة User Manager غير مفعلة أو غير مثبتة على الراوتر")
    }

    val isV7 = engine.mode == UmEngineMode.V7_MODERN
    val cleanProfile = profile.trim()
    val availableProfiles = if (!isV7) {
        engine.v6ProfilesRes.results.mapNotNull { it["name"]?.trim() }.filter { it.isNotBlank() }
    } else {
        engine.v7ProfilesRes.results.mapNotNull { it["name"]?.trim() }.filter { it.isNotBlank() }
    }

    val resolvedProfile = when {
        cleanProfile.isBlank() -> availableProfiles.firstOrNull() ?: ""
        else -> availableProfiles.firstOrNull { it.equals(cleanProfile, ignoreCase = true) }
            ?: if (cleanProfile.equals("default", ignoreCase = true)) {
                availableProfiles.firstOrNull() ?: ""
            } else {
                cleanProfile
            }
    }

    val v6Customer = if (!isV7) resolveV6CustomerCompat(inStream, outStream) else ""
    if (isV7) {
        executeCommand(inStream, outStream, listOf("/user-manager/set", "=enabled=yes"))
    }

    var addedCount = 0
    var lastError: String? = null

    for ((uName, uPass) in cards) {
        val safeUser = uName.trim()
        val safePass = uPass.ifBlank { safeUser }
        if (safeUser.isBlank()) continue

        if (!isV7) {
            val wordsV6 = mutableListOf(
                "/tool/user-manager/user/add",
                "=customer=$v6Customer",
                "=username=$safeUser",
                "=password=$safePass"
            )
            if (comment.isNotBlank()) wordsV6.add("=comment=$comment")
            val rV6 = executeCommand(inStream, outStream, wordsV6)
            if (rV6.isSuccess) {
                if (resolvedProfile.isNotBlank() && !resolvedProfile.equals("default", ignoreCase = true)) {
                    val targetNum = rV6.returnedId?.takeIf { it.isNotBlank() } ?: safeUser
                    var actRes = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/tool/user-manager/user/create-and-activate-profile",
                            "=numbers=$targetNum",
                            "=profile=$resolvedProfile",
                            "=customer=$v6Customer"
                        )
                    )
                    if (!actRes.isSuccess && targetNum != safeUser) {
                        actRes = executeCommand(
                            inStream,
                            outStream,
                            listOf(
                                "/tool/user-manager/user/create-and-activate-profile",
                                "=numbers=$safeUser",
                                "=profile=$resolvedProfile",
                                "=customer=$v6Customer"
                            )
                        )
                    }
                    if (!actRes.isSuccess) {
                        lastError = actRes.errorMessage
                    }
                }
                addedCount++
            } else {
                lastError = rV6.errorMessage
            }
        } else {
            val wordsV7 = mutableListOf(
                "/user-manager/user/add",
                "=name=$safeUser",
                "=password=$safePass"
            )
            if (comment.isNotBlank()) wordsV7.add("=comment=$comment")
            val rV7 = executeCommand(inStream, outStream, wordsV7)
            if (rV7.isSuccess) {
                if (resolvedProfile.isNotBlank() && !resolvedProfile.equals("default", ignoreCase = true)) {
                    val upRes = executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/user-manager/user-profile/add",
                            "=user=$safeUser",
                            "=profile=$resolvedProfile"
                        )
                    )
                    if (!upRes.isSuccess) {
                        val setRes = executeCommand(
                            inStream,
                            outStream,
                            listOf(
                                "/user-manager/user/set",
                                "=.id=${rV7.returnedId ?: safeUser}",
                                "=group=$resolvedProfile"
                            )
                        )
                        if (!setRes.isSuccess) {
                            lastError = upRes.errorMessage ?: setRes.errorMessage
                        }
                    }
                }
                addedCount++
            } else {
                lastError = rV7.errorMessage
            }
        }
    }

    val friendlyErr = if (addedCount == 0 && !lastError.isNullOrBlank()) {
        ArabicLogTranslator.translateAppErrorToArabic(lastError)
    } else if (addedCount == 0) {
        "لم يتم قبول أي كرت من السيرفر"
    } else null
    return Pair(addedCount, friendlyErr)
}

internal data class UmResolvedIdentity(
    val realId: String?,
    val realUsername: String,
    val confirmedAbsent: Boolean = false
)

internal fun MikroTikApiClient.resolveUmUserIdentityCompat(
    inStream: InputStream,
    outStream: OutputStream,
    isV7: Boolean,
    mikrotikId: String,
    usernameHint: String
): UmResolvedIdentity {
    val userPrefix = if (isV7) "/user-manager/user" else "/tool/user-manager/user"
    val cleanId = mikrotikId.trim()
    val cleanName = usernameHint.trim()

    if (cleanId.startsWith("*")) {
        val byId = executeCommand(inStream, outStream, listOf("$userPrefix/print", "?.id=$cleanId"))
        val row = byId.results.firstOrNull()
        if (row != null) {
            val resolvedName = (row["name"] ?: row["username"] ?: cleanName).trim()
            return UmResolvedIdentity(realId = row[".id"] ?: cleanId, realUsername = resolvedName)
        }
    }

    val searchTarget = cleanName.ifBlank { cleanId }
    if (searchTarget.isNotBlank()) {
        val primaryQuery = if (isV7) "?name=$searchTarget" else "?username=$searchTarget"
        val byName = executeCommand(inStream, outStream, listOf("$userPrefix/print", primaryQuery))
        val row = byName.results.firstOrNull()
        if (row != null && !row[".id"].isNullOrBlank()) {
            val resolvedName = (row["name"] ?: row["username"] ?: searchTarget).trim()
            return UmResolvedIdentity(realId = row[".id"], realUsername = resolvedName)
        }

        val secondaryQuery = if (isV7) "?username=$searchTarget" else "?name=$searchTarget"
        val byAlt = executeCommand(inStream, outStream, listOf("$userPrefix/print", secondaryQuery))
        val altRow = byAlt.results.firstOrNull()
        if (altRow != null && !altRow[".id"].isNullOrBlank()) {
            val resolvedName = (altRow["name"] ?: altRow["username"] ?: searchTarget).trim()
            return UmResolvedIdentity(realId = altRow[".id"], realUsername = resolvedName)
        }
    }

    // Full print fallback to handle case differences or query syntax quirks
    val allRes = executeCommand(inStream, outStream, listOf("$userPrefix/print"))
    if (allRes.isSuccess) {
        val matched = allRes.results.firstOrNull { row ->
            val rId = row[".id"]?.trim().orEmpty()
            val rName = row["name"]?.trim().orEmpty()
            val rUser = row["username"]?.trim().orEmpty()
            (cleanId.isNotBlank() && (rId.equals(cleanId, true) || rName.equals(cleanId, true) || rUser.equals(cleanId, true))) ||
                (cleanName.isNotBlank() && (rName.equals(cleanName, true) || rUser.equals(cleanName, true)))
        }
        if (matched != null && !matched[".id"].isNullOrBlank()) {
            val resolvedName = (matched["name"] ?: matched["username"] ?: cleanName).trim()
            return UmResolvedIdentity(realId = matched[".id"], realUsername = resolvedName)
        }
        return UmResolvedIdentity(realId = null, realUsername = searchTarget, confirmedAbsent = true)
    }

    return UmResolvedIdentity(
        realId = cleanId.takeIf { it.isNotBlank() } ?: searchTarget.takeIf { it.isNotBlank() },
        realUsername = searchTarget,
        confirmedAbsent = false
    )
}

private fun MikroTikApiClient.removeSingleUmUserWithFallbacks(
    inStream: InputStream,
    outStream: OutputStream,
    isV7: Boolean,
    realId: String,
    realUsername: String
): MikroTikResponse {
    val userPrefix = if (isV7) "/user-manager/user" else "/tool/user-manager/user"
    var res = executeCommand(inStream, outStream, listOf("$userPrefix/remove", "=.id=$realId"))
    if (res.isSuccess) return res

    if (!isV7) {
        val numRes = executeCommand(inStream, outStream, listOf("$userPrefix/remove", "=numbers=$realId"))
        if (numRes.isSuccess) return numRes
    }

    // Clean sessions / user-profile links that may block removal on some RouterOS versions
    val targetName = realUsername.trim()
    if (targetName.isNotBlank()) {
        val sessPrefix = if (isV7) "/user-manager/session" else "/tool/user-manager/session"
        val sessions = executeCommand(inStream, outStream, listOf("$sessPrefix/print", "?user=$targetName")).results
        for (s in sessions) {
            val sid = s[".id"] ?: continue
            executeCommand(inStream, outStream, listOf("$sessPrefix/remove", "=.id=$sid"))
        }
        if (isV7) {
            val userProfiles = executeCommand(inStream, outStream, listOf("/user-manager/user-profile/print", "?user=$targetName")).results
            for (up in userProfiles) {
                val upId = up[".id"] ?: continue
                executeCommand(inStream, outStream, listOf("/user-manager/user-profile/remove", "=.id=$upId"))
            }
        }
    }

    res = executeCommand(inStream, outStream, listOf("$userPrefix/remove", "=.id=$realId"))
    if (res.isSuccess) return res

    // Verify if the item is actually already gone despite trap message
    val checkRes = executeCommand(inStream, outStream, listOf("$userPrefix/print", "?.id=$realId"))
    if (checkRes.isSuccess && checkRes.results.isEmpty()) {
        return MikroTikResponse(isSuccess = true)
    }

    return MikroTikResponse(
        isSuccess = false,
        errorMessage = ArabicLogTranslator.translateAppErrorToArabic(res.errorMessage ?: "تعذر حذف الكرت من الراوتر")
    )
}

suspend fun MikroTikApiClient.removeUserManagerUserCompat(
    mikrotikId: String,
    usernameHint: String = ""
): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        val engine = detectUmEngine(inStream, outStream)
        if (engine.mode == UmEngineMode.UNAVAILABLE) {
            return@withContext MikroTikResponse(isSuccess = false, errorMessage = engine.errorReason)
        }

        val isV7 = engine.mode == UmEngineMode.V7_MODERN
        val identity = resolveUmUserIdentityCompat(inStream, outStream, isV7, mikrotikId, usernameHint)
        if (identity.confirmedAbsent) {
            return@withContext MikroTikResponse(isSuccess = true)
        }
        val realId = identity.realId
            ?: return@withContext MikroTikResponse(
                isSuccess = false,
                errorMessage = "تعذر العثور على الكرت [${usernameHint.ifBlank { mikrotikId }}] في الراوتر"
            )

        removeSingleUmUserWithFallbacks(inStream, outStream, isV7, realId, identity.realUsername)
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = ArabicLogTranslator.translateAppErrorToArabic(e.localizedMessage))
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.batchRemoveUserManagerUsersCompat(
    targets: List<Pair<String, String>>
): Pair<Int, MikroTikResponse> = withContext(Dispatchers.IO) {
    if (targets.isEmpty()) return@withContext 0 to MikroTikResponse(isSuccess = true)
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext 0 to login

        val engine = detectUmEngine(inStream, outStream)
        if (engine.mode == UmEngineMode.UNAVAILABLE) {
            return@withContext 0 to MikroTikResponse(isSuccess = false, errorMessage = engine.errorReason)
        }

        val isV7 = engine.mode == UmEngineMode.V7_MODERN
        val userPrefix = if (isV7) "/user-manager/user" else "/tool/user-manager/user"
        val printRes = executeCommand(inStream, outStream, listOf("$userPrefix/print"))
        if (!printRes.isSuccess) {
            return@withContext 0 to MikroTikResponse(
                isSuccess = false,
                errorMessage = ArabicLogTranslator.translateAppErrorToArabic(printRes.errorMessage ?: "تعذر قراءة كروت اليوزرمانجر")
            )
        }

        val byId = mutableMapOf<String, Pair<String, String>>()
        val byLowerName = mutableMapOf<String, Pair<String, String>>()
        for (row in printRes.results) {
            val rId = row[".id"]?.trim().orEmpty()
            val rName = (row["name"] ?: row["username"] ?: "").trim()
            val rUser = (row["username"] ?: row["name"] ?: "").trim()
            if (rId.isNotBlank()) {
                val entry = rId to rName.ifBlank { rUser }
                byId[rId.lowercase(Locale.US)] = entry
                if (rName.isNotBlank()) byLowerName[rName.lowercase(Locale.US)] = entry
                if (rUser.isNotBlank()) byLowerName[rUser.lowercase(Locale.US)] = entry
            }
        }

        var removed = 0
        var lastErr: String? = null
        for ((mId, uName) in targets) {
            val cleanId = mId.trim()
            val cleanUser = uName.trim()
            val resolved = (if (cleanId.isNotBlank()) byId[cleanId.lowercase(Locale.US)] else null)
                ?: (if (cleanUser.isNotBlank()) byLowerName[cleanUser.lowercase(Locale.US)] else null)
                ?: (if (cleanId.isNotBlank()) byLowerName[cleanId.lowercase(Locale.US)] else null)

            if (resolved == null) {
                // Router print succeeded and card is no longer present on MikroTik
                removed++
                continue
            }

            val (realId, realName) = resolved
            val res = removeSingleUmUserWithFallbacks(inStream, outStream, isV7, realId, realName)
            if (res.isSuccess) {
                removed++
            } else {
                lastErr = res.errorMessage
            }
        }

        val errMsg = if (removed == 0) {
            ArabicLogTranslator.translateAppErrorToArabic(lastErr ?: "تعذر حذف الكروت من الراوتر")
        } else null
        removed to MikroTikResponse(isSuccess = removed > 0, errorMessage = errMsg)
    } catch (e: Exception) {
        0 to MikroTikResponse(isSuccess = false, errorMessage = ArabicLogTranslator.translateAppErrorToArabic(e.localizedMessage))
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}
