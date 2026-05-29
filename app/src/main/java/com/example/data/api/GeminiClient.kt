package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generateSocialPost(
        topic: String,
        platform: String,
        style: String, // (e.g. Professional, Casual, Punchy with Emojis, Informative)
        length: String // (Short, Medium, Long)
    ): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is missing or default")
            return@withContext "Error: Gemini API Key is missing! Please configure GEMINI_API_KEY in the Secrets panel in AI Studio."
        }

        val systemPrompt = "You are an expert Social Media Manager and copywriter. Generate engaging, highly optimized copy tailored uniquely for $platform. Style should be $style. Length should be $length. Follow hashtags and formatting conventions best suited for $platform (e.g., professional tone and spacing for LinkedIn, short and punchy with tags for Twitter/X). Avoid generic meta-introductions; output *only* the formatted post."

        val prompt = "Create a social media post about this topic: $topic\n\nPlatform: $platform\nTone: $style\nLength: $length"

        val requestBodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemPrompt)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.7)
            })
        }

        val requestBody = requestBodyJson.toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("$BASE_URL?key=$apiKey")
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string()
                if (response.isSuccessful && bodyString != null) {
                    val jsonResponse = JSONObject(bodyString)
                    val candidates = jsonResponse.optJSONArray("candidates")
                    if (candidates != null && candidates.length() > 0) {
                        val firstCandidate = candidates.getJSONObject(0)
                        val contentObject = firstCandidate.optJSONObject("content")
                        val parts = contentObject?.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val text = parts.getJSONObject(0).optString("text")
                            if (text.isNotEmpty()) {
                                return@withContext text.trim()
                            }
                        }
                    }
                    return@withContext "Failed to parse content from Gemini response."
                } else {
                    val errorMsg = "API Error ${response.code}: ${response.message}\n$bodyString"
                    Log.e(TAG, errorMsg)
                    return@withContext "Error: Received API code ${response.code} from Gemini. Make sure your API key in the Secrets panel is valid."
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network calling exception", e)
            return@withContext "Error while connecting to Gemini: ${e.localizedMessage ?: "Unknown network block"}"
        }
    }
}
