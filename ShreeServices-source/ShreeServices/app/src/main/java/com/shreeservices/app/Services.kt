package com.shreeservices.app

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint class PhoneStateReceiver: BroadcastReceiver() {
    @Inject lateinit var engine: ReplyEngine
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        // Android 10+ often withholds incoming numbers from ordinary apps.
        // Never infer a recipient or send without a verified number.
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state != TelephonyManager.EXTRA_STATE_RINGING) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { engine.process("sms", number, "incoming"); engine.process("wa", number, "incoming") }
            finally { pending.finish() }
        }
    }
}
class SmsReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // SMS blocking requires default SMS app role; intentionally no interception.
    }
}
class WhatsAppAccessibilityService: AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no unattended UI interaction. Enable only after separate disclosure
        // and add a tightly scoped, user-confirmed assistive flow after policy review.
    }
    override fun onInterrupt() = Unit
}
