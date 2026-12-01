package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.RouterEntity
import com.example.data.utils.DeviceUtils
import com.example.ui.ConnectionInputMethod
import com.example.ui.ConnectionScreenTab
import com.example.ui.TalalProViewModel
import java.io.BufferedReader
import java.io.InputStreamReader

private val DeepRoyalBlue = Color(0xFF0A2E8A)
private val BrightRoyalBlue = Color(0xFF1553D6)
private val CrimsonRed = Color(0xFFD90429)
private val SoftBlueSurface = Color(0xFFEFF4FF)
private val SoftRedSurface = Color(0xFFFEECEE)

@Composable
fun RouterConnectionScreen(
    viewModel: TalalProViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val selectedTab by viewModel.connectionTab.collectAsState()
    val connectionMethod by viewModel.connectionMethod.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isConnecting by viewModel.isConnecting.collectAsState()
    val isTesting by viewModel.isTestingConnection.collectAsState()
    val feedback by viewModel.connectionFeedback.collectAsState()
    val selectedRouterId by viewModel.selectedRegisteredRouterId.collectAsState()

    var showAccountIdDialog by remember { mutableStateOf(false) }
    var routerToDelete by remember { mutableStateOf<RouterEntity?>(null) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val content = BufferedReader(InputStreamReader(stream)).readText()
                    viewModel.importEncryptedBackup(content)
                }
            } catch (e: Exception) {
                viewModel.snackbarMessage.value = "تعذر قراءة الملف المحدد"
            }
        }
    }

    val bgTop = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF2F6FE)
    val bgMid = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFFFFFF)
    val bgBottom = if (isDarkTheme) Color(0xFF091024) else Color(0xFFF5F8FF)
    val cardBg = if (isDarkTheme) Color(0xFF13203C) else Color.White
    val cardBorder = if (isDarkTheme) Color(0xFF23355A) else Color(0xFFE4ECF7)
    val primaryText = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F1E3D)
    val secondaryText = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
    ) {
        // Decorative corner waves matching screenshots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Bottom-left red wave accent
            val redPath = Path().apply {
                moveTo(0f, h * 0.87f)
                quadraticTo(w * 0.14f, h * 0.94f, w * 0.42f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = redPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFD90429), Color(0xFFEF233C)),
                    start = Offset(0f, h * 0.87f),
                    end = Offset(w * 0.42f, h)
                )
            )

            // Bottom-right blue wave accent
            val bluePath = Path().apply {
                moveTo(w, h * 0.84f)
                quadraticTo(w * 0.72f, h * 0.92f, w * 0.36f, h)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = bluePath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF1553D6), Color(0xFF07216B)),
                    start = Offset(w, h * 0.84f),
                    end = Offset(w * 0.36f, h)
                )
            )

            // Subtle dot grid accent
            val dotColor = if (isDarkTheme) Color.White.copy(alpha = 0.05f) else DeepRoyalBlue.copy(alpha = 0.08f)
            for (row in 0..5) {
                for (col in 0..4) {
                    drawCircle(
                        color = dotColor,
                        radius = 2.5f,
                        center = Offset(w * 0.88f + col * 14f, h * 0.76f + row * 14f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // 1. TOP BRAND HEADER BANNER
            ConnectionBrandHeader(
                isDarkTheme = isDarkTheme,
                onGlobeClick = {
                    val nextMethod = if (connectionMethod == ConnectionInputMethod.IP) {
                        ConnectionInputMethod.DOMAIN
                    } else {
                        ConnectionInputMethod.IP
                    }
                    viewModel.selectConnectionMethod(nextMethod)
                    viewModel.selectConnectionTab(ConnectionScreenTab.LOGIN_DETAILS)
                },
                onThemeToggle = { viewModel.toggleDarkTheme() }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. DUAL TOP TAB SWITCHER (بيانات الدخول | الراوترات المسجلة)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConnectionTopTabButton(
                    title = "الراوترات المسجلة",
                    icon = Icons.Default.Router,
                    isSelected = selectedTab == ConnectionScreenTab.REGISTERED_ROUTERS,
                    isDarkTheme = isDarkTheme,
                    onClick = { viewModel.selectConnectionTab(ConnectionScreenTab.REGISTERED_ROUTERS) },
                    testTag = "tab_registered_routers",
                    modifier = Modifier.weight(1f)
                )

                ConnectionTopTabButton(
                    title = "بيانات الدخول",
                    icon = Icons.AutoMirrored.Filled.Login,
                    isSelected = selectedTab == ConnectionScreenTab.LOGIN_DETAILS,
                    isDarkTheme = isDarkTheme,
                    onClick = { viewModel.selectConnectionTab(ConnectionScreenTab.LOGIN_DETAILS) },
                    testTag = "tab_login_details",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. TAB CONTENT
            if (selectedTab == ConnectionScreenTab.LOGIN_DETAILS) {
                LoginDetailsTabContent(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    isConnecting = isConnecting,
                    isTesting = isTesting,
                    feedback = feedback,
                    onOpenAccountId = { showAccountIdDialog = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                RegisteredRoutersTabContent(
                    viewModel = viewModel,
                    routers = routers,
                    selectedRouterId = selectedRouterId,
                    isRefreshing = isRefreshing,
                    isConnecting = isConnecting,
                    isDarkTheme = isDarkTheme,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onSelectRouter = { viewModel.selectedRegisteredRouterId.value = it.id },
                    onQuickConnect = { viewModel.quickConnectRouter(it) },
                    onEditRouter = { viewModel.editRegisteredRouter(it) },
                    onRequestDelete = { routerToDelete = it },
                    onImportEncrypted = {
                        importBackupLauncher.launch(arrayOf("*/*"))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Snackbar Host anchored safely above bottom navigation bars
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }

    // Account / Device ID Dialog ("معرف حسابي")
    if (showAccountIdDialog) {
        val fingerprint = remember { DeviceUtils.getDeviceFingerprint(context) }
        val deviceModel = remember { DeviceUtils.getDeviceModel() }
        val androidVer = remember { DeviceUtils.getAndroidVersion() }

        Dialog(onDismissRequest = { showAccountIdDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftBlueSurface,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Badge,
                                contentDescription = null,
                                tint = DeepRoyalBlue,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Text(
                        text = "معرف حسابي والجهاز",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkTheme) Color(0xFF0B132B) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "المعرف الفريد للجهاز:",
                                fontSize = 11.sp,
                                color = secondaryText
                            )
                            Text(
                                text = fingerprint,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrightRoyalBlue,
                                letterSpacing = 1.sp
                            )
                            HorizontalDivider(color = cardBorder)
                            Text(
                                text = "نوع الجهاز: $deviceModel",
                                fontSize = 12.sp,
                                color = primaryText
                            )
                            Text(
                                text = "النظام: $androidVer",
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                            Text(
                                text = "الراوترات المسجلة محلياً: ${routers.size}",
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAccountIdDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("إغلاق")
                        }

                        Button(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(fingerprint))
                                viewModel.snackbarMessage.value = "تم نسخ المعرف إلى الحافظة"
                                showAccountIdDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepRoyalBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نسخ المعرف", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    routerToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { routerToDelete = null },
            title = { Text("حذف الراوتر", fontWeight = FontWeight.Bold) },
            text = { Text("هل تريد حذف الراوتر (${target.name.ifBlank { target.host }}) من قائمة الراوترات المسجلة؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRouter(target)
                        routerToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { routerToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun ConnectionBrandHeader(
    isDarkTheme: Boolean,
    onGlobeClick: () -> Unit,
    onThemeToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        border = BorderStroke(1.5.dp, if (isDarkTheme) Color(0xFF28427B) else Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDarkTheme) {
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF450A17), Color(0xFF15254B), Color(0xFF07216B))
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFEFF5FF), Color(0xFF0A2E8A))
                        )
                    }
                )
        ) {
            // Wave accent matching the screenshot banner
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Left crimson wave corner
                val leftWave = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.24f, 0f)
                    quadraticTo(w * 0.14f, h * 0.65f, 0f, h * 0.92f)
                    close()
                }
                drawPath(
                    path = leftWave,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFC90428), Color(0xFFEF233C)),
                        start = Offset(0f, 0f),
                        end = Offset(w * 0.24f, h)
                    )
                )

                // Right deep blue wave sweep
                val rightWave = Path().apply {
                    moveTo(w * 0.56f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h)
                    lineTo(w * 0.36f, h)
                    quadraticTo(w * 0.50f, h * 0.45f, w * 0.56f, 0f)
                    close()
                }
                drawPath(
                    path = rightWave,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1D4ED8).copy(alpha = 0.45f), Color(0xFF061E66)),
                        start = Offset(w * 0.36f, 0f),
                        end = Offset(w, h)
                    )
                )
            }

            // Force LTR inside header so Logo+ABOTALAL CARDS is on visual left and Globe/Moon/Version are on visual right
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Glowing Router Icon Box
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = DeepRoyalBlue,
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.background(
                                    Brush.verticalGradient(listOf(BrightRoyalBlue, DeepRoyalBlue))
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Router,
                                    contentDescription = "ABOTALAL CARDS",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Brand Name: ABOTALAL CARDS
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("ABOTALAL ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = Color(0xFFE11D48),
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic
                                    )
                                ) {
                                    append("CARDS")
                                }
                            },
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("header_brand_title")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Globe button
                        Surface(
                            onClick = onGlobeClick,
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("header_globe_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = "تبديل طريقة الاتصال",
                                    tint = DeepRoyalBlue,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // Moon / Sun Dark Mode toggle button
                        Surface(
                            onClick = onThemeToggle,
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("header_theme_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.WbSunny else Icons.Default.NightsStay,
                                    contentDescription = "تبديل المظهر",
                                    tint = DeepRoyalBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Version pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepRoyalBlue,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "v3.0",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionTopTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = Color.Transparent,
        shadowElevation = if (isSelected) 6.dp else 2.dp,
        border = if (isSelected) null else BorderStroke(
            1.dp,
            if (isDarkTheme) Color(0xFF23355A) else Color(0xFFDCE6F4)
        ),
        modifier = modifier
            .height(50.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isSelected) {
                        Brush.horizontalGradient(listOf(Color(0xFF07226E), BrightRoyalBlue))
                    } else {
                        SolidColor(if (isDarkTheme) Color(0xFF13203C) else Color.White)
                    }
                )
                .padding(horizontal = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else if (isDarkTheme) Color.White else Color(0xFF0F1E3D),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LoginDetailsTabContent(
    viewModel: TalalProViewModel,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    primaryText: Color,
    secondaryText: Color,
    isConnecting: Boolean,
    isTesting: Boolean,
    feedback: Pair<Boolean, String>?,
    onOpenAccountId: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connectionMethod by viewModel.connectionMethod.collectAsState()
    val ip1 by viewModel.ipOctet1.collectAsState()
    val ip2 by viewModel.ipOctet2.collectAsState()
    val ip3 by viewModel.ipOctet3.collectAsState()
    val ip4 by viewModel.ipOctet4.collectAsState()
    val domainHost by viewModel.domainHost.collectAsState()
    val portInput by viewModel.portInput.collectAsState()
    val username by viewModel.usernameInput.collectAsState()
    val password by viewModel.passwordInput.collectAsState()
    val routerName by viewModel.routerNameInput.collectAsState()

    val rememberPassword by viewModel.rememberPassword.collectAsState()
    val syncDb by viewModel.syncDatabaseOnLogin.collectAsState()
    val backupUm by viewModel.backupUserManagerOnLogin.collectAsState()
    val advancedMode by viewModel.advancedMode.collectAsState()

    var passwordVisible by remember { mutableStateOf(false) }

    val f1 = remember { FocusRequester() }
    val f2 = remember { FocusRequester() }
    val f3 = remember { FocusRequester() }
    val f4 = remember { FocusRequester() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section label: طريقة الاتصال + small router badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDarkTheme) Color(0xFF1D3366) else SoftBlueSurface,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Router,
                        contentDescription = null,
                        tint = BrightRoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "طريقة الاتصال",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }

        // Method Selector Card: رابط (Domain) | عنوان (IP)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MethodChoiceChip(
                    title = "رابط (Domain)",
                    icon = Icons.Default.Language,
                    isSelected = connectionMethod == ConnectionInputMethod.DOMAIN,
                    isDarkTheme = isDarkTheme,
                    onClick = { viewModel.selectConnectionMethod(ConnectionInputMethod.DOMAIN) },
                    testTag = "method_domain_button",
                    modifier = Modifier.weight(1f)
                )

                MethodChoiceChip(
                    title = "عنوان (IP)",
                    icon = Icons.Default.Lan,
                    isSelected = connectionMethod == ConnectionInputMethod.IP,
                    isDarkTheme = isDarkTheme,
                    onClick = { viewModel.selectConnectionMethod(ConnectionInputMethod.IP) },
                    testTag = "method_ip_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Address + Port Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Address Card (Right in RTL)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.weight(0.72f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (connectionMethod == ConnectionInputMethod.IP) "العنوان" else "عنوان الرابط / الكلاود",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryText
                        )
                        Icon(
                            imageVector = if (connectionMethod == ConnectionInputMethod.IP) Icons.Default.Lan else Icons.Default.Language,
                            contentDescription = null,
                            tint = CrimsonRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (connectionMethod == ConnectionInputMethod.IP) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IpOctetBox(
                                    value = ip1,
                                    placeholder = "172",
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    focusRequester = f1,
                                    onNext = { f2.requestFocus() },
                                    onValueChange = { next ->
                                        viewModel.ipOctet1.value = next
                                        if (next.length == 3) f2.requestFocus()
                                    },
                                    testTag = "ip_octet_1",
                                    modifier = Modifier.weight(1f)
                                )
                                Text(".", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = secondaryText)
                                IpOctetBox(
                                    value = ip2,
                                    placeholder = "16",
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    focusRequester = f2,
                                    onNext = { f3.requestFocus() },
                                    onValueChange = { next ->
                                        viewModel.ipOctet2.value = next
                                        if (next.length == 3) f3.requestFocus()
                                    },
                                    testTag = "ip_octet_2",
                                    modifier = Modifier.weight(1f)
                                )
                                Text(".", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = secondaryText)
                                IpOctetBox(
                                    value = ip3,
                                    placeholder = "0",
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    focusRequester = f3,
                                    onNext = { f4.requestFocus() },
                                    onValueChange = { next ->
                                        viewModel.ipOctet3.value = next
                                        if (next.length == 3) f4.requestFocus()
                                    },
                                    testTag = "ip_octet_3",
                                    modifier = Modifier.weight(1f)
                                )
                                Text(".", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = secondaryText)
                                IpOctetBox(
                                    value = ip4,
                                    placeholder = "1",
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    focusRequester = f4,
                                    onNext = {},
                                    onValueChange = { next ->
                                        viewModel.ipOctet4.value = next
                                    },
                                    testTag = "ip_octet_4",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            BasicTextField(
                                value = domainHost,
                                onValueChange = { viewModel.domainHost.value = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = primaryText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(BrightRoyalBlue),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Next
                                ),
                                decorationBox = { inner ->
                                    Box(modifier = Modifier.padding(vertical = 8.dp)) {
                                        if (domainHost.isEmpty()) {
                                            Text(
                                                text = "xxxx.sn.mynetname.net",
                                                color = secondaryText.copy(alpha = 0.6f),
                                                fontSize = 13.sp
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("domain_host_input")
                            )
                        }
                    }
                }
            }

            // Port Card (Left in RTL)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.weight(0.28f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "بورت",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText
                    )
                    BasicTextField(
                        value = portInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(5)
                            viewModel.portInput.value = digits
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = if (isDarkTheme) Color(0xFF60A5FA) else DeepRoyalBlue,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(BrightRoyalBlue),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("port_input")
                    )
                }
            }
        }

        // Username Card (اسم المستخدم)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اسم المستخدم",
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                    BasicTextField(
                        value = username,
                        onValueChange = { viewModel.usernameInput.value = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(BrightRoyalBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.padding(top = 2.dp)) {
                                if (username.isEmpty()) {
                                    Text(
                                        text = "admin",
                                        color = secondaryText.copy(alpha = 0.5f),
                                        fontSize = 14.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("router_username_input")
                    )
                }
            }
        }

        // Password Card (كلمة المرور)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "كلمة المرور",
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                    BasicTextField(
                        value = password,
                        onValueChange = { viewModel.passwordInput.value = it },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        textStyle = TextStyle(
                            color = primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(BrightRoyalBlue),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.loginToMikroTikRouter() }
                        ),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.padding(top = 2.dp)) {
                                if (password.isEmpty()) {
                                    Text(
                                        text = "••••••••",
                                        color = secondaryText.copy(alpha = 0.5f),
                                        fontSize = 14.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("router_password_input")
                    )
                }
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                        tint = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue
                    )
                }
            }
        }

        // Inline Connection Status Feedback Banner
        AnimatedVisibility(visible = feedback != null) {
            feedback?.let { (ok, msg) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ok) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                    border = BorderStroke(1.dp, if (ok) Color(0xFF10B981) else Color(0xFFEF4444)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (ok) Color(0xFF065F46) else Color(0xFF991B1B),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // 3 Action Buttons Row: تسجيل الدخول | اختبار الاتصال | معرف حسابي
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Primary Login CTA (Red -> Blue Gradient)
            Surface(
                onClick = { if (!isConnecting) viewModel.loginToMikroTikRouter() },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp)
                    .testTag("router_login_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(CrimsonRed, DeepRoyalBlue)
                            )
                        )
                        .padding(horizontal = 8.dp)
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "تسجيل الدخول",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Test Connection Button
            Surface(
                onClick = { if (!isTesting) viewModel.testRouterConnectionFromForm() },
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .weight(1.05f)
                    .height(48.dp)
                    .testTag("test_connection_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            color = BrightRoyalBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lan,
                                contentDescription = null,
                                tint = BrightRoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "اختبار الاتصال",
                                color = primaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Account ID Button
            Surface(
                onClick = onOpenAccountId,
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("account_id_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "معرف حسابي",
                            color = primaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Login Options Header (خيارات الدخول)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDarkTheme) Color(0xFF45121B) else SoftRedSurface,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = CrimsonRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "خيارات الدخول",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }

        // Option 1: Remember password encrypted
        LoginOptionCheckboxCard(
            title = "تذكر كلمة المرور (سيتم حفظها بأمان)",
            icon = Icons.Default.Lock,
            iconBg = if (isDarkTheme) Color(0xFF45121B) else SoftRedSurface,
            iconTint = CrimsonRed,
            checked = rememberPassword,
            checkColor = CrimsonRed,
            cardBg = cardBg,
            cardBorder = cardBorder,
            textColor = primaryText,
            onCheckedChange = { viewModel.rememberPassword.value = it },
            testTag = "checkbox_remember_password"
        )

        // Option 2: Sync database on login
        LoginOptionCheckboxCard(
            title = "دخول يعمل مزامنة لقاعدة البيانات",
            icon = Icons.Default.Sync,
            iconBg = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface,
            iconTint = BrightRoyalBlue,
            checked = syncDb,
            checkColor = DeepRoyalBlue,
            cardBg = cardBg,
            cardBorder = cardBorder,
            textColor = primaryText,
            onCheckedChange = { viewModel.syncDatabaseOnLogin.value = it },
            testTag = "checkbox_sync_db"
        )

        // Option 3: Backup UserManager on login
        LoginOptionCheckboxCard(
            title = "حفظ نسخة احتياطية لليوزرمانجر",
            icon = Icons.Default.CloudDownload,
            iconBg = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface,
            iconTint = BrightRoyalBlue,
            checked = backupUm,
            checkColor = DeepRoyalBlue,
            cardBg = cardBg,
            cardBorder = cardBorder,
            textColor = primaryText,
            onCheckedChange = { viewModel.backupUserManagerOnLogin.value = it },
            testTag = "checkbox_backup_um"
        )

        // Option 4: Advanced toggle (متقدم)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cardBg,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.advancedMode.value = !advancedMode }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDarkTheme) Color(0xFF45121B) else SoftRedSurface,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = CrimsonRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "متقدم",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText
                    )
                }

                Switch(
                    checked = advancedMode,
                    onCheckedChange = { viewModel.advancedMode.value = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CrimsonRed,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.testTag("switch_advanced_mode")
                )
            }
        }

        // Expandable Optional Router Name Card
        AnimatedVisibility(visible = advancedMode) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Router,
                                contentDescription = null,
                                tint = DeepRoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    BasicTextField(
                        value = routerName,
                        onValueChange = { viewModel.routerNameInput.value = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(BrightRoyalBlue),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.padding(vertical = 6.dp)) {
                                if (routerName.isEmpty()) {
                                    Text(
                                        text = "اسم الراوتر (اختياري)",
                                        color = secondaryText,
                                        fontSize = 13.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("optional_router_name_input")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MethodChoiceChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = if (isSelected) null else BorderStroke(
            1.dp,
            if (isDarkTheme) Color(0xFF28427B) else Color(0xFFE2E8F0)
        ),
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isSelected) {
                        Brush.horizontalGradient(listOf(DeepRoyalBlue, BrightRoyalBlue))
                    } else {
                        SolidColor(if (isDarkTheme) Color(0xFF0F1A33) else Color.White)
                    }
                )
                .padding(horizontal = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else if (isDarkTheme) Color.White else DeepRoyalBlue,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IpOctetBox(
    value: String,
    placeholder: String,
    primaryText: Color,
    secondaryText: Color,
    focusRequester: FocusRequester,
    onNext: () -> Unit,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                if (raw.contains(".")) {
                    val cleaned = raw.replace(".", "").filter { it.isDigit() }.take(3)
                    onValueChange(cleaned)
                    onNext()
                } else {
                    val digits = raw.filter { it.isDigit() }.take(3)
                    val num = digits.toIntOrNull()
                    if (digits.isEmpty() || (num != null && num <= 255)) {
                        onValueChange(digits)
                    }
                }
            },
            singleLine = true,
            textStyle = TextStyle(
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(BrightRoyalBlue),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = secondaryText.copy(alpha = 0.45f),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag(testTag)
        )
        Text(
            text = "${value.length}/3",
            fontSize = 9.sp,
            color = secondaryText
        )
    }
}

@Composable
private fun LoginOptionCheckboxCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    checked: Boolean,
    checkColor: Color,
    cardBg: Color,
    cardBorder: Color,
    textColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconBg,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
            }

            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = checkColor,
                    uncheckedColor = Color(0xFF94A3B8),
                    checkmarkColor = Color.White
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun RegisteredRoutersTabContent(
    viewModel: TalalProViewModel,
    routers: List<RouterEntity>,
    selectedRouterId: Long?,
    isRefreshing: Boolean,
    isConnecting: Boolean,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    primaryText: Color,
    secondaryText: Color,
    onSelectRouter: (RouterEntity) -> Unit,
    onQuickConnect: (RouterEntity) -> Unit,
    onEditRouter: (RouterEntity) -> Unit,
    onRequestDelete: (RouterEntity) -> Unit,
    onImportEncrypted: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Header: Red vertical accent bar + title on Right; + and Refresh buttons on Left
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
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(CrimsonRed)
                )
                Text(
                    text = "الراوترات المسجلة",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { viewModel.refreshRegisteredRouters() },
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("refresh_registered_routers_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = DeepRoyalBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تحديث الراوترات",
                                tint = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = { viewModel.prepareNewRouterEntry() },
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("new_router_entry_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "تسجيل راوتر جديد",
                            tint = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Main Registered Routers Container Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (routers.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Router,
                                contentDescription = null,
                                tint = BrightRoyalBlue,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "لا توجد راوترات مسجلة بعد",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "أدخل بيانات راوتر المايكروتيك في تبويب «بيانات الدخول» وسجل الدخول ليظهر هنا تلقائياً.",
                        fontSize = 12.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(routers, key = { it.id }) { router ->
                        RegisteredRouterItemCard(
                            router = router,
                            isSelected = router.id == selectedRouterId,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            primaryText = primaryText,
                            onSelect = { onSelectRouter(router) },
                            onQuickConnect = { onQuickConnect(router) },
                            onEdit = { onEditRouter(router) },
                            onDelete = { onRequestDelete(router) }
                        )
                    }
                }
            }
        }

        // Bottom Buttons Row: تسجيل الدخول | الدخول للبرنامج
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Login to Selected Router (Red -> Blue gradient)
            Surface(
                onClick = {
                    val target = routers.find { it.id == selectedRouterId } ?: routers.firstOrNull()
                    if (target != null) {
                        onQuickConnect(target)
                    } else {
                        viewModel.selectConnectionTab(ConnectionScreenTab.LOGIN_DETAILS)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("registered_login_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(listOf(CrimsonRed, DeepRoyalBlue))
                        )
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "تسجيل الدخول",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Enter App Button (الدخول للبرنامج)
            Surface(
                onClick = { viewModel.enterAppDirectly() },
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("enter_app_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = CrimsonRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "الدخول للبرنامج",
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bottom Full-Width Button: استيراد نسخة مشفرة
        Surface(
            onClick = onImportEncrypted,
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("import_encrypted_backup_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.UploadFile,
                    contentDescription = null,
                    tint = if (isDarkTheme) Color(0xFF93C5FD) else DeepRoyalBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "استيراد نسخة مشفرة",
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RegisteredRouterItemCard(
    router: RouterEntity,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    primaryText: Color,
    onSelect: () -> Unit,
    onQuickConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (isDarkTheme) Color(0xFF19284A) else Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) BrightRoyalBlue else cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("registered_router_card_${router.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Router Icon Box with Status Dot
            Box(modifier = Modifier.size(50.dp)) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Router,
                            contentDescription = null,
                            tint = BrightRoyalBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(if (router.isOnline) Color(0xFF10B981) else Color(0xFF94A3B8))
                        .border(1.5.dp, cardBg, CircleShape)
                )
            }

            // Router Info & Badges
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = router.name.ifBlank { router.host },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Username Pill
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = BrightRoyalBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = router.username,
                                fontSize = 10.sp,
                                color = primaryText,
                                maxLines = 1
                            )
                        }
                    }

                    // Host:Port Pill
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDarkTheme) Color(0xFF13295B) else SoftBlueSurface
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lan,
                                contentDescription = null,
                                tint = BrightRoyalBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${router.host}:${router.port}",
                                fontSize = 10.sp,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Inline Action Icons: Quick Connect (Bolt) | Edit (Pencil) | Delete (Trash)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onQuickConnect,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("quick_connect_router_${router.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "اتصال سريع",
                        tint = BrightRoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("edit_router_${router.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "تعديل الراوتر",
                        tint = BrightRoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("delete_router_${router.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف الراوتر",
                        tint = CrimsonRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
