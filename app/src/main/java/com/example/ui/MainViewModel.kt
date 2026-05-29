package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.PostRepository
import com.example.data.ScheduledPost
import com.example.data.SocialAccount
import com.example.data.api.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PostRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = PostRepository(database.postDao)
        
        viewModelScope.launch {
            repository.initializeAccountsIfEmpty()
            seedSampleDataIfEmpty()
            startPostingSimulator()
        }
    }

    // Observing Flows
    val allPosts: StateFlow<List<ScheduledPost>> = repository.allPosts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allAccounts: StateFlow<List<SocialAccount>> = repository.allAccounts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Navigation and Compose forms State
    private val _currentTab = MutableStateFlow("Compose") // Compose, Queue, Analytics, Accounts
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    // AI Copilot States
    private val _aiTopic = MutableStateFlow("")
    val aiTopic: StateFlow<String> = _aiTopic.asStateFlow()

    private val _aiPlatform = MutableStateFlow("Twitter/X")
    val aiPlatform: StateFlow<String> = _aiPlatform.asStateFlow()

    private val _aiTone = MutableStateFlow("Professional") // Professional, Casual, Academic, Punchy Emojis, Informative
    val aiTone: StateFlow<String> = _aiTone.asStateFlow()

    private val _aiLength = MutableStateFlow("Medium") // Short, Medium, Long
    val aiLength: StateFlow<String> = _aiLength.asStateFlow()

    private val _aiGenState = MutableStateFlow<AiState>(AiState.Idle)
    val aiGenState: StateFlow<AiState> = _aiGenState.asStateFlow()

    fun updateAiTopic(topic: String) { _aiTopic.value = topic }
    fun updateAiPlatform(platform: String) { _aiPlatform.value = platform }
    fun updateAiTone(tone: String) { _aiTone.value = tone }
    fun updateAiLength(length: String) { _aiLength.value = length }

    sealed interface AiState {
        object Idle : AiState
        object Generating : AiState
        data class Success(val response: String) : AiState
        data class Error(val message: String) : AiState
    }

    // Generate Copy using Gemini API
    fun generateAiCaption(onSuccess: (String) -> Unit) {
        val topic = _aiTopic.value
        if (topic.isBlank()) {
            _aiGenState.value = AiState.Error("Please enter a topic first!")
            return
        }

        viewModelScope.launch {
            _aiGenState.value = AiState.Generating
            val response = GeminiClient.generateSocialPost(
                topic = topic,
                platform = _aiPlatform.value,
                style = _aiTone.value,
                length = _aiLength.value
            )
            if (response.startsWith("Error:")) {
                _aiGenState.value = AiState.Error(response)
            } else {
                _aiGenState.value = AiState.Success(response)
                onSuccess(response)
            }
        }
    }

    fun dismissAiDialog() {
        _aiGenState.value = AiState.Idle
    }

    // Scheduling Logic
    fun schedulePost(
        content: String,
        scheduledTime: Long,
        twitter: Boolean,
        linkedIn: Boolean,
        instagram: Boolean,
        facebook: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val post = ScheduledPost(
                content = content,
                scheduledTimeMillis = scheduledTime,
                postToTwitter = twitter,
                postToLinkedIn = linkedIn,
                postToInstagram = instagram,
                postToFacebook = facebook,
                status = "PENDING"
            )
            repository.insertPost(post)
            onComplete()
        }
    }

    fun deletePost(post: ScheduledPost) {
        viewModelScope.launch {
            repository.deletePost(post)
        }
    }

    fun toggleAccountConnection(account: SocialAccount) {
        viewModelScope.launch {
            repository.updateAccount(account.copy(isConnected = !account.isConnected))
        }
    }

    // Simulated Posting Daemon
    private fun startPostingSimulator() {
        viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                val now = System.currentTimeMillis()
                val pendings = repository.getPendingPosts()
                
                for (post in pendings) {
                    if (now >= post.scheduledTimeMillis) {
                        publishPostSimulated(post)
                    }
                }
                delay(10000) // check every 10 seconds
            }
        }
    }

    // Force immediately publish a pending post for user convenience
    fun forcePublishNow(post: ScheduledPost) {
        viewModelScope.launch {
            publishPostSimulated(post)
        }
    }

    // Simulated publication details
    private suspend fun publishPostSimulated(post: ScheduledPost) {
        // Calculate random analytics views & engagements
        var channelsCount = 0
        if (post.postToTwitter) channelsCount++
        if (post.postToLinkedIn) channelsCount++
        if (post.postToInstagram) channelsCount++
        if (post.postToFacebook) channelsCount++

        if (channelsCount == 0) channelsCount = 1

        val baseViews = (120..540).random() * channelsCount
        val baseEngagements = (30..180).random() * channelsCount
        val baseClicks = (10..60).random() * channelsCount

        val updatedPost = post.copy(
            status = "POSTED",
            actualPostedTimeMillis = System.currentTimeMillis(),
            viewsCount = baseViews,
            engagementsCount = baseEngagements,
            clicksCount = baseClicks
        )
        repository.updatePost(updatedPost)
    }

    // Helper to seed fake historical logs for high-fidelity Analytics first-launch experience
    private suspend fun seedSampleDataIfEmpty() {
        val all = repository.allPosts.stateIn(viewModelScope).value
        val actualCount = all.size
        
        // If there are zero postings, let's inject 4 beautiful historically posted logs
        // and 1 upcoming pending log
        if (actualCount == 0) {
            val cal = Calendar.getInstance()
            
            // Historical post 1 (3 days ago)
            cal.add(Calendar.DAY_OF_YEAR, -3)
            val post1 = ScheduledPost(
                content = "📣 Excited to unveil our quarterly social roadmap! We're building full-bleed scheduling workflows and multi-channel deep analytics interfaces. Stay tuned for massive upgrades next week! 💥🚀 #socialmedia #roadmap #devjourney",
                scheduledTimeMillis = cal.timeInMillis,
                actualPostedTimeMillis = cal.timeInMillis,
                status = "POSTED",
                postToTwitter = true,
                postToLinkedIn = true,
                viewsCount = 745,
                engagementsCount = 210,
                clicksCount = 84,
                createdTimeMillis = cal.timeInMillis - 100000
            )

            // Historical post 2 (2 days ago)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val post2 = ScheduledPost(
                content = "🎨 Aesthetic alignment matters. A clean typography pairing combined with structured structural grids creates instant visual resonance. Here is our checklist for elite Jetpack Compose UI layout design: 🧵👇",
                scheduledTimeMillis = cal.timeInMillis,
                actualPostedTimeMillis = cal.timeInMillis,
                status = "POSTED",
                postToLinkedIn = true,
                postToInstagram = true,
                viewsCount = 1240,
                engagementsCount = 430,
                clicksCount = 195,
                createdTimeMillis = cal.timeInMillis - 200000
            )

            // Historical post 3 (1 day ago)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val post3 = ScheduledPost(
                content = "⚡️ High-performance coding isn't about working late. It is about removing mechanical friction, writing robust abstract layers, and prioritizing the exact user intent. Simplify first, refine forever.",
                scheduledTimeMillis = cal.timeInMillis,
                actualPostedTimeMillis = cal.timeInMillis,
                status = "POSTED",
                postToTwitter = true,
                postToFacebook = true,
                viewsCount = 590,
                engagementsCount = 115,
                clicksCount = 38,
                createdTimeMillis = cal.timeInMillis - 300000
            )

            // Upcoming post (1 hour from now)
            val futureCal = Calendar.getInstance()
            futureCal.add(Calendar.HOUR_OF_DAY, 2)
            val upcoming = ScheduledPost(
                content = "☕️ Hello community! Starting the day with an AI-generated social content calendar. Let our automated SocialPilot handle the coordination of platforms while you focus on the creative strategy.",
                scheduledTimeMillis = futureCal.timeInMillis,
                status = "PENDING",
                postToTwitter = true,
                postToLinkedIn = true,
                postToInstagram = true,
                createdTimeMillis = System.currentTimeMillis()
            )

            repository.insertPost(post1)
            repository.insertPost(post2)
            repository.insertPost(post3)
            repository.insertPost(upcoming)
        }
    }

    // Force seed more historical mock data for testing
    fun forceSeedSampleData() {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            val daysAgo = (1..10).random()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            
            val contentOptions = listOf(
                "🚀 Automation is the lever of leverage. Setup SocialPilot once, schedule your copy, and let the background simulators distribute to all four social hubs seamlessly.",
                "📊 Real analytics driving actual optimization. When post clicks go up, focus there. Doubling down on what works is the shortest path to brand acceleration.",
                "🤖 Did you know you can generate tailored platform captions directly inside our compose tab? Try the AI Copilot to inject tone variations immediately.",
                "🌟 Design consistency is key. Keep your spacing in a tidy 8dp grid, leverage cohesive colors, and make every button a fully responsive interactive joy."
            )
            
            val randomContent = contentOptions.random()
            val sample = ScheduledPost(
                content = randomContent,
                scheduledTimeMillis = cal.timeInMillis,
                actualPostedTimeMillis = cal.timeInMillis,
                status = "POSTED",
                postToTwitter = listOf(true, false).random(),
                postToLinkedIn = listOf(true, false).random(),
                postToInstagram = listOf(true, false).random(),
                postToFacebook = listOf(true, false).random(),
                viewsCount = (300..1500).random(),
                engagementsCount = (80..400).random(),
                clicksCount = (15..90).random(),
                createdTimeMillis = cal.timeInMillis - 360000
            )
            repository.insertPost(sample)
        }
    }
}
