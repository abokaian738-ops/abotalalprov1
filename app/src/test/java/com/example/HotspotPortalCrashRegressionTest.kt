package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.NetworkRepository
import com.example.sound.SoundEffectManager
import com.example.ui.TalalProViewModel
import com.example.ui.screens.HotspotLoginPageManager
import com.example.ui.screens.HotspotLoginPageStudio
import com.example.ui.screens.HotspotPortalConfig
import com.example.ui.screens.HotspotPortalDefaults
import com.example.ui.screens.HotspotPortalEngine
import com.example.ui.screens.HotspotPortalTvParser
import com.example.ui.screens.PortalAdItem
import com.example.ui.screens.PortalCustomModal
import com.example.ui.screens.PortalDirectNotification
import com.example.ui.screens.PortalTvChannel
import com.example.ui.screens.PortalTvSlide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HotspotPortalCrashRegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        HotspotLoginPageManager.rootDir(context).deleteRecursively()
    }

    @Test
    fun listBundles_extractsPrimaryAlamerPortalWithoutCrashing() {
        val bundles = HotspotLoginPageManager.listBundles(context)
        assertTrue("Expected built-in templates to be extracted", bundles.isNotEmpty())

        val primary = bundles.firstOrNull { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }
        assertNotNull("Primary portal bundle must exist", primary)
        val dir = primary!!.dir

        assertTrue(File(dir, "login.html").exists())
        assertTrue(File(dir, "status.html").exists())
        assertTrue(File(dir, "error.html").exists())
        assertTrue(File(dir, "ABOTALALTV4.html").exists())
        assertTrue(File(dir, "style.css").exists())
        assertTrue(File(dir, "portal_runtime.js").exists())
        assertTrue(File(dir, "portal_live.json").exists())
        assertTrue(File(dir, "ALAMER-V10.rsc").exists())
    }

    @Test
    fun applyConfigToAlamerBundle_handlesDollarSignsBackslashesAndToggleCyclesSafely() {
        val primaryDir = HotspotLoginPageManager.listBundles(context)
            .first { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }
            .dir

        val loaded = HotspotPortalEngine.loadPortalConfig(primaryDir)
        val hostileConfig = loaded.copy(
            networkName = "شبكة $1 \$(error) \\ اختبار",
            loginTitle = "دخول $2 \\ \$(username)",
            phoneChip = "777000$1",
            tickerText = "عرض خاص $100 \\ خصم $(uptime) الآن",
            welcomeModalEnabled = false,
            welcomeTitle = "مرحباً \$guest \\ بالعملاء",
            customModals = listOf(
                PortalCustomModal(
                    id = "m1",
                    enabled = true,
                    title = "إعلان $99 \\ خاص",
                    body = "تجربة \$text في المنبثقة"
                )
            ),
            directNotifications = listOf(
                PortalDirectNotification(
                    id = "n1",
                    enabled = true,
                    title = "تنبيه $5",
                    message = "رسالة مباشرة \\ \$(error)"
                )
            ),
            promoAds = listOf(
                PortalAdItem(
                    id = "ad1",
                    enabled = true,
                    title = "بنر $20",
                    subtitle = "وصف \\ تجريبي"
                )
            ),
            liveTv = loaded.liveTv.copy(
                headerBrandName = "بث $1 \\ الأمير",
                scheduleUrl = "https://example.com/schedule?q=\$1&x=\\test",
                slides = listOf(
                    PortalTvSlide(id = "s1", imageUrl = "images/logo.png", caption = "مباراة اليوم $1")
                ),
                channels = loaded.liveTv.channels + PortalTvChannel(
                    id = "ch_custom",
                    name = "قناة تجريبية $1",
                    category = "sport",
                    logoUrl = "images/logo.png",
                    streamUrl = "https://example.com/live.m3u8?token=\$1"
                )
            )
        )

        // Pass 1: apply with welcomeModal disabled
        HotspotPortalEngine.applyConfigToAlamerBundle(context, primaryDir, hostileConfig)
        val loginDisabled = File(primaryDir, "login.html").readText(Charsets.UTF_8)
        val liveJson = File(primaryDir, "portal_live.json").readText(Charsets.UTF_8)
        assertTrue(loginDisabled.contains("دخول $2"))
        assertTrue(loginDisabled.contains("777000$1"))
        assertTrue(loginDisabled.contains("عرض خاص $100"))
        assertTrue(loginDisabled.contains("$(if error)"))
        assertTrue(loginDisabled.contains("portal_runtime.js"))
        assertTrue(loginDisabled.contains("id=\"welcomeNoticeModal\""))
        assertTrue(liveJson.contains("شبكة $1"))

        // Pass 2: re-enable welcomeModal and apply again (verifies reversible DOM + idempotent patching)
        val reEnabledConfig = hostileConfig.copy(welcomeModalEnabled = true)
        HotspotPortalEngine.applyConfigToAlamerBundle(context, primaryDir, reEnabledConfig)
        val loginEnabled = File(primaryDir, "login.html").readText(Charsets.UTF_8)
        assertTrue(loginEnabled.contains("مرحباً \$guest"))
        assertTrue(loginEnabled.contains("id=\"loginWalletModal\""))
        assertFalse(loginEnabled.contains("window.__ABOTALAL_DISABLE_WELCOME=true"))
    }

    @Test
    fun tvParser_roundtripWithSpecialCharactersDoesNotCrashOrCorrupt() {
        val primaryDir = HotspotLoginPageManager.listBundles(context)
            .first { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }
            .dir
        val tvFile = File(primaryDir, "ABOTALALTV4.html")
        val originalHtml = tvFile.readText(Charsets.UTF_8)

        val parsed = HotspotPortalTvParser.parseFromHtml(originalHtml)
        assertTrue("Expected channels to parse from ABOTALALTV4.html", parsed.channels.isNotEmpty())

        val cfg = HotspotPortalConfig(
            liveTv = parsed.copy(
                headerBrandName = "بث $0 \\ ممتاز",
                scheduleUrl = "https://schedule.example.com/?tag=\$group&v=2",
                footerRights = "حقوق $1 محفوظة \\ 2026"
            )
        )
        val updatedOnce = HotspotPortalTvParser.applyTvConfigToHtml(originalHtml, cfg)
        val updatedTwice = HotspotPortalTvParser.applyTvConfigToHtml(updatedOnce, cfg)

        assertTrue(updatedTwice.contains("https://schedule.example.com/?tag=\$group&amp;v=2"))
        assertTrue(updatedTwice.contains("بث $0"))
        assertEquals(parsed.channels.size, HotspotPortalTvParser.parseFromHtml(updatedTwice).channels.size)
    }

    @Test
    fun webViewPreviewHtml_buildsAll12PagesSafelyWithSimulatedErrors() {
        val primaryDir = HotspotLoginPageManager.listBundles(context)
            .first { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }
            .dir

        val errors = listOf("", "user already logged in", "invalid password $1 \\ error")
        for (page in HotspotPortalDefaults.ALL_PORTAL_PAGES) {
            for (err in errors) {
                val html = HotspotLoginPageManager.buildWebViewPreviewHtml(primaryDir, page, err)
                assertTrue("Preview HTML for $page must not be blank", html.isNotBlank())
                assertTrue(
                    "Preview HTML for $page must contain valid HTML tag",
                    html.contains("<html", ignoreCase = true) || html.contains("<!doctype", ignoreCase = true)
                )
                if (page == "login.html" && err.isNotBlank()) {
                    assertFalse("Unresolved $(error) token leaked in preview", html.contains("\$(error)"))
                }
            }
        }
    }

    @Test
    fun bundleLifecycle_duplicateResetAndDeleteWorkCleanly() {
        val bundles = HotspotLoginPageManager.listBundles(context)
        val primary = bundles.first { it.id == HotspotLoginPageManager.PRIMARY_PORTAL_ID }

        val copy = HotspotLoginPageManager.duplicateBundle(context, primary.dir, "نسخة $1 اختبار")
        assertFalse(copy.isBuiltIn)
        assertTrue(copy.dir.exists())

        assertTrue(HotspotLoginPageManager.resetBuiltInTemplate(context, primary.dir, emptyList()))
        assertFalse("Built-in primary portal cannot be deleted", HotspotLoginPageManager.deleteBundle(primary.dir))
        assertTrue("Custom duplicated bundle must delete cleanly", HotspotLoginPageManager.deleteBundle(copy.dir))
        assertFalse(copy.dir.exists())
    }

    @Test
    fun hotspotLoginPageStudio_tabsRenderAndSwitchWithoutCrashing() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = NetworkRepository(
            routerDao = db.routerDao(),
            networkDeviceDao = db.networkDeviceDao(),
            alertDao = db.alertDao(),
            networkLogDao = db.networkLogDao(),
            userManagerDao = db.userManagerDao(),
            hotspotDao = db.hotspotDao(),
            telegramConfigDao = db.telegramConfigDao(),
            cardTemplateDao = db.cardTemplateDao(),
            advancedTelegramBotDao = db.advancedTelegramBotDao(),
            customTelegramButtonDao = db.customTelegramButtonDao(),
            cardBatchDao = db.cardBatchDao(),
            financialDao = db.financialDao(),
            soundEffectManager = SoundEffectManager(context),
            appContext = context
        )
        val vm = TalalProViewModel(repo)

        composeTestRule.setContent {
            HotspotLoginPageStudio(
                viewModel = vm,
                router = null,
                profiles = emptyList(),
                isDarkTheme = false
            )
        }

        // Wait until async background template extraction populates the tabs
        composeTestRule.waitUntil(timeoutMillis = 10_000L) {
            composeTestRule.onAllNodesWithTag("tab_portal_brand").fetchSemanticsNodes().isNotEmpty()
        }

        listOf(
            "tab_portal_brand",
            "tab_portal_wallets",
            "tab_portal_errors",
            "tab_portal_speed",
            "tab_portal_livetv",
            "tab_portal_chat_deploy",
            "tab_portal_code"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }

        // Click Preview button, ensure preview dialog opens & closes cleanly without crashing
        composeTestRule.onNodeWithTag("hs_login_preview_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000L) {
            composeTestRule.onAllNodesWithTag("hs_login_preview_close_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("hs_login_preview_close_btn").performClick()
        composeTestRule.waitForIdle()

        db.close()
    }
}
