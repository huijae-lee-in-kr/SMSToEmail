package lhj.smsforward

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.History

object ForwardingManager {
    private const val TAG = "ForwardingManager"
    
    // To prevent duplicate processing (e.g., both SMS Receiver and Notification Listener catch the same message)
    private val processedCache = mutableSetOf<String>()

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
        CoroutineScope(Dispatchers.IO).launch {
            val accountName = db.appDao().getSetting("google_account")
            val slackWebHook = db.appDao().getSetting("slack_webhook")
            val ruleSets = db.appDao().getAllRuleSetsWithDetails()
            val stamp = System.currentTimeMillis()
            
            val matchingRules = ruleSets.filter { ruleSet ->
                ruleSet.keywords.any { body.contains(it.word, ignoreCase = true) }
            }
            
            if (matchingRules.isEmpty()) {
                Log.d(TAG, "No matching rules for message from $sender")
                return@launch
            }

            // Send to Slack
            if (!slackWebHook.isNullOrBlank()) {
                val ruleNames = matchingRules.joinToString(", ") { it.ruleSet.name }
                val slackMessage = "SMS 전달됨 (규칙: $ruleNames)\n발신: $sender\n내용: $body"
                val slackResult = SlackSender.sendToSlack(slackWebHook, slackMessage)
                
                db.appDao().insertHistory(
                    History(
                        type = "Slack",
                        ruleName = ruleNames,
                        timestamp = stamp,
                        sender = sender,
                        body = body,
                        recipientEmail = "Slack WebHook",
                        isSuccess = slackResult,
                        errorMessage = if (slackResult) null else "Slack 전송 실패"
                    )
                )
            }

            // Send via Email
            if (!accountName.isNullOrBlank()) {
                val allRecipients = matchingRules.flatMap { it.recipients }.distinctBy { it.email }
                for (recipient in allRecipients) {
                    val ruleNames = matchingRules.filter { rule -> rule.recipients.any { it.email == recipient.email } }
                        .joinToString(", ") { it.ruleSet.name }
                        
                    val result = EmailSender.sendEmail(context, accountName, recipient.email, "Forwarded SMS from $sender", body)
                    
                    db.appDao().insertHistory(
                        History(
                            type = "Email",
                            ruleName = ruleNames,
                            timestamp = stamp,
                            sender = sender,
                            body = body,
                            recipientEmail = recipient.email,
                            isSuccess = result.isSuccess,
                            errorMessage = result.exceptionOrNull()?.message
                        )
                    )
                }
            }
        }
    }
}
