package com.datashare.smsrelay_2.network

import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AiRepository {

    companion object {
        private const val API_KEY  = "YOUR_GEMINI_API_KEY_HERE"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/"

        // Use gemini-2.5-flash model
        private const val MODEL = "gemini-2.5-flash"

        private const val MAX_RETRIES      = 3
        private const val INITIAL_DELAY_MS = 5_000L
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val aiService: AiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AiService::class.java)

    /**
     * Returns the AI response text.
     * Retries on 429 (rate limit) with exponential backoff.
     * Any other exception is rethrown — the Worker catches it and decides whether to retry.
     */
    suspend fun getAiResponse(prompt: String): String {
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            )
        )

        repeat(MAX_RETRIES) { attempt ->
            try {
                val response = aiService.getAiResponse(MODEL, API_KEY, request)
                return response.extractText()
            } catch (e: retrofit2.HttpException) {
                if (e.code() == 429) {
                    // Rate limited — backoff then retry within this loop
                    val waitMs = INITIAL_DELAY_MS * (1 shl attempt) // 5s, 10s, 20s
                    delay(waitMs)
                } else {
                    // Non-retryable HTTP error (400 bad request, 403 wrong key, etc.)
                    // Return a readable message rather than crash
                    return "Error from AI (${e.code()}): ${e.message()}"
                }
            }
            // Note: non-HTTP exceptions (IOException, UnknownHostException, etc.)
            // are NOT caught here — they bubble up to SmsRelayWorker which retries
        }

        return "AI busy — please try again in a moment."
    }
}
