package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mikrotik.AlamerRouterScriptSnapshot
import com.example.data.mikrotik.HotspotFtpUploadProgress
import com.example.data.mikrotik.HotspotRouterEnvSnapshot
import com.example.data.model.RouterEntity
import com.example.data.telegram.TelegramIncomingUpdate
import com.example.ui.components.SysAmber
import com.example.ui.components.SysCrimson
import com.example.ui.components.SysDeepBlue
import com.example.ui.components.SysEmerald

@Composable
fun HotspotPortalChatDeployTab(
    router: RouterEntity?,
    config: HotspotPortalConfig,
    scriptSnapshot: AlamerRouterScriptSnapshot?,
    routerEnv: HotspotRouterEnvSnapshot?,
    remoteDir: String,
    ftpPortText: String,
    activateAfterUpload: Boolean,
    isLoadingEnv: Boolean,
    isUploading: Boolean,
    uploadProgress: HotspotFtpUploadProgress?,
    incomingTelegramMsgs: List<TelegramIncomingUpdate>,
    palette: PortalStudioPalette,
    onConfigChange: (HotspotPortalConfig) -> Unit,
    onFillSavedTelegram: () -> Unit,
    onToggleChatWalledGarden: (Boolean, String) -> Unit,
    onSendAdminReply: (targetCard: String, msg: String, alsoSendTelegram: Boolean) -> Unit,
    onRefreshTelegramInbox: () -> Unit,
    onRemoteDirChange: (String) -> Unit,
    onFtpPortChange: (String) -> Unit,
    onActivateAfterUploadChange: (Boolean) -> Unit,
    onInspectRouterEnv: () -> Unit,
    onEnableFtp: () -> Unit,
    onFullUploadAndActivate: () -> Unit,
    onSyncLiveOnly: () -> Unit,
    onRemoveRemoteFile: (String) -> Unit
) {
    var replyTargetCard by remember { mutableStateOf("") }
    var replyText by remember { mutableStateOf("") }
    var sendReplyToTelegram by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Floating Chat With Admin Config
        PortalSectionCard(
            palette = palette,
            title = "زر مراسلة الإدارة العائم والدردشة المباشرة",
            subtitle = "يتيح للمشتركين مراسلة الإدارة مباشرة من أي صفحة بالبوابة عبر تلغرام أو Webhook أو واتساب"
        ) {
            PortalToggleRow("إظهار زر مراسلة الإدارة في صفحات البوابة", config.chat.enabled, palette, testTag = "portal_chat_toggle") {
                onConfigChange(config.copy(chat = config.chat.copy(enabled = it)))
            }
            OutlinedTextField(
                value = config.chat.buttonLabel,
                onValueChange = { onConfigChange(config.copy(chat = config.chat.copy(buttonLabel = it))) },
                label = { Text("نص الزر العائم") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.chat.welcomeMessage,
                onValueChange = { onConfigChange(config.copy(chat = config.chat.copy(welcomeMessage = it))) },
                label = { Text("الرسالة الترحيبية داخل نافذة المراسلة") },
                modifier = Modifier.fillMaxWidth()
            )
            TargetPagesRow("صفحات ظهور زر المراسلة", config.chat.targetPages, palette) { pages ->
                onConfigChange(config.copy(chat = config.chat.copy(targetPages = pages)))
            }

            HorizontalDivider(color = palette.cardBorder)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("ربط جسر الرسائل الفورية (Telegram / Webhook)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                TextButton(onClick = onFillSavedTelegram) { Text("جلب بيانات البوت المحفوظة", fontSize = 11.sp) }
            }
            OutlinedTextField(
                value = config.chat.telegramBotToken,
                onValueChange = { onConfigChange(config.copy(chat = config.chat.copy(telegramBotToken = it))) },
                label = { Text("Telegram Bot Token (لاستقبال رسائل العملاء)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = config.chat.telegramChatId,
                    onValueChange = { onConfigChange(config.copy(chat = config.chat.copy(telegramChatId = it))) },
                    label = { Text("Telegram Chat ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = config.chat.webhookUrl,
                    onValueChange = { onConfigChange(config.copy(chat = config.chat.copy(webhookUrl = it))) },
                    label = { Text("رابط Webhook اختياري") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onToggleChatWalledGarden(true, config.chat.webhookUrl) },
                    enabled = router != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("السماح قبل الدخول (${scriptSnapshot?.walledGardenChatCount ?: 0})", fontSize = 11.sp, color = SysEmerald) }
                OutlinedButton(
                    onClick = { onToggleChatWalledGarden(false, "") },
                    enabled = router != null,
                    modifier = Modifier.weight(0.6f).heightIn(min = 48.dp)
                ) { Text("إلغاء الاستثناء", fontSize = 11.sp, color = SysCrimson) }
            }
        }

        // 2. Admin Reply Composer & Telegram Inbox
        PortalSectionCard(
            palette = palette,
            title = "الردود المباشرة ورسائل المشتركين",
            subtitle = "أرسل رداً يظهر للمشترك مباشرة داخل البوابة + استعرض الرسائل الواردة للبوت"
        ) {
            OutlinedTextField(
                value = replyTargetCard,
                onValueChange = { replyTargetCard = it },
                label = { Text("رقم الكرت المستهدف (اتركه فارغاً ليظهر للجميع)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text("نص الرد أو الرسالة من الإدارة") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            PortalToggleRow("إرسال نسخة من الرد إلى تلغرام أيضاً", sendReplyToTelegram, palette) {
                sendReplyToTelegram = it
            }
            Button(
                onClick = {
                    if (replyText.isNotBlank()) {
                        onSendAdminReply(replyTargetCard.trim(), replyText.trim(), sendReplyToTelegram)
                        replyText = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حفظ الرد والمزامنة الفورية مع البوابة", color = Color.White, fontWeight = FontWeight.Bold)
            }

            if (config.chat.adminReplies.isNotEmpty()) {
                Text("الردود المنشورة في البوابة (${config.chat.adminReplies.size}):", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = palette.titleColor)
                config.chat.adminReplies.take(6).forEach { rep ->
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.innerBg, modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rep.targetCard.ifBlank { "رد عام للجميع" }, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = palette.accentBlue)
                                Text(rep.message, fontSize = 12.sp, color = palette.titleColor)
                            }
                            IconButton(onClick = {
                                onConfigChange(config.copy(chat = config.chat.copy(adminReplies = config.chat.adminReplies.filterNot { it.id == rep.id })))
                            }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الرد", tint = SysCrimson)
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("رسائل المشتركين عبر تلغرام (${incomingTelegramMsgs.size})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = palette.titleColor)
                TextButton(onClick = onRefreshTelegramInbox, enabled = config.chat.telegramBotToken.isNotBlank()) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث الوارد", fontSize = 11.sp)
                }
            }
            incomingTelegramMsgs.takeLast(8).reversed().forEach { u ->
                Surface(shape = RoundedCornerShape(10.dp), color = palette.innerBg, modifier = Modifier.fillMaxWidth().border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${u.senderName} (${u.chatId})", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = palette.accentBlue)
                        Text(u.text, fontSize = 12.sp, color = palette.titleColor)
                    }
                }
            }
        }

        // 3. Full Bundle FTP Upload & MikroTik Deployment
        PortalSectionCard(
            palette = palette,
            title = "الرفع والاعتماد الكامل في راوتر المايكروتيك",
            subtitle = "رفع كافة الصفحات والصور والخطوط والسكربت عبر FTP وتعيين مجلد الهوتسبوت تلقائياً"
        ) {
            OutlinedTextField(
                value = remoteDir,
                onValueChange = onRemoteDirChange,
                label = { Text("مسار صفحة الهوتسبوت في الراوتر") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())) {
                listOf("flash/hotspot", "hotspot", "flash/alamer").forEach { preset ->
                    SuggestionChip(onClick = { onRemoteDirChange(preset) }, label = { Text(preset, fontSize = 10.sp) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = ftpPortText,
                    onValueChange = { onFtpPortChange(it.filter { ch -> ch.isDigit() }) },
                    label = { Text("منفذ FTP") },
                    singleLine = true,
                    modifier = Modifier.weight(0.45f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (routerEnv?.ftpEnabled == true) SysEmerald.copy(alpha = 0.14f) else SysAmber.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = when {
                            routerEnv == null -> "اضغط فحص لقراءة حالة FTP"
                            routerEnv.ftpEnabled -> "FTP مفعل على المنفذ ${routerEnv.ftpPort}"
                            else -> "FTP معطل حالياً (سيتم تفعيله)"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (routerEnv?.ftpEnabled == true) SysEmerald else SysAmber,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            PortalToggleRow("اعتماد المجلد في سيرفر الهوتسبوت تلقائياً", activateAfterUpload, palette) {
                onActivateAfterUploadChange(it)
            }

            if (isUploading && uploadProgress != null) {
                LinearProgressIndicator(
                    progress = { (uploadProgress.currentIndex.toFloat() / uploadProgress.totalFiles.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("جاري رفع ${uploadProgress.currentIndex}/${uploadProgress.totalFiles}: ${uploadProgress.currentFileName}", fontSize = 11.sp, color = palette.accentBlue)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onInspectRouterEnv,
                    enabled = !isLoadingEnv && !isUploading && router != null,
                    modifier = Modifier.weight(0.7f).heightIn(min = 48.dp)
                ) { Text("فحص", color = palette.titleColor) }
                Button(
                    onClick = onFullUploadAndActivate,
                    enabled = !isUploading && router != null && remoteDir.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SysDeepBlue),
                    modifier = Modifier.weight(1.5f).heightIn(min = 48.dp).testTag("hs_login_upload_btn")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رفع البوابة كاملة للمايكروتيك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            OutlinedButton(
                onClick = onSyncLiveOnly,
                enabled = !isUploading && router != null && remoteDir.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = SysEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("مزامنة سريعة للتنبيهات والصيانة والإعدادات فقط", color = SysEmerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }

            if (routerEnv?.ftpEnabled == false) {
                OutlinedButton(onClick = onEnableFtp, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("تفعيل خدمة FTP في الراوتر الآن", color = palette.accentBlue, fontWeight = FontWeight.Bold)
                }
            }

            val remoteFiles = routerEnv?.filesInRouter.orEmpty()
            if (remoteFiles.isNotEmpty()) {
                Text("الملفات المرفوعة داخل [$remoteDir] (${remoteFiles.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.titleColor)
                remoteFiles.take(15).forEach { fRow ->
                    val fName = fRow["name"] ?: ""
                    val fId = fRow[".id"] ?: fName
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("$fName (${fRow["size"] ?: "0"} B)", fontSize = 11.sp, color = palette.subtitleColor, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveRemoteFile(fId) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الملف", tint = SysCrimson)
                        }
                    }
                }
            }
        }
    }
}
