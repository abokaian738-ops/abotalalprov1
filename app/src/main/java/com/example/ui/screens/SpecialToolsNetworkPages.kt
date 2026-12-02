package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.LiveInterfaceMetric
import com.example.data.mikrotik.MikroTikResponse
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald

@Composable
fun SpecialToolNetworkPageRouter(
    route: ToolPageRoute,
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    isDarkTheme: Boolean
) {
    when (route) {
        ToolPageRoute.BANDWIDTH_TEST -> BandwidthStatsFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.PING -> PingToolFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.QUEUES -> QueuesFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.TORCH -> TorchConnectionsFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.NETWATCH -> NetwatchFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.GRAPHING -> GraphingFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.EMAIL_TOOL -> EmailToolFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.NEIGHBORS -> GenericCommandRecordsPage(
            viewModel, router, route.title, route.subtitle, Icons.Default.Sensors, route.accent, "/ip/neighbor/print", isDarkTheme
        )
        ToolPageRoute.SMS_TOOL -> SmsToolFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.FILES_FETCH -> FilesAndFetchFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.FIREWALL_NAT -> FirewallNatFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.FIREWALL_FILTER -> FirewallFilterFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.BLOCKED_SITES -> BlockedSitesFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.FIREWALL_MANGLE -> GenericCommandRecordsPage(
            viewModel, router, route.title, route.subtitle, Icons.Default.Code, route.accent, "/ip/firewall/mangle/print", isDarkTheme,
            toggleBasePath = "/ip/firewall/mangle", removeBasePath = "/ip/firewall/mangle"
        )
        ToolPageRoute.FIREWALL_LAYER7 -> Layer7FullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.WHITELIST -> AddressListFullPage(viewModel, router, "whitelist", route.title, SysEmerald, isDarkTheme)
        ToolPageRoute.BLACKLIST -> AddressListFullPage(viewModel, router, "blacklist", route.title, SysCrimson, isDarkTheme)
        ToolPageRoute.DHCP_SERVERS -> GenericCommandRecordsPage(
            viewModel, router, route.title, route.subtitle, Icons.Default.Dns, route.accent, "/ip/dhcp-server/print", isDarkTheme,
            toggleBasePath = "/ip/dhcp-server", removeBasePath = "/ip/dhcp-server"
        )
        ToolPageRoute.IP_ADDRESSES -> IpAddressesFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.DHCP_LEASES -> DhcpLeasesFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.DHCP_CLIENT -> DhcpClientFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.DNS_SETTINGS -> DnsSettingsFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.IP_POOLS -> IpPoolsFullPage(viewModel, router, isDarkTheme)
        ToolPageRoute.ARP_TABLE -> GenericCommandRecordsPage(
            viewModel, router, route.title, route.subtitle, Icons.Default.SettingsEthernet, route.accent, "/ip/arp/print", isDarkTheme,
            removeBasePath = "/ip/arp"
        )
        else -> Unit
    }
}

