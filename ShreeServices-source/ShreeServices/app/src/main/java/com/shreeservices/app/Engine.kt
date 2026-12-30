package com.shreeservices.app

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import java.time.*
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton class ReplyEngine @Inject constructor(private val dao: ShreeDao, @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context) {
    private fun startToday(): Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun allowed(times: List<Long>, mode: String, now: Long): Boolean {
        val today = startToday()
        return when(mode) {
            "Every Call" -> true
            "Once Daily" -> times.none { it >= today }
            "Twice Daily" -> times.count { it >= today } < 2
            "Once Weekly" -> times.none { it >= now - 7L*86400000 }
            "Once Monthly" -> times.none { it >= now - 30L*86400000 }
            "Only Once Ever" -> times.isEmpty()
            else -> false
        }
    }
    suspend fun used(channel: String) = dao.countSince(channel, startToday())
    suspend fun process(channel: String, number: String, trigger: String) {
        if (!number.matches(Regex("\\+?[0-9]{8,15}"))) return
        val prefs = context.store.data.first()
        val prefix = if (channel == "sms") "sms" else "wa"
        val on = prefs[if(channel=="sms") Keys.smsOn else Keys.waOn] ?: false
        if (!on || prefs[Keys.accepted] != true) return
        val enabled = when (channel to trigger) {
            "sms" to "incoming" -> prefs[Keys.smsIncoming] ?: false
            "sms" to "outgoing" -> prefs[Keys.smsOutgoing] ?: false
            "sms" to "missed" -> prefs[Keys.smsMissed] ?: false
            "wa" to "incoming" -> prefs[Keys.waIncoming] ?: false
            "wa" to "outgoing" -> prefs[Keys.waOutgoing] ?: false
            "wa" to "missed" -> prefs[Keys.waMissed] ?: false
            else -> false
        }
        if (!enabled || dao.contains("${prefix}_blocked", number) > 0) return
        if (prefs[if(channel=="sms") Keys.smsUnknown else Keys.waUnknown] == true) return // Fail closed: no reliable contact matching without explicit contact selection.
        if (prefs[if(channel=="sms") Keys.smsAsk else Keys.waAsk] != false) return // Approval UI is not implemented; do not silently send.
        if (prefs[Keys.premium] != true && used(channel) >= 5) return
        val now = System.currentTimeMillis()
        if (!allowed(dao.sentTimes(channel, number), prefs[if(channel=="sms") Keys.smsFrequency else Keys.waFrequency] ?: "Once Daily", now)) return
        val msg = prefs[if(channel=="sms") Keys.smsText else Keys.waText] ?: ""
        if (msg.isBlank()) return
        if (channel == "sms") {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return
            val manager = context.getSystemService(SmsManager::class.java)
            val parts = manager.divideMessage(msg)
            manager.sendMultipartTextMessage(number, null, parts, null, null)
            dao.record(ReplyRecord(channel=channel, number=number, sentAt=now)) // attempted sends, not delivery confirmations
        } else {
            // WhatsApp intentionally uses user-confirmed compose flow; third-party UI auto-clicking is not reliable.
            val pkg = if(prefs[Keys.waBusiness] == true) "com.whatsapp.w4b" else "com.whatsapp"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=${Uri.encode(number.trimStart('+'))}&text=${Uri.encode(msg)}"))
                .setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // Background activity launches are restricted: trigger via an explicit foreground user action instead.
        }
    }
}
object DeviceCode {
    fun get(context: Context): String {
        val id = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
        val bytes = java.security.MessageDigest.getInstance("SHA-256").digest("ShreeServices:$id".toByteArray())
        val hex = bytes.take(5).joinToString("") { "%02X".format(it) }
        return "SS-${hex.take(4)}-${hex.drop(4)}"
    }
}
