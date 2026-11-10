package lhj.smsforward.account

import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lhj.smsforward.db.DbUtil
import lhj.smsforward.db.SettingKeys

class CustomAccountManager (
    private val activity: FragmentActivity,
    private val authLauncher: ActivityResultLauncher<Intent>,
    private val onLoginFailed: ((String) -> Unit)? = null,
    private val onAccountConfigured: () -> Unit = {}
){

    fun pickAccount() {
        val clientId = GoogleAuthHelper.CLIENT_WEB_ID
        val credentialManager = CredentialManager.create(activity)

        val googleIdOption: GetGoogleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .build()

        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(
            serverClientId = clientId
        ).build()

        val request: GetCredentialRequest = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .addCredentialOption(signInWithGoogleOption)
            .build()

        activity.lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(
                    request = request,
                    context = activity,
                )
                val credential = result.credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val accountName = googleIdTokenCredential.id

                    saveAccountToDb(accountName)
                    Toast.makeText(activity, "로그인 완료: $accountName", Toast.LENGTH_SHORT).show()
                    authorizeAccount(accountName)
                } else if (credential is GoogleIdTokenCredential) {
                    val email = credential.id
                    saveAccountToDb(email)
                    Toast.makeText(activity, "로그인 완료: $email", Toast.LENGTH_SHORT).show()
                    authorizeAccount(email)
                }
            } catch (e: NoCredentialException) {
                Log.e("CustomAccountManager", "No credentials available", e)
                val msg = "기기에 등록된 Google 계정이 없습니다. 계정을 추가해 주세요."
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                onLoginFailed?.invoke(msg)
            } catch (e: GetCredentialCancellationException) {
                Log.e("CustomAccountManager", "Credential retrieval cancelled", e)
                val msg = "로그인이 취소되었습니다."
                Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
                onLoginFailed?.invoke(msg)
            } catch (e: GetCredentialException) {
                Log.e("CustomAccountManager", "Credential Manager failed", e)
                val msg = "로그인 실패: ${e.message}"
                Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
                onLoginFailed?.invoke(msg)
            }
        }
    }

    fun authorizeAccount(accountName: String) {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            val credential = GoogleAccountCredential.usingOAuth2(
                activity.applicationContext,
                listOf("https://www.googleapis.com/auth/gmail.send")
            )
            credential.selectedAccountName = accountName

            try {
                credential.getToken()
                withContext(Dispatchers.Main) {
                    Toast.makeText(activity, "이메일 발송 권한 확인됨", Toast.LENGTH_SHORT).show()
                    onAccountConfigured()
                }
            } catch (e: UserRecoverableAuthException) {
                withContext(Dispatchers.Main) {
                    authLauncher.launch(e.intent)
                }
            } catch (e: Exception) {
                Log.e("AccountManager", "Error during authorization", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(activity, "권한 확인 중 오류: ${e.message}", Toast.LENGTH_LONG).show()
                }
                clearAccountDb()
            }
        }
    }

    private fun saveAccountToDb(accountName: String) {
        activity.lifecycleScope.launch {
            DbUtil.setSetting(activity, SettingKeys.GOOGLE_ACCOUNT, accountName)
        }
    }

    private fun clearAccountDb() {
        activity.lifecycleScope.launch {
            DbUtil.setSetting(activity, SettingKeys.GOOGLE_ACCOUNT, "")
        }
    }
}
