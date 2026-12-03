package com.example.ui.screens

import org.json.JSONArray
import org.json.JSONObject

data class PortalWalletItem(
    val id: String,
    val name: String,
    val imageRelPath: String,
    val instructions: String,
    val badgeText: String = "اضغط لعرض التعليمات",
    val enabled: Boolean = true
)

data class PortalPriceItem(
    val id: String,
    val validity: String,
    val dataQuota: String,
    val timeLimit: String,
    val priceLabel: String
)

data class PortalQuickLink(
    val id: String,
    val label: String,
    val href: String,
    val glyph: String,
    val enabled: Boolean = true
)

data class PortalSpeedTier(
    val key: String,
    val label: String,
    val upLimit: String,
    val downLimit: String,
    val isGaming: Boolean = false,
    val enabled: Boolean = true
)

data class PortalErrorRule(
    val id: String,
    val title: String,
    val badge: String,
    val pattern: String,
    val arabicMessage: String,
    val enabled: Boolean = true
)

data class PortalErrorPopupConfig(
    val popupEnabled: Boolean = true,
    val showInlineBox: Boolean = true,
    val popupTitle: String = "تعذر تسجيل الدخول بالكرت",
    val popupSubtitle: String = "تفاصيل الحالة من نظام المصادقة والراوتر",
    val fallbackMessage: String = "تعذر تسجيل الدخول. يرجى التأكد من صحة رقم الكرت أو مراجعة إدارة الشبكة.",
    val showSupportCta: Boolean = true,
    val rules: List<PortalErrorRule> = HotspotPortalDefaults.defaultErrorRules()
)

data class PortalCustomModal(
    val id: String,
    val enabled: Boolean = true,
    val badge: String = "تنبيه خاص",
    val title: String = "عرض جديد من الشبكة",
    val body: String = "تم تفعيل سرعات جديدة وعروض مميزة لمشتركي الشبكة.",
    val ctaText: String = "حسناً، متابعة",
    val ctaUrl: String = "",
    val accentHex: String = "#174bb7",
    val delaySeconds: Int = 1,
    val closable: Boolean = true,
    val targetPages: List<String> = listOf("login.html")
)

data class PortalDirectNotification(
    val id: String,
    val enabled: Boolean = true,
    val title: String = "إشعار من إدارة الشبكة",
    val message: String = "",
    val badge: String = "تنبيه مباشر",
    val style: String = "toast", // "toast" | "banner" | "popup"
    val targetPages: List<String> = listOf("login.html", "status.html", "ABOTALALTV4.html"),
    val createdAt: Long = System.currentTimeMillis()
)

data class PortalAdItem(
    val id: String,
    val enabled: Boolean = true,
    val title: String = "إعلان مميز",
    val subtitle: String = "اشترك الآن واستمتع بأفضل سرعة وثبات",
    val imageRelPath: String = "",
    val ctaText: String = "اعرف المزيد",
    val ctaUrl: String = "prices.html",
    val placement: String = "middle", // "top" | "middle" | "bottom"
    val targetPages: List<String> = listOf("login.html", "status.html")
)

data class PortalMaintenanceConfig(
    val enabled: Boolean = false,
    val title: String = "الشبكة في وضع الصيانة والتطوير",
    val subtitle: String = "نقوم حالياً بتحديث السيرفرات لتحسين جودة الإنترنت وسرعة التصفح.",
    val etaText: String = "ستعود الخدمة للعمل بشكل طبيعي خلال وقت قصير",
    val allowLiveTv: Boolean = true,
    val allowWhatsapp: Boolean = true,
    val targetPages: List<String> = listOf("login.html", "prices.html", "services.html")
)

data class PortalTvChannel(
    val id: String,
    val name: String,
    val category: String, // sport, news, kids, monoat, islam
    val logoUrl: String,
    val streamUrl: String,
    val isExternalIntent: Boolean = false,
    val order: Int = 1
)

data class PortalTvSlide(
    val id: String,
    val imageUrl: String,
    val linkUrl: String = "",
    val caption: String = "",
    val enabled: Boolean = true
)

data class PortalLiveTvConfig(
    val pageTitle: String = "الأمير نت | البث المباشر",
    val headerBrandName: String = "الأمير نت",
    val headerLogoSrc: String = "images/logo.png",
    val scheduleUrl: String = "https://ebengaza1.kesug.com",
    val arixUrl: String = "https://play.google.com/store/apps/details?id=com.arix.player",
    val arixTitle: String = "تحميل المشغل المعتمد (ARIX Player)",
    val arixDesc: String = "لتشغيل روابط وسيرفرات البث الرياضي بثبات وبدون تقطيع",
    val themeTemplate: String = "modern_grid", // "modern_grid" | "sport_dark"
    val defaultLightMode: Boolean = false,
    val freeLiveTvEnabled: Boolean = false,
    val notices: List<String> = listOf(
        "أهلاً بكم في خدمة البث المباشر الخاصة بشبكتنا",
        "تم ترقية السيرفرات لضمان بث سريع وبدون تقطيع",
        "شبكة الأمير نت"
    ),
    val slides: List<PortalTvSlide> = emptyList(),
    val adVideoUrl: String = "",
    val adIntervalMinutes: Int = 0,
    val footerRights: String = "جميع الحقوق محفوظة لشبكة الأمير نت © 2026",
    val channels: List<PortalTvChannel> = emptyList()
)

