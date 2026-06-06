package com.readlater

import android.content.Intent
import android.os.Bundle
import android.text.Html
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.readlater.data.AppDatabase
import com.readlater.data.SavedItem
import com.readlater.databinding.ActivityReaderBinding
import com.readlater.repository.SavedItemRepository
import kotlinx.coroutines.launch

class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    private lateinit var repository: SavedItemRepository
    private var currentItem: SavedItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        val database = AppDatabase.getDatabase(this)
        repository = SavedItemRepository(database)

        val itemId = intent.getLongExtra("ITEM_ID", -1)
        if (itemId != -1L) {
            loadItem(itemId)
        }
    }

    private fun loadItem(itemId: Long) {
        binding.progressBar.visibility = View.VISIBLE
        
        lifecycleScope.launch {
            val item = repository.getItemById(itemId)
            if (item != null) {
                currentItem = item
                displayItem(item)
                repository.markAsRead(itemId)
            } else {
                finish()
            }
            binding.progressBar.visibility = View.GONE
        }
    }

    private fun displayItem(item: SavedItem) {
        binding.titleText.text = item.title
        
        // Author
        if (!item.author.isNullOrBlank()) {
            binding.authorText.text = item.author
            binding.authorText.visibility = View.VISIBLE
        } else {
            binding.authorText.visibility = View.GONE
        }
        
        // Site name
        if (!item.siteName.isNullOrBlank()) {
            binding.siteNameText.text = "• ${item.siteName}"
            binding.siteNameText.visibility = View.VISIBLE
        } else {
            binding.siteNameText.visibility = View.GONE
        }
        
        // Reading time
        if (item.readingTimeMinutes != null && item.readingTimeMinutes > 0) {
            binding.readingTimeText.text = getString(R.string.reading_time, item.readingTimeMinutes)
            binding.readingTimeText.visibility = View.VISIBLE
        } else {
            binding.readingTimeText.visibility = View.GONE
        }
        
        // Header image
        if (!item.imageUrl.isNullOrBlank()) {
            binding.headerImage.visibility = View.VISIBLE
            binding.headerImage.load(item.imageUrl) {
                crossfade(true)
            }
        } else {
            binding.headerImage.visibility = View.GONE
        }
        
        // Content
        if (!item.content.isNullOrBlank()) {
            // Display HTML content
            val htmlContent = Html.fromHtml(item.content, Html.FROM_HTML_MODE_LEGACY)
            binding.contentText.text = htmlContent
        } else {
            binding.contentText.text = "Content not available. Open in browser to read."
        }
        
        // Update favorite icon
        invalidateOptionsMenu()
        
        // Save scroll position
        binding.scrollView.viewTreeObserver.addOnScrollChangedListener {
            val scrollY = binding.scrollView.scrollY
            val maxScroll = binding.scrollView.getChildAt(0).height - binding.scrollView.height
            if (maxScroll > 0) {
                val scrollPosition = scrollY.toFloat() / maxScroll
                lifecycleScope.launch {
                    currentItem?.let {
                        repository.updateScrollPosition(it.id, scrollPosition)
                    }
                }
            }
        }
        
        // Restore scroll position
        if (item.scrollPosition > 0) {
            binding.scrollView.post {
                val maxScroll = binding.scrollView.getChildAt(0).height - binding.scrollView.height
                val scrollY = (maxScroll * item.scrollPosition).toInt()
                binding.scrollView.scrollTo(0, scrollY)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.menu_reader, menu)
        
        // Update favorite icon
        currentItem?.let { item ->
            val favoriteItem = menu.findItem(R.id.action_favorite)
            if (item.isFavorite) {
                favoriteItem.setIcon(android.R.drawable.btn_star_big_on)
            } else {
                favoriteItem.setIcon(android.R.drawable.btn_star_big_off)
            }
        }
        
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_favorite -> {
                currentItem?.let { savedItem ->
                    lifecycleScope.launch {
                        repository.toggleFavorite(savedItem.id, !savedItem.isFavorite)
                        currentItem = savedItem.copy(isFavorite = !savedItem.isFavorite)
                        invalidateOptionsMenu()
                    }
                }
                true
            }
            R.id.action_share -> {
                currentItem?.let { savedItem ->
                    val shareIntent = Intent(Intent.ACTION_SEND)
                    shareIntent.type = "text/plain"
                    shareIntent.putExtra(Intent.EXTRA_TEXT, savedItem.url)
                    shareIntent.putExtra(Intent.EXTRA_SUBJECT, savedItem.title)
                    startActivity(Intent.createChooser(shareIntent, "Share via"))
                }
                true
            }
            R.id.action_open_browser -> {
                currentItem?.let { savedItem ->
                    val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(savedItem.url))
                    startActivity(browserIntent)
                }
                true
            }
            // R.id.action_archive -> {
            //    currentItem?.let { savedItem ->
            //        lifecycleScope.launch {
            //            repository.toggleArchive(savedItem.id, !savedItem.isArchived)
            //            finish()
            //        }
            //    }
            // ->    true
            // }
            // R.id.action_delete -> {
            //    showDeleteConfirmation()
            //    true
            // }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showDeleteConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete Item")
            .setMessage("Are you sure you want to delete this item?")
            .setPositiveButton("Delete") { _, _ ->
                currentItem?.let { item ->
                    lifecycleScope.launch {
                        repository.deleteItem(item)
                        finish()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
