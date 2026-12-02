package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardTemplateEntity
import com.example.data.model.HotspotProfileEntity
import com.example.data.model.HotspotUserEntity
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.components.SysRoyalNavy

private enum class HotspotSourceFilter(val label: String) {
    ALL("جميع الكروت من الراوتر"),
    ONLINE("المتصلون الآن فقط"),
    ACTIVE("الكروت المفعلة فقط"),
    DISABLED("الكروت المعطلة فقط"),
    USED("الكروت المستخدمة"),
    UNUSED("الكروت الجديدة (غير مستخدمة)")
}

private enum class HotspotSearchField(val label: String) {
    ALL("الكل (بحث شامل)"),
    SERIAL("الرقم التسلسلي"),
    USERNAME("اسم المستخدم"),
    PASSWORD("كلمة المرور"),
    PROFILE("البروفايل"),
    COMMENT("التعليق / MAC")
}

@Composable
fun HotspotCardsSection(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    routers: List<RouterEntity>,
    users: List<HotspotUserEntity>,
    profiles: List<HotspotProfileEntity>,
    cardTemplates: List<CardTemplateEntity>,
    isDarkTheme: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectRouter: (RouterEntity) -> Unit,
    onSyncRouter: () -> Unit,
    onAddUserClick: () -> Unit,
    onEditUser: (HotspotUserEntity) -> Unit,
    onChangeProfile: (HotspotUserEntity) -> Unit,
    onRenewUser: (HotspotUserEntity) -> Unit,
    onToggleUser: (HotspotUserEntity, Boolean) -> Unit,
    onPreviewUser: (HotspotUserEntity) -> Unit,
    onDeleteUser: (HotspotUserEntity) -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF263B66) else Color(0xFFDCE6F4)
    val rowAltBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else SysBrightBlue

    var sourceFilter by remember { mutableStateOf(HotspotSourceFilter.ALL) }
    var selectedProfileFilter by remember { mutableStateOf<String?>(null) }
    var searchField by remember { mutableStateOf(HotspotSearchField.ALL) }
    var pageSize by remember { mutableStateOf(100) } // 0 = All
    var currentPage by remember { mutableStateOf(1) }

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var sourceMenuOpen by remember { mutableStateOf(false) }
    var routerMenuOpen by remember { mutableStateOf(false) }
    var fieldMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var pageSizeMenuOpen by remember { mutableStateOf(false) }

    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showBatchLimitsDialog by remember { mutableStateOf(false) }
    var showBatchProfileDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var rowSheetUser by remember { mutableStateOf<HotspotUserEntity?>(null) }

    val filteredUsers = remember(users, sourceFilter, selectedProfileFilter, searchField, searchQuery) {
        users.filter { u ->
            val matchSource = when {
                selectedProfileFilter != null -> u.profile.equals(selectedProfileFilter, ignoreCase = true)
                sourceFilter == HotspotSourceFilter.ALL -> true
                sourceFilter == HotspotSourceFilter.ONLINE -> u.isOnline
                sourceFilter == HotspotSourceFilter.ACTIVE -> !u.isDisabled
                sourceFilter == HotspotSourceFilter.DISABLED -> u.isDisabled
                sourceFilter == HotspotSourceFilter.USED ->
                    u.uptime.isNotBlank() && u.uptime != "0s" && u.uptime != "00:00:00"
                sourceFilter == HotspotSourceFilter.UNUSED ->
                    u.uptime.isBlank() || u.uptime == "0s" || u.uptime == "00:00:00"
                else -> true
            }
            if (!matchSource) return@filter false
            val q = searchQuery.trim()
            if (q.isBlank()) return@filter true
            val sn = hotspotSerialOf(u)
            when (searchField) {
                HotspotSearchField.ALL -> u.name.contains(q, true) ||
                    u.password.contains(q, true) ||
                    u.profile.contains(q, true) ||
                    sn.contains(q, true) ||
                    u.comment.contains(q, true) ||
                    u.macAddress.contains(q, true)
                HotspotSearchField.SERIAL -> sn.contains(q, true) || u.comment.contains(q, true)
                HotspotSearchField.USERNAME -> u.name.contains(q, true)
                HotspotSearchField.PASSWORD -> u.password.contains(q, true)
                HotspotSearchField.PROFILE -> u.profile.contains(q, true)
                HotspotSearchField.COMMENT -> u.comment.contains(q, true) || u.macAddress.contains(q, true)
            }
        }
    }

    val effectivePageSize = if (pageSize <= 0) filteredUsers.size.coerceAtLeast(1) else pageSize
    val totalPages = ((filteredUsers.size + effectivePageSize - 1) / effectivePageSize).coerceAtLeast(1)
    LaunchedEffect(totalPages) {
        if (currentPage > totalPages) currentPage = totalPages
        if (currentPage < 1) currentPage = 1
    }
    LaunchedEffect(searchQuery, sourceFilter, selectedProfileFilter, pageSize) {
        currentPage = 1
    }

    val pageCards = remember(filteredUsers, currentPage, effectivePageSize) {
        if (filteredUsers.isEmpty()) emptyList()
        else {
            val from = (currentPage - 1) * effectivePageSize
            val to = minOf(from + effectivePageSize, filteredUsers.size)
            if (from < filteredUsers.size) filteredUsers.subList(from, to) else emptyList()
        }
    }

    val selectedCards = remember(users, selectedIds) {
        users.filter { selectedIds.contains(it.id) }
    }
    val allPageSelected = pageCards.isNotEmpty() && pageCards.all { selectedIds.contains(it.id) }

    val tableHScroll = rememberScrollState()
    val toolbarHScroll = rememberScrollState()

    fun requireSelectionOrNotify(onReady: () -> Unit) {
        if (selectedCards.isEmpty()) {
            viewModel.snackbarMessage.value = "يرجى تحديد كرت هوتسبوت واحد على الأقل من الجدول أولاً"
        } else {
            onReady()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 560.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isCompactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        // 1. Source Filter Dropdown + Router Sync Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { sourceMenuOpen = true }
                        .testTag("hs_cards_source_dropdown")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedProfileFilter?.let { "بروفايل الهوتسبوت: $it" } ?: sourceFilter.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "اختيار مصدر كروت الهوتسبوت", tint = subtitleColor)
                    }
                }
                DropdownMenu(expanded = sourceMenuOpen, onDismissRequest = { sourceMenuOpen = false }) {
                    HotspotSourceFilter.entries.forEach { sf ->
                        DropdownMenuItem(
                            text = { Text(sf.label) },
                            onClick = {
                                selectedProfileFilter = null
                                sourceFilter = sf
                                sourceMenuOpen = false
                            }
                        )
                    }
                    if (profiles.isNotEmpty()) {
                        HorizontalDivider()
                        profiles.forEach { prof ->
                            DropdownMenuItem(
                                text = { Text("بروفايل: ${prof.name}") },
                                onClick = {
                                    selectedProfileFilter = prof.name
                                    sourceMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            Box {
                FilledTonalIconButton(
                    onClick = {
                        if (routers.size > 1) routerMenuOpen = true else onSyncRouter()
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accentBlue.copy(alpha = 0.14f),
                        contentColor = accentBlue
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hs_cards_router_btn")
                ) {
                    Icon(Icons.Default.Router, contentDescription = "الراوتر / تحديث")
                }
                DropdownMenu(expanded = routerMenuOpen, onDismissRequest = { routerMenuOpen = false }) {
                    routers.forEach { r ->
                        DropdownMenuItem(
                            text = { Text(r.name.ifBlank { r.host }, fontWeight = if (r.id == router?.id) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { onSelectRouter(r); routerMenuOpen = false }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("سحب كروت الهوتسبوت الآن", fontWeight = FontWeight.Bold, color = SysBrightBlue) },
                        onClick = { routerMenuOpen = false; onSyncRouter() }
                    )
                }
            }
        }

        // 2. Search Field Mode Selector
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { fieldMenuOpen = true }
                    .testTag("hs_cards_field_dropdown")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = searchField.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = titleColor
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "حقل البحث", tint = subtitleColor)
                }
            }
            DropdownMenu(expanded = fieldMenuOpen, onDismissRequest = { fieldMenuOpen = false }) {
                HotspotSearchField.entries.forEach { f ->
                    DropdownMenuItem(
                        text = { Text(f.label) },
                        onClick = { searchField = f; fieldMenuOpen = false }
                    )
                }
            }
        }

        // 3. Search Bar + Search Button + Download/Export Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("بحث", fontSize = 13.sp, color = subtitleColor) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "مسح البحث", tint = subtitleColor)
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedBorderColor = SysBrightBlue,
                    unfocusedBorderColor = cardBorder,
                    focusedTextColor = titleColor,
                    unfocusedTextColor = titleColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hs_cards_search_input")
            )

            OutlinedIconButton(
                onClick = { currentPage = 1 },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SysDeepBlue.copy(alpha = 0.55f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("hs_cards_search_btn")
            ) {
                Icon(Icons.Default.Search, contentDescription = "تنفيذ البحث", tint = accentBlue)
            }

            FilledIconButton(
                onClick = { showExportDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = SysDeepBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("hs_cards_export_btn")
            ) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "تصدير كروت الهوتسبوت")
            }
        }

        // 4. Strictly Hotspot Horizontal Action Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(toolbarHScroll),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                OutlinedIconButton(
                    onClick = { moreMenuOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = cardBg),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hs_cards_more_btn")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "خيارات إضافية", tint = titleColor)
                }
                DropdownMenu(expanded = moreMenuOpen, onDismissRequest = { moreMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("إضافة كرت هوتسبوت واحد") },
                        leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                        onClick = { moreMenuOpen = false; onAddUserClick() }
                    )
                    DropdownMenuItem(
                        text = { Text("تحديد كل الصفحة (${pageCards.size})") },
                        leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                        onClick = {
                            selectedIds = selectedIds + pageCards.map { it.id }
                            moreMenuOpen = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تحديد الكل المصفى (${filteredUsers.size})") },
                        leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
                        onClick = {
                            selectedIds = filteredUsers.map { it.id }.toSet()
                            moreMenuOpen = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("إلغاء التحديد") },
                        leadingIcon = { Icon(Icons.Default.Deselect, contentDescription = null) },
                        onClick = { selectedIds = emptySet(); moreMenuOpen = false }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("تفعيل المحدد (${selectedCards.size})", color = SysEmerald, fontWeight = FontWeight.Bold) },
                        onClick = {
                            moreMenuOpen = false
                            requireSelectionOrNotify {
                                router?.let { viewModel.batchToggleHotspotCards(it, selectedCards, true) }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تعطيل المحدد (${selectedCards.size})", color = SysCrimson, fontWeight = FontWeight.Bold) },
                        onClick = {
                            moreMenuOpen = false
                            requireSelectionOrNotify {
                                router?.let { viewModel.batchToggleHotspotCards(it, selectedCards, false) }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تصفير عدادات المحدد", color = SysBrightBlue, fontWeight = FontWeight.Bold) },
                        onClick = {
                            moreMenuOpen = false
                            requireSelectionOrNotify {
                                router?.let { viewModel.batchResetHotspotCounters(it, selectedCards) }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تجديد المحدد", color = SysDeepBlue, fontWeight = FontWeight.Bold) },
                        onClick = {
                            moreMenuOpen = false
                            requireSelectionOrNotify {
                                val targetProf = selectedCards.firstOrNull()?.profile ?: profiles.firstOrNull()?.name ?: "default"
                                router?.let { viewModel.batchRenewHotspotCards(it, selectedCards, targetProf) }
                            }
                        }
                    )
                }
            }

            FilledIconButton(
                onClick = onSyncRouter,
                shape = RoundedCornerShape(12.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = SysDeepBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("hs_cards_refresh_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "تحديث كروت الهوتسبوت")
            }

            HotspotToolbarActionPill(
                label = "حذف",
                icon = Icons.Default.DeleteOutline,
                bgColor = Color(0xFFEF4444),
                testTag = "hs_action_delete",
                onClick = { requireSelectionOrNotify { showBatchDeleteConfirm = true } }
            )

            HotspotToolbarActionPill(
                label = "تغيير حدود الاستهلاك",
                icon = Icons.Default.Lock,
                bgColor = Color(0xFFF59E0B),
                testTag = "hs_action_limits",
                onClick = { requireSelectionOrNotify { showBatchLimitsDialog = true } }
            )

            HotspotToolbarActionPill(
                label = "تغيير بروفايل الهوتسبوت",
                icon = Icons.Default.Tune,
                bgColor = Color(0xFF2AA8A1),
                testTag = "hs_action_profile",
                onClick = { requireSelectionOrNotify { showBatchProfileDialog = true } }
            )
        }

        if (selectedIds.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentBlue.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تم تحديد ${selectedIds.size} كرت من أصل ${filteredUsers.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentBlue
                    )
                    Text(
                        text = "إلغاء التحديد",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SysCrimson,
                        modifier = Modifier
                            .clickable { selectedIds = emptySet() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 5. Synced Horizontal & Vertical Scrollable Hotspot Data Table
        val tableModifier = if (isCompactHeight) {
            Modifier
                .fillMaxWidth()
                .height(260.dp)
        } else {
            Modifier
                .weight(1f)
                .heightIn(min = 160.dp)
                .fillMaxWidth()
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
            modifier = tableModifier
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(SysDeepBlue, SysBrightBlue)))
                        .horizontalScroll(tableHScroll)
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                        Checkbox(
                            checked = allPageSelected,
                            onCheckedChange = { checked ->
                                val pageIds = pageCards.map { it.id }.toSet()
                                selectedIds = if (checked) selectedIds + pageIds else selectedIds - pageIds
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color.White,
                                uncheckedColor = Color.White.copy(alpha = 0.8f),
                                checkmarkColor = SysDeepBlue
                            ),
                            modifier = Modifier.testTag("hs_table_select_all")
                        )
                    }
                    HotspotHeaderCell("الحالة", 92.dp)
                    HotspotHeaderCell("الرقم التسلسلي", 96.dp)
                    HotspotHeaderCell("اسم المستخدم", 118.dp)
                    HotspotHeaderCell("كلمة المرور", 104.dp)
                    HotspotHeaderCell("البروفايل", 108.dp)
                    HotspotHeaderCell("الوقت المسموح", 98.dp)
                    HotspotHeaderCell("التنزيل المسموح", 106.dp)
                    HotspotHeaderCell("الوقت المستخدم", 98.dp)
                    HotspotHeaderCell("التحميل + الرفع", 108.dp)
                    HotspotHeaderCell("الوقت المتبقي", 98.dp)
                    HotspotHeaderCell("إجراءات", 180.dp)
                }

                if (pageCards.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WifiOff, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(44.dp))
                            Text("لا توجد كروت هوتسبوت مطابقة للعرض", fontWeight = FontWeight.Bold, color = titleColor)
                            Text("جرّب تغيير البحث أو اضغط تحديث لسحب الكروت من الهوتسبوت", fontSize = 11.sp, color = subtitleColor, textAlign = TextAlign.Center)
                            Button(
                                onClick = onAddUserClick,
                                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة كرت هوتسبوت", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(pageCards.indices.toList(), key = { idx -> pageCards[idx].id }) { idx ->
                            val user = pageCards[idx]
                            val isSelected = selectedIds.contains(user.id)
                            val rowBg = when {
                                isSelected -> accentBlue.copy(alpha = if (isDarkTheme) 0.18f else 0.09f)
                                idx % 2 == 1 -> rowAltBg
                                else -> cardBg
                            }
                            val statusLabel = when {
                                user.isDisabled -> "معطل"
                                user.isOnline -> "متصل الآن"
                                else -> "تم التفعيل"
                            }
                            val statusColor = when {
                                user.isDisabled -> SysCrimson
                                user.isOnline -> SysBrightBlue
                                else -> Color(0xFF0F766E)
                            }

                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .clickable { rowSheetUser = user }
                                        .horizontalScroll(tableHScroll)
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedIds = if (checked) selectedIds + user.id else selectedIds - user.id
                                            }
                                        )
                                    }

                                    Box(modifier = Modifier.width(92.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = statusLabel,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }

                                    HotspotBodyCell(hotspotSerialOf(user), 96.dp, subtitleColor)
                                    HotspotBodyCell(user.name, 118.dp, titleColor, bold = true)
                                    HotspotBodyCell(user.password, 104.dp, subtitleColor)
                                    HotspotBodyCell(user.profile, 108.dp, accentBlue, bold = true)
                                    HotspotBodyCell(formatHotspotLimitUptime(user.limitUptime), 98.dp, titleColor)
                                    HotspotBodyCell(formatHotspotLimitBytes(user.limitBytesTotal), 106.dp, titleColor)
                                    HotspotBodyCell(formatHotspotUsedUptime(user.uptime), 98.dp, subtitleColor)
                                    HotspotBodyCell(formatHotspotUsedTraffic(user.bytesIn, user.bytesOut), 108.dp, subtitleColor, bold = true)
                                    HotspotBodyCell(formatHotspotRemainingTime(user.limitUptime, user.uptime), 98.dp, accentBlue)

                                    Row(
                                        modifier = Modifier.width(180.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { onPreviewUser(user) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Visibility, contentDescription = "معاينة", tint = accentBlue, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(onClick = { onEditUser(user) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = titleColor, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(onClick = { onToggleUser(user, user.isDisabled) }, modifier = Modifier.size(36.dp)) {
                                            Icon(
                                                imageVector = if (user.isDisabled) Icons.Default.PlayArrow else Icons.Default.Pause,
                                                contentDescription = if (user.isDisabled) "تفعيل" else "تعطيل",
                                                tint = if (user.isDisabled) SysEmerald else Color(0xFFD97706),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(onClick = { onRenewUser(user) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Autorenew, contentDescription = "تجديد", tint = SysBrightBlue, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(onClick = { onDeleteUser(user) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = SysCrimson, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                                HorizontalDivider(color = cardBorder.copy(alpha = 0.65f))
                            }
                        }
                    }
                }
            }
        }

        // 6. Footer Row 1: Stats Insight + Total Count + Page Size
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    OutlinedButton(
                        onClick = { pageSizeMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (pageSize <= 0) "الكل" else "$pageSize", fontWeight = FontWeight.Bold, color = titleColor)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "عدد الصفوف", tint = subtitleColor, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = pageSizeMenuOpen, onDismissRequest = { pageSizeMenuOpen = false }) {
                        listOf(25, 50, 100, 250, 0).forEach { sizeOption ->
                            DropdownMenuItem(
                                text = { Text(if (sizeOption == 0) "عرض الكل" else "$sizeOption كرت") },
                                onClick = { pageSize = sizeOption; pageSizeMenuOpen = false }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(16.dp))
                    Text("عرض", fontSize = 12.sp, color = titleColor, fontWeight = FontWeight.SemiBold)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rowAltBg,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Text(
                        text = "${filteredUsers.size}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onSyncRouter() }
                ) {
                    Text("العدد", fontSize = 12.sp, color = titleColor, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Default.Refresh, contentDescription = "تحديث العدد", tint = titleColor, modifier = Modifier.size(16.dp))
                }

                FilledTonalIconButton(
                    onClick = { showStatsDialog = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accentBlue.copy(alpha = 0.14f),
                        contentColor = accentBlue
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hs_cards_stats_btn")
                ) {
                    Icon(Icons.Default.TipsAndUpdates, contentDescription = "إحصائيات كروت الهوتسبوت")
                }
            }
        }

        // 7. Footer Row 2: Pagination Controls
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalIconButton(
                    onClick = { currentPage = 1 },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.LastPage, contentDescription = "الصفحة الأولى")
                }
                FilledTonalIconButton(
                    onClick = { if (currentPage > 1) currentPage-- },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الصفحة السابقة")
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = rowAltBg,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Text(
                        text = "$currentPage / $totalPages",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = { if (currentPage < totalPages) currentPage++ },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الصفحة التالية")
                }
                FilledTonalIconButton(
                    onClick = { currentPage = totalPages },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.FirstPage, contentDescription = "الصفحة الأخيرة")
                }
            }
        }
        }
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = cardBg,
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = SysCrimson, modifier = Modifier.size(32.dp)) },
            title = { Text("حذف كروت الهوتسبوت المحددة", fontWeight = FontWeight.Bold, color = titleColor) },
            text = {
                Text(
                    "هل أنت متأكد من حذف ${selectedCards.size} كرت هوتسبوت محدد نهائياً من راوتر المايكروتيك؟",
                    color = subtitleColor
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        router?.let { r -> viewModel.batchDeleteHotspotCards(r, selectedCards) }
                        selectedIds = emptySet()
                        showBatchDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysCrimson),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("حذف الكل الآن", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showBatchDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء", color = titleColor)
                }
            }
        )
    }

    if (showBatchLimitsDialog) {
        HotspotBatchLimitsDialog(
            selectedUsers = selectedCards,
            isDarkTheme = isDarkTheme,
            onDismiss = { showBatchLimitsDialog = false },
            onApplyLimits = { up, bytes, reset ->
                router?.let { r -> viewModel.batchUpdateHotspotLimits(r, selectedCards, up, bytes, reset) }
                showBatchLimitsDialog = false
            },
            onResetCountersOnly = {
                router?.let { r -> viewModel.batchResetHotspotCounters(r, selectedCards) }
                showBatchLimitsDialog = false
            }
        )
    }

    if (showBatchProfileDialog) {
        HotspotBatchProfileDialog(
            selectedCount = selectedCards.size,
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            onDismiss = { showBatchProfileDialog = false },
            onApplyProfile = { chosenProfile ->
                router?.let { r -> viewModel.batchChangeHotspotProfile(r, selectedCards, chosenProfile) }
                showBatchProfileDialog = false
            },
            onCreateProfileAndApply = { name, rateLimit, shared, timeout ->
                router?.let { r ->
                    viewModel.addHotspotPackage(r, name, rateLimit, shared, timeout)
                    viewModel.batchChangeHotspotProfile(r, selectedCards, name)
                }
                showBatchProfileDialog = false
            }
        )
    }

    if (showStatsDialog) {
        HotspotCardsStatsDialog(
            allUsers = users,
            filteredUsers = filteredUsers,
            isDarkTheme = isDarkTheme,
            onDismiss = { showStatsDialog = false }
        )
    }

    if (showExportDialog) {
        val targetList = if (selectedCards.isNotEmpty()) selectedCards else filteredUsers
        HotspotExportCardsDialog(
            cardsToExport = targetList,
            templates = cardTemplates,
            isDarkTheme = isDarkTheme,
            onDismiss = { showExportDialog = false }
        )
    }

    rowSheetUser?.let { card ->
        HotspotRowActionSheet(
            card = card,
            isDarkTheme = isDarkTheme,
            onDismiss = { rowSheetUser = null },
            onPreview = { onPreviewUser(card) },
            onEdit = { onEditUser(card) },
            onChangeProfile = { onChangeProfile(card) },
            onRenew = { onRenewUser(card) },
            onResetCounters = { router?.let { r -> viewModel.batchResetHotspotCounters(r, listOf(card)) } },
            onToggle = { onToggleUser(card, card.isDisabled) },
            onDelete = { onDeleteUser(card) }
        )
    }
}

@Composable
private fun HotspotToolbarActionPill(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun HotspotHeaderCell(text: String, width: Dp) {
    Text(
        text = text,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun HotspotBodyCell(
    text: String,
    width: Dp,
    color: Color,
    bold: Boolean = false
) {
    Text(
        text = text,
        color = color,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}
