package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.data.model.HotspotProfileEntity
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class HotspotLoginCustomizationConfig(
    val networkTitle: String = "شبكة أبو طلال اللاسلكية",
    val welcomeSubtitle: String = "أدخل رمز الكرت للاتصال بالإنترنت فائق السرعة",
    val supportPhone: String = "777000000",
    val whatsappNumber: String = "967777000000",
    val announcementText: String = "سرعات عالية وثبات على مدار الساعة • نتمنى لكم تصفحاً ممتعاً",
    val primaryHex: String = "#0A2E8A",
    val accentHex: String = "#D90429",
    val isDarkTemplate: Boolean = false,
    val showAnnouncementBar: Boolean = true,
    val showPackagesTable: Boolean = true,
    val showWhatsappBtn: Boolean = true,
    val showTrialBtn: Boolean = true,
    val showRememberCard: Boolean = true,
    val includeAppLogo: Boolean = true,
    val showSupportPhone: Boolean = true
)

data class HotspotPageBundleInfo(
    val id: String,
    val name: String,
    val dir: File,
    val isBuiltIn: Boolean,
    val isPrimaryPortal: Boolean,
    val fileCount: Int,
    val description: String
)

object HotspotLoginPageManager {
    const val PRIMARY_PORTAL_ID = "alamer_v10_pro"
    private const val ROOT_FOLDER = "hotspot_login_pages"
    private const val META_FILE = ".abotalal_meta.json"
    private const val CUSTOM_MARKER_START = "<!-- ABOTALAL_CUSTOM_START -->"
    private const val CUSTOM_MARKER_END = "<!-- ABOTALAL_CUSTOM_END -->"

    fun rootDir(context: Context): File =
        File(context.filesDir, ROOT_FOLDER).apply { mkdirs() }

    fun isAlamerBundle(dir: File): Boolean =
        dir.name == PRIMARY_PORTAL_ID ||
            File(dir, "portal_runtime.js").exists() ||
            File(dir, "ABOTALALTV4.html").exists() ||
            File(dir, "ALAMER-V10.rsc").exists()

    @Synchronized
    fun ensureBuiltInTemplates(context: Context) {
        val root = rootDir(context)

        // 1. Primary default portal: ALAMER V10 + Live TV (ABOTALALTV4.html)
        val primaryDir = File(root, PRIMARY_PORTAL_ID)
        val primaryLogin = File(primaryDir, "login.html")
        val primaryRuntime = File(primaryDir, "portal_runtime.js")
        val primaryCss = File(primaryDir, "style.css")
        val primaryTv = File(primaryDir, "ABOTALALTV4.html")
        if (!primaryDir.exists() || !primaryLogin.exists() || !primaryRuntime.exists() || !primaryCss.exists() || !primaryTv.exists()) {
            primaryDir.mkdirs()
            if (!primaryLogin.exists() || !primaryCss.exists() || !primaryTv.exists()) {
                runCatching { HotspotPortalEngine.copyAlamerAssetsToDir(context, primaryDir) }
            }
            val cfg = HotspotPortalEngine.loadPortalConfig(primaryDir)
            runCatching { HotspotPortalEngine.applyConfigToAlamerBundle(context, primaryDir, cfg) }
            runCatching {
                saveMeta(
                    dir = primaryDir,
                    name = "بوابة الشبكة الرئيسية + البث المباشر",
                    isBuiltIn = true,
                    desc = "البوابة الكاملة المتكاملة (12 صفحة + بث مباشر + سكربت السرعات)",
                    config = HotspotLoginCustomizationConfig(
                        networkTitle = cfg.networkName,
                        supportPhone = cfg.phoneChip,
                        whatsappNumber = cfg.whatsappNumber,
                        primaryHex = cfg.primaryHex,
                        accentHex = cfg.accentHex
                    )
                )
            }
        }

        // 2. Lightweight backup built-in templates
        val builtIns = listOf(
            Triple(
                "abotalal_royal_pro",
                "قالب سريع مبسط (أزرق وأحمر)",
                HotspotLoginCustomizationConfig(primaryHex = "#0A2E8A", accentHex = "#D90429", isDarkTemplate = false)
            ),
            Triple(
                "abotalal_dark_neon",
                "قالب ليلي مبسط (داكن)",
                HotspotLoginCustomizationConfig(primaryHex = "#0F172A", accentHex = "#3B82F6", isDarkTemplate = true)
            )
        )
        builtIns.forEach { (id, title, defaultCfg) ->
            val dir = File(root, id)
            val loginFile = File(dir, "login.html")
            if (!dir.exists() || !loginFile.exists()) {
                runCatching {
                    dir.mkdirs()
                    saveMeta(dir, title, isBuiltIn = true, desc = "قالب احتياطي خفيف", config = defaultCfg)
                    writeFullBuiltInTemplate(context, dir, defaultCfg, emptyList())
                }
            }
        }
    }

