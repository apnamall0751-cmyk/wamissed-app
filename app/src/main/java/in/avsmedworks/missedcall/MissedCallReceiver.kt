package in.avsmedworks.missedcall

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CallLog
import android.telephony.SmsManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.concurrent.thread

class MissedCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.intent.action.PHONE_STATE") return
        val state = intent.getStringExtra("state") ?: return
        if (state != "IDLE") return

        val pending = goAsync()
        thread {
            try {
                processLatestMissedCall(context)
            } finally {
                pending.finish()
            }
        }
    }

    private fun processLatestMissedCall(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE),
            "${CallLog.Calls.TYPE} = ?",
            arrayOf(CallLog.Calls.MISSED_TYPE.toString()),
            "${CallLog.Calls.DATE} DESC"
        ) ?: return

        var number = ""
        var callDate = 0L
        cursor.use {
            if (!it.moveToFirst()) return
            number = it.getString(0) ?: return
            callDate = it.getLong(2)
        }

        // Avoid acting on an old missed call when this receiver fires for an unrelated state change.
        if (System.currentTimeMillis() - callDate > 120_000L) return

        val prefs = context.getSharedPreferences("avs_config", Context.MODE_PRIVATE)
        val deviceId = prefs.getString("deviceId", "AVS-VIVEK-001") ?: "AVS-VIVEK-001"
        val token = prefs.getString("apiToken", "") ?: ""

        var smsStatus = "Permission missing"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val message = "आपकी कॉल प्राप्त नहीं हो पाई। अपॉइंटमेंट बुक करने के लिए लिंक खोलें: " +
                    "https://script.google.com/macros/s/AKfycbzFj_GB_zNmu7JcgTZy8xb-j6iJBXqxPnxu5knRRD5EGdf6M_5m6RRDCue8eNL-8OjX/exec"
                SmsManager.getDefault().sendTextMessage(number, null, message, null, null)
                smsStatus = "SMS attempted"
            } catch (e: Exception) {
                smsStatus = "SMS error: ${e.message}"
            }
        }

        if (token.isNotBlank()) {
            thread {
                try {
                    val details = JSONObject()
                        .put("patientNumber", number)
                        .put("smsStatus", smsStatus)
                        .put("sim", "Not identified")
                    Api.post(token, "missedCall", deviceId, details)
                } catch (_: Exception) {
                    // Logging failure should not stop the local notification/SMS attempt.
                }
            }
        }

        showWhatsAppNotification(context, number)
    }

    private fun showWhatsAppNotification(context: Context, number: String) {
        val channelId = "avs_missed_call"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Missed call alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val message = "नमस्ते, आपकी कॉल मिस हो गई थी। अपॉइंटमेंट के लिए यहाँ क्लिक करें: " +
            "https://script.google.com/macros/s/AKfycbzFj_GB_zNmu7JcgTZy8xb-j6iJBXqxPnxu5knRRD5EGdf6M_5m6RRDCue8eNL-8OjX/exec"
        val digits = number.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val whatsappUri = Uri.parse("https://wa.me/$digits?text=$encoded")
        val openWhatsApp = Intent(Intent.ACTION_VIEW, whatsappUri)
        val pendingIntent = PendingIntent.getActivity(
            context, 2001, openWhatsApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.sym_call_missed)
            .setContentTitle("AVS: Missed call")
            .setContentText("WhatsApp message तैयार है। भेजने के लिए टैप करें।")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