@Composable
private fun BandwidthStatsFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Speed Test, 1 = Live Interface Rates

    // Tab 0: Bandwidth Test
    var targetIp by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf("both") }
    var protocol by remember { mutableStateOf("tcp") }
    var durationSec by remember { mutableStateOf("5") }
    var btestUser by remember { mutableStateOf("") }
    var btestPass by remember { mutableStateOf("") }
    var isTesting by remember { mutableStateOf(false) }
    var testRes by remember { mutableStateOf<MikroTikResponse?>(null) }

    // Tab 1: Live Interface Rates
    var liveMetrics by remember { mutableStateOf<List<LiveInterfaceMetric>>(emptyList()) }
    var loadingLive by remember { mutableStateOf(false) }
    var liveError by remember { mutableStateOf<String?>(null) }

    fun loadLiveRates() {
        loadingLive = true
        viewModel.fetchInterfacesLiveRates(router, includeLiveMonitor = true) { list, err ->
            loadingLive = false
            liveMetrics = list
            liveError = err
        }
    }

    LaunchedEffect(router?.id, selectedTab) {
        if (selectedTab == 1) loadLiveRates()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "اختبار النطاق وسرعات المنافذ",
            subtitle = "فحص سرعة النقل الفعلي Bandwidth Test + مراقبة سرعات المنافذ الحية",
            icon = Icons.Default.Speed,
            accent = SysAmber,
            isDarkTheme = isDarkTheme,
            isBusy = isTesting || loadingLive,
            onRefresh = { if (selectedTab == 1) loadLiveRates() }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("اختبار السرعة (BTest)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("سرعات المنافذ الحية", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f)
            )
        }

        if (selectedTab == 0) {
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Text("إعدادات اختبار النطاق (/tool/bandwidth-test)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysAmber)
                OutlinedTextField(
                    value = targetIp,
                    onValueChange = { targetIp = it },
                    label = { Text("IP السيرفر الهدف (Bandwidth Test Server) *") },
                    placeholder = { Text("مثال: 192.168.88.1 أو IP مزود الخدمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("btest_target_input")
                )

                Text("اتجاه الاختبار:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = toolSubtitleColor(isDarkTheme))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("both" to "معاً", "receive" to "تنزيل RX", "transmit" to "رفع TX").forEach { (key, lbl) ->
                        FilterChip(
                            selected = direction == key,
                            onClick = { direction = key },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("البروتوكول:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = toolSubtitleColor(isDarkTheme))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("tcp" to "TCP", "udp" to "UDP").forEach { (k, l) ->
                                FilterChip(selected = protocol == k, onClick = { protocol = k }, label = { Text(l, fontSize = 11.sp) })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = durationSec,
                        onValueChange = { durationSec = it.filter { c -> c.isDigit() } },
                        label = { Text("المدة (ث)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = btestUser,
                        onValueChange = { btestUser = it },
                        label = { Text("مستخدم BTest (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = btestPass,
                        onValueChange = { btestPass = it },
                        label = { Text("كلمة المرور") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        isTesting = true
                        testRes = null
                        val sec = durationSec.toIntOrNull()?.coerceIn(2, 20) ?: 5
                        viewModel.runRouterBandwidthTest(router, targetIp, direction, protocol, sec, btestUser, btestPass) { res ->
                            isTesting = false
                            testRes = res
                        }
                    },
                    enabled = !isTesting && targetIp.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SysAmber),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btest_run_btn")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري قياس السرعة (${durationSec.ifBlank { "5" }}ث)...", fontWeight = FontWeight.Bold, color = Color.White)
                    } else {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بدء اختبار النطاق الآن", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            testRes?.let { res ->
                if (!res.isSuccess) {
                    ToolErrorCard(res.errorMessage ?: "تعذر إتمام اختبار النطاق (تأكد من تفعيل Bandwidth Server على الهدف).", isDarkTheme)
                } else {
                    val lastRow = res.results.lastOrNull() ?: emptyMap()
                    val rxCur = lastRow["rx-current"]?.toLongOrNull() ?: 0L
                    val txCur = lastRow["tx-current"]?.toLongOrNull() ?: 0L
                    val rxAvg = lastRow["rx-total-average"]?.toLongOrNull() ?: lastRow["rx-10-second-average"]?.toLongOrNull() ?: rxCur
                    val txAvg = lastRow["tx-total-average"]?.toLongOrNull() ?: lastRow["tx-10-second-average"]?.toLongOrNull() ?: txCur

                    ToolSectionCard(isDarkTheme = isDarkTheme, borderColor = SysEmerald.copy(alpha = 0.45f)) {
                        Text("نتيجة اختبار النطاق", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SysEmerald)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(shape = RoundedCornerShape(12.dp), color = SysEmerald.copy(alpha = 0.1f), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("↓ متوسط التنزيل (RX)", fontSize = 10.sp, color = SysEmerald, fontWeight = FontWeight.Bold)
                                    Text(formatBpsReadable(rxAvg), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = toolTitleColor(isDarkTheme))
                                    Text("الحالي: ${formatBpsReadable(rxCur)}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                                }
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = SysBrightBlue.copy(alpha = 0.1f), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("↑ متوسط الرفع (TX)", fontSize = 10.sp, color = SysBrightBlue, fontWeight = FontWeight.Bold)
                                    Text(formatBpsReadable(txAvg), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = toolTitleColor(isDarkTheme))
                                    Text("الحالي: ${formatBpsReadable(txCur)}", fontSize = 10.sp, color = toolSubtitleColor(isDarkTheme))
                                }
                            }
                        }
                        lastRow.entries
                            .filter { it.key != ".id" && it.value.isNotBlank() }
                            .forEach { (k, v) ->
                                ToolKeyValueLine(k, v, isDarkTheme, mono = true)
                            }
                    }
                }
            }
        } else {
            when {
                loadingLive && liveMetrics.isEmpty() -> ToolLoadingCard(SysAmber, isDarkTheme)
                liveError != null && liveMetrics.isEmpty() -> ToolErrorCard(liveError!!, isDarkTheme) { loadLiveRates() }
                liveMetrics.isEmpty() -> ToolEmptyCard("لم يتم العثور على منافذ على الراوتر.", isDarkTheme)
                else -> liveMetrics.forEach { iface ->
                    ToolSectionCard(isDarkTheme = isDarkTheme) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(iface.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                                Text("النوع: ${iface.type} • ${if (iface.isDisabled) "معطل" else if (iface.isRunning) "متصل" else "غير متصل"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                            }
                            ToolStatusBadge(
                                label = if (iface.isDisabled) "معطل" else if (iface.isRunning) "شغال" else "متوقف",
                                color = if (iface.isDisabled) SysCrimson else if (iface.isRunning) SysEmerald else SysAmber
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ToolKeyValueLine("↓ سرعة RX", formatBpsReadable(iface.rxBps), isDarkTheme, mono = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ToolKeyValueLine("↑ سرعة TX", formatBpsReadable(iface.txBps), isDarkTheme, mono = true)
                        }
                        ToolKeyValueLine("التراكمي RX / TX", "${formatBytesReadable(iface.rxBytes.toString())} / ${formatBytesReadable(iface.txBytes.toString())}", isDarkTheme, mono = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun PingToolFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var target by remember { mutableStateOf("8.8.8.8") }
    var count by remember { mutableStateOf("5") }
    var running by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var err by remember { mutableStateOf<String?>(null) }

    fun runPing() {
        if (target.isBlank()) return
        running = true
        err = null
        viewModel.executeSpecialToolCommand(router, "/ping =address=${target.trim()} =count=${count.ifBlank { "4" }}") { res ->
            running = false
            if (res.isSuccess) rows = res.results else err = res.errorMessage
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "أداة فحص الاتصال (Ping)",
            subtitle = "قياس سرعة الاستجابة وفقدان الحزم مباشرة من الراوتر",
            icon = Icons.Default.NetworkPing,
            accent = SysBrightBlue,
            isDarkTheme = isDarkTheme,
            isBusy = running
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("IP أو Domain") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f).testTag("ping_target_input")
                )
                OutlinedTextField(
                    value = count,
                    onValueChange = { count = it.filter { c -> c.isDigit() } },
                    label = { Text("العدد") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f).testTag("ping_count_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("8.8.8.8", "1.1.1.1", "google.com").forEach { preset ->
                    AssistChip(onClick = { target = preset }, label = { Text(preset, fontSize = 11.sp) })
                }
            }
            Button(
                onClick = { runPing() },
                enabled = !running && target.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ping_run_btn")
            ) {
                if (running) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("بدء فحص Ping الآن", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        if (err != null) ToolErrorCard(err!!, isDarkTheme) { runPing() }
        if (rows.isNotEmpty()) {
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                rows.forEach { r ->
                    val time = r["time"] ?: r["status"] ?: "timeout"
                    val ok = !time.contains("timeout", ignoreCase = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("seq=${r["seq"] ?: "-"} • ${r["host"] ?: target}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = toolTitleColor(isDarkTheme))
                        Text("ttl=${r["ttl"] ?: "-"} • $time", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (ok) SysEmerald else SysCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuesFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var qName by remember { mutableStateOf("") }
    var qTarget by remember { mutableStateOf("") }
    var qMaxLimit by remember { mutableStateOf("4M/4M") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "إدارة النطاق الترددي (Simple Queues)",
        subtitle = "تحديد ومراقبة سرعات الأجهزة والشبكات الفرعية",
        icon = Icons.Default.Speed,
        accent = Color(0xFFDB2777),
        printCommand = "/queue/simple/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/queue/simple",
        removeBasePath = "/queue/simple"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("إضافة قاعدة تحديد سرعة (Queue)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFDB2777))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = qName, onValueChange = { qName = it }, label = { Text("الاسم", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = qTarget, onValueChange = { qTarget = it }, label = { Text("الهدف IP/Subnet", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = qMaxLimit, onValueChange = { qMaxLimit = it }, label = { Text("السرعة القصوى Upload/Download (مثال 4M/8M)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (qName.isNotBlank() && qTarget.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/queue/simple/add =name=${qName.trim()} =target=${qTarget.trim()} =max-limit=${qMaxLimit.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة الطابور ✓" else "⚠️ ${res.errorMessage}"
                            qName = ""
                            qTarget = ""
                            onRefresh()
                        }
                    }
                },
                enabled = qName.isNotBlank() && qTarget.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDB2777)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة Queue", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun TorchConnectionsFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "مراقب الاتصالات الحية (Connections / Torch)",
        subtitle = "عرض الجلسات والمنافذ النشطة عبر جدار الحماية",
        icon = Icons.Default.FlashOn,
        accent = Color(0xFF7C3AED),
        printCommand = "/ip/firewall/connection/print",
        isDarkTheme = isDarkTheme
    )
}

@Composable
private fun NetwatchFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var host by remember { mutableStateOf("") }
    var interval by remember { mutableStateOf("00:01:00") }
    var comment by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "مراقبة العقد (Netwatch)",
        subtitle = "مراقبة استجابة الأبراج والسيرفرات لحظياً",
        icon = Icons.Default.Visibility,
        accent = SysCrimson,
        printCommand = "/tool/netwatch/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/tool/netwatch",
        removeBasePath = "/tool/netwatch"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("إضافة نقطة مراقبة Netwatch", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysCrimson)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("عنوان IP للمراقبة", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1.3f))
                OutlinedTextField(value = interval, onValueChange = { interval = it }, label = { Text("الفترة", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(0.9f))
            }
            OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("الوصف (مثال: برج الشمال)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (host.isNotBlank()) {
                        val cmd = "/tool/netwatch/add =host=${host.trim()} =interval=${interval.trim().ifBlank { "00:01:00" }} =comment=${comment.trim().ifBlank { "ABOTALAL" }}"
                        viewModel.executeSpecialToolCommand(router, cmd) { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة العقدة للمراقبة ✓" else "⚠️ ${res.errorMessage}"
                            host = ""
                            comment = ""
                            onRefresh()
                        }
                    }
                },
                enabled = host.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysCrimson),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة إلى Netwatch", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun GraphingFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var ifaceName by remember { mutableStateOf("all") }
    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "الرسوم البيانية لحركة الشبكة",
        subtitle = "تفعيل وإدارة قواعد Graphing للمنافذ",
        icon = Icons.Default.Timeline,
        accent = Color(0xFF0284C7),
        printCommand = "/tool/graphing/interface/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/tool/graphing/interface",
        removeBasePath = "/tool/graphing/interface"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            OutlinedTextField(value = ifaceName, onValueChange = { ifaceName = it }, label = { Text("المنفذ (مثال: all أو ether1)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    viewModel.executeSpecialToolCommand(router, "/tool/graphing/interface/add =interface=${ifaceName.trim().ifBlank { "all" }} =allow-address=0.0.0.0/0") { res ->
                        viewModel.snackbarMessage.value = if (res.isSuccess) "تم تفعيل الرسم البياني للمنفذ ✓" else "⚠️ ${res.errorMessage}"
                        onRefresh()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("تفعيل الرسم البياني", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun EmailToolFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var server by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("587") }
    var fromAddr by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var useServerKey by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(router?.id) {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/tool/e-mail/print") { res ->
            isLoading = false
            res.results.firstOrNull()?.let { row ->
                useServerKey = row.containsKey("server") || !row.containsKey("address")
                server = row["server"] ?: row["address"] ?: ""
                port = row["port"] ?: "587"
                fromAddr = row["from"] ?: ""
                user = row["user"] ?: ""
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "إعدادات البريد الإلكتروني (E-mail / SMTP)",
            subtitle = "ضبط خادم البريد لإرسال التقارير والنسخ الاحتياطية",
            icon = Icons.Default.Email,
            accent = Color(0xFF64748B),
            isDarkTheme = isDarkTheme,
            isBusy = isLoading
        )
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text("خادم SMTP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = port, onValueChange = { port = it.filter { c -> c.isDigit() } }, label = { Text("المنفذ") }, singleLine = true, modifier = Modifier.weight(0.7f))
                OutlinedTextField(value = fromAddr, onValueChange = { fromAddr = it }, label = { Text("البريد المرسل From") }, singleLine = true, modifier = Modifier.weight(1.3f))
            }
            OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("اسم المستخدم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val hostKey = if (useServerKey) "server" else "address"
                    val cmd = "/tool/e-mail/set =$hostKey=${server.trim()} =port=${port.ifBlank { "587" }} =from=${fromAddr.trim()} =user=${user.trim()}"
                    viewModel.executeSpecialToolCommand(router, cmd) { res ->
                        if (res.isSuccess) {
                            viewModel.snackbarMessage.value = "تم حفظ إعدادات البريد بنجاح ✓"
                        } else {
                            val altKey = if (useServerKey) "address" else "server"
                            val altCmd = "/tool/e-mail/set =$altKey=${server.trim()} =port=${port.ifBlank { "587" }} =from=${fromAddr.trim()} =user=${user.trim()}"
                            viewModel.executeSpecialToolCommand(router, altCmd) { res2 ->
                                viewModel.snackbarMessage.value = if (res2.isSuccess) "تم حفظ إعدادات البريد بنجاح ✓" else "⚠️ ${res2.errorMessage ?: res.errorMessage}"
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("حفظ إعدادات البريد", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun SmsToolFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var phone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var smsPort by remember { mutableStateOf("usb1") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "صندوق وإرسال رسائل SMS",
        subtitle = "عرض الرسائل الواردة وإرسال رسائل من مودم الراوتر",
        icon = Icons.Default.Sms,
        accent = Color(0xFF7C3AED),
        printCommand = "/tool/sms/inbox/print",
        isDarkTheme = isDarkTheme,
        removeBasePath = "/tool/sms/inbox"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.weight(1.4f))
                OutlinedTextField(value = smsPort, onValueChange = { smsPort = it }, label = { Text("المنفذ") }, singleLine = true, modifier = Modifier.weight(0.7f))
            }
            OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("نص الرسالة") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (phone.isNotBlank() && message.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/tool/sms/send =port=${smsPort.trim()} =phone-number=${phone.trim()} =message=${message.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم إرسال الرسالة ✓" else "⚠️ ${res.errorMessage}"
                            if (res.isSuccess) { phone = ""; message = ""; onRefresh() }
                        }
                    }
                },
                enabled = phone.isNotBlank() && message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إرسال SMS", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun FilesAndFetchFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var fetchUrl by remember { mutableStateOf("") }
    var dstPath by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "إدارة الملفات وجلب الروابط (Fetch)",
        subtitle = "عرض وحذف ملفات الراوتر وتنزيل الملفات عبر HTTP/HTTPS",
        icon = Icons.Default.DownloadForOffline,
        accent = SysEmerald,
        printCommand = "/file/print",
        isDarkTheme = isDarkTheme,
        removeBasePath = "/file"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("تنزيل ملف إلى الراوتر (Tool Fetch)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysEmerald)
            OutlinedTextField(value = fetchUrl, onValueChange = { fetchUrl = it }, label = { Text("رابط الملف (URL)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = dstPath, onValueChange = { dstPath = it }, label = { Text("اسم الحفظ (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (fetchUrl.isNotBlank()) {
                        val dstPart = if (dstPath.isNotBlank()) " =dst-path=${dstPath.trim()}" else ""
                        viewModel.executeSpecialToolCommand(router, "/tool/fetch =url=${fetchUrl.trim()}$dstPart") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم جلب الملف بنجاح ✓" else "⚠️ ${res.errorMessage}"
                            onRefresh()
                        }
                    }
                },
                enabled = fetchUrl.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("تنفيذ Fetch الآن", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun FirewallNatFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var chain by remember { mutableStateOf("srcnat") }
    var action by remember { mutableStateOf("masquerade") }
    var outIface by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "جدار الحماية — قواعد NAT",
        subtitle = "إدارة قواعد التوجيه والمشاركة وتمرير المنافذ",
        icon = Icons.Default.CompareArrows,
        accent = SysAmber,
        printCommand = "/ip/firewall/nat/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/ip/firewall/nat",
        removeBasePath = "/ip/firewall/nat"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("إضافة قاعدة NAT", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = chain, onValueChange = { chain = it }, label = { Text("Chain") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = outIface, onValueChange = { outIface = it }, label = { Text("Out Interface (اختياري)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("ملاحظة") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    val outPart = if (outIface.isNotBlank()) " =out-interface=${outIface.trim()}" else ""
                    val cPart = if (comment.isNotBlank()) " =comment=${comment.trim()}" else ""
                    viewModel.executeSpecialToolCommand(router, "/ip/firewall/nat/add =chain=${chain.trim()} =action=${action.trim()}$outPart$cPart") { res ->
                        viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة قاعدة NAT ✓" else "⚠️ ${res.errorMessage}"
                        onRefresh()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysAmber),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة قاعدة NAT", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun FirewallFilterFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var chain by remember { mutableStateOf("forward") }
    var action by remember { mutableStateOf("drop") }
    var srcAddr by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "قواعد التصفية (Filter Rules)",
        subtitle = "حظر أو السماح لحركة البيانات عبر الجدار الناري",
        icon = Icons.Default.FilterList,
        accent = SysCrimson,
        printCommand = "/ip/firewall/filter/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/ip/firewall/filter",
        removeBasePath = "/ip/firewall/filter"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("إضافة قاعدة تصفية جديدة", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysCrimson)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = chain, onValueChange = { chain = it }, label = { Text("Chain") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = srcAddr, onValueChange = { srcAddr = it }, label = { Text("Src Address (اختياري)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("ملاحظة") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    val sPart = if (srcAddr.isNotBlank()) " =src-address=${srcAddr.trim()}" else ""
                    val cPart = if (comment.isNotBlank()) " =comment=${comment.trim()}" else ""
                    viewModel.executeSpecialToolCommand(router, "/ip/firewall/filter/add =chain=${chain.trim()} =action=${action.trim()}$sPart$cPart") { res ->
                        viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة القاعدة ✓" else "⚠️ ${res.errorMessage}"
                        onRefresh()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysCrimson),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة قاعدة Filter", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun BlockedSitesFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var domain by remember { mutableStateOf("") }
    var redirectIp by remember { mutableStateOf("127.0.0.1") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "المواقع والنطاقات المحجوبة (DNS Static)",
        subtitle = "حظر النطاقات أو توجيهها لعنوان محدد على مستوى DNS",
        icon = Icons.Default.WebAssetOff,
        accent = SysBrightBlue,
        printCommand = "/ip/dns/static/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/ip/dns/static",
        removeBasePath = "/ip/dns/static"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Text("حجب نطاق أو موقع جديد", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SysBrightBlue)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("اسم النطاق (مثال example.com)") }, singleLine = true, modifier = Modifier.weight(1.3f))
                OutlinedTextField(value = redirectIp, onValueChange = { redirectIp = it }, label = { Text("توجيه إلى IP") }, singleLine = true, modifier = Modifier.weight(0.9f))
            }
            Button(
                onClick = {
                    if (domain.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/ip/dns/static/add =name=${domain.trim()} =address=${redirectIp.trim().ifBlank { "127.0.0.1" }} =comment=ABOTALAL_BLOCK") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم حظر النطاق [${domain.trim()}] ✓" else "⚠️ ${res.errorMessage}"
                            domain = ""
                            onRefresh()
                        }
                    }
                },
                enabled = domain.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysBrightBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("حجب النطاق", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun Layer7FullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var name by remember { mutableStateOf("") }
    var regexp by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "بروتوكولات Layer7",
        subtitle = "إنشاء وإدارة تعبيرات فحص التطبيقات والروابط",
        icon = Icons.Default.Layers,
        accent = Color(0xFF7C3AED),
        printCommand = "/ip/firewall/layer7-protocol/print",
        isDarkTheme = isDarkTheme,
        removeBasePath = "/ip/firewall/layer7-protocol"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم البروتوكول") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = regexp, onValueChange = { regexp = it }, label = { Text("تعبير Regexp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (name.isNotBlank() && regexp.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/ip/firewall/layer7-protocol/add =name=${name.trim()} =regexp=${regexp.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة Layer7 ✓" else "⚠️ ${res.errorMessage}"
                            name = ""
                            regexp = ""
                            onRefresh()
                        }
                    }
                },
                enabled = name.isNotBlank() && regexp.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة بروتوكول Layer7", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun AddressListFullPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    listName: String,
    title: String,
    accent: Color,
    isDarkTheme: Boolean
) {
    var newAddress by remember { mutableStateOf("") }
    var newComment by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = title,
        subtitle = "قائمة العناوين [$listName] في جدار الحماية",
        icon = if (listName == "whitelist") Icons.Default.Verified else Icons.Default.Block,
        accent = accent,
        printCommand = "/ip/firewall/address-list/print ?list=$listName",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/ip/firewall/address-list",
        removeBasePath = "/ip/firewall/address-list"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = newAddress, onValueChange = { newAddress = it }, label = { Text("IP / Subnet / Domain") }, singleLine = true, modifier = Modifier.weight(1.2f).testTag("address_list_input"))
                OutlinedTextField(value = newComment, onValueChange = { newComment = it }, label = { Text("ملاحظة") }, singleLine = true, modifier = Modifier.weight(0.8f))
            }
            Button(
                onClick = {
                    if (newAddress.isNotBlank()) {
                        val cmd = "/ip/firewall/address-list/add =list=$listName =address=${newAddress.trim()} =comment=${newComment.ifBlank { "ABOTALAL_CARDS" }}"
                        viewModel.executeSpecialToolCommand(router, cmd) { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت الإضافة إلى $listName ✓" else "⚠️ ${res.errorMessage}"
                            newAddress = ""
                            newComment = ""
                            onRefresh()
                        }
                    }
                },
                enabled = newAddress.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("address_list_add_btn")
            ) {
                Text("إضافة إلى القائمة", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun IpAddressesFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var address by remember { mutableStateOf("") }
    var iface by remember { mutableStateOf("ether1") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "عناوين الآيبي (IP Addresses)",
        subtitle = "إدارة عناوين IP المعينة على منافذ الراوتر",
        icon = Icons.Default.Router,
        accent = SysEmerald,
        printCommand = "/ip/address/print",
        isDarkTheme = isDarkTheme,
        toggleBasePath = "/ip/address",
        removeBasePath = "/ip/address"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("IP/CIDR (192.168.10.1/24)") }, singleLine = true, modifier = Modifier.weight(1.2f))
                OutlinedTextField(value = iface, onValueChange = { iface = it }, label = { Text("المنفذ") }, singleLine = true, modifier = Modifier.weight(0.8f))
            }
            Button(
                onClick = {
                    if (address.isNotBlank() && iface.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/ip/address/add =address=${address.trim()} =interface=${iface.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة عنوان IP ✓" else "⚠️ ${res.errorMessage}"
                            address = ""
                            onRefresh()
                        }
                    }
                },
                enabled = address.isNotBlank() && iface.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysEmerald),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة عنوان IP", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun DhcpLeasesFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var leases by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/dhcp-server/lease/print") { res ->
            isLoading = false
            if (res.isSuccess) leases = res.results
        }
    }

    LaunchedEffect(router?.id) { load() }

    val filtered = remember(leases, search) {
        if (search.isBlank()) leases else leases.filter { r -> r.values.any { it.contains(search, ignoreCase = true) } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "الأجهزة الموزع لها IP (DHCP Leases)",
            subtitle = "إجمالي الأجهزة: ${leases.size} • تثبيت IP أو فصل",
            icon = Icons.Default.FormatListBulleted,
            accent = Color(0xFFDB2777),
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("بحث بالـ IP أو MAC أو اسم الجهاز...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (isLoading) ToolLoadingCard(Color(0xFFDB2777), isDarkTheme)
        else if (filtered.isEmpty()) ToolEmptyCard("لا توجد عقود DHCP مسجلة حالياً.", isDarkTheme)
        else filtered.take(100).forEach { lease ->
            val lid = lease[".id"] ?: ""
            val isDynamic = lease["dynamic"] == "true"
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lease["host-name"]?.ifBlank { null } ?: lease["address"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = toolTitleColor(isDarkTheme))
                        Text("IP: ${lease["address"] ?: "-"} • MAC: ${lease["mac-address"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ToolStatusBadge(if (isDynamic) "ديناميكي" else "ثابت", if (isDynamic) SysAmber else SysEmerald)
                        if (isDynamic && lid.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    viewModel.executeSpecialToolCommand(router, "/ip/dhcp-server/lease/make-static =.id=$lid") { load() }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.PushPin, contentDescription = "تثبيت IP", tint = SysBrightBlue)
                            }
                        }
                        if (lid.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    viewModel.executeSpecialToolCommand(router, "/ip/dhcp-server/lease/remove =.id=$lid") { load() }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = SysCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DhcpClientFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var clients by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/dhcp-client/print") { res ->
            isLoading = false
            if (res.isSuccess) clients = res.results
        }
    }

    LaunchedEffect(router?.id) { load() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "عميل المزود (DHCP Client)",
            subtitle = "مراقبة وتجديد عنوان الإنترنت الوارد من المزود",
            icon = Icons.Default.Code,
            accent = Color(0xFF7C3AED),
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        if (isLoading) ToolLoadingCard(Color(0xFF7C3AED), isDarkTheme)
        else if (clients.isEmpty()) ToolEmptyCard("لا توجد منافذ DHCP Client.", isDarkTheme)
        else clients.forEach { cl ->
            val id = cl[".id"] ?: ""
            val disabled = cl["disabled"] == "true"
            ToolSectionCard(isDarkTheme = isDarkTheme) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cl["interface"] ?: "-", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = toolTitleColor(isDarkTheme))
                        Text("IP: ${cl["address"] ?: "-"} • الحالة: ${cl["status"] ?: "-"}", fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { viewModel.executeSpecialToolCommand(router, "/ip/dhcp-client/renew =.id=$id") { load() } },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) { Text("تجديد", fontSize = 11.sp) }
                        Switch(
                            checked = !disabled,
                            onCheckedChange = { en ->
                                val act = if (en) "enable" else "disable"
                                viewModel.executeSpecialToolCommand(router, "/ip/dhcp-client/$act =.id=$id") { load() }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DnsSettingsFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var servers by remember { mutableStateOf("8.8.8.8,1.1.1.1") }
    var allowRemote by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(true) }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, "/ip/dns/print") { res ->
            isLoading = false
            res.results.firstOrNull()?.let { row ->
                servers = row["servers"] ?: "8.8.8.8,1.1.1.1"
                allowRemote = row["allow-remote-requests"] == "yes" || row["allow-remote-requests"] == "true"
            }
        }
    }

    LaunchedEffect(router?.id) { load() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = "إعدادات خادم DNS",
            subtitle = "تعديل خوادم DNS وتفريغ الذاكرة المؤقتة (Cache)",
            icon = Icons.Default.Storage,
            accent = Color(0xFF0284C7),
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        ToolSectionCard(isDarkTheme = isDarkTheme) {
            OutlinedTextField(value = servers, onValueChange = { servers = it }, label = { Text("خوادم DNS (مفصولة بفاصلة)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("السماح بطلبات DNS البعيدة (Allow Remote)", fontSize = 12.sp, color = toolTitleColor(isDarkTheme))
                Switch(checked = allowRemote, onCheckedChange = { allowRemote = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val rem = if (allowRemote) "yes" else "no"
                        viewModel.executeSpecialToolCommand(router, "/ip/dns/set =servers=${servers.trim()} =allow-remote-requests=$rem") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم تحديث إعدادات DNS ✓" else "⚠️ ${res.errorMessage}"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("حفظ DNS", fontWeight = FontWeight.Bold, color = Color.White) }
                OutlinedButton(
                    onClick = {
                        viewModel.executeSpecialToolCommand(router, "/ip/dns/cache/flush") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تم تفريغ DNS Cache بنجاح ✓" else "⚠️ ${res.errorMessage}"
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("تفريغ الكاش", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun IpPoolsFullPage(viewModel: TalalProViewModel, router: RouterEntity?, isDarkTheme: Boolean) {
    var poolName by remember { mutableStateOf("") }
    var ranges by remember { mutableStateOf("") }

    GenericCommandRecordsPage(
        viewModel = viewModel,
        router = router,
        title = "مجموعات العناوين (IP Pool)",
        subtitle = "إنشاء وحذف نطاقات توزيع IP للمشتركين",
        icon = Icons.Default.Pool,
        accent = Color(0xFF64748B),
        printCommand = "/ip/pool/print",
        isDarkTheme = isDarkTheme,
        removeBasePath = "/ip/pool"
    ) { onRefresh ->
        ToolSectionCard(isDarkTheme = isDarkTheme) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = poolName, onValueChange = { poolName = it }, label = { Text("اسم النطاق") }, singleLine = true, modifier = Modifier.weight(0.9f))
                OutlinedTextField(value = ranges, onValueChange = { ranges = it }, label = { Text("المدى (10.10.0.2-10.10.0.254)") }, singleLine = true, modifier = Modifier.weight(1.3f))
            }
            Button(
                onClick = {
                    if (poolName.isNotBlank() && ranges.isNotBlank()) {
                        viewModel.executeSpecialToolCommand(router, "/ip/pool/add =name=${poolName.trim()} =ranges=${ranges.trim()}") { res ->
                            viewModel.snackbarMessage.value = if (res.isSuccess) "تمت إضافة المجموعة ✓" else "⚠️ ${res.errorMessage}"
                            poolName = ""; ranges = ""
                            onRefresh()
                        }
                    }
                },
                enabled = poolName.isNotBlank() && ranges.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إضافة IP Pool", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
