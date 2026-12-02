package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.MikroTikResponse
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.components.SysRoyalNavy

enum class ToolPageRoute(
    val title: String,
    val subtitle: String,
    val accent: Color
) {
    PACKAGES("إدارة الباقات الشاملة", "إضافة، تعديل، استيراد، وحذف باقات الشبكة", SysBrightBlue),
    VLANS("إدارة الفيلانات (VLANs)", "إنشاء وتعديل وتعيين عناوين IP للفيلانات", SysDeepBlue),
    LOGS("سجل النظام والمشاكل", "سجلات الراوتر والتطبيق مترجمة للعربية", SysEmerald),
    PPPOE("حسابات البروبانـد (PPPoE)", "إدارة المشتركين والجلسات النشطة والباقات", SysAmber),
    HTML_DIR("مجلد HTML للهوتسبوت", "تخصيص مسار صفحة الدخول لكل سيرفر", SysEmerald),
    FREE_NET("تفعيل الشبكة مجاناً", "فتح أو إغلاق بوابة الكروت للجميع", Color(0xFF7C3AED)),
    BLUETOOTH_TTL("منع مشاركة الإنترنت (TTL=1)", "حظر البث عبر البلوتوث ونقطة الاتصال", SysCrimson),
    CPU_RESOURCES("المعالج والذاكرة والموارد", "فحص استهلاك CPU والرام والتخزين الحي", SysAmber),
    TRAFFIC_INTERFACES("مراقبة المرور والمنافذ", "حالة المنافذ والترافيك والتحكم بالتشغيل", SysBrightBlue),
    ROUTERBOARD("معلومات RouterBOARD", "الموديل، السيريال، وتحديث الفيرموير", SysDeepBlue),
    ACTIVE_CONNECTIONS("الاتصالات والجلسات النشطة", "متصلو الهوتسبوت واتصالات الجدار الناري", Color(0xFF7C3AED)),
    SYSTEM_HEALTH("صحة الجهاز والحرارة", "درجة الحرارة والفولتية ومستشعرات الطاقة", Color(0xFF0F766E)),
    BANDWIDTH_TEST("اختبار النطاق والسرعات", "تحليل سرعات المنافذ ونقل البيانات", SysAmber),
    PING("أداة فحص الاتصال Ping", "اختبار الاستجابة والـ Latency للعناوين", SysBrightBlue),
    QUEUES("إدارة النطاق الترددي (Queues)", "إضافة وتعديل وتحديد سرعات العملاء", Color(0xFFDB2777)),
    TORCH("مراقب الاتصالات (Torch)", "فحص الجلسات والاتصالات الحية في الجدار الناري", Color(0xFF7C3AED)),
    NETWATCH("مراقبة العقد (Netwatch)", "مراقبة توفر السيرفرات والأبراج تلقائياً", SysCrimson),
    GRAPHING("الرسوم البيانية (Graphing)", "إدارة مراقبة الترافيك بالرسوم البيانية", Color(0xFF0284C7)),
    EMAIL_TOOL("إعدادات البريد (E-mail)", "تهيئة SMTP وإرسال رسالة تجريبية", Color(0xFF64748B)),
    NEIGHBORS("الأجهزة المجاورة (Neighbor)", "اكتشاف أجهزة الشبكة والأبراج المتصلة", SysCrimson),
    SMS_TOOL("إدارة وإرسال SMS", "صندوق الوارد وإرسال رسائل من الراوتر", Color(0xFF7C3AED)),
    FILES_FETCH("إدارة الملفات وجلب الروابط", "عرض ملفات الراوتر وتنفيذ Fetch", SysEmerald),
    FIREWALL_NAT("جدار الحماية - قواعد NAT", "إضافة وإدارة قواعد التوجيه والمشاركة", SysAmber),
    FIREWALL_FILTER("جدار الحماية - التصفية", "إدارة قواعد القبول والحظر (Filter)", SysCrimson),
    BLOCKED_SITES("المواقع المحجوبة (DNS Static)", "حجب النطاقات والمواقع الضارة على الشبكة", SysBrightBlue),
    FIREWALL_MANGLE("جدار الحماية - Mangle", "تعديل الحزم وعلامات التوجيه والـ TTL", SysEmerald),
    FIREWALL_LAYER7("بروتوكولات Layer7", "فلترة التطبيقات والمحتوى بتعبيرات Regex", Color(0xFF7C3AED)),
    WHITELIST("القائمة البيضاء (Whitelist)", "إدارة العناوين المسموحة دائماً بالعبور", SysEmerald),
    BLACKLIST("القائمة السوداء (Blacklist)", "إدارة العناوين والأجهزة المحظورة", SysCrimson),
    SYSTEM_USERS("المستخدمون والصلاحيات", "إدارة حسابات مدراء الراوتر ومجموعاتهم", SysBrightBlue),
    BACKUP_POWER("النسخ الاحتياطي والطاقة والسحابة", "نسخ احتياطي، Cloud DDNS، وإدارة التشغيل", SysDeepBlue),
    DHCP_SERVERS("خوادم DHCP Server", "عرض وإدارة خوادم توزيع العناوين", SysAmber),
    IP_ADDRESSES("عناوين IP على المنافذ", "إضافة وتعديل وحذف عناوين الشبكة", SysEmerald),
    DHCP_LEASES("توزيع العناوين (Leases)", "الأجهزة المتصلة وتثبيت IP أو إزالة العقد", Color(0xFFDB2777)),
    DHCP_CLIENT("عميل المزود (DHCP Client)", "حالة المزود وتجديد الـ IP الخارجي", Color(0xFF7C3AED)),
    DNS_SETTINGS("إعدادات خادم DNS", "ضبط خوادم DNS وتفريغ الكاش", Color(0xFF0284C7)),
    IP_POOLS("مجموعات العناوين (IP Pool)", "إنشاء وإدارة نطاقات توزيع IP", Color(0xFF64748B)),
    ARP_TABLE("جدول العناوين الفيزيائية (ARP)", "ربط IP بـ MAC وتنظيف الجدول", SysBrightBlue),
    UM_MANAGER_PRO("تثبيت وإعداد اليوزرمانجر الشامل", "فحص، تنصيب، تهيئة RADIUS، وإدارة قاعدة البيانات v6/v7", Color(0xFF0F766E)),
    SCRIPTS_MANAGER("مدير السكربتات والمهام (Scripts)", "عرض الوظائف، تشغيل، إضافة، تعديل، وحذف السكربتات والجدولة", Color(0xFF7C3AED))
}

