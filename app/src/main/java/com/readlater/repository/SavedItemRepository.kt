package com.readlater.repository

import com.readlater.data.AppDatabase
import com.readlater.data.ItemType
import com.readlater.data.SavedItem
import com.readlater.services.ArticleParser
import kotlinx.coroutines.flow.Flow

class SavedItemRepository(private val database: AppDatabase) {
    
    private val dao = database.savedItemDao()
    private val articleParser = ArticleParser()
    
    fun getAllItems(): Flow<List<SavedItem>> = dao.getAllItems()
    
    fun getFavorites(): Flow<List<SavedItem>> = dao.getFavorites()
    
    fun getArchived(): Flow<List<SavedItem>> = dao.getArchived()
    
    fun getItemsByType(type: ItemType): Flow<List<SavedItem>> = dao.getItemsByType(type)
    
    fun searchItems(query: String): Flow<List<SavedItem>> = dao.searchItems(query)
    
    suspend fun getItemById(id: Long): SavedItem? = dao.getItemById(id)
    
    suspend fun saveUrl(url: String, type: ItemType = ItemType.ARTICLE): Result<Long> {
        return try {
            // Check if URL already exists
            val existing = dao.getItemByUrl(url)
            if (existing != null) {
                return Result.success(existing.id)
            }
            
            // For articles, try to parse content
            if (type == ItemType.ARTICLE) {
                val parsed = articleParser.parseUrl(url)
                if (parsed != null) {
                    val item = SavedItem(
                        url = url,
                        title = parsed.title,
                        content = parsed.content,
                        excerpt = parsed.excerpt,
                        imageUrl = parsed.imageUrl,
                        type = type,
                        author = parsed.author,
                        siteName = parsed.siteName,
                        readingTimeMinutes = parsed.readingTimeMinutes
                    )
                    val id = dao.insert(item)
                    return Result.success(id)
                }
            }
            
            // Fallback: save URL only
            val item = SavedItem(
                url = url,
                title = url,
                type = type
            )
            val id = dao.insert(item)
            Result.success(id)
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun saveItem(item: SavedItem): Result<Long> {
        return try {
            val id = dao.insert(item)
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateItem(item: SavedItem) {
        dao.update(item)
    }
    
    suspend fun deleteItem(item: SavedItem) {
        dao.delete(item)
    }
    
    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }
    
    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        dao.updateFavorite(id, isFavorite)
    }
    
    suspend fun toggleArchive(id: Long, isArchived: Boolean) {
        dao.updateArchived(id, isArchived)
    }
    
    suspend fun updateScrollPosition(id: Long, position: Float) {
        dao.updateScrollPosition(id, position)
    }
    
    suspend fun markAsRead(id: Long) {
        dao.markAsRead(id)
    }
    
    suspend fun getAllTags(): List<String> {
        return dao.getAllTags().sorted()
    }
}