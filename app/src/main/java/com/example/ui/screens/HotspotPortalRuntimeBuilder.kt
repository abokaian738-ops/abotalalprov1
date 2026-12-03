package com.example.ui.screens

import org.json.JSONArray
import org.json.JSONObject

object HotspotPortalRuntimeBuilder {

    fun buildLiveJson(cfg: HotspotPortalConfig): String {
        val obj = JSONObject().apply {
            put("updatedAt", System.currentTimeMillis())
            put("networkName", cfg.networkName)
            put("phoneChip", cfg.phoneChip)
            put("whatsappNumber", cfg.whatsappNumber.filter { it.isDigit() })
            put("errorPopup", JSONObject().apply {
                put("popupEnabled", cfg.errorPopup.popupEnabled)
                put("showInlineBox", cfg.errorPopup.showInlineBox)
                put("popupTitle", cfg.errorPopup.popupTitle)
                put("popupSubtitle", cfg.errorPopup.popupSubtitle)
                put("fallbackMessage", cfg.errorPopup.fallbackMessage)
                put("showSupportCta", cfg.errorPopup.showSupportCta)
                put("rules", JSONArray().apply {
                    cfg.errorPopup.rules.filter { it.enabled }.forEach { r ->
                        put(JSONObject().apply {
                            put("title", r.title)
                            put("badge", r.badge)
                            put("pattern", r.pattern)
                            put("arabicMessage", r.arabicMessage)
                        })
                    }
                })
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
            put("directNotifications", JSONArray().apply {
                cfg.directNotifications.filter { it.enabled && it.message.isNotBlank() }.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("title", n.title)
                        put("message", n.message)
                        put("badge", n.badge)
                        put("style", n.style)
                        put("targetPages", JSONArray(n.targetPages))
                    })
                }
            })
            put("customModals", JSONArray().apply {
                cfg.customModals.filter { it.enabled && it.title.isNotBlank() }.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("badge", m.badge)
                        put("title", m.title)
                        put("body", m.body)
                        put("ctaText", m.ctaText)
                        put("ctaUrl", m.ctaUrl)
                        put("accentHex", m.accentHex)
                        put("delaySeconds", m.delaySeconds)
                        put("closable", m.closable)
                        put("targetPages", JSONArray(m.targetPages))
                    })
                }
            })
            put("promoAds", JSONArray().apply {
                cfg.promoAds.filter { it.enabled }.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("title", a.title)
                        put("subtitle", a.subtitle)
                        put("imageRelPath", a.imageRelPath)
                        put("ctaText", a.ctaText)
                        put("ctaUrl", a.ctaUrl)
                        put("placement", a.placement)
                        put("targetPages", JSONArray(a.targetPages))
                    })
                }
            })
            put("chat", JSONObject().apply {
                put("enabled", cfg.chat.enabled)
                put("buttonLabel", cfg.chat.buttonLabel)
                put("welcomeMessage", cfg.chat.welcomeMessage)
                put("telegramBotToken", cfg.chat.telegramBotToken.trim())
                put("telegramChatId", cfg.chat.telegramChatId.trim())
                put("webhookUrl", cfg.chat.webhookUrl.trim())
                put("accentHex", cfg.chat.accentHex)
                put("targetPages", JSONArray(cfg.chat.targetPages))
                put("adminReplies", JSONArray().apply {
                    cfg.chat.adminReplies.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("senderName", r.senderName)
                            put("targetCard", r.targetCard)
                            put("message", r.message)
                            put("timestampLabel", r.timestampLabel)
                        })
                    }
                })
            })
        }
        return obj.toString(2)
    }

    fun buildExtraCss(cfg: HotspotPortalConfig): String = """
/* ABOTALAL STUDIO DYNAMIC THEME OVERRIDE */
:root{--blue:${cfg.primaryHex};--blue2:${cfg.secondaryHex};--red:${cfg.accentHex};--ink:${cfg.inkHex};--paper:${cfg.paperHex};--grad:linear-gradient(105deg,${cfg.primaryHex} 0%,${cfg.secondaryHex} 48%,${cfg.accentHex} 100%)}
.phone-chip{background:${cfg.primaryHex}}
.ticker-badge,.urgent{background:${cfg.accentHex}}
.alamer-err-modal{position:fixed;inset:0;z-index:10350;display:none;align-items:center;justify-content:center;padding:16px;background:rgba(9,16,34,.78);backdrop-filter:blur(7px);direction:rtl}
.alamer-err-modal.open{display:flex}
.alamer-err-card{width:100%;max-width:440px;background:#fff;border:2px solid #fecdd3;border-radius:24px;padding:22px 18px;box-shadow:0 24px 60px rgba(15,23,42,.45);text-align:center;color:#0f172a;animation:welcomePop .28s ease}
.alamer-err-badge{display:inline-flex;align-items:center;gap:6px;background:#ffe4e6;color:#be123c;border:1px solid #fda4af;border-radius:99px;padding:5px 14px;font-size:12px;font-weight:900;margin-bottom:10px}
.alamer-err-icon{width:58px;height:58px;margin:0 auto 10px;border-radius:18px;display:grid;place-items:center;background:linear-gradient(135deg,#e11d48,#be123c);color:#fff;font-size:30px;box-shadow:0 10px 22px rgba(225,29,72,.35)}
.alamer-err-title{margin:0 0 8px;font-size:20px;font-weight:900;color:#881337}
.alamer-err-msg{margin:0 0 12px;font-size:14px;line-height:1.85;color:#1e293b;font-weight:800;background:#fff1f2;border:1px solid #fecdd3;border-radius:14px;padding:12px}
.alamer-err-raw{font-size:11px;color:#64748b;margin-bottom:14px;direction:ltr;word-break:break-word}
.alamer-err-actions{display:flex;gap:8px;flex-wrap:wrap}
.alamer-err-btn{flex:1;min-height:46px;border:0;border-radius:13px;font:900 14px Cairo,Tahoma,Arial;cursor:pointer;padding:10px 14px;text-decoration:none;display:inline-flex;align-items:center;justify-content:center}
.alamer-err-btn.primary{background:var(--grad);color:#fff}
.alamer-err-btn.wa{background:#16a34a;color:#fff}
.alamer-maint-overlay{position:fixed;inset:0;z-index:10400;display:none;align-items:center;justify-content:center;padding:18px;background:linear-gradient(155deg,#07132f 0%,#0f265c 55%,#1b102d 100%);color:#fff;text-align:center;direction:rtl}
.alamer-maint-overlay.open{display:flex}
.alamer-maint-card{width:100%;max-width:480px;background:rgba(19,32,60,.94);border:1.5px solid rgba(96,165,250,.35);border-radius:26px;padding:28px 20px;box-shadow:0 24px 70px rgba(0,0,0,.55)}
.alamer-maint-gear{width:70px;height:70px;margin:0 auto 14px;border-radius:22px;display:grid;place-items:center;background:linear-gradient(135deg,#2563eb,#ef4444);font-size:36px;box-shadow:0 12px 24px rgba(37,99,235,.4)}
.alamer-maint-card h2{margin:0 0 8px;font-size:22px;font-weight:900;color:#fff}
.alamer-maint-card p{margin:0 0 12px;font-size:13.5px;line-height:1.9;color:#cbd5e1}
.alamer-maint-eta{display:inline-block;background:rgba(245,158,11,.18);border:1px solid rgba(251,191,36,.45);color:#fcd34d;padding:7px 14px;border-radius:99px;font-size:12px;font-weight:900;margin-bottom:16px}
.alamer-maint-btns{display:flex;gap:9px;flex-wrap:wrap;justify-content:center}
.alamer-maint-btns a{flex:1;min-width:140px;padding:12px 14px;border-radius:13px;font-weight:900;font-size:13px;text-decoration:none;color:#fff}
.alamer-promo-wrap{max-width:790px;width:calc(100% - 30px);margin:8px auto;display:flex;flex-direction:column;gap:10px;direction:rtl}
.alamer-promo-card{background:linear-gradient(145deg,#fff,#f5f9ff);border:1.5px solid #cfe0fa;border-radius:18px;overflow:hidden;box-shadow:0 8px 22px rgba(23,75,183,.11);text-align:right;color:#152d5c}
.alamer-promo-img{width:100%;max-height:210px;object-fit:cover;display:block;background:#eef4ff}
.alamer-promo-body{padding:13px 15px;display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap}
.alamer-promo-title{font-size:15px;font-weight:900;color:var(--blue);margin:0 0 3px}
.alamer-promo-sub{font-size:12px;color:#475569;margin:0;line-height:1.6}
.alamer-promo-cta{background:var(--grad);color:#fff;padding:9px 15px;border-radius:11px;font-size:12px;font-weight:900;text-decoration:none;white-space:nowrap}
.alamer-direct-banner{max-width:790px;width:calc(100% - 30px);margin:8px auto;background:linear-gradient(120deg,#eff6ff,#fff);border:1.5px solid #93c5fd;border-right:5px solid var(--blue);border-radius:14px;padding:11px 14px;display:flex;align-items:center;justify-content:space-between;gap:10px;box-shadow:0 4px 12px rgba(37,99,235,.08);color:#1e3a8a;direction:rtl}
.alamer-direct-badge{background:var(--red);color:#fff;border-radius:8px;padding:3px 9px;font-size:11px;font-weight:900;white-space:nowrap}
.alamer-chat-fab{position:fixed;bottom:18px;left:16px;z-index:10150;display:inline-flex;align-items:center;gap:8px;background:var(--grad);color:#fff;border:0;border-radius:99px;padding:12px 17px;font:900 13px Cairo,Tahoma,Arial;box-shadow:0 10px 26px rgba(23,75,183,.42);cursor:pointer;direction:rtl}
.alamer-chat-fab.tv-offset{bottom:86px}
.alamer-chat-dot{width:9px;height:9px;border-radius:50%;background:#4ade80;box-shadow:0 0 0 4px rgba(74,222,128,.28)}
.alamer-chat-modal{position:fixed;inset:0;z-index:10250;display:none;align-items:flex-end;justify-content:center;padding:12px;background:rgba(8,18,44,.65);backdrop-filter:blur(5px);direction:rtl}
.alamer-chat-modal.open{display:flex}
.alamer-chat-sheet{width:100%;max-width:450px;max-height:84vh;display:flex;flex-direction:column;background:#fff;border-radius:24px;border:1px solid #dbe5f5;overflow:hidden;box-shadow:0 24px 60px rgba(0,0,0,.4);color:#0f172a}
.alamer-chat-head{background:var(--grad);color:#fff;padding:14px 16px;display:flex;align-items:center;justify-content:space-between}
.alamer-chat-messages{flex:1;overflow-y:auto;padding:12px 14px;background:#f8fafc;display:flex;flex-direction:column;gap:8px;min-height:170px;max-height:290px}
.alamer-msg{max-width:86%;padding:9px 12px;border-radius:14px;font-size:12.5px;line-height:1.7}
.alamer-msg.admin{align-self:flex-start;background:#fff;border:1px solid #dbe5f5;color:#1e293b}
.alamer-msg.user{align-self:flex-end;background:#1d4ed8;color:#fff}
.alamer-msg small{display:block;font-size:10px;opacity:.75;margin-top:3px}
.alamer-chat-form{padding:11px 13px;border-top:1px solid #e2e8f0;background:#fff;display:flex;flex-direction:column;gap:8px}
.alamer-chat-form input,.alamer-chat-form textarea{width:100%;border:1.5px solid #cbd5e1;border-radius:11px;padding:9px 11px;font:700 13px Cairo,Tahoma,Arial;outline:none;color:#0f172a;background:#fff}
.alamer-chat-topics{display:flex;gap:6px;flex-wrap:wrap}
.alamer-chat-topics button{border:1px solid #cbd5e1;background:#f1f5f9;color:#1e3a8a;border-radius:99px;padding:4px 10px;font:700 11px Cairo,Arial;cursor:pointer}
.alamer-chat-send-row{display:flex;gap:7px}
.alamer-chat-send-btn{flex:1;border:0;border-radius:11px;padding:10px;background:var(--grad);color:#fff;font:900 13px Cairo,Arial;cursor:pointer}
.alamer-chat-wa-btn{border:0;border-radius:11px;padding:10px 13px;background:#16a34a;color:#fff;font:900 12px Cairo,Arial;text-decoration:none;display:inline-flex;align-items:center}
""".trimIndent()

    fun buildRuntimeJs(cfg: HotspotPortalConfig): String {
        val bootJson = buildLiveJson(cfg)
        return """
(function(){
  if (window.__alamerRuntimeLoaded) return;
  window.__alamerRuntimeLoaded = true;
  var BOOT_DATA = $bootJson;
  var pageName = (location.pathname.split('/').pop() || 'login.html').split('?')[0] || 'login.html';
  var isTvPage = pageName.toLowerCase().indexOf('abotalaltv') !== -1;

  function pageMatches(targets) {
    if (!targets || !targets.length) return true;
    for (var i = 0; i < targets.length; i++) {
      if (String(targets[i]).toLowerCase() === pageName.toLowerCase()) return true;
    }
    return false;
  }

  function el(tag, cls, text) {
    var d = document.createElement(tag);
    if (cls) d.className = cls;
    if (text !== undefined && text !== null) d.textContent = text;
    return d;
  }

  function matchErrorRule(rawText, ep) {
    var lower = String(rawText || '').toLowerCase();
    var rules = (ep && ep.rules) || [];
    for (var i = 0; i < rules.length; i++) {
      try {
        var re = new RegExp(rules[i].pattern, 'i');
        if (re.test(lower)) return rules[i];
      } catch (ex) {}
    }
    return {
      title: (ep && ep.popupTitle) || 'تعذر تسجيل الدخول',
      badge: 'تنبيه المصادقة',
      arabicMessage: (ep && ep.fallbackMessage) || rawText
    };
  }

  function showErrorPopup(rawErrorText, data) {
    var ep = data.errorPopup || {};
    var clean = String(rawErrorText || '').trim();
    if (!clean || clean.indexOf('$(') === 0) return;
    var matched = matchErrorRule(clean, ep);
    var inlineNode = document.getElementById('translatedError') || document.getElementById('errorExplanation');
    if (inlineNode && matched.arabicMessage) {
      inlineNode.textContent = matched.arabicMessage;
    }
    if (!ep.popupEnabled) return;
    var existing = document.getElementById('alamerErrorModal');
    if (existing) existing.remove();

    var overlay = el('div', 'alamer-err-modal open');
    overlay.id = 'alamerErrorModal';
    var card = el('div', 'alamer-err-card');
    card.appendChild(el('div', 'alamer-err-icon', '⚠'));
    card.appendChild(el('div', 'alamer-err-badge', matched.badge || 'تنبيه الكرت'));
    card.appendChild(el('h3', 'alamer-err-title', matched.title || ep.popupTitle || 'تعذر الدخول'));
    card.appendChild(el('div', 'alamer-err-msg', matched.arabicMessage || clean));
    card.appendChild(el('div', 'alamer-err-raw', 'Router/RADIUS: ' + clean));

    var actions = el('div', 'alamer-err-actions');
    var retryBtn = el('button', 'alamer-err-btn primary', 'فهمت، إعادة المحاولة');
    retryBtn.type = 'button';
    retryBtn.onclick = function() { overlay.classList.remove('open'); };
    actions.appendChild(retryBtn);
    if (ep.showSupportCta && data.whatsappNumber) {
      var waLink = el('a', 'alamer-err-btn wa', 'تواصل مع الإدارة 💬');
      waLink.href = 'https://wa.me/' + data.whatsappNumber + '?text=' + encodeURIComponent('مرحباً إدارة ' + (data.networkName || '') + '، ظهر لي تنبيه عند الدخول: ' + (matched.arabicMessage || clean));
      waLink.target = '_blank';
      actions.appendChild(waLink);
    }
    card.appendChild(actions);
    overlay.appendChild(card);
    overlay.onclick = function(ev) { if (ev.target === overlay) overlay.classList.remove('open'); };
    document.body.appendChild(overlay);
  }

  function detectInitialError(data) {
    var rawErrEl = document.getElementById('alamerRawError');
    var rawDialEl = document.getElementById('alamerRawDialupError');
    var inlineNode = document.getElementById('translatedError') || document.getElementById('errorExplanation');
    var text = (rawErrEl && rawErrEl.textContent) || (rawDialEl && rawDialEl.textContent) || (inlineNode && inlineNode.textContent) || window.__ABOTALAL_TEST_ERROR__ || '';
    text = String(text || '').trim();
    if (text && text.indexOf('$(') !== 0) {
      showErrorPopup(text, data);
    }
    window.showAlamerErrorPreview = function(sampleMsg) {
      showErrorPopup(sampleMsg || 'user already logged in - simultaneous session limit reached', data);
    };
  }

  function renderMaintenance(data) {
    var m = data.maintenance || {};
    var prev = document.getElementById('alamerMaintenanceOverlay');
    if (prev) prev.remove();
    if (!m.enabled || !pageMatches(m.targetPages)) return;

    var ov = el('div', 'alamer-maint-overlay open');
    ov.id = 'alamerMaintenanceOverlay';
    var card = el('div', 'alamer-maint-card');
    card.appendChild(el('div', 'alamer-maint-gear', '🛠'));
    card.appendChild(el('h2', null, m.title || 'وضع الصيانة'));
    card.appendChild(el('p', null, m.subtitle || ''));
    if (m.etaText) card.appendChild(el('div', 'alamer-maint-eta', m.etaText));
    var btns = el('div', 'alamer-maint-btns');
    if (m.allowLiveTv) {
      var tvA = el('a', null, '📺 مشاهدة البث المباشر');
      tvA.href = 'ABOTALALTV4.html';
      tvA.style.background = 'linear-gradient(120deg,#2563eb,#1d4ed8)';
      btns.appendChild(tvA);
    }
    if (m.allowWhatsapp && data.whatsappNumber) {
      var waA = el('a', null, '💬 تواصل واتساب');
      waA.href = 'https://wa.me/' + data.whatsappNumber;
      waA.target = '_blank';
      waA.style.background = '#16a34a';
      btns.appendChild(waA);
    }
    card.appendChild(btns);
    ov.appendChild(card);
    document.body.appendChild(ov);
  }

  function renderDirectNotifications(data) {
    var host = document.getElementById('alamerDirectBannerHost');
    if (host) host.innerHTML = '';
    var list = (data.directNotifications || []).filter(function(n){ return pageMatches(n.targetPages); });
    list.forEach(function(n, idx) {
      if (n.style === 'banner') {
        if (!host) {
          host = el('div');
          host.id = 'alamerDirectBannerHost';
          var main = document.querySelector('main.hs-container') || document.body;
          main.parentNode.insertBefore(host, main);
        }
        var row = el('div', 'alamer-direct-banner');
        var left = el('div');
        var strong = el('strong', null, n.title || 'تنبيه');
        var p = el('div', null, n.message);
        p.style.fontSize = '12px';
        p.style.marginTop = '3px';
        left.appendChild(strong);
        left.appendChild(p);
        row.appendChild(left);
        row.appendChild(el('span', 'alamer-direct-badge', n.badge || 'مباشر'));
        host.appendChild(row);
      } else if (n.style === 'popup') {
        setTimeout(function(){
          showCustomPopupCard({
            id: 'notif_' + n.id,
            badge: n.badge || 'إشعار مباشر',
            title: n.title || 'إشعار من الإدارة',
            body: n.message,
            ctaText: 'حسناً',
            closable: true
          });
        }, 700 + idx * 600);
      } else if (typeof window.showAlamerToast === 'function') {
        setTimeout(function(){ window.showAlamerToast(n.message, n.title || data.networkName); }, 450 + idx * 1400);
      }
    });
  }

  function showCustomPopupCard(m) {
    if (document.getElementById('alamerErrorModal') && document.getElementById('alamerErrorModal').classList.contains('open')) return;
    var id = 'customPopup_' + m.id;
    if (document.getElementById(id)) return;
    var modal = el('div', 'page-modal open');
    modal.id = id;
    var card = el('div', 'page-modal-card');
    if (m.accentHex) card.style.borderTop = '5px solid ' + m.accentHex;
    if (m.badge) {
      var b = el('div', 'alamer-direct-badge', m.badge);
      b.style.display = 'inline-block';
      b.style.marginBottom = '8px';
      if (m.accentHex) b.style.background = m.accentHex;
      card.appendChild(b);
    }
    card.appendChild(el('h2', null, m.title));
    var body = el('p', null, m.body);
    body.style.fontSize = '13.5px';
    body.style.lineHeight = '1.9';
    body.style.color = '#334155';
    card.appendChild(body);
    if (m.ctaUrl) {
      var link = el('a', 'page-modal-close', m.ctaText || 'فتح الرابط');
      link.href = m.ctaUrl;
      link.target = '_blank';
      link.style.display = 'block';
      link.style.textAlign = 'center';
      link.style.textDecoration = 'none';
      link.style.marginBottom = '8px';
      card.appendChild(link);
    }
    if (m.closable !== false) {
      var btn = el('button', 'page-modal-close', m.ctaUrl ? 'إغلاق' : (m.ctaText || 'حسناً'));
      btn.type = 'button';
      if (m.ctaUrl) btn.style.background = '#64748b';
      btn.onclick = function(){ modal.remove(); };
      card.appendChild(btn);
    }
    modal.onclick = function(ev){ if (ev.target === modal && m.closable !== false) modal.remove(); };
    modal.appendChild(card);
    document.body.appendChild(modal);
  }

  function renderCustomModals(data) {
    (data.customModals || []).filter(function(m){ return pageMatches(m.targetPages); }).forEach(function(m, idx){
      var delay = Math.max(0, Number(m.delaySeconds || 0)) * 1000 + (idx * 500);
      setTimeout(function(){ showCustomPopupCard(m); }, delay);
    });
  }

  function renderPromoAds(data) {
    document.querySelectorAll('.alamer-promo-wrap').forEach(function(x){ x.remove(); });
    var ads = (data.promoAds || []).filter(function(a){ return pageMatches(a.targetPages); });
    if (!ads.length) return;
    var main = document.querySelector('main.hs-container') || document.querySelector('.categories-wrapper') || document.body;
    ['top', 'middle', 'bottom'].forEach(function(place){
      var group = ads.filter(function(a){ return (a.placement || 'middle') === place; });
      if (!group.length) return;
      var wrap = el('div', 'alamer-promo-wrap');
      group.forEach(function(a){
        var card = el('div', 'alamer-promo-card');
        if (a.imageRelPath) {
          var img = el('img', 'alamer-promo-img');
          img.src = a.imageRelPath;
          img.alt = a.title || 'إعلان';
          img.onerror = function(){ img.style.display = 'none'; };
          card.appendChild(img);
        }
        var body = el('div', 'alamer-promo-body');
        var info = el('div');
        info.appendChild(el('h3', 'alamer-promo-title', a.title));
        if (a.subtitle) info.appendChild(el('p', 'alamer-promo-sub', a.subtitle));
        body.appendChild(info);
        if (a.ctaText && a.ctaUrl) {
          var cta = el('a', 'alamer-promo-cta', a.ctaText);
          cta.href = a.ctaUrl;
          body.appendChild(cta);
        }
        card.appendChild(body);
        wrap.appendChild(card);
      });
      if (place === 'top') {
        main.parentNode.insertBefore(wrap, main);
      } else if (place === 'middle') {
        var loginCard = document.getElementById('loginSection');
        if (loginCard && loginCard.parentNode === main) main.insertBefore(wrap, loginCard);
        else main.appendChild(wrap);
      } else {
        main.appendChild(wrap);
      }
    });
  }

  function renderFloatingChat(data) {
    var existingFab = document.getElementById('alamerChatFab');
    if (existingFab) existingFab.remove();
    var existingModal = document.getElementById('alamerChatModal');
    if (existingModal) existingModal.remove();

    var chat = data.chat || {};
    if (!chat.enabled || !pageMatches(chat.targetPages)) return;

    var fab = el('button', 'alamer-chat-fab' + (isTvPage ? ' tv-offset' : ''));
    fab.id = 'alamerChatFab';
    fab.type = 'button';
    if (chat.accentHex) fab.style.background = chat.accentHex;
    fab.appendChild(el('span', 'alamer-chat-dot'));
    fab.appendChild(document.createTextNode('💬 ' + (chat.buttonLabel || 'مراسلة الإدارة')));

    var modal = el('div', 'alamer-chat-modal');
    modal.id = 'alamerChatModal';
    var sheet = el('div', 'alamer-chat-sheet');
    var head = el('div', 'alamer-chat-head');
    head.appendChild(el('strong', null, '💬 محادثة إدارة ' + (data.networkName || 'الشبكة')));
    var closeBtn = el('button', null, '✕');
    closeBtn.style.cssText = 'background:rgba(255,255,255,.2);color:#fff;border:0;border-radius:8px;width:32px;height:32px;cursor:pointer;font-weight:900';
    closeBtn.onclick = function(){ modal.classList.remove('open'); };
    head.appendChild(closeBtn);
    sheet.appendChild(head);

    var msgsBox = el('div', 'alamer-chat-messages');
    function paintMessages() {
      msgsBox.innerHTML = '';
      var welcome = el('div', 'alamer-msg admin', chat.welcomeMessage || 'أهلاً بك، كيف نساعدك؟');
      welcome.appendChild(el('small', null, 'الدعم الفني'));
      msgsBox.appendChild(welcome);

      var savedCard = '';
      try { savedCard = localStorage.getItem('alamer_last_card') || ''; } catch(e){}
      (chat.adminReplies || []).forEach(function(rep){
        if (!rep.targetCard || !savedCard || rep.targetCard === savedCard) {
          var adMsg = el('div', 'alamer-msg admin', rep.message);
          adMsg.appendChild(el('small', null, (rep.senderName || 'الإدارة') + ' • ' + (rep.timestampLabel || '')));
          msgsBox.appendChild(adMsg);
        }
      });

      var localMsgs = [];
      try { localMsgs = JSON.parse(localStorage.getItem('alamer_chat_history') || '[]'); } catch(e){}
      localMsgs.forEach(function(m){
        var uMsg = el('div', 'alamer-msg user', m.text);
        uMsg.appendChild(el('small', null, (m.sender || 'أنت') + ' • ' + (m.time || '')));
        msgsBox.appendChild(uMsg);
      });
      msgsBox.scrollTop = msgsBox.scrollHeight;
    }

    var form = el('div', 'alamer-chat-form');
    var senderInput = el('input');
    senderInput.type = 'text';
    senderInput.placeholder = 'الاسم أو رقم الكرت (اختياري)';
    try {
      var pin = document.getElementById('pinInput');
      senderInput.value = (pin && pin.value) || localStorage.getItem('alamer_last_card') || '';
    } catch(e){}

    var topics = el('div', 'alamer-chat-topics');
    ['شراء كرت', 'مشكلة اتصال', 'استفسار عن باقة', 'دعم البث المباشر'].forEach(function(t){
      var b = el('button', null, t);
      b.type = 'button';
      b.onclick = function(){ msgInput.value = t + ': '; msgInput.focus(); };
      topics.appendChild(b);
    });

    var msgInput = el('textarea');
    msgInput.rows = 2;
    msgInput.placeholder = 'اكتب رسالتك للإدارة هنا...';

    var sendRow = el('div', 'alamer-chat-send-row');
    var sendBtn = el('button', 'alamer-chat-send-btn', 'إرسال للإدارة ➤');
    sendBtn.type = 'button';
    var waFallback = el('a', 'alamer-chat-wa-btn', 'واتساب');
    waFallback.target = '_blank';
    waFallback.href = data.whatsappNumber ? ('https://wa.me/' + data.whatsappNumber) : '#';

    sendBtn.onclick = function(){
      var txt = (msgInput.value || '').trim();
      var sender = (senderInput.value || '').trim() || 'مشترك من البوابة';
      if (!txt) return;
      try {
        if (senderInput.value.trim()) localStorage.setItem('alamer_last_card', senderInput.value.trim());
        var h = JSON.parse(localStorage.getItem('alamer_chat_history') || '[]');
        h.push({ sender: sender, text: txt, time: new Date().toLocaleTimeString('ar-YE', {hour:'2-digit',minute:'2-digit'}) });
        if (h.length > 20) h = h.slice(-20);
        localStorage.setItem('alamer_chat_history', JSON.stringify(h));
      } catch(e){}
      msgInput.value = '';
      paintMessages();

      var sentViaApi = false;
      if (chat.telegramBotToken && chat.telegramChatId) {
        sentViaApi = true;
        var tgMsg = '📩 رسالة من صفحة الهوتسبوت (' + (data.networkName || '') + ')\n👤 المرسل: ' + sender + '\n📄 الصفحة: ' + pageName + '\n💬 الرسالة: ' + txt;
        fetch('https://api.telegram.org/bot' + encodeURIComponent(chat.telegramBotToken) + '/sendMessage', {
          method: 'POST',
          headers: {'Content-Type': 'application/json'},
          body: JSON.stringify({ chat_id: chat.telegramChatId, text: tgMsg })
        }).then(function(r){
          if (r.ok && typeof window.showAlamerToast === 'function') {
            window.showAlamerToast('تم إرسال رسالتك إلى الإدارة بنجاح ✓', 'سيتم الرد عليك قريباً');
          }
        }).catch(function(){});
      }
      if (chat.webhookUrl) {
        sentViaApi = true;
        fetch(chat.webhookUrl, {
          method: 'POST',
          headers: {'Content-Type': 'application/json'},
          body: JSON.stringify({ sender: sender, page: pageName, message: txt, timestamp: Date.now() })
        }).catch(function(){});
      }
      if (!sentViaApi && data.whatsappNumber) {
        window.open('https://wa.me/' + data.whatsappNumber + '?text=' + encodeURIComponent('[' + sender + ']: ' + txt), '_blank');
      }
    };

    sendRow.appendChild(sendBtn);
    if (data.whatsappNumber) sendRow.appendChild(waFallback);

    form.appendChild(senderInput);
    form.appendChild(topics);
    form.appendChild(msgInput);
    form.appendChild(sendRow);
    sheet.appendChild(msgsBox);
    sheet.appendChild(form);
    modal.appendChild(sheet);
    modal.onclick = function(ev){ if (ev.target === modal) modal.classList.remove('open'); };
    fab.onclick = function(){ paintMessages(); modal.classList.add('open'); };

    document.body.appendChild(fab);
    document.body.appendChild(modal);
  }

  function applyPortalData(data) {
    renderMaintenance(data);
    renderDirectNotifications(data);
    renderPromoAds(data);
    renderCustomModals(data);
    renderFloatingChat(data);
  }

  function boot() {
    detectInitialError(BOOT_DATA);
    applyPortalData(BOOT_DATA);
    // Live poll portal_live.json on router HTTP origin (silently ignored in offline file:// preview)
    if (location.protocol === 'http:' || location.protocol === 'https:') {
      var syncLive = function(){
        fetch('portal_live.json?t=' + Date.now(), { cache: 'no-store' })
          .then(function(r){ return r.ok ? r.json() : null; })
          .then(function(live){ if (live) applyPortalData(live); })
          .catch(function(){});
      };
      setTimeout(syncLive, 1500);
      setInterval(syncLive, 25000);
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();
        """.trimIndent()
    }

    fun buildAlamerRsc(cfg: HotspotPortalConfig): String {
        val domains = cfg.playDomains.ifEmpty { listOf("play-fe.googleapis.com", "play-lh.googleusercontent.com") }
        val domainBlock = domains.joinToString("\n") { d ->
            val clean = d.trim()
            """
            :if ([:len [/ip firewall address-list find where list="ALAMER-PLAY-DOMAINS" and address="$clean"]] = 0) do={
                /ip firewall address-list add list=ALAMER-PLAY-DOMAINS address=$clean comment="ALAMER V10 - Google Play updates"
            }
            """.trimIndent()
        }
        val speedBranches = cfg.speedTiers
            .filter { it.enabled && !it.key.equals("default", true) && it.upLimit.isNotBlank() && it.downLimit.isNotBlank() }
            .joinToString("") { t ->
                """:if (${'$'}speed="${t.key}") do={:set up "${t.upLimit}"; :set down "${t.downLimit}";};\r\n"""
            }

        val onLoginRaw = ":local ip \$address;\r\n:local target (\$ip . \"/32\");\r\n:local activeId [/ip hotspot active find where user=\$user and address=\$ip];\r\n:local meta \"\";\r\n:if ([:len \$activeId] > 0) do={:set meta [/ip hotspot active get \$activeId domain];};\r\n:if (\$meta = \"\") do={:log warning \"ALAMER V10: no RADIUS domain metadata; the HotSpot profile rate remains in effect.\";};\r\n:local sep [:find \$meta \"|\"];\r\n:local speed \"default\";\r\n:local play \"on\";\r\n:if (\$sep != nil) do={:set speed [:pick \$meta 0 \$sep]; :set play [:pick \$meta (\$sep + 1) [:len \$meta]];};\r\n:local up \"\";\r\n:local down \"\";\r\n${speedBranches}:local oldQueue [/queue simple find where comment=\"ALAMER-V10\" and target=\$target];\r\n:if ([:len \$oldQueue] > 0) do={/queue simple remove \$oldQueue;};\r\n:if (\$speed != \"default\" && \$down != \"\") do={/queue simple add name=(\"ALAMER-\" . \$ip) target=\$target max-limit=(\$up . \"/\" . \$down) comment=\"ALAMER-V10\" place-before=[find where name=\"SPEED\"];};\r\n:local oldBlock [/ip firewall address-list find where list=\"ALAMER-PLAY-BLOCK\" and address=\$ip];\r\n:if ([:len \$oldBlock] > 0) do={/ip firewall address-list remove \$oldBlock;};\r\n:if (\$play=\"off\") do={/ip firewall address-list add list=ALAMER-PLAY-BLOCK address=\$ip comment=\"ALAMER V10 Play updates disabled\";};"
        val escapedOnLogin = onLoginRaw.replace("\"", "\\\"")
        val escapedOnLogout = ":local ip \$address;\\r\\n:local target (\$ip . \\\"/32\\\");\\r\\n:local oldQueue [/queue simple find where comment=\\\"ALAMER-V10\\\" and target=\$target];\\r\\n:if ([:len \$oldQueue] > 0) do={/queue simple remove \$oldQueue;};\\r\\n:local oldBlock [/ip firewall address-list find where list=\\\"ALAMER-PLAY-BLOCK\\\" and address=\$ip];\\r\\n:if ([:len \$oldBlock] > 0) do={/ip firewall address-list remove \$oldBlock;};"

        return """
# ================================================================
# ALAMER V10 - HotSpot speed selection + Play Store update control
# Generated by ABOTALAL CARDS PRO | RouterOS 6.49.x / 7.x
# ================================================================

$domainBlock

:if ([:len [/ip firewall filter find where comment="ALAMER V10 - block Play update endpoints"]] = 0) do={
    /ip firewall filter add chain=forward action=drop src-address-list=ALAMER-PLAY-BLOCK dst-address-list=ALAMER-PLAY-DOMAINS comment="ALAMER V10 - block Play update endpoints" place-before=0
}

:if ([:len [/queue simple find where name="SPEED"]] = 0) do={
    /queue simple add name=SPEED target=0.0.0.0/32 max-limit=0/0 disabled=yes comment="ALAMER V10 anchor - keep near top"
}

:local alamerOnLogin "$escapedOnLogin"

:local alamerOnLogout "$escapedOnLogout"

:if ([:len [/ip hotspot user profile find where name="ALAMER-V10"]] = 0) do={
    /ip hotspot user profile add name=ALAMER-V10 on-login=${'$'}alamerOnLogin on-logout=${'$'}alamerOnLogout comment="ALAMER V10 integration"
} else={
    /ip hotspot user profile set [find where name="ALAMER-V10"] on-login=${'$'}alamerOnLogin on-logout=${'$'}alamerOnLogout comment="ALAMER V10 integration"
}

/ip hotspot profile set [find] split-user-domain=yes
:log info "ALAMER V10 configured successfully."
        """.trimIndent()
    }
}
