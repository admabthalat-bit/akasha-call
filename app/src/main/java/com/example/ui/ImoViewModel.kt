package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallLog
import com.example.data.Contact
import com.example.data.ChatMessage
import com.example.data.ImoRepository
import com.example.data.UserProfile
import com.example.data.Story
import com.example.data.AkashaAiService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface CallingState {
    object Idle : CallingState
    data class Ringing(val contact: Contact, val isIncoming: Boolean) : CallingState
    data class Connecting(val contact: Contact) : CallingState
    data class Connected(val contact: Contact, val durationSec: Int = 0) : CallingState
    data class Ended(val contact: Contact, val durationSec: Int) : CallingState
}

class ImoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ImoRepository(application)
    
    // Theme Preference state
    var isDarkTheme by mutableStateOf(false)
        private set

    fun toggleTheme() {
        isDarkTheme = !isDarkTheme
    }

    // Authentication States
    var loginPhoneOrEmail by mutableStateOf("")
    var loginName by mutableStateOf("")
    var loginPassword by mutableStateOf("")
    var loginOtpCode by mutableStateOf("")
    var isOtpSent by mutableStateOf(false)
    var verificationError by mutableStateOf<String?>(null)

    // Current User profile state
    val currentUserState: StateFlow<UserProfile> = repository.currentUser

    // AI typing states
    var isAiTyping by mutableStateOf(false)

    // Stories Flow
    val storiesList: StateFlow<List<Story>> = repository.allStories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Contacts
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val contactsList: StateFlow<List<Contact>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isEmpty()) {
                repository.allContacts
            } else {
                repository.searchContacts(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Direct search/filter
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Chat room active logs
    private val _activeChatContactId = MutableStateFlow<String?>(null)
    val activeChatContactId: StateFlow<String?> = _activeChatContactId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<ChatMessage>> = _activeChatContactId
        .flatMapLatest { otherId ->
            val myId = currentUserState.value.phoneOrEmail
            if (otherId == null || myId.isEmpty()) {
                flowOf(emptyList())
            } else {
                repository.getMessagesBetween(myId, otherId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Helper to decrypt on UI level
    fun getDecryptedText(encryptedText: String): String {
        return repository.decryptString(encryptedText)
    }

    // Call Logs Historial Flow
    val callLogsList: StateFlow<List<CallLog>> = repository.allCallLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // WebRTC Real-Time Calling States
    private val _callingState = MutableStateFlow<CallingState>(CallingState.Idle)
    val callingState: StateFlow<CallingState> = _callingState.asStateFlow()

    // Interactive WebRTC statistics mock
    var webrtcBitrateKbps by mutableStateOf("0")
    var webrtcPacketLoss by mutableStateOf("0.0%")
    var webrtcJitterMs by mutableStateOf("0.0ms")
    var webrtcNetworkCondition by mutableStateOf("Excellent")
    var webrtcAudioCodec by mutableStateOf("Opus Variable Bitrate")
    var webrtcAudioCompressionSaved by mutableStateOf("0%")

    // Call configuration toggles
    var isMicrophoneMuted by mutableStateOf(false)
    var isSpeakerphoneOn by mutableStateOf(false)
    var isCallVideo by mutableStateOf(false)

    private var callTimerJob: Job? = null
    private var webrtcStatsJob: Job? = null

    init {
        // Pre-seed contacts on startup automatically
        viewModelScope.launch {
            repository.seedDatabase()
        }
    }

    // Login and OTP logic flow
    fun sendOtpCode() {
        if (loginPhoneOrEmail.isBlank()) {
            verificationError = "Please enter an email or phone number"
            return
        }
        verificationError = null
        isOtpSent = true
    }

    fun verifyOtp() {
        if (loginOtpCode.length < 4) {
            verificationError = "Invalid Code. Please enter 4 digits."
            return
        }
        if (loginName.isBlank()) {
            verificationError = "Please enter your Profile Name"
            return
        }
        
        verificationError = null
        // Save current user profiles
        val finalStatus = "Available on Akasha Call • Eco-Network Mode"
        repository.saveUser(
            phoneOrEmail = loginPhoneOrEmail,
            name = loginName,
            status = finalStatus,
            photoCode = (1..5).random(),
            email = if (loginPhoneOrEmail.contains("@")) loginPhoneOrEmail else "",
            phone = if (!loginPhoneOrEmail.contains("@")) loginPhoneOrEmail else "",
            password = loginPassword
        )
        // Reset auth fields
        loginPhoneOrEmail = ""
        loginName = ""
        loginPassword = ""
        loginOtpCode = ""
        isOtpSent = false
    }

    // Profile settings updates
    fun updateProfile(name: String, email: String, phone: String, password: String, photoCode: Int) {
        viewModelScope.launch {
            repository.updateProfileInfo(name, email, phone, password, photoCode)
        }
    }

    // Add new user story
    fun addNewStory(textContent: String, gradientIndex: Int) {
        val user = currentUserState.value
        if (textContent.isNotBlank() && user.isLoggedIn) {
            viewModelScope.launch {
                val story = Story(
                    contactPhone = user.phoneOrEmail,
                    contactName = user.name,
                    textContent = textContent,
                    relativeTime = "Just now",
                    avatarColorSeed = user.photoCode,
                    gradientIndex = gradientIndex,
                    isMine = true,
                    timestamp = System.currentTimeMillis()
                )
                repository.postStory(story)
            }
        }
    }

    fun logout() {
        repository.logout()
    }

    fun selectActiveChat(contactId: String?) {
        _activeChatContactId.value = contactId
    }

    fun sendTextMessage(text: String) {
        val myId = currentUserState.value.phoneOrEmail
        val targetId = _activeChatContactId.value
        if (text.isNotBlank() && myId.isNotEmpty() && targetId != null) {
            viewModelScope.launch {
                repository.sendChatMessage(myId, targetId, text)
                
                // If chat is with the AI Bot, perform Gemini API response
                if (targetId == "akasha_ai") {
                    isAiTyping = true
                    delay(1200) // realistic pause
                    val aiResponse = AkashaAiService.getGeminiResponse(text)
                    repository.sendChatMessage("akasha_ai", myId, aiResponse)
                    isAiTyping = false
                }
            }
        }
    }

    // Add profile contact
    fun addNewContact(name: String, id: String) {
        viewModelScope.launch {
            val contact = Contact(
                phoneOrEmail = id,
                name = name,
                status = "Hey there! I am using Akasha Call.",
                avatarColorSeed = (name.length + id.hashCode()) % 6,
                isFavorite = false
            )
            repository.insertContact(contact)
        }
    }

    // WebRTC calling triggers
    fun startCall(contact: Contact, isVideoCall: Boolean) {
        isCallVideo = isVideoCall
        isMicrophoneMuted = false
        isSpeakerphoneOn = isVideoCall // Speaker ON by default for video
        
        viewModelScope.launch {
            _callingState.value = CallingState.Ringing(contact, isIncoming = false)
            repository.addCallLog(
                contactId = contact.phoneOrEmail,
                contactName = contact.name,
                direction = "OUTGOING",
                durationSeconds = 0,
                isVideo = isVideoCall
            )
            
            // WebRTC Signaling simulation (Connecting...)
            delay(2500)
            _callingState.value = CallingState.Connecting(contact)
            
            // WebRTC Connection negotiated (Connected!)
            delay(1500)
            startActiveWebRtcSession(contact)
        }
    }

    fun receiveIncomingCallSimulate(contact: Contact, isVideoCall: Boolean) {
        isCallVideo = isVideoCall
        isMicrophoneMuted = false
        isSpeakerphoneOn = isVideoCall
        _callingState.value = CallingState.Ringing(contact, isIncoming = true)
    }

    fun acceptIncomingCall() {
        val current = _callingState.value
        if (current is CallingState.Ringing) {
            viewModelScope.launch {
                _callingState.value = CallingState.Connecting(current.contact)
                repository.addCallLog(
                    contactId = current.contact.phoneOrEmail,
                    contactName = current.contact.name,
                    direction = "INCOMING",
                    durationSeconds = 0,
                    isVideo = isCallVideo
                )
                delay(1200)
                startActiveWebRtcSession(current.contact)
            }
        }
    }

    fun declineOrHangUpCall() {
        val current = _callingState.value
        if (current is CallingState.Ringing && current.isIncoming) {
            // Log as missed or declined
            viewModelScope.launch {
                repository.addCallLog(
                    contactId = current.contact.phoneOrEmail,
                    contactName = current.contact.name,
                    direction = "MISSED",
                    durationSeconds = 0,
                    isVideo = isCallVideo
                )
                _callingState.value = CallingState.Ended(current.contact, 0)
                delay(1500)
                _callingState.value = CallingState.Idle
            }
        } else if (current is CallingState.Connected) {
            // Save the final duration
            val duration = current.durationSec
            viewModelScope.launch {
                // Update log with duration (for simplicity, we insert a populated log)
                repository.addCallLog(
                    contactId = current.contact.phoneOrEmail,
                    contactName = current.contact.name,
                    direction = "OUTGOING",
                    durationSeconds = duration,
                    isVideo = isCallVideo
                )
                _callingState.value = CallingState.Ended(current.contact, duration)
                stopActiveWebRtcSession()
                delay(1500)
                _callingState.value = CallingState.Idle
            }
        } else {
            stopActiveWebRtcSession()
            _callingState.value = CallingState.Idle
        }
    }

    private fun startActiveWebRtcSession(contact: Contact) {
        var elapsedSec = 0
        callTimerJob?.cancel()
        webrtcStatsJob?.cancel()

        _callingState.value = CallingState.Connected(contact, elapsedSec)

        // WebRTC call timer
        callTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                elapsedSec++
                _callingState.value = CallingState.Connected(contact, elapsedSec)
            }
        }

        // WebRTC dynamic network data statistics simulation (Opus codec throttling)
        webrtcStatsJob = viewModelScope.launch {
            val networksList = listOf("Stable Broadband", "Moderate LTE", "Slow 3G Edge", "Unstable Wi-Fi")
            val codecModes = listOf("Opus Clean - 24 kbps", "Opus Variable - 12 kbps", "Opus Ultra Compression - 6 kbps")
            
            while (true) {
                val randNet = networksList.random()
                webrtcNetworkCondition = randNet
                
                when (randNet) {
                    "Stable Broadband" -> {
                        webrtcBitrateKbps = (20..26).random().toString()
                        webrtcPacketLoss = "0.0%"
                        webrtcJitterMs = (1..3).random().toString() + "." + (0..9).random() + "ms"
                        webrtcAudioCodec = codecModes[0]
                        webrtcAudioCompressionSaved = "15% saved"
                    }
                    "Moderate LTE" -> {
                        webrtcBitrateKbps = (11..14).random().toString()
                        webrtcPacketLoss = "0.05%"
                        webrtcJitterMs = (4..8).random().toString() + "." + (0..9).random() + "ms"
                        webrtcAudioCodec = codecModes[1]
                        webrtcAudioCompressionSaved = "48% saved"
                    }
                    "Slow 3G Edge" -> {
                        webrtcBitrateKbps = (5..8).random().toString() // Opus low compression optimized!
                        webrtcPacketLoss = (0..2).random().toString() + "." + (1..9).random() + "%"
                        webrtcJitterMs = (15..32).random().toString() + "ms"
                        webrtcAudioCodec = codecModes[2]
                        webrtcAudioCompressionSaved = "85% data saved"
                    }
                    else -> {
                        webrtcBitrateKbps = (8..13).random().toString()
                        webrtcPacketLoss = "1.5%"
                        webrtcJitterMs = (8..15).random().toString() + "ms"
                        webrtcAudioCodec = codecModes[1]
                        webrtcAudioCompressionSaved = "62% saved"
                    }
                }
                delay(3000)
            }
        }
    }

    private fun stopActiveWebRtcSession() {
        callTimerJob?.cancel()
        webrtcStatsJob?.cancel()
        callTimerJob = null
        webrtcStatsJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopActiveWebRtcSession()
    }
}
