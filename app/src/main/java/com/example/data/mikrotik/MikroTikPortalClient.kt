package com.example.data.mikrotik

import com.example.ui.screens.PortalSpeedTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket
import java.net.URI

data class AlamerRouterScriptSnapshot(
    val isSuccess: Boolean,
    val hasPlayDomains: Boolean = false,
    val playBlockedCount: Int = 0,
    val hasFilterRule: Boolean = false,
    val hasSpeedAnchor: Boolean = false,
    val activeAlamerQueues: Int = 0,
    val hasAlamerProfile: Boolean = false,
    val splitUserDomainAllEnabled: Boolean = false,
    val fasttrackActiveCount: Int = 0,
    val hotspotUserProfiles: List<Map<String, String>> = emptyList(),
    val walledGardenTvCount: Int = 0,
    val walledGardenChatCount: Int = 0,
    val errorMessage: String? = null
)

private const val ALAMER_FILTER_COMMENT = "ALAMER V10 - block Play update endpoints"
private const val ALAMER_DOMAIN_COMMENT = "ALAMER V10 - Google Play updates"
private const val ALAMER_HOOK_START = "# ALAMER V10 START"
private const val ALAMER_HOOK_END = "# ALAMER V10 END"
private const val FREE_TV_WG_COMMENT = "ABOTALAL_FREE_TV"
private const val CHAT_BRIDGE_WG_COMMENT = "ABOTALAL_CHAT_BRIDGE"

