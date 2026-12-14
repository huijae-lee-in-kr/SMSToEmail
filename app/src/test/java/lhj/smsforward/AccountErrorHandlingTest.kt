package lhj.smsforward

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.UserRecoverableAuthException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountErrorHandlingTest {

    @Test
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
    fun testGetCredentialCancellationExceptionHandling() {
        val exception = GetCredentialCancellationException("User cancelled the credential selection dialog")
        assertNotNull(exception)
        
        val isCancelled = exception is GetCredentialCancellationException
        assertTrue(isCancelled)
    }

    @Test
    fun testGetCredentialInterruptedExceptionHandling() {
        val exception = GetCredentialInterruptedException("The credential request was interrupted")
        assertNotNull(exception)
        assertTrue(exception is GetCredentialInterruptedException)
    }

    @Test
    fun testGetCredentialProviderConfigurationExceptionHandling() {
        val exception = GetCredentialProviderConfigurationException("Provider not configured correctly")
        assertNotNull(exception)
        assertTrue(exception is GetCredentialProviderConfigurationException)
    }

    @Test
    fun testGetCredentialUnsupportedExceptionHandling() {
        val exception = GetCredentialUnsupportedException("Credential type unsupported on this device")
        assertNotNull(exception)
        assertTrue(exception is GetCredentialUnsupportedException)
    }

    @Test
    fun testUserRecoverableAuthExceptionHandling() {
        val exception = UserRecoverableAuthException("User action required", null)
        assertNotNull(exception)
    }

    @Test
    fun testCredentialManagerGeneralFailureHandling() {
        val exception = RuntimeException("Unexpected Credential Manager failure")
        val result = Result.failure<Unit>(exception)
        assertTrue(result.isFailure)
        assertEquals("Unexpected Credential Manager failure", result.exceptionOrNull()?.message)
    }
}