data class PortalChatReplyItem(
    val id: String,
    val senderName: String = "الإدارة",
    val targetCard: String = "", // blank = visible to all / general notice
    val message: String,
    val timestampLabel: String = "الآن"
)

data class PortalChatConfig(
    val enabled: Boolean = true,
    val buttonLabel: String = "مراسلة الإدارة",
    val welcomeMessage: String = "مرحباً بك! اكتب استفسارك أو رقم الكرت وسيرد عليك الدعم الفني فوراً.",
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val webhookUrl: String = "",
    val accentHex: String = "#174bb7",
    val targetPages: List<String> = listOf("login.html", "status.html", "prices.html", "contact.html", "ABOTALALTV4.html"),
    val adminReplies: List<PortalChatReplyItem> = emptyList()
)

data class HotspotPortalConfig(
    val networkName: String = "شبكة الأمير نت",
    val loginTitle: String = "شبكة الأمير نت | تسجيل الدخول",
    val phoneChip: String = "774105383",
    val secondaryPhone: String = "777690876",
    val whatsappNumber: String = "967774105383",
    val telegramUrl: String = "https://t.me/kaian_tech",
    val appDownloadUrl: String = "",
    val showUrgentBadge: Boolean = true,
    val urgentBadgeText: String = "ترقبوا ❯❯",
    val showTicker: Boolean = true,
    val tickerBadgeText: String = "ا",
    val tickerText: String = "مرحباً بك في شبكة الأمير نت.. حيث السرعة والتصفح والاستقرار　✦　خدمة إرسال الكروت متاحة عبر المحافظ الإلكترونية　✦　اختر سرعتك قبل تسجيل الدخول　✦　أهلاً بكم في شبكة الأمير نت",
    val primaryHex: String = "#174bb7",
    val secondaryHex: String = "#2868e8",
    val accentHex: String = "#e21c2a",
    val inkHex: String = "#152d5c",
    val paperHex: String = "#f7f9ff",
    val logoMode: String = "bundle", // "bundle" | "app_logo" | "custom"
    val showWalletsCard: Boolean = true,
    val walletSectionTitle: String = "خدمة إرسال كرت",
    val walletSectionSubtitle: String = "يمكنكم إرسال مبلغ الكرت إلى حساباتنا لدى المحافظ الإلكترونية",
    val walletNoticeStrip: String = "عند إرسال المبلغ سيصلكم رمز الكرت بشكل تلقائي وبدون انتظار",
    val walletNumber: String = "774105383",
    val walletModalEnabled: Boolean = true,
    val walletModalWarning: String = "تنبيه مهم: تأكد من اسم المستفيد والرقم والمبلغ قبل التحويل واحتفظ بإيصال العملية.",
    val showSpeedCard: Boolean = true,
    val speedSectionTitle: String = "نظام اختيار السرعات",
    val speedSectionSubtitle: String = "اختر سرعتك",
    val playToggleEnabled: Boolean = true,
    val playToggleLabelOff: String = "إيقاف تحديثات متجر بلاي",
    val playToggleLabelOn: String = "تشغيل تحديثات متجر بلاي",
    val playDomains: List<String> = listOf("play-fe.googleapis.com", "play-lh.googleusercontent.com"),
    val loginLabelText: String = "ادخل اسم المستخدم",
    val loginPlaceholder: String = "اسم المستخدم",
    val loginButtonText: String = "تسجيل الدخول",
    val footerDeveloper: String = "عبدالحميد داوؤد",
    val footerPhone: String = "778215553",
    val footerCopyright: String = "© 2026",
    // Welcome modal
    val welcomeModalEnabled: Boolean = true,
    val welcomeLiveText: String = "شبكة الأمير نت ترحب بكم",
    val welcomeGreeting: String = "أهلاً وسهلاً بكم",
    val welcomeTitle: String = "عميلنا الكريم، نورت شبكتنا",
    val welcomeIntro: String = "نسعد دائماً بخدمتكم، ونتمنى لكم تجربة اتصال مستقرة وممتعة.",
    val welcomeNoteHeading: String = "تنويه مهم من إدارة الشبكة",
    val welcomeNoteBody1: String = "عملاءنا الكرام، نعتذر لكم عن أي انقطاعات أو ضعف قد تلاحظونه في جودة خدمة الإنترنت، ونعمل باستمرار على متابعة الخدمة وتحسينها.",
    val welcomeNoteBody2: String = "نبذل كل ما في وسعنا لتقديم أفضل تجربة اتصال مستقرة وممتعة لكم.",
    val welcomeThanksText: String = "شاكرين لكم حسن تفهمكم وثقتكم، ودمتم بخير وأمان.",
    val welcomeCountdownSeconds: Int = 10,
    val welcomeShowDateBoxes: Boolean = true,
    val welcomeModalPages: List<String> = listOf("login.html"),
    // Collections & Sub-configs
    val wallets: List<PortalWalletItem> = HotspotPortalDefaults.defaultWallets(),
    val pricePackages: List<PortalPriceItem> = HotspotPortalDefaults.defaultPrices(),
    val quickLinks: List<PortalQuickLink> = HotspotPortalDefaults.defaultQuickLinks(),
    val speedTiers: List<PortalSpeedTier> = HotspotPortalDefaults.defaultSpeedTiers(),
    val errorPopup: PortalErrorPopupConfig = PortalErrorPopupConfig(),
    val customModals: List<PortalCustomModal> = emptyList(),
    val directNotifications: List<PortalDirectNotification> = emptyList(),
    val promoAds: List<PortalAdItem> = emptyList(),
    val maintenance: PortalMaintenanceConfig = PortalMaintenanceConfig(),
    val liveTv: PortalLiveTvConfig = PortalLiveTvConfig(),
    val chat: PortalChatConfig = PortalChatConfig()
)

