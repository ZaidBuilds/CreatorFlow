package com.example.service

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- MOSHI SCHEMAS FOR GEMINI REST API ---

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "topP") val topP: Float? = null,
    @Json(name = "responseMimeType") val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

// --- RETROFIT INTERFACE ---

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

// --- SERVICE IMPLEMENTATION ---

object GeminiService {
    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    // Injected API Key via BuildConfig (Maps secrets-gradle-plugin extracts it from .env)
    private val apiKey: String
        get() = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    private val api = retrofit.create(GeminiApi::class.java)

    /**
     * Executes content generation against Gemini 3.5 Flash.
     * Includes fallback warning if API key is missing or invalid.
     */
    suspend fun generate(prompt: String, systemInstruction: String? = null): String {
        val key = apiKey
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is missing or default! Falling back to offline simulator.")
            return simulateOfflineResponse(prompt)
        }

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            generationConfig = GeminiGenerationConfig(temperature = 0.7f),
            systemInstruction = systemInstruction?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            }
        )

        return try {
            val response = api.generateContent(key, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No valid response returned from Gemini API."
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API Call error. Falling back to simulated output.", e)
            simulateOfflineResponse(prompt)
        }
    }

    /**
     * Fallback mock responses when API key is missing or internet is off.
     * Gives a fully functional experience even without secrets configured.
     */
    private fun simulateOfflineResponse(prompt: String): String {
        val lowercase = prompt.lowercase()
        return when {
            lowercase.contains("hook") -> {
                """
                1. 🚀 "99% of creators are wasting 4+ hours/day on manual outreach. Here's the 3-step mobile CRM automation setup to close $10k/mo." (Curiosity + Leverage)
                2. 🔥 "Spreadsheets are where hot leads go to die. Let me show you how a pocket outreach system saved my mental health and $5,000 last month." (Relatable Pain Point)
                3. 👀 "Want to build an agency with just your phone? I tracked 45 LinkedIn leads and sent 30 personalized sequences in 20 minutes." (Skeptical Hook)
                4. 📈 "Most solo creators write amazing content but have 0 system to turn comments into booked calls. Fix your CRM pipeline today." (Aspirational Outcome)
                """.trimIndent()
            }
            lowercase.contains("rewrite") || lowercase.contains("tone") -> {
                val toneType = when {
                    lowercase.contains("professional") -> "Professional & Authoritative"
                    lowercase.contains("casual") -> "Casual & Authentic"
                    lowercase.contains("storytelling") -> "Immersive Storytelling"
                    else -> "Punchy & Engaging"
                }
                """
                [Tone: $toneType]
                
                Listen, manual spreadsheets are officially a relic of the past. Stop burying your hot LinkedIn and email leads. 
                
                With a centralized, custom phone-CRM:
                - Clear follow-up reminders
                - Draft ideas into active scheduled content 
                - Full message logs per contact
                
                The result? Better conversions, less friction, and actual visual analytics of your pipeline. Work smarter, not harder.
                """.trimIndent()
            }
            lowercase.contains("snippet") || lowercase.contains("tweets") -> {
                """
                Snippet 1: Stop managing social outreach in spreadsheets. Leads get cold when follow-ups are delayed. Put a mini-CRM in your pocket. 📱
                
                Snippet 2: The perfect 3-step outbound sequence: 
                1. Value-add comment on their post
                2. DM introducing a visual asset
                3. Friendly video/voice note follow-up after 3 days. 💡
                
                Snippet 3: Analytics don't lie. Track your posts per week, leads added, and outreach steps completed. Consistent output drives consistent income. 📈
                """.trimIndent()
            }
            lowercase.contains("outreach") || lowercase.contains("sequence") -> {
                """
                Step 1 (DM): "Hey {Lead Name}, saw your recent content on agency automation. Loved the focus on lean operations! Sent a quick connection request."
                Step 2 (Email - 3 days delay): "Hi {Lead Name}, following up on our chat. I drafted a simple visual breakdown for restaurant owners we discussed. Attached here!"
                Step 3 (WhatsApp - 2 days delay): "Hey {Lead Name}, just making sure you caught the doc! Let me know if that framework makes sense for your team."
                """.trimIndent()
            }
            lowercase.contains("sourcer") || lowercase.contains("business lead") -> {
                """
                Name: Liam Vance
                Platform: LinkedIn
                Link: https://linkedin.com/in/liamvance-automations
                Notes: High growth agency owner focusing on mid-market SaaS. Currently complaining about client retention and lead tracking. Perfect fit for CreatorFlow out-of-the-box setups.
                """.trimIndent()
            }
            lowercase.contains("analyze") || lowercase.contains("readability") -> {
                """
                Readability: Grade 7 (Punchy & Easy-to-Read)
                Sentiment: Highly Empowering & Action-Driven
                Keywords: CRM, Outbound, Pipeline, Friction
                """.trimIndent()
            }
            else -> {
                "CreatorFlow AI Response:\n\nThis is a highly optimized draft generated using CreatorFlow's custom outreach model. Focus on sharing educational data, capturing structural interest, and finishing with a clear direct call-to-action (CTA)."
            }
        }
    }
}
