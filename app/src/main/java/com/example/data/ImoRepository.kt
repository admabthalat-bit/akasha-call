package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets

data class UserProfile(
    val phoneOrEmail: String,
    val name: String,
    val status: String,
    val photoCode: Int = 1, // Determines simulated avatar index
    val isLoggedIn: Boolean = false,
    val email: String = "",
    val phone: String = "",
    val password: String = "123456"
)

class ImoRepository(private val context: Context) {
    private val database = ImoDatabase.getDatabase(context)
    private val dao = database.imoDao()

    private val prefs: SharedPreferences = context.getSharedPreferences("imo_lite_prefs", Context.MODE_PRIVATE)

    private val _currentUser = MutableStateFlow(loadUserFromPrefs())
    val currentUser: StateFlow<UserProfile> = _currentUser.asStateFlow()

    val allContacts: Flow<List<Contact>> = dao.getAllContacts()
    val allCallLogs: Flow<List<CallLog>> = dao.getAllCallLogs()
    val allStories: Flow<List<Story>> = dao.getAllStories()
    
    // Obfuscated end-to-end encryption key simulation (XOR cipher)
    companion object {
        private const val ENCRYPTION_KEY = 73 // Symmetric key index for E2EE demonstration
    }

    private fun loadUserFromPrefs(): UserProfile {
        val phoneOrEmail = prefs.getString("user_phone_or_email", "") ?: ""
        val name = prefs.getString("user_name", "") ?: ""
        val status = prefs.getString("user_status", "Active on Akasha Call") ?: "Active on Akasha Call"
        val photoCode = prefs.getInt("user_photo_code", 1)
        val isLoggedIn = prefs.getBoolean("user_is_logged_in", false)
        val email = prefs.getString("user_email", "") ?: ""
        val phone = prefs.getString("user_phone", "") ?: ""
        val password = prefs.getString("user_password", "123456") ?: "123456"
        return UserProfile(phoneOrEmail, name, status, photoCode, isLoggedIn, email, phone, password)
    }

    fun saveUser(phoneOrEmail: String, name: String, status: String, photoCode: Int, email: String = "", phone: String = "", password: String = "123456") {
        prefs.edit().apply {
            putString("user_phone_or_email", phoneOrEmail)
            putString("user_name", name)
            putString("user_status", status)
            putInt("user_photo_code", photoCode)
            putBoolean("user_is_logged_in", true)
            putString("user_email", email)
            putString("user_phone", phone)
            putString("user_password", password)
            apply()
        }
        _currentUser.value = UserProfile(phoneOrEmail, name, status, photoCode, true, email, phone, password)
    }

    fun updateProfileInfo(name: String, email: String, phone: String, password: String, photoCode: Int) {
        val current = _currentUser.value
        saveUser(
            phoneOrEmail = current.phoneOrEmail,
            name = name,
            status = current.status,
            photoCode = photoCode,
            email = email,
            phone = phone,
            password = password
        )
    }

    fun logout() {
        prefs.edit().apply {
            putBoolean("user_is_logged_in", false)
            apply()
        }
        _currentUser.value = UserProfile("", "", "", 1, false, "", "", "123456")
    }

