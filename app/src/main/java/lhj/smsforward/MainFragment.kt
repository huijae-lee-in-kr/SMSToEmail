package lhj.smsforward

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import lhj.smsforward.databinding.FragmentFirstBinding
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.RuleSet

class MainFragment : Fragment() {

    private var _binding: FragmentFirstBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: RuleAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFirstBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RuleAdapter(emptyList()) { rule ->
            val bundle = Bundle().apply {
                putInt("ruleSetId", rule.ruleSet.id)
            }
            findNavController().navigate(R.id.action_HomeFragment_to_SecondFragment, bundle)
        }

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = this@MainFragment.adapter
        }

        loadData()

        binding.textAppVersion.text = "v${BuildConfig.VERSION_NAME}"

        val mainActivity = activity as? MainActivity
        mainActivity?.findViewById<View>(R.id.fab)?.setOnClickListener {
            addNewRule()
        }
    }

    private fun loadData() {
        val db = AppDatabase.getDatabase(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            val rules = db.appDao().getAllRuleSetsWithDetails()
            adapter.updateData(rules)
        }
    }

    private fun addNewRule() {
        val db = AppDatabase.getDatabase(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            val id = db.appDao().insertRuleSet(RuleSet(name = "새 규칙"))
            val bundle = Bundle().apply {
                putInt("ruleSetId", id.toInt())
            }
            findNavController().navigate(R.id.action_HomeFragment_to_SecondFragment, bundle)
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
