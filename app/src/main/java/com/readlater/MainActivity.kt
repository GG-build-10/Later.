package com.readlater

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.readlater.adapter.SavedItemAdapter
import com.readlater.data.ItemType
import com.readlater.data.SavedItem
import com.readlater.databinding.ActivityMainBinding
import com.readlater.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: SavedItemAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[MainViewModel::class.java]

        setupRecyclerView()
        setupChipTabs()
        setupTopBar()
        setupFab()
        observeViewModel()

        handleIntent(intent)
    }

    private fun setupRecyclerView() {
        adapter = SavedItemAdapter(
            onItemClick = { item -> openReader(item) },
            onFavoriteClick = { item -> viewModel.toggleFavorite(item) },
            onMoreClick = { item, view -> showMoreMenu(item, view) }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
        binding.swipeRefreshLayout.isEnabled = false
    }

    private fun setupChipTabs() {
        binding.chipGroupTabs.setOnCheckedStateChangeListener { _, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chipMyList -> MainViewModel.FilterType.ALL
                R.id.chipFavorites -> MainViewModel.FilterType.FAVORITES
                R.id.chipArticles -> MainViewModel.FilterType.ARTICLES
                R.id.chipVideos -> MainViewModel.FilterType.VIDEOS
                R.id.chipArchive -> MainViewModel.FilterType.ARCHIVED
                else -> MainViewModel.FilterType.ALL
            }
            viewModel.filterByType(filter)
        }
    }

    private fun setupTopBar() {
        binding.searchButton.setOnClickListener {
            Toast.makeText(this, R.string.action_search, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener { showAddDialog() }
    }

    private fun observeViewModel() {
        // Single observer that flips between sources when the filter changes.
        viewModel.filteredItems.observe(this) { items -> updateUI(items) }

        viewModel.saveResult.observe(this) { result ->
            result.fold(
                onSuccess = { Toast.makeText(this, R.string.saved_successfully, Toast.LENGTH_SHORT).show() },
                onFailure = { Toast.makeText(this, R.string.error_saving, Toast.LENGTH_SHORT).show() }
            )
        }
    }

    private fun updateUI(items: List<SavedItem>) {
        adapter.submitList(items)
        binding.emptyStateLayout.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        binding.recyclerView.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun showAddDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_url, null)
        val urlEditText = dialogView.findViewById<TextInputEditText>(R.id.urlEditText)

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .create()

        dialogView.findViewById<View>(R.id.cancelButton).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.saveButton).setOnClickListener {
            val url = urlEditText.text.toString().trim()
            if (url.isBlank()) {
                Toast.makeText(this, R.string.error_invalid_url, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val type = when {
                dialogView.findViewById<View>(R.id.chipVideo).isSelected -> ItemType.VIDEO
                dialogView.findViewById<View>(R.id.chipLink).isSelected -> ItemType.LINK
                dialogView.findViewById<View>(R.id.chipNewsletter).isSelected -> ItemType.NEWSLETTER
                else -> ItemType.ARTICLE
            }
            viewModel.saveUrl(url, type)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun openReader(item: SavedItem) {
        val intent = Intent(this, ReaderActivity::class.java)
        intent.putExtra("ITEM_ID", item.id)
        startActivity(intent)
    }

    private fun showMoreMenu(item: SavedItem, view: View) {
        val popup = PopupMenu(this, view)
        popup.inflate(R.menu.menu_item_actions)
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_share -> { shareItem(item); true }
                R.id.action_archive -> { viewModel.toggleArchive(item); true }
                R.id.action_delete -> { showDeleteConfirmation(item); true }
                R.id.action_open_browser -> { openInBrowser(item); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun shareItem(item: SavedItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, item.url)
            putExtra(Intent.EXTRA_SUBJECT, item.title)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
    }

    private fun openInBrowser(item: SavedItem) {
        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(item.url)))
    }

    private fun showDeleteConfirmation(item: SavedItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(R.string.delete_message)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteItem(item) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedUrl = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedUrl.isNullOrBlank()) {
                viewModel.saveUrl(sharedUrl)
                Toast.makeText(this, R.string.saving, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
