package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.MikrotikVlan
import com.example.data.model.RouterEntity
import com.example.ui.TalalProViewModel

@Composable
fun VlanManagementSection(
    viewModel: TalalProViewModel,
    router: RouterEntity?,
    modifier: Modifier = Modifier
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val vlans by viewModel.vlans.collectAsState()
    val availableIfaces by viewModel.availableInterfaces.collectAsState()
    val isLoading by viewModel.isLoadingVlans.collectAsState()
    val isSaving by viewModel.isSavingVlan.collectAsState()

    val royalBlue = Color(0xFF0A2E8A)
    val brightBlue = Color(0xFF1553D6)
    val crimsonRed = Color(0xFFD90429)
    val emeraldGreen = Color(0xFF10B981)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingVlan by remember { mutableStateOf<MikrotikVlan?>(null) }
    var vlanToDelete by remember { mutableStateOf<MikrotikVlan?>(null) }
    var vlanForIpAssignment by remember { mutableStateOf<MikrotikVlan?>(null) }

    LaunchedEffect(router?.id) {
        if (router != null) {
            viewModel.loadVlans(router)
        }
    }

    val filteredVlans = remember(vlans, searchQuery) {
        if (searchQuery.isBlank()) {
            vlans
        } else {
            vlans.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.vlanId.toString().contains(searchQuery) ||
                    it.interfaceName.contains(searchQuery, ignoreCase = true) ||
                    it.comment.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary & Actions Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = brightBlue.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Lan, contentDescription = null, tint = accentBlue, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "إدارة شبكات الفيلان (VLANs)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = titleColor
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = brightBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${vlans.size} فيلان",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "عرض وتوليد وتعديل الفيلانات وعزل الشبكات في المايكروتك",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )
                        }
                    }

                    IconButton(
                        onClick = { router?.let { viewModel.loadVlans(it) } },
                        enabled = !isLoading && router != null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vlan_refresh_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = accentBlue)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "تحديث الفيلانات", tint = accentBlue)
                        }
                    }
                }

                HorizontalDivider(color = cardBorder)

                // Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeCount = vlans.count { !it.disabled }
                    val disabledCount = vlans.count { it.disabled }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = emeraldGreen.copy(alpha = if (isDarkTheme) 0.16f else 0.08f),
                        border = BorderStroke(1.dp, emeraldGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "الفعالة: ",
                                fontSize = 11.sp,
                                color = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF166534)
                            )
                            Text(
                                text = "$activeCount",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF047857)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = crimsonRed.copy(alpha = if (isDarkTheme) 0.16f else 0.06f),
                        border = BorderStroke(1.dp, crimsonRed.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "المعطلة: ",
                                fontSize = 11.sp,
                                color = if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFF9F1239)
                            )
                            Text(
                                text = "$disabledCount",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isDarkTheme) Color(0xFFF87171) else crimsonRed
                            )
                        }
                    }
                }

                // Search & Add Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("بحث (الاسم، المعرف، المنفذ)...", fontSize = 12.sp, color = subtitleColor) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح البحث", modifier = Modifier.size(16.dp), tint = subtitleColor)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor,
                            focusedContainerColor = innerBg,
                            unfocusedContainerColor = innerBg,
                            focusedBorderColor = brightBlue,
                            unfocusedBorderColor = cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vlan_search_input"),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = royalBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("vlan_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة فيلان", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // VLANs List / Empty State
        if (isLoading && vlans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = accentBlue)
                    Text("جاري استعلام شبكات الفيلان من الراوتر...", fontSize = 12.sp, color = subtitleColor)
                }
            }
        } else if (filteredVlans.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = innerBg, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Lan, contentDescription = null, tint = subtitleColor, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "لم يتم العثور على أي فيلان يطابق البحث"
                        } else {
                            "لا توجد شبكات فيلان (VLAN) مضافة في هذا الراوتر"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = titleColor
                    )
                    Text(
                        text = "يمكنك إضافة شبكة فيلان جديدة وتحديد رقم المعرف والمنفذ الأم لعزل حركة الشبكة فوراً.",
                        fontSize = 11.sp,
                        color = subtitleColor
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إنشاء أول فيلان الآن", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            filteredVlans.forEach { vlan ->
                VlanCardItem(
                    vlan = vlan,
                    isDarkTheme = isDarkTheme,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    innerBg = innerBg,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    brightBlue = brightBlue,
                    accentBlue = accentBlue,
                    emeraldGreen = emeraldGreen,
                    crimsonRed = crimsonRed,
                    onToggle = { viewModel.toggleVlan(router, vlan) },
                    onEdit = { editingVlan = vlan },
                    onDelete = { vlanToDelete = vlan },
                    onAssignIp = { vlanForIpAssignment = vlan }
                )
            }
        }
    }

    // Dialog: Add / Edit VLAN
    if (showAddDialog || editingVlan != null) {
        val currentEdit = editingVlan
        AddEditVlanDialog(
            vlan = currentEdit,
            availableInterfaces = availableIfaces,
            isSaving = isSaving,
            isDarkTheme = isDarkTheme,
            onDismiss = {
                showAddDialog = false
                editingVlan = null
            },
            onSave = { name, vlanId, iface, mtu, arp, comment ->
                if (currentEdit == null) {
                    viewModel.addVlan(router, name, vlanId, iface, mtu, arp, comment)
                } else {
                    viewModel.updateVlan(router, currentEdit.id.ifBlank { currentEdit.name }, name, vlanId, iface, mtu, arp, comment)
                }
                showAddDialog = false
                editingVlan = null
            }
        )
    }

    // Dialog: Delete Confirmation
    vlanToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { vlanToDelete = null },
            containerColor = cardBg,
            titleContentColor = titleColor,
            textContentColor = subtitleColor,
            title = { Text("حذف الفيلان [${target.name}]؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف الفيلان [${target.name}] ذات المعرف (${target.vlanId}) المرتبطة بالمنفذ [${target.interfaceName}]؟ سيتم إزالتها نهائياً من راوتر المايكروتك.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteVlan(router, target)
                        vlanToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = crimsonRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("نعم، احذف الفيلان", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { vlanToDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء", color = titleColor)
                }
            }
        )
    }

    // Dialog: Assign IP
    vlanForIpAssignment?.let { target ->
        AssignIpToVlanDialog(
            vlan = target,
            isDarkTheme = isDarkTheme,
            onDismiss = { vlanForIpAssignment = null },
            onConfirm = { ip ->
                viewModel.assignIpToVlan(router, target.name, ip)
                vlanForIpAssignment = null
            }
        )
    }
}