@Composable
internal fun toolCardBg(isDark: Boolean): Color = if (isDark) Color(0xFF13203C) else Color.White

@Composable
internal fun toolCardBorder(isDark: Boolean): Color = if (isDark) Color(0xFF23355A) else Color(0xFFE2E8F0)

@Composable
internal fun toolInnerBg(isDark: Boolean): Color = if (isDark) Color(0xFF0F1A33) else Color(0xFFF8FAFF)

@Composable
internal fun toolTitleColor(isDark: Boolean): Color = if (isDark) Color.White else SysRoyalNavy

@Composable
internal fun toolSubtitleColor(isDark: Boolean): Color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

@Composable
fun ToolSectionCard(
    isDarkTheme: Boolean,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = toolCardBg(isDarkTheme),
        border = BorderStroke(1.dp, borderColor ?: toolCardBorder(isDarkTheme)),
        shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun ToolPageHeaderBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isDarkTheme: Boolean,
    isBusy: Boolean = false,
    onRefresh: (() -> Unit)? = null
) {
    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f))
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = toolTitleColor(isDarkTheme))
                    Text(subtitle, fontSize = 11.sp, color = toolSubtitleColor(isDarkTheme), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onRefresh != null) {
                FilledTonalIconButton(
                    onClick = onRefresh,
                    enabled = !isBusy,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accent.copy(alpha = 0.14f),
                        contentColor = accent
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث البيانات")
                    }
                }
            }
        }
    }
}

@Composable
fun ToolStatusBadge(
    label: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ToolLoadingCard(
    accent: Color,
    isDarkTheme: Boolean,
    message: String = "جاري جلب البيانات الحية من الراوتر..."
) {
    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(color = accent)
            Text(message, fontSize = 12.sp, color = toolSubtitleColor(isDarkTheme))
        }
    }
}

