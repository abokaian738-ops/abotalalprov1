package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.*
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.components.A4SheetPreviewDialog
import com.example.ui.components.SysAmber
import com.example.ui.components.SysBrightBlue
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald
import com.example.ui.components.SysRoyalNavy
import com.example.ui.components.SystemMenuGridTile
import com.example.ui.components.SystemModuleBackground
import com.example.ui.components.SystemRouterMiniBar
import com.example.ui.components.SystemSubViewTopBar
import com.example.ui.utils.CardPdfGenerator

enum class HotspotSubView(val title: String) {
    GENERATOR("إضافة كروت هوتسبوت"),
    USERS("إدارة الكروت والمستخدمين"),
    PROFILES("إدارة الباقات والسرعات"),
    REPORTS("تقارير الهوتسبوت"),
    ACCOUNTS("حسابات الهوتسبوت"),
    ACTIVE("الاكتف والهوتسبوت"),
    LOGIN_PAGE("صفحة الدخول")
}

@Composable
fun HotspotScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val routers by viewModel.allRouters.collectAsState()
    val selectedRouter by viewModel.selectedHotspotRouter.collectAsState()
    val users by viewModel.hotspotUsers.collectAsState()
    val activeSessions by viewModel.hotspotActiveSessions.collectAsState()
    val profiles by viewModel.hotspotProfiles.collectAsState()
    val batches by viewModel.cardBatches.collectAsState()
    val isSyncing by viewModel.isSyncingHotspot.collectAsState()
    val cardTemplates by viewModel.cardTemplates.collectAsState()
    val lastGeneratedBatch by viewModel.lastGeneratedHotspotBatch.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val requestedTabIdx by viewModel.requestedHotspotTabIndex.collectAsState()
    var selectedSubView by remember {
        mutableStateOf(
            when (requestedTabIdx) {
                1 -> HotspotSubView.ACTIVE
                2 -> HotspotSubView.PROFILES
                3 -> HotspotSubView.GENERATOR
                else -> null
            }
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var showAddUserDialog by remember { mutableStateOf(false) }
    var showUrgentDialog by remember { mutableStateOf(false) }
    var showServiceDialog by remember { mutableStateOf(false) }
    var selectedUserForEdit by remember { mutableStateOf<HotspotUserEntity?>(null) }
    var selectedUserForProfileChange by remember { mutableStateOf<HotspotUserEntity?>(null) }
    var selectedUserForRenew by remember { mutableStateOf<HotspotUserEntity?>(null) }
    var selectedUserForDelete by remember { mutableStateOf<HotspotUserEntity?>(null) }

    LaunchedEffect(requestedTabIdx) {
        when (requestedTabIdx) {
            1 -> selectedSubView = HotspotSubView.ACTIVE
            2 -> selectedSubView = HotspotSubView.PROFILES
            3 -> selectedSubView = HotspotSubView.GENERATOR
        }
        if (requestedTabIdx != 0) {
            viewModel.requestedHotspotTabIndex.value = 0
        }
    }

    LaunchedEffect(routers) {
        if (selectedRouter == null && routers.isNotEmpty()) {
            viewModel.selectHotspotRouter(routers.first())
        }
    }

    BackHandler(enabled = selectedSubView != null) {
        selectedSubView = null
    }

    SystemModuleBackground(
        isDarkTheme = isDarkTheme,
        modifier = modifier.fillMaxSize()
    ) {
        if (selectedSubView == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نظام الهوتسبوت",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )
                        Text(
                            text = "إدارة شاملة لكروت وباقات وجلسات الهوتسبوت",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { viewModel.setTab(ScreenTab.DASHBOARD) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isDarkTheme) Color(0xFF1A294B) else Color.White,
                            contentColor = titleColor
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hs_back_dashboard_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "العودة للرئيسية"
                        )
                    }
                }

                SystemRouterMiniBar(
                    routers = routers,
                    selectedRouter = selectedRouter,
                    isSyncing = isSyncing,
                    isDarkTheme = isDarkTheme,
                    onSelectRouter = { viewModel.selectHotspotRouter(it) },
                    onSyncClick = { selectedRouter?.let { viewModel.syncHotspotData(it) } }
                )

                // Row 1: إضافة كروت | إدارة الكروت | إدارة الباقات
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SystemMenuGridTile(
                        title = "إضافة كروت",
                        icon = Icons.Default.ConfirmationNumber,
                        iconBgLight = Color(0xFFE0ECFF),
                        iconBgDark = Color(0xFF1E3A8A).copy(alpha = 0.4f),
                        iconTintLight = SysDeepBlue,
                        iconTintDark = Color(0xFF93C5FD),
                        isDarkTheme = isDarkTheme,
                        badgeText = null,
                        onClick = { selectedSubView = HotspotSubView.GENERATOR },
                        testTag = "hs_tile_generator",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "إدارة الكروت",
                        icon = Icons.Default.Badge,
                        iconBgLight = Color(0xFFE0F2FE),
                        iconBgDark = Color(0xFF0369A1).copy(alpha = 0.35f),
                        iconTintLight = SysBrightBlue,
                        iconTintDark = Color(0xFF7DD3FC),
                        isDarkTheme = isDarkTheme,
                        badgeText = if (users.isNotEmpty()) "${users.size}" else null,
                        onClick = { selectedSubView = HotspotSubView.USERS },
                        testTag = "hs_tile_users",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "إدارة الباقات",
                        icon = Icons.Default.ListAlt,
                        iconBgLight = Color(0xFFDCFCE7),
                        iconBgDark = Color(0xFF047857).copy(alpha = 0.35f),
                        iconTintLight = SysEmerald,
                        iconTintDark = Color(0xFF6EE7B7),
                        isDarkTheme = isDarkTheme,
                        badgeText = if (profiles.isNotEmpty()) "${profiles.size}" else null,
                        onClick = { selectedSubView = HotspotSubView.PROFILES },
                        testTag = "hs_tile_profiles",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: تقارير الهوتسبوت | حسابات الهوتسبوت | الاكتف والهوتسبوت
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SystemMenuGridTile(
                        title = "تقارير الهوتسبوت",
                        icon = Icons.Default.Speed,
                        iconBgLight = Color(0xFFFEF3C7),
                        iconBgDark = Color(0xFFB45309).copy(alpha = 0.35f),
                        iconTintLight = SysAmber,
                        iconTintDark = Color(0xFFFCD34D),
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedSubView = HotspotSubView.REPORTS },
                        testTag = "hs_tile_reports",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "حسابات الهوتسبوت",
                        icon = Icons.Default.AccountBalanceWallet,
                        iconBgLight = Color(0xFFFCE7F3),
                        iconBgDark = Color(0xFF9D174D).copy(alpha = 0.35f),
                        iconTintLight = SysCrimson,
                        iconTintDark = Color(0xFFF9A8D4),
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedSubView = HotspotSubView.ACCOUNTS },
                        testTag = "hs_tile_accounts",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "الاكتف والهوتسبوت",
                        icon = Icons.Default.OnlinePrediction,
                        iconBgLight = Color(0xFFE0F2FE),
                        iconBgDark = Color(0xFF0F766E).copy(alpha = 0.35f),
                        iconTintLight = Color(0xFF0284C7),
                        iconTintDark = Color(0xFF5EEAD4),
                        isDarkTheme = isDarkTheme,
                        badgeText = if (activeSessions.isNotEmpty()) "${activeSessions.size}" else null,
                        onClick = { selectedSubView = HotspotSubView.ACTIVE },
                        testTag = "hs_tile_active",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: صفحة الدخول | إضافة كرت واحد | ⚡ كروت مستعجلة ⚡
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SystemMenuGridTile(
                        title = "صفحة الدخول",
                        icon = Icons.Default.Web,
                        iconBgLight = Color(0xFFEDE9FE),
                        iconBgDark = Color(0xFF5B21B6).copy(alpha = 0.35f),
                        iconTintLight = Color(0xFF7C3AED),
                        iconTintDark = Color(0xFFC4B5FD),
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedSubView = HotspotSubView.LOGIN_PAGE },
                        testTag = "hs_tile_login_page",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "إضافة كرت واحد",
                        icon = Icons.Default.PersonAdd,
                        iconBgLight = Color(0xFFDCFCE7),
                        iconBgDark = Color(0xFF047857).copy(alpha = 0.35f),
                        iconTintLight = Color(0xFF0F766E),
                        iconTintDark = Color(0xFF5EEAD4),
                        isDarkTheme = isDarkTheme,
                        onClick = {
                            if (selectedRouter != null) showAddUserDialog = true
                            else viewModel.snackbarMessage.value = "يرجى اختيار راوتر أولاً"
                        },
                        testTag = "hs_tile_add_single",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "⚡ كروت مستعجلة ⚡",
                        icon = Icons.Default.Bolt,
                        iconBgLight = Color(0xFFFEF3C7),
                        iconBgDark = Color(0xFFB45309).copy(alpha = 0.35f),
                        iconTintLight = SysAmber,
                        iconTintDark = Color(0xFFFCD34D),
                        isDarkTheme = isDarkTheme,
                        onClick = {
                            if (selectedRouter != null) showUrgentDialog = true
                            else viewModel.snackbarMessage.value = "يرجى اختيار راوتر أولاً"
                        },
                        testTag = "hs_tile_urgent",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 4: إضافة خدمة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SystemMenuGridTile(
                        title = "إضافة خدمة",
                        icon = Icons.Default.AddCircleOutline,
                        iconBgLight = Color(0xFFF1F5F9),
                        iconBgDark = Color(0xFF334155).copy(alpha = 0.45f),
                        iconTintLight = Color(0xFF475569),
                        iconTintDark = Color(0xFFCBD5E1),
                        isDarkTheme = isDarkTheme,
                        onClick = { showServiceDialog = true },
                        testTag = "hs_tile_add_service",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            val activeSub = selectedSubView!!
            Column(modifier = Modifier.fillMaxSize()) {
                SystemSubViewTopBar(
                    title = activeSub.title,
                    subtitle = selectedRouter?.name ?: "اختر راوتر الهوتسبوت",
                    isDarkTheme = isDarkTheme,
                    isSyncing = isSyncing,
                    onBackClick = { selectedSubView = null },
                    onSyncClick = { selectedRouter?.let { viewModel.syncHotspotData(it) } }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeSub) {
                        HotspotSubView.USERS -> {
                            HotspotUsersContent(
                                users = users,
                                searchQuery = searchQuery,
                                isDarkTheme = isDarkTheme,
                                onSearchChange = { searchQuery = it },
                                onAddUserClick = { showAddUserDialog = true },
                                onEditUser = { selectedUserForEdit = it },
                                onChangeProfile = { selectedUserForProfileChange = it },
                                onRenewUser = { selectedUserForRenew = it },
                                onToggleUser = { user, en ->
                                    selectedRouter?.let { r -> viewModel.toggleHotspotUser(r, user, en) }
                                },
                                onDeleteUser = { selectedUserForDelete = it }
                            )
                        }
                        HotspotSubView.ACTIVE -> {
                            HotspotActiveContent(
                                sessions = activeSessions,
                                isDarkTheme = isDarkTheme,
                                onOpenFullActiveScreen = {
                                    viewModel.setTab(ScreenTab.ACTIVE_USERS)
                                },
                                onDisconnect = { session ->
                                    selectedRouter?.let { r -> viewModel.disconnectHotspotSession(r, session) }
                                }
                            )
                        }
                        HotspotSubView.PROFILES -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    PackageManagementContent(
                                        viewModel = viewModel,
                                        router = selectedRouter,
                                        initialMode = "HOTSPOT",
                                        lockMode = true
                                    )
                                }
                            }
                        }
                        HotspotSubView.GENERATOR -> {
                            selectedRouter?.let { r ->
                                HotspotGeneratorContent(
                                    router = r,
                                    profiles = profiles,
                                    cardTemplates = cardTemplates,
                                    lastGeneratedBatch = lastGeneratedBatch,
                                    isDarkTheme = isDarkTheme,
                                    onGenerate = { prefix, count, profile, len, uptime, bytes, priceLabel ->
                                        viewModel.generateBatchHotspotCards(r, prefix, count, profile, len, uptime, bytes, priceLabel)
                                    }
                                )
                            } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("يرجى اختيار راوتر أولاً لتوليد كروت الهوتسبوت", color = subtitleColor)
                            }
                        }
                        HotspotSubView.REPORTS -> {
                            HotspotReportsSubView(
                                router = selectedRouter,
                                users = users,
                                activeSessions = activeSessions,
                                profiles = profiles,
                                batches = batches,
                                isDarkTheme = isDarkTheme,
                                onSync = { selectedRouter?.let { viewModel.syncHotspotData(it) } },
                                onOpenActive = { selectedSubView = HotspotSubView.ACTIVE }
                            )
                        }
                        HotspotSubView.ACCOUNTS -> {
                            HotspotAccountsSubView(
                                viewModel = viewModel,
                                isDarkTheme = isDarkTheme,
                                onOpenFullFinance = { viewModel.setTab(ScreenTab.FINANCE) }
                            )
                        }
                        HotspotSubView.LOGIN_PAGE -> {
                            HotspotLoginPageSubView(
                                viewModel = viewModel,
                                router = selectedRouter,
                                isDarkTheme = isDarkTheme
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddUserDialog && selectedRouter != null) {
        AddHotspotUserDialog(
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            onDismiss = { showAddUserDialog = false },
            onSave = { name, pass, prof, comment, uptime, bytes ->
                viewModel.addHotspotUser(selectedRouter!!, name, pass, prof, comment, uptime, bytes)
                showAddUserDialog = false
            }
        )
    }

    if (showUrgentDialog) {
        UrgentHotspotCardsDialog(
            router = selectedRouter,
            profiles = profiles,
            lastGeneratedBatch = lastGeneratedBatch,
            cardTemplates = cardTemplates,
            isDarkTheme = isDarkTheme,
            onDismiss = { showUrgentDialog = false },
            onGenerateUrgent = { prefix, count, profile, len, uptime, bytes, priceLabel ->
                selectedRouter?.let { r ->
                    viewModel.generateBatchHotspotCards(r, prefix, count, profile, len, uptime, bytes, priceLabel)
                }
            }
        )
    }

    if (showServiceDialog) {
        HotspotQuickServiceDialog(
            viewModel = viewModel,
            router = selectedRouter,
            isDarkTheme = isDarkTheme,
            onDismiss = { showServiceDialog = false },
            onOpenToolsScreen = { viewModel.setTab(ScreenTab.TOOLS) }
        )
    }

    selectedUserForEdit?.let { user ->
        EditHotspotUserDialog(
            user = user,
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            onDismiss = { selectedUserForEdit = null },
            onSave = { n, p, prof, c, u, b ->
                selectedRouter?.let { r ->
                    viewModel.editHotspotUser(r, user, n, p, prof, c, u, b)
                }
                selectedUserForEdit = null
            }
        )
    }

    selectedUserForProfileChange?.let { user ->
        ChangeHotspotProfileDialog(
            user = user,
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            onDismiss = { selectedUserForProfileChange = null },
            onSave = { newProf ->
                selectedRouter?.let { r ->
                    viewModel.changeHotspotProfile(r, user, newProf)
                }
                selectedUserForProfileChange = null
            }
        )
    }

    selectedUserForRenew?.let { user ->
        RenewHotspotUserDialog(
            user = user,
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            onDismiss = { selectedUserForRenew = null },
            onSave = { newProf, up, by ->
                selectedRouter?.let { r ->
                    viewModel.renewHotspotUser(r, user, newProf, up, by)
                }
                selectedUserForRenew = null
            }
        )
    }

    selectedUserForDelete?.let { user ->
        AlertDialog(
            onDismissRequest = { selectedUserForDelete = null },
            containerColor = cardBg,
            titleContentColor = titleColor,
            textContentColor = subtitleColor,
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = SysCrimson, modifier = Modifier.size(32.dp)) },
            title = { Text("حذف مستخدم الهوتسبوت", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من رغبتك في حذف المستخدم [${user.name}] نهائياً من راوتر المايكروتك؟") },
            confirmButton = {
                Button(
                    onClick = {
                        selectedRouter?.let { r -> viewModel.deleteHotspotUser(r, user) }
                        selectedUserForDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SysCrimson)
                ) {
                    Text("حذف الآن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { selectedUserForDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun HotspotUsersContent(
    users: List<HotspotUserEntity>,
    searchQuery: String,
    isDarkTheme: Boolean,
    onSearchChange: (String) -> Unit,
    onAddUserClick: () -> Unit,
    onEditUser: (HotspotUserEntity) -> Unit,
    onChangeProfile: (HotspotUserEntity) -> Unit,
    onRenewUser: (HotspotUserEntity) -> Unit,
    onToggleUser: (HotspotUserEntity, Boolean) -> Unit,
    onDeleteUser: (HotspotUserEntity) -> Unit
) {
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    val filtered = remember(users, searchQuery) {
        if (searchQuery.isBlank()) users
        else users.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.profile.contains(searchQuery, ignoreCase = true) ||
                it.comment.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("بحث عن مستخدم هوتسبوت...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subtitleColor) },
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onAddUserClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة مستخدم", fontSize = 12.sp)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                ) {
                    Column(modifier = Modifier.padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("لا يوجد مستخدمي هوتسبوت مسجلين", fontWeight = FontWeight.Bold, color = titleColor)
                        Text("اضغط على 'إضافة مستخدم' أو قم بتوليد كروت جديدة", fontSize = 11.sp, color = subtitleColor)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { user ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(
                        1.dp,
                        if (user.isDisabled) crimsonRed.copy(alpha = 0.6f) else cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (user.isDisabled) crimsonRed.copy(alpha = 0.14f) else if (user.isOnline) Color(0xFF16A34A).copy(alpha = 0.14f) else brightBlue.copy(alpha = 0.14f),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (user.isDisabled) Icons.Default.PersonOff else if (user.isOnline) Icons.Default.Wifi else Icons.Default.Person,
                                            contentDescription = null,
                                            tint = if (user.isDisabled) crimsonRed else if (user.isOnline) Color(0xFF16A34A) else brightBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = user.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        if (user.isOnline) {
                                            Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF16A34A).copy(alpha = 0.16f)) {
                                                Text("متصل الآن", color = Color(0xFF16A34A), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (user.isDisabled) crimsonRed.copy(alpha = 0.15f) else brightBlue.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = if (user.isDisabled) "معطل" else user.profile,
                                                color = if (user.isDisabled) crimsonRed else if (isDarkTheme) Color(0xFF60A5FA) else brightBlue,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "كلمة المرور: ${user.password} | استهلاك: ${user.bytesIn} / ${user.bytesOut}",
                                        fontSize = 11.sp,
                                        color = subtitleColor
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = cardBorder.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onEditUser(user) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(34.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("تعديل", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { onChangeProfile(user) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1.1f).height(34.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("تغيير الفئة", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onRenewUser(user) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(34.dp)
                            ) {
                                Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("تجديد", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = { onToggleUser(user, user.isDisabled) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (user.isDisabled) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (user.isDisabled) "تفعيل" else "تعطيل",
                                    tint = if (user.isDisabled) Color(0xFF16A34A) else Color(0xFFEA580C),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onDeleteUser(user) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = crimsonRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotActiveContent(
    sessions: List<HotspotActiveSessionEntity>,
    isDarkTheme: Boolean,
    onOpenFullActiveScreen: () -> Unit,
    onDisconnect: (HotspotActiveSessionEntity) -> Unit
) {
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDarkTheme) Color(0xFF052E16).copy(alpha = 0.6f) else Color(0xFFF0FDF4),
                border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF16A34A) else Color(0xFFBBF7D0)),
                modifier = Modifier.fillMaxWidth().clickable { onOpenFullActiveScreen() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(shape = CircleShape, color = Color(0xFF16A34A).copy(alpha = 0.2f), modifier = Modifier.size(36.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("فتح صفحة المتصلين الآن الاحترافية 🚀", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF16A34A))
                            Text("كشف نوع الأجهزة، الصلاحية، الرصيد المتبقي، طرد، وحظر فوري", fontSize = 10.sp, color = subtitleColor)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF16A34A))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الجلسات النشطة في الراوتر", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF16A34A).copy(alpha = 0.16f)) {
                    Text("المتصلين: ${sessions.size}", color = Color(0xFF16A34A), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد جلسات نشطة متصلة في الوقت الحالي", color = subtitleColor)
                    }
                }
            }
        } else {
            items(sessions, key = { it.id }) { s ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = s.username, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = s.ipAddress, fontSize = 11.sp, color = brightBlue)
                            }
                            Text(
                                text = "MAC: ${s.macAddress} | مدة الاتصال: ${s.uptime}",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }

                        Button(
                            onClick = { onDisconnect(s) },
                            colors = ButtonDefaults.buttonColors(containerColor = crimsonRed.copy(alpha = 0.14f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("فصل الجلسة", color = crimsonRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotGeneratorContent(
    router: RouterEntity,
    profiles: List<HotspotProfileEntity>,
    cardTemplates: List<CardTemplateEntity>,
    lastGeneratedBatch: List<GeneratedCardPrintItem>,
    isDarkTheme: Boolean,
    onGenerate: (prefix: String, count: Int, profile: String, len: Int, uptime: String, bytes: String, priceLabel: String) -> Unit
) {
    val context = LocalContext.current
    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var selectedTemplate by remember(cardTemplates) {
        mutableStateOf(
            cardTemplates.firstOrNull { it.linkedHotspotProfile.isNotBlank() }
                ?: cardTemplates.firstOrNull()
        )
    }
    var templateMenuExpanded by remember { mutableStateOf(false) }
    var profileMenuExpanded by remember { mutableStateOf(false) }
    var showA4Preview by remember { mutableStateOf(false) }

    var prefix by remember { mutableStateOf("1") }
    var countText by remember { mutableStateOf((selectedTemplate?.cardsCount ?: 51).toString()) }
    var lengthText by remember { mutableStateOf((selectedTemplate?.usernameDigits ?: 10).toString()) }
    var selectedProfile by remember(profiles) {
        mutableStateOf(
            selectedTemplate?.linkedHotspotProfile?.takeIf { it.isNotBlank() }
                ?: profiles.firstOrNull()?.name
                ?: "default"
        )
    }
    var limitUptime by remember { mutableStateOf("2h") }
    var limitBytes by remember { mutableStateOf("500M") }

    val activeTemplateForPrint = remember(selectedTemplate, lengthText, selectedProfile, countText) {
        (selectedTemplate ?: CardTemplateEntity()).copy(
            usernameDigits = lengthText.toIntOrNull()?.coerceIn(4, 18) ?: 10,
            linkedHotspotProfile = selectedProfile,
            cardsCount = countText.toIntOrNull()?.coerceIn(1, 500) ?: 51
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brightBlue.copy(alpha = 0.14f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Style, contentDescription = null, tint = brightBlue, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("استيراد قالب التصميم والطباعة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = titleColor)
                            Text("يزامن طول الأرقام والباقة وتنسيق PDF تلقائياً مع مصمم الكروت", fontSize = 11.sp, color = subtitleColor)
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { templateMenuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("hs_template_picker_btn")
                        ) {
                            Icon(Icons.Default.DesignServices, contentDescription = null, tint = brightBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedTemplate?.let { "${it.templateName} (${it.categoryChip})" }
                                    ?: "قالب افتراضي (3×17 • 10 أرقام)",
                                modifier = Modifier.weight(1f),
                                color = titleColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = titleColor)
                        }

                        DropdownMenu(
                            expanded = templateMenuExpanded,
                            onDismissRequest = { templateMenuExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            DropdownMenuItem(
                                text = { Text("استخدام إعدادات مخصصة (بدون قالب)", fontSize = 13.sp) },
                                onClick = {
                                    selectedTemplate = null
                                    templateMenuExpanded = false
                                }
                            )
                            cardTemplates.forEach { tpl ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("${tpl.templateName} (${tpl.categoryChip})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(
                                                "أرقام: ${tpl.usernameDigits} | ${tpl.columnsPerPage}×${tpl.rowsPerPage} | باقة HS: ${tpl.linkedHotspotProfile.ifBlank { "-" }}",
                                                fontSize = 11.sp,
                                                color = subtitleColor
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedTemplate = tpl
                                        lengthText = tpl.usernameDigits.toString()
                                        countText = tpl.cardsCount.toString()
                                        if (tpl.linkedHotspotProfile.isNotBlank()) {
                                            selectedProfile = tpl.linkedHotspotProfile
                                        }
                                        templateMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    selectedTemplate?.let { tpl ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = {},
                                label = { Text("طول الكود: ${tpl.usernameDigits} رقم", fontSize = 11.sp) }
                            )
                            AssistChip(
                                onClick = {},
                                label = { Text("التخطيط: ${tpl.columnsPerPage}×${tpl.rowsPerPage}", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("مولد كروت الهوتسبوت السريع", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    Text("إنشاء وإرسال دفعة كروت هوتسبوت مباشرة إلى الراوتر [${router.name}]", fontSize = 11.sp, color = subtitleColor)

                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { prefix = it },
                        label = { Text("بادئة الكرت") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = countText,
                        onValueChange = { countText = it },
                        label = { Text("عدد الكروت") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = { Text("طول أرقام الكرت (متزامن مع القالب)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedProfile,
                            onValueChange = { selectedProfile = it },
                            label = { Text("اسم بروفايل الهوتسبوت") },
                            trailingIcon = {
                                if (profiles.isNotEmpty()) {
                                    IconButton(onClick = { profileMenuExpanded = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "اختر البروفايل")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        DropdownMenu(
                            expanded = profileMenuExpanded,
                            onDismissRequest = { profileMenuExpanded = false }
                        ) {
                            profiles.forEach { prof ->
                                DropdownMenuItem(
                                    text = { Text("${prof.name} (السرعة: ${prof.rateLimit})") },
                                    onClick = {
                                        selectedProfile = prof.name
                                        profileMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = limitUptime,
                        onValueChange = { limitUptime = it },
                        label = { Text("الحد الزمني (Uptime Limit)") },
                        placeholder = { Text("مثال: 2h أو 1d أو اتركه فارغاً") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = limitBytes,
                        onValueChange = { limitBytes = it },
                        label = { Text("حد البيانات (Data Limit)") },
                        placeholder = { Text("مثال: 500M أو 1G") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            val count = countText.toIntOrNull() ?: 50
                            val len = lengthText.toIntOrNull() ?: 10
                            val priceTag = selectedTemplate?.categoryChip?.replace("فئة ", "") ?: selectedProfile
                            onGenerate(prefix, count, selectedProfile, len, limitUptime, limitBytes, priceTag)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hs_generate_batch_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("توليد كروت الهوتسبوت وإرسالها للراوتر", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (lastGeneratedBatch.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (isDarkTheme) Color(0xFF052E16).copy(alpha = 0.5f) else Color(0xFFF0FDF4)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF16A34A) else Color(0xFF86EFAC))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "تم توليد ${lastGeneratedBatch.size} كرت هوتسبوت بنجاح",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF16A34A)
                                )
                                Text(
                                    text = "جاهزة للطباعة وفق قالب: ${activeTemplateForPrint.templateName}",
                                    fontSize = 11.sp,
                                    color = subtitleColor
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showA4Preview = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hs_preview_a4_btn")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("معاينة A4", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    val pdf = CardPdfGenerator.generateA4CardsPdf(
                                        context = context,
                                        template = activeTemplateForPrint,
                                        cardsInput = lastGeneratedBatch
                                    )
                                    if (pdf != null) {
                                        CardPdfGenerator.openPdfOnDevice(context, pdf)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("hs_export_pdf_btn")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("طباعة PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showA4Preview) {
        val bgBmp = remember(activeTemplateForPrint.bgImageUri, activeTemplateForPrint.enableBackground) {
            if (activeTemplateForPrint.enableBackground && activeTemplateForPrint.bgImageUri.isNotBlank()) {
                CardPdfGenerator.loadBitmapFromPathOrUri(context, activeTemplateForPrint.bgImageUri)
            } else null
        }
        val logoBmp = remember(activeTemplateForPrint.logoImageUri, activeTemplateForPrint.enableLogo) {
            if (activeTemplateForPrint.enableLogo && activeTemplateForPrint.logoImageUri.isNotBlank()) {
                CardPdfGenerator.loadBitmapFromPathOrUri(context, activeTemplateForPrint.logoImageUri)
            } else null
        }
        A4SheetPreviewDialog(
            template = activeTemplateForPrint,
            bgBitmap = bgBmp,
            logoBitmap = logoBmp,
            cards = lastGeneratedBatch,
            onDismiss = { showA4Preview = false },
            onExportAndOpenPdf = {
                val pdf = CardPdfGenerator.generateA4CardsPdf(
                    context = context,
                    template = activeTemplateForPrint,
                    cardsInput = lastGeneratedBatch
                )
                showA4Preview = false
                if (pdf != null) {
                    CardPdfGenerator.openPdfOnDevice(context, pdf)
                }
            }
        )
    }
}

@Composable
fun AddHotspotUserDialog(
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (name: String, pass: String, profile: String, comment: String, limitUptime: String, limitBytes: String) -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val brightBlue = Color(0xFF1553D6)

    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var comment by remember { mutableStateOf("") }
    var limitUptime by remember { mutableStateOf("") }
    var limitBytes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إضافة مستخدم هوتسبوت جديد", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المستخدم / الكرت *") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور *") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = profile,
                    onValueChange = { profile = it },
                    label = { Text("البروفايل") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitUptime,
                    onValueChange = { limitUptime = it },
                    label = { Text("الحد الزمني (مثال: 1d أو 3h)") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(name, password.ifBlank { name }, profile, comment, limitUptime, limitBytes)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue)
                    ) {
                        Text("حفظ المستخدم")
                    }
                }
            }
        }
    }
}


@Composable
fun EditHotspotUserDialog(
    user: HotspotUserEntity,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (name: String, pass: String, profile: String, comment: String, limitUptime: String, limitBytes: String) -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val brightBlue = Color(0xFF1553D6)

    var name by remember { mutableStateOf(user.name) }
    var password by remember { mutableStateOf(user.password) }
    var profile by remember { mutableStateOf(user.profile) }
    var comment by remember { mutableStateOf(user.comment) }
    var limitUptime by remember { mutableStateOf(user.limitUptime) }
    var limitBytes by remember { mutableStateOf(user.limitBytesTotal) }
    var expanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = brightBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تعديل مستخدم الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المستخدم / الكرت") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedTextField(
                        value = profile,
                        onValueChange = { profile = it },
                        label = { Text("البروفايل") },
                        trailingIcon = {
                            IconButton(onClick = { expanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        profiles.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = {
                                    profile = p.name
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limitUptime,
                    onValueChange = { limitUptime = it },
                    label = { Text("الحد الزمني (مثال: 1d أو 3h)") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitBytes,
                    onValueChange = { limitBytes = it },
                    label = { Text("حد الترافيك (Bytes)") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(name, password, profile, comment, limitUptime, limitBytes)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue)
                    ) {
                        Text("حفظ التعديلات")
                    }
                }
            }
        }
    }
}

@Composable
fun ChangeHotspotProfileDialog(
    user: HotspotUserEntity,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (newProfile: String) -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val brightBlue = Color(0xFF1553D6)

    var selectedProfile by remember { mutableStateOf(user.profile) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تغيير باقة / فئة الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                Text("المستخدم: ${user.name} | الباقة الحالية: ${user.profile}", fontSize = 11.sp, color = subtitleColor)

                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(profiles) { p ->
                        val active = selectedProfile == p.name
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) brightBlue.copy(alpha = 0.14f) else innerBg,
                            border = BorderStroke(
                                1.dp,
                                if (active) brightBlue else cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { selectedProfile = p.name }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(p.name, fontWeight = FontWeight.Bold, color = titleColor)
                                    Text("السرعة: ${p.rateLimit} | الجلسة: ${p.sessionTimeout}", fontSize = 10.sp, color = subtitleColor)
                                }
                                if (active) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = brightBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(selectedProfile) },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue)
                    ) {
                        Text("تطبيق الباقة")
                    }
                }
            }
        }
    }
}

@Composable
fun RenewHotspotUserDialog(
    user: HotspotUserEntity,
    profiles: List<HotspotProfileEntity>,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (newProfile: String, limitUptime: String, limitBytes: String) -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val brightBlue = Color(0xFF1553D6)

    var selectedProfile by remember { mutableStateOf(user.profile) }
    var limitUptime by remember { mutableStateOf(user.limitUptime) }
    var limitBytes by remember { mutableStateOf(user.limitBytesTotal) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Autorenew, contentDescription = null, tint = brightBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تجديد كرت الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                }

                Text(
                    text = "سيتم تصفير العدادات وإعادة فتح التصفح للمستخدم [${user.name}] بالباقة والحدود الجديدة:",
                    fontSize = 11.sp,
                    color = subtitleColor
                )

                LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                    items(profiles) { p ->
                        val active = selectedProfile == p.name
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) brightBlue.copy(alpha = 0.14f) else innerBg,
                            border = BorderStroke(
                                1.dp,
                                if (active) brightBlue else cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { selectedProfile = p.name }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(p.name, fontWeight = FontWeight.Bold, color = titleColor)
                                Text("سرعة ${p.rateLimit}", fontSize = 10.sp, color = subtitleColor)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = limitUptime,
                    onValueChange = { limitUptime = it },
                    label = { Text("الحد الزمني (اختياري مثل: 1d أو 12h)") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitBytes,
                    onValueChange = { limitBytes = it },
                    label = { Text("حد الترافيك (اختياري بالبايت)") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(selectedProfile, limitUptime, limitBytes) },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue)
                    ) {
                        Text("تجديد الكرت الآن ✓")
                    }
                }
            }
        }
    }
}