object HotspotPortalDefaults {
    val ALL_PORTAL_PAGES = listOf(
        "login.html",
        "status.html",
        "error.html",
        "prices.html",
        "services.html",
        "points.html",
        "contact.html",
        "app.html",
        "quran.html",
        "alogin.html",
        "logout.html",
        "ABOTALALTV4.html"
    )

    fun defaultWallets(): List<PortalWalletItem> = listOf(
        PortalWalletItem(
            id = "eazy",
            name = "إيزي",
            imageRelPath = "images/wallets/eazy.jpg",
            instructions = "افتح تطبيق إيزي، ثم اختر خدمة الدفع أو التحويل المتاحة. استخدم بيانات المستفيد المعتمدة من إدارة الشبكة، وحدد قيمة الكرت. راجع اسم المستفيد والمبلغ قبل التأكيد واحتفظ بإيصال العملية."
        ),
        PortalWalletItem(
            id = "jawali",
            name = "جوالي",
            imageRelPath = "images/wallets/jawali.jpg",
            instructions = "افتح تطبيق جوالي واختر خدمة الدفع أو شراء الخدمات، ثم أدخل كود الشبكة 512 إذا طُلب منك. حدد قيمة الكرت واتبع تعليمات التطبيق حتى تأكيد العملية، واحتفظ برقم العملية أو الإيصال.",
            badgeText = "كود الشبكة: 512"
        ),
        PortalWalletItem(
            id = "jeeb",
            name = "جيب",
            imageRelPath = "images/wallets/jeeb.jpg",
            instructions = "افتح تطبيق جيب واختر خدمة التحويل أو الدفع المتاحة. أدخل بيانات المستفيد التي تؤكدها إدارة الشبكة، وحدد قيمة الكرت. تأكد من صحة البيانات قبل التأكيد واحتفظ بإيصال العملية للمتابعة."
        ),
        PortalWalletItem(
            id = "floosak",
            name = "فلوسك",
            imageRelPath = "images/wallets/floosak.jpg",
            instructions = "افتح تطبيق فلوسك وابحث عن خدمة الدفع أو التحويل المناسبة. استخدم بيانات المستفيد التي تعتمدها إدارة الشبكة، وحدد قيمة الكرت. راجع التفاصيل قبل الإرسال واحتفظ بالإيصال أو رقم العملية."
        )
    )

    fun defaultPrices(): List<PortalPriceItem> = listOf(
        PortalPriceItem("p1", "7 أيام", "800 ميجا", "8 ساعات", "200 ريال"),
        PortalPriceItem("p2", "15 يوم", "1000 ميجا", "12 ساعة", "250 ريال"),
        PortalPriceItem("p3", "30 يوم", "2 جيجا", "مفتوح", "500 ريال"),
        PortalPriceItem("p4", "30 يوم", "10 جيجا", "مفتوح", "3000 ريال")
    )

    fun defaultQuickLinks(): List<PortalQuickLink> = listOf(
        PortalQuickLink("prices", "الأسعار", "prices.html", "♧", true),
        PortalQuickLink("points", "نقاط البيع", "points.html", "▤", true),
        PortalQuickLink("services", "خدمات جديدة", "services.html", "NEW", true),
        PortalQuickLink("contact", "التواصل", "contact.html", "♧", true),
        PortalQuickLink("app", "تحميل التطبيق", "app.html", "↓", true),
        PortalQuickLink("quran", "القرآن الكريم مجاناً", "quran.html", "♧", true),
        PortalQuickLink("livetv", "البث المباشر", "ABOTALALTV4.html", "📺", false)
    )

    fun defaultSpeedTiers(): List<PortalSpeedTier> = listOf(
        PortalSpeedTier("default", "السرعة الافتراضية", "", "", isGaming = false, enabled = true),
        PortalSpeedTier("1M", "سرعة 1M", "512k", "1M", isGaming = false, enabled = true),
        PortalSpeedTier("2M", "سرعة 2M", "1M", "2M", isGaming = false, enabled = true),
        PortalSpeedTier("4M", "سرعة 4M", "2M", "4M", isGaming = false, enabled = true),
        PortalSpeedTier("8M", "سرعة 8M", "2M", "8M", isGaming = false, enabled = true),
        PortalSpeedTier("gaming", "سرعة الألعاب 10M", "5M", "10M", isGaming = true, enabled = true)
    )