@Composable
fun ToolErrorCard(
    errorMessage: String,
    isDarkTheme: Boolean,
    onRetry: (() -> Unit)? = null
) {
    ToolSectionCard(
        isDarkTheme = isDarkTheme,
        borderColor = SysCrimson.copy(alpha = 0.45f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = SysCrimson)
            Text(errorMessage, fontSize = 12.sp, color = SysCrimson, modifier = Modifier.weight(1f))
        }
        if (onRetry != null) {
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, SysCrimson.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("إعادة المحاولة", color = SysCrimson, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ToolEmptyCard(
    message: String,
    isDarkTheme: Boolean
) {
    ToolSectionCard(isDarkTheme = isDarkTheme) {
        Text(
            text = message,
            fontSize = 12.sp,
            color = toolSubtitleColor(isDarkTheme),
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }
}

@Composable
fun ToolKeyValueLine(
    label: String,
    value: String,
    isDarkTheme: Boolean,
    mono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = toolSubtitleColor(isDarkTheme)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.ifBlank { "-" },
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = toolTitleColor(isDarkTheme),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun formatBytesReadable(bytesStr: String?): String {
    val bytes = bytesStr?.toLongOrNull() ?: return bytesStr ?: "0 B"
    return when {
        bytes >= 1024L * 1024L * 1024L -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

fun formatBpsReadable(bps: Long): String {
    val safe = bps.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000_000L -> String.format(java.util.Locale.ENGLISH, "%.2f Gbps", safe / 1_000_000_000.0)
        safe >= 1_000_000L -> String.format(java.util.Locale.ENGLISH, "%.2f Mbps", safe / 1_000_000.0)
        safe >= 1_000L -> String.format(java.util.Locale.ENGLISH, "%.1f Kbps", safe / 1_000.0)
        else -> "$safe bps"
    }
}

@Composable
fun GenericCommandRecordsPage(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    printCommand: String,
    isDarkTheme: Boolean,
    toggleBasePath: String? = null,
    removeBasePath: String? = null,
    addContent: (@Composable (onRefresh: () -> Unit) -> Unit)? = null
) {
    var rows by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    fun load() {
        isLoading = true
        viewModel.executeSpecialToolCommand(router, printCommand) { res ->
            isLoading = false
            if (res.isSuccess) {
                rows = res.results
                errorMsg = null
            } else {
                errorMsg = res.errorMessage ?: "تعذر الاتصال بالراوتر"
            }
        }
    }

    LaunchedEffect(router?.id, printCommand) { load() }

    val filtered = remember(rows, search) {
        if (search.isBlank()) rows
        else rows.filter { row ->
            row.values.any { it.contains(search, ignoreCase = true) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolPageHeaderBanner(
            title = title,
            subtitle = "$subtitle • الإجمالي: ${rows.size}",
            icon = icon,
            accent = accent,
            isDarkTheme = isDarkTheme,
            isBusy = isLoading,
            onRefresh = { load() }
        )

        if (addContent != null) {
            addContent { load() }
        }

        if (rows.isNotEmpty()) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("بحث في السجلات...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        when {
            isLoading -> ToolLoadingCard(accent, isDarkTheme)
            errorMsg != null -> ToolErrorCard(errorMsg!!, isDarkTheme) { load() }
            filtered.isEmpty() -> ToolEmptyCard("لا توجد سجلات مطابقة حالياً على الراوتر.", isDarkTheme)
            else -> {
                filtered.take(100).forEachIndexed { idx, row ->
                    val id = row[".id"] ?: ""
                    val disabled = row["disabled"] == "true"
                    val headerText = row["name"]
                        ?: row["comment"]?.takeIf { it.isNotBlank() }
                        ?: row["address"]
                        ?: row["dst-address"]
                        ?: row["src-address"]
                        ?: row["user"]
                        ?: row["host"]
                        ?: "سجل #${idx + 1}"

                    ToolSectionCard(
                        isDarkTheme = isDarkTheme,
                        borderColor = if (disabled) SysCrimson.copy(alpha = 0.45f) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = headerText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = toolTitleColor(isDarkTheme),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (row.containsKey("disabled")) {
                                    ToolStatusBadge(
                                        label = if (disabled) "معطل" else "مفعل",
                                        color = if (disabled) SysCrimson else SysEmerald
                                    )
                                }
                                if (toggleBasePath != null && id.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val act = if (disabled) "enable" else "disable"
                                            viewModel.executeSpecialToolCommand(router, "$toggleBasePath/$act =.id=$id") { load() }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (disabled) Icons.Default.PlayArrow else Icons.Default.Pause,
                                            contentDescription = if (disabled) "تفعيل" else "تعطيل",
                                            tint = if (disabled) SysEmerald else SysAmber
                                        )
                                    }
                                }
                                if (removeBasePath != null && id.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            viewModel.executeSpecialToolCommand(router, "$removeBasePath/remove =.id=$id") { load() }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = SysCrimson)
                                    }
                                }
                            }
                        }

                        row.entries
                            .filter { it.key != ".id" && it.key != "disabled" && it.value.isNotBlank() }
                            .take(8)
                            .forEach { (k, v) ->
                                ToolKeyValueLine(label = k, value = v, isDarkTheme = isDarkTheme, mono = true)
                            }
                    }
                }
            }
        }
    }
}
