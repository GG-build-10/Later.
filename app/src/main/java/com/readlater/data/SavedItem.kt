package com.readlater.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = "saved_items")
@TypeConverters(Converters::class)
data class SavedItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    val url: String,
    val title: String,
    val content: String? = null,
    val excerpt: String? = null,
    val imageUrl: String? = null,
    val imagePath: String? = null, // Local path for offline images
    
    val type: ItemType = ItemType.ARTICLE,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    
    val tags: List<String> = emptyList(),
    
    val addedDate: Long = System.currentTimeMillis(),
    val readDate: Long? = null,
    
    val readingTimeMinutes: Int? = null,
    val scrollPosition: Float = 0f,
    
    val author: String? = null,
    val siteName: String? = null
)

enum class ItemType {
    ARTICLE,
    VIDEO,
    LINK,
    NEWSLETTER
}

class Converters {
    @TypeConverter
    fun fromTagList(tags: List<String>): String {
        return Gson().toJson(tags)
    }

    @TypeConverter
    fun toTagList(tagsString: String): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return Gson().fromJson(tagsString, type)
    }

    @TypeConverter
    fun fromItemType(type: ItemType): String {
        return type.name
    }

    @TypeConverter
    fun toItemType(typeString: String): ItemType {
        return ItemType.valueOf(typeString)
    }
}
