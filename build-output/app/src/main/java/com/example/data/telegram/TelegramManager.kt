package com.example.data.telegram

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class TelegramBotInfo(
    val isSuccess: Boolean,
    val botId: Long = 0L,
    val botName: String = "",
    val username: String = "",
    val errorMessage: String? = null
)

data class TelegramChatInfo(
    val chatId: String,
    val titleOrUsername: String,
    val type: String
)

class TelegramManager {
    private val tag = "TelegramManager"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testBotToken(token: String): TelegramBotInfo = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext TelegramBotInfo(isSuccess = false, errorMessage = "رمز البوت (Token) فارغ")
        }
        try {
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/getMe")
                .get()
                .build()
            val resp = client.newCall(req).execute()
            val body = resp.body?.string()
            if (resp.isSuccessful && !body.isNullOrBlank()) {
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    val result = json.getJSONObject("result")
                    return@withContext TelegramBotInfo(
                        isSuccess = true,
                        botId = result.optLong("id"),
                        botName = result.optString("first_name"),
                        username = result.optString("username")
                    )
                } else {
                    val desc = json.optString("description", "فشل التحقق من البوت")
                    return@withContext TelegramBotInfo(isSuccess = false, errorMessage = desc)
                }
            } else {
                return@withContext TelegramBotInfo(isSuccess = false, errorMessage = "رمز البوت غير صالح (401 Unauthorized)")
            }
        } catch (e: Exception) {
            Log.e(tag, "Telegram test error", e)
            return@withContext TelegramBotInfo(isSuccess = false, errorMessage = "تعذر الاتصال بسيرفر تليجرام: ${e.localizedMessage}")
        }
    }

    suspend fun getRecentChats(token: String): List<TelegramChatInfo> = withContext(Dispatchers.IO) {
        val list = mutableListOf<TelegramChatInfo>()
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) return@withContext list

        try {
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/getUpdates")
                .get()
                .build()
            val resp = client.newCall(req).execute()
            val body = resp.body?.string()
            if (resp.isSuccessful && !body.isNullOrBlank()) {
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    val results = json.getJSONArray("result")
                    val seenIds = mutableSetOf<String>()
                    for (i in 0 until results.length()) {
                        val update = results.getJSONObject(i)
                        val msg = update.optJSONObject("message")
                            ?: update.optJSONObject("channel_post")
                            ?: update.optJSONObject("my_chat_member")
                        val chat = msg?.optJSONObject("chat")
                        if (chat != null) {
                            val id = chat.opt("id").toString()
                            if (!seenIds.contains(id)) {
                                seenIds.add(id)
                                val title = chat.optString("title").ifBlank {
                                    chat.optString("username").ifBlank {
                                        "${chat.optString("first_name")} ${chat.optString("last_name")}".trim()
                                    }
                                }
                                val type = chat.optString("type", "private")
                                list.add(TelegramChatInfo(chatId = id, titleOrUsername = title, type = type))
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to get updates", e)
        }
        list
    }

    suspend fun sendMessage(token: String, chatId: String, message: String): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        val cleanChat = chatId.trim()
        if (cleanToken.isBlank() || cleanChat.isBlank()) {
            return@withContext Pair(false, "يجب إدخال التوكن ومعرف المحادثة Chat ID")
        }
        try {
            val json = JSONObject().apply {
                put("chat_id", cleanChat)
                put("text", message)
                put("parse_mode", "HTML")
            }
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/sendMessage")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()
            val resp = client.newCall(req).execute()
            val body = resp.body?.string()
            if (resp.isSuccessful && !body.isNullOrBlank()) {
                val resJson = JSONObject(body)
                if (resJson.optBoolean("ok", false)) {
                    return@withContext Pair(true, null)
                } else {
                    val desc = resJson.optString("description", "فشل الإرسال")
                    return@withContext Pair(false, desc)
                }
            } else {
                return@withContext Pair(false, "فشل الإرسال (رمز الاستجابة: ${resp.code})")
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to send telegram msg", e)
            return@withContext Pair(false, e.localizedMessage ?: "خطأ في الشبكة")
        }
    }

    fun generateRouterOsScript(token: String, chatId: String, routerName: String = "TALAL_ROUTER"): String {
        val d = "$"
        return """
            # ========================================================
            # TALAL PRO - Telegram Notification Script for MikroTik
            # Generated automatically for Router: $routerName
            # ========================================================
            :local botToken "$token"
            :local chatId "$chatId"
            :local rName [/system identity get name]
            :local rTime [/system clock get time]
            :local rDate [/system clock get date]
            :local rCpu [/system resource get cpu-load]
            :local rUptime [/system resource get uptime]
            :local rFreeMem [/system resource get free-memory]

            :local message "🔔 *تنبيه من راوتر TALAL PRO*%0A------------------------%0A📡 *الراوتر:* ${d}rName%0A⏱ *الوقت:* ${d}rTime - ${d}rDate%0A⚡ *المعالج:* ${d}rCpu%%0A⏳ *مدة التشغيل:* ${d}rUptime%0A💾 *الذاكرة المتاحة:* ${d}rFreeMem%0A✅ حالة المنظومة: طبيعية ومستقرة."

            /tool fetch url="https://api.telegram.org/bot${d}botToken/sendMessage?chat_id=${d}chatId&text=${d}message&parse_mode=Markdown" keep-result=no
        """.trimIndent()
    }
}
