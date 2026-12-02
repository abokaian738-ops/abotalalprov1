package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.ConnectionScreenTab
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.components.HomeFloatingBottomBar
import com.example.ui.components.SideDrawerContent
import com.example.ui.components.UnifiedAppTopBrandBar
import com.example.ui.components.UnifiedRebootConfirmDialog
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.TalalProTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: TalalProViewModel by viewModels {
        val app = application as TalalProApplication
        TalalProViewModel.Factory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
            // Force RTL Arabic Layout Direction as requested
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                TalalProTheme(darkTheme = isDarkTheme) {
                    TalalProMainApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun TalalProMainApp(viewModel: TalalProViewModel) {
    val context = LocalContext.current
    var isSplashVisible by remember { mutableStateOf(true) }

    val showConnectionScreen by viewModel.showConnectionScreen.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val alerts by viewModel.allAlerts.collectAsState()
    val routers by viewModel.allRouters.collectAsState()
    val activeRouter by viewModel.activeRouter.collectAsState()
    val devices by viewModel.allDevices.collectAsState()
    val snackbarMsg by viewModel.snackbarMessage.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }
    var showBgMonitorDialog by remember { mutableStateOf(false) }
    var showRebootDialog by remember { mutableStateOf(false) }

    val showCloudGuide by viewModel.showCloudGuideDialog.collectAsState()
    val showAddDevice by viewModel.showAddDeviceDialog.collectAsState()
    val showImportNeighbors by viewModel.showImportNeighborsDialog.collectAsState()
    val showNetwatchSync by viewModel.showNetwatchSyncDialog.collectAsState()
    val showNotifications by viewModel.showNotificationsDialog.collectAsState()
    val showAboutDialog by viewModel.showAboutDialog.collectAsState()
    val showQuickAddSheet by viewModel.showQuickAddSheet.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(snackbarMsg) {
        if (snackbarMsg != null) {
            snackbarHostState.showSnackbar(snackbarMsg ?: "")
            viewModel.clearSnackbar()
        }
    }

    if (isSplashVisible) {
        SplashScreen(onTimeout = { isSplashVisible = false })
        return
    }

    if (showConnectionScreen) {
        BackHandler {
            showExitDialog = true
        }
        RouterConnectionScreen(
            viewModel = viewModel,
            snackbarHostState = snackbarHostState
        )
    } else {
        BackHandler {
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else if (currentTab != ScreenTab.DASHBOARD) {
                viewModel.setTab(ScreenTab.DASHBOARD)
            } else {
                viewModel.openConnectionScreen(ConnectionScreenTab.REGISTERED_ROUTERS)
            }
        }

        val showFloatingBottomBar = currentTab in setOf(
            ScreenTab.DASHBOARD,
            ScreenTab.SERVICES,
            ScreenTab.REPORTS,
            ScreenTab.PROFILE
        )
        val displayRouter = activeRouter ?: routers.firstOrNull()
        val isOnline = displayRouter?.isOnline == true
        val networkDisplayName = displayRouter?.name?.ifBlank { displayRouter.host } ?: "شبكة الأمير"

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                SideDrawerContent(
                    viewModel = viewModel,
                    onNavigate = { tab -> viewModel.setTab(tab) },
                    onOpenConnectionScreen = {
                        viewModel.openConnectionScreen(ConnectionScreenTab.REGISTERED_ROUTERS)
                    },
                    onOpenBackgroundMonitor = { showBgMonitorDialog = true },
                    onCloseDrawer = { scope.launch { drawerState.close() } }
                )
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    UnifiedAppTopBrandBar(
                        isOnline = isOnline,
                        networkName = networkDisplayName,
                        isDarkTheme = isDarkTheme,
                        onRebootClick = {
                            if (displayRouter != null) {
                                showRebootDialog = true
                            } else {
                                viewModel.openConnectionScreen(ConnectionScreenTab.LOGIN_DETAILS)
                            }
                        },
                        onSwitchRouterClick = {
                            viewModel.openConnectionScreen(ConnectionScreenTab.REGISTERED_ROUTERS)
                        },
                        onToggleThemeClick = { viewModel.toggleDarkTheme() },
                        onGlobeClick = {
                            scope.launch {
                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                            }
                        }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .imePadding()
                            .then(
                                if (!showFloatingBottomBar) Modifier.navigationBarsPadding()
                                else Modifier
                            )
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "TabContentTransition"
                        ) { tab ->
                            when (tab) {
                                ScreenTab.DASHBOARD -> DashboardScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    onOpenBackgroundMonitor = { showBgMonitorDialog = true }
                                )
                                ScreenTab.SERVICES -> ServicesHubScreen(viewModel = viewModel)
                                ScreenTab.ROUTERS -> RoutersScreen(viewModel = viewModel)
                                ScreenTab.DEVICES -> NetworkDevicesScreen(viewModel = viewModel)
                                ScreenTab.PORTS_AND_DEVICES -> PortsAndDistributionScreen(viewModel = viewModel)
                                ScreenTab.USER_MANAGER -> UserManagerScreen(viewModel = viewModel)
                                ScreenTab.HOTSPOT -> HotspotScreen(viewModel = viewModel)
                                ScreenTab.ACTIVE_USERS -> ActiveUsersScreen(viewModel = viewModel)
                                ScreenTab.ADD_CARDS -> AddCardsScreen(viewModel = viewModel)
                                ScreenTab.CARD_DESIGNER -> CardDesignerScreen(viewModel = viewModel)
                                ScreenTab.MAP -> DeviceMapScreen(viewModel = viewModel)
                                ScreenTab.TOOLS -> SpecialToolsScreen(viewModel = viewModel)
                                ScreenTab.TELEGRAM -> TelegramBotScreen(viewModel = viewModel)
                                ScreenTab.ADVANCED_TELEGRAM -> AdvancedTelegramBotScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { viewModel.setTab(ScreenTab.DASHBOARD) }
                                )
                                ScreenTab.ASSISTANT -> SmartAssistantScreen(viewModel = viewModel)
                                ScreenTab.ISSUES -> NetworkIssuesScreen(viewModel = viewModel)
                                ScreenTab.EXPENSES -> ExpensesAndFinanceScreen(
                                    viewModel = viewModel,
                                    initialFilterType = "EXPENSE"
                                )
                                ScreenTab.FINANCE -> ExpensesAndFinanceScreen(
                                    viewModel = viewModel,
                                    initialFilterType = "ALL"
                                )
                                ScreenTab.ACTIVITY -> RecentActivityAndReportsScreen(
                                    viewModel = viewModel,
                                    isReportsMode = false
                                )
                                ScreenTab.REPORTS -> RecentActivityAndReportsScreen(
                                    viewModel = viewModel,
                                    isReportsMode = true
                                )
                                ScreenTab.PROFILE -> ProfileAndHelpScreen(
                                    viewModel = viewModel,
                                    isHelpMode = false
                                )
                                ScreenTab.HELP -> ProfileAndHelpScreen(
                                    viewModel = viewModel,
                                    isHelpMode = true
                                )
                            }
                        }
                    }
                }

                if (showFloatingBottomBar) {
                    HomeFloatingBottomBar(
                        currentTab = currentTab,
                        isDarkTheme = isDarkTheme,
                        onTabSelected = { tab -> viewModel.setTab(tab) },
                        onQuickAddClick = { viewModel.showQuickAddSheet.value = true },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom = if (showFloatingBottomBar) 88.dp else 12.dp,
                            start = 12.dp,
                            end = 12.dp
                        )
                )
            }
        }
    }

    if (showRebootDialog) {
        val targetRouter = activeRouter ?: routers.firstOrNull()
        if (targetRouter != null) {
            UnifiedRebootConfirmDialog(
                router = targetRouter,
                onDismiss = { showRebootDialog = false },
                onConfirmReboot = {
                    showRebootDialog = false
                    viewModel.rebootRouter(targetRouter)
                },
                onSwitchRouter = {
                    showRebootDialog = false
                    viewModel.openConnectionScreen(ConnectionScreenTab.REGISTERED_ROUTERS)
                }
            )
        }
    }

    // Exit Confirmation Dialog
    if (showExitDialog) {
        Dialog(onDismissRequest = { showExitDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEE2E2),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Text(
                        text = "الخروج من التطبيق",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy
                    )

                    Text(
                        text = "هل أنت متأكد من رغبتك في إغلاق تطبيق ABOTALAL CARDS والخروج؟",
                        fontSize = 13.sp,
                        color = Color(0xFF475569),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showExitDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إلغاء", fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                showExitDialog = false
                                (context as? Activity)?.finish()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("خروج", fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showCloudGuide) {
        CloudGuideDialog(
            onDismiss = { viewModel.showCloudGuideDialog.value = false },
            onNavigateToConnectionScreen = {
                viewModel.showCloudGuideDialog.value = false
                viewModel.openConnectionScreen(ConnectionScreenTab.LOGIN_DETAILS)
            }
        )
    }

    if (showAddDevice) {
        AddDeviceDialog(
            viewModel = viewModel,
            routers = routers,
            onDismiss = { viewModel.showAddDeviceDialog.value = false }
        )
    }

    if (showImportNeighbors) {
        ImportNeighborsDialog(
            viewModel = viewModel,
            routers = routers,
            onDismiss = { viewModel.showImportNeighborsDialog.value = false }
        )
    }

    if (showNetwatchSync) {
        NetwatchSyncDialog(
            viewModel = viewModel,
            routers = routers,
            devices = devices,
            onDismiss = { viewModel.showNetwatchSyncDialog.value = false }
        )
    }

    if (showNotifications) {
        NotificationsDialog(
            alerts = alerts,
            onDismiss = { viewModel.showNotificationsDialog.value = false },
            onTestSound = { viewModel.testSound() },
            onMarkAllRead = { viewModel.markAllAlertsRead() },
            onClearAll = { viewModel.clearAllAlerts() },
            onViewAllIssues = {
                viewModel.showNotificationsDialog.value = false
                viewModel.setTab(ScreenTab.ISSUES)
            }
        )
    }

    if (showAboutDialog) {
        AboutAppDialog(
            onDismiss = { viewModel.showAboutDialog.value = false }
        )
    }

    if (showQuickAddSheet) {
        QuickCreateActionSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.showQuickAddSheet.value = false }
        )
    }

    if (showBgMonitorDialog) {
        BackgroundMonitorSettingsDialog(
            routers = routers,
            isDarkTheme = isDarkTheme,
            onDismiss = { showBgMonitorDialog = false }
        )
    }
}
