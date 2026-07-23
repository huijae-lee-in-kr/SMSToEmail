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
import lhj.smsforward.databinding.FragmentDebugConsoleBinding
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.DebugLog
import java.text.SimpleDateFormat
import java.util.*

class DebugConsoleFragment : Fragment() {

    private var _binding: FragmentDebugConsoleBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: DebugLogAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDebugConsoleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_debug_console, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_delete_logs -> {
                        confirmDeleteLogs()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        adapter = DebugLogAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        
        loadLogs()
    }

    private fun loadLogs() {
        val db = AppDatabase.getDatabase(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                db.appDao().getAllDebugLogs().collectLatest { logList ->
                    adapter.submitList(logList)
                }
            }
        }
    }

    private fun confirmDeleteLogs() {
        AlertDialog.Builder(requireContext())
            .setTitle("로그 삭제")
            .setMessage("모든 디버그 로그를 삭제하시겠습니까?")
            .setPositiveButton("삭제") { _, _ ->
                deleteLogs()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun deleteLogs() {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            db.appDao().deleteAllDebugLogs()
            Toast.makeText(context, "모든 로그가 삭제되었습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class DebugLogAdapter : RecyclerView.Adapter<DebugLogAdapter.ViewHolder>() {

        private var items = listOf<DebugLog>()
        private val dateFormat = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault())

        fun submitList(newItems: List<DebugLog>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_debug_log, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tag.text = item.tag
            holder.time.text = dateFormat.format(Date(item.timestamp))
            holder.message.text = item.message
            holder.details.text = item.details
            holder.details.visibility = if (item.details.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        override fun getItemCount() = items.size

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tag: TextView = v.findViewById(R.id.text_tag)
            val time: TextView = v.findViewById(R.id.text_time)
            val message: TextView = v.findViewById(R.id.text_message)
            val details: TextView = v.findViewById(R.id.text_details)
        }
    }
}
