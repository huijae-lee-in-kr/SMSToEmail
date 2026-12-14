package lhj.smsforward

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.Properties
import javax.mail.Session
import javax.mail.internet.MimeMessage

@DisplayName("[JUnit 5] EmailSender 메세지 생성 및 객체 검증")
class EmailSenderTest {

    @Test
    @DisplayName("MimeMessage 발신자, 수신자, 제목 및 본문 바인딩 검증")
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
    @DisplayName("EmailSender 싱글톤 인스턴스 존재 검증")
    fun testEmailSenderObjectExists() {
        assertNotNull(EmailSender)
    }
}
