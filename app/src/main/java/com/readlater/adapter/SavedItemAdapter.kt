package com.readlater.adapter

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.readlater.R
import com.readlater.data.SavedItem

class SavedItemAdapter(
    private val onItemClick: (SavedItem) -> Unit,
    private val onFavoriteClick: (SavedItem) -> Unit,
    private val onMoreClick: (SavedItem, View) -> Unit
) : ListAdapter<SavedItem, SavedItemAdapter.ViewHolder>(SavedItemDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_saved, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item)
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val thumbnailImage: ImageView = itemView.findViewById(R.id.thumbnailImage)
        private val titleText: TextView = itemView.findViewById(R.id.titleText)
        private val excerptText: TextView = itemView.findViewById(R.id.excerptText)
        private val siteNameText: TextView = itemView.findViewById(R.id.siteNameText)
        private val readingTimeText: TextView = itemView.findViewById(R.id.readingTimeText)
        private val favoriteButton: ImageButton = itemView.findViewById(R.id.favoriteButton)
        private val moreButton: ImageButton = itemView.findViewById(R.id.moreButton)

        fun bind(item: SavedItem) {
            titleText.text = item.title
            
            // Show excerpt or hide if not available
            if (!item.excerpt.isNullOrBlank()) {
                excerptText.text = item.excerpt
                excerptText.visibility = View.VISIBLE
            } else {
                excerptText.visibility = View.GONE
            }
            
            // Load thumbnail
            if (!item.imageUrl.isNullOrBlank()) {
                thumbnailImage.visibility = View.VISIBLE
                thumbnailImage.load(item.imageUrl) {
                    crossfade(true)
                    placeholder(R.color.background_secondary)
                    error(R.color.background_secondary)
                }
            } else {
                thumbnailImage.visibility = View.VISIBLE
                thumbnailImage.setImageResource(R.color.background_secondary)
            }
            
            // Site name
            if (!item.siteName.isNullOrBlank()) {
                siteNameText.text = item.siteName
                siteNameText.visibility = View.VISIBLE
            } else {
                siteNameText.visibility = View.GONE
            }
            
            // Reading time
            if (item.readingTimeMinutes != null && item.readingTimeMinutes > 0) {
                readingTimeText.text = "• ${item.readingTimeMinutes} min read"
                readingTimeText.visibility = View.VISIBLE
            } else {
                readingTimeText.visibility = View.GONE
            }
            
            // Favorite button state
            if (item.isFavorite) {
                favoriteButton.setImageResource(android.R.drawable.btn_star_big_on)
                favoriteButton.setColorFilter(itemView.context.getColor(R.color.favorite_yellow))
            } else {
                favoriteButton.setImageResource(android.R.drawable.btn_star_big_off)
                favoriteButton.setColorFilter(itemView.context.getColor(R.color.warm_gray))
            }
            
            // Click listeners
            itemView.setOnClickListener { onItemClick(item) }
            favoriteButton.setOnClickListener { onFavoriteClick(item) }
            moreButton.setOnClickListener { onMoreClick(item, it) }
        }
    }

    class SavedItemDiffCallback : DiffUtil.ItemCallback<SavedItem>() {
        override fun areItemsTheSame(oldItem: SavedItem, newItem: SavedItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: SavedItem, newItem: SavedItem): Boolean {
            return oldItem == newItem
        }
    }
}
