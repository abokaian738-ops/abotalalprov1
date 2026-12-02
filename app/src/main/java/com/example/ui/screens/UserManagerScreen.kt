package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CardTemplateEntity
import com.example.data.model.GeneratedCardPrintItem
import com.example.data.model.RouterEntity
import com.example.data.model.UserManagerProfileEntity
import com.example.data.model.UserManagerUserEntity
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

enum class UmSubView(val title: String) {
    GENERATOR("إضافة كروت اليوزرمانجر"),
    CARDS("إدارة الكروت والمستخدمين"),
    PROFILES("إدارة الباقات والبروفايلات"),
    BATCH_REPORTS("تقارير الدفعات"),
    VLANS("تقارير الفيلانات"),
    ADVANCED("أدوات اليوزرمانجر المتقدمة")
}

@Composable
fun UserManagerScreen(
    viewModel: TalalProViewModel,
    modifier: Modifier = Modifier
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val selectedRouter by viewModel.selectedUserManagerRouter.collectAsState()
    val users by viewModel.userManagerUsers.collectAsState()
    val profiles by viewModel.userManagerProfiles.collectAsState()
    val isSyncing by viewModel.isSyncingUserManager.collectAsState()
    val cardTemplates by viewModel.cardTemplates.collectAsState()
    val lastGeneratedBatch by viewModel.lastGeneratedUmBatch.collectAsState()

    val royalBlue = SysDeepBlue
    val brightBlue = SysBrightBlue
    val crimsonRed = SysCrimson
    val emeraldGreen = SysEmerald
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else SysRoyalNavy
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    var selectedSubView by remember { mutableStateOf<UmSubView?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var showDeleteExpiredDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showUrgentDialog by remember { mutableStateOf(false) }
    var selectedCardForPreview by remember { mutableStateOf<UserManagerUserEntity?>(null) }
    var selectedCardForEdit by remember { mutableStateOf<UserManagerUserEntity?>(null) }
    var selectedCardForProfileChange by remember { mutableStateOf<UserManagerUserEntity?>(null) }
    var selectedCardForRenew by remember { mutableStateOf<UserManagerUserEntity?>(null) }
    var selectedCardForDelete by remember { mutableStateOf<UserManagerUserEntity?>(null) }

    val activeRouter by viewModel.activeRouter.collectAsState()
    var autoSyncedRouterId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(routers, activeRouter) {
        if (selectedRouter == null && routers.isNotEmpty()) {
            val preferred = activeRouter ?: routers.firstOrNull { it.isOnline } ?: routers.first()
            viewModel.selectUserManagerRouter(preferred)
        }
    }

    LaunchedEffect(selectedRouter?.id) {
        val r = selectedRouter
        if (r != null && autoSyncedRouterId != r.id && users.isEmpty() && profiles.isEmpty() && !isSyncing) {
            autoSyncedRouterId = r.id
            viewModel.syncUserManagerData(r)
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
                            text = "خدمات اليوزرمانجر",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )
                        Text(
                            text = "إدارة شاملة لكروت وباقات وتقارير اليوزرمانجر",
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
                            .testTag("um_back_btn")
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
                    onSelectRouter = { viewModel.selectUserManagerRouter(it) },
                    onSyncClick = { selectedRouter?.let { viewModel.syncUserManagerData(it) } }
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
                        onClick = { selectedSubView = UmSubView.GENERATOR },
                        testTag = "um_tile_generator",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "إدارة الكروت",
                        icon = Icons.Default.Badge,
                        iconBgLight = Color(0xFFDCFCE7),
                        iconBgDark = Color(0xFF047857).copy(alpha = 0.35f),
                        iconTintLight = Color(0xFF0F766E),
                        iconTintDark = Color(0xFF5EEAD4),
                        isDarkTheme = isDarkTheme,
                        badgeText = if (users.isNotEmpty()) "${users.size}" else null,
                        onClick = { selectedSubView = UmSubView.CARDS },
                        testTag = "um_tile_cards",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "إدارة الباقات",
                        icon = Icons.Default.ListAlt,
                        iconBgLight = Color(0xFFFEF3C7),
                        iconBgDark = Color(0xFFB45309).copy(alpha = 0.35f),
                        iconTintLight = SysAmber,
                        iconTintDark = Color(0xFFFCD34D),
                        isDarkTheme = isDarkTheme,
                        badgeText = if (profiles.isNotEmpty()) "${profiles.size}" else null,
                        onClick = { selectedSubView = UmSubView.PROFILES },
                        testTag = "um_tile_profiles",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: تقارير الدفعات | تقارير الفيلانات | متقدم
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SystemMenuGridTile(
                        title = "تقارير الدفعات",
                        icon = Icons.Default.ShowChart,
                        iconBgLight = Color(0xFFDCFCE7),
                        iconBgDark = Color(0xFF047857).copy(alpha = 0.35f),
                        iconTintLight = SysEmerald,
                        iconTintDark = Color(0xFF6EE7B7),
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedSubView = UmSubView.BATCH_REPORTS },
                        testTag = "um_tile_batch_reports",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "تقارير الفيلانات",
                        icon = Icons.Default.Router,
                        iconBgLight = Color(0xFFE0ECFF),
                        iconBgDark = Color(0xFF1D4ED8).copy(alpha = 0.35f),
                        iconTintLight = SysBrightBlue,
                        iconTintDark = Color(0xFF93C5FD),
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedSubView = UmSubView.VLANS },
                        testTag = "um_tile_vlans",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "متقدم",
                        icon = Icons.Default.Lock,
                        iconBgLight = Color(0xFFEDE9FE),
                        iconBgDark = Color(0xFF5B21B6).copy(alpha = 0.35f),
                        iconTintLight = Color(0xFF7C3AED),
                        iconTintDark = Color(0xFFC4B5FD),
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedSubView = UmSubView.ADVANCED },
                        testTag = "um_tile_advanced",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: حذف الكروت المنتهية | النسخ الاحتياطية | إضافة كرت واحد
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SystemMenuGridTile(
                        title = "حذف الكروت المنتهية",
                        icon = Icons.Default.Settings,
                        iconBgLight = Color(0xFFFEF3C7),
                        iconBgDark = Color(0xFFB45309).copy(alpha = 0.35f),
                        iconTintLight = SysAmber,
                        iconTintDark = Color(0xFFFCD34D),
                        isDarkTheme = isDarkTheme,
                        onClick = {
                            if (selectedRouter != null) showDeleteExpiredDialog = true
                            else viewModel.snackbarMessage.value = "يرجى اختيار راوتر أولاً"
                        },
                        testTag = "um_tile_delete_expired",
                        modifier = Modifier.weight(1f)
                    )
                    SystemMenuGridTile(
                        title = "النسخ الاحتياطية",
                        icon = Icons.Default.Backup,
                        iconBgLight = Color(0xFFE0F2FE),
                        iconBgDark = Color(0xFF0369A1).copy(alpha = 0.35f),
                        iconTintLight = Color(0xFF0284C7),
                        iconTintDark = Color(0xFF7DD3FC),
                        isDarkTheme = isDarkTheme,
                        onClick = { showBackupDialog = true },
                        testTag = "um_tile_backup",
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
                            if (selectedRouter != null) showAddCardDialog = true
                            else viewModel.snackbarMessage.value = "يرجى اختيار راوتر أولاً"
                        },
                        testTag = "um_tile_add_single",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 4: ⚡ كروت مستعجلة ⚡
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        testTag = "um_tile_urgent",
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
                    subtitle = selectedRouter?.name ?: "اختر راوتر المايكروتيك",
                    isDarkTheme = isDarkTheme,
                    isSyncing = isSyncing,
                    onBackClick = { selectedSubView = null },
                    onSyncClick = { selectedRouter?.let { viewModel.syncUserManagerData(it) } }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeSub) {
                        UmSubView.CARDS -> {
                            UserManagerCardsSection(
                                viewModel = viewModel,
                                router = selectedRouter,
                                routers = routers,
                                users = users,
                                profiles = profiles,
                                cardTemplates = cardTemplates,
                                isDarkTheme = isDarkTheme,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                onSelectRouter = { viewModel.selectUserManagerRouter(it) },
                                onSyncRouter = { selectedRouter?.let { viewModel.syncUserManagerData(it) } },
                                onAddCardClick = {
                                    if (selectedRouter != null) showAddCardDialog = true
                                    else viewModel.snackbarMessage.value = "يرجى اختيار راوتر أولاً"
                                },
                                onEditCard = { selectedCardForEdit = it },
                                onChangeProfile = { selectedCardForProfileChange = it },
                                onRenewCard = { selectedCardForRenew = it },
                                onToggleCard = { card, en ->
                                    selectedRouter?.let { r -> viewModel.toggleUserManagerCard(r, card, en) }
                                },
                                onPreviewCard = { selectedCardForPreview = it },
                                onDeleteCard = { selectedCardForDelete = it }
                            )
                        }
                        UmSubView.PROFILES -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    PackageManagementContent(
                                        viewModel = viewModel,
                                        router = selectedRouter,
                                        initialMode = "USER_MANAGER",
                                        lockMode = true
                                    )
                                }
                            }
                        }
                        UmSubView.GENERATOR -> {
                            selectedRouter?.let { r ->
                                UserManagerGeneratorContent(
                                    router = r,
                                    profiles = profiles,
                                    cardTemplates = cardTemplates,
                                    lastGeneratedBatch = lastGeneratedBatch,
                                    isDarkTheme = isDarkTheme,
                                    cardBg = cardBg,
                                    cardBorder = cardBorder,
                                    innerBg = innerBg,
                                    titleColor = titleColor,
                                    subtitleColor = subtitleColor,
                                    royalBlue = royalBlue,
                                    brightBlue = brightBlue,
                                    crimsonRed = crimsonRed,
                                    emeraldGreen = emeraldGreen,
                                    onGenerate = { prefix, count, profile, len, price ->
                                        viewModel.generateBatchUserManagerCards(r, prefix, count, profile, len, price)
                                    }
                                )
                            } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("يرجى اختيار راوتر أولاً لتوليد الكروت", color = subtitleColor)
                            }
                        }
                        UmSubView.BATCH_REPORTS -> {
                            UmBatchReportsSubView(
                                viewModel = viewModel,
                                router = selectedRouter,
                                isDarkTheme = isDarkTheme,
                                onOpenAddCardsScreen = { viewModel.setTab(ScreenTab.ADD_CARDS) }
                            )
                        }
                        UmSubView.VLANS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    VlanManagementSection(
                                        viewModel = viewModel,
                                        router = selectedRouter
                                    )
                                }
                            }
                        }
                        UmSubView.ADVANCED -> {
                            UmAdvancedSubView(
                                viewModel = viewModel,
                                router = selectedRouter,
                                isDarkTheme = isDarkTheme,
                                onOpenCardDesigner = { viewModel.setTab(ScreenTab.CARD_DESIGNER) },
                                onOpenSpecialTools = { viewModel.setTab(ScreenTab.TOOLS) },
                                onOpenDeleteExpired = {
                                    if (selectedRouter != null) showDeleteExpiredDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteExpiredDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteExpiredDialog = false },
            containerColor = cardBg,
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = crimsonRed, modifier = Modifier.size(32.dp)) },
            title = { Text("حذف الكروت المنتهية", fontWeight = FontWeight.Bold, color = titleColor) },
            text = {
                Text(
                    "سيتم فحص قاعدة اليوزرمانجر على الراوتر [${selectedRouter?.name ?: ""}] وحذف جميع الكروت المنتهية الصلاحية أو المكتملة الاستهلاك نهائياً.",
                    color = subtitleColor
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedRouter?.let { r -> viewModel.deleteExpiredUserManagerCards(r) }
                        showDeleteExpiredDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("حذف المنتهية الآن", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteExpiredDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء", color = titleColor)
                }
            }
        )
    }

    if (showBackupDialog) {
        UmBackupDialog(
            viewModel = viewModel,
            router = selectedRouter,
            isDarkTheme = isDarkTheme,
            onDismiss = { showBackupDialog = false }
        )
    }

    if (showUrgentDialog) {
        UrgentUmCardsDialog(
            router = selectedRouter,
            profiles = profiles,
            lastGeneratedBatch = lastGeneratedBatch,
            cardTemplates = cardTemplates,
            isDarkTheme = isDarkTheme,
            onDismiss = { showUrgentDialog = false },
            onGenerateUrgent = { prefix, count, profile, len, price ->
                selectedRouter?.let { r ->
                    viewModel.generateBatchUserManagerCards(r, prefix, count, profile, len, price)
                }
            }
        )
    }

    if (showAddCardDialog && selectedRouter != null) {
        AddUserManagerCardDialog(
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            cardBg = cardBg,
            titleColor = titleColor,
            brightBlue = brightBlue,
            onDismiss = { showAddCardDialog = false },
            onSave = { u, p, prof, c ->
                viewModel.addUserManagerCard(selectedRouter!!, u, p, prof, c)
                showAddCardDialog = false
            }
        )
    }

    selectedCardForPreview?.let { card ->
        UserManagerCardVoucherDialog(
            card = card,
            routerName = selectedRouter?.name ?: "MikroTik Router",
            isDarkTheme = isDarkTheme,
            cardBg = cardBg,
            innerBg = innerBg,
            cardBorder = cardBorder,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            royalBlue = royalBlue,
            brightBlue = brightBlue,
            onDismiss = { selectedCardForPreview = null }
        )
    }

    selectedCardForEdit?.let { card ->
        EditUserManagerCardDialog(
            card = card,
            profiles = profiles,
            cardBg = cardBg,
            titleColor = titleColor,
            brightBlue = brightBlue,
            onDismiss = { selectedCardForEdit = null },
            onSave = { u, p, prof, c ->
                selectedRouter?.let { r ->
                    viewModel.editUserManagerCard(r, card, u, p, prof, c)
                }
                selectedCardForEdit = null
            }
        )
    }

    selectedCardForProfileChange?.let { card ->
        ChangeUserManagerProfileDialog(
            card = card,
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            cardBg = cardBg,
            innerBg = innerBg,
            cardBorder = cardBorder,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            brightBlue = brightBlue,
            onDismiss = { selectedCardForProfileChange = null },
            onSave = { newProf ->
                selectedRouter?.let { r ->
                    viewModel.changeUserManagerProfile(r, card, newProf)
                }
                selectedCardForProfileChange = null
            }
        )
    }

    selectedCardForRenew?.let { card ->
        RenewUserManagerCardDialog(
            card = card,
            profiles = profiles,
            isDarkTheme = isDarkTheme,
            cardBg = cardBg,
            innerBg = innerBg,
            cardBorder = cardBorder,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            brightBlue = brightBlue,
            onDismiss = { selectedCardForRenew = null },
            onSave = { newProf ->
                selectedRouter?.let { r ->
                    viewModel.renewUserManagerCard(r, card, newProf)
                }
                selectedCardForRenew = null
            }
        )
    }

    selectedCardForDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { selectedCardForDelete = null },
            containerColor = cardBg,
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = crimsonRed, modifier = Modifier.size(32.dp)) },
            title = { Text("حذف كرت اليوزرمانجر", fontWeight = FontWeight.Bold, color = titleColor) },
            text = {
                Text(
                    "هل أنت متأكد من رغبتك في حذف الكرت [${card.username}] نهائياً من راوتر المايكروتك؟",
                    color = subtitleColor
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedRouter?.let { r -> viewModel.deleteUserManagerCard(r, card) }
                        selectedCardForDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("حذف الآن", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { selectedCardForDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء", color = titleColor)
                }
            }
        )
    }
}