suspend fun MikroTikApiClient.inspectHotspotPortalAutomation(): AlamerRouterScriptSnapshot =
    withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = createSocket()
            val inStream = DataInputStream(socket.getInputStream())
            val outStream = DataOutputStream(socket.getOutputStream())
            val login = performLogin(inStream, outStream)
            if (!login.isSuccess) {
                return@withContext AlamerRouterScriptSnapshot(
                    isSuccess = false,
                    errorMessage = login.errorMessage
                )
            }

            val addrList = executeCommand(inStream, outStream, listOf("/ip/firewall/address-list/print")).results
            val hasPlayDomains = addrList.any { (it["list"] ?: "").equals("ALAMER-PLAY-DOMAINS", true) }
            val playBlockedCount = addrList.count { (it["list"] ?: "").equals("ALAMER-PLAY-BLOCK", true) }

            val filters = executeCommand(inStream, outStream, listOf("/ip/firewall/filter/print")).results
            val hasFilterRule = filters.any {
                (it["comment"] ?: "") == ALAMER_FILTER_COMMENT ||
                    ((it["src-address-list"] ?: "") == "ALAMER-PLAY-BLOCK" &&
                        (it["dst-address-list"] ?: "") == "ALAMER-PLAY-DOMAINS")
            }
            val fasttrackCount = filters.count {
                (it["action"] ?: "").equals("fasttrack-connection", true) &&
                    it["disabled"] != "true" && it["disabled"] != "yes"
            }

            val queues = executeCommand(inStream, outStream, listOf("/queue/simple/print")).results
            val hasSpeedAnchor = queues.any { (it["name"] ?: "").equals("SPEED", true) }
            val activeQueues = queues.count { (it["comment"] ?: "") == "ALAMER-V10" }

            val userProfilesRaw = executeCommand(inStream, outStream, listOf("/ip/hotspot/user/profile/print")).results
            val hasAlamerProf = userProfilesRaw.any { (it["name"] ?: "").equals("ALAMER-V10", true) }
            val userProfiles = userProfilesRaw.map { row ->
                val hasHook = (row["on-login"] ?: "").contains("ALAMER-V10") ||
                    (row["on-login"] ?: "").contains(ALAMER_HOOK_START)
                row.toMutableMap().apply { put("_hasAlamerHook", hasHook.toString()) }
            }

            val hsProfiles = executeCommand(inStream, outStream, listOf("/ip/hotspot/profile/print")).results
            val splitAll = hsProfiles.isNotEmpty() && hsProfiles.all {
                it["split-user-domain"] == "yes" || it["split-user-domain"] == "true"
            }

            val wgEntries = executeCommand(inStream, outStream, listOf("/ip/hotspot/walled-garden/print")).results
            val wgIpEntries = executeCommand(inStream, outStream, listOf("/ip/hotspot/walled-garden/ip/print")).results
            val tvCount = wgEntries.count { (it["comment"] ?: "") == FREE_TV_WG_COMMENT } +
                wgIpEntries.count { (it["comment"] ?: "") == FREE_TV_WG_COMMENT }
            val chatCount = wgEntries.count { (it["comment"] ?: "") == CHAT_BRIDGE_WG_COMMENT } +
                wgIpEntries.count { (it["comment"] ?: "") == CHAT_BRIDGE_WG_COMMENT }

            AlamerRouterScriptSnapshot(
                isSuccess = true,
                hasPlayDomains = hasPlayDomains,
                playBlockedCount = playBlockedCount,
                hasFilterRule = hasFilterRule,
                hasSpeedAnchor = hasSpeedAnchor,
                activeAlamerQueues = activeQueues,
                hasAlamerProfile = hasAlamerProf,
                splitUserDomainAllEnabled = splitAll,
                fasttrackActiveCount = fasttrackCount,
                hotspotUserProfiles = userProfiles,
                walledGardenTvCount = tvCount,
                walledGardenChatCount = chatCount
            )
        } catch (e: Exception) {
            AlamerRouterScriptSnapshot(isSuccess = false, errorMessage = e.localizedMessage)
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

suspend fun MikroTikApiClient.installAlamerV10OnRouter(
    speedTiers: List<PortalSpeedTier>,
    playDomains: List<String>,
    attachProfileNames: List<String>
): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        // 1. Sync ALAMER-PLAY-DOMAINS address list
        val cleanDomains = playDomains.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf("play-fe.googleapis.com", "play-lh.googleusercontent.com") }
        val existingList = executeCommand(inStream, outStream, listOf("/ip/firewall/address-list/print")).results
            .filter { (it["list"] ?: "").equals("ALAMER-PLAY-DOMAINS", true) }
        existingList.forEach { row ->
            val addr = row["address"] ?: ""
            val id = row[".id"]
            if (id != null && cleanDomains.none { it.equals(addr, true) }) {
                executeCommand(inStream, outStream, listOf("/ip/firewall/address-list/remove", "=.id=$id"))
            }
        }
        cleanDomains.forEach { domain ->
            val exists = existingList.any { (it["address"] ?: "").equals(domain, true) }
            if (!exists) {
                executeCommand(
                    inStream,
                    outStream,
                    listOf(
                        "/ip/firewall/address-list/add",
                        "=list=ALAMER-PLAY-DOMAINS",
                        "=address=$domain",
                        "=comment=$ALAMER_DOMAIN_COMMENT"
                    )
                )
            }
        }

        // 2. Ensure Firewall Filter rule near top (using .id for RouterOS API place-before)
        val filters = executeCommand(inStream, outStream, listOf("/ip/firewall/filter/print")).results
        val hasRule = filters.any {
            (it["comment"] ?: "") == ALAMER_FILTER_COMMENT ||
                ((it["src-address-list"] ?: "") == "ALAMER-PLAY-BLOCK" &&
                    (it["dst-address-list"] ?: "") == "ALAMER-PLAY-DOMAINS")
        }
        if (!hasRule) {
            val words = mutableListOf(
                "/ip/firewall/filter/add",
                "=chain=forward",
                "=action=drop",
                "=src-address-list=ALAMER-PLAY-BLOCK",
                "=dst-address-list=ALAMER-PLAY-DOMAINS",
                "=comment=$ALAMER_FILTER_COMMENT"
            )
            val firstId = filters.firstOrNull()?.get(".id")
            if (!firstId.isNullOrBlank()) words.add("=place-before=$firstId")
            executeCommand(inStream, outStream, words)
        }

        // 3. Ensure SPEED anchor simple queue near top
        val queues = executeCommand(inStream, outStream, listOf("/queue/simple/print")).results
        if (queues.none { (it["name"] ?: "").equals("SPEED", true) }) {
            val qWords = mutableListOf(
                "/queue/simple/add",
                "=name=SPEED",
                "=target=0.0.0.0/32",
                "=max-limit=0/0",
                "=disabled=yes",
                "=comment=ALAMER V10 anchor - keep near top"
            )
            val firstQId = queues.firstOrNull()?.get(".id")
            if (!firstQId.isNullOrBlank()) qWords.add("=place-before=$firstQId")
            executeCommand(inStream, outStream, qWords)
        }

        // 4. Build RouterOS 6 & 7 compatible scripts dynamically from current speed tiers
        val speedBranches = speedTiers
            .filter { it.enabled && !it.key.equals("default", true) && it.upLimit.isNotBlank() && it.downLimit.isNotBlank() }
            .joinToString("\n") { t ->
                """:if (${'$'}speed="${t.key}") do={:set up "${t.upLimit}"; :set down "${t.downLimit}";};"""
            }

        val onLoginCore = """
:local ip ${'$'}address;
:local target (${'$'}ip . "/32");
:local activeId [/ip hotspot active find where user=${'$'}user and address=${'$'}ip];
:local meta "";
:if ([:len ${'$'}activeId] > 0) do={:set meta [/ip hotspot active get ${'$'}activeId domain];};
:if (${'$'}meta = "") do={:log warning "ALAMER V10: no RADIUS domain metadata; the HotSpot profile rate remains in effect.";};
:local sep [:find ${'$'}meta "|"];
:local speed "default";
:local play "on";
:if (${'$'}sep != nil) do={:set speed [:pick ${'$'}meta 0 ${'$'}sep]; :set play [:pick ${'$'}meta (${'$'}sep + 1) [:len ${'$'}meta]];};
:local up "";
:local down "";
$speedBranches
:local oldQueue [/queue simple find where comment="ALAMER-V10" and target=${'$'}target];
:if ([:len ${'$'}oldQueue] > 0) do={/queue simple remove ${'$'}oldQueue;};
:if (${'$'}speed != "default" && ${'$'}down != "") do={/queue simple add name=("ALAMER-" . ${'$'}ip) target=${'$'}target max-limit=(${'$'}up . "/" . ${'$'}down) comment="ALAMER-V10" place-before=[find where name="SPEED"];};
:local oldBlock [/ip firewall address-list find where list="ALAMER-PLAY-BLOCK" and address=${'$'}ip];
:if ([:len ${'$'}oldBlock] > 0) do={/ip firewall address-list remove ${'$'}oldBlock;};
:if (${'$'}play="off") do={/ip firewall address-list add list=ALAMER-PLAY-BLOCK address=${'$'}ip comment="ALAMER V10 Play updates disabled";};
        """.trimIndent()

        val onLogoutCore = """
:local ip ${'$'}address;
:local target (${'$'}ip . "/32");
:local oldQueue [/queue simple find where comment="ALAMER-V10" and target=${'$'}target];
:if ([:len ${'$'}oldQueue] > 0) do={/queue simple remove ${'$'}oldQueue;};
:local oldBlock [/ip firewall address-list find where list="ALAMER-PLAY-BLOCK" and address=${'$'}ip];
:if ([:len ${'$'}oldBlock] > 0) do={/ip firewall address-list remove ${'$'}oldBlock;};
        """.trimIndent()

        // 5. Create or update ALAMER-V10 user profile
        val userProfiles = executeCommand(inStream, outStream, listOf("/ip/hotspot/user/profile/print")).results
        val alamerProf = userProfiles.firstOrNull { (it["name"] ?: "").equals("ALAMER-V10", true) }
        val alamerId = alamerProf?.get(".id")
        if (alamerId != null) {
            executeCommand(
                inStream,
                outStream,
                listOf(
                    "/ip/hotspot/user/profile/set",
                    "=.id=$alamerId",
                    "=on-login=$onLoginCore",
                    "=on-logout=$onLogoutCore",
                    "=comment=ALAMER V10 integration"
                )
            )
        } else {
            executeCommand(
                inStream,
                outStream,
                listOf(
                    "/ip/hotspot/user/profile/add",
                    "=name=ALAMER-V10",
                    "=on-login=$onLoginCore",
                    "=on-logout=$onLogoutCore",
                    "=comment=ALAMER V10 integration"
                )
            )
        }

        // 6. Safely attach marked ALAMER hook to selected existing profiles without erasing existing scripts
        val hookBlockLogin = "$ALAMER_HOOK_START\n$onLoginCore\n$ALAMER_HOOK_END"
        val hookBlockLogout = "$ALAMER_HOOK_START\n$onLogoutCore\n$ALAMER_HOOK_END"
        attachProfileNames.filter { !it.equals("ALAMER-V10", true) }.forEach { profName ->
            val pRow = userProfiles.firstOrNull { (it["name"] ?: "") == profName }
            val pId = pRow?.get(".id")
            if (pId != null) {
                val cleanLogin = stripAlamerHook(pRow["on-login"] ?: "")
                val cleanLogout = stripAlamerHook(pRow["on-logout"] ?: "")
                val mergedLogin = if (cleanLogin.isBlank()) hookBlockLogin else "$cleanLogin\n$hookBlockLogin"
                val mergedLogout = if (cleanLogout.isBlank()) hookBlockLogout else "$cleanLogout\n$hookBlockLogout"
                executeCommand(
                    inStream,
                    outStream,
                    listOf(
                        "/ip/hotspot/user/profile/set",
                        "=.id=$pId",
                        "=on-login=$mergedLogin",
                        "=on-logout=$mergedLogout"
                    )
                )
            }
        }

        // 7. Enable split-user-domain=yes on all hotspot server profiles
        val hsProfiles = executeCommand(inStream, outStream, listOf("/ip/hotspot/profile/print")).results
        hsProfiles.forEach { hp ->
            val id = hp[".id"] ?: return@forEach
            executeCommand(inStream, outStream, listOf("/ip/hotspot/profile/set", "=.id=$id", "=split-user-domain=yes"))
        }

        MikroTikResponse(isSuccess = true)
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.uninstallAlamerV10FromRouter(): MikroTikResponse = withContext(Dispatchers.IO) {
    var socket: Socket? = null
    try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return@withContext login

        // Remove attached hooks from user profiles & remove ALAMER-V10 profile
        executeCommand(inStream, outStream, listOf("/ip/hotspot/user/profile/print")).results.forEach { row ->
            val id = row[".id"] ?: return@forEach
            if ((row["name"] ?: "").equals("ALAMER-V10", true)) {
                executeCommand(inStream, outStream, listOf("/ip/hotspot/user/profile/remove", "=.id=$id"))
            } else {
                val curIn = row["on-login"] ?: ""
                val curOut = row["on-logout"] ?: ""
                if (curIn.contains(ALAMER_HOOK_START) || curOut.contains(ALAMER_HOOK_START)) {
                    executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/ip/hotspot/user/profile/set",
                            "=.id=$id",
                            "=on-login=${stripAlamerHook(curIn)}",
                            "=on-logout=${stripAlamerHook(curOut)}"
                        )
                    )
                }
            }
        }

        // Remove ALAMER queues and SPEED anchor
        executeCommand(inStream, outStream, listOf("/queue/simple/print")).results.forEach { row ->
            val id = row[".id"] ?: return@forEach
            if ((row["name"] ?: "").equals("SPEED", true) || (row["comment"] ?: "") == "ALAMER-V10") {
                executeCommand(inStream, outStream, listOf("/queue/simple/remove", "=.id=$id"))
            }
        }

        // Remove firewall filter rule
        executeCommand(inStream, outStream, listOf("/ip/firewall/filter/print")).results.forEach { row ->
            val id = row[".id"] ?: return@forEach
            if ((row["comment"] ?: "") == ALAMER_FILTER_COMMENT ||
                ((row["src-address-list"] ?: "") == "ALAMER-PLAY-BLOCK" &&
                    (row["dst-address-list"] ?: "") == "ALAMER-PLAY-DOMAINS")
            ) {
                executeCommand(inStream, outStream, listOf("/ip/firewall/filter/remove", "=.id=$id"))
            }
        }

        // Remove address-list entries
        executeCommand(inStream, outStream, listOf("/ip/firewall/address-list/print")).results.forEach { row ->
            val id = row[".id"] ?: return@forEach
            val lst = row["list"] ?: ""
            if (lst.equals("ALAMER-PLAY-DOMAINS", true) || lst.equals("ALAMER-PLAY-BLOCK", true)) {
                executeCommand(inStream, outStream, listOf("/ip/firewall/address-list/remove", "=.id=$id"))
            }
        }

        MikroTikResponse(isSuccess = true)
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

