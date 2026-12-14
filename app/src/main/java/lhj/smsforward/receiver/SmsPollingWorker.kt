package lhj.smsforward.receiver

import android.content.Context
import android.provider.Telephony
import androidx.work.*
import lhj.smsforward.ForwardingManager
import java.util.concurrent.TimeUnit

class SmsPollingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        return try {
            val projection = arrayOf(
                Telephony.Sms.Inbox._ID,
                Telephony.Sms.Inbox.ADDRESS,
                Telephony.Sms.Inbox.BODY,
                Telephony.Sms.Inbox.DATE
            )
            // Query messages received in the last 15 minutes
            val fifteenMinutesAgo = System.currentTimeMillis() - (15 * 60 * 1000)
            val selection = "${Telephony.Sms.Inbox.DATE} > ?"
            val selectionArgs = arrayOf(fifteenMinutesAgo.toString())
            val sortOrder = "${Telephony.Sms.Inbox.DATE} DESC"

            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.BODY)

                while (cursor.moveToNext()) {
                    val sender = if (addressIdx != -1) cursor.getString(addressIdx) ?: "Unknown" else "Unknown"
                    val body = if (bodyIdx != -1) cursor.getString(bodyIdx) ?: "" else ""

                    if (body.isNotBlank()) {
                        ForwardingManager.checkAndForward(context, sender, body)
                    }
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun enqueuePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()

            val request = PeriodicWorkRequestBuilder<SmsPollingWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "SmsPollingWork",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