@Composable
private fun UserManagerGeneratorContent(
    router: RouterEntity,
    profiles: List<UserManagerProfileEntity>,
    cardTemplates: List<CardTemplateEntity>,
    lastGeneratedBatch: List<GeneratedCardPrintItem>,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    royalBlue: Color,
    brightBlue: Color,
    crimsonRed: Color,
    emeraldGreen: Color,
    onGenerate: (prefix: String, count: Int, profile: String, len: Int, price: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTemplate by remember(cardTemplates) {
        mutableStateOf(
            cardTemplates.firstOrNull { it.linkedUmProfile.isNotBlank() }
                ?: cardTemplates.firstOrNull()
        )
    }
    var templateMenuExpanded by remember { mutableStateOf(false) }
    var profileMenuExpanded by remember { mutableStateOf(false) }
    var showA4Preview by remember { mutableStateOf(false) }

    var prefix by remember { mutableStateOf("7") }
    var countText by remember { mutableStateOf((selectedTemplate?.cardsCount ?: 51).toString()) }
    var lengthText by remember { mutableStateOf((selectedTemplate?.usernameDigits ?: 10).toString()) }
    var selectedProfile by remember(profiles) {
        mutableStateOf(
            selectedTemplate?.linkedUmProfile?.takeIf { it.isNotBlank() }
                ?: profiles.firstOrNull()?.name
                ?: "default"
        )
    }
    var priceText by remember {
        mutableStateOf(
            selectedTemplate?.categoryChip?.filter { it.isDigit() }?.ifBlank { "500" } ?: "500"
        )
    }

    val activeTemplateForPrint = remember(selectedTemplate, lengthText, selectedProfile, countText, priceText) {
        (selectedTemplate ?: CardTemplateEntity()).copy(
            usernameDigits = lengthText.toIntOrNull()?.coerceIn(4, 18) ?: 10,
            linkedUmProfile = selectedProfile,
            cardsCount = countText.toIntOrNull()?.coerceIn(1, 500) ?: 51
        )
    }

    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = innerBg,
        unfocusedContainerColor = innerBg,
        focusedBorderColor = brightBlue,
        unfocusedBorderColor = cardBorder,
        focusedTextColor = titleColor,
        unfocusedTextColor = titleColor,
        focusedLabelColor = accentBlue,
        unfocusedLabelColor = subtitleColor
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Template Sync Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp),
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
                                Icon(Icons.Default.Style, contentDescription = null, tint = accentBlue, modifier = Modifier.size(20.dp))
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
                            border = BorderStroke(1.dp, cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = innerBg, contentColor = titleColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("um_template_picker_btn")
                        ) {
                            Icon(Icons.Default.DesignServices, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedTemplate?.let { "${it.templateName} (${it.categoryChip})" }
                                    ?: "قالب افتراضي (3×17 • 10 أرقام)",
                                modifier = Modifier.weight(1f),
                                color = titleColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = subtitleColor)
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
                                                "أرقام: ${tpl.usernameDigits} | ${tpl.columnsPerPage}×${tpl.rowsPerPage} | باقة UM: ${tpl.linkedUmProfile.ifBlank { "-" }}",
                                                fontSize = 11.sp,
                                                color = subtitleColor
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedTemplate = tpl
                                        lengthText = tpl.usernameDigits.toString()
                                        countText = tpl.cardsCount.toString()
                                        if (tpl.linkedUmProfile.isNotBlank()) {
                                            selectedProfile = tpl.linkedUmProfile
                                        }
                                        val digitsPrice = tpl.categoryChip.filter { it.isDigit() }
                                        if (digitsPrice.isNotBlank()) {
                                            priceText = digitsPrice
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
                                label = { Text("طول الكود: ${tpl.usernameDigits} رقم", fontSize = 11.sp, color = titleColor) }
                            )
                            AssistChip(
                                onClick = {},
                                label = { Text("التخطيط: ${tpl.columnsPerPage}×${tpl.rowsPerPage}", fontSize = 11.sp, color = titleColor) }
                            )
                        }
                    }
                }
            }
        }

        // Batch Generation Form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("مولد كروت اليوزرمانجر الآلي", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                    Text(
                        "توليد مجموعة كروت بنقرة واحدة وإرسالها فوراً إلى الراوتر [${router.name}]",
                        fontSize = 11.sp,
                        color = subtitleColor
                    )

                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { prefix = it },
                        label = { Text("بادئة الكرت (Prefix)") },
                        placeholder = { Text("مثال: 7 أو 8 أو 9") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = countText,
                        onValueChange = { countText = it },
                        label = { Text("عدد الكروت المراد توليدها") },
                        placeholder = { Text("مثال: 50 أو 100") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = { Text("طول أرقام الكرت (متزامن مع القالب)") },
                        placeholder = { Text("مثال: 10 أرقام") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedProfile,
                            onValueChange = { selectedProfile = it },
                            label = { Text("اسم الباقة / البروفايل") },
                            placeholder = { Text("default") },
                            colors = fieldColors,
                            trailingIcon = {
                                if (profiles.isNotEmpty()) {
                                    IconButton(
                                        onClick = { profileMenuExpanded = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "اختر الباقة", tint = subtitleColor)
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
                                    text = { Text("${prof.name} (${prof.price} ريال - ${prof.validity})") },
                                    onClick = {
                                        selectedProfile = prof.name
                                        if (prof.price.isNotBlank() && prof.price != "0") {
                                            priceText = prof.price
                                        }
                                        profileMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("السعر على الكرت (ريال)") },
                        placeholder = { Text("مثال: 500") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            val count = countText.toIntOrNull()?.coerceIn(1, 500) ?: 10
                            val len = lengthText.toIntOrNull()?.coerceIn(4, 18) ?: 10
                            onGenerate(prefix, count, selectedProfile, len, priceText)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("um_generate_batch_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("توليد الكروت وإرسالها للراوتر الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Batch PDF Export Card
        if (lastGeneratedBatch.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.25f) else Color(0xFFF0FDF4)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, emeraldGreen.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = emeraldGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "تم توليد ${lastGeneratedBatch.size} كرت بنجاح",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF15803D)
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
                                border = BorderStroke(1.dp, emeraldGreen.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("um_preview_a4_btn")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp), tint = titleColor)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("معاينة A4", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor)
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
                                colors = ButtonDefaults.buttonColors(containerColor = emeraldGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                                    .testTag("um_export_pdf_btn")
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
fun AddUserManagerCardDialog(
    profiles: List<UserManagerProfileEntity>,
    isDarkTheme: Boolean = false,
    cardBg: Color = Color.White,
    titleColor: Color = Color(0xFF071E66),
    brightBlue: Color = Color(0xFF1553D6),
    onDismiss: () -> Unit,
    onSave: (username: String, pass: String, profile: String, comment: String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var comment by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إضافة كرت يوزرمانجر جديد", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("اسم المستخدم / رقم الكرت *") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور *") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = profile,
                    onValueChange = { profile = it },
                    label = { Text("البروفايل / الباقة") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("ملاحظات") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("إلغاء")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (username.isNotBlank() && password.isNotBlank()) {
                                onSave(username, password, profile, comment)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("حفظ الكرت", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun UserManagerCardVoucherDialog(
    card: UserManagerUserEntity,
    routerName: String,
    isDarkTheme: Boolean = false,
    cardBg: Color = Color.White,
    innerBg: Color = Color(0xFFF8FAFF),
    cardBorder: Color = Color(0xFFE2E8F0),
    titleColor: Color = Color(0xFF071E66),
    subtitleColor: Color = Color(0xFF64748B),
    royalBlue: Color = Color(0xFF0A2E8A),
    brightBlue: Color = Color(0xFF1553D6),
    onDismiss: () -> Unit
) {
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "شبكة $routerName", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = titleColor)
                        Text(text = "بطاقة اشتراك إنترنت", fontSize = 11.sp, color = subtitleColor)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = cardBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("اسم المستخدم:", fontSize = 12.sp, color = subtitleColor)
                            Text(card.username, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleColor)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("كلمة المرور:", fontSize = 12.sp, color = subtitleColor)
                            Text(card.password, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accentBlue)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الباقة:", fontSize = 12.sp, color = subtitleColor)
                            Text(card.profile, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("إغلاق البطاقة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


@Composable
fun EditUserManagerCardDialog(
    card: UserManagerUserEntity,
    profiles: List<UserManagerProfileEntity>,
    cardBg: Color = Color.White,
    titleColor: Color = Color(0xFF071E66),
    brightBlue: Color = Color(0xFF1553D6),
    onDismiss: () -> Unit,
    onSave: (username: String, password: String, profile: String, comment: String) -> Unit
) {
    var username by remember { mutableStateOf(card.username) }
    var password by remember { mutableStateOf(card.password) }
    var profile by remember { mutableStateOf(card.profile) }
    var comment by remember { mutableStateOf(card.comment) }
    var profileExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = brightBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تعديل كرت اليوزرمانجر", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("اسم المستخدم") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedTextField(
                        value = profile,
                        onValueChange = { profile = it },
                        label = { Text("البروفايل / الباقة") },
                        trailingIcon = {
                            IconButton(onClick = { profileExpanded = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    DropdownMenu(
                        expanded = profileExpanded,
                        onDismissRequest = { profileExpanded = false }
                    ) {
                        profiles.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = {
                                    profile = p.name
                                    profileExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("ملاحظات") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("إلغاء")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (username.isNotBlank() && password.isNotBlank()) {
                                onSave(username, password, profile, comment)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("حفظ التعديلات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ChangeUserManagerProfileDialog(
    card: UserManagerUserEntity,
    profiles: List<UserManagerProfileEntity>,
    isDarkTheme: Boolean = false,
    cardBg: Color = Color.White,
    innerBg: Color = Color(0xFFF8FAFF),
    cardBorder: Color = Color(0xFFE2E8F0),
    titleColor: Color = Color(0xFF071E66),
    subtitleColor: Color = Color(0xFF64748B),
    brightBlue: Color = Color(0xFF1553D6),
    onDismiss: () -> Unit,
    onSave: (newProfile: String) -> Unit
) {
    var selectedProfile by remember { mutableStateOf(card.profile) }
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تغيير فئة / باقة الكرت", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                Text("الكرت: ${card.username} | الباقة الحالية: ${card.profile}", fontSize = 11.sp, color = subtitleColor)

                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    if (profiles.isEmpty()) {
                        item {
                            Text("لا توجد بروفايلات متاحة. أدخل اسم الباقة يدوياً.", color = subtitleColor, fontSize = 12.sp)
                        }
                    } else {
                        items(profiles) { p ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedProfile == p.name) brightBlue.copy(alpha = 0.14f) else innerBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedProfile == p.name) brightBlue else cardBorder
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
                                        Text("السعر: ${p.price} | الصلاحية: ${p.validity}", fontSize = 10.sp, color = subtitleColor)
                                    }
                                    if (selectedProfile == p.name) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = accentBlue, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("إلغاء")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(selectedProfile) },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("تطبيق الفئة الجديدة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RenewUserManagerCardDialog(
    card: UserManagerUserEntity,
    profiles: List<UserManagerProfileEntity>,
    isDarkTheme: Boolean = false,
    cardBg: Color = Color.White,
    innerBg: Color = Color(0xFFF8FAFF),
    cardBorder: Color = Color(0xFFE2E8F0),
    titleColor: Color = Color(0xFF071E66),
    subtitleColor: Color = Color(0xFF64748B),
    brightBlue: Color = Color(0xFF1553D6),
    onDismiss: () -> Unit,
    onSave: (newProfile: String) -> Unit
) {
    var selectedProfile by remember { mutableStateOf(card.profile) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Autorenew, contentDescription = null, tint = brightBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تجديد كرت اليوزرمانجر", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = titleColor)
                }

                Text(
                    text = "سيتم تصفير عدادات الاستهلاك وإعادة تفعيل الكرت [${card.username}] وربطه بالباقة المختارة مباشرة في الراوتر.",
                    fontSize = 11.sp,
                    color = subtitleColor
                )

                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(profiles) { p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedProfile == p.name) brightBlue.copy(alpha = 0.14f) else innerBg,
                            border = BorderStroke(
                                1.dp,
                                if (selectedProfile == p.name) brightBlue else cardBorder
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
                                Text("صلاحية ${p.validity}", fontSize = 10.sp, color = subtitleColor)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("إلغاء")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(selectedProfile) },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("تجديد الكرت الآن ✓", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
