package lhj.smsforward

import android.os.Bundle
import android.view.*
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import lhj.smsforward.databinding.FragmentHistoryBinding
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.History
import java.text.SimpleDateFormat
import java.util.*

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_history, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_delete_history -> {
                        confirmDeleteHistory()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        adapter = HistoryAdapter { history ->
            showDetailDialog(history)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        
        loadHistory()
    }

    private fun showDetailDialog(historyGroup: HistoryGroup) {
        val first = historyGroup.items.first()

        var summary = ""


        historyGroup.items.forEach {
            val statusIcon = if (it.isSuccess) "✅"  else "❌"
            if (it.type == "Slack") {
                summary += ("Slack: $statusIcon \n")
            } else if (it.type == "Email") {
                summary += ("Email: ${it.recipientEmail}: $statusIcon\n")
            } else {
                summary += ("Unknown: $statusIcon\n")
            }
        }



        val message = """
            규칙: ${first.ruleName}
            시간: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(historyGroup.timestamp))}
            발신: ${first.sender}
            
            전송 결과:
            $summary
            
            내용:
            ${first.body}
        """.trimIndent()

        AlertDialog.Builder(requireContext())
            .setTitle("전송 기록 상세")
            .setMessage(message)
            .setPositiveButton("확인", null)
            .show()
    }

    private fun loadHistory() {
        val db = AppDatabase.getDatabase(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                db.appDao().getAllHistory().collectLatest { historyList ->
                    adapter.submitList(historyList)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun confirmDeleteHistory() {
        AlertDialog.Builder(requireContext())
            .setTitle("이력 삭제")
            .setMessage("모든 이력을 삭제하시겠습니까?")
            .setPositiveButton("삭제") { _, _ ->
                deleteHistory()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun deleteHistory() {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            db.appDao().deleteAllHistory()
            Toast.makeText(context, "모든 이력이 삭제되었습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    data class HistoryGroup(val timestamp: Long, val items: List<History>)

    class HistoryAdapter(private val onItemClick: (HistoryGroup) -> Unit) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

        private var groupedItems = listOf<HistoryGroup>()
        private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        fun submitList(newItems: List<History>) {
            // timestamp를 기준으로 그룹화
            groupedItems = newItems.groupBy { it.timestamp }
                .map { HistoryGroup(it.key, it.value) }
                .sortedByDescending { it.timestamp }
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
            return ViewHolder(view, onItemClick)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val group = groupedItems[position]
            val firstItem = group.items.first()

            holder.bind(group)
            
            // 여러 규칙이 적용된 경우 요약해서 표시
            val ruleNames = group.items.first().ruleName
            holder.ruleName.text = "규칙: $ruleNames"
            holder.time.text = "시간: ${dateFormat.format(Date(group.timestamp))}"
            var status = ""
            group.items.forEach {
                val statusIcon = if (it.isSuccess) "✅"  else "❌"
                if (it.type == "Slack") {
                    status += ("Slack: $statusIcon \n")
                } else if (it.type == "Email") {
                    status += ("Email: ${it.recipientEmail}: $statusIcon\n")
                } else {
                    status += ("Unknown: $statusIcon\n")
                }
            }

            holder.details.text = "$status \n내용: ${firstItem.body}"
        }

        override fun getItemCount() = groupedItems.size

        class ViewHolder(v: View, private val onItemClick: (HistoryGroup) -> Unit) : RecyclerView.ViewHolder(v) {
            val ruleName: TextView = v.findViewById(R.id.text_rule_name)
            val time: TextView = v.findViewById(R.id.text_time)
            val details: TextView = v.findViewById(R.id.text_details)
            private var currentGroup: HistoryGroup? = null

            init {
                v.setOnClickListener {
                    currentGroup?.let { onItemClick(it) }
                }
            }

            fun bind(group: HistoryGroup) {
                currentGroup = group
            }
        }
    }
}
