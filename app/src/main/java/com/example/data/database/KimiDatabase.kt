package com.example.data.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val role: String, // "user" or "model"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_snippets")
data class SavedSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val code: String,
    val language: String,
    val explanation: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface KimiDao {
    // Chat Message Queries
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()

    // Saved Snippet Queries
    @Query("SELECT * FROM saved_snippets ORDER BY timestamp DESC")
    fun getAllSnippets(): Flow<List<SavedSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: SavedSnippetEntity)

    @Delete
    suspend fun deleteSnippet(snippet: SavedSnippetEntity)

    @Query("DELETE FROM saved_snippets WHERE id = :id")
    suspend fun deleteSnippetById(id: Int)
}

@Database(entities = [ChatMessageEntity::class, SavedSnippetEntity::class], version = 1, exportSchema = false)
abstract class KimiDatabase : RoomDatabase() {
    abstract fun kimiDao(): KimiDao

    companion object {
        @Volatile
        private var INSTANCE: KimiDatabase? = null

        fun getDatabase(context: Context): KimiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KimiDatabase::class.java,
                    "kimi_code_companion_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class KimiRepository(private val kimiDao: KimiDao) {
    val allMessages: Flow<List<ChatMessageEntity>> = kimiDao.getAllMessages()
    val allSnippets: Flow<List<SavedSnippetEntity>> = kimiDao.getAllSnippets()

    suspend fun insertMessage(message: ChatMessageEntity) {
        kimiDao.insertMessage(message)
    }

    suspend fun clearChatHistory() {
        kimiDao.clearChatHistory()
    }

    suspend fun insertSnippet(snippet: SavedSnippetEntity) {
        kimiDao.insertSnippet(snippet)
    }

    suspend fun deleteSnippet(snippet: SavedSnippetEntity) {
        kimiDao.deleteSnippet(snippet)
    }

    suspend fun deleteSnippetById(id: Int) {
        kimiDao.deleteSnippetById(id)
    }
}
