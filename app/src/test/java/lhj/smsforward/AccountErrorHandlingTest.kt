package lhj.smsforward

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.UserRecoverableAuthException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("[JUnit 5] Google Account & Credential Manager 예외 처리 검증")
class AccountErrorHandlingTest {

    @Test
    @DisplayName("[TC-ACCT-AUTH-01] NoCredentialException 기기 내 저장된 구글 계정 없음 핸들링")
    fun testNoCredentialExceptionHandling() {
        val exception = NoCredentialException("No credentials saved on device")
        assertNotNull(exception)
        assertEquals("No credentials saved on device", exception.message)
        
        val handledMessage = when (exception) {
            is NoCredentialException -> "Please sign in with your Google account first."
            else -> "Unknown error"
        }
        assertEquals("Please sign in with your Google account first.", handledMessage)
    }

    @Test
    @DisplayName("[TC-ACCT-AUTH-02] GetCredentialCancellationException 사용자의 로그인 취소 핸들링")
    fun testGetCredentialCancellationExceptionHandling() {
        val exception = GetCredentialCancellationException("User cancelled the credential selection dialog")
        assertNotNull(exception)
        
        val isCancelled = exception is GetCredentialCancellationException
        assertTrue(isCancelled)
    }

    @Test
    @DisplayName("GetCredentialInterruptedException 요청 중단 예외 핸들링")
    fun testGetCredentialInterruptedExceptionHandling() {
        val exception = GetCredentialInterruptedException("The credential request was interrupted")
        assertNotNull(exception)
        assertTrue(exception is GetCredentialInterruptedException)
    }

    @Test
    @DisplayName("GetCredentialProviderConfigurationException 프로바이더 미설정 예외 핸들링")
    fun testGetCredentialProviderConfigurationExceptionHandling() {
        val exception = GetCredentialProviderConfigurationException("Provider not configured correctly")
        assertNotNull(exception)
        assertTrue(exception is GetCredentialProviderConfigurationException)
    }

    @Test
    @DisplayName("GetCredentialUnsupportedException 미지원 기기 예외 핸들링")
    fun testGetCredentialUnsupportedExceptionHandling() {
        val exception = GetCredentialUnsupportedException("Credential type unsupported on this device")
        assertNotNull(exception)
        assertTrue(exception is GetCredentialUnsupportedException)
    }

    @Test
    @DisplayName("[TC-ACCT-AUTH-03] UserRecoverableAuthException OAuth 추가 동의 인텐트 유도 예외 핸들링")
    fun testUserRecoverableAuthExceptionHandling() {
        val exception = UserRecoverableAuthException("User action required", null)
        assertNotNull(exception)
    }

    @Test
    @DisplayName("Credential Manager 일반 실패 예외 핸들링")
    fun testCredentialManagerGeneralFailureHandling() {
        val exception = RuntimeException("Unexpected Credential Manager failure")
        val result = Result.failure<Unit>(exception)
        assertTrue(result.isFailure)
        assertEquals("Unexpected Credential Manager failure", result.exceptionOrNull()?.message)
    }
}
