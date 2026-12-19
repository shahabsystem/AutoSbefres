package ir.hamed.autosferes

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "autosferes_monitor"
private const val NOTIFICATION_ID = 4107
private const val PREFS = "autosferes_settings"
private const val KEY_ENABLED = "sms_monitor_enabled"

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        val sender = messages.firstOrNull()?.originatingAddress ?: "Unknown sender"
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = AutoSferesDatabase.get(context)
                val matches = db.forwardRuleDao().getEnabledRules().filter { rule ->
                    rule.keyword.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        .any { keyword -> body.contains(keyword, ignoreCase = true) }
                }
                if (matches.isEmpty()) {
                    db.activityLogDao().insert(ActivityLogEntity(
                        createdAt = timestamp, eventType = "SMS_RECEIVED_NO_MATCH",
                        title = "پیامک جدید دریافت شد", details = "فرستنده: $sender · بدون تطبیق با قوانین فعال",
                        senderLabel = sender, status = "INFO"
                    ))
                } else {
                    matches.forEach { rule ->
                        db.activityLogDao().insert(ActivityLogEntity(
                            createdAt = timestamp, eventType = "SMS_MATCHED",
                            title = "پیامک مطابق قانون: ${rule.name}",
                            details = "فرستنده: $sender\nمتن پیام: $body\nوضعیت: در انتظار بررسی دستی",
                            ruleName = rule.name, senderLabel = sender, status = "PENDING"
                        ))
                    }
                    MonitorNotifications.notifyMatched(context, matches.size)
                }
            } catch (e: Exception) {
                runCatching {
                    AutoSferesDatabase.get(context).activityLogDao().insert(ActivityLogEntity(
                        eventType = "SMS_PROCESSING_ERROR", title = "خطا در پردازش پیامک",
                        details = "پردازش پیامک با خطا روبه‌رو شد", status = "FAILED",
                        errorMessage = e.message ?: e.javaClass.simpleName
                    ))
                }
            } finally { pending.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)
        val hasSms = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        if (enabled && hasSms) runCatching { MonitorService.start(context) }
    }
}

class MonitorService : Service() {
    override fun onCreate() { super.onCreate(); MonitorNotifications.createChannel(this) }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = MonitorNotifications.status(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else startForeground(NOTIFICATION_ID, notification)
        return START_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { super.onDestroy() }
    companion object {
        fun start(context: Context) {
            val i = Intent(context, MonitorService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
        }
        fun stop(context: Context) { context.stopService(Intent(context, MonitorService::class.java)) }
    }
}

private object MonitorNotifications {
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "وضعیت پایش پیامک", NotificationManager.IMPORTANCE_LOW))
        }
    }
    fun status(context: Context): Notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("autoSferes فعال است")
        .setContentText("پایش پیامک‌های دریافتی و تطبیق با قوانین فعال")
        .setOngoing(true).setOnlyAlertOnce(true).build()
    fun notifyMatched(context: Context, count: Int) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("پیامک مطابق قانون پیدا شد")
            .setContentText("$count مورد برای بررسی دستی در تاریخچه ثبت شد")
            .setAutoCancel(true).build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID + 1, notification)
    }
}
