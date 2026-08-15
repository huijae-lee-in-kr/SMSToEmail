package lhj.smsforward

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.DebugLog
import lhj.smsforward.db.History
import lhj.smsforward.db.DbUtil
import lhj.smsforward.db.SettingKeys

class SlackForwardWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    
    companion object {
        private const val TAG = "SlackForwardWorker"
    }

    override suspend fun doWork(): Result {
        val slackWebHook = inputData.getString("slackWebHook") ?: return Result.failure()
        val sender = inputData.getString("sender") ?: return Result.failure()
        val body = inputData.getString("body") ?: return Result.failure()
        val ruleNames = inputData.getString("ruleNames") ?: ""
        val timestamp = inputData.getLong("timestamp", System.currentTimeMillis())
        val maxRetryCount = inputData.getInt("retryCount", 1)

        val db = AppDatabase.getDatabase(applicationContext)
        return try {
            val slackMessage = "SMS 전달됨 (규칙: $ruleNames)\n발신: $sender\n내용: $body"
            val slackResult = SlackSender.sendToSlack(slackWebHook, slackMessage)
            
            addDebugLog(applicationContext, "SEND", "Slack 전송 결과 (Retry: $runAttemptCount): ${if (slackResult) "성공" else "실패"}", "규칙: $ruleNames")
            
            db.appDao().insertHistory(
                History(
                    type = "Slack",
                    ruleName = ruleNames,
                    timestamp = timestamp,
                    sender = sender,
                    body = body,
                    recipientEmail = "Slack WebHook",
                    isSuccess = slackResult,
                    errorMessage = if (slackResult) null else "Slack 전송 실패"
                )
            )

            if (slackResult) {
                Result.success()
            } else {
                if (runAttemptCount < maxRetryCount) Result.retry() else Result.failure()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in SlackForwardWorker", e)
            if (runAttemptCount < maxRetryCount) Result.retry() else Result.failure()
        }
    }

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
}
