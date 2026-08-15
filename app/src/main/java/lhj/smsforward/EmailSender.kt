package lhj.smsforward

import android.content.Context
import android.util.Base64
import android.util.Log
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.gmail.Gmail
import com.google.api.services.gmail.model.Message
import java.io.ByteArrayOutputStream
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

object EmailSender {
    private const val TAG = "EmailSender"

    fun sendEmail(
        context: Context,
        accountName: String,
        to: String,
        subject: String,
        body: String,
        useSmtp: Boolean = false,
        appPassword: String? = null
    ): Result<Unit> {
        if (useSmtp && !appPassword.isNullOrBlank()) {
            return sendEmailViaSmtp(accountName, appPassword, to, subject, body)
        }

        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf("https://www.googleapis.com/auth/gmail.send")
        ).setSelectedAccountName(accountName)

        val service = Gmail.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("SMSForward").build()

        return try {
            val mimeMessage = createEmail(to, accountName, subject, body)
            val message = createMessageWithEmail(mimeMessage)
            service.users().messages().send("me", message).execute()
            Log.d(TAG, "Email sent successfully via Gmail API to $to")
            Result.success(Unit)
        } catch (e: UserRecoverableAuthIOException) {
            Log.e(TAG, "UserRecoverableAuthIOException: Authorization required.", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending email via Gmail API", e)
            Result.failure(e)
        }
    }

    private fun sendEmailViaSmtp(
        fromEmail: String,
        appPassword: String,
        to: String,
        subject: String,
        body: String
    ): Result<Unit> {
        return try {
            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.host", "smtp.gmail.com")
                put("mail.smtp.port", "587")
            }

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(fromEmail, appPassword)
                }
            })

            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(fromEmail))
                setRecipients(javax.mail.Message.RecipientType.TO, InternetAddress.parse(to))
                setSubject(subject)
                setText(body)
            }

            Transport.send(message)
            Log.d(TAG, "Email sent successfully via SMTP to $to")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending email via SMTP", e)
            Result.failure(e)
        }
    }

    private fun createEmail(to: String, from: String, subject: String, bodyText: String): MimeMessage {
        val props = Properties()
        val session = Session.getDefaultInstance(props, null)
        val email = MimeMessage(session)
        email.setFrom(InternetAddress(from))
        email.addRecipient(javax.mail.Message.RecipientType.TO, InternetAddress(to))
        email.subject = subject
        email.setText(bodyText)
        return email
    }

    private fun createMessageWithEmail(content: MimeMessage): Message {
        val buffer = ByteArrayOutputStream()
        content.writeTo(buffer)
        val bytes = buffer.toByteArray()
        val encodedEmail = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val message = Message()
        message.raw = encodedEmail
        return message
    }
}
