package lhj.smsforward

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import lhj.smsforward.account.CustomAccountManager
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.DbUtil
import lhj.smsforward.db.Keyword
import lhj.smsforward.db.RuleSet
import lhj.smsforward.db.SettingKeys
import androidx.navigation.fragment.findNavController
import lhj.smsforward.databinding.FragmentSettingsBinding
import lhj.smsforward.databinding.SimpleInputBinding

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private var accountManager: CustomAccountManager? = null
    private lateinit var authLauncher: ActivityResultLauncher<Intent>

    private lateinit var spinnerAdapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        authLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                Toast.makeText(requireContext(), "권한 허용 완료", Toast.LENGTH_SHORT).show()
            }
        }
        spinnerAdapter = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            arrayOf("0", "1", "2", "3", "4", "5"))
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        accountManager = CustomAccountManager(requireActivity(), authLauncher) {
            // Callback can be empty or used for other updates
        }

        binding.btnLogin.setOnClickListener {
            accountManager?.pickAccount()
        }

        binding.btnSlack.setOnClickListener {
            showSlackWebHookDialog()
        }

        binding.spinnerRetry.adapter = spinnerAdapter
        
        binding.spinnerRetry.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectRetryCount(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.btnTemplates.setOnClickListener {
            showTemplateDialog()
        }

        binding.btnPermissions.setOnClickListener {
            showPermissionsDialog()
        }

        lifecycleScope.launch {
            val isEnabled = DbUtil.getBooleanSetting(requireContext(), SettingKeys.DEBUG_ENABLED)
            binding.switchDebugLog.isChecked = isEnabled
        }

        binding.switchDebugLog.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                DbUtil.setSetting(requireContext(), SettingKeys.DEBUG_ENABLED, isChecked)
            }
        }

        binding.btnDebugConsole.setOnClickListener {
            findNavController().navigate(R.id.action_SettingsFragment_to_DebugConsoleFragment)
        }

        binding.switchUseSmtp.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                showInputPasswordDialog()
            } else {
                updateAppPasswordLayout(false)
                lifecycleScope.launch {
                    DbUtil.setSetting(requireContext(), SettingKeys.USE_SMTP, false)
                }
            }

        }

        binding.showAppPasswd.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                showInputPasswordDialog()
            } else {
                binding.textAppPasswd.text = "********"
                lifecycleScope.launch {
                    DbUtil.setSetting(requireContext(), SettingKeys.USE_SMTP, false)
                }
            }
        }
        
        lifecycleScope.launch {
            val retryCount = DbUtil.getIntSetting(requireContext(), SettingKeys.RETRY_COUNT, 1)
            binding.spinnerRetry.setSelection(retryCount)
        }

        lifecycleScope.launch {
            val usingSmtp = DbUtil.getBooleanSetting(requireContext(), SettingKeys.USE_SMTP)
            val appPassword = DbUtil.getStringSetting(requireContext(), SettingKeys.APP_PASSWORD) ?: ""

            if (usingSmtp) {
                if(appPassword.isNotEmpty()) {
                    updateAppPasswordLayout(true)
                } else {
                    DbUtil.setSetting(requireContext(), SettingKeys.APP_PASSWORD, "")
                    updateAppPasswordLayout(false)
                }
            } else {
                updateAppPasswordLayout(false)
            }
        }
    }

    private fun updateAppPasswordLayout(visible: Boolean) {
        if (visible) {
            binding.appPasswdLayout.visibility = View.VISIBLE
            binding.showAppPasswd.isChecked = false
            binding.textAppPasswd.text = "********"
        } else {
            binding.appPasswdLayout.visibility = View.GONE
        }
    }

    private fun showPermissionsDialog() {
        val permissionItems = mutableListOf<PermissionInfo>()
        
        // SMS Permissions
        val smsGranted = isRuntimePermissionGranted(Manifest.permission.RECEIVE_SMS) && 
                         isRuntimePermissionGranted(Manifest.permission.READ_SMS)
        permissionItems.add(PermissionInfo("SMS 수신 및 읽기", smsGranted, "runtime"))

        // Contacts/Accounts Permissions
        val contactGranted = isRuntimePermissionGranted(Manifest.permission.READ_CONTACTS) && 
                             isRuntimePermissionGranted(Manifest.permission.GET_ACCOUNTS)
        permissionItems.add(PermissionInfo("연락처 및 계정 접근", contactGranted, "runtime"))

        // Notification Access
        val notiGranted = isNotificationServiceEnabled()
        permissionItems.add(PermissionInfo("알림 가로채기 (Notification Access)", notiGranted, "notification"))

        val displayStrings = permissionItems.map { 
            val status = if (it.isGranted) "허용됨" else "설정 필요"
            "${it.name} ($status)"
        }.toTypedArray()

        AlertDialog.Builder(requireContext())
            .setTitle("권한 설정 상태")
            .setItems(displayStrings) { _, which ->
                val item = permissionItems[which]
                if (!item.isGranted) {
                    when (item.type) {
                        "runtime" -> openAppSettings()
                        "notification" -> openNotificationAccessSettings()
                    }
                }
            }
            .setPositiveButton("닫기", null)
            .show()
    }

    private fun isRuntimePermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(requireContext().contentResolver, "enabled_notification_listeners")
        return enabledListeners?.contains(requireContext().packageName) == true
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", requireContext().packageName, null)
        }
        startActivity(intent)
    }

    private fun openNotificationAccessSettings() {
        startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
    }

    data class PermissionInfo(val name: String, val isGranted: Boolean, val type: String)

    override fun onDestroyView() {
        super.onDestroyView()
        accountManager = null
        _binding = null
    }

    private fun showSlackWebHookDialog() {
        lifecycleScope.launch {
            val currentWebHook = DbUtil.getStringSetting(requireContext(), SettingKeys.SLACK_WEBHOOK) ?: ""
            
            val editText = EditText(requireContext()).apply {
                setText(currentWebHook)
                hint = "https://hooks.slack.com/services/..."
            }
            
            val layout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(50, 20, 50, 20)
                addView(editText)
            }

            AlertDialog.Builder(requireContext())
                .setTitle("슬랙 Web Hook 주소 입력")
                .setView(layout)
                .setPositiveButton("저장") { _, _ ->
                    val newWebHook = editText.text.toString()
                    lifecycleScope.launch {
                        DbUtil.setSetting(requireContext(), SettingKeys.SLACK_WEBHOOK, newWebHook)
                        Toast.makeText(requireContext(), "저장되었습니다.", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("취소", null)
                .show()
        }
    }

    private fun showTemplateDialog() {
        val templates = arrayOf("삼성 월렛")
        
        AlertDialog.Builder(requireContext())
            .setTitle("템플릿 선택")
            .setItems(templates) { _, which ->
                when (which) {
                    0 -> applySamsungWalletTemplate()
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun applySamsungWalletTemplate() {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            val ruleId = db.appDao().insertRuleSet(RuleSet(name = "삼성 월렛"))
            val keywords = listOf("[삼성 월렛]", "[삼성월렛]", "[삼성 페이]", "[삼성페이]")
            keywords.forEach { word ->
                db.appDao().insertKeyword(Keyword(ruleSetId = ruleId.toInt(), word = word))
            }
            Toast.makeText(requireContext(), "'삼성 월렛' 템플릿이 적용되었습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun selectRetryCount(count: Int) {
        lifecycleScope.launch {
            DbUtil.setSetting(requireContext(), SettingKeys.RETRY_COUNT, count)
        }
    }

    private fun showInputPasswordDialog() {
        lifecycleScope.launch {
            val appPassword = DbUtil.getStringSetting(requireContext(), SettingKeys.APP_PASSWORD) ?: ""
            val inputLayout = SimpleInputBinding.inflate(layoutInflater, null, false)
            if (appPassword.isNotEmpty()) {
                inputLayout.inputPassword.setText(appPassword)
            }
            AlertDialog.Builder(requireContext())
                .setView(inputLayout.root)
                .setPositiveButton("확인") {dlg, _ ->
                    inputLayout.inputPassword.text.toString().let {
                        if (it.isNotEmpty()) {
                            lifecycleScope.launch {
                                DbUtil.setSetting(requireContext(), SettingKeys.APP_PASSWORD, it)
                                DbUtil.setSetting(requireContext(), SettingKeys.USE_SMTP, true)
                            }
                            updateAppPasswordLayout(true)
                            dlg.dismiss()
                        }
                    }
                }
                .setNegativeButton("취소") {dlg, _ ->
                    lifecycleScope.launch {
                        DbUtil.setSetting(requireContext(), SettingKeys.USE_SMTP, false)
                    }
                    dlg.dismiss()
                }

        }
    }

}
