package com.example

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.ConnectionType
import com.example.data.model.FinancialRecordEntity
import com.example.data.repository.NetworkRepository
import com.example.data.security.CryptoManager
import com.example.sound.SoundEffectManager
import com.example.ui.ConnectionInputMethod
import com.example.ui.ConnectionScreenTab
import com.example.ui.ScreenTab
import com.example.ui.TalalProViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RouterConnectionScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityHardeningTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: NetworkRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NetworkRepository(
            routerDao = database.routerDao(),
            networkDeviceDao = database.networkDeviceDao(),
            alertDao = database.alertDao(),
            networkLogDao = database.networkLogDao(),
            userManagerDao = database.userManagerDao(),
            hotspotDao = database.hotspotDao(),
            telegramConfigDao = database.telegramConfigDao(),
            cardTemplateDao = database.cardTemplateDao(),
            advancedTelegramBotDao = database.advancedTelegramBotDao(),
            customTelegramButtonDao = database.customTelegramButtonDao(),
            cardBatchDao = database.cardBatchDao(),
            financialDao = database.financialDao(),
            soundEffectManager = SoundEffectManager(context),
            appContext = context
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun cryptoManager_maskSecretHidesSensitiveTokens() {
        val botToken = "123456789:ABCdefGhIJKlmNoPQRsTUVwxyZ"
        val masked = CryptoManager.maskSecret(botToken)

        assertFalse("Masked token must not contain the full secret", masked.contains("ABCdefGhIJKlmNoPQRsTUVwxyZ"))
        assertTrue("Masked token must have prefix", masked.startsWith("1234"))
        assertTrue("Masked token must have suffix", masked.endsWith("xyz", ignoreCase = true))
        assertTrue("Masked token must contain bullet dots", masked.contains("••••"))
    }

    @Test
    fun cryptoManager_encryptDecryptRoundtrip() {
        val plaintext = "RouterSuperSecretPassword123!"
        val encrypted = CryptoManager.encrypt(plaintext)
        assertNotEquals("Encrypted text must differ from plaintext", plaintext, encrypted)

        val decrypted = CryptoManager.decrypt(encrypted)
        assertEquals(plaintext, decrypted)
    }

    @Test
    fun cryptoManager_emptyAndCorruptPayloadHandling() {
        assertEquals("", CryptoManager.encrypt(""))
        assertEquals("", CryptoManager.decrypt(""))
        assertEquals("not_encrypted_string", CryptoManager.decrypt("not_encrypted_string"))
    }

    @Test
    fun connectionFormValidation_rejectsInvalidAndAcceptsValidIpAndDomain() {
        val vm = TalalProViewModel(repository)

        // Invalid incomplete IP
        vm.selectConnectionMethod(ConnectionInputMethod.IP)
        vm.ipOctet1.value = "172"
        vm.ipOctet2.value = "16"
        vm.ipOctet3.value = ""
        vm.ipOctet4.value = "1"
        vm.usernameInput.value = "admin"
        assertNull(vm.buildValidatedConnectionParams())
        assertEquals(false, vm.connectionFeedback.value?.first)

        // Invalid octet > 255
        vm.ipOctet3.value = "300"
        assertNull(vm.buildValidatedConnectionParams())

        // Invalid port
        vm.ipOctet3.value = "0"
        vm.portInput.value = "99999"
        assertNull(vm.buildValidatedConnectionParams())

        // Blank username
        vm.portInput.value = "8728"
        vm.usernameInput.value = "   "
        assertNull(vm.buildValidatedConnectionParams())

        // Valid IPv4
        vm.usernameInput.value = "شبكة الأمير"
        val validIp = vm.buildValidatedConnectionParams()
        assertEquals(Triple("172.16.0.1", 8728, "شبكة الأمير"), validIp)

        // Valid Domain
        vm.selectConnectionMethod(ConnectionInputMethod.DOMAIN)
        vm.domainHost.value = "router1.sn.mynetname.net"
        val validDomain = vm.buildValidatedConnectionParams()
        assertEquals(Triple("router1.sn.mynetname.net", 8728, "شبكة الأمير"), validDomain)
    }

    @Test
    fun repository_rememberPasswordAndEncryptedBackupRoundtrip() = runBlocking {
        val savedRemembered = repository.upsertRouterFromLogin(
            editingId = null,
            name = "Main Tower Router",
            host = "172.16.0.1",
            port = 8728,
            username = "admin",
            rawPassword = "SuperSecretMikroTikPassword!",
            connectionType = ConnectionType.PUBLIC_IP,
            rememberPassword = true,
            systemInfo = null
        )
        assertNotEquals("SuperSecretMikroTikPassword!", savedRemembered.password)
        assertEquals("SuperSecretMikroTikPassword!", repository.getEffectivePassword(savedRemembered))

        val sessionOnly = repository.upsertRouterFromLogin(
            editingId = null,
            name = "Session Only Router",
            host = "10.0.0.1",
            port = 8728,
            username = "operator",
            rawPassword = "SessionTempPassword",
            connectionType = ConnectionType.CLOUD,
            rememberPassword = false,
            systemInfo = null
        )
        assertEquals("", sessionOnly.password)
        assertEquals("SessionTempPassword", repository.getEffectivePassword(sessionOnly))

        val encryptedPayload = repository.exportEncryptedRoutersBackup()
        assertTrue(encryptedPayload.startsWith("ABOTALAL_ENC_V1:"))
        assertFalse(encryptedPayload.contains("SuperSecretMikroTikPassword!"))

        // Clear routers and re-import from encrypted payload
        database.routerDao().deleteRouter(savedRemembered)
        database.routerDao().deleteRouter(sessionOnly)
        assertEquals(0, database.routerDao().getRoutersListForUser(NetworkRepository.LOCAL_USER_ID).size)

        val (importedCount, err) = repository.importEncryptedRoutersBackup(encryptedPayload)
        assertNull(err)
        assertEquals(2, importedCount)
        val restored = database.routerDao().getRoutersListForUser(NetworkRepository.LOCAL_USER_ID)
        assertEquals(2, restored.size)
        val mainRestored = restored.first { it.host == "172.16.0.1" }
        assertEquals("SuperSecretMikroTikPassword!", CryptoManager.decrypt(mainRestored.password))
    }

    @Test
    fun routerConnectionScreen_tabsAndMethodTogglesWorkCorrectly() {
        val vm = TalalProViewModel(repository)
        composeTestRule.setContent {
            RouterConnectionScreen(
                viewModel = vm,
                snackbarHostState = SnackbarHostState()
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("header_brand_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_login_details").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_registered_routers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ip_octet_1").assertIsDisplayed()

        // Switch to Domain input
        composeTestRule.onNodeWithTag("method_domain_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("domain_host_input").assertIsDisplayed()

        // Switch back to IP input
        composeTestRule.onNodeWithTag("method_ip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ip_octet_4").assertIsDisplayed()

        // Toggle advanced switch to reveal optional router name
        composeTestRule.onNodeWithTag("switch_advanced_mode").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("optional_router_name_input").performScrollTo().assertIsDisplayed()

        // Switch to Registered Routers tab
        composeTestRule.onNodeWithTag("tab_registered_routers").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ConnectionScreenTab.REGISTERED_ROUTERS, vm.connectionTab.value)
        composeTestRule.onNodeWithTag("registered_login_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enter_app_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("import_encrypted_backup_button").assertIsDisplayed()
    }

    @Test
    fun dashboardScreen_displaysTelemetryStatsAndNavigatesServices() {
        val vm = TalalProViewModel(repository)
        runBlocking {
            val router = repository.upsertRouterFromLogin(
                editingId = null,
                name = "شبكة الأمير",
                host = "172.16.0.1",
                port = 8728,
                username = "admin",
                rawPassword = "pass",
                connectionType = ConnectionType.PUBLIC_IP,
                rememberPassword = true,
                systemInfo = null
            )
            vm.activeRouter.value = router
        }

        composeTestRule.setContent {
            DashboardScreen(viewModel = vm)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_brand_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_telemetry_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_router_host").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stat_total_sales").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("service_user_manager").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("service_hotspot").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("service_expenses").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("service_about").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.showAboutDialog.value)

        composeTestRule.onNodeWithTag("service_expenses").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ScreenTab.EXPENSES, vm.currentTab.value)
    }

    @Test
    fun financialRecords_insertAndDeletePersistsInDatabase() = runBlocking {
        repository.insertFinancialRecord(
            FinancialRecordEntity(
                userId = NetworkRepository.LOCAL_USER_ID,
                type = "INCOME",
                title = "مبيعات كروت فئة 500",
                category = "يوزرمانجر",
                amount = 15000.0,
                notes = "دفعة صباحية"
            )
        )
        val afterInsert = database.financialDao().getRecordsForUser(NetworkRepository.LOCAL_USER_ID).first()
        assertEquals(1, afterInsert.size)
        assertEquals(15000.0, afterInsert.first().amount, 0.01)

        repository.deleteFinancialRecord(afterInsert.first())
        val afterDelete = database.financialDao().getRecordsForUser(NetworkRepository.LOCAL_USER_ID).first()
        assertTrue(afterDelete.isEmpty())
    }
}
