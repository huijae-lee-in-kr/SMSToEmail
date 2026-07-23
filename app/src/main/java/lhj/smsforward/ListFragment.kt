package lhj.smsforward

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import lhj.smsforward.databinding.FragmentListBinding
import lhj.smsforward.db.AppDatabase
import lhj.smsforward.db.Keyword
import lhj.smsforward.db.Recipient

class ListFragment : Fragment() {

    private var _binding: FragmentListBinding? = null
    private val binding get() = _binding!!
    private var type: Int = 0 // 0 for Email, 1 for Keyword
    private var ruleId: Int = -1
    private var isEditMode = false
    private lateinit var itemAdapter: SimpleListAdapter

    companion object {
        fun newInstance(type: Int, ruleId: Int) = ListFragment().apply {
            arguments = Bundle().apply {
                putInt("type", type)
                putInt("ruleId", ruleId)
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        type = arguments?.getInt("type") ?: 0
        ruleId = arguments?.getInt("ruleId") ?: -1

        itemAdapter = SimpleListAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = itemAdapter

        binding.buttonAdd.setOnClickListener {
            val input = binding.editInput.text.toString()
            if (input.isNotEmpty()) addItem(input)
        }

        loadItems()
    }

    fun setEditMode(enabled: Boolean) {
        isEditMode = enabled
        itemAdapter.setEditMode(enabled)
        binding.editInput.visibility = if (enabled) View.GONE else View.VISIBLE
        binding.buttonAdd.visibility = if (enabled) View.GONE else View.VISIBLE
    }

    fun deleteSelectedItems() {
        val selected = itemAdapter.getSelectedItems()
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            selected.forEach { item ->
                when (item) {
                    is Recipient -> db.appDao().deleteRecipient(item)
                    is Keyword -> db.appDao().deleteKeyword(item)
                }
            }
            loadItems()
        }
    }

    private fun loadItems() {
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            val items = if (type == 0) {
                db.appDao().getRecipientsForRuleSet(ruleId).map { it.email to it }
            } else {
                db.appDao().getKeywordsForRuleSet(ruleId).map { it.word to it }
            }
            itemAdapter.submitList(items)
        }
    }

    private fun addItem(input: String) {
        val trimmedInput = input.trim()
        val db = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            if (type == 0) {
                db.appDao().insertRecipient(Recipient(ruleSetId = ruleId, name = "", email = trimmedInput))
            } else {
                db.appDao().insertKeyword(Keyword(ruleSetId = ruleId, word = trimmedInput))
            }
            binding.editInput.text.clear()
            loadItems()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class SimpleListAdapter : RecyclerView.Adapter<SimpleListAdapter.ViewHolder>() {
        private var items = listOf<Pair<String, Any>>()
        private var isEditMode = false
        private val checkedItems = mutableSetOf<Int>()

        fun submitList(newItems: List<Pair<String, Any>>) {
            items = newItems
            checkedItems.clear()
            notifyDataSetChanged()
        }

        fun setEditMode(enabled: Boolean) {
            isEditMode = enabled
            checkedItems.clear()
            notifyDataSetChanged()
        }

        fun getSelectedItems(): List<Any> {
            return checkedItems.map { items[it].second }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_simple_list, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val (text, _) = items[position]
            holder.textView.text = text
            holder.checkBox.visibility = if (isEditMode) View.VISIBLE else View.GONE
            holder.checkBox.isChecked = checkedItems.contains(position)

            holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) checkedItems.add(position)
                else checkedItems.remove(position)
            }

            holder.itemView.setOnClickListener {
                if (isEditMode) {
                    holder.checkBox.toggle()
                }
            }
        }

        override fun getItemCount() = items.size

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val textView: TextView = v.findViewById(R.id.text_item)
            val checkBox: CheckBox = v.findViewById(R.id.checkbox)
        }
    }
}
