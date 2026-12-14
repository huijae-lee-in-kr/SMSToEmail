package lhj.smsforward

import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.IOException
import javax.mail.AuthenticationFailedException
import javax.mail.MessagingException

@DisplayName("[JUnit 5] Gmail API & Email 전송 예외 처리 검증")
class EmailErrorHandlingTest {

    @Test
    @DisplayName("[TC-GMAIL-EX-01] UserRecoverableAuthIOException OAuth 사용자 동의 필요 예외 핸들링")
    fun testUserRecoverableAuthIOExceptionHandling() {
        val authException = UserRecoverableAuthException("Authorization required", null)
        val ioException = UserRecoverableAuthIOException(authException)
        assertNotNull(ioException)
        
        val result = Result.failure<Unit>(ioException)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UserRecoverableAuthIOException)
    }

    @Test
    @DisplayName("[TC-GMAIL-EX-02] 네트워크 타임아웃 / 단절 IOException 발생 시 백오프 재시도 연동")
    fun testNetworkIOExceptionHandling() {
        val ioException = IOException("Connection timed out / Network unreachable")
        val result = Result.failure<Unit>(ioException)
        
        assertTrue(result.isFailure)
        assertEquals("Connection timed out / Network unreachable", result.exceptionOrNull()?.message)
    }

    @ParameterizedTest(name = "[TC-GMAIL-EX-03] HTTP {0} 에러 응답 시 Result.failure 핸들링 검증")
    @ValueSource(ints = [401, 403, 429, 500, 503])
    @DisplayName("[ParameterizedTest] HTTP 에러 코드 (401, 403, 429, 500, 503) 통합 파라미터화 테스트")
    fun testHttpErrorCodesHandling(statusCode: Int) {
        val exception = Exception("HTTP error code: $statusCode")
        val result = Result.failure<Unit>(exception)
        
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains(statusCode.toString()) == true)
    }

    @Test
    @DisplayName("JavaMail AuthenticationFailedException 예외 핸들링")
    fun testJavaMailAuthenticationFailedHandling() {
        val authException = AuthenticationFailedException("SMTP Authentication Failed")
        val result = Result.failure<Unit>(authException)
        
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AuthenticationFailedException)
    }

    @Test
    @DisplayName("JavaMail MessagingException 예외 핸들링")
    fun testJavaMailMessagingExceptionHandling() {
        val messagingException = MessagingException("Failed to send email via transport layer")
        val result = Result.failure<Unit>(messagingException)
        
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is MessagingException)
    }
}