    fun defaultErrorRules(): List<PortalErrorRule> = listOf(
        PortalErrorRule(
            id = "in_use",
            title = "الكرت مستخدم في جهاز آخر",
            badge = "جلسة نشطة",
            pattern = "already logged in|no more sessions|simultaneous session|session limit|in use|active session",
            arabicMessage = "هذا الكرت مستخدم حالياً على جهاز آخر أو وصل إلى الحد المسموح للأجهزة المتصلة في نفس الوقت."
        ),
        PortalErrorRule(
            id = "expired",
            title = "انتهت صلاحية الكرت",
            badge = "منتهي الصلاحية",
            pattern = "expired|expiration|validity|valid until|past.*valid|not valid any more|out of validity",
            arabicMessage = "انتهت مدة صلاحية هذا الكرت. يرجى شراء كرت جديد أو مراجعة إدارة الشبكة للتجديد."
        ),
        PortalErrorRule(
            id = "uptime_limit",
            title = "انتهى الوقت المخصص للكرت",
            badge = "نفاد الوقت",
            pattern = "uptime limit|time limit|user has reached.*time|uptime.*reached|no time left",
            arabicMessage = "انتهى رصيد الساعات / الوقت المخصص لهذا الكرت بالكامل."
        ),
        PortalErrorRule(
            id = "quota_limit",
            title = "نفد رصيد البيانات (الجيجابايت)",
            badge = "نفاد الرصيد",
            pattern = "traffic limit|download limit|upload limit|bytes limit|transfer limit|data limit|quota",
            arabicMessage = "تم استهلاك كامل رصيد البيانات (الميجا/الجيجا) المخصص لهذا الكرت."
        ),
        PortalErrorRule(
            id = "disabled",
            title = "الكرت موقوف من الإدارة",
            badge = "موقوف",
            pattern = "disabled|blocked|suspended|not allowed to log in|account.*locked",
            arabicMessage = "هذا الكرت موقوف حالياً من قِبل إدارة الشبكة. يرجى التواصل مع الدعم الفني."
        ),
        PortalErrorRule(
            id = "mac_bound",
            title = "مقيد بجهاز آخر",
            badge = "تقييد MAC",
            pattern = "mac.*already|different mac|mac binding|calling-station",
            arabicMessage = "هذا الكرت مقيد بعنوان جهاز آخر ولا يمكن استخدامه على هذا الجهاز."
        ),
        PortalErrorRule(
            id = "radius_down",
            title = "خادم اليوزرمانجر لا يستجيب",
            badge = "خطأ خادم",
            pattern = "radius.*not responding|radius.*timeout|could not.*radius",
            arabicMessage = "خادم المصادقة (User Manager / RADIUS) لا يستجيب حالياً. يرجى المحاولة بعد لحظات."
        ),
        PortalErrorRule(
            id = "invalid_creds",
            title = "بيانات الكرت غير صحيحة أو غير موجود",
            badge = "غير موجود",
            pattern = "invalid username or password|invalid user name or password|invalid credentials|user not found|chap|pap|login method",
            arabicMessage = "رقم الكرت غير صحيح أو غير موجود في النظام (أو انتهت صلاحيته في اليوزرمانجر). تأكد من الرقم ثم أعد المحاولة."
        )
    )
}