suspend fun MikroTikApiClient.setHotspotLiveTvFreeAccess(
    enableFree: Boolean,
    hosts: List<String>
): MikroTikResponse = withContext(Dispatchers.IO) {
    syncWalledGardenCommentGroup(
        commentTag = FREE_TV_WG_COMMENT,
        enable = enableFree,
        rawHosts = hosts
    )
}

suspend fun MikroTikApiClient.setHotspotChatBridgeWalledGarden(
    enable: Boolean,
    extraHost: String = ""
): MikroTikResponse = withContext(Dispatchers.IO) {
    val hosts = mutableListOf("api.telegram.org", "*.telegram.org")
    val parsedExtra = extractHostClean(extraHost)
    if (parsedExtra.isNotBlank()) hosts.add(parsedExtra)
    syncWalledGardenCommentGroup(
        commentTag = CHAT_BRIDGE_WG_COMMENT,
        enable = enable,
        rawHosts = hosts
    )
}

private suspend fun MikroTikApiClient.syncWalledGardenCommentGroup(
    commentTag: String,
    enable: Boolean,
    rawHosts: List<String>
): MikroTikResponse {
    var socket: Socket? = null
    return try {
        socket = createSocket()
        val inStream = DataInputStream(socket.getInputStream())
        val outStream = DataOutputStream(socket.getOutputStream())
        val login = performLogin(inStream, outStream)
        if (!login.isSuccess) return login

        // Clean existing rules with this comment tag (idempotent toggle on/off)
        executeCommand(inStream, outStream, listOf("/ip/hotspot/walled-garden/print")).results.forEach { row ->
            if ((row["comment"] ?: "") == commentTag) {
                row[".id"]?.let { id ->
                    executeCommand(inStream, outStream, listOf("/ip/hotspot/walled-garden/remove", "=.id=$id"))
                }
            }
        }
        executeCommand(inStream, outStream, listOf("/ip/hotspot/walled-garden/ip/print")).results.forEach { row ->
            if ((row["comment"] ?: "") == commentTag) {
                row[".id"]?.let { id ->
                    executeCommand(inStream, outStream, listOf("/ip/hotspot/walled-garden/ip/remove", "=.id=$id"))
                }
            }
        }

        if (enable) {
            val ipRegex = Regex("""^\d{1,3}(\.\d{1,3}){3}(/\d{1,2})?$""")
            rawHosts.map { extractHostClean(it) }.filter { it.isNotBlank() }.distinct().forEach { host ->
                if (ipRegex.matches(host)) {
                    executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/ip/hotspot/walled-garden/ip/add",
                            "=action=accept",
                            "=dst-address=$host",
                            "=comment=$commentTag"
                        )
                    )
                } else {
                    executeCommand(
                        inStream,
                        outStream,
                        listOf(
                            "/ip/hotspot/walled-garden/add",
                            "=action=allow",
                            "=dst-host=$host",
                            "=comment=$commentTag"
                        )
                    )
                }
            }
        }
        MikroTikResponse(isSuccess = true)
    } catch (e: Exception) {
        MikroTikResponse(isSuccess = false, errorMessage = e.localizedMessage)
    } finally {
        try { socket?.close() } catch (_: Exception) {}
    }
}

private fun extractHostClean(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
        return runCatching { URI(trimmed).host?.trim()?.lowercase().orEmpty() }.getOrDefault("")
    }
    return trimmed.substringBefore('/').substringBefore(':').lowercase().trim()
}

private fun stripAlamerHook(raw: String): String {
    val regex = Regex("""${Regex.escape(ALAMER_HOOK_START)}[\s\S]*?${Regex.escape(ALAMER_HOOK_END)}""")
    return raw.replace(regex, "").trim()
}
