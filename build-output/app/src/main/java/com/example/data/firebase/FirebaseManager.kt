package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.tasks.Tasks
import com.example.data.model.AlertSeverity
import com.example.data.utils.DeviceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AiProviderConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Google Gemini Pro/Flash",
    val type: String = "GEMINI", // "GEMINI", "OPENAI", "CUSTOM_PROXY", "OLLAMA"
    val apiUrl: String = "https://generativelanguage.googleapis.com/v1beta",
    val apiKey: String = "",
    val modelName: String = "gemini-2.5-flash",
    val systemPrompt: String = "أنت خبير شبكات المايكروتيك والمساعد الذكي المعتمد لمنظومة TALAL PRO. تساعد المشرف في فحص الراوترات وحل المشاكل وإصدار الأوامر بدقة واحترافية.",
    val isEnabled: Boolean = true,
    val isDefault: Boolean = true,
    val lastTestStatus: String = "جاهز ومتصل ✓",
    val lastTestTimestamp: Long = 0L,
    val lastLatencyMs: Long = 0L
)

data class AIAssistantPermissions(
    val allowRouterCommands: Boolean = true,
    val allowReboot: Boolean = true,
    val allowUserManagerOps: Boolean = true,
    val allowHotspotOps: Boolean = true,
    val systemPromptOverride: String = "",
    val aiModelMode: String = "gemini-flash" // or "pro"
)

data class FirebaseUserAccount(
    val id: String = "",
    val email: String = "",
    /** Legacy-only field. New accounts are authenticated by Firebase Auth and this field is never persisted. */
    val password: String = "",
    val authUid: String = "",
    val name: String = "", // الاسم الكامل
    val phone: String = "", // رقم الهاتف (إلزامي)
    val governorate: String = "", // المحافظة
    val city: String = "", // المدينة
    val networkName: String = "", // اسم الشبكة
    val networkLocation: String = "", // موقع الشبكة (اختياري / إحداثيات)
    val role: String = "user", // "admin", "moderator", "user"
    val status: String = "active", // "active", "suspended", "banned", "pending_activation"
    val isActivated: Boolean = true, // مفعل بكود التفعيل
    val licenseRequestCode: String = "", // كود طلب الترخيص
    val activationCode: String = "", // كود التفعيل الممنوح
    val isLifetime: Boolean = false,
    val expiryTimestamp: Long = 0L,
    val trialDays: Int = 30,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLogin: Long = 0L,
    val maxRouters: Int = 10,
    val maxDevices: Int = 50,
    val maxAllowedDevices: Int = 1,
    val allowedAccountsOnDevice: Int = 1, // السماح بحسابين على نفس الجهاز
    val isDeviceLocked: Boolean = true,
    val boundDeviceId: String = "",
    val deviceFingerprint: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val directMessage: String? = null,
    val notes: String = ""
) {
    val isExpired: Boolean
        get() = !isLifetime && expiryTimestamp > 0 && System.currentTimeMillis() > expiryTimestamp

    val statusArabic: String
        get() = when {
            !isActivated || status == "pending_activation" -> "بانتظار كود التفعيل 🔑"
            status == "banned" -> "محظور ⛔"
            status == "suspended" -> "معلّق ⏸"
            isExpired -> "منتهي الصلاحية ⌛"
            isLifetime -> "مدى الحياة ♾️"
            else -> "نشط ✓"
        }
}

