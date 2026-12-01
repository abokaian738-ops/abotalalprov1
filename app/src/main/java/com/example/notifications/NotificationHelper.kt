package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AlertSeverity

object NotificationHelper {

    const val CHANNEL_ALERTS_ID = "abotalal_alerts_channel"
    const val CHANNEL_MESSAGES_ID = "abotalal_messages_channel"
    const val CHANNEL_LIVE_MONITOR_ID = "abotalal_live_monitor_channel"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                "تنبيهات وأعطال الشبكة - ABOTALAL CARDS",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات انقطاع الراوترات وتوقف الأجهزة والأبراج ودخول الكروت"
                enableVibration(true)
            }

            val messagesChannel = NotificationChannel(
                CHANNEL_MESSAGES_ID,
                "إشعارات النظام والراوترات - ABOTALAL CARDS",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات حالة الراوترات والمزامنة والنسخ الاحتياطي"
                enableVibration(true)
            }

            val liveMonitorChannel = NotificationChannel(
                CHANNEL_LIVE_MONITOR_ID,
                "المراقبة المباشرة للراوتر - ABOTALAL CARDS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار مستمر لعرض استهلاك المعالج والذاكرة والمتصلين لحظياً"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(alertsChannel)
            manager?.createNotificationChannel(messagesChannel)
            manager?.createNotificationChannel(liveMonitorChannel)
        }
    }

    fun showSystemNotification(
        context: Context,
        title: String,
        message: String,
        severity: AlertSeverity = AlertSeverity.INFO,
        notificationId: Int = (System.currentTimeMillis() % 100000).toInt()
    ) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
                .setSmallIcon(R.drawable.ic_notif_router)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun showAdminDirectMessageNotification(
        context: Context,
        message: String,
        notificationId: Int = 9999
    ) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_MESSAGES_ID)
                .setSmallIcon(R.drawable.ic_notif_router)
                .setContentTitle("إشعار من ABOTALAL CARDS")
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun showNewCardLoginNotification(
        context: Context,
        cardCode: String,
        profileName: String,
        systemLabel: String,
        deviceType: String,
        routerName: String,
        ipAddress: String,
        macAddress: String,
        notificationId: Int
    ) {
        try {
            createNotificationChannels(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val isUserMan = systemLabel.contains("يوزرمانجر") || systemLabel.contains("UserManager", ignoreCase = true)
            val badgeTextColor = if (isUserMan) Color.parseColor("#93C5FD") else Color.parseColor("#6EE7B7")

            val compactViews = RemoteViews(context.packageName, R.layout.notification_user_login_compact).apply {
                setTextViewText(R.id.notif_login_compact_title, "دخول كرت جديد • $routerName")
                setTextViewText(R.id.notif_login_compact_system, systemLabel)
                setTextColor(R.id.notif_login_compact_system, badgeTextColor)
                setTextViewText(
                    R.id.notif_login_compact_summary,
                    "الكرت: $cardCode • الفئة: $profileName • الجهاز: $deviceType"
                )
            }

            val expandedViews = RemoteViews(context.packageName, R.layout.notification_user_login).apply {
                setTextViewText(R.id.notif_login_header, "دخول مستخدم جديد للشبكة")
                setTextViewText(R.id.notif_login_router_info, "الراوتر: $routerName")
                setTextViewText(R.id.notif_login_system_badge, systemLabel)
                setTextColor(R.id.notif_login_system_badge, badgeTextColor)
                setTextViewText(R.id.notif_login_card_code, cardCode)
                setTextViewText(R.id.notif_login_profile, profileName.ifBlank { "افتراضي" })
                setTextViewText(R.id.notif_login_device, deviceType.ifBlank { "جهاز متصل" })
                val footer = buildString {
                    if (ipAddress.isNotBlank()) append("IP: $ipAddress")
                    if (macAddress.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("MAC: $macAddress")
                    }
                    if (isEmpty()) append("ABOTALAL CARDS • مراقبة الدخول")
                }
                setTextViewText(R.id.notif_login_footer, footer)
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
                .setSmallIcon(R.drawable.ic_notif_router)
                .setContentTitle("دخول كرت جديد ($systemLabel): $cardCode")
                .setContentText("الفئة: $profileName • الجهاز: $deviceType • الراوتر: $routerName")
                .setCustomContentView(compactViews)
                .setCustomBigContentView(expandedViews)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }
}
