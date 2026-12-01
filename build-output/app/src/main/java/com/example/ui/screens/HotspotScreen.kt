package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.*
import com.example.ui.TalalProViewModel
import com.example.ui.theme.*

enum class HotspotTab(val title: String) {
    USERS("مستخدمي الهوتسبوت"),
    ACTIVE("الجلسات النشطة المتصلة"),
    PROFILES("الباقات والسرعات"),
    GENERATOR("توليد كروت هوتسبوت")
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val isSyncing by viewModel.isSyncingHotspot.collectAsState()

    var currentTab by remember { mutableStateOf(HotspotTab.USERS) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddUserDialog by remember { mutableStateOf(false) }

    LaunchedEffect(routers) {
        if (selectedRouter == null && routers.isNotEmpty()) {
            viewModel.selectHotspotRouter(routers.first())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "إدارة الهوتسبوت (Hotspot Manager)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryLight
                        )
                        Text(
                            text = "إدارة مستخدمي الكروت، فصل الجلسات، وسرعات البروفايلات",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryLight
                        )
                    }
                },
                actions = {
                    selectedRouter?.let { router ->
                        IconButton(onClick = { viewModel.syncHotspotData(router) }) {
                            Icon(Icons.Default.Sync, contentDescription = "مزامنة", tint = PrimaryBlue)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8FAFC),
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Router Selector Bar (Per Router independent)
            Surface(
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("راوتر الهوتسبوت:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimaryLight)
                    }

                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.clickable { expanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedRouter?.name ?: "اختر راوتر...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryNavy
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextMutedLight)
                            }
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            routers.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r.name, fontWeight = if (r.id == selectedRouter?.id) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        viewModel.selectHotspotRouter(r)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PrimaryBlue)
            }

            // Category Grid Selector (شبكة أقسام الهوتسبوت الاحترافية)
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Section 1: Hotspot Users
                        HotspotGridCard(
                            title = "مستخدمي الهوتسبوت",
                            subtitle = "${users.size} مستخدم وكارت",
                            icon = Icons.Default.Group,
                            isSelected = currentTab == HotspotTab.USERS,
                            gradient = listOf(Color(0xFF0284C7), Color(0xFF0369A1)),
                            modifier = Modifier.weight(1f),
                            onClick = { currentTab = HotspotTab.USERS }
                        )

                        // Section 2: Active Sessions
                        HotspotGridCard(
                            title = "الجلسات النشطة المتصلة",
                            subtitle = "${activeSessions.size} متصل الآن",
                            icon = Icons.Default.OnlinePrediction,
                            isSelected = currentTab == HotspotTab.ACTIVE,
                            gradient = listOf(Color(0xFF16A34A), Color(0xFF15803D)),
                            modifier = Modifier.weight(1f),
                            onClick = { currentTab = HotspotTab.ACTIVE }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Section 3: Profiles
                        HotspotGridCard(
                            title = "الباقات والسرعات",
                            subtitle = "${profiles.size} باقة محددة",
                            icon = Icons.Default.Speed,
                            isSelected = currentTab == HotspotTab.PROFILES,
                            gradient = listOf(Color(0xFFEA580C), Color(0xFFC2410C)),
                            modifier = Modifier.weight(1f),
                            onClick = { currentTab = HotspotTab.PROFILES }
                        )

                        // Section 4: Generator
                        HotspotGridCard(
                            title = "توليد كروت بالدفعة",
                            subtitle = "توليد وطباعة فورية",
                            icon = Icons.Default.AutoAwesome,
                            isSelected = currentTab == HotspotTab.GENERATOR,
                            gradient = listOf(Color(0xFF8B5CF6), Color(0xFF7C3AED)),
                            modifier = Modifier.weight(1f),
                            onClick = { currentTab = HotspotTab.GENERATOR }
                        )
                    }
                }
            }

            // Tab Content
            when (currentTab) {
                HotspotTab.USERS -> {
                    HotspotUsersContent(
                        users = users,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onAddUserClick = { showAddUserDialog = true },
                        onDeleteUser = { user ->
                            selectedRouter?.let { r -> viewModel.deleteHotspotUser(r, user) }
                        }
                    )
                }
                HotspotTab.ACTIVE -> {
                    HotspotActiveContent(
                        sessions = activeSessions,
                        onDisconnect = { session ->
                            selectedRouter?.let { r -> viewModel.disconnectHotspotSession(r, session) }
                        }
                    )
                }
                HotspotTab.PROFILES -> {
                    HotspotProfilesContent(profiles = profiles)
                }
                HotspotTab.GENERATOR -> {
                    selectedRouter?.let { r ->
                        HotspotGeneratorContent(
                            router = r,
                            profiles = profiles,
                            onGenerate = { prefix, count, profile, len, uptime, bytes ->
                                viewModel.generateBatchHotspotCards(r, prefix, count, profile, len, uptime, bytes)
                            }
                        )
                    } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("يرجى اختيار راوتر أولاً لتوليد كروت الهوتسبوت", color = TextSecondaryLight)
                    }
                }
            }
        }
    }

    if (showAddUserDialog && selectedRouter != null) {
        AddHotspotUserDialog(
            profiles = profiles,
            onDismiss = { showAddUserDialog = false },
            onSave = { name, pass, prof, comment, uptime, bytes ->
                viewModel.addHotspotUser(selectedRouter!!, name, pass, prof, comment, uptime, bytes)
                showAddUserDialog = false
            }
        )
    }
}

