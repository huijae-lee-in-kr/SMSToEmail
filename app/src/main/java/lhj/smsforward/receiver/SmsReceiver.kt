package lhj.smsforward.receiver

import android.content.Context
import android.content.Intent
import android.provider.Telephony
import lhj.smsforward.ForwardingManager

class SmsReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (sms in messages) {
                val body = sms.displayMessageBody
                val sender = sms.displayOriginatingAddress ?: "Unknown"
                
                ForwardingManager.checkAndForward(context, sender, body)
            }
        }
    }
}
