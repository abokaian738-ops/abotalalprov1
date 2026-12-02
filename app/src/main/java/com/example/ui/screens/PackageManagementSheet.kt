package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.mikrotik.UserManagerProfileRequest
import com.example.data.model.HotspotProfileEntity
import com.example.data.model.RouterEntity
import com.example.data.model.UserManagerProfileEntity
import com.example.ui.TalalProViewModel

@Composable
fun PackageManagementContent(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    initialMode: String = "USER_MANAGER",
    lockMode: Boolean = false,
    isScrollableRoot: Boolean = true,
    modifier: Modifier = Modifier
) {
    val umProfiles by viewModel.userManagerProfiles.collectAsState()
    val hsProfiles by viewModel.hotspotProfiles.collectAsState()
    val isSyncingUm by viewModel.isSyncingUserManager.collectAsState()
    val isSyncingHs by viewModel.isSyncingHotspot.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    var mode by remember(initialMode) { mutableStateOf(initialMode) } // USER_MANAGER | HOTSPOT
    var selectedUm by remember { mutableStateOf<UserManagerProfileEntity?>(null) }
    var selectedHs by remember { mutableStateOf<HotspotProfileEntity?>(null) }

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val hasSelection = if (mode == "USER_MANAGER") selectedUm != null else selectedHs != null
    val isBusy = isSyncingUm || isSyncingHs

    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val subBg = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF3F7FF)
    val rowAltBg = if (isDarkTheme) Color(0xFF162444) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)

    LaunchedEffect(router?.id) {
        if (router != null) {
            if (viewModel.selectedUserManagerRouter.value?.id != router.id) {
                viewModel.selectedUserManagerRouter.value = router
            }
            if (viewModel.selectedHotspotRouter.value?.id != router.id) {
                viewModel.selectedHotspotRouter.value = router
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(brightBlue.copy(alpha = 0.14f))
                        ) {
                            Icon(Icons.Default.TableView, contentDescription = null, tint = brightBlue, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                text = "إدارة الباقات (${if (mode == "USER_MANAGER") "يوزرمانجر" else "هوتسبوت"})",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            Text(
                                text = if (router != null) "الراوتر: ${router.name}" else "يرجى تحديد راوتر متصل",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }
                    }

                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = brightBlue, strokeWidth = 2.dp)
                    }
                }

                // Server Switch Pills (hidden when locked to Hotspot or User Manager)
                if (!lockMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(subBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = {
                                mode = "USER_MANAGER"
                                selectedHs = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (mode == "USER_MANAGER") brightBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_mode_um")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = "يوزرمانجر (${umProfiles.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mode == "USER_MANAGER") Color.White else subtitleColor
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                mode = "HOTSPOT"
                                selectedUm = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (mode == "HOTSPOT") Color(0xFFD97706) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_mode_hs")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = "هوتسبوت (${hsProfiles.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mode == "HOTSPOT") Color.White else subtitleColor
                                )
                            }
                        }
                    }
                }

                // Action Buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showDeleteConfirm = true },
                        enabled = hasSelection,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = crimsonRed,
                            disabledContainerColor = crimsonRed.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pkg_delete_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف الباقة", tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حذف الباقة المحددة", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }

                    Button(
                        onClick = {
                            if (lockMode && router != null) {
                                if (mode == "USER_MANAGER") viewModel.syncUserManagerData(router)
                                else viewModel.syncHotspotData(router)
                            } else {
                                viewModel.syncAllPackagesForAddCards(router)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pkg_import_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (mode == "USER_MANAGER") "استيراد باقات اليوزرمانجر" else "استيراد باقات الهوتسبوت",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (router != null) {
                                    if (mode == "USER_MANAGER") viewModel.syncUserManagerData(router)
                                    else viewModel.syncHotspotData(router)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحديث", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        }

                        Button(
                            onClick = { showEditDialog = true },
                            enabled = hasSelection,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0F766E),
                                disabledContainerColor = Color(0xFF0F766E).copy(alpha = 0.25f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_edit_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تعديل", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        }
                    }

                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("pkg_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إضافة باقة جديدة +", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    }
                }

                // Packages Table
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = subBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(royalBlue)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الاسم", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.3f))
                            Text("الوقت / الصلاحية", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            Text("المشاركة / السرعة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }

                        if (mode == "USER_MANAGER") {
                            if (umProfiles.isEmpty()) {
                                EmptyPackagesNotice("لا توجد باقات يوزرمانجر محملة — اضغط استيراد", subtitleColor)
                            } else {
                                umProfiles.forEachIndexed { idx, prof ->
                                    val selected = selectedUm?.id == prof.id && selectedUm?.name == prof.name
                                    val speedLabel = buildString {
                                        val rx = prof.rateLimitRx.ifBlank { "" }
                                        val tx = prof.rateLimitTx.ifBlank { "" }
                                        if (rx.isNotBlank() && tx.isNotBlank()) append("$rx/$tx")
                                        else if (rx.isNotBlank()) append(rx)
                                        else if (tx.isNotBlank()) append(tx)
                                        else append("Auto")
                                    }
                                    val quotaTags = listOfNotNull(
                                        prof.transferLimit.takeIf { it.isNotBlank() }?.let { "رصيد: $it" },
                                        prof.downloadLimit.takeIf { it.isNotBlank() }?.let { "تنزيل: $it" },
                                        prof.uploadLimit.takeIf { it.isNotBlank() }?.let { "رفع: $it" },
                                        prof.uptimeLimit.takeIf { it.isNotBlank() }?.let { "وقت: $it" },
                                        prof.rateLimitBurstRx.takeIf { it.isNotBlank() }?.let { "Burst: $it" },
                                        if (prof.startsWhen == "assigned") "تفعيل فوري" else "عند أول دخول"
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                when {
                                                    selected -> brightBlue.copy(alpha = 0.2f)
                                                    idx % 2 == 0 -> cardBg
                                                    else -> rowAltBg
                                                }
                                            )
                                            .clickable { selectedUm = if (selected) null else prof }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1.3f)) {
                                                Text(
                                                    text = prof.name,
                                                    color = titleColor,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (prof.nameForUsers.isNotBlank() && prof.nameForUsers != prof.name) {
                                                    Text(
                                                        text = prof.nameForUsers,
                                                        color = subtitleColor,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (prof.price.isNotBlank() && prof.price != "0") {
                                                    Text(
                                                        text = "${prof.price} ريال",
                                                        color = Color(0xFF059669),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                            Text(
                                                text = prof.validity.ifBlank { "unlimited" },
                                                color = subtitleColor,
                                                fontSize = 11.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${prof.sharedUsers} • $speedLabel",
                                                color = brightBlue,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (quotaTags.isNotEmpty()) {
                                            Text(
                                                text = quotaTags.joinToString(" • "),
                                                fontSize = 10.sp,
                                                color = subtitleColor,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = cardBorder, thickness = 0.6.dp)
                                }
                            }
                        } else {
                            if (hsProfiles.isEmpty()) {
                                EmptyPackagesNotice("لا توجد باقات هوتسبوت محملة — اضغط استيراد", subtitleColor)
                            } else {
                                hsProfiles.forEachIndexed { idx, prof ->
                                    val selected = selectedHs?.id == prof.id && selectedHs?.name == prof.name
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                when {
                                                    selected -> Color(0xFFD97706).copy(alpha = 0.22f)
                                                    idx % 2 == 0 -> cardBg
                                                    else -> rowAltBg
                                                }
                                            )
                                            .clickable { selectedHs = if (selected) null else prof }
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = prof.name,
                                            color = titleColor,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1.3f)
                                        )
                                        Text(
                                            text = prof.sessionTimeout.ifBlank { "0s" },
                                            color = subtitleColor,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${prof.sharedUsers} | ${prof.rateLimit.ifBlank { "-" }}",
                                            color = Color(0xFFD97706),
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    HorizontalDivider(color = cardBorder, thickness = 0.6.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Package Dialog
    if (showAddDialog) {
        if (mode == "USER_MANAGER") {
            UserManagerFullPackageEditorDialog(
                title = "إضافة باقة يوزرمانجر متكاملة",
                initialProfile = null,
                isEdit = false,
                isDarkTheme = isDarkTheme,
                onDismiss = { showAddDialog = false },
                onSave = { req ->
                    viewModel.saveUserManagerPackageFull(router, req, oldName = null)
                    showAddDialog = false
                }
            )
        } else {
            HotspotPackageEditorDialog(
                title = "إضافة باقة هوتسبوت جديدة",
                initialName = "",
                initialTimeout = "1d",
                initialRateLimit = "4M/4M",
                initialSharedUsers = "1",
                isEdit = false,
                isDarkTheme = isDarkTheme,
                onDismiss = { showAddDialog = false },
                onSave = { name, timeout, rate, shared ->
                    viewModel.addHotspotPackage(router, name, rate, shared, timeout)
                    showAddDialog = false
                }
            )
        }
    }

    // Edit Selected Package Dialog
    if (showEditDialog) {
        if (mode == "USER_MANAGER" && selectedUm != null) {
            val um = selectedUm!!
            UserManagerFullPackageEditorDialog(
                title = "تعديل باقة اليوزرمانجر [${um.name}]",
                initialProfile = um,
                isEdit = true,
                isDarkTheme = isDarkTheme,
                onDismiss = { showEditDialog = false },
                onSave = { req ->
                    viewModel.saveUserManagerPackageFull(router, req, oldName = um.name)
                    selectedUm = null
                    showEditDialog = false
                }
            )
        } else if (mode == "HOTSPOT" && selectedHs != null) {
            val hs = selectedHs!!
            HotspotPackageEditorDialog(
                title = "تعديل باقة الهوتسبوت [${hs.name}]",
                initialName = hs.name,
                initialTimeout = hs.sessionTimeout,
                initialRateLimit = hs.rateLimit,
                initialSharedUsers = hs.sharedUsers.toString(),
                isEdit = true,
                isDarkTheme = isDarkTheme,
                onDismiss = { showEditDialog = false },
                onSave = { newName, timeout, rate, shared ->
                    viewModel.editHotspotPackage(router, hs.name, newName, rate, shared, timeout)
                    selectedHs = null
                    showEditDialog = false
                }
            )
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirm) {
        val targetName = if (mode == "USER_MANAGER") selectedUm?.name else selectedHs?.name
        if (targetName != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = cardBg,
                titleContentColor = titleColor,
                textContentColor = subtitleColor,
                title = { Text("حذف الباقة [$targetName]", fontWeight = FontWeight.Bold) },
                text = { Text("هل أنت متأكد من حذف هذه الباقة نهائياً من راوتر MikroTik؟") },
                confirmButton = {
                    Button(
                        onClick = {
                            if (mode == "USER_MANAGER") {
                                viewModel.deleteUserManagerPackage(router, targetName)
                                selectedUm = null
                            } else {
                                viewModel.deleteHotspotPackage(router, targetName)
                                selectedHs = null
                            }
                            showDeleteConfirm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = crimsonRed)
                    ) {
                        Text("نعم، حذف", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showDeleteConfirm = false }) {
                        Text("إلغاء", color = titleColor)
                    }
                }
            )
        }
    }
}

@Composable
private fun EmptyPackagesNotice(message: String, textColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            fontSize = 12.sp,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun UserManagerFullPackageEditorDialog(
    title: String,
    initialProfile: UserManagerProfileEntity?,
    isEdit: Boolean,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserManagerProfileRequest) -> Unit
) {
    var name by remember { mutableStateOf(initialProfile?.name ?: "") }
    var nameForUsers by remember { mutableStateOf(initialProfile?.nameForUsers ?: "") }
    var validity by remember { mutableStateOf(initialProfile?.validity?.ifBlank { "30d" } ?: "30d") }
    var price by remember { mutableStateOf(initialProfile?.price?.ifBlank { "0" } ?: "500") }
    var startsWhen by remember { mutableStateOf(initialProfile?.startsWhen?.ifBlank { "first-auth" } ?: "first-auth") }
    var sharedUsersText by remember { mutableStateOf((initialProfile?.sharedUsers ?: 1).toString()) }

    var rateRx by remember { mutableStateOf(initialProfile?.rateLimitRx ?: "4M") }
    var rateTx by remember { mutableStateOf(initialProfile?.rateLimitTx ?: "2M") }
    var minRx by remember { mutableStateOf(initialProfile?.rateLimitMinRx ?: "") }
    var minTx by remember { mutableStateOf(initialProfile?.rateLimitMinTx ?: "") }
    var burstRx by remember { mutableStateOf(initialProfile?.rateLimitBurstRx ?: "") }
    var burstTx by remember { mutableStateOf(initialProfile?.rateLimitBurstTx ?: "") }
    var priority by remember { mutableStateOf(initialProfile?.rateLimitPriority ?: "") }

    var uptimeLimit by remember { mutableStateOf(initialProfile?.uptimeLimit ?: "") }
    var transferLimit by remember { mutableStateOf(initialProfile?.transferLimit ?: "") }
    var downloadLimit by remember { mutableStateOf(initialProfile?.downloadLimit ?: "") }
    var uploadLimit by remember { mutableStateOf(initialProfile?.uploadLimit ?: "") }

    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val labelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val fieldBg = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF8FAFF)
    val accentBlue = Color(0xFF1553D6)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = titleColor,
        unfocusedTextColor = titleColor,
        focusedContainerColor = fieldBg,
        unfocusedContainerColor = fieldBg,
        focusedBorderColor = accentBlue,
        unfocusedBorderColor = cardBorder
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .heightIn(max = 640.dp)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A2E8A))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            "متكامل مع User Manager v6 و v7 مع ربط Limitation تلقائياً",
                            fontSize = 10.sp,
                            color = Color(0xFFDBEAFE)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UmSectionCaption("1. البيانات الأساسية للباقة", accentBlue)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الباقة في الراوتر *", color = labelColor, fontSize = 12.sp) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("um_pkg_name_input")
                    )

                    OutlinedTextField(
                        value = nameForUsers,
                        onValueChange = { nameForUsers = it },
                        label = { Text("الاسم الظاهر للمشتركين (Name for Users)", color = labelColor, fontSize = 11.sp) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = price,
                            onValueChange = { v -> price = v.filter { it.isDigit() || it == '.' } },
                            label = { Text("السعر", color = labelColor, fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sharedUsersText,
                            onValueChange = { v -> sharedUsersText = v.filter { it.isDigit() } },
                            label = { Text("الأجهزة المشتركة", color = labelColor, fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = validity,
                        onValueChange = { validity = it },
                        label = { Text("مدة الصلاحية (Validity مثل 1d أو 30d أو unlimited)", color = labelColor, fontSize = 11.sp) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("1h", "12h", "1d", "7d", "30d", "unlimited").forEach { preset ->
                            FilterChip(
                                selected = validity.equals(preset, ignoreCase = true),
                                onClick = { validity = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("بدء احتساب الصلاحية (Starts When)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = labelColor)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = startsWhen != "assigned",
                            onClick = { startsWhen = "first-auth" },
                            label = { Text("عند أول دخول (first-auth)", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = startsWhen == "assigned",
                            onClick = { startsWhen = "assigned" },
                            label = { Text("فور التفعيل (assigned)", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(vertical = 2.dp))
                    UmSectionCaption("2. حدود السرعة والأولوية (Rate Limits)", accentBlue)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rateRx,
                            onValueChange = { rateRx = it },
                            label = { Text("سرعة التحميل RX (مثل 4M)", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rateTx,
                            onValueChange = { rateTx = it },
                            label = { Text("سرعة الرفع TX (مثل 2M)", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = minRx,
                            onValueChange = { minRx = it },
                            label = { Text("أدنى تحميل Min RX", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minTx,
                            onValueChange = { minTx = it },
                            label = { Text("أدنى رفع Min TX", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = burstRx,
                            onValueChange = { burstRx = it },
                            label = { Text("اندفاع تحميل Burst RX", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = burstTx,
                            onValueChange = { burstTx = it },
                            label = { Text("اندفاع رفع Burst TX", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = priority,
                        onValueChange = { v -> priority = v.filter { it.isDigit() } },
                        label = { Text("الأولوية Priority (1 إلى 8 - اختياري)", color = labelColor, fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(vertical = 2.dp))
                    UmSectionCaption("3. حدود الاستهلاك والوقت (Limitations)", accentBlue)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uptimeLimit,
                            onValueChange = { uptimeLimit = it },
                            label = { Text("حد الوقت (مثل 5h أو 1d)", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = transferLimit,
                            onValueChange = { transferLimit = it },
                            label = { Text("الرصيد الكلي (مثل 2G أو 500M)", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = downloadLimit,
                            onValueChange = { downloadLimit = it },
                            label = { Text("حد التحميل (مثل 1G)", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = uploadLimit,
                            onValueChange = { uploadLimit = it },
                            label = { Text("حد الرفع (مثل 500M)", color = labelColor, fontSize = 10.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Footer action buttons
                HorizontalDivider(color = cardBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("إلغاء", color = titleColor)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val shared = sharedUsersText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                onSave(
                                    UserManagerProfileRequest(
                                        name = name.trim(),
                                        nameForUsers = nameForUsers.trim(),
                                        validity = validity.trim(),
                                        price = price.trim(),
                                        startsWhen = startsWhen,
                                        sharedUsers = shared,
                                        rateLimitRx = rateRx.trim(),
                                        rateLimitTx = rateTx.trim(),
                                        rateLimitMinRx = minRx.trim(),
                                        rateLimitMinTx = minTx.trim(),
                                        rateLimitBurstRx = burstRx.trim(),
                                        rateLimitBurstTx = burstTx.trim(),
                                        rateLimitPriority = priority.trim(),
                                        downloadLimit = downloadLimit.trim(),
                                        uploadLimit = uploadLimit.trim(),
                                        transferLimit = transferLimit.trim(),
                                        uptimeLimit = uptimeLimit.trim()
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("um_pkg_save_btn")
                    ) {
                        Text(
                            if (isEdit) "حفظ ومزامنة مع الراوتر" else "إضافة وربط مع الراوتر",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UmSectionCaption(text: String, accentColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accentColor)
    }
}

@Composable
private fun HotspotPackageEditorDialog(
    title: String,
    initialName: String,
    initialTimeout: String,
    initialRateLimit: String,
    initialSharedUsers: String,
    isEdit: Boolean,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, timeout: String, rateLimit: String, sharedUsers: Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var timeout by remember { mutableStateOf(initialTimeout) }
    var rateLimit by remember { mutableStateOf(initialRateLimit) }
    var sharedUsersText by remember { mutableStateOf(initialSharedUsers) }

    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val labelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val fieldBg = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF8FAFF)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = titleColor)

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = titleColor,
                    unfocusedTextColor = titleColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    focusedBorderColor = Color(0xFF1553D6),
                    unfocusedBorderColor = cardBorder
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الباقة *", color = labelColor, fontSize = 12.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = timeout,
                    onValueChange = { timeout = it },
                    label = { Text("انتهاء الجلسة (مثال: 1d أو 2h)", color = labelColor, fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = rateLimit,
                    onValueChange = { rateLimit = it },
                    label = { Text("السرعة Rate Limit (مثال: 4M/4M)", color = labelColor, fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = sharedUsersText,
                    onValueChange = { v -> sharedUsersText = v.filter { it.isDigit() } },
                    label = { Text("عدد المستخدمين المشتركين (Shared Users)", color = labelColor, fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("إلغاء", color = titleColor)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val shared = sharedUsersText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                onSave(name.trim(), timeout.trim(), rateLimit.trim(), shared)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(if (isEdit) "حفظ التعديل" else "إضافة للراوتر", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
