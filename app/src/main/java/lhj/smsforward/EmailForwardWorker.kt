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

class EmailForwardWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    
    companion object {
        private const val TAG = "EmailForwardWorker"
    }

    override suspend fun doWork(): Result {
        val accountName = inputData.getString("accountName") ?: return Result.failure()
        val recipientEmail = inputData.getString("recipientEmail") ?: return Result.failure()
        val sender = inputData.getString("sender") ?: return Result.failure()
        val body = inputData.getString("body") ?: return Result.failure()
        val ruleNames = inputData.getString("ruleNames") ?: ""
        val timestamp = inputData.getLong("timestamp", System.currentTimeMillis())
        val maxRetryCount = inputData.getInt("retryCount", 1)

        val db = AppDatabase.getDatabase(applicationContext)
        return try {
            val useSmtp = DbUtil.getBooleanSetting(applicationContext, SettingKeys.USE_SMTP)
            val appPassword = DbUtil.getStringSetting(applicationContext, SettingKeys.APP_PASSWORD)
            
            val result = EmailSender.sendEmail(
                applicationContext, 
                accountName, 
                recipientEmail, 
                "Forwarded SMS from $sender", 
                body,
                useSmtp,
                appPassword
            )
            
            val isSuccess = result.isSuccess
            val errorMessage = result.exceptionOrNull()?.message

            addDebugLog(applicationContext, "SEND", "Email 전송 결과 (SMTP: $useSmtp, Retry: $runAttemptCount): ${if (isSuccess) "성공" else "실패"}",
                "수신자: $recipientEmail\n에러: ${errorMessage ?: "없음"}")

            db.appDao().insertHistory(
                History(
                    type = "Email",
                    ruleName = ruleNames,
                    timestamp = timestamp,
                    sender = sender,
                    body = body,
                    recipientEmail = recipientEmail,
                    isSuccess = isSuccess,
                    errorMessage = errorMessage
                )
            )

            if (isSuccess) {
                Result.success()
            } else {
                if (runAttemptCount < maxRetryCount) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in EmailForwardWorker", e)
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