@Composable
private fun HotspotUsersContent(
    users: List<HotspotUserEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddUserClick: () -> Unit,
    onDeleteUser: (HotspotUserEntity) -> Unit
) {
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
        contentPadding = PaddingValues(16.dp),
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
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMutedLight) },
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onAddUserClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة مستخدم", fontSize = 12.sp)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Column(modifier = Modifier.padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = TextMutedLight, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("لا يوجد مستخدمي هوتسبوت مسجلين", fontWeight = FontWeight.Bold, color = TextPrimaryLight)
                        Text("اضغط على 'إضافة مستخدم' أو قم بتوليد كروت جديدة", fontSize = 11.sp, color = TextSecondaryLight)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { user ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = if (user.isOnline) Color(0xFF10B981).copy(alpha = 0.15f) else PrimaryBlue.copy(alpha = 0.1f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (user.isOnline) Icons.Default.Wifi else Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (user.isOnline) Color(0xFF10B981) else PrimaryBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = user.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimaryLight)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    if (user.isOnline) {
                                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFDCFCE7)) {
                                            Text("متصل الآن", color = Color(0xFF047857), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = "كلمة المرور: ${user.password} | البروفايل: ${user.profile}",
                                    fontSize = 11.sp,
                                    color = TextSecondaryLight
                                )
                            }
                        }

                        IconButton(onClick = { onDeleteUser(user) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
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
    onDisconnect: (HotspotActiveSessionEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الجلسات النشطة المتصلة حالياً", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFDCFCE7)) {
                    Text("المتصلين: ${sessions.size}", color = Color(0xFF047857), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد جلسات نشطة متصلة في الوقت الحالي", color = TextSecondaryLight)
                    }
                }
            }
        } else {
            items(sessions, key = { it.id }) { s ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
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
                                Text(text = s.username, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryNavy)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = s.ipAddress, fontSize = 11.sp, color = PrimaryBlue)
                            }
                            Text(
                                text = "MAC: ${s.macAddress} | مدة الاتصال: ${s.uptime}",
                                fontSize = 11.sp,
                                color = TextSecondaryLight
                            )
                        }

                        Button(
                            onClick = { onDisconnect(s) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("فصل الجلسة", color = Color(0xFFB91C1C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotProfilesContent(profiles: List<HotspotProfileEntity>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("باقات وبروفايلات الهوتسبوت", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimaryLight)
            Text("السرعات المحددة وعدد الأجهزة المسموحة لكل باقة", fontSize = 11.sp, color = TextSecondaryLight)
        }

        if (profiles.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("لم يتم العثور على بروفايلات هوتسبوت محملة", color = TextSecondaryLight)
                    }
                }
            }
        } else {
            items(profiles, key = { it.id }) { prof ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = prof.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryNavy)
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFEFF6FF)) {
                                Text("السرعة: ${prof.rateLimit}", color = PrimaryBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "المستخدمين المشتركين: ${prof.sharedUsers} | انتهاء الجلسة: ${prof.sessionTimeout}", fontSize = 12.sp, color = TextSecondaryLight)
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
    onGenerate: (prefix: String, count: Int, profile: String, len: Int, uptime: String, bytes: String) -> Unit
) {
    var prefix by remember { mutableStateOf("1") }
    var countText by remember { mutableStateOf("50") }
    var lengthText by remember { mutableStateOf("6") }
    var selectedProfile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var limitUptime by remember { mutableStateOf("2h") }
    var limitBytes by remember { mutableStateOf("500M") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("مولد كروت الهوتسبوت السريع", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryNavy)
                    Text("إنشاء وإرسال دفعة كروت هوتسبوت مباشرة إلى الراوتر [${router.name}]", fontSize = 11.sp, color = TextSecondaryLight)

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
                        label = { Text("طول أرقام الكرت") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = selectedProfile,
                        onValueChange = { selectedProfile = it },
                        label = { Text("اسم بروفايل الهوتسبوت") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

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

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            val count = countText.toIntOrNull() ?: 50
                            val len = lengthText.toIntOrNull() ?: 6
                            onGenerate(prefix, count, selectedProfile, len, limitUptime, limitBytes)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("توليد كروت الهوتسبوت وإرسالها للراوتر", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddHotspotUserDialog(
    profiles: List<HotspotProfileEntity>,
    onDismiss: () -> Unit,
    onSave: (name: String, pass: String, profile: String, comment: String, limitUptime: String, limitBytes: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var comment by remember { mutableStateOf("") }
    var limitUptime by remember { mutableStateOf("") }
    var limitBytes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إضافة مستخدم هوتسبوت جديد", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryNavy)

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
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("حفظ المستخدم")
                    }
                }
            }
        }
    }
}

@Composable
fun HotspotGridCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    gradient: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF0FDF4).takeIf { gradient[0] == Color(0xFF16A34A) } ?: Color(0xFFEFF6FF) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) gradient[0] else BorderLight
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(gradient))
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) PrimaryNavy else TextPrimaryLight,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = if (isSelected) gradient[0] else TextSecondaryLight,
                    maxLines = 1
                )
            }
        }
    }
}

