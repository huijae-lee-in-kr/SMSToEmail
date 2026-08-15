package lhj.smsforward

import android.content.Context
import android.util.Log
import androidx.work.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.DebugLog
import lhj.smsforward.db.DbUtil
import lhj.smsforward.db.SettingKeys
import java.util.concurrent.TimeUnit

object ForwardingManager {
    private const val TAG = "ForwardingManager"
    
    // To prevent duplicate processing (e.g., both SMS Receiver and Notification Listener catch the same message)
    private val processedCache = mutableSetOf<String>()

    private suspend fun addDebugLog(context: Context, tag: String, message: String, details: String? = null) {
        val debugEnabled = DbUtil.getBooleanSetting(context, SettingKeys.DEBUG_ENABLED)
        if (debugEnabled) {
            val db = AppDatabase.getDatabase(context)
            db.appDao().insertDebugLog(
                DebugLog(
                    timestamp = System.currentTimeMillis(),
                    tag = tag,
                    message = message,
                    details = details
                )
            )
        }
    }

    fun checkAndForward(context: Context, sender: String, body: String) {
        val cacheKey = "${sender}_${body}"
        synchronized(processedCache) {
            if (processedCache.contains(cacheKey)) {
                Log.d(TAG, "Duplicate message detected, skipping: $sender")
                return
            }
            processedCache.add(cacheKey)
            // Limit cache size
            if (processedCache.size > 50) {
                processedCache.remove(processedCache.first())
            }
        }

        val db = AppDatabase.getDatabase(context)
        val workManager = WorkManager.getInstance(context)

        CoroutineScope(Dispatchers.IO).launch {
            addDebugLog(context, "MONITOR", "메시지 수신됨", "발신: $sender\n내용: $body")
            
            val accountName = DbUtil.getStringSetting(context, SettingKeys.GOOGLE_ACCOUNT)
            val slackWebHook = DbUtil.getStringSetting(context, SettingKeys.SLACK_WEBHOOK)
            val retryCount = DbUtil.getIntSetting(context, SettingKeys.RETRY_COUNT, 1)
            val ruleSets = db.appDao().getAllRuleSetsWithDetails()
            val stamp = System.currentTimeMillis()
            
            val matchingRules = ruleSets.filter { ruleSet ->
                ruleSet.keywords.any { body.contains(it.word, ignoreCase = true) }
            }
            
            if (matchingRules.isEmpty()) {
                Log.d(TAG, "No matching rules for message from $sender")
                addDebugLog(context, "FILTER", "일치하는 규칙 없음", "발신: $sender")
                return@launch
            }

            val ruleNames = matchingRules.joinToString(", ") { it.ruleSet.name }
            addDebugLog(context, "FILTER", "규칙 일치함: $ruleNames", "발신: $sender")

            // Send to Slack via WorkManager
//            if (!slackWebHook.isNullOrBlank()) {
//                val slackData = workDataOf(
//                    "slackWebHook" to slackWebHook,
//                    "sender" to sender,
//                    "body" to body,
//                    "ruleNames" to ruleNames,
//                    "timestamp" to stamp,
//                    "retryCount" to retryCount
//                )
//
//                val slackWorkRequest = OneTimeWorkRequestBuilder<SlackForwardWorker>()
//                    .setInputData(slackData)
//                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
//                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
//                    .build()
//
//                workManager.enqueue(slackWorkRequest)
//            }

            // Send via Email via WorkManager
            if (!accountName.isNullOrBlank()) {
                val allRecipients = matchingRules.flatMap { it.recipients }.distinctBy { it.email }
                for (recipient in allRecipients) {
                    val ruleNamesForRecipient = matchingRules.filter { rule -> rule.recipients.any { it.email == recipient.email } }
                        .joinToString(", ") { it.ruleSet.name }
                        
                    val emailData = workDataOf(
                        "accountName" to accountName,
                        "recipientEmail" to recipient.email,
                        "sender" to sender,
                        "body" to body,
                        "ruleNames" to ruleNamesForRecipient,
                        "timestamp" to stamp,
                        "retryCount" to retryCount
                    )

                    val emailWorkRequest = OneTimeWorkRequestBuilder<EmailForwardWorker>()
                        .setInputData(emailData)
                        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                        .build()

                    workManager.enqueue(emailWorkRequest)
                }
            }
        }
    }
}
