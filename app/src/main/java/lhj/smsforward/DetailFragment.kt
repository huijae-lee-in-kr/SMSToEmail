package lhj.smsforward

import android.os.Bundle
import android.view.*
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch
import androidx.navigation.fragment.findNavController
import lhj.smsforward.databinding.FragmentSecondBinding
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.RuleSet

class DetailFragment : Fragment() {

    private var _binding: FragmentSecondBinding? = null
    private val binding get() = _binding!!
    private var ruleSetId: Int = -1
    private var ruleName: String = ""
    private var isEditMode = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSecondBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ruleSetId = arguments?.getInt("ruleSetId") ?: -1

        val activity = activity as? MainActivity
        activity?.findViewById<View>(R.id.fab)?.visibility = View.GONE

        setupMenu()
        loadRuleInfo()
        setupTitleClick()

        val adapter = DetailPagerAdapter(this, ruleSetId)
        binding.viewPager.adapter = adapter
        binding.viewPager.isUserInputEnabled = true

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = if (position == 0) "이메일" else "키워드"
        }.attach()
    }

    private fun loadRuleInfo() {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            val ruleWithDetails = db.appDao().getRuleSetById(ruleSetId)
            ruleName = ruleWithDetails?.ruleSet?.name ?: "상세 정보"
            updateTitle()
        }
    }

    private fun updateTitle() {
        val activity = activity as? AppCompatActivity
        activity?.supportActionBar?.title = if (isEditMode) "삭제" else ruleName
    }

    private fun setupTitleClick() {
        val activity = activity as? AppCompatActivity
        val toolbar = activity?.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        toolbar?.setOnClickListener {
            if (!isEditMode) {
                showRenameDialog()
            }
        }
    }

    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_detail, menu)
            }

            override fun onPrepareMenu(menu: Menu) {
                // Hide activity level menus
                menu.findItem(R.id.action_settings)?.isVisible = false

                menu.findItem(R.id.action_rename)?.isVisible = !isEditMode
                menu.findItem(R.id.action_delete_rule)?.isVisible = !isEditMode
                menu.findItem(R.id.action_edit)?.isVisible = !isEditMode
                menu.findItem(R.id.action_delete_confirm)?.isVisible = isEditMode
                menu.findItem(R.id.action_cancel_edit)?.isVisible = isEditMode
                
                // v자 아이콘 (ic_menu_delete 대신 커스텀 아이콘이 좋겠지만 기본 제공되는 v자형 아이콘 사용)
                menu.findItem(R.id.action_delete_confirm)?.setIcon(android.R.drawable.checkbox_on_background)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_rename -> {
                        showRenameDialog()
                        true
                    }
                    R.id.action_delete_rule -> {
                        showDeleteConfirmDialog()
                        true
                    }
                    R.id.action_edit -> {
                        setEditMode(true)
                        true
                    }
                    R.id.action_delete_confirm -> {
                        performDelete()
                        setEditMode(false)
                        true
                    }
                    R.id.action_cancel_edit -> {
                        setEditMode(false)
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun setEditMode(enabled: Boolean) {
        isEditMode = enabled
        updateTitle()
        requireActivity().invalidateOptionsMenu()
        
        // Notify child fragments
        val fragments = childFragmentManager.fragments
        for (fragment in fragments) {
            if (fragment is ListFragment) {
                fragment.setEditMode(enabled)
            }
        }
    }

    private fun showRenameDialog() {
        val editText = EditText(requireContext())
        editText.setText(ruleName)
        AlertDialog.Builder(requireContext())
            .setTitle("이름 변경")
            .setView(editText)
            .setPositiveButton("변경") { _, _ ->
                val newName = editText.text.toString()
                if (newName.isNotEmpty()) {
                    updateRuleName(newName)
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun showDeleteConfirmDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("삭제")
            .setMessage("현재 아이템이 삭제됩니다")
            .setPositiveButton("확인") { _, _ ->
                deleteCurrentRule()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun deleteCurrentRule() {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            db.appDao().deleteRuleSet(RuleSet(id = ruleSetId, name = ruleName))
            findNavController().popBackStack()
        }
    }

    private fun updateRuleName(newName: String) {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            db.appDao().updateRuleSet(RuleSet(id = ruleSetId, name = newName))
            ruleName = newName
            updateTitle()
        }
    }

    private fun performDelete() {
        val fragments = childFragmentManager.fragments
        for (fragment in fragments) {
            if (fragment is ListFragment) {
                fragment.deleteSelectedItems()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        val activity = activity as? AppCompatActivity
        val toolbar = activity?.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        toolbar?.setOnClickListener(null)
        _binding = null
    }

    class DetailPagerAdapter(fragment: Fragment, private val ruleId: Int) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 2
        override fun createFragment(position: Int): Fragment {
            return ListFragment.newInstance(position, ruleId)
        }
    }
}