@Composable
fun VlanCardItem(
    vlan: MikrotikVlan,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    innerBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    brightBlue: Color,
    accentBlue: Color,
    emeraldGreen: Color,
    crimsonRed: Color,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAssignIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp),
        border = BorderStroke(1.dp, if (vlan.disabled) cardBorder else brightBlue.copy(alpha = 0.38f)),
        modifier = modifier.fillMaxWidth()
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
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (vlan.disabled) innerBg else brightBlue,
                        border = if (vlan.disabled) BorderStroke(1.dp, cardBorder) else null,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "V${vlan.vlanId}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (vlan.disabled) subtitleColor else Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = vlan.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (vlan.disabled) subtitleColor else titleColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (vlan.disabled) crimsonRed.copy(alpha = 0.14f) else emeraldGreen.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (vlan.disabled) "معطل" else if (vlan.running) "نشط ومفعل" else "مفعل",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (vlan.disabled) crimsonRed else emeraldGreen,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "المنفذ الأساسي: ${vlan.interfaceName} • MTU: ${vlan.mtu} • ARP: ${vlan.arp}",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                }

                Switch(
                    checked = !vlan.disabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = brightBlue
                    )
                )
            }

            if (vlan.comment.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = vlan.comment,
                        fontSize = 11.sp,
                        color = subtitleColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }

            if (vlan.rxByte > 0 || vlan.txByte > 0 || vlan.rxPacket > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "استلام: ${formatBytes(vlan.rxByte)} (${vlan.rxPacket} حزمة)",
                        fontSize = 10.sp,
                        color = emeraldGreen
                    )
                    Text(
                        text = "إرسال: ${formatBytes(vlan.txByte)} (${vlan.txPacket} حزمة)",
                        fontSize = 10.sp,
                        color = accentBlue
                    )
                }
            }

            HorizontalDivider(color = cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onAssignIp,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = brightBlue.copy(alpha = 0.14f),
                            contentColor = accentBlue
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعيين IP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onEdit,
                        border = BorderStroke(1.dp, cardBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = accentBlue)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل", fontSize = 11.sp, color = titleColor)
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الفيلان", tint = crimsonRed, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditVlanDialog(
    vlan: MikrotikVlan?,
    availableInterfaces: List<String>,
    isSaving: Boolean,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (name: String, vlanId: Int, iface: String, mtu: Int, arp: String, comment: String) -> Unit
) {
    val brightBlue = Color(0xFF1553D6)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = titleColor,
        unfocusedTextColor = titleColor,
        focusedContainerColor = innerBg,
        unfocusedContainerColor = innerBg,
        focusedBorderColor = brightBlue,
        unfocusedBorderColor = cardBorder,
        focusedLabelColor = accentBlue,
        unfocusedLabelColor = subtitleColor
    )

    var name by remember { mutableStateOf(vlan?.name ?: "vlan10") }
    var vlanIdText by remember { mutableStateOf(vlan?.vlanId?.toString() ?: "10") }
    var selectedIface by remember {
        mutableStateOf(vlan?.interfaceName ?: availableInterfaces.firstOrNull() ?: "ether1")
    }
    var mtuText by remember { mutableStateOf(vlan?.mtu?.toString() ?: "1500") }
    val arp by remember { mutableStateOf(vlan?.arp ?: "enabled") }
    var comment by remember { mutableStateOf(vlan?.comment ?: "") }

    var ifaceDropdownExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (vlan == null) "إضافة شبكة فيلان جديدة" else "تعديل الفيلان [${vlan.name}]",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = titleColor
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                HorizontalDivider(color = cardBorder)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الفيلان (Name) *") },
                    placeholder = { Text("مثال: vlan10_hotspot") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors,
                    leadingIcon = { Icon(Icons.Default.Label, contentDescription = null, tint = accentBlue) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = vlanIdText,
                        onValueChange = { vlanIdText = it },
                        label = { Text("معرف (VLAN ID) *") },
                        placeholder = { Text("1-4094") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = fieldColors
                    )

                    OutlinedTextField(
                        value = mtuText,
                        onValueChange = { mtuText = it },
                        label = { Text("حجم MTU") },
                        placeholder = { Text("1500") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = fieldColors
                    )
                }

                Box {
                    OutlinedTextField(
                        value = selectedIface,
                        onValueChange = { selectedIface = it },
                        label = { Text("المنفذ الأساسي (Interface) *") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        trailingIcon = {
                            IconButton(
                                onClick = { ifaceDropdownExpanded = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "اختيار المنفذ", tint = accentBlue)
                            }
                        }
                    )

                    DropdownMenu(
                        expanded = ifaceDropdownExpanded,
                        onDismissRequest = { ifaceDropdownExpanded = false }
                    ) {
                        val ifaces = if (availableInterfaces.isNotEmpty()) {
                            availableInterfaces
                        } else {
                            listOf("ether1", "ether2", "ether3", "ether4", "ether5", "bridge", "sfp1")
                        }
                        ifaces.forEach { iface ->
                            DropdownMenuItem(
                                text = { Text(iface) },
                                onClick = {
                                    selectedIface = iface
                                    ifaceDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("ملاحظة توضيحية (Comment)") },
                    placeholder = { Text("مثال: فيلان خاص بشبكة الضيوف") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        val idVal = vlanIdText.toIntOrNull() ?: 10
                        val mtuVal = mtuText.toIntOrNull() ?: 1500
                        onSave(name, idVal, selectedIface, mtuVal, arp, comment)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    enabled = !isSaving
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (vlan == null) "إنشاء الفيلان في الراوتر" else "حفظ التعديلات في الراوتر",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AssignIpToVlanDialog(
    vlan: MikrotikVlan,
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (ip: String) -> Unit
) {
    val brightBlue = Color(0xFF1553D6)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE2E8F0)
    val innerBg = if (isDarkTheme) Color(0xFF0F1A33) else Color(0xFFF8FAFF)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF071E66)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentBlue = if (isDarkTheme) Color(0xFF60A5FA) else brightBlue

    var ipText by remember { mutableStateOf("192.168.${vlan.vlanId}.1/24") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تعيين عنوان IP لـ [${vlan.name}]",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = titleColor
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = subtitleColor)
                    }
                }

                Text(
                    text = "أدخل عنوان IP مع القناع (Subnet Mask) لتعيينه مباشرة لواجهة الفيلان بالراوتر:",
                    fontSize = 11.sp,
                    color = subtitleColor
                )

                OutlinedTextField(
                    value = ipText,
                    onValueChange = { ipText = it },
                    label = { Text("عنوان IP مع القناع (CIDR) *") },
                    placeholder = { Text("مثال: 10.10.10.1/24") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = titleColor,
                        unfocusedTextColor = titleColor,
                        focusedContainerColor = innerBg,
                        unfocusedContainerColor = innerBg,
                        focusedBorderColor = brightBlue,
                        unfocusedBorderColor = cardBorder,
                        focusedLabelColor = accentBlue,
                        unfocusedLabelColor = subtitleColor
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf("10.10.${vlan.vlanId}.1/24", "172.16.${vlan.vlanId}.1/24", "192.168.${vlan.vlanId}.1/24")
                    presets.forEach { pre ->
                        SuggestionChip(
                            onClick = { ipText = pre },
                            label = { Text(pre, fontSize = 10.sp, color = titleColor) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Button(
                    onClick = { onConfirm(ipText) },
                    colors = ButtonDefaults.buttonColors(containerColor = brightBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تطبيق العنوان في الراوتر الآن", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.2f MB", mb)
        kb >= 1.0 -> String.format("%.1f KB", kb)
        else -> "$bytes B"
    }
}
