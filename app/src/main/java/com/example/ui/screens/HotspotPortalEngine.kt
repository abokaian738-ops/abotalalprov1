package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.R
import com.example.data.model.HotspotProfileEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object HotspotPortalEngine {

    private const val PORTAL_CONFIG_FILE = ".abotalal_portal_config.json"
    private const val ASSET_ROOT = "alamer_hotspot"

    fun copyAlamerAssetsToDir(context: Context, destDir: File) {
        destDir.mkdirs()
        copyAssetRecursive(context, ASSET_ROOT, destDir)
    }

    private fun copyAssetRecursive(context: Context, assetPath: String, destDir: File) {
        val children = context.assets.list(assetPath) ?: emptyArray()
        if (children.isEmpty()) {
            val relName = assetPath.removePrefix("$ASSET_ROOT/")
            val outFile = File(destDir, relName)
            outFile.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
        } else {
            children.forEach { child ->
                copyAssetRecursive(context, "$assetPath/$child", destDir)
            }
        }
    }

    fun loadPortalConfig(dir: File): HotspotPortalConfig {
        val cfgFile = File(dir, PORTAL_CONFIG_FILE)
        val tvFile = File(dir, "ABOTALALTV4.html")
        val parsedTv = runCatching {
            if (tvFile.exists()) {
                HotspotPortalTvParser.parseFromHtml(tvFile.readText(Charsets.UTF_8))
            } else PortalLiveTvConfig()
        }.getOrElse { PortalLiveTvConfig() }

        if (!cfgFile.exists()) {
            val defaultCfg = HotspotPortalConfig(liveTv = parsedTv)
            runCatching { savePortalConfig(dir, defaultCfg) }
            return defaultCfg
        }
        return runCatching {
            val json = JSONObject(cfgFile.readText(Charsets.UTF_8))
            HotspotPortalJson.fromJson(json, parsedTv)
        }.getOrElse { HotspotPortalConfig(liveTv = parsedTv) }
    }

    fun savePortalConfig(dir: File, config: HotspotPortalConfig) {
        dir.mkdirs()
        File(dir, PORTAL_CONFIG_FILE).writeText(
            HotspotPortalJson.toJson(config).toString(2),
            Charsets.UTF_8
        )
    }

    fun importPickedImageIntoBundle(
        context: Context,
        uri: Uri,
        bundleDir: File,
        targetRelPath: String
    ): Result<String> = runCatching {
        val target = File(bundleDir, targetRelPath)
        target.parentFile?.mkdirs()

        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("تعذر قراءة الصورة المختارة")

        // Downscale oversized gallery photos to max 1024px to prevent WebView OOM and MikroTik flash overflow
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            val maxDim = 1024
            var sample = 1
            while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            if (decoded != null) {
                var finalBitmap: Bitmap = decoded
                val w = decoded.width
                val h = decoded.height
                if (w > maxDim || h > maxDim) {
                    val ratio = minOf(maxDim.toFloat() / w.toFloat(), maxDim.toFloat() / h.toFloat())
                    val nw = (w * ratio).toInt().coerceAtLeast(1)
                    val nh = (h * ratio).toInt().coerceAtLeast(1)
                    finalBitmap = Bitmap.createScaledBitmap(decoded, nw, nh, true)
                    if (finalBitmap !== decoded) decoded.recycle()
                }
                val isPng = targetRelPath.endsWith(".png", ignoreCase = true)
                val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val quality = if (isPng) 100 else 86
                val outStream = ByteArrayOutputStream()
                finalBitmap.compress(format, quality, outStream)
                finalBitmap.recycle()
                target.writeBytes(outStream.toByteArray())
                return@runCatching targetRelPath
            }
        }

        FileOutputStream(target).use { out -> out.write(rawBytes) }
        targetRelPath
    }

    fun syncLogoChoiceToBundle(context: Context, bundleDir: File, logoMode: String) {
        if (logoMode == "app_logo") {
            val logoTarget = File(bundleDir, "images/logo.png")
            logoTarget.parentFile?.mkdirs()
            runCatching {
                context.resources.openRawResource(R.drawable.app_logo_img).use { inp ->
                    FileOutputStream(logoTarget).use { out -> inp.copyTo(out) }
                }
            }
            val rootLogo = File(bundleDir, "logo.png")
            runCatching { logoTarget.copyTo(rootLogo, overwrite = true) }
        } else if (logoMode == "bundle") {
            val logoTarget = File(bundleDir, "images/logo.png")
            logoTarget.parentFile?.mkdirs()
            runCatching {
                context.assets.open("$ASSET_ROOT/images/logo.png").use { inp ->
                    FileOutputStream(logoTarget).use { out -> inp.copyTo(out) }
                }
            }
        }
    }

    fun syncPortalLiveAndRuntimeOnly(dir: File, config: HotspotPortalConfig) {
        savePortalConfig(dir, config)
        File(dir, "portal_live.json").writeText(HotspotPortalRuntimeBuilder.buildLiveJson(config), Charsets.UTF_8)
        File(dir, "portal_extra.css").writeText(HotspotPortalRuntimeBuilder.buildExtraCss(config), Charsets.UTF_8)
        File(dir, "portal_runtime.js").writeText(HotspotPortalRuntimeBuilder.buildRuntimeJs(config), Charsets.UTF_8)
    }

    fun applyConfigToAlamerBundle(
        context: Context,
        dir: File,
        config: HotspotPortalConfig,
        routerProfiles: List<HotspotProfileEntity> = emptyList()
    ) {
        savePortalConfig(dir, config)
        if (config.logoMode != "custom") {
            syncLogoChoiceToBundle(context, dir, config.logoMode)
        }

        // 1. Write portal_live.json, portal_extra.css, portal_runtime.js, ALAMER-V10.rsc
        File(dir, "portal_live.json").writeText(HotspotPortalRuntimeBuilder.buildLiveJson(config), Charsets.UTF_8)
        File(dir, "portal_extra.css").writeText(HotspotPortalRuntimeBuilder.buildExtraCss(config), Charsets.UTF_8)
        File(dir, "portal_runtime.js").writeText(HotspotPortalRuntimeBuilder.buildRuntimeJs(config), Charsets.UTF_8)
        File(dir, "ALAMER-V10.rsc").writeText(HotspotPortalRuntimeBuilder.buildAlamerRsc(config), Charsets.UTF_8)

        // 2. Patch login.html
        val loginFile = File(dir, "login.html")
        if (loginFile.exists()) {
            loginFile.writeText(patchLoginHtml(loginFile.readText(Charsets.UTF_8), config), Charsets.UTF_8)
        }

        // 3. Patch status.html
        val statusFile = File(dir, "status.html")
        if (statusFile.exists()) {
            statusFile.writeText(patchStatusHtml(statusFile.readText(Charsets.UTF_8), config), Charsets.UTF_8)
        }

        // 4. Patch error.html
        val errorFile = File(dir, "error.html")
        if (errorFile.exists()) {
            errorFile.writeText(patchErrorHtml(errorFile.readText(Charsets.UTF_8), config), Charsets.UTF_8)
        }

        // 5. Patch prices.html
        val pricesFile = File(dir, "prices.html")
        if (pricesFile.exists()) {
            pricesFile.writeText(patchPricesHtml(pricesFile.readText(Charsets.UTF_8), config), Charsets.UTF_8)
        }

        // 6. Patch services.html
        val servicesFile = File(dir, "services.html")
        if (servicesFile.exists()) {
            servicesFile.writeText(patchServicesHtml(servicesFile.readText(Charsets.UTF_8), config), Charsets.UTF_8)
        }

        // 7. Patch info pages (points, contact, app, quran, alogin, logout)
        listOf("points.html", "contact.html", "app.html", "quran.html", "alogin.html", "logout.html").forEach { name ->
            val f = File(dir, name)
            if (f.exists()) {
                f.writeText(patchInfoHtml(f.readText(Charsets.UTF_8), name, config), Charsets.UTF_8)
            }
        }

        // 8. Patch ABOTALALTV4.html + inject runtime overlay
        val tvFile = File(dir, "ABOTALALTV4.html")
        if (tvFile.exists()) {
            val updatedTv = HotspotPortalTvParser.applyTvConfigToHtml(tvFile.readText(Charsets.UTF_8), config)
            tvFile.writeText(ensureRuntimeScriptsLinked(updatedTv, includeExtraCss = true), Charsets.UTF_8)
        }
    }

    private fun String.replaceRegexLiteral(regex: Regex, literal: String): String =
        replace(regex) { literal }

    /**
     * Replaces a balanced HTML element (such as <div ...> ... </div> or <section ...> ... </section>)
     * starting at [openPrefix] cleanly in O(N) without regex backtracking or nested-tag truncation bugs.
     */
    private fun replaceBalancedElement(
        source: String,
        openPrefix: String,
        tagName: String,
        replacement: String
    ): String {
        val start = source.indexOf(openPrefix)
        if (start < 0) return source
        val lower = source.lowercase()
        val openToken = "<${tagName.lowercase()}"
        val closeToken = "</${tagName.lowercase()}>"
        var pos = start
        var depth = 0
        while (pos < lower.length) {
            val nextOpen = lower.indexOf(openToken, pos)
            val nextClose = lower.indexOf(closeToken, pos)
            if (nextClose < 0) break
            if (nextOpen >= 0 && nextOpen < nextClose) {
                val afterTag = nextOpen + openToken.length
                val isRealTag = afterTag >= lower.length || lower[afterTag].isWhitespace() || lower[afterTag] == '>'
                if (isRealTag) depth++
                pos = afterTag
            } else {
                depth--
                val endPos = nextClose + closeToken.length
                if (depth <= 0) {
                    return buildString(source.length - (endPos - start) + replacement.length) {
                        append(source, 0, start)
                        append(replacement)
                        append(source, endPos, source.length)
                    }
                }
                pos = endPos
            }
        }
        return source
    }

    private fun replaceBetweenMarkers(
        source: String,
        startMarker: String,
        endMarker: String,
        replacement: String
    ): String {
        val start = source.indexOf(startMarker)
        if (start < 0) return source
        val end = source.indexOf(endMarker, start + startMarker.length)
        if (end < 0) return source
        return buildString(source.length - (end - start) + replacement.length) {
            append(source, 0, start)
            append(replacement)
            append(source, end + endMarker.length, source.length)
        }
    }

    private fun patchLoginErrorMarkers(html: String, errorBlock: String): String {
        val errStart = html.indexOf("$(if error)")
        if (errStart < 0) return html
        val errEnd = html.indexOf("$(endif)", errStart)
        if (errEnd < 0) return html
        var replaceEnd = errEnd + "$(endif)".length

        val dialStart = html.indexOf("$(if dialup-error)", replaceEnd)
        if (dialStart in replaceEnd..(replaceEnd + 32)) {
            val dialEnd = html.indexOf("$(endif)", dialStart)
            if (dialEnd >= 0) {
                replaceEnd = dialEnd + "$(endif)".length
            }
        }
        return buildString(html.length - (replaceEnd - errStart) + errorBlock.length) {
            append(html, 0, errStart)
            append(errorBlock)
            append(html, replaceEnd, html.length)
        }
    }

    private fun patchLoginHtml(raw: String, cfg: HotspotPortalConfig): String {
        var html = raw
        html = html.replaceRegexLiteral(Regex("""<title>[^<]*</title>""", RegexOption.IGNORE_CASE), "<title>${esc(cfg.loginTitle)}</title>")

        // Top actions urgent badge
        val urgentHtml = if (cfg.showUrgentBadge && cfg.urgentBadgeText.isNotBlank()) {
            """<span class="urgent">${esc(cfg.urgentBadgeText)}</span>"""
        } else ""
        html = replaceBalancedElement(
            html,
            """<div class="top-actions">""",
            "div",
            """<div class="top-actions"><span class="wifi">◉</span>$urgentHtml</div>"""
        )

        // Hero phone chip
        html = replaceBalancedElement(
            html,
            """<div class="phone-chip">""",
            "div",
            """<div class="phone-chip"><span>☎</span> ${esc(cfg.phoneChip)}</div>"""
        )

        // Ticker
        val tickerHtml = if (cfg.showTicker && cfg.tickerText.isNotBlank()) {
            """<div class="ticker"><span class="ticker-badge">${esc(cfg.tickerBadgeText)}</span><div class="ticker-window"><div class="ticker-text">${esc(cfg.tickerText)}</div></div><span class="ticker-arrows">❮❮</span></div>"""
        } else "<!-- ticker hidden -->"
        html = if (html.contains("""<div class="ticker">""")) {
            replaceBalancedElement(html, """<div class="ticker">""", "div", tickerHtml)
        } else {
            html.replace("<!-- ticker hidden -->", tickerHtml)
        }

        // Error markers for popup modal + optional inline box (using literal index slicing - safe for $(error))
        val inlineStyle = if (cfg.errorPopup.showInlineBox) "" else """ style="display:none""""
        val errorBlock = """
$(if error)<span id="alamerRawError" style="display:none">$(error)</span><div class="error-box-styled"$inlineStyle><div class="error-title-bold">${esc(cfg.errorPopup.popupTitle)}</div><div class="error-msg-detail" id="translatedError">$(error)</div></div>$(endif)
$(if dialup-error)<span id="alamerRawDialupError" style="display:none">$(dialup-error)</span><div class="error-box-styled"$inlineStyle><div class="error-title-bold">خطأ في الاتصال</div><div class="error-msg-detail">$(dialup-error)</div></div>$(endif)
        """.trimIndent()
        html = patchLoginErrorMarkers(html, errorBlock)

        // Wallets card
        val enabledWallets = cfg.wallets.filter { it.enabled }
        val walletButtons = enabledWallets.mapIndexed { idx, w ->
            val clsIdx = (idx % 4) + 1
            val safeName = w.name.replace("\\", "\\\\").replace("'", "\\'")
            val safeInst = w.instructions.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
            """<button type="button" class="wallet wallet-$clsIdx wallet-image-button" aria-label="تعليمات محفظة ${esc(w.name)}" onclick="showLoginWallet('$safeName','$safeInst')"><img src="${esc(w.imageRelPath)}" alt="محفظة ${esc(w.name)}" loading="eager"></button>"""
        }.joinToString("\n")
        val transferCardHtml = if (cfg.showWalletsCard && enabledWallets.isNotEmpty()) {
            """<section class="box-card transfer-card"><div class="transfer-heading"><div><h2 class="section-title">${esc(cfg.walletSectionTitle)}</h2><p class="section-subtitle">${esc(cfg.walletSectionSubtitle)}</p></div><span class="envelope-icon">✉</span></div><div class="notice-strip">ϟ　${esc(cfg.walletNoticeStrip)}</div><div class="field-caption"><span></span>منطقة الرقم<span></span></div><div class="card-number"><span class="copy-icon" onclick="copyCardNumber()" role="button" aria-label="نسخ الرقم">▢</span><strong id="walletNumber">${esc(cfg.walletNumber)}</strong><span class="number-label">الرقم:</span></div><div class="field-caption wallet-caption"><span></span>حساباتنا لدى المحافظ التالية:<span></span></div><div class="wallet-grid" aria-label="اختر المحفظة لعرض التعليمات">$walletButtons</div></section>"""
        } else """<section class="box-card transfer-card" style="display:none"></section>"""
        html = replaceBalancedElement(html, """<section class="box-card transfer-card"""", "section", transferCardHtml)

        // Speed card
        val enabledSpeeds = cfg.speedTiers.filter { it.enabled }
        val speedButtons = enabledSpeeds.joinToString("") { tier ->
            val gameCls = if (tier.isGaming) " game-speed" else ""
            val iconCls = if (tier.key == "default") "speed-icon wifi-speed" else "speed-icon gauge"
            val glyph = if (tier.key == "default") "◉" else "◴"
            """<button type="button" class="speed-option$gameCls" data-speed="${esc(tier.key)}"><span class="$iconCls">$glyph</span><span>${esc(tier.label)}</span></button>"""
        }
        val playToggleHtml = if (cfg.playToggleEnabled) {
            """<button type="button" class="play-toggle" id="playToggle" aria-pressed="false"><span class="play-logo">▶</span><span id="playToggleLabel">${esc(cfg.playToggleLabelOff)}</span><span class="shield-icon">⛨</span></button>"""
        } else """<button type="button" class="play-toggle" id="playToggle" style="display:none"><span id="playToggleLabel"></span></button>"""
        val speedCardHtml = if (cfg.showSpeedCard && enabledSpeeds.isNotEmpty()) {
            """<section class="box-card speed-card"><div class="title-with-lines"><span></span><h2 class="section-title">${esc(cfg.speedSectionTitle)}</h2><span></span></div><p class="section-subtitle">${esc(cfg.speedSectionSubtitle)}</p><div class="speed-grid login-speed-grid" id="speedGrid">$speedButtons</div>$playToggleHtml</section>"""
        } else """<section class="box-card speed-card" style="display:none"><div id="speedGrid"></div><button id="playToggle" style="display:none"><span id="playToggleLabel"></span></button></section>"""
        html = replaceBalancedElement(html, """<section class="box-card speed-card"""", "section", speedCardHtml)

        // Login form texts (lambda replacements never parse $)
        html = html.replaceRegexLiteral(Regex("""<label class="input-label" for="pinInput">[\s\S]*?</label>"""), """<label class="input-label" for="pinInput">${esc(cfg.loginLabelText)}</label>""")
        html = html.replaceRegexLiteral(Regex("""<input type="text" id="pinInput" class="hs-input" placeholder="[^"]*""""), """<input type="text" id="pinInput" class="hs-input" placeholder="${esc(cfg.loginPlaceholder)}"""")
        html = html.replaceRegexLiteral(Regex("""<button type="submit" class="btn-submit">[\s\S]*?</button>"""), """<button type="submit" class="btn-submit"><span>➤</span> ${esc(cfg.loginButtonText)}</button>""")

        // Quick links
        val linksHtml = cfg.quickLinks.filter { it.enabled }.joinToString("") { link ->
            """<a href="${esc(link.href)}"><span>${esc(link.glyph)}</span>${esc(link.label)}</a>"""
        }
        html = replaceBalancedElement(html, """<nav class="quick-links">""", "nav", """<nav class="quick-links">$linksHtml</nav>""")

        // Footer
        val footerPhoneClean = cfg.footerPhone.filter { it.isDigit() }
        html = replaceBalancedElement(
            html,
            """<footer class="site-footer">""",
            "footer",
            """<footer class="site-footer"><div class="footer-mark">♛</div><div>حقوق المبرمج والمطور<strong>${esc(cfg.footerDeveloper)}</strong></div><a href="tel:+967$footerPhoneClean">☎ ${esc(cfg.footerPhone)}</a></footer>"""
        )

        // Welcome modal (balanced outer <div> replacement)
        val welcomeModalOpen = if (cfg.welcomeModalEnabled && cfg.welcomeModalPages.any { it.equals("login.html", true) }) " open" else ""
        val dateGridStyle = if (cfg.welcomeShowDateBoxes) "" else """ style="display:none""""
        val welcomeModalHtml = """
<div class="welcome-modal$welcomeModalOpen" id="welcomeNoticeModal" role="dialog" aria-modal="true" aria-labelledby="welcomeNoticeTitle">
 <div class="welcome-modal-card">
  <div class="welcome-topline"><span class="welcome-emblem">♛</span><span class="welcome-live"><i></i> ${esc(cfg.welcomeLiveText)}</span></div>
  <div class="welcome-greeting">${esc(cfg.welcomeGreeting)}</div>
  <h2 id="welcomeNoticeTitle">${esc(cfg.welcomeTitle)}</h2>
  <p class="welcome-intro">${esc(cfg.welcomeIntro)}</p>
  <div class="welcome-datetime" aria-live="off"$dateGridStyle>
   <div class="welcome-date-box"><span class="welcome-date-icon">📅</span><div><small>التاريخ الميلادي</small><strong id="welcomeGregorian">جارٍ تحميل التاريخ...</strong></div></div>
   <div class="welcome-date-box"><span class="welcome-date-icon">🌙</span><div><small>التاريخ الهجري</small><strong id="welcomeHijri">جارٍ تحميل التاريخ...</strong></div></div>
   <div class="welcome-date-box welcome-time-box"><span class="welcome-date-icon">◷</span><div><small>اليوم والوقت</small><strong id="welcomeDayTime">جارٍ تحميل الوقت...</strong></div></div>
  </div>
  <div class="welcome-service-note">
   <div class="welcome-note-heading"><span>ℹ</span><strong>${esc(cfg.welcomeNoteHeading)}</strong></div>
   <p>${esc(cfg.welcomeNoteBody1)}</p>
   ${if (cfg.welcomeNoteBody2.isNotBlank()) "<p>${esc(cfg.welcomeNoteBody2)}</p>" else ""}
   <div class="welcome-thanks">${esc(cfg.welcomeThanksText)} <span>♥</span></div>
  </div>
  <div class="welcome-actions"><button type="button" class="welcome-enter-btn" id="welcomeEnterBtn">دخول الشبكة <span>←</span></button><button type="button" class="welcome-close-btn" id="welcomeCloseBtn">إغلاق</button></div>
  <div class="welcome-auto-close"><span>سيتم إغلاق النافذة تلقائياً خلال</span><strong><b id="welcomeCountdown">${cfg.welcomeCountdownSeconds.coerceIn(3, 60)}</b> ثوانٍ</strong><div class="welcome-progress"><i id="welcomeProgressBar"></i></div></div>
 </div>
</div>
        """.trimIndent()
        html = replaceBalancedElement(html, """<div class="welcome-modal""", "div", welcomeModalHtml)

        // Wallet modal warning
        html = replaceBalancedElement(
            html,
            """<div class="wallet-modal-warning">""",
            "div",
            """<div class="wallet-modal-warning">${esc(cfg.walletModalWarning)}</div>"""
        )

        // Update speed keys & allowed array inside inline script safely
        val allowedArray = JSONArray(enabledSpeeds.map { it.key }).toString()
        val speedNamesMap = JSONObject().apply {
            enabledSpeeds.forEach { put(it.key, it.label) }
        }.toString()
        html = html.replaceRegexLiteral(Regex("""var allowed=\[[^\]]*\];"""), "var allowed=$allowedArray;")
        html = html.replaceRegexLiteral(Regex("""speedNames=\{[^}]*\}"""), "speedNames=$speedNamesMap")
        html = html.replaceRegexLiteral(
            Regex("""var remaining=\d+,closed=false,timer=null;"""),
            "var remaining=${cfg.welcomeCountdownSeconds.coerceIn(3, 60)},closed=false,timer=null;"
        )
        html = html.replaceRegexLiteral(
            Regex("""showLoginWallet\([^)]*\)\{(?:return;)?"""),
            if (cfg.walletModalEnabled) "showLoginWallet(name,txt){" else "showLoginWallet(name,txt){return;"
        )
        // Toggle welcome modal script execution reversibly
        html = if (!cfg.welcomeModalEnabled) {
            html.replace(
                "var modal=document.getElementById('welcomeNoticeModal');if(!modal)return;",
                "var modal=null;if(!modal)return;"
            )
        } else {
            html.replace(
                "var modal=null;if(!modal)return;",
                "var modal=document.getElementById('welcomeNoticeModal');if(!modal)return;"
            )
        }
        // Keep Play toggle label localized
        val safePlayOn = cfg.playToggleLabelOn.replace("\\", "\\\\").replace("'", "\\'")
        val safePlayOff = cfg.playToggleLabelOff.replace("\\", "\\\\").replace("'", "\\'")
        html = html.replaceRegexLiteral(
            Regex("""label\.textContent=state\?'[^']*':'[^']*';"""),
            "label.textContent=state?'$safePlayOn':'$safePlayOff';"
        )

        return ensureRuntimeScriptsLinked(html, includeExtraCss = true)
    }

    private fun patchStatusHtml(raw: String, cfg: HotspotPortalConfig): String {
        var html = raw
        val enabledSpeeds = cfg.speedTiers.filter { it.enabled }
        val speedButtons = enabledSpeeds.joinToString("") { tier ->
            val gameCls = if (tier.isGaming) " game-speed" else ""
            val iconCls = if (tier.key == "default") "speed-icon wifi-speed" else "speed-icon gauge"
            val glyph = if (tier.key == "default") "◉" else "◴"
            """<button type="button" class="speed-option$gameCls" data-speed="${esc(tier.key)}"><span class="$iconCls">$glyph</span><span>${esc(tier.label)}</span></button>"""
        }
        html = html.replaceRegexLiteral(Regex("""<title>[^<]*</title>""", RegexOption.IGNORE_CASE), "<title>حالة الاتصال | ${esc(cfg.networkName)}</title>")
        html = replaceBalancedElement(
            html,
            """<div class="speed-grid login-speed-grid" id="speedGrid">""",
            "div",
            """<div class="speed-grid login-speed-grid" id="speedGrid">$speedButtons</div>"""
        )
        val allowedArray = JSONArray(enabledSpeeds.map { it.key }).toString()
        val labelsMap = JSONObject().apply { enabledSpeeds.forEach { put(it.key, it.label) } }.toString()
        html = html.replaceRegexLiteral(Regex("""var allowed=\[[^\]]*\];"""), "var allowed=$allowedArray;")
        html = html.replaceRegexLiteral(Regex("""labels=\{[^}]*\}"""), "labels=$labelsMap")
        val waClean = cfg.whatsappNumber.filter { it.isDigit() }
        val phClean = cfg.phoneChip.filter { it.isDigit() }
        html = replaceBalancedElement(
            html,
            """<div class="contacts-bar">""",
            "div",
            """<div class="contacts-bar"><a href="https://wa.me/$waClean" class="btn-contact wa">واتساب 💬</a><a href="tel:+967$phClean" class="btn-contact ph">اتصال 📞</a><a href="${esc(cfg.telegramUrl)}" class="btn-contact tg">تلغرام ✈️</a></div>"""
        )
        html = replaceBalancedElement(
            html,
            """<div class="footer-text">""",
            "div",
            """<div class="footer-text">برمجة وتطوير ${esc(cfg.footerDeveloper)} · ${esc(cfg.footerPhone)} ${esc(cfg.footerCopyright)}</div>"""
        )
        return ensureRuntimeScriptsLinked(html, includeExtraCss = true)
    }

    private fun patchErrorHtml(raw: String, cfg: HotspotPortalConfig): String {
        var html = raw
        html = html.replaceRegexLiteral(Regex("""<title>[^<]*</title>""", RegexOption.IGNORE_CASE), "<title>تنبيه في الاتصال | ${esc(cfg.networkName)}</title>")
        html = html.replaceRegexLiteral(Regex("""<p class="hs-welcome">[\s\S]*?</p>"""), """<p class="hs-welcome">${esc(cfg.networkName)}</p>""")

        val planCards = cfg.pricePackages.joinToString("\n") { p ->
            """
            <div class="card-plan">
                <div class="plan-name">${esc(p.dataQuota)}</div>
                <div class="plan-price">${esc(p.priceLabel)}</div>
                <div class="plan-details"><span>${esc(p.validity)}</span><span>${esc(p.timeLimit)}</span></div>
            </div>
            """.trimIndent()
        }
        html = replaceBalancedElement(
            html,
            """<div class="plans-grid">""",
            "div",
            "<div class=\"plans-grid\">\n$planCards\n</div>"
        )
        val waClean = cfg.whatsappNumber.filter { it.isDigit() }
        val phClean = cfg.phoneChip.filter { it.isDigit() }
        html = replaceBalancedElement(
            html,
            """<div class="contacts-bar">""",
            "div",
            """<div class="contacts-bar"><a href="https://wa.me/$waClean" class="btn-contact wa">واتساب 💬</a><a href="tel:+967$phClean" class="btn-contact ph">اتصال 📞</a><a href="${esc(cfg.telegramUrl)}" class="btn-contact tg">تلغرام ✈️</a></div>"""
        )
        html = replaceBalancedElement(
            html,
            """<div class="footer-text">""",
            "div",
            """<div class="footer-text">برمجة وتطوير ${esc(cfg.footerDeveloper)} · ${esc(cfg.footerPhone)} ${esc(cfg.footerCopyright)}</div>"""
        )
        return ensureRuntimeScriptsLinked(html, includeExtraCss = true)
    }

    private fun patchPricesHtml(raw: String, cfg: HotspotPortalConfig): String {
        var html = raw
        html = html.replaceRegexLiteral(Regex("""<title>[^<]*</title>""", RegexOption.IGNORE_CASE), "<title>الباقات والأسعار | ${esc(cfg.networkName)}</title>")
        html = replaceBalancedElement(
            html,
            """<div class="phone-chip">""",
            "div",
            """<div class="phone-chip"><span>☎</span> ${esc(cfg.secondaryPhone.ifBlank { cfg.phoneChip })}</div>"""
        )
        val rows = cfg.pricePackages.joinToString("") { p ->
            """<tr><td><span class="valid-icon">▦</span>${esc(p.validity)}</td><td>${esc(p.dataQuota)}</td><td>${esc(p.timeLimit)}</td><td>${esc(p.priceLabel)}　◆</td></tr>"""
        }
        html = replaceBetweenMarkers(html, "<tbody>", "</tbody>", "<tbody>$rows</tbody>")
        html = replaceBalancedElement(
            html,
            """<div class="footer-text">""",
            "div",
            """<div class="footer-text">برمجة وتطوير ${esc(cfg.footerDeveloper)} · ${esc(cfg.footerPhone)} ${esc(cfg.footerCopyright)}</div>"""
        )
        return ensureRuntimeScriptsLinked(html, includeExtraCss = true)
    }

    private fun patchServicesHtml(raw: String, cfg: HotspotPortalConfig): String {
        var html = raw
        html = html.replaceRegexLiteral(Regex("""<title>[^<]*</title>""", RegexOption.IGNORE_CASE), "<title>خدمات جديدة | ${esc(cfg.networkName)}</title>")
        html = replaceBalancedElement(
            html,
            """<div class="phone-chip">""",
            "div",
            """<div class="phone-chip">☎ ${esc(cfg.secondaryPhone.ifBlank { cfg.phoneChip })}</div>"""
        )
        val styleClasses = listOf("jeeb", "jawali", "flosk", "eazy")
        val buttons = cfg.wallets.filter { it.enabled }.mapIndexed { idx, w ->
            val cls = styleClasses[idx % styleClasses.size]
            val safeName = w.name.replace("\\", "\\\\").replace("'", "\\'")
            val safeInst = w.instructions.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
            """<button class="wallet-service $cls" onclick="showWallet('$safeName','$safeInst')"><img class="wallet-logo-img" src="${esc(w.imageRelPath)}" alt="شعار ${esc(w.name)}"><b>محفظة ${esc(w.name)}</b><small>${esc(w.badgeText)}</small></button>"""
        }.joinToString("\n")
        html = replaceBalancedElement(
            html,
            """<div class="wallet-service-grid">""",
            "div",
            """<div class="wallet-service-grid">$buttons</div>"""
        )
        html = replaceBalancedElement(
            html,
            """<div class="footer-text">""",
            "div",
            """<div class="footer-text">${esc(cfg.networkName)} · برمجة وتطوير ${esc(cfg.footerDeveloper)} · ${esc(cfg.footerPhone)}</div>"""
        )
        return ensureRuntimeScriptsLinked(html, includeExtraCss = true)
    }

    private fun patchInfoHtml(raw: String, fileName: String, cfg: HotspotPortalConfig): String {
        var html = raw
        val waClean = cfg.whatsappNumber.filter { it.isDigit() }
        html = html.replace("شبكة الأمير نت", esc(cfg.networkName))
            .replace("شبكة شبك الأمير نن", esc(cfg.networkName))
            .replace("شبك الأمير نن", esc(cfg.networkName))
            .replace("774105383", esc(cfg.phoneChip))
            .replace("777690876", esc(cfg.secondaryPhone.ifBlank { cfg.phoneChip }))
            .replace("778215553", esc(cfg.footerPhone))
            .replace("عبدالحميد داوؤد", esc(cfg.footerDeveloper))
        if (waClean.isNotBlank()) {
            html = html.replaceRegexLiteral(Regex("""https://wa\.me/\d+"""), "https://wa.me/$waClean")
        }
        if (fileName == "app.html" && cfg.appDownloadUrl.isNotBlank()) {
            html = html.replace(
                Regex("""<a class="primary-link" href="#" onclick="alert\([^)]*\);return false">([^<]*)</a>""")
            ) { m ->
                """<a class="primary-link" href="${esc(cfg.appDownloadUrl)}" target="_blank">${m.groupValues[1]}</a>"""
            }
        }
        return ensureRuntimeScriptsLinked(html, includeExtraCss = true)
    }

    fun ensureRuntimeScriptsLinked(html: String, includeExtraCss: Boolean): String {
        var out = html
        out = replaceBetweenMarkers(out, "<!-- ABOTALAL_PORTAL_CSS -->", "<!-- /ABOTALAL_PORTAL_CSS -->", "")
        out = replaceBetweenMarkers(out, "<!-- ABOTALAL_PORTAL_JS -->", "<!-- /ABOTALAL_PORTAL_JS -->", "")

        if (includeExtraCss) {
            val cssLink = """<!-- ABOTALAL_PORTAL_CSS --><link rel="stylesheet" href="portal_extra.css"><!-- /ABOTALAL_PORTAL_CSS -->"""
            out = if (out.contains("</head>", ignoreCase = true)) {
                val idx = out.lastIndexOf("</head>", ignoreCase = true)
                out.substring(0, idx) + "\n$cssLink\n" + out.substring(idx)
            } else "$cssLink\n$out"
        }

        val jsTag = """<!-- ABOTALAL_PORTAL_JS --><script src="portal_runtime.js"></script><!-- /ABOTALAL_PORTAL_JS -->"""
        out = if (out.contains("</body>", ignoreCase = true)) {
            val idx = out.lastIndexOf("</body>", ignoreCase = true)
            out.substring(0, idx) + "\n$jsTag\n" + out.substring(idx)
        } else "$out\n$jsTag"
        return out.trim()
    }

    private fun esc(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}