    fun listBundles(context: Context): List<HotspotPageBundleInfo> {
        ensureBuiltInTemplates(context)
        val root = rootDir(context)
        val dirs = root.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: emptyList()
        return dirs.map { dir ->
            val meta = readMetaJson(dir)
            val filesCount = dir.walkTopDown().count { it.isFile && !it.name.startsWith(".") }
            val builtIn = meta.optBoolean("isBuiltIn", false)
            val isPrimary = isAlamerBundle(dir)
            val displayName = meta.optString("name", dir.name)
            val desc = meta.optString("description", if (isPrimary) "البوابة الكاملة" else "صفحة دخول مخصصة")
            HotspotPageBundleInfo(
                id = dir.name,
                name = displayName,
                dir = dir,
                isBuiltIn = builtIn,
                isPrimaryPortal = isPrimary,
                fileCount = filesCount,
                description = desc
            )
        }.sortedWith(
            compareByDescending<HotspotPageBundleInfo> { it.id == PRIMARY_PORTAL_ID }
                .thenByDescending { it.isPrimaryPortal }
                .thenByDescending { it.isBuiltIn }
                .thenBy { it.name }
        )
    }

    fun listBundleFiles(dir: File): List<File> {
        if (!dir.exists()) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile && !it.name.startsWith(".") }
            .sortedWith(
                compareBy<File> { fileSortPriority(it.name) }.thenBy { it.relativeTo(dir).path }
            )
            .toList()
    }

    private fun fileSortPriority(name: String): Int = when (name.lowercase()) {
        "login.html" -> 0
        "status.html" -> 1
        "error.html" -> 2
        "prices.html" -> 3
        "services.html" -> 4
        "points.html" -> 5
        "contact.html" -> 6
        "app.html" -> 7
        "quran.html" -> 8
        "abotalaltv4.html" -> 9
        "alogin.html" -> 10
        "logout.html" -> 11
        "redirect.html" -> 12
        "style.css" -> 13
        "portal_extra.css" -> 14
        "portal_runtime.js" -> 15
        "portal_live.json" -> 16
        "alamer-v10.rsc" -> 17
        "install-ar.txt" -> 18
        else -> 25
    }

    fun resetBuiltInTemplate(context: Context, dir: File, profiles: List<HotspotProfileEntity>): Boolean {
        if (dir.name == PRIMARY_PORTAL_ID) {
            dir.deleteRecursively()
            dir.mkdirs()
            HotspotPortalEngine.copyAlamerAssetsToDir(context, dir)
            val parsedTv = File(dir, "ABOTALALTV4.html").takeIf { it.exists() }?.let {
                HotspotPortalTvParser.parseFromHtml(it.readText(Charsets.UTF_8))
            } ?: PortalLiveTvConfig()
            val freshCfg = HotspotPortalConfig(liveTv = parsedTv)
            HotspotPortalEngine.applyConfigToAlamerBundle(context, dir, freshCfg, profiles)
            saveMeta(
                dir = dir,
                name = "بوابة الشبكة الرئيسية + البث المباشر",
                isBuiltIn = true,
                desc = "البوابة الكاملة المتكاملة (12 صفحة + بث مباشر + سكربت السرعات)",
                config = HotspotLoginCustomizationConfig(
                    networkTitle = freshCfg.networkName,
                    supportPhone = freshCfg.phoneChip,
                    whatsappNumber = freshCfg.whatsappNumber,
                    primaryHex = freshCfg.primaryHex,
                    accentHex = freshCfg.accentHex
                )
            )
            return true
        }
        val defaultCfg = when (dir.name) {
            "abotalal_dark_neon" -> HotspotLoginCustomizationConfig(primaryHex = "#0F172A", accentHex = "#3B82F6", isDarkTemplate = true)
            else -> HotspotLoginCustomizationConfig(primaryHex = "#0A2E8A", accentHex = "#D90429", isDarkTemplate = false)
        }
        val meta = readMetaJson(dir)
        val title = meta.optString("name", dir.name)
        saveMeta(dir, title, true, "قالب احتياطي خفيف", defaultCfg)
        writeFullBuiltInTemplate(context, dir, defaultCfg, profiles)
        return true
    }

    fun duplicateBundle(context: Context, sourceDir: File, newName: String): HotspotPageBundleInfo {
        val id = "custom_${System.currentTimeMillis()}"
        val dest = File(rootDir(context), id).apply { mkdirs() }
        sourceDir.walkTopDown().filter { it.isFile && (!it.name.startsWith(".") || it.name == ".abotalal_portal_config.json") }.forEach { f ->
            val rel = f.relativeTo(sourceDir).path
            val target = File(dest, rel)
            target.parentFile?.mkdirs()
            f.copyTo(target, overwrite = true)
        }
        val cfg = loadConfig(sourceDir)
        val cleanName = newName.ifBlank { "نسخة مخصصة" }
        saveMeta(dest, cleanName, isBuiltIn = false, desc = "نسخة معدلة محلياً", config = cfg)
        return HotspotPageBundleInfo(
            id = id,
            name = cleanName,
            dir = dest,
            isBuiltIn = false,
            isPrimaryPortal = isAlamerBundle(dest),
            fileCount = listBundleFiles(dest).size,
            description = "نسخة معدلة محلياً"
        )
    }

    fun deleteBundle(dir: File): Boolean {
        val meta = readMetaJson(dir)
        if (meta.optBoolean("isBuiltIn", false) || dir.name == PRIMARY_PORTAL_ID) return false
        return dir.deleteRecursively()
    }

    fun loadConfig(dir: File): HotspotLoginCustomizationConfig {
        val cfgObj = readMetaJson(dir).optJSONObject("config") ?: return HotspotLoginCustomizationConfig()
        return HotspotLoginCustomizationConfig(
            networkTitle = cfgObj.optString("networkTitle", "شبكة الأمير نت"),
            welcomeSubtitle = cfgObj.optString("welcomeSubtitle", "أدخل رمز الكرت للاتصال بالإنترنت فائق السرعة"),
            supportPhone = cfgObj.optString("supportPhone", "774105383"),
            whatsappNumber = cfgObj.optString("whatsappNumber", "967774105383"),
            announcementText = cfgObj.optString("announcementText", "سرعات عالية وثبات على مدار الساعة"),
            primaryHex = cfgObj.optString("primaryHex", "#174bb7"),
            accentHex = cfgObj.optString("accentHex", "#e21c2a"),
            isDarkTemplate = cfgObj.optBoolean("isDarkTemplate", false),
            showAnnouncementBar = cfgObj.optBoolean("showAnnouncementBar", true),
            showPackagesTable = cfgObj.optBoolean("showPackagesTable", true),
            showWhatsappBtn = cfgObj.optBoolean("showWhatsappBtn", true),
            showTrialBtn = cfgObj.optBoolean("showTrialBtn", true),
            showRememberCard = cfgObj.optBoolean("showRememberCard", true),
            includeAppLogo = cfgObj.optBoolean("includeAppLogo", true),
            showSupportPhone = cfgObj.optBoolean("showSupportPhone", true)
        )
    }

    fun applyCustomizationToBundle(
        context: Context,
        dir: File,
        config: HotspotLoginCustomizationConfig,
        profiles: List<HotspotProfileEntity>
    ) {
        val meta = readMetaJson(dir)
        val isBuiltIn = meta.optBoolean("isBuiltIn", false)
        val name = meta.optString("name", dir.name)
        val desc = meta.optString("description", if (isBuiltIn) "قالب مدمج" else "مجلد مستورد ومخصص")
        saveMeta(dir, name, isBuiltIn, desc, config)

        if (config.includeAppLogo) copyAppLogoToDir(context, dir)
        val loginFile = File(dir, "login.html")
        val existingHtml = if (loginFile.exists()) loginFile.readText(Charsets.UTF_8) else ""
        if (isBuiltIn || existingHtml.contains("data-abotalal-template=\"true\"")) {
            writeFullBuiltInTemplate(context, dir, config, profiles)
        } else if (existingHtml.isNotBlank()) {
            val cleaned = stripCustomBlock(existingHtml)
            val widgetHtml = buildInjectedExternalWidget(config, profiles)
            val updated = if (cleaned.contains("</body>", ignoreCase = true)) {
                val idx = cleaned.lastIndexOf("</body>", ignoreCase = true)
                cleaned.substring(0, idx) + "\n$widgetHtml\n" + cleaned.substring(idx)
            } else "$cleaned\n$widgetHtml"
            loginFile.writeText(updated, Charsets.UTF_8)
        } else {
            writeFullBuiltInTemplate(context, dir, config, profiles)
        }
    }

    private fun stripCustomBlock(html: String): String {
        val start = html.indexOf(CUSTOM_MARKER_START)
        val end = html.indexOf(CUSTOM_MARKER_END)
        return if (start >= 0 && end > start) html.removeRange(start, end + CUSTOM_MARKER_END.length).trim() else html
    }

    fun importZipToHotspotBundle(context: Context, zipUri: Uri): Result<HotspotPageBundleInfo> = runCatching {
        val rawName = resolveDisplayName(context, zipUri)?.substringBeforeLast('.')?.trim()?.takeIf { it.isNotBlank() }
            ?: "صفحة_مستوردة_${System.currentTimeMillis() % 10000}"
        val bundleId = "zip_${System.currentTimeMillis()}"
        val destDir = File(rootDir(context), bundleId).apply { mkdirs() }
        val canonicalRoot = destDir.canonicalPath + File.separator
        var extractedCount = 0
        context.contentResolver.openInputStream(zipUri)?.use { rawIn ->
            ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name.replace('\\', '/').trimStart('/')
                    if (entryName.isNotBlank() && !entryName.startsWith("__MACOSX/")) {
                        val outFile = File(destDir, entryName)
                        val outCanonical = outFile.canonicalPath
                        if (!outCanonical.startsWith(canonicalRoot) && outCanonical != destDir.canonicalPath) {
                            throw SecurityException("مسار غير آمن داخل الملف المضغوط: $entryName")
                        }
                        if (entry.isDirectory) outFile.mkdirs() else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                            extractedCount++
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: error("تعذر فتح الملف المضغوط")
        if (extractedCount == 0) {
            destDir.deleteRecursively()
            error("الملف المضغوط فارغ ولا يحتوي على ملفات")
        }
        val topChildren = destDir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()
        if (topChildren.size == 1 && topChildren.first().isDirectory) {
            val inner = topChildren.first()
            inner.listFiles()?.forEach { child ->
                val moved = File(destDir, child.name)
                if (!child.renameTo(moved)) {
                    child.copyRecursively(moved, overwrite = true)
                    child.deleteRecursively()
                }
            }
            inner.deleteRecursively()
        }
        val finalCount = listBundleFiles(destDir).size
        saveMeta(destDir, rawName, isBuiltIn = false, desc = "مجلد مستورد من ZIP ($finalCount ملف)", config = HotspotLoginCustomizationConfig(networkTitle = rawName))
        HotspotPageBundleInfo(bundleId, rawName, destDir, false, isAlamerBundle(destDir), finalCount, "مجلد مستورد من ZIP ($finalCount ملف)")
    }

    fun importFilesIntoBundle(context: Context, uris: List<Uri>, targetDir: File): Result<Int> = runCatching {
        targetDir.mkdirs()
        var count = 0
        uris.forEach { uri ->
            val name = resolveDisplayName(context, uri)?.substringAfterLast('/')?.substringAfterLast('\\')
                ?: "file_${System.currentTimeMillis()}.html"
            val dest = File(targetDir, name.replace("..", "_").ifBlank { "page.html" })
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
                count++
            }
        }
        count
    }

    fun exportBundleToZip(context: Context, sourceDir: File, outUri: Uri): Result<Int> = runCatching {
        val files = listBundleFiles(sourceDir)
        var count = 0
        context.contentResolver.openOutputStream(outUri)?.use { rawOut ->
            ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                files.forEach { file ->
                    val rel = file.relativeTo(sourceDir).path.replace('\\', '/')
                    zos.putNextEntry(ZipEntry(rel))
                    FileInputStream(file).use { fis -> fis.copyTo(zos) }
                    zos.closeEntry()
                    count++
                }
            }
        } ?: error("تعذر إنشاء ملف التصدير")
        count
    }

    fun buildWebViewPreviewHtml(dir: File, fileName: String, simulatedError: String = ""): String {
        val target = listBundleFiles(dir).firstOrNull {
            it.relativeTo(dir).path.replace('\\', '/').equals(fileName, ignoreCase = true) ||
                it.name.equals(fileName, ignoreCase = true)
        } ?: File(dir, "login.html")
        if (!target.exists()) return "<html><body dir='rtl'><h3>لا يوجد ملف للمعاينة</h3></body></html>"

        var html = runCatching { target.readText(Charsets.UTF_8) }.getOrElse {
            return "<html><body dir='rtl'><h3>تعذر قراءة الملف: ${escapeHtml(it.localizedMessage ?: "")}</h3></body></html>"
        }
        val isErrorPage = target.name.contains("error", ignoreCase = true)
        val sampleError = when {
            simulatedError.isNotBlank() -> simulatedError
            isErrorPage -> "user already logged in - simultaneous session limit reached"
            else -> ""
        }

        html = html.replace(Regex("""\$\(if\s+error\)(.*?)(?:\$\(else\)(.*?))?\$\(endif\)""", RegexOption.DOT_MATCHES_ALL)) { m ->
            if (sampleError.isNotBlank()) m.groupValues[1] else m.groupValues[2]
        }
        html = html.replace(Regex("""\$\(if\s+dialup-error\)(.*?)(?:\$\(else\)(.*?))?\$\(endif\)""", RegexOption.DOT_MATCHES_ALL)) { m ->
            if (sampleError.isNotBlank() && sampleError.contains("radius", true)) m.groupValues[1] else m.groupValues[2]
        }
        html = html.replace(Regex("""\$\(if\s+trial\s*==\s*['"]yes['"]\)(.*?)(?:\$\(else\)(.*?))?\$\(endif\)""", RegexOption.DOT_MATCHES_ALL)) { m ->
            m.groupValues[1]
        }
        html = html.replace(Regex("""\$\(if\s+chap-id\)(.*?)(?:\$\(else\)(.*?))?\$\(endif\)""", RegexOption.DOT_MATCHES_ALL)) { m ->
            m.groupValues[1]
        }
        html = html.replace(Regex("""\$\(if\s+remain-bytes-total\)(.*?)(?:\$\(else\)(.*?))?\$\(endif\)""", RegexOption.DOT_MATCHES_ALL)) { m ->
            m.groupValues[1]
        }
        html = html.replace(Regex("""\$\(if\s+session-time-left\)(.*?)(?:\$\(else\)(.*?))?\$\(endif\)""", RegexOption.DOT_MATCHES_ALL)) { m ->
            m.groupValues[1]
        }
        html = html.replace(Regex("""\$\(if\s+[^)]+\)"""), "")
            .replace(Regex("""\$\(elif\s+[^)]+\)"""), "")
            .replace("$(else)", "")
            .replace("$(endif)", "")

        val vars = mapOf(
            "$(username)" to "70809010",
            "$(ip)" to "10.0.0.45",
            "$(mac)" to "AA:BB:CC:11:22:33",
            "$(uptime)" to "01:24:15",
            "$(session-time-left)" to "22:35:45",
            "$(bytes-in-nice)" to "145.2 MiB",
            "$(bytes-out-nice)" to "28.4 MiB",
            "$(remain-bytes-total-nice)" to "850.0 MiB",
            "$(refresh-timeout)" to "1m",
            "$(refresh-timeout-secs)" to "60",
            "$(hostname)" to "hotspot.abotalal.net",
            "$(identity)" to "ABOTALAL-CORE",
            "$(link-orig)" to "#",
            "$(link-orig-esc)" to "#",
            "$(link-login-only)" to "#login",
            "$(link-login)" to "login.html",
            "$(link-logout)" to "logout.html",
            "$(link-status)" to "status.html",
            "$(link-redirect)" to "status.html",
            "$(chap-id)" to "0x1A",
            "$(chap-challenge)" to "0x9F",
            "$(error)" to sampleError,
            "$(dialup-error)" to sampleError,
            "$(popup)" to "false",
            "$(advert-pending)" to "no",
            "$(logged-in)" to "yes"
        )
        vars.forEach { (k, v) -> html = html.replace(k, v) }
        return html
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment
    }

    private fun readMetaJson(dir: File): JSONObject {
        val f = File(dir, META_FILE)
        return if (f.exists()) runCatching { JSONObject(f.readText(Charsets.UTF_8)) }.getOrElse { JSONObject() } else JSONObject()
    }

    private fun saveMeta(dir: File, name: String, isBuiltIn: Boolean, desc: String, config: HotspotLoginCustomizationConfig) {
        dir.mkdirs()
        val cfgObj = JSONObject().apply {
            put("networkTitle", config.networkTitle)
            put("welcomeSubtitle", config.welcomeSubtitle)
            put("supportPhone", config.supportPhone)
            put("whatsappNumber", config.whatsappNumber)
            put("announcementText", config.announcementText)
            put("primaryHex", config.primaryHex)
            put("accentHex", config.accentHex)
            put("isDarkTemplate", config.isDarkTemplate)
            put("showAnnouncementBar", config.showAnnouncementBar)
            put("showPackagesTable", config.showPackagesTable)
            put("showWhatsappBtn", config.showWhatsappBtn)
            put("showTrialBtn", config.showTrialBtn)
            put("showRememberCard", config.showRememberCard)
            put("includeAppLogo", config.includeAppLogo)
            put("showSupportPhone", config.showSupportPhone)
        }
        val rootObj = JSONObject().apply {
            put("name", name)
            put("isBuiltIn", isBuiltIn)
            put("description", desc)
            put("config", cfgObj)
        }
        File(dir, META_FILE).writeText(rootObj.toString(2), Charsets.UTF_8)
    }

    private fun copyAppLogoToDir(context: Context, dir: File) {
        val logoFile = File(dir, "logo.png")
        runCatching {
            context.resources.openRawResource(R.drawable.app_logo_img).use { input ->
                FileOutputStream(logoFile).use { out -> input.copyTo(out) }
            }
        }
    }

    private fun writeFullBuiltInTemplate(
        context: Context,
        dir: File,
        cfg: HotspotLoginCustomizationConfig,
        profiles: List<HotspotProfileEntity>
    ) {
        if (cfg.includeAppLogo) copyAppLogoToDir(context, dir)
        val bg = if (cfg.isDarkTemplate) "#0B132B" else "#F4F7FC"
        val cardBg = if (cfg.isDarkTemplate) "#13203C" else "#FFFFFF"
        val textClr = if (cfg.isDarkTemplate) "#F8FAFC" else "#0F172A"
        val subClr = if (cfg.isDarkTemplate) "#94A3B8" else "#64748B"
        val inputBg = if (cfg.isDarkTemplate) "#0F1A33" else "#F8FAFF"
        val borderClr = if (cfg.isDarkTemplate) "#23355A" else "#DCE4F0"

        val css = """
            *{box-sizing:border-box;margin:0;padding:0;font-family:'Segoe UI',Tahoma,Arial,sans-serif}
            body{background:$bg;color:$textClr;min-height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;padding:16px}
            .wrap{width:100%;max-width:440px}
            .banner{background:${cfg.accentHex};color:#fff;padding:10px 14px;border-radius:12px;margin-bottom:12px;font-size:13px;font-weight:700;text-align:center}
            .card{background:$cardBg;border:1px solid $borderClr;border-radius:20px;overflow:hidden;box-shadow:0 12px 30px rgba(10,46,138,.14)}
            .hero{background:linear-gradient(135deg,${cfg.primaryHex},${cfg.accentHex});padding:22px 18px;text-align:center;color:#fff}
            .logo{width:76px;height:76px;border-radius:18px;background:#fff;padding:6px;object-fit:contain;margin:0 auto 10px;display:block;box-shadow:0 4px 12px rgba(0,0,0,.2)}
            .hero h1{font-size:20px;margin-bottom:4px}
            .hero p{font-size:12px;opacity:.9}
            .body{padding:18px}
            .err{background:#FEE2E2;color:#B91C1C;border:1px solid #FCA5A5;padding:10px;border-radius:10px;font-size:13px;margin-bottom:12px;text-align:center;font-weight:700}
            label{display:block;font-size:12px;font-weight:700;color:$subClr;margin-bottom:6px}
            input[type=text],input[type=password]{width:100%;padding:13px 14px;border-radius:12px;border:1.5px solid $borderClr;background:$inputBg;color:$textClr;font-size:15px;margin-bottom:12px;outline:none;text-align:center}
            .btn{width:100%;padding:13px;border:none;border-radius:12px;background:${cfg.primaryHex};color:#fff;font-size:15px;font-weight:700;cursor:pointer;margin-top:4px;display:block;text-align:center;text-decoration:none}
            .btn-trial{background:#10B981;margin-top:8px}.btn-wa{background:#16A34A;margin-top:8px}
            .pkg-box{margin-top:16px;border-top:1px solid $borderClr;padding-top:14px}
            .pkg-title{font-size:13px;font-weight:700;margin-bottom:8px;color:${if (cfg.isDarkTemplate) "#60A5FA" else cfg.primaryHex}}
            .pkg-grid{display:grid;grid-template-columns:1fr 1fr;gap:8px}
            .pkg-item{background:$inputBg;border:1px solid $borderClr;border-radius:12px;padding:10px;text-align:center}
            .pkg-name{font-size:12px;font-weight:700}.pkg-meta{font-size:11px;color:$subClr;margin-top:3px}
            .stat-row{display:flex;justify-content:space-between;padding:10px 0;border-bottom:1px solid $borderClr;font-size:13px}
            .foot{text-align:center;font-size:12px;color:$subClr;margin-top:14px}
        """.trimIndent()
        File(dir, "style.css").writeText(css, Charsets.UTF_8)

        val md5Js = """
            function hexMD5(s){function r(n,c){return(n<<c)|(n>>>(32-c))}function q(a,b,x,s,t){b=((b=b+a+x+t)>>>0);return(r(b,s)+a)>>>0}function f(a,b,c,d,x,s,t){return q((b&c)|((~b)&d),a,b,x,s,t)}function g(a,b,c,d,x,s,t){return q((b&d)|(c&(~d)),a,b,x,s,t)}function h(a,b,c,d,x,s,t){return q(b^c^d,a,b,x,s,t)}function i(a,b,c,d,x,s,t){return q(c^(b|(~d)),a,b,x,s,t)}function b(s){var k=[],j;for(j=0;j<s.length*8;j+=8)k[j>>5]|=(s.charCodeAt(j/8)&255)<<(j%32);k[j>>5]|=128<<(j%32);k[(((j+64)>>>9)<<4)+14]=s.length*8;var a=1732584193,b2=-271733879,c=-1732584194,d=271733878;for(j=0;j<k.length;j+=16){var oa=a,ob=b2,oc=c,od=d;a=f(a,b2,c,d,k[j],7,-680876936);d=f(d,a,b2,c,k[j+1],12,-389564586);c=f(c,d,a,b2,k[j+2],17,606105819);b2=f(b2,c,d,a,k[j+3],22,-1044525330);a=f(a,b2,c,d,k[j+4],7,-176418897);d=f(d,a,b2,c,k[j+5],12,1200080426);c=f(c,d,a,b2,k[j+6],17,-1473231341);b2=f(b2,c,d,a,k[j+7],22,-45705983);a=f(a,b2,c,d,k[j+8],7,1770035416);d=f(d,a,b2,c,k[j+9],12,-1958414417);c=f(c,d,a,b2,k[j+10],17,-42063);b2=f(b2,c,d,a,k[j+11],22,-1990404162);a=f(a,b2,c,d,k[j+12],7,1804603682);d=f(d,a,b2,c,k[j+13],12,-40341101);c=f(c,d,a,b2,k[j+14],17,-1502002290);b2=f(b2,c,d,a,k[j+15],22,1236535329);a=g(a,b2,c,d,k[j+1],5,-165796510);d=g(d,a,b2,c,k[j+6],9,-1069501632);c=g(c,d,a,b2,k[j+11],14,643717713);b2=g(b2,c,d,a,k[j],20,-373897302);a=g(a,b2,c,d,k[j+5],5,-701558691);d=g(d,a,b2,c,k[j+10],9,38016083);c=g(c,d,a,b2,k[j+15],14,-660478335);b2=g(b2,c,d,a,k[j+4],20,-405537848);a=g(a,b2,c,d,k[j+9],5,568446438);d=g(d,a,b2,c,k[j+14],9,-1019803690);c=g(c,d,a,b2,k[j+3],14,-187363961);b2=g(b2,c,d,a,k[j+8],20,1163531501);a=g(a,b2,c,d,k[j+13],5,-1444681467);d=g(d,a,b2,c,k[j+2],9,-51403784);c=g(c,d,a,b2,k[j+7],14,1735328473);b2=g(b2,c,d,a,k[j+12],20,-1926607734);a=h(a,b2,c,d,k[j+5],4,-378558);d=h(d,a,b2,c,k[j+8],11,-2022574463);c=h(c,d,a,b2,k[j+11],16,1839030562);b2=h(b2,c,d,a,k[j+14],23,-35309556);a=h(a,b2,c,d,k[j+1],4,-1530992060);d=h(d,a,b2,c,k[j+4],11,1272893353);c=h(c,d,a,b2,k[j+7],16,-155497632);b2=h(b2,c,d,a,k[j+10],23,-1094730640);a=h(a,b2,c,d,k[j+13],4,681279174);d=h(d,a,b2,c,k[j],11,-358537222);c=h(c,d,a,b2,k[j+3],16,-722521979);b2=h(b2,c,d,a,k[j+6],23,76029189);a=h(a,b2,c,d,k[j+9],4,-640364487);d=h(d,a,b2,c,k[j+12],11,-421815835);c=h(c,d,a,b2,k[j+15],16,530742520);b2=h(b2,c,d,a,k[j+2],23,-995338651);a=i(a,b2,c,d,k[j],6,-198630844);d=i(d,a,b2,c,k[j+7],10,1126891415);c=i(c,d,a,b2,k[j+14],15,-1416354905);b2=i(b2,c,d,a,k[j+5],21,-57434055);a=i(a,b2,c,d,k[j+12],6,1700485571);d=i(d,a,b2,c,k[j+3],10,-1894986606);c=i(c,d,a,b2,k[j+10],15,-1051523);b2=i(b2,c,d,a,k[j+1],21,-2054922799);a=i(a,b2,c,d,k[j+8],6,1873313359);d=i(d,a,b2,c,k[j+15],10,-30611744);c=i(c,d,a,b2,k[j+6],15,-1560198380);b2=i(b2,c,d,a,k[j+13],21,1309151649);a=i(a,b2,c,d,k[j+4],6,-145523070);d=i(d,a,b2,c,k[j+11],10,-1120210379);c=i(c,d,a,b2,k[j+2],15,718787259);b2=i(b2,c,d,a,k[j+9],21,-343485551);a=(a+oa)>>>0;b2=(b2+ob)>>>0;c=(c+oc)>>>0;d=(d+od)>>>0}return[a,b2,c,d]}var w=b(s),o="",x="0123456789abcdef";for(var n=0;n<4;n++)for(var m=0;m<4;m++)o+=x.charAt((w[n]>>(m*8+4))&15)+x.charAt((w[n]>>(m*8))&15);return o}
        """.trimIndent()
        File(dir, "md5.js").writeText(md5Js, Charsets.UTF_8)

        val pkgSection = if (cfg.showPackagesTable) buildPackagesHtml(profiles) else ""
        val logoTag = if (cfg.includeAppLogo) """<img src="logo.png" class="logo" alt="شعار الشبكة">""" else ""
        val bannerTag = if (cfg.showAnnouncementBar && cfg.announcementText.isNotBlank()) """<div class="banner">${escapeHtml(cfg.announcementText)}</div>""" else ""
        val trialTag = if (cfg.showTrialBtn) """$(if trial == 'yes')<a class="btn btn-trial" href="$(link-login-only)?dst=$(link-orig-esc)&username=T-$(mac-esc)">تجربة مجانية للإنترنت</a>$(endif)""" else ""
        val waClean = cfg.whatsappNumber.filter { it.isDigit() }
        val waTag = if (cfg.showWhatsappBtn && waClean.isNotBlank()) """<a class="btn btn-wa" href="https://wa.me/$waClean" target="_blank">تواصل واتساب للدعم وشراء الكروت</a>""" else ""
        val phoneFoot = if (cfg.showSupportPhone && cfg.supportPhone.isNotBlank()) """<div class="foot">خدمة العملاء: ${escapeHtml(cfg.supportPhone)} • نظام أبو طلال برو</div>""" else """<div class="foot">نظام أبو طلال برو</div>"""
        val rememberScript = if (cfg.showRememberCard) "try{var u=document.getElementById('uname');var sv=localStorage.getItem('abotalal_card');if(sv&&!u.value)u.value=sv;}catch(e){}" else ""
        val saveOnSubmit = if (cfg.showRememberCard) "try{localStorage.setItem('abotalal_card',document.login.username.value);}catch(e){}" else ""

        File(dir, "login.html").writeText("""
            <!DOCTYPE html><html lang="ar" dir="rtl" data-abotalal-template="true"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>${escapeHtml(cfg.networkTitle)}</title><link rel="stylesheet" href="style.css"></head><body>
            <div class="wrap">$bannerTag<div class="card"><div class="hero">$logoTag<h1>${escapeHtml(cfg.networkTitle)}</h1><p>${escapeHtml(cfg.welcomeSubtitle)}</p></div>
            <div class="body">$(if error)<div class="err">$(error)</div>$(endif)
            $(if chap-id)<form name="sendin" action="$(link-login-only)" method="post" style="display:none"><input type="hidden" name="username"/><input type="hidden" name="password"/><input type="hidden" name="dst" value="$(link-orig)"/><input type="hidden" name="popup" value="true"/></form>
            <script src="md5.js"></script><script>function doLogin(){$saveOnSubmit;document.sendin.username.value=document.login.username.value;var p=document.login.password.value||document.login.username.value;document.sendin.password.value=hexMD5('$(chap-id)'+p+'$(chap-challenge)');document.sendin.submit();return false;}</script>$(endif)
            <form name="login" action="$(link-login-only)" method="post" $(if chap-id)onSubmit="return doLogin()"$(endif)>
            <input type="hidden" name="dst" value="$(link-orig)"/><input type="hidden" name="popup" value="true"/>
            <label for="uname">رقم الكرت</label><input id="uname" name="username" type="text" value="$(username)" placeholder="أدخل رمز الكرت" required/>
            <label for="upass">كلمة المرور</label><input id="upass" name="password" type="password" placeholder="••••••"/>
            <button type="submit" class="btn">تسجيل الدخول</button></form>$trialTag$waTag$pkgSection$phoneFoot</div></div></div>
            <script>$rememberScript</script></body></html>
        """.trimIndent(), Charsets.UTF_8)

        File(dir, "status.html").writeText("""
            <!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            $(if refresh-timeout)<meta http-equiv="refresh" content="$(refresh-timeout-secs)">$(endif)
            <title>حالة الاتصال</title><link rel="stylesheet" href="style.css"></head><body><div class="wrap"><div class="card">
            <div class="hero">$logoTag<h1>مرحباً $(username)</h1><p>متصل في ${escapeHtml(cfg.networkTitle)}</p></div><div class="body">
            <div class="stat-row"><span>IP</span><strong>$(ip)</strong></div><div class="stat-row"><span>المستهلك</span><strong>$(uptime)</strong></div>
            <div class="stat-row"><span>المتبقي</span><strong>$(session-time-left)</strong></div><div class="stat-row"><span>الرصيد</span><strong>$(remain-bytes-total-nice)</strong></div>
            <form action="$(link-logout)" method="post" style="margin-top:14px"><button type="submit" class="btn" style="background:${cfg.accentHex}">تسجيل الخروج</button></form>
            $phoneFoot</div></div></div></body></html>
        """.trimIndent(), Charsets.UTF_8)

        File(dir, "logout.html").writeText("""
            <!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>تم الخروج</title><link rel="stylesheet" href="style.css"></head>
            <body><div class="wrap"><div class="card"><div class="hero">$logoTag<h1>تم قطع الاتصال</h1></div><div class="body"><a class="btn" href="$(link-login)">إعادة الدخول</a></div></div></div></body></html>
        """.trimIndent(), Charsets.UTF_8)

        File(dir, "alogin.html").writeText("""
            <!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><meta http-equiv="refresh" content="2; url=$(link-redirect)"><title>تحويل</title><link rel="stylesheet" href="style.css"></head>
            <body><div class="wrap"><div class="card"><div class="hero">$logoTag<h1>تم التفعيل</h1></div><div class="body"><a class="btn" href="$(link-status)">صفحة الحالة</a></div></div></div></body></html>
        """.trimIndent(), Charsets.UTF_8)

        File(dir, "error.html").writeText("""
            <!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><title>تنبيه</title><link rel="stylesheet" href="style.css"></head>
            <body><div class="wrap"><div class="card"><div class="hero">$logoTag<h1>تعذر الاتصال</h1></div><div class="body"><div class="err">$(error)</div><a class="btn" href="$(link-login)">العودة للدخول</a></div></div></div></body></html>
        """.trimIndent(), Charsets.UTF_8)
    }

    private fun buildPackagesHtml(profiles: List<HotspotProfileEntity>): String {
        val items = if (profiles.isNotEmpty()) {
            profiles.take(6).joinToString("") { p ->
                """<div class="pkg-item"><div class="pkg-name">${escapeHtml(p.name)}</div><div class="pkg-meta">${p.rateLimit.ifBlank { "مفتوح" }}</div></div>"""
            }
        } else """<div class="pkg-item"><div class="pkg-name">باقة مفتوحة</div><div class="pkg-meta">تصفح سريع</div></div>"""
        return """<div class="pkg-box"><div class="pkg-title">الباقات المتوفرة</div><div class="pkg-grid">$items</div></div>"""
    }

    private fun buildInjectedExternalWidget(cfg: HotspotLoginCustomizationConfig, profiles: List<HotspotProfileEntity>): String {
        val pkg = if (cfg.showPackagesTable) buildPackagesHtml(profiles) else ""
        val waClean = cfg.whatsappNumber.filter { it.isDigit() }
        val wa = if (cfg.showWhatsappBtn && waClean.isNotBlank()) """<a href="https://wa.me/$waClean" style="display:block;background:#16A34A;color:#fff;padding:10px;border-radius:10px;text-decoration:none;font-weight:700;margin-top:8px">واتساب الدعم الفني</a>""" else ""
        val ann = if (cfg.showAnnouncementBar && cfg.announcementText.isNotBlank()) """<div style="background:${cfg.accentHex};color:#fff;padding:8px 12px;border-radius:10px;font-size:13px;font-weight:700;margin-bottom:8px">${escapeHtml(cfg.announcementText)}</div>""" else ""
        return """$CUSTOM_MARKER_START<div id="abotalal-custom-widget" dir="rtl" style="max-width:440px;margin:14px auto;padding:14px;border-radius:16px;background:#fff;color:#0f172a;text-align:center">$ann<div style="font-weight:700;color:${cfg.primaryHex}">${escapeHtml(cfg.networkTitle)}</div>$pkg$wa</div>$CUSTOM_MARKER_END"""
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
