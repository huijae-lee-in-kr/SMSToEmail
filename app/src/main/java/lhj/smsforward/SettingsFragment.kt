package lhj.smsforward

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lhj.smsforward.account.CustomAccountManager
import lhj.smsforward.databinding.FragmentSettingsBinding
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.DbUtil
import lhj.smsforward.db.Keyword
import lhj.smsforward.db.Recipient
import lhj.smsforward.db.RuleSet
import lhj.smsforward.db.SettingKeys
import org.json.JSONArray
import org.json.JSONObject

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private var accountManager: CustomAccountManager? = null
    private lateinit var authLauncher: ActivityResultLauncher<Intent>
    private lateinit var exportLauncher: ActivityResultLauncher<Intent>
    private lateinit var importLauncher: ActivityResultLauncher<Intent>

    private lateinit var spinnerAdapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        authLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                Toast.makeText(requireContext(), "권한 허용 완료", Toast.LENGTH_SHORT).show()
            }
        }

        exportLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    exportRulesToJson(uri)
                }
            }
        }

        importLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    importRulesFromJson(uri)
                }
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

        binding.btnExport.setOnClickListener {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "smstoemail_backup.json")
            }
            exportLauncher.launch(intent)
        }

        binding.btnImport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
            }
            importLauncher.launch(intent)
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
        
        lifecycleScope.launch {
            val retryCount = DbUtil.getIntSetting(requireContext(), SettingKeys.RETRY_COUNT, 1)
            binding.spinnerRetry.setSelection(retryCount)
        }
    }

    private fun exportRulesToJson(uri: Uri) {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val rules = db.appDao().getAllRuleSetsWithDetails()
                val jsonArray = JSONArray()
                for (ruleWithDetails in rules) {
                    val ruleObj = JSONObject().apply {
                        put("name", ruleWithDetails.ruleSet.name)
                        
                        val kwArray = JSONArray()
                        for (kw in ruleWithDetails.keywords) {
                            kwArray.put(kw.word)
                        }
                        put("keywords", kwArray)

                        val recArray = JSONArray()
                        for (rec in ruleWithDetails.recipients) {
                            recArray.put(rec.email)
                        }
                        put("recipients", recArray)
                    }
                    jsonArray.put(ruleObj)
                }

                requireContext().contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(jsonArray.toString(4).toByteArray())
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "규칙 데이터를 성공적으로 내보냈습니다.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("Export", "Error exporting rules", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "내보내기 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun importRulesFromJson(uri: Uri) {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val jsonString = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return@launch
                val jsonArray = JSONArray(jsonString)

                for (i in 0 until jsonArray.length()) {
                    val ruleObj = jsonArray.getJSONObject(i)
                    val name = ruleObj.getString("name")
                    
                    val ruleId = db.appDao().insertRuleSet(RuleSet(name = name))
                    val ruleSetIdInt = ruleId.toInt()

                    val kwArray = ruleObj.getJSONArray("keywords")
                    for (j in 0 until kwArray.length()) {
                        val word = kwArray.getString(j)
                        db.appDao().insertKeyword(Keyword(ruleSetId = ruleSetIdInt, word = word))
                    }

                    val recArray = ruleObj.getJSONArray("recipients")
                    for (k in 0 until recArray.length()) {
                        val email = recArray.getString(k)
                        db.appDao().insertRecipient(Recipient(ruleSetId = ruleSetIdInt, name = email, email = email))
                    }
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "규칙 데이터를 성공적으로 불러왔습니다.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("Import", "Error importing rules", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "불러오기 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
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

        MaterialAlertDialogBuilder(requireContext())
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

    private fun showTemplateDialog() {
        val templates = arrayOf("삼성 월렛")
        
        MaterialAlertDialogBuilder(requireContext())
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
}