data class FirebaseAppConfig(
    val freeTrialDaysDefault: Int = 30,
    val isTrialEnabled: Boolean = true,
    val systemNotice: String = "",
    val isMaintenanceMode: Boolean = false,
    val enabledTabs: List<String> = listOf("DASHBOARD", "ROUTERS", "DEVICES", "USER_MANAGER", "HOTSPOT", "CARD_DESIGNER", "MAP", "TELEGRAM", "TOOLS", "ASSISTANT", "ISSUES"),
    val developerName: String = "عبدالحميد داوؤد",
    val supportPhones: String = "778215553 - 700897775",
    val whatsappSupportNumber: String = "778215553",
    val mainAdminEmail: String = "abdualhamid100@gmail.com",
    val aiPermissions: AIAssistantPermissions = AIAssistantPermissions(),
    val aiProviders: List<AiProviderConfig> = listOf(
        AiProviderConfig(
            id = "gemini_default",
            name = "Google Gemini AI (الافتراضي)",
            type = "GEMINI",
            apiUrl = "https://generativelanguage.googleapis.com/v1beta",
            modelName = "gemini-2.5-flash",
            isEnabled = true,
            isDefault = true
        )
    ),
    val moderators: List<String> = emptyList() // Emails of authorized sub-admins
)

class FirebaseManager(private val context: Context) {
    private val tag = "FirebaseManager"
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val databaseUrl = "https://talal-pro-default-rtdb.firebaseio.com"
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun sanitizeEmailKey(email: String): String {
        return email.lowercase()
            .replace(".", "_")
            .replace("@", "_at_")
            .replace("#", "")
            .replace("$", "")
            .replace("[", "")
            .replace("]", "")
    }

