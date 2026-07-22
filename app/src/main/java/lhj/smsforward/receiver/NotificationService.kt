package lhj.smsforward.receiver

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import lhj.smsforward.ForwardingManager

class NotificationService : NotificationListenerService() {
    companion object {
        private const val TAG = "NotificationService"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        
        // SMS related apps (common ones)
        val isSmsApp = packageName.contains("messaging") || 
                       packageName.contains("mms") || 
                       packageName.contains("sms") || 
                       packageName == "com.samsung.android.messaging" || 
                       packageName == "com.google.android.apps.messaging"

        if (!isSmsApp) return

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) // Often the sender
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() // Often the body

        if (title != null && text != null) {
            Log.d(TAG, "SMS Notification detected from $packageName: $title - $text")
            ForwardingManager.checkAndForward(applicationContext, title, text)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Not needed for now
    }
}