object HotspotPortalJson {
    fun toJson(cfg: HotspotPortalConfig): JSONObject = JSONObject().apply {
        put("networkName", cfg.networkName)
        put("loginTitle", cfg.loginTitle)
        put("phoneChip", cfg.phoneChip)
        put("secondaryPhone", cfg.secondaryPhone)
        put("whatsappNumber", cfg.whatsappNumber)
        put("telegramUrl", cfg.telegramUrl)
        put("appDownloadUrl", cfg.appDownloadUrl)
        put("showUrgentBadge", cfg.showUrgentBadge)
        put("urgentBadgeText", cfg.urgentBadgeText)
        put("showTicker", cfg.showTicker)
        put("tickerBadgeText", cfg.tickerBadgeText)
        put("tickerText", cfg.tickerText)
        put("primaryHex", cfg.primaryHex)
        put("secondaryHex", cfg.secondaryHex)
        put("accentHex", cfg.accentHex)
        put("inkHex", cfg.inkHex)
        put("paperHex", cfg.paperHex)
        put("logoMode", cfg.logoMode)
        put("showWalletsCard", cfg.showWalletsCard)
        put("walletSectionTitle", cfg.walletSectionTitle)
        put("walletSectionSubtitle", cfg.walletSectionSubtitle)
        put("walletNoticeStrip", cfg.walletNoticeStrip)
        put("walletNumber", cfg.walletNumber)
        put("walletModalEnabled", cfg.walletModalEnabled)
        put("walletModalWarning", cfg.walletModalWarning)
        put("showSpeedCard", cfg.showSpeedCard)
        put("speedSectionTitle", cfg.speedSectionTitle)
        put("speedSectionSubtitle", cfg.speedSectionSubtitle)
        put("playToggleEnabled", cfg.playToggleEnabled)
        put("playToggleLabelOff", cfg.playToggleLabelOff)
        put("playToggleLabelOn", cfg.playToggleLabelOn)
        put("playDomains", JSONArray(cfg.playDomains))
        put("loginLabelText", cfg.loginLabelText)
        put("loginPlaceholder", cfg.loginPlaceholder)
        put("loginButtonText", cfg.loginButtonText)
        put("footerDeveloper", cfg.footerDeveloper)
        put("footerPhone", cfg.footerPhone)
        put("footerCopyright", cfg.footerCopyright)
        put("welcomeModalEnabled", cfg.welcomeModalEnabled)
        put("welcomeLiveText", cfg.welcomeLiveText)
        put("welcomeGreeting", cfg.welcomeGreeting)
        put("welcomeTitle", cfg.welcomeTitle)
        put("welcomeIntro", cfg.welcomeIntro)
        put("welcomeNoteHeading", cfg.welcomeNoteHeading)
        put("welcomeNoteBody1", cfg.welcomeNoteBody1)
        put("welcomeNoteBody2", cfg.welcomeNoteBody2)
        put("welcomeThanksText", cfg.welcomeThanksText)
        put("welcomeCountdownSeconds", cfg.welcomeCountdownSeconds)
        put("welcomeShowDateBoxes", cfg.welcomeShowDateBoxes)
        put("welcomeModalPages", JSONArray(cfg.welcomeModalPages))

        put("wallets", JSONArray().apply {
            cfg.wallets.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id); put("name", w.name); put("imageRelPath", w.imageRelPath)
                    put("instructions", w.instructions); put("badgeText", w.badgeText); put("enabled", w.enabled)
                })
            }
        })
        put("pricePackages", JSONArray().apply {
            cfg.pricePackages.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("validity", p.validity); put("dataQuota", p.dataQuota)
                    put("timeLimit", p.timeLimit); put("priceLabel", p.priceLabel)
                })
            }
        })
        put("quickLinks", JSONArray().apply {
            cfg.quickLinks.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id); put("label", q.label); put("href", q.href)
                    put("glyph", q.glyph); put("enabled", q.enabled)
                })
            }
        })
        put("speedTiers", JSONArray().apply {
            cfg.speedTiers.forEach { s ->
                put(JSONObject().apply {
                    put("key", s.key); put("label", s.label); put("upLimit", s.upLimit)
                    put("downLimit", s.downLimit); put("isGaming", s.isGaming); put("enabled", s.enabled)
                })
            }
        })
        put("errorPopup", JSONObject().apply {
            put("popupEnabled", cfg.errorPopup.popupEnabled)
            put("showInlineBox", cfg.errorPopup.showInlineBox)
            put("popupTitle", cfg.errorPopup.popupTitle)
            put("popupSubtitle", cfg.errorPopup.popupSubtitle)
            put("fallbackMessage", cfg.errorPopup.fallbackMessage)
            put("showSupportCta", cfg.errorPopup.showSupportCta)
            put("rules", JSONArray().apply {
                cfg.errorPopup.rules.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id); put("title", r.title); put("badge", r.badge)
                        put("pattern", r.pattern); put("arabicMessage", r.arabicMessage); put("enabled", r.enabled)
                    })
                }
            })
        })
        put("customModals", JSONArray().apply {
            cfg.customModals.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("enabled", m.enabled); put("badge", m.badge)
                    put("title", m.title); put("body", m.body); put("ctaText", m.ctaText)
                    put("ctaUrl", m.ctaUrl); put("accentHex", m.accentHex); put("delaySeconds", m.delaySeconds)
                    put("closable", m.closable); put("targetPages", JSONArray(m.targetPages))
                })
            }
        })
        put("directNotifications", JSONArray().apply {
            cfg.directNotifications.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id); put("enabled", n.enabled); put("title", n.title)
                    put("message", n.message); put("badge", n.badge); put("style", n.style)
                    put("targetPages", JSONArray(n.targetPages)); put("createdAt", n.createdAt)
                })
            }
        })
        put("promoAds", JSONArray().apply {
            cfg.promoAds.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("enabled", a.enabled); put("title", a.title)
                    put("subtitle", a.subtitle); put("imageRelPath", a.imageRelPath)
                    put("ctaText", a.ctaText); put("ctaUrl", a.ctaUrl); put("placement", a.placement)
                    put("targetPages", JSONArray(a.targetPages))
                })
            }
        })
        put("maintenance", JSONObject().apply {
            put("enabled", cfg.maintenance.enabled)
            put("title", cfg.maintenance.title)
            put("subtitle", cfg.maintenance.subtitle)
            put("etaText", cfg.maintenance.etaText)
            put("allowLiveTv", cfg.maintenance.allowLiveTv)
            put("allowWhatsapp", cfg.maintenance.allowWhatsapp)
            put("targetPages", JSONArray(cfg.maintenance.targetPages))
        })
        put("liveTv", JSONObject().apply {
            put("pageTitle", cfg.liveTv.pageTitle)
            put("headerBrandName", cfg.liveTv.headerBrandName)
            put("headerLogoSrc", cfg.liveTv.headerLogoSrc)
            put("scheduleUrl", cfg.liveTv.scheduleUrl)
            put("arixUrl", cfg.liveTv.arixUrl)
            put("arixTitle", cfg.liveTv.arixTitle)
            put("arixDesc", cfg.liveTv.arixDesc)
            put("themeTemplate", cfg.liveTv.themeTemplate)
            put("defaultLightMode", cfg.liveTv.defaultLightMode)
            put("freeLiveTvEnabled", cfg.liveTv.freeLiveTvEnabled)
            put("notices", JSONArray(cfg.liveTv.notices))
            put("slides", JSONArray().apply {
                cfg.liveTv.slides.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("imageUrl", s.imageUrl); put("linkUrl", s.linkUrl)
                        put("caption", s.caption); put("enabled", s.enabled)
                    })
                }
            })
            put("adVideoUrl", cfg.liveTv.adVideoUrl)
            put("adIntervalMinutes", cfg.liveTv.adIntervalMinutes)
            put("footerRights", cfg.liveTv.footerRights)
            put("channels", JSONArray().apply {
                cfg.liveTv.channels.forEach { ch ->
                    put(JSONObject().apply {
                        put("id", ch.id); put("name", ch.name); put("category", ch.category)
                        put("logoUrl", ch.logoUrl); put("streamUrl", ch.streamUrl)
                        put("isExternalIntent", ch.isExternalIntent); put("order", ch.order)
                    })
                }
            })
        })
        put("chat", JSONObject().apply {
            put("enabled", cfg.chat.enabled)
            put("buttonLabel", cfg.chat.buttonLabel)
            put("welcomeMessage", cfg.chat.welcomeMessage)
            put("telegramBotToken", cfg.chat.telegramBotToken)
            put("telegramChatId", cfg.chat.telegramChatId)
            put("webhookUrl", cfg.chat.webhookUrl)
            put("accentHex", cfg.chat.accentHex)
            put("targetPages", JSONArray(cfg.chat.targetPages))
            put("adminReplies", JSONArray().apply {
                cfg.chat.adminReplies.forEach { rep ->
                    put(JSONObject().apply {
                        put("id", rep.id); put("senderName", rep.senderName)
                        put("targetCard", rep.targetCard); put("message", rep.message)
                        put("timestampLabel", rep.timestampLabel)
                    })
                }
            })
        })
    }

    fun fromJson(obj: JSONObject, fallbackTv: PortalLiveTvConfig = PortalLiveTvConfig()): HotspotPortalConfig {
        val def = HotspotPortalConfig(liveTv = fallbackTv)
        fun JSONArray?.toStringList(defList: List<String>): List<String> {
            if (this == null) return defList
            return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
        }
        val walletsArr = obj.optJSONArray("wallets")
        val wallets = if (walletsArr != null && walletsArr.length() > 0) {
            (0 until walletsArr.length()).map { i ->
                val w = walletsArr.getJSONObject(i)
                PortalWalletItem(
                    id = w.optString("id", "w_$i"),
                    name = w.optString("name", "محفظة"),
                    imageRelPath = w.optString("imageRelPath", "images/wallets/eazy.jpg"),
                    instructions = w.optString("instructions", ""),
                    badgeText = w.optString("badgeText", "اضغط لعرض التعليمات"),
                    enabled = w.optBoolean("enabled", true)
                )
            }
        } else def.wallets

        val pricesArr = obj.optJSONArray("pricePackages")
        val prices = if (pricesArr != null) {
            (0 until pricesArr.length()).map { i ->
                val p = pricesArr.getJSONObject(i)
                PortalPriceItem(
                    id = p.optString("id", "p_$i"),
                    validity = p.optString("validity", ""),
                    dataQuota = p.optString("dataQuota", ""),
                    timeLimit = p.optString("timeLimit", ""),
                    priceLabel = p.optString("priceLabel", "")
                )
            }
        } else def.pricePackages

        val linksArr = obj.optJSONArray("quickLinks")
        val links = if (linksArr != null && linksArr.length() > 0) {
            (0 until linksArr.length()).map { i ->
                val q = linksArr.getJSONObject(i)
                PortalQuickLink(
                    id = q.optString("id", "l_$i"),
                    label = q.optString("label", ""),
                    href = q.optString("href", "#"),
                    glyph = q.optString("glyph", "•"),
                    enabled = q.optBoolean("enabled", true)
                )
            }
        } else def.quickLinks

        val speedsArr = obj.optJSONArray("speedTiers")
        val speeds = if (speedsArr != null && speedsArr.length() > 0) {
            (0 until speedsArr.length()).map { i ->
                val s = speedsArr.getJSONObject(i)
                PortalSpeedTier(
                    key = s.optString("key", "default"),
                    label = s.optString("label", "سرعة"),
                    upLimit = s.optString("upLimit", ""),
                    downLimit = s.optString("downLimit", ""),
                    isGaming = s.optBoolean("isGaming", false),
                    enabled = s.optBoolean("enabled", true)
                )
            }
        } else def.speedTiers

        val errObj = obj.optJSONObject("errorPopup")
        val errCfg = if (errObj != null) {
            val rArr = errObj.optJSONArray("rules")
            val rules = if (rArr != null && rArr.length() > 0) {
                (0 until rArr.length()).map { i ->
                    val r = rArr.getJSONObject(i)
                    PortalErrorRule(
                        id = r.optString("id", "err_$i"),
                        title = r.optString("title", "خطأ"),
                        badge = r.optString("badge", "تنبيه"),
                        pattern = r.optString("pattern", ""),
                        arabicMessage = r.optString("arabicMessage", ""),
                        enabled = r.optBoolean("enabled", true)
                    )
                }
            } else def.errorPopup.rules
            PortalErrorPopupConfig(
                popupEnabled = errObj.optBoolean("popupEnabled", true),
                showInlineBox = errObj.optBoolean("showInlineBox", true),
                popupTitle = errObj.optString("popupTitle", def.errorPopup.popupTitle),
                popupSubtitle = errObj.optString("popupSubtitle", def.errorPopup.popupSubtitle),
                fallbackMessage = errObj.optString("fallbackMessage", def.errorPopup.fallbackMessage),
                showSupportCta = errObj.optBoolean("showSupportCta", true),
                rules = rules
            )
        } else def.errorPopup

        val modalsArr = obj.optJSONArray("customModals")
        val modals = if (modalsArr != null) {
            (0 until modalsArr.length()).map { i ->
                val m = modalsArr.getJSONObject(i)
                PortalCustomModal(
                    id = m.optString("id", "m_$i"),
                    enabled = m.optBoolean("enabled", true),
                    badge = m.optString("badge", ""),
                    title = m.optString("title", ""),
                    body = m.optString("body", ""),
                    ctaText = m.optString("ctaText", "حسناً"),
                    ctaUrl = m.optString("ctaUrl", ""),
                    accentHex = m.optString("accentHex", "#174bb7"),
                    delaySeconds = m.optInt("delaySeconds", 1),
                    closable = m.optBoolean("closable", true),
                    targetPages = m.optJSONArray("targetPages").toStringList(listOf("login.html"))
                )
            }
        } else emptyList()

        val notifArr = obj.optJSONArray("directNotifications")
        val notifs = if (notifArr != null) {
            (0 until notifArr.length()).map { i ->
                val n = notifArr.getJSONObject(i)
                PortalDirectNotification(
                    id = n.optString("id", "n_$i"),
                    enabled = n.optBoolean("enabled", true),
                    title = n.optString("title", ""),
                    message = n.optString("message", ""),
                    badge = n.optString("badge", "تنبيه"),
                    style = n.optString("style", "toast"),
                    targetPages = n.optJSONArray("targetPages").toStringList(listOf("login.html")),
                    createdAt = n.optLong("createdAt", System.currentTimeMillis())
                )
            }
        } else emptyList()

        val adsArr = obj.optJSONArray("promoAds")
        val ads = if (adsArr != null) {
            (0 until adsArr.length()).map { i ->
                val a = adsArr.getJSONObject(i)
                PortalAdItem(
                    id = a.optString("id", "ad_$i"),
                    enabled = a.optBoolean("enabled", true),
                    title = a.optString("title", ""),
                    subtitle = a.optString("subtitle", ""),
                    imageRelPath = a.optString("imageRelPath", ""),
                    ctaText = a.optString("ctaText", "التفاصيل"),
                    ctaUrl = a.optString("ctaUrl", ""),
                    placement = a.optString("placement", "middle"),
                    targetPages = a.optJSONArray("targetPages").toStringList(listOf("login.html"))
                )
            }
        } else emptyList()

        val mObj = obj.optJSONObject("maintenance")
        val maint = if (mObj != null) PortalMaintenanceConfig(
            enabled = mObj.optBoolean("enabled", false),
            title = mObj.optString("title", def.maintenance.title),
            subtitle = mObj.optString("subtitle", def.maintenance.subtitle),
            etaText = mObj.optString("etaText", def.maintenance.etaText),
            allowLiveTv = mObj.optBoolean("allowLiveTv", true),
            allowWhatsapp = mObj.optBoolean("allowWhatsapp", true),
            targetPages = mObj.optJSONArray("targetPages").toStringList(def.maintenance.targetPages)
        ) else def.maintenance

        val tvObj = obj.optJSONObject("liveTv")
        val tv = if (tvObj != null) {
            val chArr = tvObj.optJSONArray("channels")
            val channels = if (chArr != null && chArr.length() > 0) {
                (0 until chArr.length()).map { i ->
                    val c = chArr.getJSONObject(i)
                    PortalTvChannel(
                        id = c.optString("id", "ch_$i"),
                        name = c.optString("name", ""),
                        category = c.optString("category", "monoat"),
                        logoUrl = c.optString("logoUrl", ""),
                        streamUrl = c.optString("streamUrl", ""),
                        isExternalIntent = c.optBoolean("isExternalIntent", false),
                        order = c.optInt("order", i + 1)
                    )
                }
            } else fallbackTv.channels
            val slArr = tvObj.optJSONArray("slides")
            val slides = if (slArr != null) {
                (0 until slArr.length()).map { i ->
                    val s = slArr.getJSONObject(i)
                    PortalTvSlide(
                        id = s.optString("id", "sl_$i"),
                        imageUrl = s.optString("imageUrl", ""),
                        linkUrl = s.optString("linkUrl", ""),
                        caption = s.optString("caption", ""),
                        enabled = s.optBoolean("enabled", true)
                    )
                }
            } else emptyList()
            PortalLiveTvConfig(
                pageTitle = tvObj.optString("pageTitle", fallbackTv.pageTitle),
                headerBrandName = tvObj.optString("headerBrandName", fallbackTv.headerBrandName),
                headerLogoSrc = tvObj.optString("headerLogoSrc", "images/logo.png"),
                scheduleUrl = tvObj.optString("scheduleUrl", fallbackTv.scheduleUrl),
                arixUrl = tvObj.optString("arixUrl", fallbackTv.arixUrl),
                arixTitle = tvObj.optString("arixTitle", fallbackTv.arixTitle),
                arixDesc = tvObj.optString("arixDesc", fallbackTv.arixDesc),
                themeTemplate = tvObj.optString("themeTemplate", "modern_grid"),
                defaultLightMode = tvObj.optBoolean("defaultLightMode", false),
                freeLiveTvEnabled = tvObj.optBoolean("freeLiveTvEnabled", false),
                notices = tvObj.optJSONArray("notices").toStringList(fallbackTv.notices),
                slides = slides,
                adVideoUrl = tvObj.optString("adVideoUrl", ""),
                adIntervalMinutes = tvObj.optInt("adIntervalMinutes", 0),
                footerRights = tvObj.optString("footerRights", fallbackTv.footerRights),
                channels = channels
            )
        } else fallbackTv

        val cObj = obj.optJSONObject("chat")
        val chat = if (cObj != null) {
            val rArr = cObj.optJSONArray("adminReplies")
            val replies = if (rArr != null) {
                (0 until rArr.length()).map { i ->
                    val rep = rArr.getJSONObject(i)
                    PortalChatReplyItem(
                        id = rep.optString("id", "rep_$i"),
                        senderName = rep.optString("senderName", "الإدارة"),
                        targetCard = rep.optString("targetCard", ""),
                        message = rep.optString("message", ""),
                        timestampLabel = rep.optString("timestampLabel", "الآن")
                    )
                }
            } else emptyList()
            PortalChatConfig(
                enabled = cObj.optBoolean("enabled", true),
                buttonLabel = cObj.optString("buttonLabel", def.chat.buttonLabel),
                welcomeMessage = cObj.optString("welcomeMessage", def.chat.welcomeMessage),
                telegramBotToken = cObj.optString("telegramBotToken", ""),
                telegramChatId = cObj.optString("telegramChatId", ""),
                webhookUrl = cObj.optString("webhookUrl", ""),
                accentHex = cObj.optString("accentHex", def.chat.accentHex),
                targetPages = cObj.optJSONArray("targetPages").toStringList(def.chat.targetPages),
                adminReplies = replies
            )
        } else def.chat

        return HotspotPortalConfig(
            networkName = obj.optString("networkName", def.networkName),
            loginTitle = obj.optString("loginTitle", def.loginTitle),
            phoneChip = obj.optString("phoneChip", def.phoneChip),
            secondaryPhone = obj.optString("secondaryPhone", def.secondaryPhone),
            whatsappNumber = obj.optString("whatsappNumber", def.whatsappNumber),
            telegramUrl = obj.optString("telegramUrl", def.telegramUrl),
            appDownloadUrl = obj.optString("appDownloadUrl", def.appDownloadUrl),
            showUrgentBadge = obj.optBoolean("showUrgentBadge", def.showUrgentBadge),
            urgentBadgeText = obj.optString("urgentBadgeText", def.urgentBadgeText),
            showTicker = obj.optBoolean("showTicker", def.showTicker),
            tickerBadgeText = obj.optString("tickerBadgeText", def.tickerBadgeText),
            tickerText = obj.optString("tickerText", def.tickerText),
            primaryHex = obj.optString("primaryHex", def.primaryHex),
            secondaryHex = obj.optString("secondaryHex", def.secondaryHex),
            accentHex = obj.optString("accentHex", def.accentHex),
            inkHex = obj.optString("inkHex", def.inkHex),
            paperHex = obj.optString("paperHex", def.paperHex),
            logoMode = obj.optString("logoMode", def.logoMode),
            showWalletsCard = obj.optBoolean("showWalletsCard", def.showWalletsCard),
            walletSectionTitle = obj.optString("walletSectionTitle", def.walletSectionTitle),
            walletSectionSubtitle = obj.optString("walletSectionSubtitle", def.walletSectionSubtitle),
            walletNoticeStrip = obj.optString("walletNoticeStrip", def.walletNoticeStrip),
            walletNumber = obj.optString("walletNumber", def.walletNumber),
            walletModalEnabled = obj.optBoolean("walletModalEnabled", def.walletModalEnabled),
            walletModalWarning = obj.optString("walletModalWarning", def.walletModalWarning),
            showSpeedCard = obj.optBoolean("showSpeedCard", def.showSpeedCard),
            speedSectionTitle = obj.optString("speedSectionTitle", def.speedSectionTitle),
            speedSectionSubtitle = obj.optString("speedSectionSubtitle", def.speedSectionSubtitle),
            playToggleEnabled = obj.optBoolean("playToggleEnabled", def.playToggleEnabled),
            playToggleLabelOff = obj.optString("playToggleLabelOff", def.playToggleLabelOff),
            playToggleLabelOn = obj.optString("playToggleLabelOn", def.playToggleLabelOn),
            playDomains = obj.optJSONArray("playDomains").toStringList(def.playDomains),
            loginLabelText = obj.optString("loginLabelText", def.loginLabelText),
            loginPlaceholder = obj.optString("loginPlaceholder", def.loginPlaceholder),
            loginButtonText = obj.optString("loginButtonText", def.loginButtonText),
            footerDeveloper = obj.optString("footerDeveloper", def.footerDeveloper),
            footerPhone = obj.optString("footerPhone", def.footerPhone),
            footerCopyright = obj.optString("footerCopyright", def.footerCopyright),
            welcomeModalEnabled = obj.optBoolean("welcomeModalEnabled", def.welcomeModalEnabled),
            welcomeLiveText = obj.optString("welcomeLiveText", def.welcomeLiveText),
            welcomeGreeting = obj.optString("welcomeGreeting", def.welcomeGreeting),
            welcomeTitle = obj.optString("welcomeTitle", def.welcomeTitle),
            welcomeIntro = obj.optString("welcomeIntro", def.welcomeIntro),
            welcomeNoteHeading = obj.optString("welcomeNoteHeading", def.welcomeNoteHeading),
            welcomeNoteBody1 = obj.optString("welcomeNoteBody1", def.welcomeNoteBody1),
            welcomeNoteBody2 = obj.optString("welcomeNoteBody2", def.welcomeNoteBody2),
            welcomeThanksText = obj.optString("welcomeThanksText", def.welcomeThanksText),
            welcomeCountdownSeconds = obj.optInt("welcomeCountdownSeconds", def.welcomeCountdownSeconds),
            welcomeShowDateBoxes = obj.optBoolean("welcomeShowDateBoxes", def.welcomeShowDateBoxes),
            welcomeModalPages = obj.optJSONArray("welcomeModalPages").toStringList(def.welcomeModalPages),
            wallets = wallets,
            pricePackages = prices,
            quickLinks = links,
            speedTiers = speeds,
            errorPopup = errCfg,
            customModals = modals,
            directNotifications = notifs,
            promoAds = ads,
            maintenance = maint,
            liveTv = tv,
            chat = chat
        )
    }
}
