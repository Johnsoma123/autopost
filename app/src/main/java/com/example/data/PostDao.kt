package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PostDao {
    @Query("SELECT * FROM scheduled_posts ORDER BY scheduledTimeMillis ASC")
    fun getAllPostsFlow(): Flow<List<ScheduledPost>>

    @Query("SELECT * FROM scheduled_posts WHERE status = 'PENDING' ORDER BY scheduledTimeMillis ASC")
    suspend fun getPendingPosts(): List<ScheduledPost>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: ScheduledPost)

    @Update
    suspend fun updatePost(post: ScheduledPost)

    @Delete
    suspend fun deletePost(post: ScheduledPost)

    @Query("DELETE FROM scheduled_posts WHERE id = :id")
    suspend fun deletePostById(id: Int)

    // Social accounts
    @Query("SELECT * FROM social_accounts")
    fun getAllAccountsFlow(): Flow<List<SocialAccount>>

    @Query("SELECT * FROM social_accounts")
    suspend fun getAllAccounts(): List<SocialAccount>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: SocialAccount)

    @Update
    suspend fun updateAccount(account: SocialAccount)
}
