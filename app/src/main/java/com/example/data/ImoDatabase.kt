package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey val phoneOrEmail: String,
    val name: String,
    val status: String,
    val avatarColorSeed: Int = 0,
    val isFavorite: Boolean = false
)

@Entity(tableName = "messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderId: String, // Phone or Email
    val receiverId: String, // Phone or Email
    val content: String, // Saved encrypted, decrypted inside standard view
    val timestamp: Long,
    val isRead: Boolean = false,
    val isEncrypted: Boolean = true
)

@Entity(tableName = "calls")
data class CallLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contactId: String,
    val contactName: String,
    val direction: String, // "INCOMING", "OUTGOING", "MISSED"
    val timestamp: Long,
    val durationSeconds: Int,
    val isVideo: Boolean = false
)

@Entity(tableName = "stories")
data class Story(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contactPhone: String,
    val contactName: String,
    val textContent: String,
    val relativeTime: String,
    val avatarColorSeed: Int = 0,
    val gradientIndex: Int = 0, // 0: Cosmic Slate, 1: Solar Flare, 2: Emerald Dream, 3: Neon Lavender, 4: Ocean Breeze
    val isMine: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ImoDao {
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE phoneOrEmail = :id LIMIT 1")
    suspend fun getContactById(id: String): Contact?

    @Query("SELECT * FROM contacts WHERE phoneOrEmail LIKE '%' || :query || '%' OR name LIKE '%' || :query || '%'")
    fun searchContacts(query: String): Flow<List<Contact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>)

    @Query("SELECT * FROM messages WHERE (senderId = :myId AND receiverId = :otherId) OR (senderId = :otherId AND receiverId = :myId) ORDER BY timestamp ASC")
    fun getMessagesBetween(myId: String, otherId: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("SELECT * FROM calls ORDER BY timestamp DESC")
    fun getAllCallLogs(): Flow<List<CallLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(callLog: CallLog)

    @Query("SELECT * FROM stories ORDER BY timestamp DESC")
    fun getAllStories(): Flow<List<Story>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: Story)

    @Query("DELETE FROM stories WHERE id = :id")
    suspend fun deleteStoryById(id: Int)

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("DELETE FROM calls")
    suspend fun clearCallLogs()
}

@Database(entities = [Contact::class, ChatMessage::class, CallLog::class, Story::class], version = 2, exportSchema = false)
abstract class ImoDatabase : RoomDatabase() {
    abstract fun imoDao(): ImoDao

    companion object {
        @Volatile
        private var INSTANCE: ImoDatabase? = null

        fun getDatabase(context: Context): ImoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ImoDatabase::class.java,
                    "imo_lite_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
