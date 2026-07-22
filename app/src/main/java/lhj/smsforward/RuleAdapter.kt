package lhj.smsforward

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import lhj.smsforward.databinding.ItemRuleCardBinding
import lhj.smsforward.db.RuleSetWithDetails

class RuleAdapter(
    private var rules: List<RuleSetWithDetails>,
    private val onItemClick: (RuleSetWithDetails) -> Unit
) : RecyclerView.Adapter<RuleAdapter.RuleViewHolder>() {

    class RuleViewHolder(val binding: ItemRuleCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RuleViewHolder {
        val binding = ItemRuleCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RuleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RuleViewHolder, position: Int) {
        val rule = rules[position]
        holder.binding.textRuleName.text = rule.ruleSet.name
        
        holder.binding.root.setOnClickListener { onItemClick(rule) }
    }

    override fun getItemCount() = rules.size

    fun updateData(newRules: List<RuleSetWithDetails>) {
        rules = newRules
        notifyDataSetChanged()
    }
}
