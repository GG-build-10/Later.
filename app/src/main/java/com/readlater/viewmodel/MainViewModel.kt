package com.readlater.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.readlater.data.AppDatabase
import com.readlater.data.ItemType
import com.readlater.data.SavedItem
import com.readlater.repository.SavedItemRepository
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: SavedItemRepository
    
    val allItems: LiveData<List<SavedItem>>
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _saveResult = MutableLiveData<Result<Long>>()
    val saveResult: LiveData<Result<Long>> = _saveResult
    
    private val _currentFilter = MutableLiveData<FilterType>(FilterType.ALL)
    val currentFilter: LiveData<FilterType> = _currentFilter
    
    init {
        val database = AppDatabase.getDatabase(application)
        repository = SavedItemRepository(database)
        allItems = repository.getAllItems().asLiveData()
    }
    
    fun saveUrl(url: String, type: ItemType = ItemType.ARTICLE) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.saveUrl(url, type)
            _saveResult.value = result
            _isLoading.value = false
        }
    }
    
    fun deleteItem(item: SavedItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }
    
    fun toggleFavorite(item: SavedItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item.id, !item.isFavorite)
        }
    }
    
    fun toggleArchive(item: SavedItem) {
        viewModelScope.launch {
            repository.toggleArchive(item.id, !item.isArchived)
        }
    }
    
    fun searchItems(query: String): LiveData<List<SavedItem>> {
        return repository.searchItems(query).asLiveData()
    }
    
    fun filterByType(type: FilterType) {
        _currentFilter.value = type
    }
    
    fun getFilteredItems(): LiveData<List<SavedItem>> {
        return when (_currentFilter.value) {
            FilterType.ALL -> repository.getAllItems().asLiveData()
            FilterType.FAVORITES -> repository.getFavorites().asLiveData()
            FilterType.ARTICLES -> repository.getItemsByType(ItemType.ARTICLE).asLiveData()
            FilterType.VIDEOS -> repository.getItemsByType(ItemType.VIDEO).asLiveData()
            FilterType.ARCHIVED -> repository.getArchived().asLiveData()
            else -> repository.getAllItems().asLiveData()
        }
    }
    
    enum class FilterType {
        ALL, FAVORITES, ARTICLES, VIDEOS, ARCHIVED
    }
}
