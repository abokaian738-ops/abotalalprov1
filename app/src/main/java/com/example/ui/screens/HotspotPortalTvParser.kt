package com.example.ui.screens

import org.json.JSONArray
import java.net.URI

object HotspotPortalTvParser {

    fun parseFromHtml(html: String): PortalLiveTvConfig {
        if (html.isBlank()) return PortalLiveTvConfig()

        val theme = Regex("""data-template="([^"]+)"""").find(html)?.groupValues?.get(1) ?: "modern_grid"
        val title = Regex("""<title>(.*?)</title>""", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.get(1)?.trim() ?: "الأمير نت | البث المباشر"
        val brand = Regex("""<div class="logo">(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.get(1)?.trim() ?: "الأمير نت"
        val scheduleUrl = Regex("""<a href="([^"]+)" class="custom-action-btn schedule-btn-action"""").find(html)?.groupValues?.get(1)
            ?: "https://ebengaza1.kesug.com"
        val arixUrl = Regex("""<a href="([^"]+)" target="_blank" class="download-player-card"""").find(html)?.groupValues?.get(1)
            ?: "https://play.google.com/store/apps/details?id=com.arix.player"
        val arixTitle = Regex("""<div class="player-card-title">(.*?)</div>""").find(html)?.groupValues?.get(1)?.trim()
            ?: "تحميل المشغل المعتمد (ARIX Player)"
        val arixDesc = Regex("""<div class="player-card-desc">(.*?)</div>""").find(html)?.groupValues?.get(1)?.trim()
            ?: "لتشغيل روابط وسيرفرات البث الرياضي بثبات وبدون تقطيع"
        val footerRights = Regex("""<p class="rights-text">(.*?)</p>""").find(html)?.groupValues?.get(1)?.trim()
            ?: "جميع الحقوق محفوظة لشبكة الأمير نت © 2026"

        val noticesRaw = Regex("""const\s+notices\s*=\s*(\[[^\]]*\])""").find(html)?.groupValues?.get(1)
        val notices = if (noticesRaw != null) {
            runCatching {
                val arr = JSONArray(noticesRaw)
                (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
            }.getOrElse { emptyList() }
        } else emptyList()

        val channelsStartTag = """<section class="channels" id="channels">"""
        val secStart = html.indexOf(channelsStartTag)
        val channelsSection = if (secStart >= 0) {
            val contentStart = secStart + channelsStartTag.length
            val secEnd = html.indexOf("</section>", contentStart)
            if (secEnd > contentStart) html.substring(contentStart, secEnd) else ""
        } else ""

        // Reliable split by '<div class="channel"' without regex stack recursion
        val rawParts = channelsSection.split("""<div class="channel"""").drop(1)
        val parsedChannels = rawParts.mapIndexedNotNull { idx, raw ->
            val id = Regex("""data-id="([^"]+)"""").find(raw)?.groupValues?.get(1) ?: "ch_${idx + 1}"
            val category = Regex("""data-category="([^"]+)"""").find(raw)?.groupValues?.get(1) ?: "monoat"
            val name = Regex("""data-name="([^"]+)"""").find(raw)?.groupValues?.get(1)
                ?: Regex("""<div class="channel-name">(.*?)</div>""").find(raw)?.groupValues?.get(1)?.trim()
                ?: return@mapIndexedNotNull null
            val dataSrc = Regex("""data-src="([^"]+)"""").find(raw)?.groupValues?.get(1)
            val intentHref = Regex("""<a href="(intent://[^"]+)"""").find(raw)?.groupValues?.get(1)
                ?.replace("&amp;", "&")
            val streamUrl = dataSrc ?: intentHref ?: ""
            val logoUrl = Regex("""<img src="([^"]+)"""").find(raw)?.groupValues?.get(1) ?: "images/logo.png"
            val order = Regex("""data-all-order="(\d+)"""").find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: (idx + 1)

            PortalTvChannel(
                id = id,
                name = name,
                category = category,
                logoUrl = logoUrl,
                streamUrl = streamUrl,
                isExternalIntent = dataSrc == null && intentHref != null,
                order = order
            )
        }

        val defaultLogo = Regex("""<img src="([^"]+)" class="brand-logo-img"""").find(html)?.groupValues?.get(1)
            ?.let { if (it.startsWith("uploads/")) "images/logo.png" else it } ?: "images/logo.png"

        return PortalLiveTvConfig(
            pageTitle = title,
            headerBrandName = brand,
            headerLogoSrc = defaultLogo,
            scheduleUrl = scheduleUrl,
            arixUrl = arixUrl,
            arixTitle = arixTitle,
            arixDesc = arixDesc,
            themeTemplate = theme,
            defaultLightMode = html.contains("""<body class="light-mode""""),
            notices = notices.ifEmpty { PortalLiveTvConfig().notices },
            footerRights = footerRights,
            channels = parsedChannels
        )
    }

    private fun String.replaceRegexLiteral(regex: Regex, literal: String): String =
        replace(regex) { literal }

    private fun replaceBlockBetweenMarkers(
        source: String,
        startMarker: String,
        endMarker: String,
        replacement: String
    ): String {
        val startIdx = source.indexOf(startMarker)
        if (startIdx < 0) return source
        val endIdx = source.indexOf(endMarker, startIdx + startMarker.length)
        if (endIdx < 0) return source
        return buildString(source.length - (endIdx - startIdx) + replacement.length) {
            append(source, 0, startIdx)
            append(replacement)
            append(source, endIdx + endMarker.length, source.length)
        }
    }

    fun applyTvConfigToHtml(originalHtml: String, config: HotspotPortalConfig): String {
        val tv = config.liveTv
        var html = originalHtml

        html = html.replaceRegexLiteral(
            Regex("""<html\s+lang="ar"\s+dir="rtl"\s+data-template="[^"]*">"""),
            """<html lang="ar" dir="rtl" data-template="${escapeAttr(tv.themeTemplate)}">"""
        )
        html = html.replaceRegexLiteral(
            Regex("""<title>[^<]*</title>""", RegexOption.IGNORE_CASE),
            "<title>${escapeText(tv.pageTitle)}</title>"
        )
        html = html.replaceRegexLiteral(
            Regex("""<body(\s+class="[^"]*")?>"""),
            if (tv.defaultLightMode) """<body class="light-mode">""" else "<body>"
        )
        html = html.replaceRegexLiteral(
            Regex("""<img\s+src="[^"]*"\s+class="brand-logo-img"\s+alt="Logo"[^>]*>"""),
            """<img src="${escapeAttr(tv.headerLogoSrc.ifBlank { "images/logo.png" })}" class="brand-logo-img" alt="Logo" onerror="this.src='images/logo.png'">"""
        )
        html = html.replaceRegexLiteral(
            Regex("""<div class="logo">[\s\S]*?</div>"""),
            """<div class="logo">${escapeText(tv.headerBrandName)}</div>"""
        )
        html = html.replaceRegexLiteral(
            Regex("""<p class="poster-subtitle">[\s\S]*?</p>"""),
            """<p class="poster-subtitle">${escapeText(tv.headerBrandName)}</p>"""
        )
        html = html.replace(
            Regex("""<a href="[^"]*" class="custom-action-btn schedule-btn-action"([^>]*)>""")
        ) { m ->
            """<a href="${escapeAttr(tv.scheduleUrl)}" class="custom-action-btn schedule-btn-action"${m.groupValues[1]}>"""
        }
        html = html.replaceRegexLiteral(
            Regex("""<a href="[^"]*" target="_blank" class="download-player-card" id="arixPlayerCard">"""),
            """<a href="${escapeAttr(tv.arixUrl)}" target="_blank" class="download-player-card" id="arixPlayerCard">"""
        )
        html = html.replaceRegexLiteral(
            Regex("""<div class="player-card-title">[\s\S]*?</div>"""),
            """<div class="player-card-title">${escapeText(tv.arixTitle)}</div>"""
        )
        html = html.replaceRegexLiteral(
            Regex("""<div class="player-card-desc">[\s\S]*?</div>"""),
            """<div class="player-card-desc">${escapeText(tv.arixDesc)}</div>"""
        )

        // Update slider section cleanly via index markers
        val activeSlides = tv.slides.filter { it.enabled && it.imageUrl.isNotBlank() }
        val sliderMarkup = if (activeSlides.isNotEmpty()) {
            val slidesHtml = activeSlides.mapIndexed { idx, s ->
                val activeCls = if (idx == 0) " active-slide" else ""
                val innerImg = """<img src="${escapeAttr(s.imageUrl)}" alt="${escapeAttr(s.caption.ifBlank { "عرض" })}">"""
                val wrapped = if (s.linkUrl.isNotBlank()) """<a href="${escapeAttr(s.linkUrl)}" target="_blank">$innerImg</a>""" else innerImg
                """<div class="pro-slider-slide$activeCls">$wrapped</div>"""
            }.joinToString("")
            """<!-- PRO_SLIDER_START --><div class="pro-slider-container"><div class="pro-slider-track-wrap">$slidesHtml</div></div><!-- PRO_SLIDER_END -->"""
        } else ""
        html = replaceBlockBetweenMarkers(html, "<!-- PRO_SLIDER_START -->", "<!-- PRO_SLIDER_END -->", "")
        if (sliderMarkup.isNotEmpty()) {
            html = html.replace("<!-- شريط تصنيفات القنوات -->", "$sliderMarkup\n<!-- شريط تصنيفات القنوات -->")
        }

        // Rebuild channels block safely without large regex DOT_MATCHES_ALL backtracking
        if (tv.channels.isNotEmpty()) {
            val catCounters = mutableMapOf<String, Int>()
            val channelHtml = tv.channels.sortedBy { it.order }.mapIndexed { idx, ch ->
                val allOrd = idx + 1
                val catOrd = (catCounters[ch.category] ?: 0) + 1
                catCounters[ch.category] = catOrd
                val safeName = escapeAttr(ch.name)
                val safeLogo = escapeAttr(ch.logoUrl.ifBlank { "images/logo.png" })
                val safeNameJs = ch.name.replace("\\", "\\\\").replace("'", "\\'")
                val safeIdJs = ch.id.replace("\\", "\\\\").replace("'", "\\'")
                if (ch.isExternalIntent || ch.streamUrl.startsWith("intent://", ignoreCase = true)) {
                    val safeHref = escapeAttr(ch.streamUrl)
                    """
                    <div class="channel" data-id="${escapeAttr(ch.id)}" data-category="${escapeAttr(ch.category)}" data-name="$safeName" data-all-order="$allOrd" data-cat-order="$catOrd" style="order: $allOrd;">
                      <div class="fav-star-btn" onclick="requestToggleFavorite('$safeIdJs', '$safeNameJs', event)">★</div>
                      <a href="$safeHref" target="_blank" onclick="updateCurrentChannelName('$safeNameJs')" style="text-decoration:none; color:inherit; display:flex; flex-direction:column; align-items:center; width:100%;">
                        <img src="$safeLogo" alt="$safeName" onerror="this.src='images/logo.png'">
                        <div class="channel-name">${escapeText(ch.name)}</div>
                        <div class="needs-player-badge">مشغل خارجي</div>
                      </a>
                    </div>
                    """.trimIndent()
                } else {
                    """
                    <div class="channel" data-id="${escapeAttr(ch.id)}" data-category="${escapeAttr(ch.category)}" data-name="$safeName" data-src="${escapeAttr(ch.streamUrl)}" data-all-order="$allOrd" data-cat-order="$catOrd" style="order: $allOrd;">
                      <div class="fav-star-btn" onclick="requestToggleFavorite('$safeIdJs', '$safeNameJs', event)">★</div>
                      <img src="$safeLogo" alt="$safeName" onerror="this.src='images/logo.png'">
                      <div class="channel-name">${escapeText(ch.name)}</div>
                    </div>
                    """.trimIndent()
                }
            }.joinToString("\n")

            html = replaceBlockBetweenMarkers(
                html,
                """<section class="channels" id="channels">""",
                "</section>",
                "<section class=\"channels\" id=\"channels\">\n$channelHtml\n</section>"
            )
        }

        // Update notices array & video ad config safely
        val noticesJson = JSONArray(tv.notices.ifEmpty { listOf("أهلاً بكم في خدمة البث المباشر") }).toString()
        html = html.replaceRegexLiteral(
            Regex("""const\s+notices\s*=\s*\[[^\]]*\];"""),
            "const notices = $noticesJson;"
        )
        if (tv.notices.isNotEmpty()) {
            html = html.replaceRegexLiteral(
                Regex("""<p class="admin-message-content" id="adminNoticeText">[^<]*</p>"""),
                """<p class="admin-message-content" id="adminNoticeText">${escapeText(tv.notices.first())}</p>"""
            )
        }
        val safeAdUrl = tv.adVideoUrl.replace("\\", "\\\\").replace("\"", "\\\"")
        html = html.replaceRegexLiteral(
            Regex("""const\s+adVideoUrl\s*=\s*"[^"]*";"""),
            "const adVideoUrl = \"$safeAdUrl\";"
        )
        html = html.replaceRegexLiteral(
            Regex("""const\s+adIntervalMinutes\s*=\s*\d+;"""),
            "const adIntervalMinutes = ${tv.adIntervalMinutes.coerceAtLeast(0)};"
        )

        // Footer & Floating dock contacts safely without regex backtracking
        val waClean = config.whatsappNumber.filter { it.isDigit() }
        val phClean = config.phoneChip.filter { it.isDigit() }.ifBlank { config.footerPhone.filter { it.isDigit() } }
        val footerDockHtml = """
            <footer class="custom-footer">
              <p class="rights-text">${escapeText(tv.footerRights)}</p>
            </footer>

            <div class="floating-bottom-dock">
              <div class="network-badge-strip">
                برمجة وتطوير ${escapeText(config.footerDeveloper)} <strong>${escapeText(config.footerPhone)}</strong>
              </div>
              <div class="floating-contact-bar">
                ${if (waClean.isNotBlank()) """<a href="https://wa.me/$waClean" target="_blank" class="contact-btn btn-wa">واتساب</a>""" else ""}
                ${if (config.telegramUrl.isNotBlank()) """<a href="${escapeAttr(config.telegramUrl)}" target="_blank" class="contact-btn btn-tg">تلغرام</a>""" else ""}
                ${if (phClean.isNotBlank()) """<a href="tel:+967$phClean" class="contact-btn btn-ph">اتصال</a>""" else ""}
              </div>
            </div>
        """.trimIndent()
        val footerStart = html.indexOf("""<footer class="custom-footer">""")
        if (footerStart >= 0) {
            val dockStart = html.indexOf("""<div class="floating-bottom-dock">""", footerStart)
            if (dockStart >= 0) {
                val barStart = html.indexOf("""<div class="floating-contact-bar">""", dockStart)
                if (barStart >= 0) {
                    val firstClose = html.indexOf("</div>", barStart)
                    val secondClose = if (firstClose >= 0) html.indexOf("</div>", firstClose + 6) else -1
                    if (secondClose >= 0) {
                        html = html.substring(0, footerStart) + footerDockHtml + html.substring(secondClose + 6)
                    }
                }
            }
        }

        // Remove cloudflare telemetry script if present
        html = html.replaceRegexLiteral(Regex("""<script[^>]*cloudflareinsights\.com[^>]*></script>\s*"""), "")

        return html
    }

    fun extractStreamHostsForWalledGarden(tvConfig: PortalLiveTvConfig): List<String> {
        val hosts = linkedSetOf(
            "cdn.jsdelivr.net",
            "fonts.googleapis.com",
            "fonts.gstatic.com",
            "rashednet1.wordpress.com"
        )
        val candidateUrls = buildList {
            tvConfig.channels.forEach { if (!it.isExternalIntent) add(it.streamUrl); add(it.logoUrl) }
            tvConfig.slides.forEach { if (it.enabled) add(it.imageUrl) }
            if (tvConfig.scheduleUrl.isNotBlank()) add(tvConfig.scheduleUrl)
            if (tvConfig.adVideoUrl.isNotBlank()) add(tvConfig.adVideoUrl)
        }
        candidateUrls.forEach { raw ->
            if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
                runCatching { URI(raw).host?.lowercase()?.trim() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { hosts.add(it) }
            }
        }
        return hosts.toList()
    }

    private fun escapeAttr(s: String): String = s
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun escapeText(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
