package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PostRepository(private val postDao: PostDao) {
    val allPosts: Flow<List<ScheduledPost>> = postDao.getAllPostsFlow()
    val allAccounts: Flow<List<SocialAccount>> = postDao.getAllAccountsFlow()

    suspend fun getPendingPosts(): List<ScheduledPost> = withContext(Dispatchers.IO) {
        postDao.getPendingPosts()
    }

    suspend fun insertPost(post: ScheduledPost) = withContext(Dispatchers.IO) {
        postDao.insertPost(post)
    }

    suspend fun updatePost(post: ScheduledPost) = withContext(Dispatchers.IO) {
        postDao.updatePost(post)
    }

    suspend fun deletePost(post: ScheduledPost) = withContext(Dispatchers.IO) {
        postDao.deletePost(post)
    }

    suspend fun deletePostById(id: Int) = withContext(Dispatchers.IO) {
        postDao.deletePostById(id)
    }

    suspend fun updateAccount(account: SocialAccount) = withContext(Dispatchers.IO) {
        postDao.updateAccount(account)
    }

    suspend fun initializeAccountsIfEmpty() = withContext(Dispatchers.IO) {
        val existing = postDao.getAllAccounts()
        if (existing.isEmpty()) {
            val defaults = listOf(
                SocialAccount("Twitter/X", "socialpilot_x", "SocialPilot Bot", isConnected = true, followersCount = 1250),
                SocialAccount("LinkedIn", "socialpilot_org", "SocialPilot Org", isConnected = true, followersCount = 4320),
                SocialAccount("Instagram", "socialpilot_visuals", "SocialPilot Gallery", isConnected = false, followersCount = 2890),
                SocialAccount("Facebook", "socialpilot_page", "SocialPilot Hub", isConnected = false, followersCount = 850)
            )
            for (acc in defaults) {
                postDao.insertAccount(acc)
            }
        }
    }
}