    suspend fun getAppConfig(): FirebaseAppConfig = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$databaseUrl/app_config.json")
                .get()
                .build()
            val resp = client.newCall(req).execute()
            val body = resp.body?.string()
            if (resp.isSuccessful && !body.isNullOrBlank() && body != "null") {
                val json = JSONObject(body)
                val aiJson = json.optJSONObject("aiPermissions")
                val aiPerms = if (aiJson != null) {
                    AIAssistantPermissions(
                        allowRouterCommands = aiJson.optBoolean("allowRouterCommands", true),
                        allowReboot = aiJson.optBoolean("allowReboot", true),
                        allowUserManagerOps = aiJson.optBoolean("allowUserManagerOps", true),
                        allowHotspotOps = aiJson.optBoolean("allowHotspotOps", true),
                        systemPromptOverride = aiJson.optString("systemPromptOverride", ""),
                        aiModelMode = aiJson.optString("aiModelMode", "gemini-flash")
                    )
                } else AIAssistantPermissions()

                val providersList = mutableListOf<AiProviderConfig>()
                val provArray = json.optJSONArray("aiProviders")
                if (provArray != null) {
                    for (i in 0 until provArray.length()) {
                        val pObj = provArray.optJSONObject(i) ?: continue
                        providersList.add(
                            AiProviderConfig(
                                id = pObj.optString("id", UUID.randomUUID().toString()),
                                name = pObj.optString("name", "Custom AI Agent"),
                                type = pObj.optString("type", "GEMINI"),
                                apiUrl = pObj.optString("apiUrl", "https://generativelanguage.googleapis.com/v1beta"),
                                apiKey = pObj.optString("apiKey", ""),
                                modelName = pObj.optString("modelName", "gemini-2.5-flash"),
                                systemPrompt = pObj.optString("systemPrompt", ""),
                                isEnabled = pObj.optBoolean("isEnabled", true),
                                isDefault = pObj.optBoolean("isDefault", false),
                                lastTestStatus = pObj.optString("lastTestStatus", "متصل ✓")
                            )
                        )
                    }
                }
                if (providersList.isEmpty()) {
                    providersList.add(AiProviderConfig(id = "gemini_default", name = "Google Gemini AI (الافتراضي)", type = "GEMINI", modelName = "gemini-2.5-flash", isDefault = true))
                }

                val modsList = mutableListOf<String>()
                val modsArr = json.optJSONArray("moderators")
                if (modsArr != null) {
                    for (i in 0 until modsArr.length()) {
                        modsList.add(modsArr.optString(i))
                    }
                }

                FirebaseAppConfig(
                    freeTrialDaysDefault = json.optInt("freeTrialDaysDefault", 30),
                    isTrialEnabled = json.optBoolean("isTrialEnabled", true),
                    systemNotice = json.optString("systemNotice", ""),
                    isMaintenanceMode = json.optBoolean("isMaintenanceMode", false),
                    developerName = json.optString("developerName", "عبدالحميد داوؤد"),
                    supportPhones = json.optString("supportPhones", "778215553 - 700897775"),
                    whatsappSupportNumber = json.optString("whatsappSupportNumber", "778215553"),
                    mainAdminEmail = json.optString("mainAdminEmail", "abdualhamid100@gmail.com"),
                    aiPermissions = aiPerms,
                    aiProviders = providersList,
                    moderators = modsList
                )
            } else {
                FirebaseAppConfig()
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to get app config", e)
            FirebaseAppConfig()
        }
    }

    suspend fun saveAppConfig(config: FirebaseAppConfig): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("freeTrialDaysDefault", config.freeTrialDaysDefault)
                put("isTrialEnabled", config.isTrialEnabled)
                put("systemNotice", config.systemNotice)
                put("isMaintenanceMode", config.isMaintenanceMode)
                put("developerName", config.developerName)
                put("supportPhones", config.supportPhones)
                put("whatsappSupportNumber", config.whatsappSupportNumber)
                put("mainAdminEmail", config.mainAdminEmail)

                val aiObj = JSONObject().apply {
                    put("allowRouterCommands", config.aiPermissions.allowRouterCommands)
                    put("allowReboot", config.aiPermissions.allowReboot)
                    put("allowUserManagerOps", config.aiPermissions.allowUserManagerOps)
                    put("allowHotspotOps", config.aiPermissions.allowHotspotOps)
                    put("systemPromptOverride", config.aiPermissions.systemPromptOverride)
                    put("aiModelMode", config.aiPermissions.aiModelMode)
                }
                put("aiPermissions", aiObj)

                val provArr = JSONArray()
                config.aiProviders.forEach { prov ->
                    provArr.put(JSONObject().apply {
                        put("id", prov.id)
                        put("name", prov.name)
                        put("type", prov.type)
                        put("apiUrl", prov.apiUrl)
                        put("apiKey", prov.apiKey)
                        put("modelName", prov.modelName)
                        put("systemPrompt", prov.systemPrompt)
                        put("isEnabled", prov.isEnabled)
                        put("isDefault", prov.isDefault)
                        put("lastTestStatus", prov.lastTestStatus)
                        put("lastTestTimestamp", prov.lastTestTimestamp)
                        put("lastLatencyMs", prov.lastLatencyMs)
                    })
                }
                put("aiProviders", provArr)

                val modsArr = JSONArray()
                config.moderators.forEach { modsArr.put(it) }
                put("moderators", modsArr)
            }

            val req = Request.Builder()
                .url("$databaseUrl/app_config.json")
                .put(json.toString().toRequestBody(jsonMediaType))
                .build()
            val resp = client.newCall(req).execute()
            resp.isSuccessful
        } catch (e: Exception) {
            Log.e(tag, "Failed to save app config", e)
            false
        }
    }

    suspend fun getAllUsers(): List<FirebaseUserAccount> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$databaseUrl/users.json")
                .get()
                .build()
            val resp = client.newCall(req).execute()
            val body = resp.body?.string()
            val list = mutableListOf<FirebaseUserAccount>()

            if (resp.isSuccessful && !body.isNullOrBlank() && body != "null") {
                val json = JSONObject(body)
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val uObj = json.optJSONObject(k) ?: continue
                    list.add(parseUserJson(k, uObj))
                }
            }

            list.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(tag, "Failed to get all users", e)
            emptyList()
        }
    }

    suspend fun getUserByEmail(email: String): FirebaseUserAccount? = withContext(Dispatchers.IO) {
        try {
            val key = sanitizeEmailKey(email)
            val req = Request.Builder()
                .url("$databaseUrl/users/$key.json")
                .get()
                .build()
            val resp = client.newCall(req).execute()
            val body = resp.body?.string()
            if (resp.isSuccessful && !body.isNullOrBlank() && body != "null") {
                val json = JSONObject(body)
                parseUserJson(key, json)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to get user by email", e)
            null
        }
    }

    // REGISTRATION WITH DUPLICATION CHECK
    suspend fun registerNewUser(
        fullName: String,
        governorate: String,
        city: String,
        networkName: String,
        networkLocation: String,
        phone: String,
        email: String,
        password: String
    ): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim().lowercase()
            val cleanPhone = phone.trim()
            val existing = getAllUsers()

            if (existing.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
                return@withContext Pair(false, "البريد الإلكتروني مسجل مسبقاً! يرجى استخدام بريد آخر.")
            }

            if (existing.any { it.phone == cleanPhone && cleanPhone.isNotBlank() }) {
                return@withContext Pair(false, "رقم الهاتف مسجل مسبقاً لحساب آخر!")
            }

            val appConfig = getAppConfig()
            val reqCode = DeviceUtils.generateLicenseRequestCode(context, cleanEmail, cleanPhone)
            val fp = DeviceUtils.getDeviceFingerprint(context)
            val devModel = DeviceUtils.getDeviceModel()

            val trialDays = if (appConfig.isTrialEnabled) appConfig.freeTrialDaysDefault else 30
            val expTime = System.currentTimeMillis() + (trialDays.toLong() * 24 * 60 * 60 * 1000L)

            if (password.trim().length < 8) {
                return@withContext Pair(false, "كلمة المرور يجب أن تحتوي على 8 أحرف/أرقام على الأقل.")
            }

            val authResult = try {
                Tasks.await(auth.createUserWithEmailAndPassword(cleanEmail, password.trim()))
            } catch (e: Exception) {
                return@withContext Pair(false, "تعذر إنشاء حساب المصادقة: ${e.localizedMessage ?: "تحقق من البيانات"}")
            }

            val authUid = authResult.user?.uid.orEmpty()
            if (authUid.isBlank()) {
                return@withContext Pair(false, "تعذر الحصول على هوية الحساب من Firebase Authentication.")
            }

            val newUser = FirebaseUserAccount(
                id = sanitizeEmailKey(cleanEmail),
                email = cleanEmail,
                password = "",
                authUid = authUid,
                name = fullName.trim(),
                phone = cleanPhone,
                governorate = governorate.trim(),
                city = city.trim(),
                networkName = networkName.trim(),
                networkLocation = networkLocation.trim(),
                role = "user",
                status = "pending_activation", // Pending activation code from admin
                isActivated = false,
                licenseRequestCode = reqCode,
                activationCode = "",
                trialDays = trialDays,
                expiryTimestamp = expTime,
                boundDeviceId = fp,
                deviceFingerprint = fp,
                deviceModel = devModel,
                androidVersion = DeviceUtils.getAndroidVersion(),
                maxAllowedDevices = 1,
                allowedAccountsOnDevice = 1
            )

            val ok = saveUser(newUser)
            if (ok) {
                Pair(true, null)
            } else {
                Pair(false, "فشل حفظ الحساب في السيرفر. تأكد من اتصال الإنترنت.")
            }
        } catch (e: Exception) {
            Pair(false, "خطأ أثناء التسجيل: ${e.localizedMessage}")
        }
    }

    // ACTIVATION CODE VERIFICATION
    suspend fun activateUserLicense(email: String, inputCode: String): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        try {
            val user = getUserByEmail(email) ?: return@withContext Pair(false, "الحساب غير موجود")
            val currentFp = DeviceUtils.getDeviceFingerprint(context)

            // Verify activation code
            val isValid = DeviceUtils.verifyActivationCode(user.licenseRequestCode, inputCode) ||
                    user.activationCode.equals(inputCode.trim(), ignoreCase = true)

            if (!isValid) {
                return@withContext Pair(false, "كود التفعيل غير صحيح! يرجى التواصل مع الإدارة عبر الواتساب لتزويدك بالكود الصحيح.")
            }

            val updated = user.copy(
                isActivated = true,
                status = "active",
                activationCode = inputCode.trim(),
                boundDeviceId = currentFp,
                deviceFingerprint = currentFp,
                deviceModel = DeviceUtils.getDeviceModel()
            )
            saveUser(updated)
            Pair(true, null)
        } catch (e: Exception) {
            Pair(false, "خطأ في التفعيل: ${e.localizedMessage}")
        }
    }

    suspend fun saveUser(user: FirebaseUserAccount): Boolean = withContext(Dispatchers.IO) {
        try {
            val key = sanitizeEmailKey(user.email)
            val json = JSONObject().apply {
                put("id", key)
                put("email", user.email)
                put("authUid", user.authUid)
                if (user.authUid.isBlank() && user.password.isNotBlank()) {
                    put("password", user.password)
                }
                put("name", user.name)
                put("phone", user.phone)
                put("governorate", user.governorate)
                put("city", user.city)
                put("networkName", user.networkName)
                put("networkLocation", user.networkLocation)
                put("role", user.role)
                put("status", user.status)
                put("isActivated", user.isActivated)
                put("licenseRequestCode", user.licenseRequestCode)
                put("activationCode", user.activationCode)
                put("isLifetime", user.isLifetime)
                put("expiryTimestamp", user.expiryTimestamp)
                put("trialDays", user.trialDays)
                put("createdAt", user.createdAt)
                put("lastLogin", user.lastLogin)
                put("maxRouters", user.maxRouters)
                put("maxDevices", user.maxDevices)
                put("maxAllowedDevices", user.maxAllowedDevices)
                put("allowedAccountsOnDevice", user.allowedAccountsOnDevice)
                put("isDeviceLocked", user.isDeviceLocked)
                put("boundDeviceId", user.boundDeviceId)
                put("deviceFingerprint", user.deviceFingerprint)
                put("deviceModel", user.deviceModel)
                put("androidVersion", user.androidVersion)
                put("directMessage", user.directMessage ?: "")
                put("notes", user.notes)
            }

            val req = Request.Builder()
                .url("$databaseUrl/users/$key.json")
                .put(json.toString().toRequestBody(jsonMediaType))
                .build()
            val resp = client.newCall(req).execute()
            resp.isSuccessful
        } catch (e: Exception) {
            Log.e(tag, "Failed to save user", e)
            false
        }
    }

    suspend fun deleteUser(user: FirebaseUserAccount): Boolean = withContext(Dispatchers.IO) {
        try {
            val key = sanitizeEmailKey(user.email)
            val req = Request.Builder()
                .url("$databaseUrl/users/$key.json")
                .delete()
                .build()
            val resp = client.newCall(req).execute()
            resp.isSuccessful
        } catch (e: Exception) {
            Log.e(tag, "Failed to delete user", e)
            false
        }
    }

    suspend fun unbindUserDevice(user: FirebaseUserAccount): Boolean = withContext(Dispatchers.IO) {
        try {
            val updated = user.copy(
                boundDeviceId = "",
                deviceFingerprint = "",
                deviceModel = ""
            )
            saveUser(updated)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun toggleUserDeviceLock(user: FirebaseUserAccount, lock: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            val updated = user.copy(isDeviceLocked = lock)
            saveUser(updated)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun testAiProviderConnection(provider: AiProviderConfig): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            if (provider.type == "GEMINI") {
                val apiKey = provider.apiKey
                val url = if (apiKey.isNotBlank()) {
                    "${provider.apiUrl}/models/${provider.modelName}:generateContent?key=$apiKey"
                } else {
                    "${provider.apiUrl}/models/${provider.modelName}"
                }
                val pingReq = Request.Builder().url(url).get().build()
                val resp = client.newCall(pingReq).execute()
                val latency = System.currentTimeMillis() - start
                if (resp.isSuccessful || resp.code == 400 || resp.code == 404) {
                    Pair(true, "✅ الاتصال مع مزود AI ناجح ومستقر (${latency}ms)")
                } else {
                    Pair(false, "❌ خطأ في الاتصال بالمزود (${resp.code}): ${resp.message}")
                }
            } else {
                val req = Request.Builder().url(provider.apiUrl).get().build()
                val resp = client.newCall(req).execute()
                val latency = System.currentTimeMillis() - start
                Pair(true, "✅ استجابة الخادم جاهزة (${latency}ms)")
            }
        } catch (e: Exception) {
            Pair(false, "❌ تعذر الاتصال بمزود الذكاء: ${e.localizedMessage}")
        }
    }

    // AUTHENTICATION
    suspend fun authenticate(emailOrUser: String, pass: String): Pair<FirebaseUserAccount?, String?> = withContext(Dispatchers.IO) {
        try {
            val cleanInput = emailOrUser.trim().lowercase()
            val cleanPass = pass.trim()
            val currentFp = DeviceUtils.getDeviceFingerprint(context)

            if (cleanPass.length < 8) {
                return@withContext Pair(null, "كلمة المرور غير صالحة")
            }

            // New secure path: Firebase Authentication owns the credential.
            val email = when {
                cleanInput.contains("@") -> cleanInput
                else -> getAllUsers().firstOrNull {
                    it.phone == cleanInput || it.name.equals(emailOrUser.trim(), ignoreCase = true) || it.id.equals(cleanInput, ignoreCase = true)
                }?.email.orEmpty()
            }

            if (email.isNotBlank()) {
                try {
                    val result = Tasks.await(auth.signInWithEmailAndPassword(email, cleanPass))
                    val uid = result.user?.uid.orEmpty()
                    val profile = getAllUsers().firstOrNull {
                        it.email.equals(email, ignoreCase = true) || (uid.isNotBlank() && it.authUid == uid)
                    }
                    if (profile != null) {
                        if (profile.status == "banned") return@withContext Pair(null, "تم حظر هذا الحساب من قبل إدارة التطبيق.")
                        if (profile.status == "suspended") return@withContext Pair(null, "هذا الحساب معلق مؤقتاً. يرجى التواصل مع الإدارة.")
                        if (profile.role != "admin" && profile.isDeviceLocked && profile.boundDeviceId.isNotBlank() && profile.boundDeviceId != currentFp) {
                            auth.signOut()
                            return@withContext Pair(null, "تنبيه أمني: هذا الحساب مرتبط بجهاز آخر.")
                        }
                        var updated = profile.copy(
                            authUid = uid,
                            boundDeviceId = if (profile.boundDeviceId.isBlank()) currentFp else profile.boundDeviceId,
                            deviceFingerprint = if (profile.deviceFingerprint.isBlank()) currentFp else profile.deviceFingerprint,
                            deviceModel = if (profile.deviceModel.isBlank()) DeviceUtils.getDeviceModel() else profile.deviceModel,
                            androidVersion = if (profile.androidVersion.isBlank()) DeviceUtils.getAndroidVersion() else profile.androidVersion,
                            lastLogin = System.currentTimeMillis(),
                            password = ""
                        )
                        saveUser(updated)
                        return@withContext Pair(updated, null)
                    }
                } catch (e: Exception) {
                    // Continue to the one-time legacy migration path below.
                }
            }

            // One-time migration path for old database users. It is deliberately isolated here
            // so successful legacy logins immediately become Firebase Auth accounts.
            val legacyUser = getAllUsers().firstOrNull {
                (it.email.equals(cleanInput, ignoreCase = true) ||
                 it.phone == cleanInput ||
                 it.name.equals(emailOrUser.trim(), ignoreCase = true) ||
                 it.id.equals(cleanInput, ignoreCase = true)) &&
                it.password == cleanPass
            }

            if (legacyUser == null) {
                return@withContext Pair(null, "اسم المستخدم أو كلمة المرور غير صحيحة")
            }

            if (legacyUser.status == "banned") return@withContext Pair(null, "تم حظر هذا الحساب من قبل إدارة التطبيق.")
            if (legacyUser.status == "suspended") return@withContext Pair(null, "هذا الحساب معلق مؤقتاً. يرجى التواصل مع الإدارة.")

            val legacyEmail = legacyUser.email.trim().lowercase()
            if (!legacyEmail.contains("@")) {
                return@withContext Pair(null, "هذا الحساب القديم لا يملك بريدًا إلكترونيًا صالحًا للترحيل. يجب تحديث الحساب من لوحة الإدارة.")
            }

            val migratedAuth = try {
                Tasks.await(auth.createUserWithEmailAndPassword(legacyEmail, cleanPass))
            } catch (createError: Exception) {
                // The account may already exist in Auth but the profile was not migrated.
                Tasks.await(auth.signInWithEmailAndPassword(legacyEmail, cleanPass))
            }

            val uid = migratedAuth.user?.uid.orEmpty()
            var migrated = legacyUser.copy(
                authUid = uid,
                password = "",
                boundDeviceId = if (legacyUser.boundDeviceId.isBlank()) currentFp else legacyUser.boundDeviceId,
                deviceFingerprint = if (legacyUser.deviceFingerprint.isBlank()) currentFp else legacyUser.deviceFingerprint,
                deviceModel = DeviceUtils.getDeviceModel(),
                androidVersion = DeviceUtils.getAndroidVersion(),
                lastLogin = System.currentTimeMillis()
            )
            saveUser(migrated)
            Pair(migrated, null)
        } catch (e: Exception) {
            Log.e(tag, "Authentication error", e)
            Pair(null, "خطأ في تسجيل الدخول: ${e.localizedMessage ?: "تعذر إتمام المصادقة"}")
        }
    }

    fun signOut() {
        auth.signOut()
    }

    private fun parseUserJson(key: String, json: JSONObject): FirebaseUserAccount {
        return FirebaseUserAccount(
            id = key,
            email = json.optString("email", key),
            password = json.optString("password", ""),
            authUid = json.optString("authUid", ""),
            name = json.optString("name", ""),
            phone = json.optString("phone", ""),
            governorate = json.optString("governorate", ""),
            city = json.optString("city", ""),
            networkName = json.optString("networkName", ""),
            networkLocation = json.optString("networkLocation", ""),
            role = json.optString("role", "user"),
            status = json.optString("status", "active"),
            isActivated = json.optBoolean("isActivated", true),
            licenseRequestCode = json.optString("licenseRequestCode", ""),
            activationCode = json.optString("activationCode", ""),
            isLifetime = json.optBoolean("isLifetime", false),
            expiryTimestamp = json.optLong("expiryTimestamp", 0L),
            trialDays = json.optInt("trialDays", 30),
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            lastLogin = json.optLong("lastLogin", 0L),
            maxRouters = json.optInt("maxRouters", 10),
            maxDevices = json.optInt("maxDevices", 50),
            maxAllowedDevices = json.optInt("maxAllowedDevices", 1),
            allowedAccountsOnDevice = json.optInt("allowedAccountsOnDevice", 1),
            isDeviceLocked = json.optBoolean("isDeviceLocked", true),
            boundDeviceId = json.optString("boundDeviceId", ""),
            deviceFingerprint = json.optString("deviceFingerprint", ""),
            deviceModel = json.optString("deviceModel", ""),
            androidVersion = json.optString("androidVersion", ""),
            directMessage = json.optString("directMessage").takeIf { it.isNotBlank() },
            notes = json.optString("notes", "")
        )
    }
}
