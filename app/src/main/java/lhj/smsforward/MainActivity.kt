package lhj.smsforward

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import lhj.smsforward.account.CustomAccountManager
import lhj.smsforward.databinding.ActivityMainBinding
import lhj.smsforward.db.DbUtil
import lhj.smsforward.db.SettingKeys

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private var accountManager: CustomAccountManager? = null
    private val DEFAULT_HOOK = BuildConfig.SLACK_WEBHOOK

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions.all { it.value }) {
                // 권한 허용 후 전체 프로세스 다시 시작
                checkPermissionsAndPickAccount()
            } else {
                val deniedPermissions = permissions.filter { !it.value }.keys
                val shouldShowRationale = deniedPermissions.any {
                    ActivityCompat.shouldShowRequestPermissionRationale(this, it)
                }

                if (!shouldShowRationale) {
                    showRestrictedSettingsGuide()
                } else {
                    Toast.makeText(this, "필수 권한이 거부되어 앱 기능을 시작할 수 없습니다.", Toast.LENGTH_SHORT).show()
                }
            }
        }

    private val authLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                Toast.makeText(this, "권한 허용 완료", Toast.LENGTH_SHORT).show()
                // 인증 성공 후 다시 상태 확인 (알림 권한 단계로 이동 가능)
                checkPermissionsAndPickAccount()
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        setSupportActionBar(binding.toolbar)

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main) as NavHostFragment
        val navController = navHostFragment.navController

        appBarConfiguration = AppBarConfiguration(navController.graph)
        setupActionBarWithNavController(navController, appBarConfiguration)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id == R.id.HomeFragment) {
                binding.fab.show()
            } else {
                binding.fab.hide()
            }
        }

        initializeWebHook()

        // 계정 설정 완료 후 알림 권한 체크를 수행하도록 콜백 등록
        accountManager = CustomAccountManager(
            activity = this, 
            authLauncher = authLauncher, 
            onLoginFailed = { _ ->
                // 로그인 실패/취소 시 전송 방식 선택 다이얼로그 재표시
                showForwardingMethodSelectionDialog()
            },
            onAccountConfigured = {
                checkNotificationAccess()
            }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        accountManager = null
    }

    private fun initializeWebHook() {
        lifecycleScope.launch {
            val existing = DbUtil.getStringSetting(this@MainActivity, SettingKeys.SLACK_WEBHOOK)
            if (existing == null) {
                DbUtil.setSetting(this@MainActivity, SettingKeys.SLACK_WEBHOOK, DEFAULT_HOOK)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        checkPermissionsAndPickAccount()
    }

    private fun checkPermissionsAndPickAccount() {
        val permissions = arrayOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.GET_ACCOUNTS,
            Manifest.permission.READ_CONTACTS
        )

        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            requestPermissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            // 필수 권한 통과 후 구글 계정 설정 단계로
            ensureAccountConfigured()
        }
    }

    private fun ensureAccountConfigured() {
        lifecycleScope.launch {
            val useSmtp = DbUtil.getBooleanSetting(this@MainActivity, SettingKeys.USE_SMTP)
            val account = DbUtil.getStringSetting(this@MainActivity, SettingKeys.GOOGLE_ACCOUNT)
            
            if (useSmtp) {
                // SMTP 사용 중이면 OAuth 체크 건너뜀
                checkNotificationAccess()
            } else if (!account.isNullOrEmpty()) {
                // 계정이 이미 있으면 알림 권한 단계로 이동
                checkNotificationAccess()
                // 이미 계정이 있고 권한이 확인된 상태면 최종 인증 확인만 수행
                if (isNotificationServiceEnabled()) {
                    accountManager?.authorizeAccount(account)
                }
            } else {
                // 아무 설정도 되어 있지 않은 경우 선택 다이얼로그 표시
                showForwardingMethodSelectionDialog()
            }
        }
    }

    private var isPickingAccount = false

    private fun showForwardingMethodSelectionDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("전송 방식 선택")
            .setMessage("이메일 전송 방식을 설정해야 앱 기능을 시작할 수 있습니다.")
            .setPositiveButton("구글 로그인 (OAuth)") { _, _ ->
                isPickingAccount = true
                accountManager?.pickAccount()
            }
            .setNeutralButton("SMTP (앱 비밀번호)") { _, _ ->
                val navController = findNavController(R.id.nav_host_fragment_content_main)
                navController.navigate(R.id.SettingsFragment)
            }
            .setOnDismissListener {
                if (isPickingAccount) {
                    isPickingAccount = false
                    return@setOnDismissListener
                }
                // 아무것도 선택하지 않고 닫으면 앱 종료
                lifecycleScope.launch {
                    val useSmtp = DbUtil.getBooleanSetting(this@MainActivity, SettingKeys.USE_SMTP)
                    val account = DbUtil.getStringSetting(this@MainActivity, SettingKeys.GOOGLE_ACCOUNT)
                    if (!useSmtp && account.isNullOrEmpty()) {
                        finish()
                    }
                }
            }
            .show()
    }

    private fun checkNotificationAccess() {
        if (!isNotificationServiceEnabled()) {
            showNotificationAccessGuide()
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return enabledListeners?.contains(packageName) == true
    }

    private fun showNotificationAccessGuide() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.notification_access_title)
            .setMessage(R.string.notification_access_message)
            .setPositiveButton(R.string.go_to_settings) { _, _ ->
                startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }
            .setNegativeButton(R.string.close, null)
            .setCancelable(false)
            .show()
    }

    private fun showRestrictedSettingsGuide() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.restricted_setting_title)
            .setMessage(R.string.restricted_setting_message)
            .setPositiveButton(R.string.go_to_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return when (item.itemId) {
            R.id.action_settings -> {
                navController.navigate(R.id.SettingsFragment)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
