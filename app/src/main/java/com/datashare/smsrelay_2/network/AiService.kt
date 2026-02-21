package com.datashare.smsrelay_2.network

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// ── Request ───────────────────────────────────────────────────────────────────
data class GeminiRequest(val contents: List<GeminiContent>)
data class GeminiContent(val parts: List<GeminiPart>)
data class GeminiPart(val text: String)

// ── Response ──────────────────────────────────────────────────────────────────
data class GeminiResponse(val candidates: List<GeminiCandidate>?) {
    fun extractText(): String =
        candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: "No response received."
}
data class GeminiCandidate(val content: GeminiContent?)

// ── Service ───────────────────────────────────────────────────────────────────
interface AiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun getAiResponse(
        @Path("model")  model:  String,       // @Path must come before @Query
        @Query("key")   apiKey: String,
        @Body           request: GeminiRequest
    ): GeminiResponse
}
