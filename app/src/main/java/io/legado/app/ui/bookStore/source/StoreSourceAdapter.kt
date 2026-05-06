package io.legado.app.ui.bookStore.source

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.data.entities.BookStoreSource
import io.legado.app.databinding.ItemStoreSourceBinding

class StoreSourceAdapter(
    private val context: Context,
    private val callBack: CallBack
) : ListAdapter<BookStoreSource, StoreSourceAdapter.ViewHolder>(DiffCallback()) {

    interface CallBack {
        fun onEnable(source: BookStoreSource)
        fun onDelete(source: BookStoreSource)
        fun onEdit(source: BookStoreSource)
    }

    fun setItems(sources: List<BookStoreSource>) {
        submitList(sources)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStoreSourceBinding.inflate(
            LayoutInflater.from(context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemStoreSourceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.switchEnabled.setOnCheckedChangeListener { _, _ ->
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    callBack.onEnable(getItem(position))
                }
            }
            binding.btnDelete.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    callBack.onDelete(getItem(position))
                }
            }
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    callBack.onEdit(getItem(position))
                }
            }
        }

        fun bind(source: BookStoreSource) {
            binding.tvName.text = source.sourceName
            binding.tvUrl.text = source.sourceUrl
            binding.tvType.text = when (source.sourceType) {
                BookStoreSource.TYPE_OPDS -> "OPDS"
                BookStoreSource.TYPE_WEB_API -> "API"
                else -> "Unknown"
            }
            binding.switchEnabled.isChecked = source.enabled
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<BookStoreSource>() {
        override fun areItemsTheSame(oldItem: BookStoreSource, newItem: BookStoreSource): Boolean {
            return oldItem.sourceUrl == newItem.sourceUrl
        }

        override fun areContentsTheSame(oldItem: BookStoreSource, newItem: BookStoreSource): Boolean {
            return oldItem == newItem
        }
    }
}
