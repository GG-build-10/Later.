package com.readlater

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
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

        setSupportActionBar(binding.toolbar)
        
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        
        setupRecyclerView()
        setupTabs()
        setupFab()
        observeViewModel()
        
        // Handle share intent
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

    private fun setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.nav_my_list))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.nav_favorites))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.nav_articles))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.nav_videos))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.nav_archived))
        
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> viewModel.filterByType(MainViewModel.FilterType.ALL)
                    1 -> viewModel.filterByType(MainViewModel.FilterType.FAVORITES)
                    2 -> viewModel.filterByType(MainViewModel.FilterType.ARTICLES)
                    3 -> viewModel.filterByType(MainViewModel.FilterType.VIDEOS)
                    4 -> viewModel.filterByType(MainViewModel.FilterType.ARCHIVED)
                }
            }
            
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            showAddDialog()
        }
    }

    private fun observeViewModel() {
        viewModel.allItems.observe(this) { items ->
            updateUI(items)
        }
        
        viewModel.currentFilter.observe(this) { filter ->
            viewModel.getFilteredItems().observe(this) { items ->
                updateUI(items)
            }
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            // Could show a loading indicator here
        }
        
        viewModel.saveResult.observe(this) { result ->
            result.fold(
                onSuccess = { 
                    Toast.makeText(this, R.string.saved_successfully, Toast.LENGTH_SHORT).show()
                },
                onFailure = { 
                    Toast.makeText(this, R.string.error_saving, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun updateUI(items: List<SavedItem>) {
        if (items.isEmpty()) {
            binding.recyclerView.visibility = View.GONE
            binding.emptyStateLayout.visibility = View.VISIBLE
        } else {
            binding.recyclerView.visibility = View.VISIBLE
            binding.emptyStateLayout.visibility = View.GONE
            adapter.submitList(items)
        }
    }

    private fun showAddDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_url, null)
        val urlEditText = dialogView.findViewById<TextInputEditText>(R.id.urlEditText)
        
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .create()
        
        dialogView.findViewById<View>(R.id.cancelButton).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<View>(R.id.saveButton).setOnClickListener {
            val url = urlEditText.text.toString().trim()
            if (url.isNotBlank()) {
                // Determine type from chips
                val type = when {
                    dialogView.findViewById<View>(R.id.chipVideo).isSelected -> ItemType.VIDEO
                    dialogView.findViewById<View>(R.id.chipLink).isSelected -> ItemType.LINK
                    dialogView.findViewById<View>(R.id.chipNewsletter).isSelected -> ItemType.NEWSLETTER
                    else -> ItemType.ARTICLE
                }
                viewModel.saveUrl(url, type)
                dialog.dismiss()
            } else {
                Toast.makeText(this, R.string.error_invalid_url, Toast.LENGTH_SHORT).show()
            }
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
        popup.inflate(R.menu.menu_reader)
        
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_share -> {
                    shareItem(item)
                    true
                }
                // R.id.action_archive -> {
                //    viewModel.toggleArchive(item)
                //    true
                // }
                // R.id.action_delete -> {
                //   showDeleteConfirmation(item)
                //    true
                // }
                R.id.action_open_browser -> {
                    openInBrowser(item)
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun shareItem(item: SavedItem) {
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "text/plain"
        shareIntent.putExtra(Intent.EXTRA_TEXT, item.url)
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, item.title)
        startActivity(Intent.createChooser(shareIntent, "Share via"))
    }

    private fun openInBrowser(item: SavedItem) {
        val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(item.url))
        startActivity(browserIntent)
    }

    private fun showDeleteConfirmation(item: SavedItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete Item")
            .setMessage("Are you sure you want to delete this item?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteItem(item)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_search -> {
                // Implement search functionality
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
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
                Toast.makeText(this, "Saving...", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
