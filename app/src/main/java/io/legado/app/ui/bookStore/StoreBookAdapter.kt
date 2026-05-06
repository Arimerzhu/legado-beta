package io.legado.app.ui.bookStore

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import io.legado.app.R
import io.legado.app.databinding.ItemStoreBookBinding
import io.legado.app.model.bookStore.StoreBook

class StoreBookAdapter(
    private val context: Context,
    private val callBack: CallBack
) : ListAdapter<StoreBook, StoreBookAdapter.ViewHolder>(DiffCallback()) {

    interface CallBack {
        fun onItemClick(storeBook: StoreBook)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStoreBookBinding.inflate(
            LayoutInflater.from(context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemStoreBookBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    callBack.onItemClick(getItem(position))
                }
            }
        }

        fun bind(book: StoreBook) {
            binding.tvName.text = book.name
            binding.tvAuthor.text = book.author
            binding.tvIntro.text = book.intro ?: ""
            binding.tvFormats.text = book.formats.joinToString(" ").uppercase()

            Glide.with(context)
                .load(book.coverUrl)
                .placeholder(R.drawable.image_cover_default)
                .error(R.drawable.image_cover_default)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(binding.ivCover)
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<StoreBook>() {
        override fun areItemsTheSame(oldItem: StoreBook, newItem: StoreBook): Boolean {
            return oldItem.detailUrl == newItem.detailUrl
        }

        override fun areContentsTheSame(oldItem: StoreBook, newItem: StoreBook): Boolean {
            return oldItem == newItem
        }
    }
}
