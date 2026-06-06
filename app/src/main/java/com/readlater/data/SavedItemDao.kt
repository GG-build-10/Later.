package com.readlater.data

import androidx.lifecycle.LiveData
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SavedItemDao {

    @Query("SELECT * FROM saved_items WHERE isArchived = 0 ORDER BY addedDate DESC")
    abstract fun getAllItems(): Flow<List<SavedItem>>

    @Query("SELECT * FROM saved_items WHERE isArchived = 0 ORDER BY addedDate DESC")
    abstract fun getAllItemsLiveData(): LiveData<List<SavedItem>>

    @Query("SELECT * FROM saved_items WHERE isFavorite = 1 AND isArchived = 0 ORDER BY addedDate DESC")
    abstract fun getFavorites(): Flow<List<SavedItem>>

    @Query("SELECT * FROM saved_items WHERE isArchived = 1 ORDER BY addedDate DESC")
    abstract fun getArchived(): Flow<List<SavedItem>>

    @Query("SELECT * FROM saved_items WHERE type = :type AND isArchived = 0 ORDER BY addedDate DESC")
    abstract fun getItemsByType(type: ItemType): Flow<List<SavedItem>>

    @Query("SELECT * FROM saved_items WHERE id = :id")
    abstract suspend fun getItemById(id: Long): SavedItem?

    @Query("SELECT * FROM saved_items WHERE url = :url LIMIT 1")
    abstract suspend fun getItemByUrl(url: String): SavedItem?

    @Query(
        """
        SELECT * FROM saved_items 
        WHERE (title LIKE '%' || :query || '%' 
            OR content LIKE '%' || :query || '%'
            OR excerpt LIKE '%' || :query || '%'
            OR author LIKE '%' || :query || '%'
            OR siteName LIKE '%' || :query || '%')
        AND isArchived = 0
        ORDER BY addedDate DESC
    """
    )
    abstract fun searchItems(query: String): Flow<List<SavedItem>>

    @Query("SELECT tags FROM saved_items WHERE tags IS NOT NULL AND tags != '[]'")
    protected abstract suspend fun getTagLists(): List<String>

    @Transaction
    open suspend fun getAllTags(): List<String> {
        return getTagLists()
            .flatMap {
                it.removeSurrounding("[", "]")
                    .split(",")
                    .map { tag -> tag.trim().removeSurrounding("\"") }
            }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(item: SavedItem): Long

    @Update
    abstract suspend fun update(item: SavedItem): Unit

    @Delete
    abstract suspend fun delete(item: SavedItem): Unit

    @Query("DELETE FROM saved_items WHERE id = :id")
    abstract suspend fun deleteById(id: Long): Unit

    @Query("UPDATE saved_items SET isFavorite = :isFavorite WHERE id = :id")
    abstract suspend fun updateFavorite(id: Long, isFavorite: Boolean): Unit

    @Query("UPDATE saved_items SET isArchived = :isArchived WHERE id = :id")
    abstract suspend fun updateArchived(id: Long, isArchived: Boolean): Unit

    @Query("UPDATE saved_items SET scrollPosition = :position WHERE id = :id")
    abstract suspend fun updateScrollPosition(id: Long, position: Float): Unit

    @Query("UPDATE saved_items SET readDate = :readDate WHERE id = :id")
    abstract suspend fun markAsRead(id: Long, readDate: Long = System.currentTimeMillis()): Unit
}
