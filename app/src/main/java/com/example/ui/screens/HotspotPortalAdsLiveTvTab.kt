package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.AlamerRouterScriptSnapshot
import com.example.data.model.RouterEntity
import com.example.ui.components.SysAmber
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun HotspotPortalAdsLiveTvTab(
    bundleDir: File,
    router: RouterEntity?,
    config: HotspotPortalConfig,
    snapshot: AlamerRouterScriptSnapshot?,
    isBusy: Boolean,
    palette: PortalStudioPalette,
    onConfigChange: (HotspotPortalConfig) -> Unit,
    onSaveAndApply: () -> Unit,
    onSyncLiveNow: () -> Unit,
    onApplyLiveTvFreeMode: (Boolean, List<String>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var notifTitle by remember { mutableStateOf("تنبيه من الإدارة") }
    var notifBody by remember { mutableStateOf("") }
    var notifStyle by remember { mutableStateOf("toast") }
    var notifPages by remember { mutableStateOf(listOf("login.html", "status.html", "ABOTALALTV4.html")) }

    var showAdDialog by remember { mutableStateOf(false) }
    var adDraftImagePath by remember { mutableStateOf("") }
    var showChannelDialog by remember { mutableStateOf(false) }
    var editingChannel by remember { mutableStateOf<PortalTvChannel?>(null) }
    var channelDraftLogo by remember { mutableStateOf("images/logo.png") }
    var channelSearch by remember { mutableStateOf("") }

    val tvHeaderLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotPortalEngine.importPickedImageIntoBundle(context, uri, bundleDir, "images/tv_logo.png")
                }
                res.onSuccess { rel ->
                    onConfigChange(config.copy(liveTv = config.liveTv.copy(headerLogoSrc = rel)))
                    onShowMessage("تم تحديث شعار صفحة البث المباشر ✓")
                }.onFailure {
                    onShowMessage("⚠️ تعذر تحميل الشعار: ${it.localizedMessage ?: "خطأ"}")
                }
            }
        }
    }

    val adImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val rel = "images/ads/ad_${System.currentTimeMillis() % 100000}.jpg"
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotPortalEngine.importPickedImageIntoBundle(context, uri, bundleDir, rel)
                }
                res.onSuccess {
                    adDraftImagePath = it
                    onShowMessage("تم إرفاق صورة الإعلان ✓")
                }.onFailure {
                    onShowMessage("⚠️ تعذر تحميل الصورة: ${it.localizedMessage ?: "خطأ"}")
                }
            }
        }
    }

    val chLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val rel = "images/channels/ch_${System.currentTimeMillis() % 100000}.png"
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    HotspotPortalEngine.importPickedImageIntoBundle(context, uri, bundleDir, rel)
                }
                res.onSuccess {
                    channelDraftLogo = it
                    onShowMessage("تم إرفاق شعار القناة ✓")
                }.onFailure {
                    onShowMessage("⚠️ تعذر تحميل الشعار: ${it.localizedMessage ?: "خطأ"}")
                }
            }
        }
    }

    val streamHosts = remember(config.liveTv) { HotspotPortalTvParser.extractStreamHostsForWalledGarden(config.liveTv) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Direct Notifications
        PortalSectionCard(
            palette = palette,
            title = "إرسال إشعارات مباشرة للمشتركين",
            subtitle = "تظهر كإشعار منبثق أو شريط تنبيه فوري في الصفحات المحددة بمجرد المزامنة"
        ) {
            OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("عنوان الإشعار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notifBody, onValueChange = { notifBody = it }, label = { Text("نص الإشعار") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("toast" to "إشعار عائم", "banner" to "شريط ثابت", "popup" to "نافذة منبثقة").forEach { (k, lbl) ->
                    FilterChip(selected = notifStyle == k, onClick = { notifStyle = k }, label = { Text(lbl, fontSize = 11.sp) })
                }
            }
            TargetPagesRow("صفحات الإشعار", notifPages, palette) { notifPages = it }
            Button(
                onClick = {
                    if (notifBody.isNotBlank()) {
                        val added = PortalDirectNotification(
                            id = "dn_${System.currentTimeMillis()}",
                            enabled = true,
                            title = notifTitle.ifBlank { "إشعار" },
                            message = notifBody.trim(),
                            style = notifStyle,
                            targetPages = notifPages
                        )
                        onConfigChange(config.copy(directNotifications = listOf(added) + config.directNotifications))
                        notifBody = ""
                        onShowMessage("تمت إضافة الإشعار — اضغط مزامنة فورية لإرساله للراوتر ✓")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("إضافة الإشعار للقائمة", color = Color.White, fontWeight = FontWeight.Bold) }

            config.directNotifications.forEachIndexed { idx, n ->
                Surface(shape = RoundedCornerShape(10.dp), color = palette.innerBg, modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = n.enabled, onCheckedChange = { on ->
                            val next = config.directNotifications.toMutableList()
                            next[idx] = n.copy(enabled = on)
                            onConfigChange(config.copy(directNotifications = next))
                        })
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(n.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                            Text(n.message, fontSize = 11.sp, color = palette.subtitleColor, maxLines = 2)
                        }
                        IconButton(onClick = {
                            onConfigChange(config.copy(directNotifications = config.directNotifications.filterNot { it.id == n.id }))
                        }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الإشعار", tint = SysCrimson)
                        }
                    }
                }
            }
        }

        // 2. Luxury Promo Image Ads
        PortalSectionCard(
            palette = palette,
            title = "إعلانات الصور والعروض الفخمة (${config.promoAds.size})",
            subtitle = "رفع صور إعلانية من الاستوديو وعرضها أعلى أو وسط أو أسفل أي صفحة"
        ) {
            OutlinedButton(
                onClick = { adDraftImagePath = ""; showAdDialog = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إنشاء إعلان مصور جديد", fontWeight = FontWeight.Bold)
            }
            config.promoAds.forEachIndexed { idx, ad ->
                Surface(shape = RoundedCornerShape(10.dp), color = palette.innerBg, modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = ad.enabled, onCheckedChange = { on ->
                            val next = config.promoAds.toMutableList()
                            next[idx] = ad.copy(enabled = on)
                            onConfigChange(config.copy(promoAds = next))
                        })
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(ad.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                            Text("الموضع: ${ad.placement} • ${ad.imageRelPath.ifBlank { "نصي" }}", fontSize = 10.sp, color = palette.subtitleColor)
                        }
                        IconButton(onClick = {
                            onConfigChange(config.copy(promoAds = config.promoAds.filterNot { it.id == ad.id }))
                        }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الإعلان", tint = SysCrimson)
                        }
                    }
                }
            }
        }

        // 3. Live TV (ABOTALALTV4.html) + Free Access vs Card Deducted Toggle
        PortalSectionCard(
            palette = palette,
            title = "التحكم الكامل بصفحة البث المباشر (ABOTALALTV4.html)",
            subtitle = "تبديل مجانية البث في المايكروتيك، الثيم، النصوص، وإدارة ${config.liveTv.channels.size} قناة"
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (config.liveTv.freeLiveTvEnabled) SysEmerald.copy(alpha = 0.14f) else SysAmber.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth().border(1.dp, if (config.liveTv.freeLiveTvEnabled) SysEmerald else SysAmber, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (config.liveTv.freeLiveTvEnabled) "📺 البث المباشر مجاني (بدون خصم من الكرت)" else "💳 البث المباشر يخصم من رصيد الكرت",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (config.liveTv.freeLiveTvEnabled) SysEmerald else palette.titleColor
                            )
                            Text(
                                "قواعد Walled Garden في الراوتر: ${snapshot?.walledGardenTvCount ?: 0} • مضيفو القنوات: ${streamHosts.size}",
                                fontSize = 10.sp,
                                color = palette.subtitleColor
                            )
                        }
                        Switch(
                            checked = config.liveTv.freeLiveTvEnabled,
                            onCheckedChange = { on -> onConfigChange(config.copy(liveTv = config.liveTv.copy(freeLiveTvEnabled = on))) },
                            modifier = Modifier.testTag("portal_free_livetv_toggle")
                        )
                    }
                    Button(
                        onClick = { onApplyLiveTvFreeMode(config.liveTv.freeLiveTvEnabled, streamHosts) },
                        enabled = router != null && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = if (config.liveTv.freeLiveTvEnabled) SysEmerald else SysDeepBlue),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("portal_apply_livetv_wg_btn")
                    ) {
                        Text(
                            if (config.liveTv.freeLiveTvEnabled) "تطبيق وضع البث المجاني بالمايكروتيك (Walled Garden)" else "إيقاف الاستثناء وإرجاع الخصم من الكرت",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.liveTv.headerBrandName,
                    onValueChange = { onConfigChange(config.copy(liveTv = config.liveTv.copy(headerBrandName = it))) },
                    label = { Text("اسم الشبكة في البث") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            tvHeaderLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }.onFailure { onShowMessage("⚠️ تعذر فتح معرض الصور على هذا الجهاز") }
                    },
                    modifier = Modifier.heightIn(min = 56.dp)
                ) { Text("تغيير الشعار", fontSize = 11.sp) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = config.liveTv.themeTemplate == "modern_grid",
                    onClick = { onConfigChange(config.copy(liveTv = config.liveTv.copy(themeTemplate = "modern_grid"))) },
                    label = { Text("ثيم الشبكة الحديث") }
                )
                FilterChip(
                    selected = config.liveTv.themeTemplate == "sport_dark",
                    onClick = { onConfigChange(config.copy(liveTv = config.liveTv.copy(themeTemplate = "sport_dark"))) },
                    label = { Text("الثيم الرياضي الداكن") }
                )
            }
            PortalToggleRow("تفعيل الوضع الفاتح افتراضياً في البث", config.liveTv.defaultLightMode, palette) {
                onConfigChange(config.copy(liveTv = config.liveTv.copy(defaultLightMode = it)))
            }

            OutlinedTextField(
                value = config.liveTv.notices.joinToString("\n"),
                onValueChange = { txt ->
                    val lines = txt.lines().map { it.trim() }.filter { it.isNotBlank() }
                    onConfigChange(config.copy(liveTv = config.liveTv.copy(notices = lines)))
                },
                label = { Text("عبارات الشريط الإعلاني بالبث (سطر لكل عبارة)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.liveTv.scheduleUrl,
                    onValueChange = { onConfigChange(config.copy(liveTv = config.liveTv.copy(scheduleUrl = it))) },
                    label = { Text("رابط جدول المباريات") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.liveTv.arixUrl,
                    onValueChange = { onConfigChange(config.copy(liveTv = config.liveTv.copy(arixUrl = it))) },
                    label = { Text("رابط مشغل ARIX") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = palette.cardBorder)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("القنوات المدمجة (${config.liveTv.channels.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.titleColor)
                FilledTonalButton(
                    onClick = {
                        editingChannel = null
                        channelDraftLogo = "images/logo.png"
                        showChannelDialog = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة قناة", fontSize = 12.sp)
                }
            }
            OutlinedTextField(
                value = channelSearch,
                onValueChange = { channelSearch = it },
                label = { Text("بحث في القنوات...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val filteredChannels = remember(config.liveTv.channels, channelSearch) {
                config.liveTv.channels
                    .sortedBy { it.order }
                    .filter { channelSearch.isBlank() || it.name.contains(channelSearch, true) || it.category.contains(channelSearch, true) }
            }
            filteredChannels.take(25).forEach { ch ->
                Surface(shape = RoundedCornerShape(10.dp), color = palette.innerBg, modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ch.order}. ${ch.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                            Text("${ch.category} • ${if (ch.isExternalIntent) "ARIX Intent" else "HLS Stream"}", fontSize = 10.sp, color = palette.subtitleColor)
                        }
                        IconButton(onClick = {
                            editingChannel = ch
                            channelDraftLogo = ch.logoUrl
                            showChannelDialog = true
                        }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل القناة", tint = palette.accentBlue)
                        }
                        IconButton(onClick = {
                            val next = config.liveTv.channels.filterNot { it.id == ch.id }
                            onConfigChange(config.copy(liveTv = config.liveTv.copy(channels = next)))
                        }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف القناة", tint = SysCrimson)
                        }
                    }
                }
            }
            if (filteredChannels.size > 25) {
                Text("يتم عرض أول 25 قناة مطابقة (إجمالي ${filteredChannels.size}). استخدم البحث للوصول لأي قناة بسرعة.", fontSize = 10.sp, color = palette.subtitleColor)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onSaveAndApply, colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("حفظ التعديلات محلياً", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(onClick = onSyncLiveNow, colors = ButtonDefaults.buttonColors(containerColor = SysEmerald), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("مزامنة فورية للراوتر", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    if (showAdDialog) {
        var title by remember { mutableStateOf("عرض مميز") }
        var sub by remember { mutableStateOf("باقات جديدة بسرعات مضاعفة طوال اليوم") }
        var cta by remember { mutableStateOf("عرض الأسعار") }
        var url by remember { mutableStateOf("prices.html") }
        var place by remember { mutableStateOf("middle") }
        var pages by remember { mutableStateOf(listOf("login.html", "status.html")) }
        AlertDialog(
            onDismissRequest = { showAdDialog = false },
            containerColor = palette.cardBg,
            title = { Text("إضافة إعلان مصور", fontWeight = FontWeight.Bold, color = palette.titleColor) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                adImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }.onFailure { onShowMessage("⚠️ تعذر فتح معرض الصور على هذا الجهاز") }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (adDraftImagePath.isBlank()) "اختيار صورة الإعلان من المعرض" else "تم إرفاق: $adDraftImagePath", fontSize = 12.sp)
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الإعلان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("top" to "أعلى", "middle" to "وسط", "bottom" to "أسفل").forEach { (k, lbl) ->
                            FilterChip(selected = place == k, onClick = { place = k }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = cta, onValueChange = { cta = it }, label = { Text("نص الزر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("رابط الزر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TargetPagesRow("صفحات الإعلان", pages, palette) { pages = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ad = PortalAdItem("ad_${System.currentTimeMillis()}", true, title, sub, adDraftImagePath, cta, url, place, pages)
                    onConfigChange(config.copy(promoAds = listOf(ad) + config.promoAds))
                    showAdDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("حفظ الإعلان", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAdDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء", color = palette.titleColor)
                }
            }
        )
    }

    if (showChannelDialog) {
        val prev = editingChannel
        var name by remember(prev?.id) { mutableStateOf(prev?.name ?: "") }
        var category by remember(prev?.id) { mutableStateOf(prev?.category ?: "sport") }
        var streamUrl by remember(prev?.id) { mutableStateOf(prev?.streamUrl ?: "") }
        var isExt by remember(prev?.id) { mutableStateOf(prev?.isExternalIntent ?: false) }
        AlertDialog(
            onDismissRequest = { showChannelDialog = false },
            containerColor = palette.cardBg,
            title = { Text(if (prev == null) "إضافة قناة بث جديدة" else "تعديل ${prev.name}", fontWeight = FontWeight.Bold, color = palette.titleColor) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم القناة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("sport" to "رياضة", "news" to "أخبار", "kids" to "أطفال", "monoat" to "منوعات", "islam" to "قرآن").forEach { (k, lbl) ->
                            FilterChip(selected = category == k, onClick = { category = k }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("رابط البث (.m3u8 أو intent://)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = channelDraftLogo, onValueChange = { channelDraftLogo = it }, label = { Text("رابط أو مسار الشعار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                chLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }.onFailure { onShowMessage("⚠️ تعذر فتح معرض الصور على هذا الجهاز") }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("رفع شعار القناة من المعرض", fontSize = 11.sp)
                    }
                    PortalToggleRow("تشغيل عبر مشغل خارجي (ARIX Intent)", isExt, palette) { isExt = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && streamUrl.isNotBlank()) {
                        val list = config.liveTv.channels.toMutableList()
                        if (prev == null) {
                            list.add(PortalTvChannel("ch_${System.currentTimeMillis()}", name.trim(), category, channelDraftLogo, streamUrl.trim(), isExt, list.size + 1))
                        } else {
                            val idx = list.indexOfFirst { it.id == prev.id }
                            if (idx >= 0) list[idx] = prev.copy(name = name.trim(), category = category, logoUrl = channelDraftLogo, streamUrl = streamUrl.trim(), isExternalIntent = isExt)
                        }
                        onConfigChange(config.copy(liveTv = config.liveTv.copy(channels = list)))
                        showChannelDialog = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("حفظ القناة", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showChannelDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء", color = palette.titleColor)
                }
            }
        )
    }
}
