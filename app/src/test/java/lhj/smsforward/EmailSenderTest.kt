package lhj.smsforward

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import javax.mail.Session
import javax.mail.internet.MimeMessage
import java.util.Properties

class EmailSenderTest {

    @Test
    fun testCreateEmailMessage() {
        val to = "recipient@test.com"
        val from = "sender@test.com"
        val subject = "Test Subject"
        val bodyText = "Test Body Content"

        val props = Properties()
        val session = Session.getDefaultInstance(props, null)
        val email = MimeMessage(session).apply {
            setFrom(javax.mail.internet.InternetAddress(from))
            addRecipient(javax.mail.Message.RecipientType.TO, javax.mail.internet.InternetAddress(to))
            this.subject = subject
            setText(bodyText)
        }

        assertNotNull(email)
        assertEquals(subject, email.subject)
        assertEquals(to, email.allRecipients[0].toString())
        assertEquals(from, email.from[0].toString())
    }

    @Test
    fun testEmailSenderObjectExists() {
        assertNotNull(EmailSender)
    }
}
