package lhj.smsforward

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SlackSender {
    private const val TAG = "SlackSender"

    suspend fun sendToSlack(webHookUrl: String, message: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL(webHookUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")

            val jsonBody = JSONObject().apply {
                put("text", message)
            }

            connection.outputStream.use { os ->
                os.write(jsonBody.toString().toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                Log.d(TAG, "Slack message sent successfully")
                true
            } else {
                Log.e(TAG, "Failed to send Slack message. Response code: $responseCode")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending Slack message", e)
            false
        }
    }
}
