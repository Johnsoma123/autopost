package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scheduled_posts")
data class ScheduledPost(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val scheduledTimeMillis: Long,
    val status: String = "PENDING", // PENDING, POSTED
    val actualPostedTimeMillis: Long? = null,
    
    // Platform toggles
    val postToTwitter: Boolean = false,
    val postToLinkedIn: Boolean = false,
    val postToInstagram: Boolean = false,
    val postToFacebook: Boolean = false,
    
    // Simulated analytics (assigned once state transitions to POSTED)
    val viewsCount: Int = 0,
    val engagementsCount: Int = 0,
    val clicksCount: Int = 0,
    val createdTimeMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "social_accounts")
data class SocialAccount(
    @PrimaryKey val platformName: String, // "Twitter", "LinkedIn", "Instagram", "Facebook"
    val username: String,
    val displayName: String,
    val isConnected: Boolean = false,
    val followersCount: Int = 0
)