    // Encrypt content using a mock symmetric E2EE XOR + Base64 mechanism
    fun encryptString(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val bytes = plainText.toByteArray(StandardCharsets.UTF_8)
            val encryptedBytes = ByteArray(bytes.size)
            for (i in bytes.indices) {
                encryptedBytes[i] = (bytes[i].toInt() xor ENCRYPTION_KEY).toByte()
            }
            Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            plainText
        }
    }

    // Decrypt content using symmetric E2EE XOR
    fun decryptString(cipherText: String): String {
        if (cipherText.isEmpty()) return ""
        return try {
            val encryptedBytes = Base64.decode(cipherText, Base64.NO_WRAP)
            val decryptedBytes = ByteArray(encryptedBytes.size)
            for (i in encryptedBytes.indices) {
                decryptedBytes[i] = (encryptedBytes[i].toInt() xor ENCRYPTION_KEY).toByte()
            }
            String(decryptedBytes, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            cipherText
        }
    }

    // Contact Operations
    fun getContact(id: String): suspend () -> Contact? = {
        dao.getContactById(id)
    }

    fun searchContacts(query: String): Flow<List<Contact>> {
        return dao.searchContacts(query)
    }

    suspend fun insertContact(contact: Contact) {
        dao.insertContact(contact)
    }

    // Chat Operations
    fun getMessagesBetween(myId: String, otherId: String): Flow<List<ChatMessage>> {
        return dao.getMessagesBetween(myId, otherId)
    }

    suspend fun sendChatMessage(senderId: String, receiverId: String, text: String) {
        val encryptedContent = encryptString(text)
        val msg = ChatMessage(
            senderId = senderId,
            receiverId = receiverId,
            content = encryptedContent,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            isEncrypted = true
        )
        dao.insertMessage(msg)
    }

    // Call Log Operations
    suspend fun addCallLog(contactId: String, contactName: String, direction: String, durationSeconds: Int, isVideo: Boolean) {
        val log = CallLog(
            contactId = contactId,
            contactName = contactName,
            direction = direction,
            timestamp = System.currentTimeMillis(),
            durationSeconds = durationSeconds,
            isVideo = isVideo
        )
        dao.insertCallLog(log)
    }

    // Stories Operations
    suspend fun postStory(story: Story) {
        dao.insertStory(story)
    }

    suspend fun removeStory(id: Int) {
        dao.deleteStoryById(id)
    }

    // Quick reset/seed
    suspend fun seedDatabase() {
        // Seeds if empty on launch
        val defaultContacts = listOf(
            Contact("akasha_ai", "✨ Akasha AI Companion", "Smart AI Assistant • Online", 5, true),
            Contact("+1 415 555 2674", "Sarah Jenkins", "Low Network Friendly Mode", 2, true),
            Contact("+44 7911 123456", "David Miller", "Active or on WhatsApp / Akasha", 1, false),
            Contact("+91 98765 43210", "Aarav Sharma", "Data saving active. Audio call only.", 3, true),
            Contact("+86 139 1234 5678", "Li Wei", "Using Akasha Call encrypted chats", 0, false),
            Contact("+971 5012 34567", "Tariq Al-Mansoor", "Busy traveling", 4, false)
        )
        dao.insertContacts(defaultContacts)

        // Preseed some historic items
        val calls = listOf(
            CallLog(contactId = "+44 7911 123456", contactName = "David Miller", direction = "OUTGOING", timestamp = System.currentTimeMillis() - 3600000, durationSeconds = 124, isVideo = false),
            CallLog(contactId = "+1 415 555 2674", contactName = "Sarah Jenkins", direction = "INCOMING", timestamp = System.currentTimeMillis() - 7200000 * 2, durationSeconds = 48, isVideo = true),
            CallLog(contactId = "+91 98765 43210", contactName = "Aarav Sharma", direction = "MISSED", timestamp = System.currentTimeMillis() - 3600000 * 5, durationSeconds = 0, isVideo = false)
        )
        for (call in calls) {
            dao.insertCallLog(call)
        }

        // Seeds some default stories on launch
        val defaultStories = listOf(
            Story(contactPhone = "+1 415 555 2674", contactName = "Sarah Jenkins", textContent = "Enjoying the fresh mountain air today! 🏔️✨ #Refreshing", relativeTime = "2 hours ago", avatarColorSeed = 2, gradientIndex = 2, isMine = false, timestamp = System.currentTimeMillis() - 7200000),
            Story(contactPhone = "+44 7911 123456", contactName = "David Miller", textContent = "Akasha Call audio quality is surprisingly clear even on slow 3G network! 🎙️⚡", relativeTime = "4 hours ago", avatarColorSeed = 1, gradientIndex = 0, isMine = false, timestamp = System.currentTimeMillis() - 14400000),
            Story(contactPhone = "+91 98765 43210", contactName = "Aarav Sharma", textContent = "New milestone achieved! Continuous learning is the key of growth. 📚💻 #TechLife", relativeTime = "12 hours ago", avatarColorSeed = 3, gradientIndex = 1, isMine = false, timestamp = System.currentTimeMillis() - 43200000),
            Story(contactPhone = "akasha_ai", contactName = "✨ Akasha AI Companion", textContent = "هل تعلم؟ دمج الذكاء الاصطناعي مع تقنيات ضغط الصوت يجعل التواصل أرقى وأسرع دائماً! 🧠💡", relativeTime = "Just now", avatarColorSeed = 5, gradientIndex = 3, isMine = false, timestamp = System.currentTimeMillis())
        )
        for (story in defaultStories) {
            dao.insertStory(story)
        }

        // Preseed some mutual chat intro messages
        _currentUser.value.let { user ->
            if (user.isLoggedIn) {
                // Sarah
                dao.insertMessage(ChatMessage(senderId = "+1 415 555 2674", receiverId = user.phoneOrEmail, content = encryptString("Hey! Glad to join Akasha Call!"), timestamp = System.currentTimeMillis() - 3600000))
                dao.insertMessage(ChatMessage(senderId = user.phoneOrEmail, receiverId = "+1 415 555 2674", content = encryptString("Awesome! Messages are fully encrypted here!"), timestamp = System.currentTimeMillis() - 1800000))
                
                // Akasha AI chatbot intro
                dao.insertMessage(ChatMessage(senderId = "akasha_ai", receiverId = user.phoneOrEmail, content = encryptString("أهلاً بك يا صديقي! أنا الرفيق الافتراضي الذكي لمساعدتك في تطبيق Akasha Call 🌟. اسألني أي شيء عن الاستوري أو الاتصال المشفر وسأجيبك فوراً!"), timestamp = System.currentTimeMillis() - 50000))
            }
        }
    }
}
