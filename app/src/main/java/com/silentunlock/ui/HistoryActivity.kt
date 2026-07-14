package com.silentunlock.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.silentunlock.R
import com.silentunlock.databinding.ActivityHistoryBinding
import com.silentunlock.databinding.ItemHistoryLogBinding
import com.silentunlock.data.HistoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Title Setup with Actionbar Override Support
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()

        binding.btnClearHistory.setOnClickListener {
            HistoryItem.clearHistory(this)
            adapter.updateItems(emptyList())
            Toast.makeText(this, "تاریخچه به طور کامل پاک شد.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerView() {
        val logs = HistoryItem.getHistory(this)
        adapter = HistoryAdapter(logs)
        binding.recyclerHistory.layoutManager = LinearLayoutManager(this)
        binding.recyclerHistory.adapter = adapter
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    // Recycler Adapter implementation inner class
    private class HistoryAdapter(private var items: List<HistoryItem>) : 
        RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

        class ViewHolder(val binding: ItemHistoryLogBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemHistoryLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.binding.textSender.text = item.sender
            holder.binding.textDurationInfo.text = "مدت زمان تغییر: ${item.durationMinutes} دقیقه"
            
            val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault())
            holder.binding.textTimestamp.text = sdf.format(Date(item.timestamp))

            if (item.isSuccess) {
                holder.binding.textStatusTag.text = "موفق"
                holder.binding.textStatusTag.setTextColor(holder.itemView.context.getColor(R.color.primary))
            } else {
                holder.binding.textStatusTag.text = "ناموفق"
                holder.binding.textStatusTag.setTextColor(holder.itemView.context.getColor(R.color.error))
            }
        }

        override fun getItemCount(): Int = items.size

        fun updateItems(newItems: List<HistoryItem>) {
            items = newItems
            notifyDataSetChanged()
        }
    }
}
